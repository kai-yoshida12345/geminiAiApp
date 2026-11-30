package com.example.geminiaiapp

import com.example.geminiaiapp.data.remote.GeminiAnalysisResult
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies JSON deserialization of [GeminiAnalysisResult] as returned by Gemini Structured Outputs.
 */
class GeminiResponseParsingTest {

    /** Same configuration as the one used in GeminiRepository. */
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `parses a complete response`() {
        val raw = """
            {
              "title": "Weekly sync",
              "transcript": "Send the report to Tanaka by Friday. Book a meeting room.",
              "summary": "Report due Friday; meeting room needed.",
              "actionItems": [
                { "task": "Send the report", "dueDate": "2026-12-04", "priority": "HIGH" },
                { "task": "Book a meeting room", "dueDate": "Tomorrow", "priority": "LOW" }
              ]
            }
        """.trimIndent()

        val result = json.decodeFromString<GeminiAnalysisResult>(raw)

        assertEquals("Weekly sync", result.title)
        assertEquals("Report due Friday; meeting room needed.", result.summary)
        assertTrue(result.transcript.startsWith("Send the report"))
        assertEquals(2, result.actionItems.size)
        with(result.actionItems[0]) {
            assertEquals("Send the report", task)
            assertEquals("2026-12-04", dueDate)
            assertEquals("HIGH", priority)
        }
        with(result.actionItems[1]) {
            assertEquals("Tomorrow", dueDate)
            assertEquals("LOW", priority)
        }
    }

    @Test
    fun `explicit null dueDate is parsed as null`() {
        val raw = """
            {
              "title": "t", "transcript": "x", "summary": "s",
              "actionItems": [ { "task": "Call back", "dueDate": null, "priority": "MEDIUM" } ]
            }
        """.trimIndent()

        val item = json.decodeFromString<GeminiAnalysisResult>(raw).actionItems.single()

        assertEquals("Call back", item.task)
        assertNull(item.dueDate)
    }

    @Test
    fun `missing dueDate defaults to null`() {
        val raw = """
            {
              "title": "t", "transcript": "x", "summary": "s",
              "actionItems": [ { "task": "Call back", "priority": "MEDIUM" } ]
            }
        """.trimIndent()

        assertNull(json.decodeFromString<GeminiAnalysisResult>(raw).actionItems.single().dueDate)
    }

    @Test
    fun `missing actionItems defaults to empty list`() {
        val raw = """{ "title": "t", "transcript": "x", "summary": "s" }"""

        assertTrue(json.decodeFromString<GeminiAnalysisResult>(raw).actionItems.isEmpty())
    }

    @Test
    fun `unknown fields are ignored`() {
        val raw = """
            {
              "title": "t", "transcript": "x", "summary": "s",
              "language": "ja",
              "confidence": 0.93,
              "actionItems": [
                { "task": "Review PR", "dueDate": null, "priority": "HIGH", "assignee": "me" }
              ]
            }
        """.trimIndent()

        val result = json.decodeFromString<GeminiAnalysisResult>(raw)

        assertEquals("t", result.title)
        assertEquals("Review PR", result.actionItems.single().task)
    }

    @Test
    fun `unknown fields fail without ignoreUnknownKeys`() {
        // Guards the reason GeminiRepository must keep ignoreUnknownKeys = true.
        val raw = """{ "title": "t", "transcript": "x", "summary": "s", "language": "ja" }"""

        assertThrows(SerializationException::class.java) {
            Json.decodeFromString<GeminiAnalysisResult>(raw)
        }
    }

    @Test
    fun `malformed JSON throws SerializationException`() {
        val raw = """{ "title": "t", "transcript": "x", """

        assertThrows(SerializationException::class.java) {
            json.decodeFromString<GeminiAnalysisResult>(raw)
        }
    }

    @Test
    fun `non-JSON text throws SerializationException`() {
        assertThrows(SerializationException::class.java) {
            json.decodeFromString<GeminiAnalysisResult>("Sorry, I couldn't process the audio.")
        }
    }

    @Test
    fun `missing required field throws SerializationException`() {
        val raw = """{ "title": "t", "summary": "s", "actionItems": [] }"""

        assertThrows(SerializationException::class.java) {
            json.decodeFromString<GeminiAnalysisResult>(raw)
        }
    }

    @Test
    fun `wrong field type throws SerializationException`() {
        val raw = """{ "title": "t", "transcript": "x", "summary": "s", "actionItems": "none" }"""

        assertThrows(SerializationException::class.java) {
            json.decodeFromString<GeminiAnalysisResult>(raw)
        }
    }
}
