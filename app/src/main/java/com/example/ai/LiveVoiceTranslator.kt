package com.example.ai

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures 16 kHz mono PCM microphone audio as an inline WAV payload for Gemini live translation
 * and speaks translated captions via Android TextToSpeech.
 */
class LiveVoiceTranslator(context: Context) {

    private val appContext = context.applicationContext
    private val recording = AtomicBoolean(false)
    private var audioRecord: AudioRecord? = null
    private val pcmStream = ByteArrayOutputStream()
    private var captureThread: Thread? = null

    @Volatile
    private var ttsReady = false
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
    }

    @SuppressLint("MissingPermission")
    fun startRecording(): Result<Unit> = runCatching {
        if (recording.get()) return@runCatching
        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(sampleRate / 2)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            encoding,
            minBuf * 2
        )
        check(recorder.state == AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            "Microphone hardware unavailable on this device."
        }
        pcmStream.reset()
        audioRecord = recorder
        recording.set(true)
        recorder.startRecording()

        captureThread = Thread {
            val buffer = ByteArray(minBuf)
            while (recording.get()) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    synchronized(pcmStream) {
                        pcmStream.write(buffer, 0, read)
                    }
                }
            }
        }.apply {
            name = "LocalTrustMicCapture"
            start()
        }
    }

    suspend fun stopRecordingAsWav(): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            recording.set(false)
            captureThread?.join(800L)
            captureThread = null
            try {
                audioRecord?.stop()
            } catch (_: Exception) {
            } finally {
                audioRecord?.release()
                audioRecord = null
            }
            val pcmBytes = synchronized(pcmStream) { pcmStream.toByteArray() }
            require(pcmBytes.size >= 1600) { "Recording was too short. Hold and speak for at least 1 second." }
            wrapPcmAsWav(pcmBytes, sampleRate = 16_000, channels = 1, bitsPerSample = 16)
        }
    }

    fun cancelRecording() {
        recording.set(false)
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        } finally {
            audioRecord?.release()
            audioRecord = null
        }
        captureThread = null
    }

    fun speakTranslation(text: String, targetLanguage: String) {
        if (!ttsReady || text.isBlank()) return
        val engine = tts ?: return
        val locale = localeForLanguageLabel(targetLanguage)
        val availability = engine.setLanguage(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.speak(text.take(600), TextToSpeech.QUEUE_FLUSH, null, "lt_tts_${System.nanoTime()}")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun release() {
        cancelRecording()
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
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
            else -> Locale.getDefault()
        }
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()
        return header + pcmData
    }
}
