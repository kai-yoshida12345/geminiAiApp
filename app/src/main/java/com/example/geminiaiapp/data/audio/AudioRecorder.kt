package com.example.geminiaiapp.data.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class AudioRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMillis: Long = 0L

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val recorderScope = CoroutineScope(Dispatchers.Default + Job())
    private var amplitudeJob: Job? = null

    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    fun startRecording(): File {
        release()

        val file = File(context.cacheDir, "audio_${UUID.randomUUID()}.m4a")
        outputFile = file

        val recorder = createMediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        mediaRecorder = recorder
        startTimeMillis = System.currentTimeMillis()

        startAmplitudeTracking()

        return file
    }

    fun stopRecording(): Pair<File?, Int> {
        stopAmplitudeTracking()
        try {
            mediaRecorder?.stop()
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error stopping media recorder", e)
        }
        release()

        val durationSec = if (startTimeMillis > 0) {
            ((System.currentTimeMillis() - startTimeMillis) / 1000).toInt()
        } else {
            0
        }

        val file = outputFile
        outputFile = null
        startTimeMillis = 0L

        return Pair(file, durationSec)
    }

    fun cancelRecording() {
        stopAmplitudeTracking()
        try {
            mediaRecorder?.stop()
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error stopping media recorder on cancel", e)
        }
        release()

        outputFile?.let {
            if (it.exists()) {
                it.delete()
            }
        }
        outputFile = null
        startTimeMillis = 0L
        _amplitude.value = 0f
    }

    private fun startAmplitudeTracking() {
        amplitudeJob?.cancel()
        amplitudeJob = recorderScope.launch {
            while (isActive) {
                val recorder = mediaRecorder
                if (recorder != null) {
                    try {
                        val maxAmp = recorder.maxAmplitude
                        val normalized = (maxAmp.toFloat() / 32767f).coerceIn(0f, 1f)
                        _amplitude.value = normalized
                    } catch (e: Exception) {
                        _amplitude.value = 0f
                    }
                } else {
                    _amplitude.value = 0f
                }
                delay(100)
            }
        }
    }

    private fun stopAmplitudeTracking() {
        amplitudeJob?.cancel()
        amplitudeJob = null
        _amplitude.value = 0f
    }

    fun release() {
        stopAmplitudeTracking()
        try {
            mediaRecorder?.release()
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error releasing media recorder", e)
        }
        mediaRecorder = null
    }
}
