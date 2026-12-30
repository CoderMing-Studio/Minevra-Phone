package com.coderming.minevraphone.telecom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.coderming.minevraphone.data.model.RecordingFile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class RecordingOutcome {
    data class Started(val filePath: String, val isMicFallback: Boolean) : RecordingOutcome()
    data object PermissionDenied : RecordingOutcome()
    data class Failed(val reason: String) : RecordingOutcome()
}

class CallRecorderManager(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var currentFile: File? = null

    val isRecording: Boolean
        get() = mediaRecorder != null

    fun recordingsDirectory(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "CallRecordings").apply {
            if (!exists()) mkdirs()
        }
    }

    fun startRecording(callerLabel: String): RecordingOutcome {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return RecordingOutcome.PermissionDenied
        }

        if (mediaRecorder != null) {
            return RecordingOutcome.Started(currentFile?.absolutePath.orEmpty(), isMicFallback = true)
        }

        val safeLabel = callerLabel.replace(Regex("[^a-zA-Z0-9_+\\- ]"), "").trim()
            .replace(" ", "_")
            .ifBlank { "Call" }
            .take(28)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFile = File(recordingsDirectory(), "${safeLabel}_${stamp}.m4a")

        // Try VOICE_COMMUNICATION first, then MIC as graceful fallback for non-system apps.
        val audioSources = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION to true,
            MediaRecorder.AudioSource.MIC to true
        )

        var lastError = "Audio recording restricted by Android OS"
        for ((source, isFallback) in audioSources) {
            val recorder = createRecorder()
            try {
                recorder.setAudioSource(source)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(96_000)
                recorder.setAudioSamplingRate(44_100)
                recorder.setOutputFile(outputFile.absolutePath)
                recorder.prepare()
                recorder.start()

                mediaRecorder = recorder
                currentFile = outputFile
                return RecordingOutcome.Started(outputFile.absolutePath, isMicFallback = isFallback)
            } catch (e: Exception) {
                lastError = e.message ?: lastError
                runCatching { recorder.release() }
                if (outputFile.exists()) outputFile.delete()
            }
        }

        return RecordingOutcome.Failed(lastError)
    }

    fun stopRecording(): File? {
        val recorder = mediaRecorder ?: return null
        val saved = currentFile
        mediaRecorder = null
        currentFile = null

        return runCatching {
            recorder.stop()
            recorder.release()
            saved?.takeIf { it.exists() && it.length() > 0L }
        }.getOrElse {
            runCatching { recorder.release() }
            if (saved != null && saved.exists() && saved.length() == 0L) {
                saved.delete()
            }
            null
        }
    }

    fun listRecordings(): List<RecordingFile> {
        val dir = recordingsDirectory()
        return dir.listFiles()
            ?.filter { it.isFile && (it.extension.equals("m4a", true) || it.extension.equals("mp4", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                RecordingFile(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    displayLabel = file.nameWithoutExtension.replace("_", " "),
                    timestamp = file.lastModified(),
                    sizeBytes = file.length()
                )
            }
            .orEmpty()
    }

    fun deleteRecording(filePath: String): Boolean {
        return runCatching { File(filePath).delete() }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
    }
}
