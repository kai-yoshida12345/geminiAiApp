package com.example.geminiaiapp.domain.model

data class VoiceMemo(
    val id: Long = 0,
    val title: String,
    val transcript: String,
    val summary: String,
    val createdAt: Long,
    val audioDurationSec: Int
)
