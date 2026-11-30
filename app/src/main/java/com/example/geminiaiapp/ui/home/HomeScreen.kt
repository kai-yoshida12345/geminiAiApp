package com.example.geminiaiapp.ui.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.geminiaiapp.domain.model.VoiceMemo
import com.example.geminiaiapp.ui.common.ActionItemRow
import com.example.geminiaiapp.ui.common.MetaLabel
import com.example.geminiaiapp.ui.common.formatDateTime
import com.example.geminiaiapp.ui.common.formatDuration
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenMemo: (Long) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val memos by viewModel.memos.collectAsStateWithLifecycle()
    val tasks by viewModel.incompleteTasks.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val elapsedSec by viewModel.elapsedSec.collectAsStateWithLifecycle()
    val amplitude by viewModel.amplitude.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var memoPendingDelete by remember { mutableStateOf<VoiceMemo?>(null) }

    // 解析完了 → 詳細画面へ
    val currentOnOpenMemo by rememberUpdatedState(onOpenMemo)
    LaunchedEffect(viewModel) {
        viewModel.navigateToDetail.collect { currentOnOpenMemo(it) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startRecording()
        } else {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "録音にはマイクの権限が必要です",
                    actionLabel = "設定を開く",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    // 「今後表示しない」で拒否された場合はアプリ設定から許可してもらう
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    val onMicClick: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.startRecording() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    // 録音中の戻る操作は録音キャンセル、解析中は結果を失わないよう戻る操作を無効化する
    BackHandler(enabled = recordingState == RecordingState.Recording) { viewModel.cancelRecording() }
    BackHandler(enabled = recordingState == RecordingState.Analyzing) {}

    Scaffold(
        topBar = { TopAppBar(title = { Text("AIボイスメモ") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = recordingState == RecordingState.Idle,
                enter = scaleIn(),
                exit = scaleOut()
            ) {
                FloatingActionButton(onClick = onMicClick) {
                    Icon(Icons.Filled.Mic, contentDescription = "録音を開始")
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = recordingState != RecordingState.Idle,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                RecordingPanel(
                    state = recordingState,
                    elapsedSec = elapsedSec,
                    amplitude = amplitude,
                    onStop = viewModel::stopRecording,
                    onCancel = viewModel::cancelRecording,
                    onDismissError = viewModel::dismissError
                )
            }
        }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("メモ (${memos.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("未完了タスク (${tasks.size})") }
                )
            }

            when (selectedTab) {
                0 -> MemoList(
                    memos = memos,
                    onOpenMemo = onOpenMemo,
                    onDeleteMemo = { memoPendingDelete = it }
                )
                else -> TaskList(
                    tasks = tasks,
                    onOpenMemo = onOpenMemo,
                    onComplete = { task ->
                        viewModel.setTaskCompleted(task.item.id, true)
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = "「${task.item.task}」を完了しました",
                                actionLabel = "元に戻す",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.setTaskCompleted(task.item.id, false)
                            }
                        }
                    }
                )
            }
        }
    }

    memoPendingDelete?.let { memo ->
        DeleteMemoDialog(
            memoTitle = memo.title,
            onConfirm = {
                viewModel.deleteMemo(memo.id)
                memoPendingDelete = null
            },
            onDismiss = { memoPendingDelete = null }
        )
    }
}

@Composable
private fun MemoList(
    memos: List<VoiceMemo>,
    onOpenMemo: (Long) -> Unit,
    onDeleteMemo: (VoiceMemo) -> Unit
) {
    if (memos.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.Mic,
            message = "まだメモがありません。\n右下のマイクボタンから録音を始めましょう。"
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = FAB_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(memos, key = { it.id }) { memo ->
            MemoCard(
                memo = memo,
                onClick = { onOpenMemo(memo.id) },
                onDelete = { onDeleteMemo(memo) }
            )
        }
    }
}

@Composable
private fun MemoCard(memo: VoiceMemo, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = memo.title.ifBlank { "無題のメモ" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "メモを削除")
                }
            }
            Text(
                text = memo.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 12.dp)
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MetaLabel(Icons.Outlined.Schedule, formatDateTime(memo.createdAt))
                MetaLabel(Icons.Outlined.Mic, formatDuration(memo.audioDurationSec))
            }
        }
    }
}

@Composable
private fun TaskList(
    tasks: List<TaskWithMemo>,
    onOpenMemo: (Long) -> Unit,
    onComplete: (TaskWithMemo) -> Unit
) {
    if (tasks.isEmpty()) {
        EmptyState(icon = Icons.Outlined.TaskAlt, message = "未完了のタスクはありません。")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 16.dp, bottom = FAB_CLEARANCE)
    ) {
        items(tasks, key = { it.item.id }) { task ->
            ActionItemRow(
                item = task.item,
                onCheckedChange = { checked -> if (checked) onComplete(task) },
                memoTitle = task.memoTitle,
                onMemoClick = { onOpenMemo(task.item.memoId) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmptyState(icon: ImageVector, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DeleteMemoDialog(memoTitle: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
        title = { Text("メモを削除しますか？") },
        text = { Text("「$memoTitle」と、抽出されたタスクがすべて削除されます。この操作は取り消せません。") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("削除", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

/** FAB に最後の項目が隠れないための下余白 */
private val FAB_CLEARANCE = 96.dp
