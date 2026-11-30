package com.example.geminiaiapp.data.local

import android.content.Context
import com.example.geminiaiapp.data.audio.AudioRecorder

interface AppContainer {
    val memoDao: MemoDao
    val audioRecorder: AudioRecorder
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val memoDao: MemoDao by lazy {
        AppDatabase.getDatabase(context).memoDao()
    }

    override val audioRecorder: AudioRecorder by lazy {
        AudioRecorder(context)
    }
}
