package com.example.geminiaiapp.data.remote

import com.example.geminiaiapp.BuildConfig
import com.example.geminiaiapp.data.local.ActionItemEntity
import com.example.geminiaiapp.data.local.MemoDao
import com.example.geminiaiapp.data.local.VoiceMemoEntity
import com.example.geminiaiapp.domain.model.Priority
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.FunctionType
import com.google.ai.client.generativeai.type.Schema
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

class GeminiRepository(
    private val memoDao: MemoDao
) {

    private val json = Json { ignoreUnknownKeys = true }

    /** GeminiAnalysisResult と厳密に一致するレスポンススキーマ */
    private val analysisSchema: Schema<*> = Schema.obj(
        name = "GeminiAnalysisResult",
        description = "音声メモの解析結果",
        Schema.str("title", "音声内容を表す簡潔なタイトル"),
        Schema.str("transcript", "音声の正確な文字起こし"),
        Schema.str("summary", "3行以内の簡潔な要約"),
        Schema.arr(
            name = "actionItems",
            description = "音声から抽出した実行可能なアクションアイテム。なければ空配列",
            items = Schema.obj(
                name = "ActionItem",
                description = "アクションアイテム",
                Schema.str("task", "具体的なタスク内容"),
                // Schema.str() には nullable 指定がないため、コンストラクタで null 許容にする
                Schema<String>(
                    name = "dueDate",
                    description = "期限が言及されていれば YYYY-MM-DD 形式または自然な表現。なければ null",
                    nullable = true,
                    type = FunctionType.STRING
                ),
                Schema.enum(
                    name = "priority",
                    description = "タスクの優先度",
                    values = Priority.entries.map { it.name }
                )
            )
        )
    )

    private val generativeModel: GenerativeModel by lazy {
        GenerativeModel(
            modelName = MODEL_NAME,
            apiKey = BuildConfig.GEMINI_API_KEY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
            }
        )
    }

    /**
     * 録音ファイルを Gemini で解析（文字起こし・要約・タスク抽出）し、Room に保存する。
     * 成功時は作成されたメモの ID を返す。処理後、録音ファイルは成功・失敗を問わず削除される。
     */
    suspend fun analyzeAndSaveAudio(audioFile: File, durationSec: Int): Result<Long> =
        withContext(Dispatchers.IO) {
            try {
                if (BuildConfig.GEMINI_API_KEY.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Gemini APIキーが設定されていません。local.properties に GEMINI_API_KEY を設定して再ビルドしてください。"
                        )
                    )
                }
                if (!audioFile.exists() || audioFile.length() == 0L) {
                    return@withContext Result.failure(
                        IllegalArgumentException("録音ファイルが見つからないか、空です。")
                    )
                }

                val response = generativeModel.generateContent(
                    content {
                        blob("audio/mp4", audioFile.readBytes())
                        text(PROMPT)
                    }
                )

                val responseText = response.text
                if (responseText.isNullOrBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Gemini から空のレスポンスが返されました。")
                    )
                }

                val result = json.decodeFromString<GeminiAnalysisResult>(responseText)

                val memo = VoiceMemoEntity(
                    title = result.title,
                    transcript = result.transcript,
                    summary = result.summary,
                    createdAt = System.currentTimeMillis(),
                    audioDurationSec = durationSec
                )
                val items = result.actionItems
                    .filter { it.task.isNotBlank() }
                    .map { dto ->
                        ActionItemEntity(
                            memoId = 0, // insertMemoWithActionItems 内で採番済み ID に置き換えられる
                            task = dto.task,
                            dueDate = dto.dueDate?.takeIf { it.isNotBlank() },
                            priority = normalizePriority(dto.priority)
                        )
                    }

                val memoId = memoDao.insertMemoWithActionItems(memo, items)
                Result.success(memoId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SerializationException) {
                Result.failure(Exception("AIの応答を解析できませんでした（JSON形式エラー）: ${e.message}", e))
            } catch (e: IllegalArgumentException) {
                Result.failure(Exception("AIの応答を解析できませんでした: ${e.message}", e))
            } catch (e: IOException) {
                Result.failure(Exception("ネットワークまたはファイルの読み込みでエラーが発生しました: ${e.message}", e))
            } catch (e: Exception) {
                Result.failure(Exception("音声の解析中にエラーが発生しました: ${e.message}", e))
            } finally {
                try {
                    if (audioFile.exists()) audioFile.delete()
                } catch (_: SecurityException) {
                    // 削除できなくても処理結果には影響させない
                }
            }
        }

    private fun normalizePriority(raw: String): String =
        Priority.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }?.name
            ?: Priority.MEDIUM.name

    private companion object {
        const val MODEL_NAME = "gemini-3.5-flash-lite"

        val PROMPT = """
            この音声を正確に文字起こしし、タイトル・要約・実行可能なアクションアイテム（タスク・期限・優先度）を抽出してください。
            音声の言語（日本語または英語）に合わせて出力してください。

            - title: 音声内容を表す簡潔なタイトル
            - transcript: 音声の正確な文字起こし
            - summary: 3行以内の簡潔な要約
            - actionItems: 実行可能なタスクの一覧（なければ空配列）
              - task: 具体的なタスク内容
              - dueDate: 期限が言及されていれば YYYY-MM-DD 形式または自然な表現、なければ null
              - priority: HIGH / MEDIUM / LOW のいずれか
        """.trimIndent()
    }
}
