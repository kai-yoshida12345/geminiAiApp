package com.example.geminiaiapp

import android.app.Application
import com.example.geminiaiapp.data.local.AppContainer
import com.example.geminiaiapp.data.local.DefaultAppContainer

/**
 * アプリ全体で共有する依存関係（AppContainer）を保持する。
 * Activity の再生成（画面回転など）をまたいでも録音器や DB が同一インスタンスになるよう、Application で初期化する。
 */
class GeminiAiApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
