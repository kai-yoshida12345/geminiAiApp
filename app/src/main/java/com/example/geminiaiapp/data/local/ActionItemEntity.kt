package com.example.geminiaiapp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.geminiaiapp.domain.model.ActionItem
import com.example.geminiaiapp.domain.model.Priority

@Entity(
    tableName = "action_items",
    foreignKeys = [
        ForeignKey(
            entity = VoiceMemoEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["memoId"])]
)
data class ActionItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val memoId: Long,
    val task: String,
    val dueDate: String?,
    val priority: String,
    val isCompleted: Boolean = false
)

fun ActionItemEntity.toDomain(): ActionItem {
    return ActionItem(
        id = id,
        memoId = memoId,
        task = task,
        dueDate = dueDate,
        priority = try {
            Priority.valueOf(priority)
        } catch (e: Exception) {
            Priority.MEDIUM
        },
        isCompleted = isCompleted
    )
}

fun ActionItem.toEntity(): ActionItemEntity {
    return ActionItemEntity(
        id = id,
        memoId = memoId,
        task = task,
        dueDate = dueDate,
        priority = priority.name,
        isCompleted = isCompleted
    )
}
