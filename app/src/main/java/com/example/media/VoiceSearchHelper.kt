package com.example.media

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import java.util.Locale

object VoiceSearchHelper {

    fun hasRecordAudioPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSpeechRecognitionAvailable(context: Context): Boolean {
        return runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }

    fun buildRecognizerIntent(languageTag: String, prompt: String): Intent {
        val speechLocale = when (languageTag.lowercase(Locale.US)) {
            "bn" -> "bn-BD"
            "ar" -> "ar-SA"
            "en" -> "en-US"
            else -> Locale.forLanguageTag(languageTag).toLanguageTag()
        }
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
    }

    fun extractQueryFromResultIntent(data: Intent?): String? {
        val list = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS) ?: return null
        return list.firstOrNull { !it.isNullOrBlank() }?.trim()
    }

    fun mapSpeechError(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Please try again."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice search."
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
            -> "Didn't catch that. Tap the mic and speak a song or video title."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice search is busy. Please try again."
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
            -> "Offline voice model for this language is unavailable on this device."
            SpeechRecognizer.ERROR_SERVER,
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            -> "Offline voice recognition is not ready on this device."
            else -> "Could not recognize speech. Please try again."
        }
    }
}

class VoiceSearchSession(
    private val context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null

    fun start(languageTag: String, prompt: String): Boolean {
        if (!VoiceSearchHelper.isSpeechRecognitionAvailable(context)) {
            return false
        }
        return runCatching {
            val sr = recognizer ?: run {
                val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
                ) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
                instance.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onListeningChanged(true)
                    }

                    override fun onBeginningOfSpeech() {
                        onListeningChanged(true)
                    }

                    override fun onRmsChanged(rmsdB: Float) = Unit

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        onListeningChanged(false)
                    }

                    override fun onError(error: Int) {
                        onListeningChanged(false)
                        onErrorMessage(VoiceSearchHelper.mapSpeechError(error))
                    }

                    override fun onResults(results: Bundle?) {
                        onListeningChanged(false)
                        val match = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull { !it.isNullOrBlank() }
                            ?.trim()
                        if (!match.isNullOrBlank()) {
                            onFinalText(match)
                        } else {
                            onErrorMessage(VoiceSearchHelper.mapSpeechError(SpeechRecognizer.ERROR_NO_MATCH))
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull { !it.isNullOrBlank() }
                            ?.trim()
                        if (!partial.isNullOrBlank()) {
                            onPartialText(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
                recognizer = instance
                instance
            }
            onListeningChanged(true)
            sr.startListening(VoiceSearchHelper.buildRecognizerIntent(languageTag, prompt))
            true
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching { recognizer?.stopListening() }
        onListeningChanged(false)
    }

    fun destroy() {
        runCatching { recognizer?.destroy() }
        recognizer = null
        onListeningChanged(false)
    }
}
