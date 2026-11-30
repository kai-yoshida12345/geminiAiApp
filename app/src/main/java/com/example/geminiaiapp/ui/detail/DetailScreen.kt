package com.example.geminiaiapp.ui.detail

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.geminiaiapp.domain.model.ActionItem
import com.example.geminiaiapp.domain.model.VoiceMemo
import com.example.geminiaiapp.ui.common.ActionItemRow
import com.example.geminiaiapp.ui.common.MetaLabel
import com.example.geminiaiapp.ui.common.formatDateTime
import com.example.geminiaiapp.ui.common.formatDuration
import com.example.geminiaiapp.ui.home.DeleteMemoDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    viewModel: DetailViewModel = viewModel(factory = DetailViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel) {
        viewModel.deleted.collect { currentOnBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("メモ詳細") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                },
                actions = {
                    if (uiState is DetailUiState.Success) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "メモを削除")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                DetailUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                DetailUiState.NotFound -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("メモが見つかりません", style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = onBack) { Text("一覧に戻る") }
                }
                is DetailUiState.Success -> MemoDetailContent(
                    memo = state.memo,
                    actionItems = state.actionItems,
                    onTaskCheckedChange = { item, checked -> viewModel.setTaskCompleted(item.id, checked) }
                )
            }
        }
    }

    val success = uiState as? DetailUiState.Success
    if (showDeleteDialog && success != null) {
        DeleteMemoDialog(
            memoTitle = success.memo.title,
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteMemo()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun MemoDetailContent(
    memo: VoiceMemo,
    actionItems: List<ActionItem>,
    onTaskCheckedChange: (ActionItem, Boolean) -> Unit
) {
    val doneCount = actionItems.count { it.isCompleted }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(memo.title.ifBlank { "無題のメモ" }, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MetaLabel(Icons.Outlined.Schedule, formatDateTime(memo.createdAt))
                MetaLabel(Icons.Outlined.Mic, formatDuration(memo.audioDurationSec))
            }
        }

        item { SectionHeader("要約") }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = memo.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        item {
            SectionHeader(
                if (actionItems.isEmpty()) "アクションアイテム" else "アクションアイテム（$doneCount/${actionItems.size} 完了）"
            )
        }
        if (actionItems.isEmpty()) {
            item {
                Text(
                    "この音声からはタスクが抽出されませんでした。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(actionItems, key = { it.id }) { item ->
                ActionItemRow(
                    item = item,
                    onCheckedChange = { checked -> onTaskCheckedChange(item, checked) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionHeader("文字起こし") }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                SelectionContainer {
                    Text(
                        text = memo.transcript,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp)
    )
}
