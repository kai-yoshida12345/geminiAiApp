package com.example.geminiaiapp

import com.example.geminiaiapp.data.local.ActionItemEntity
import com.example.geminiaiapp.data.local.VoiceMemoEntity
import com.example.geminiaiapp.data.local.toDomain
import com.example.geminiaiapp.data.local.toEntity
import com.example.geminiaiapp.domain.model.ActionItem
import com.example.geminiaiapp.domain.model.Priority
import com.example.geminiaiapp.domain.model.VoiceMemo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verifies the mapping between Room entities and domain models.
 */
class EntityMapperTest {

    // ---- VoiceMemo ----

    private val memoEntity = VoiceMemoEntity(
        id = 42L,
        title = "Weekly sync",
        transcript = "Full transcript",
        summary = "Short summary",
        createdAt = 1_764_547_200_000L,
        audioDurationSec = 95
    )

    @Test
    fun `VoiceMemoEntity maps every field to domain`() {
        val domain = memoEntity.toDomain()

        assertEquals(42L, domain.id)
        assertEquals("Weekly sync", domain.title)
        assertEquals("Full transcript", domain.transcript)
        assertEquals("Short summary", domain.summary)
        assertEquals(1_764_547_200_000L, domain.createdAt)
        assertEquals(95, domain.audioDurationSec)
    }

    @Test
    fun `VoiceMemo round-trips through entity`() {
        val domain = VoiceMemo(
            id = 7L,
            title = "t",
            transcript = "x",
            summary = "s",
            createdAt = 123L,
            audioDurationSec = 3
        )

        assertEquals(domain, domain.toEntity().toDomain())
        assertEquals(memoEntity, memoEntity.toDomain().toEntity())
    }

    // ---- ActionItem ----

    @Test
    fun `ActionItemEntity maps every field to domain`() {
        val entity = ActionItemEntity(
            id = 1L,
            memoId = 42L,
            task = "Send the report",
            dueDate = "2026-12-04",
            priority = "HIGH",
            isCompleted = true
        )

        val domain = entity.toDomain()

        assertEquals(1L, domain.id)
        assertEquals(42L, domain.memoId)
        assertEquals("Send the report", domain.task)
        assertEquals("2026-12-04", domain.dueDate)
        assertEquals(Priority.HIGH, domain.priority)
        assertEquals(true, domain.isCompleted)
    }

    @Test
    fun `ActionItem maps to entity with priority name`() {
        val domain = ActionItem(
            id = 5L,
            memoId = 42L,
            task = "Book a room",
            dueDate = null,
            priority = Priority.LOW
        )

        val entity = domain.toEntity()

        assertEquals(5L, entity.id)
        assertEquals(42L, entity.memoId)
        assertEquals("Book a room", entity.task)
        assertNull(entity.dueDate)
        assertEquals("LOW", entity.priority)
        assertEquals(false, entity.isCompleted)
    }

    @Test
    fun `ActionItem round-trips through entity for every priority`() {
        Priority.entries.forEach { priority ->
            val domain = ActionItem(
                id = 9L,
                memoId = 1L,
                task = "task",
                dueDate = "Friday",
                priority = priority,
                isCompleted = priority == Priority.HIGH
            )
            assertEquals(domain, domain.toEntity().toDomain())
        }
    }

    // ---- Priority conversion ----

    private fun entityWithPriority(priority: String) =
        ActionItemEntity(memoId = 1L, task = "task", dueDate = null, priority = priority)

    @Test
    fun `valid priority strings map to matching enum`() {
        assertEquals(Priority.HIGH, entityWithPriority("HIGH").toDomain().priority)
        assertEquals(Priority.MEDIUM, entityWithPriority("MEDIUM").toDomain().priority)
        assertEquals(Priority.LOW, entityWithPriority("LOW").toDomain().priority)
    }

    @Test
    fun `unknown priority falls back to MEDIUM`() {
        assertEquals(Priority.MEDIUM, entityWithPriority("URGENT").toDomain().priority)
        assertEquals(Priority.MEDIUM, entityWithPriority("").toDomain().priority)
    }

    @Test
    fun `priority parsing is case-sensitive and falls back to MEDIUM`() {
        // GeminiRepository normalizes priorities to upper case before insert,
        // so lower-case values in the DB are treated as unknown.
        assertEquals(Priority.MEDIUM, entityWithPriority("high").toDomain().priority)
        assertEquals(Priority.MEDIUM, entityWithPriority(" LOW ").toDomain().priority)
    }
}
