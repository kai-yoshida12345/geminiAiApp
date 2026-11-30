package com.example.geminiaiapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.geminiaiapp.domain.model.VoiceMemo

@Entity(tableName = "voice_memos")
data class VoiceMemoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val transcript: String,
    val summary: String,
    val createdAt: Long,
    val audioDurationSec: Int
)

fun VoiceMemoEntity.toDomain(): VoiceMemo {
    return VoiceMemo(
        id = id,
        title = title,
        transcript = transcript,
        summary = summary,
        createdAt = createdAt,
        audioDurationSec = audioDurationSec
    )
}

fun VoiceMemo.toEntity(): VoiceMemoEntity {
    return VoiceMemoEntity(
        id = id,
        title = title,
        transcript = transcript,
        summary = summary,
        createdAt = createdAt,
        audioDurationSec = audioDurationSec
    )
}
