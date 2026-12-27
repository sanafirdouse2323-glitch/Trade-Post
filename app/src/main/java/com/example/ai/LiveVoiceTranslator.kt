package com.example.ai

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class RecordedAudioClip(
    val bytes: ByteArray,
    val mimeType: String = "audio/mp4",
    val fileName: String = "live_voice.m4a"
)

/**
 * Captures speech-grade hardware-encoded AAC/M4A audio (~4 KB/sec, capped at 30 seconds)
 * for push-to-talk Gemini translation and speaks translated captions via Android TextToSpeech.
 */
class LiveVoiceTranslator(context: Context) {

    private val appContext = context.applicationContext
    private val recorderLock = Any()
    private val recording = AtomicBoolean(false)
    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var recordingStartedAtMs: Long = 0L

    private val ttsLock = Any()
    @Volatile
    private var ttsReady = false
    @Volatile
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            synchronized(ttsLock) {
                if (tts != null) {
                    ttsReady = (status == TextToSpeech.SUCCESS)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startRecording(): Result<Unit> = runCatching {
        synchronized(recorderLock) {
            if (recording.get()) return@runCatching
            cleanupRecorderLocked(deleteTemp = true)

            val tempFile = File.createTempFile("lt_voice_", ".m4a", appContext.cacheDir)
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            try {
                recorder.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioChannels(1)
                    setAudioSamplingRate(16_000)
                    setAudioEncodingBitRate(32_000)
                    setMaxDuration(30_000)
                    setOutputFile(tempFile.absolutePath)
                    prepare()
                    start()
                }
                mediaRecorder = recorder
                outputFile = tempFile
                recordingStartedAtMs = System.currentTimeMillis()
                recording.set(true)
            } catch (e: Exception) {
                runCatching { recorder.release() }
                runCatching { tempFile.delete() }
                mediaRecorder = null
                outputFile = null
                recording.set(false)
                throw IllegalStateException("Microphone hardware unavailable on this device.", e)
            }
        }
    }

    suspend fun stopRecordingAsM4a(): Result<RecordedAudioClip> = withContext(Dispatchers.IO) {
        runCatching {
            val wasRecording: Boolean
            val elapsedMs: Long
            val recorder: MediaRecorder?
            val file: File?
            synchronized(recorderLock) {
                wasRecording = recording.getAndSet(false)
                elapsedMs = System.currentTimeMillis() - recordingStartedAtMs
                recorder = mediaRecorder
                file = outputFile
                mediaRecorder = null
                outputFile = null
            }

            try {
                if (wasRecording && recorder != null) {
                    runCatching { recorder.stop() }
                }
            } finally {
                runCatching { recorder?.release() }
            }

            try {
                require(wasRecording && elapsedMs >= 650L && file != null && file.exists()) {
                    "Recording was too short. Hold and speak for at least 1 second."
                }
                val fileLength = file.length()
                require(fileLength <= 2L * 1024L * 1024L) {
                    "Recording exceeded maximum size (2 MB). Please record a shorter message."
                }
                val m4aBytes = file.readBytes()
                require(m4aBytes.size >= 512) {
                    "Recording was too short. Hold and speak for at least 1 second."
                }
                RecordedAudioClip(
                    bytes = m4aBytes,
                    mimeType = "audio/mp4",
                    fileName = "live_voice.m4a"
                )
            } finally {
                runCatching { file?.delete() }
            }
        }.onFailure { if (it is CancellationException) throw it }
    }

    fun cancelRecording() {
        synchronized(recorderLock) {
            recording.set(false)
            cleanupRecorderLocked(deleteTemp = true)
        }
    }

    private fun cleanupRecorderLocked(deleteTemp: Boolean) {
        val recorder = mediaRecorder
        mediaRecorder = null
        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
        val file = outputFile
        if (deleteTemp && file != null) {
            runCatching { file.delete() }
        }
        outputFile = null
    }

    fun speakTranslation(text: String, targetLanguage: String) {
        if (text.isBlank()) return
        synchronized(ttsLock) {
            if (!ttsReady) return
            val engine = tts ?: return
            runCatching {
                val locale = localeForLanguageLabel(targetLanguage)
                val availability = engine.setLanguage(locale)
                if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                engine.speak(text.take(600), TextToSpeech.QUEUE_FLUSH, null, "lt_tts_${System.nanoTime()}")
            }
        }
    }

    fun stopSpeaking() {
        synchronized(ttsLock) {
            runCatching { tts?.stop() }
        }
    }

    fun release() {
        cancelRecording()
        synchronized(ttsLock) {
            val engine = tts
            tts = null
            ttsReady = false
            runCatching { engine?.stop() }
            runCatching { engine?.shutdown() }
        }
    }

    private fun localeForLanguageLabel(label: String): Locale {
        return when (label.trim().lowercase(Locale.US)) {
            "english" -> Locale.US
            "german", "deutsch" -> Locale.GERMANY
            "french", "français" -> Locale.FRANCE
            "spanish", "español" -> Locale.forLanguageTag("es-ES")
            "italian" -> Locale.ITALY
            "dutch" -> Locale.forLanguageTag("nl-NL")
            "swedish" -> Locale.forLanguageTag("sv-SE")
            "norwegian" -> Locale.forLanguageTag("nb-NO")
            "danish" -> Locale.forLanguageTag("da-DK")
            "finnish" -> Locale.forLanguageTag("fi-FI")
            "malay" -> Locale.forLanguageTag("ms-MY")
            "japanese" -> Locale.JAPAN
            "chinese" -> Locale.SIMPLIFIED_CHINESE
            "arabic" -> Locale.forLanguageTag("ar-SA")
            "hindi" -> Locale.forLanguageTag("hi-IN")
            "portuguese", "português" -> Locale.forLanguageTag("pt-BR")
            "korean" -> Locale.KOREA
            "turkish", "türkçe" -> Locale.forLanguageTag("tr-TR")
            "polish", "polski" -> Locale.forLanguageTag("pl-PL")
            "russian" -> Locale.forLanguageTag("ru-RU")
            "indonesian" -> Locale.forLanguageTag("id-ID")
            else -> Locale.getDefault()
        }
    }
}
