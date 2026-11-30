package com.example.geminiaiapp.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.geminiaiapp.GeminiAiApplication
import com.example.geminiaiapp.data.local.MemoDao
import com.example.geminiaiapp.data.local.toDomain
import com.example.geminiaiapp.domain.model.ActionItem
import com.example.geminiaiapp.domain.model.VoiceMemo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data class Success(val memo: VoiceMemo, val actionItems: List<ActionItem>) : DetailUiState
}

class DetailViewModel(
    private val memoId: Long,
    private val memoDao: MemoDao
) : ViewModel() {

    val uiState: StateFlow<DetailUiState> = combine(
        memoDao.getMemoById(memoId),
        memoDao.getActionItemsForMemo(memoId)
    ) { memo, items ->
        if (memo == null) {
            DetailUiState.NotFound
        } else {
            DetailUiState.Success(
                memo = memo.toDomain(),
                // 未完了→完了、その中で優先度の高い順
                actionItems = items.map { it.toDomain() }
                    .sortedWith(compareBy({ it.isCompleted }, { it.priority.ordinal }, { it.id }))
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    private val _deleted = Channel<Unit>(Channel.CONFLATED)

    /** メモ削除完了イベント（画面を閉じる合図） */
    val deleted: Flow<Unit> = _deleted.receiveAsFlow()

    fun setTaskCompleted(itemId: Long, completed: Boolean) {
        viewModelScope.launch { memoDao.updateActionItemCompletion(itemId, completed) }
    }

    fun deleteMemo() {
        viewModelScope.launch {
            memoDao.deleteMemo(memoId)
            _deleted.send(Unit)
        }
    }

    companion object {
        const val MEMO_ID_ARG = "memoId"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as GeminiAiApplication).container
                val memoId = checkNotNull(createSavedStateHandle().get<Long>(MEMO_ID_ARG)) {
                    "memoId がナビゲーション引数に指定されていません"
                }
                DetailViewModel(memoId, container.memoDao)
            }
        }
    }
}
