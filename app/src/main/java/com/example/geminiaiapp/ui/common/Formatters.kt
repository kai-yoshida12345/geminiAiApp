package com.example.geminiaiapp.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 例: 2026/11/30 21:50（minSdk 24 のため java.time ではなく SimpleDateFormat を使う） */
fun formatDateTime(epochMillis: Long): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(epochMillis))

/** 例: 75 → "01:15" */
fun formatDuration(totalSec: Int): String {
    val sec = totalSec.coerceAtLeast(0)
    return "%02d:%02d".format(Locale.US, sec / 60, sec % 60)
}
