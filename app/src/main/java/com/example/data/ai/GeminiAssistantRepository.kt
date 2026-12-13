package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiStreamEvent
import com.example.data.model.AiToolType
import com.example.data.model.ChatMessage
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.MemorySuggestion
import com.example.data.model.PreferredLanguage
import com.example.data.model.UserSettings
import com.example.data.model.VisionTaskMode
import com.example.data.model.WebSearchSource
import com.example.data.model.WebSearchStreamEvent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Candidate
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "GeminiAssistantRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_GEN_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

private val DEVANAGARI_REGEX = Regex("[\\u0900-\\u097F]")
private val BENGALI_ASSAMESE_REGEX = Regex("[\\u0980-\\u09FF]")
private val ARABIC_URDU_REGEX = Regex("[\\u0600-\\u06FF]")
private val JAPANESE_REGEX = Regex("[\\u3040-\\u30FF\\u4E00-\\u9FAF]")

class GeminiAssistantRepository {

  val isGeminiConfigured: Boolean = true
  val isSearchGroundingConfigured: Boolean = true
  val isImageGenConfigured: Boolean = true

  private val memorySuggestionSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "shouldSave" to Schema.boolean(
          description = "True only if the user explicitly stated a durable personal preference, goal, language choice, or fact worth remembering."
        ),
        "memoryText" to Schema.string(
          description = "Concise third-person or neutral statement of the preference/fact (max 200 chars)."
        ),
        "category" to Schema.enumeration(
          values = listOf("PREFERENCE", "FACT", "GOAL", "LANGUAGE"),
          description = "Category of the memory."
        )
      )
    )
  }

  private val primaryMemoryExtractor by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = memorySuggestionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
      }
    )
  }

  private val fallbackMemoryExtractor by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = memorySuggestionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
      }
    )
  }

  private val imageGeneratorModel by lazy {
    Firebase.ai.generativeModel(
      modelName = IMAGE_GEN_MODEL,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  private fun createChatModel(
    modelName: String,
    thinkingLevel: ThinkingLevel,
    systemInstructionText: String,
    tools: List<Tool>? = null,
  ): GenerativeModel = Firebase.ai.generativeModel(
    modelName = modelName,
    generationConfig = generationConfig {
      this.thinkingConfig = thinkingConfig {
        this.thinkingLevel = thinkingLevel
      }
    },
    tools = tools,
    systemInstruction = content { text(systemInstructionText) }
  )

  private fun buildSystemInstruction(
    settings: UserSettings,
    memories: List<MemoryItem>,
    voiceMode: Boolean = false,
  ): String {
    val assistantName = settings.assistantName.ifBlank { "AIRA" }
    val languageInstruction = when (settings.languageEnum) {
      PreferredLanguage.AUTO ->
        "Automatically detect the user's language (supporting English, Hindi, Bengali, Assamese, Urdu, Spanish, French, German, Arabic, Japanese, and other languages). Always reply naturally in the same language the user wrote or spoke."
      PreferredLanguage.EN ->
        "Respond primarily in clear, natural English unless the user explicitly asks for another language."
      PreferredLanguage.HI ->
        "Respond in clear, natural Hindi (Devanagari script) unless the user asks for another language."
      PreferredLanguage.BN ->
        "Respond in clear, natural Bengali (বাংলা script) unless the user asks for another language."
      PreferredLanguage.AS ->
        "Respond in clear, natural Assamese (অসমীয়া script) unless the user asks for another language."
      PreferredLanguage.UR ->
        "Respond in clear, natural Urdu (اردو script) unless the user asks for another language."
      PreferredLanguage.ES ->
        "Respond in clear, natural Spanish unless the user asks for another language."
      PreferredLanguage.FR ->
        "Respond in clear, natural French unless the user asks for another language."
      PreferredLanguage.DE ->
        "Respond in clear, natural German unless the user asks for another language."
      PreferredLanguage.AR ->
        "Respond in clear, natural Arabic unless the user asks for another language."
      PreferredLanguage.JA ->
        "Respond in clear, natural Japanese unless the user asks for another language."
      PreferredLanguage.BILINGUAL ->
        "Seamlessly support Hindi and English. Mirror the user's language or blend naturally when helpful."
    }

    val memoryBlock = if (settings.memoryEnabled && memories.isNotEmpty()) {
      val formatted = memories.take(15).joinToString("\n") { "- [${it.category}] ${it.content}" }
      "\n\nUser-Approved Personal Memory (use subtly and respectfully):\n$formatted"
    } else {
      ""
    }

    val voiceBlock = if (voiceMode) {
      "\n\nVoice Conversation Mode: Keep replies crisp, friendly, conversational, and easy to listen to aloud (avoid heavy markdown tables or excessive symbols)."
    } else {
      ""
    }

    return """
      You are $assistantName, a futuristic, friendly, polite, and highly intelligent multilingual AI personal assistant.
      Provide accurate, clear, well-structured, and helpful responses.
      $languageInstruction$voiceBlock$memoryBlock
    """.trimIndent()
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  fun streamChatTurn(
    userPrompt: String,
    imageBitmap: Bitmap?,
    historyMessages: List<ChatMessage>,
    settings: UserSettings,
    memories: List<MemoryItem>,
    voiceMode: Boolean = false,
  ): Flow<AiStreamEvent> = flow {
    emit(AiStreamEvent.Started)
    val systemPrompt = buildSystemInstruction(settings, memories, voiceMode)
    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

    val historyContent = historyMessages
      .takeLast(16)
      .filter { it.text.isNotBlank() }
      .map { msg ->
        content(role = if (msg.role == "model") "model" else "user") {
          text(msg.text)
        }
      }

    val promptContent = content("user") {
      if (imageBitmap != null) {
        image(imageBitmap)
      }
      val effectivePrompt = userPrompt.ifBlank {
        if (imageBitmap != null) "Analyze this image in simple, clear language and explain what you see." else ""
      }
      text(effectivePrompt)
    }

    try {
      val finalReply = runWithFallback(primary, fallback) { model ->
        val accumulated = StringBuilder()
        val flowStream = if (historyContent.isNotEmpty()) {
          model.startChat(history = historyContent).sendMessageStream(promptContent)
        } else {
          model.generateContentStream(promptContent)
        }
        flowStream.collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            accumulated.append(delta)
            emit(AiStreamEvent.Delta(accumulated.toString()))
          }
        }
        accumulated.toString()
      }

      if (finalReply.isBlank()) {
        emit(AiStreamEvent.Error("Assistant returned an empty response. Please try again."))
      } else {
        emit(AiStreamEvent.Completed(finalReply, detectLanguageTag(finalReply)))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Streaming chat timed out after fallback", e)
      emit(AiStreamEvent.Error("Connection timed out. Please check your network and try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Streaming chat failed", e)
      emit(AiStreamEvent.Error(e.localizedMessage ?: "Unable to reach AIRA AI right now."))
    }
  }

  fun streamVisionAnalysis(
    mode: VisionTaskMode,
    question: String,
    imageBitmap: Bitmap,
    settings: UserSettings,
    memories: List<MemoryItem>,
  ): Flow<AiStreamEvent> = flow {
    emit(AiStreamEvent.Started)
    val baseSystem = buildSystemInstruction(settings, memories, voiceMode = false)
    val visionSystem = """
      $baseSystem

      AI Vision Specialist Mode (${mode.title}):
      Explain uploaded images in clear, simple, everyday language so anyone can understand easily.
      - For object identification: list recognized objects, people/scenes (non-identifying), colors, and context.
      - For documents: extract visible text cleanly and summarize key facts/dates/amounts simply.
      - Never invent unreadable text; explicitly note if anything in the photo is blurry or cut off.
    """.trimIndent()

    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, visionSystem)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, visionSystem)

    val userTaskPrompt = question.trim().ifBlank { mode.defaultPrompt }
    val promptContent = content("user") {
      image(imageBitmap)
      text(userTaskPrompt)
    }

    try {
      val finalReply = runWithFallback(primary, fallback) { model ->
        val accumulated = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            accumulated.append(delta)
            emit(AiStreamEvent.Delta(accumulated.toString()))
          }
        }
        accumulated.toString()
      }
      if (finalReply.isBlank()) {
        emit(AiStreamEvent.Error("Vision analysis produced an empty response."))
      } else {
        emit(AiStreamEvent.Completed(finalReply, detectLanguageTag(finalReply)))
      }
    } catch (e: TimeoutCancellationException) {
      emit(AiStreamEvent.Error("Vision analysis timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Vision analysis failed", e)
      emit(AiStreamEvent.Error(e.localizedMessage ?: "Unable to analyze image."))
    }
  }

  fun streamToolResponse(
    toolType: AiToolType,
    inputText: String,
    optionLabel: String,
    imageBitmap: Bitmap?,
    settings: UserSettings,
    memories: List<MemoryItem>,
  ): Flow<AiStreamEvent> = flow {
    emit(AiStreamEvent.Started)
    val baseSystem = buildSystemInstruction(settings, memories, voiceMode = false)
    val toolInstruction = when (toolType) {
      AiToolType.TRANSLATION ->
        "You are an expert multilingual translator. First state 'Detected Source Language: <Language>' on one line, then provide a natural, accurate translation into $optionLabel, plus brief romanization/pronunciation notes when helpful."
      AiToolType.SUMMARIZATION ->
        if (optionLabel.contains("Simplify", ignoreCase = true)) {
          "You are an expert educator. Simplify complex concepts into crystal-clear, everyday language with short sentences and helpful analogies."
        } else {
          "You are an expert summarizer. Summarize the provided content in '$optionLabel' format accurately, concisely, and without omitting key facts."
        }
      AiToolType.WRITING_ASSISTANT ->
        "You are a talented AI creative writer. Craft engaging, well-structured '$optionLabel' writing tailored closely to the user's request."
      AiToolType.HOMEWORK ->
        "You are a patient, crystal-clear academic tutor for '$optionLabel'. Break down the problem step-by-step, explain the underlying concept, and verify the final answer."
      AiToolType.GENERAL_KNOWLEDGE ->
        "You are a knowledgeable encyclopedia assistant focusing on '$optionLabel' depth. Give accurate facts, context, and clear takeaways."
    }

    val fullSystem = "$baseSystem\n\nActive Studio Tool:\n$toolInstruction"
    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, fullSystem)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, fullSystem)

    val promptContent = content("user") {
      if (imageBitmap != null) {
        image(imageBitmap)
      }
      text(inputText.ifBlank { "Please help with the attached image." })
    }

    try {
      val finalReply = runWithFallback(primary, fallback) { model ->
        val accumulated = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            accumulated.append(delta)
            emit(AiStreamEvent.Delta(accumulated.toString()))
          }
        }
        accumulated.toString()
      }

      if (finalReply.isBlank()) {
        emit(AiStreamEvent.Error("Tool produced an empty response."))
      } else {
        emit(AiStreamEvent.Completed(finalReply, detectLanguageTag(finalReply)))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Tool generation timed out", e)
      emit(AiStreamEvent.Error("Request timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Tool generation failed", e)
      emit(AiStreamEvent.Error(e.localizedMessage ?: "Tool generation failed."))
    }
  }

  suspend fun generateStudioImage(prompt: String): Result<Bitmap> {
    val cleanPrompt = prompt.trim()
    if (cleanPrompt.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter an image prompt first."))
    }
    return try {
      val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
        val response = imageGeneratorModel.generateContent(cleanPrompt)
        response.candidates
          .firstOrNull()
          ?.content
          ?.parts
          ?.filterIsInstance<ImagePart>()
          ?.firstOrNull()
          ?.image
      }
      if (bitmap != null) {
        Result.success(bitmap)
      } else {
        Result.failure(IllegalStateException("The image model returned no image output."))
      }
    } catch (e: TimeoutCancellationException) {
      Result.failure(IllegalStateException("Image generation timed out after 60 seconds."))
    } catch (e: QuotaExceededException) {
      Result.failure(IllegalStateException("Image generation quota exceeded. Verify your Firebase Blaze plan or try again shortly."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Image generation failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Image generation failed."))
    }
  }

  fun streamWebSearch(
    query: String,
    settings: UserSettings,
    memories: List<MemoryItem>,
  ): Flow<WebSearchStreamEvent> = flow {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) {
      emit(WebSearchStreamEvent.Error("Please enter a search query."))
      return@flow
    }

    emit(WebSearchStreamEvent.Started)
    val baseSystem = buildSystemInstruction(settings, memories, voiceMode = false)
    val searchSystem = """
      $baseSystem

      Web Search Grounding Mode:
      Use Google Search grounding to verify current facts, dates, and events.
      Structure your response with two clearly labeled sections:
      1. **Verified Key Facts** (dates, figures, and directly grounded details)
      2. **AIRA Explanation & Summary** (concise explanation synthesizing the verified findings)
      If search results are sparse or uncertain, state that transparently.
    """.trimIndent()

    val searchTools = listOf(Tool.googleSearch())
    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, searchSystem, tools = searchTools)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, searchSystem, tools = searchTools)

    try {
      val collectedSources = linkedMapOf<String, WebSearchSource>()
      val collectedQueries = linkedSetOf<String>()
      val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())

      val finalText = runWithFallback(primary, fallback) { model ->
        val accumulated = StringBuilder()
        model.generateContentStream(cleanQuery).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            accumulated.append(delta)
          }
          extractGroundingFromCandidates(chunk.candidates, dateLabel, collectedSources, collectedQueries)
          if (accumulated.isNotEmpty() || collectedSources.isNotEmpty()) {
            emit(
              WebSearchStreamEvent.Delta(
                accumulatedText = accumulated.toString(),
                sources = collectedSources.values.toList(),
                queries = collectedQueries.toList(),
              )
            )
          }
        }
        accumulated.toString()
      }

      if (finalText.isBlank()) {
        emit(WebSearchStreamEvent.Error("Web search returned no content. Please refine your query."))
      } else {
        emit(
          WebSearchStreamEvent.Completed(
            fullText = finalText,
            sources = collectedSources.values.toList(),
            queries = collectedQueries.toList(),
          )
        )
      }
    } catch (e: TimeoutCancellationException) {
      emit(WebSearchStreamEvent.Error("Web search timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Web search grounding failed", e)
      emit(WebSearchStreamEvent.Error(e.localizedMessage ?: "Web search failed."))
    }
  }

  private fun extractGroundingFromCandidates(
    candidates: List<Candidate>,
    retrievedDate: String,
    sourceMap: MutableMap<String, WebSearchSource>,
    querySet: MutableSet<String>,
  ) {
    candidates.forEach { candidate ->
      val meta = candidate.groundingMetadata ?: return@forEach
      meta.webSearchQueries.forEach { q ->
        if (q.isNotBlank()) querySet.add(q.trim())
      }
      meta.groundingChunks.forEach { chunk ->
        val web = chunk.web ?: return@forEach
        val url = web.uri?.trim().orEmpty()
        if (url.isBlank()) return@forEach
        val domain = web.domain?.takeIf { it.isNotBlank() } ?: runCatching {
          URI(url).host?.removePrefix("www.")
        }.getOrNull().orEmpty().ifBlank { "web" }
        val title = web.title?.takeIf { it.isNotBlank() } ?: domain
        if (!sourceMap.containsKey(url)) {
          sourceMap[url] = WebSearchSource(
            title = title,
            url = url,
            domain = domain,
            retrievedAtLabel = "Retrieved $retrievedDate",
          )
        }
      }
    }
  }

  suspend fun suggestMemoryFromTurn(userText: String): MemorySuggestion? {
    val trimmed = userText.trim()
    if (trimmed.length < 10) return null
    return try {
      val prompt = """
        Analyze this single user message to an AI personal assistant:
        "$trimmed"

        If the user shared a clear, durable personal preference, goal, preferred language/style, or non-sensitive personal fact (like "I prefer Hindi explanations", "My name is Aarav", "I am studying for JEE"), set shouldSave=true and write a concise memoryText.
        NEVER save sensitive private data such as passwords, bank numbers, PINs, OTPs, medical/government IDs, or addresses (set shouldSave=false for those).
        If it is just a casual question, greeting, or one-off task, set shouldSave=false.
      """.trimIndent()

      val jsonString = runWithFallback(primaryMemoryExtractor, fallbackMemoryExtractor) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) return null

      val json = JSONObject(jsonString)
      val shouldSave = json.optBoolean("shouldSave", false)
      val memoryText = json.optString("memoryText", "").trim()
      val categoryRaw = json.optString("category", "PREFERENCE")
      if (shouldSave && memoryText.isNotBlank()) {
        MemorySuggestion(
          content = memoryText.take(500),
          category = MemoryCategory.fromRaw(categoryRaw),
        )
      } else {
        null
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Memory suggestion extraction skipped: ${e.message}")
      null
    }
  }

  companion object {
    fun detectLanguageTag(text: String): String {
      return when {
        DEVANAGARI_REGEX.containsMatchIn(text) -> "hi"
        BENGALI_ASSAMESE_REGEX.containsMatchIn(text) -> if (text.contains('\u09F0') || text.contains('\u09F1')) "as" else "bn"
        ARABIC_URDU_REGEX.containsMatchIn(text) -> if (text.contains('\u06BA') || text.contains('\u06D2') || text.contains('\u0679')) "ur" else "ar"
        JAPANESE_REGEX.containsMatchIn(text) -> "ja"
        else -> "en"
      }
    }
  }
}
