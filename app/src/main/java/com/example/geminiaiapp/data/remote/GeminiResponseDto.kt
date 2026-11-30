package com.example.geminiaiapp.data.remote

import kotlinx.serialization.Serializable

/**
 * Gemini から返却される音声解析結果（responseSchema と 1:1 で対応）。
 */
@Serializable
data class GeminiAnalysisResult(
    /** 音声内容を表す簡潔なタイトル */
    val title: String,
    /** 音声の正確な文字起こし */
    val transcript: String,
    /** 3行以内の簡潔な要約 */
    val summary: String,
    val actionItems: List<ActionItemDto> = emptyList()
)

@Serializable
data class ActionItemDto(
    /** 具体的なタスク内容 */
    val task: String,
    /** 期限（YYYY-MM-DD 形式または自然な表現）。言及がなければ null */
    val dueDate: String? = null,
    /** "HIGH" / "MEDIUM" / "LOW" のいずれか */
    val priority: String
)
