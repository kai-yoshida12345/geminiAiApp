package com.example.geminiaiapp.domain.model

enum class Priority {
    HIGH, MEDIUM, LOW
}

data class ActionItem(
    val id: Long = 0,
    val memoId: Long,
    val task: String,
    val dueDate: String?,
    val priority: Priority,
    val isCompleted: Boolean = false
)
