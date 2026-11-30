package com.example.geminiaiapp.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.geminiaiapp.ui.common.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.sqrt

/** 画面下部に表示する録音・解析中・エラーのパネル（Idle のときは呼び出さない） */
@Composable
fun RecordingPanel(
    state: RecordingState,
    elapsedSec: Int,
    amplitude: Float,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (state) {
                RecordingState.Recording -> RecordingContent(elapsedSec, amplitude, onStop, onCancel)
                RecordingState.Analyzing -> AnalyzingContent()
                is RecordingState.Error -> ErrorContent(state.message, onDismissError)
                RecordingState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun RecordingContent(
    elapsedSec: Int,
    amplitude: Float,
    onStop: () -> Unit,
    onCancel: () -> Unit
) {
    // 生の振幅は話し声だと小さめなので平方根で持ち上げて見やすくする
    val level = sqrt(amplitude.coerceIn(0f, 1f))
    val animatedLevel by animateFloatAsState(targetValue = level, animationSpec = tween(100), label = "level")

    Row(verticalAlignment = Alignment.CenterVertically) {
        RecordingDot()
        Spacer(Modifier.width(8.dp))
        Text("録音中", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.weight(1f))
        Text(
            text = formatDuration(elapsedSec),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
    }
    Spacer(Modifier.height(16.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        // 入力レベルに合わせて拡大縮小するマイクアイコン
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .scale(1f + animatedLevel * 0.6f)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
            )
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        AmplitudeWaveform(
            level = level,
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
        )
    }
    Spacer(Modifier.height(20.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Close, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("キャンセル")
        }
        Button(
            onClick = onStop,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        ) {
            Icon(Icons.Filled.Stop, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("停止して解析")
        }
    }
}

@Composable
private fun RecordingDot() {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dotAlpha"
    )
    Box(
        Modifier
            .size(12.dp)
            .background(MaterialTheme.colorScheme.error.copy(alpha = alpha), CircleShape)
    )
}

/**
 * 直近の入力レベルを一定間隔でサンプリングし、右から左へ流れる棒グラフとして描画する。
 * 無音でも値が変わらないと StateFlow は再発行しないため、Flow の更新ではなくタイマーでサンプリングする。
 */
@Composable
private fun AmplitudeWaveform(
    level: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 40
) {
    val currentLevel by rememberUpdatedState(level)
    val samples = remember { mutableStateListOf<Float>().apply { repeat(barCount) { add(0f) } } }

    LaunchedEffect(barCount) {
        while (true) {
            samples.removeAt(0)
            samples.add(currentLevel)
            delay(SAMPLE_INTERVAL_MS)
        }
    }

    val barColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val slot = size.width / barCount
        val barWidth = slot * 0.6f
        val minHeight = 4.dp.toPx()
        samples.forEachIndexed { index, value ->
            val barHeight = (value * size.height).coerceAtLeast(minHeight)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(index * slot + (slot - barWidth) / 2, (size.height - barHeight) / 2),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2)
            )
        }
    }
}

@Composable
private fun AnalyzingContent() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            Text("AI解析中", style = MaterialTheme.typography.titleMedium)
            Text(
                "音声を文字起こし・タスク抽出中...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ErrorContent(message: String, onDismiss: () -> Unit) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("エラーが発生しました", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onDismiss) {
            Text("閉じる")
        }
    }
}

private const val SAMPLE_INTERVAL_MS = 100L
