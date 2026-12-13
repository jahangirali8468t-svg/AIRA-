package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.ai.GeminiAssistantRepository
import com.example.data.model.PreferredLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "VoiceAssistantMgr"

data class VoiceOption(
  val name: String,
  val displayLabel: String,
  val localeTag: String,
  val isFeminineSuggested: Boolean = false,
)

data class VoiceEngineState(
  val isListening: Boolean = false,
  val isSpeaking: Boolean = false,
  val isMuted: Boolean = false,
  val speechPulse: Float = 0f,
  val partialTranscript: String = "",
  val rmsLevel: Float = 0f,
  val availableVoices: List<VoiceOption> = emptyList(),
  val sttAvailable: Boolean = true,
  val ttsReady: Boolean = false,
  val voiceError: String? = null,
)

class VoiceAssistantManager(context: Context) {
  private val appContext = context.applicationContext
  private val lipSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var lipSyncJob: Job? = null
  private var speechRecognizer: SpeechRecognizer? = null
  private var tts: TextToSpeech? = null
  private var onFinalTranscript: ((String) -> Unit)? = null
  private var onSpeechFinished: (() -> Unit)? = null

  private val _state = MutableStateFlow(
    VoiceEngineState(
      sttAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
    )
  )
  val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

  init {
    initTts()
  }

  private fun initTts() {
    tts = TextToSpeech(appContext) { status ->
      if (status == TextToSpeech.SUCCESS) {
        val engine = tts ?: return@TextToSpeech
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {
            startLipSyncCadence()
            _state.value = _state.value.copy(isSpeaking = true)
          }

          override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            // Boost mouth pulse sharply on active word/syllable range callbacks
            val syllableFactor = ((end - start).coerceIn(1, 10) / 10f) * 0.45f + 0.55f
            if (_state.value.isSpeaking) {
              _state.value = _state.value.copy(speechPulse = syllableFactor)
            }
          }

          override fun onDone(utteranceId: String?) {
            stopLipSyncCadence()
            _state.value = _state.value.copy(isSpeaking = false, speechPulse = 0f)
            onSpeechFinished?.invoke()
          }

          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            stopLipSyncCadence()
            _state.value = _state.value.copy(isSpeaking = false, speechPulse = 0f)
          }

          override fun onStop(utteranceId: String?, interrupted: Boolean) {
            stopLipSyncCadence()
            _state.value = _state.value.copy(isSpeaking = false, speechPulse = 0f)
          }
        })

        val supportedLangs = setOf("en", "hi", "bn", "as", "ur", "es", "fr", "de", "ar", "ja")
        val voices = try {
          engine.voices
            .orEmpty()
            .filter { it.locale.language.lowercase() in supportedLangs }
            .sortedWith(compareBy({ !isFeminineVoiceName(it.name) }, { it.locale.language }, { it.name }))
            .take(36)
            .map { voice ->
              val isFem = isFeminineVoiceName(voice.name)
              val langName = voice.locale.displayLanguage.ifBlank { voice.locale.language.uppercase() }
              val region = voice.locale.country.ifBlank { "Global" }
              val styleTag = if (isFem) "Soft/Fem · " else ""
              val shortId = voice.name.takeLast(10)
              VoiceOption(
                name = voice.name,
                displayLabel = "$langName ($region) · $styleTag$shortId",
                localeTag = voice.locale.toLanguageTag(),
                isFeminineSuggested = isFem,
              )
            }
        } catch (e: Exception) {
          Log.w(TAG, "Could not enumerate TTS voices", e)
          emptyList()
        }

        _state.value = _state.value.copy(ttsReady = true, availableVoices = voices)
      } else {
        Log.e(TAG, "TextToSpeech init failed with status=$status")
        _state.value = _state.value.copy(ttsReady = false)
      }
    }
  }

  private fun startLipSyncCadence() {
    lipSyncJob?.cancel()
    lipSyncJob = lipSyncScope.launch {
      var phase = 0.0
      while (isActive && _state.value.isSpeaking) {
        val syllableWave = (0.35 + 0.65 * abs(sin(phase))).toFloat().coerceIn(0.15f, 1f)
        _state.value = _state.value.copy(speechPulse = syllableWave)
        phase += 0.68
        delay(85L)
      }
      _state.value = _state.value.copy(speechPulse = 0f)
    }
  }

  private fun stopLipSyncCadence() {
    lipSyncJob?.cancel()
    lipSyncJob = null
  }

  fun setMuted(muted: Boolean) {
    if (muted) {
      stopSpeaking()
    }
    _state.value = _state.value.copy(isMuted = muted)
  }

  fun toggleMute(): Boolean {
    val next = !_state.value.isMuted
    setMuted(next)
    return next
  }

  fun startListening(
    preferredLanguage: PreferredLanguage,
    onResult: (String) -> Unit,
  ) {
    if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
      _state.value = _state.value.copy(
        sttAvailable = false,
        voiceError = "Speech recognition service is unavailable on this device."
      )
      return
    }
    stopSpeaking()
    onFinalTranscript = onResult
    _state.value = _state.value.copy(
      isListening = true,
      partialTranscript = "",
      voiceError = null
    )

    try {
      speechRecognizer?.destroy()
      val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
      speechRecognizer = recognizer

      recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
          val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
          _state.value = _state.value.copy(rmsLevel = normalized)
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
          _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
        }
        override fun onError(error: Int) {
          val msg = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic to speak again."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Please try again."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
              "Speech recognition requires a network connection."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
              "Microphone permission is required for voice input."
            else -> "Voice input stopped (code $error)."
          }
          _state.value = _state.value.copy(
            isListening = false,
            rmsLevel = 0f,
            voiceError = msg
          )
        }
        override fun onResults(results: Bundle?) {
          val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          val text = matches?.firstOrNull()?.trim().orEmpty()
          _state.value = _state.value.copy(
            isListening = false,
            rmsLevel = 0f,
            partialTranscript = text
          )
          if (text.isNotEmpty()) {
            onFinalTranscript?.invoke(text)
          }
        }
        override fun onPartialResults(partialResults: Bundle?) {
          val partial = partialResults
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            .orEmpty()
          if (partial.isNotEmpty()) {
            _state.value = _state.value.copy(partialTranscript = partial)
          }
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
      })

      val localeTag = preferredLanguage.bcp47Tag
      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
      }
      recognizer.startListening(intent)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to start SpeechRecognizer", e)
      _state.value = _state.value.copy(
        isListening = false,
        voiceError = e.localizedMessage ?: "Failed to start microphone."
      )
    }
  }

  fun stopListening() {
    try {
      speechRecognizer?.stopListening()
    } catch (_: Exception) {}
    _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
  }

  fun speak(
    text: String,
    preferredLanguage: PreferredLanguage,
    selectedVoiceName: String?,
    speechRate: Float = 1.0f,
    ignoreMute: Boolean = false,
    onDone: (() -> Unit)? = null,
  ) {
    if (_state.value.isMuted && !ignoreMute) return
    val engine = tts ?: return
    if (!_state.value.ttsReady) return
    onSpeechFinished = onDone

    val cleanSpeech = text
      .replace(Regex("```[\\s\\S]*?```"), " code snippet ")
      .replace(Regex("[*_`#>]"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(3500)

    if (cleanSpeech.isEmpty()) return

    val detectedTag = GeminiAssistantRepository.detectLanguageTag(cleanSpeech)
    val targetLocale = resolveTtsLocale(detectedTag, preferredLanguage)

    try {
      val selectedVoice = if (!selectedVoiceName.isNullOrBlank()) {
        engine.voices?.firstOrNull { it.name == selectedVoiceName }
      } else {
        // Prefer a clear feminine-sounding system voice matching target locale when none specified
        engine.voices?.firstOrNull {
          it.locale.language == targetLocale.language && isFeminineVoiceName(it.name)
        }
      }

      if (selectedVoice != null && selectedVoice.locale.language == targetLocale.language) {
        engine.voice = selectedVoice
      } else {
        val avail = engine.setLanguage(targetLocale)
        if (avail == TextToSpeech.LANG_MISSING_DATA || avail == TextToSpeech.LANG_NOT_SUPPORTED) {
          engine.language = Locale.US
        }
      }
      engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
      _state.value = _state.value.copy(isSpeaking = true, speechPulse = 0.45f, voiceError = null)
      startLipSyncCadence()
      engine.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, "aira_${System.currentTimeMillis()}")
    } catch (e: Exception) {
      Log.e(TAG, "TTS speak failed", e)
      stopLipSyncCadence()
      _state.value = _state.value.copy(isSpeaking = false, speechPulse = 0f)
    }
  }

  fun stopSpeaking() {
    stopLipSyncCadence()
    try {
      tts?.stop()
    } catch (_: Exception) {}
    _state.value = _state.value.copy(isSpeaking = false, speechPulse = 0f)
  }

  fun clearError() {
    _state.value = _state.value.copy(voiceError = null)
  }

  fun release() {
    stopLipSyncCadence()
    lipSyncScope.cancel()
    try {
      speechRecognizer?.destroy()
      speechRecognizer = null
      tts?.stop()
      tts?.shutdown()
      tts = null
    } catch (_: Exception) {}
  }

  companion object {
    private val FEMININE_VOICE_HINTS = listOf(
      "female", "sfg", "sfs", "tpc", "tpf", "iom", "iol", "hia", "hid", "bna", "esa", "fra", "dea", "jaa", "ara"
    )

    fun isFeminineVoiceName(name: String): Boolean {
      val lower = name.lowercase()
      return FEMININE_VOICE_HINTS.any { it in lower }
    }

    fun resolveTtsLocale(detectedTag: String, preferredLanguage: PreferredLanguage): Locale {
      return when (detectedTag) {
        "hi" -> Locale("hi", "IN")
        "bn" -> Locale("bn", "IN")
        "as" -> Locale("as", "IN")
        "ur" -> Locale("ur", "PK")
        "ar" -> Locale("ar", "SA")
        "ja" -> Locale.JAPAN
        "es" -> Locale("es", "ES")
        "fr" -> Locale.FRENCH
        "de" -> Locale.GERMAN
        else -> when (preferredLanguage) {
          PreferredLanguage.HI -> Locale("hi", "IN")
          PreferredLanguage.BN -> Locale("bn", "IN")
          PreferredLanguage.AS -> Locale("as", "IN")
          PreferredLanguage.UR -> Locale("ur", "PK")
          PreferredLanguage.ES -> Locale("es", "ES")
          PreferredLanguage.FR -> Locale.FRENCH
          PreferredLanguage.DE -> Locale.GERMAN
          PreferredLanguage.AR -> Locale("ar", "SA")
          PreferredLanguage.JA -> Locale.JAPAN
          PreferredLanguage.EN, PreferredLanguage.AUTO, PreferredLanguage.BILINGUAL -> Locale.US
        }
      }
    }
  }
}
