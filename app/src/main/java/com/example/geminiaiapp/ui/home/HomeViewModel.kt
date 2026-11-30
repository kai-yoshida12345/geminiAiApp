package com.example.geminiaiapp.ui.home

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.geminiaiapp.GeminiAiApplication
import com.example.geminiaiapp.data.audio.AudioRecorder
import com.example.geminiaiapp.data.local.MemoDao
import com.example.geminiaiapp.data.local.toDomain
import com.example.geminiaiapp.data.remote.GeminiRepository
import com.example.geminiaiapp.domain.model.ActionItem
import com.example.geminiaiapp.domain.model.VoiceMemo
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 録音〜AI解析の進行状態 */
sealed interface RecordingState {
    data object Idle : RecordingState
    data object Recording : RecordingState
    data object Analyzing : RecordingState
    data class Error(val message: String) : RecordingState
}

/** ホームのタスク一覧用：タスクと出典メモのタイトル */
data class TaskWithMemo(val item: ActionItem, val memoTitle: String)

class HomeViewModel(
    private val memoDao: MemoDao,
    private val audioRecorder: AudioRecorder,
    private val geminiRepository: GeminiRepository
) : ViewModel() {

    val memos: StateFlow<List<VoiceMemo>> = memoDao.getAllMemos()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** 全メモの未完了タスク（優先度の高い順） */
    val incompleteTasks: StateFlow<List<TaskWithMemo>> = combine(
        memoDao.getAllIncompleteActionItems(),
        memoDao.getAllMemos()
    ) { items, memos ->
        val titles = memos.associate { it.id to it.title }
        items.map { TaskWithMemo(it.toDomain(), titles[it.memoId].orEmpty()) }
            .sortedWith(compareBy({ it.item.priority.ordinal }, { it.item.id }))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _recordingState = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _elapsedSec = MutableStateFlow(0)
    val elapsedSec: StateFlow<Int> = _elapsedSec.asStateFlow()

    /** 0f〜1f に正規化されたマイク入力レベル */
    val amplitude: StateFlow<Float> = audioRecorder.amplitude

    private val _navigateToDetail = Channel<Long>(Channel.BUFFERED)

    /** 解析・保存が完了したメモの ID（詳細画面への遷移イベント）。1 回だけ消費される。 */
    val navigateToDetail: Flow<Long> = _navigateToDetail.receiveAsFlow()

    private var timerJob: Job? = null

    /** 録音を開始する。RECORD_AUDIO 権限は呼び出し側で取得済みであること。 */
    fun startRecording() {
        val state = _recordingState.value
        if (state is RecordingState.Recording || state is RecordingState.Analyzing) return

        try {
            audioRecorder.startRecording()
        } catch (e: Exception) {
            audioRecorder.cancelRecording()
            _recordingState.value = RecordingState.Error("録音を開始できませんでした: ${e.message ?: e::class.simpleName}")
            return
        }
        _recordingState.value = RecordingState.Recording
        startTimer()
    }

    /** 録音を停止し、Gemini で解析して保存する。成功時は [navigateToDetail] にメモ ID を流す。 */
    fun stopRecording() {
        if (_recordingState.value != RecordingState.Recording) return
        stopTimer()

        val (file, durationSec) = audioRecorder.stopRecording()
        if (file == null || !file.exists()) {
            _recordingState.value = RecordingState.Error("録音ファイルを取得できませんでした。")
            return
        }
        if (durationSec < MIN_DURATION_SEC) {
            file.delete()
            _recordingState.value = RecordingState.Error("録音が短すぎます。もう少し長く話してから停止してください。")
            return
        }

        _recordingState.value = RecordingState.Analyzing
        viewModelScope.launch {
            geminiRepository.analyzeAndSaveAudio(file, durationSec)
                .onSuccess { memoId ->
                    _recordingState.value = RecordingState.Idle
                    _navigateToDetail.send(memoId)
                }
                .onFailure { e ->
                    _recordingState.value = RecordingState.Error(e.message ?: "音声の解析に失敗しました。")
                }
        }
    }

    /** 録音を破棄する（ファイルも削除される） */
    fun cancelRecording() {
        if (_recordingState.value != RecordingState.Recording) return
        stopTimer()
        audioRecorder.cancelRecording()
        _recordingState.value = RecordingState.Idle
    }

    /** エラー表示を閉じて待機状態に戻す */
    fun dismissError() {
        if (_recordingState.value is RecordingState.Error) {
            _recordingState.value = RecordingState.Idle
        }
    }

    fun setTaskCompleted(itemId: Long, completed: Boolean) {
        viewModelScope.launch { memoDao.updateActionItemCompletion(itemId, completed) }
    }

    /** メモを削除する（紐づくタスクは外部キーの CASCADE で同時に削除される） */
    fun deleteMemo(memoId: Long) {
        viewModelScope.launch { memoDao.deleteMemo(memoId) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        _elapsedSec.value = 0
        val startedAt = SystemClock.elapsedRealtime()
        timerJob = viewModelScope.launch {
            while (isActive) {
                _elapsedSec.value = ((SystemClock.elapsedRealtime() - startedAt) / 1000).toInt()
                delay(200)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        // 画面破棄時に録音中ならマイクを解放してファイルを破棄する
        if (_recordingState.value == RecordingState.Recording) {
            audioRecorder.cancelRecording()
        }
        super.onCleared()
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val MIN_DURATION_SEC = 1

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as GeminiAiApplication).container
                HomeViewModel(
                    memoDao = container.memoDao,
                    audioRecorder = container.audioRecorder,
                    geminiRepository = container.geminiRepository
                )
            }
        }
    }
}
