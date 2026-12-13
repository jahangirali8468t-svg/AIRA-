package com.example.data.model

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PreferredLanguage(
  val label: String,
  val shortCode: String,
  val bcp47Tag: String,
) {
  AUTO("Auto-Detect", "AUTO", "en-IN"),
  EN("English", "EN", "en-US"),
  HI("Hindi (हिन्दी)", "HI", "hi-IN"),
  BN("Bengali (বাংলা)", "BN", "bn-IN"),
  AS("Assamese (অসমীয়া)", "AS", "as-IN"),
  UR("Urdu (اردو)", "UR", "ur-PK"),
  ES("Spanish (Español)", "ES", "es-ES"),
  FR("French (Français)", "FR", "fr-FR"),
  DE("German (Deutsch)", "DE", "de-DE"),
  AR("Arabic (العربية)", "AR", "ar-SA"),
  JA("Japanese (日本語)", "JA", "ja-JP"),
  BILINGUAL("Bilingual (HI + EN)", "BI", "en-IN");

  companion object {
    fun fromRaw(raw: String?): PreferredLanguage =
      entries.firstOrNull { it.name == raw } ?: AUTO
  }
}

enum class ThemeMode(val label: String) {
  DARK("Futuristic Dark"),
  LIGHT("Daylight Light"),
  SYSTEM("Follow System");

  companion object {
    fun fromRaw(raw: String?): ThemeMode =
      entries.firstOrNull { it.name == raw } ?: DARK
  }
}

enum class ConversationMode {
  CHAT,
  VOICE,
  VISION,
  STUDIO,
  TOOL,
  SEARCH;

  companion object {
    fun fromRaw(raw: String?): ConversationMode =
      entries.firstOrNull { it.name == raw } ?: CHAT
  }
}

enum class MemoryCategory(val label: String) {
  PREFERENCE("Preference"),
  FACT("Personal Fact"),
  GOAL("Goal"),
  LANGUAGE("Language");

  companion object {
    fun fromRaw(raw: String?): MemoryCategory =
      entries.firstOrNull { it.name == raw } ?: PREFERENCE
  }
}

enum class VisionTaskMode(
  val title: String,
  val subtitle: String,
  val defaultPrompt: String,
) {
  DESCRIBE_SIMPLE(
    title = "Simple Explain",
    subtitle = "Explain the entire photo clearly in simple, friendly words",
    defaultPrompt = "Explain what is shown in this image in simple, easy-to-understand language.",
  ),
  IDENTIFY_OBJECTS(
    title = "Objects & Labels",
    subtitle = "Identify every main object, landmark, brand, or item visible",
    defaultPrompt = "Identify all key objects, items, and notable details in this image and explain them simply.",
  ),
  DOCUMENT_OCR(
    title = "Read Text / Docs",
    subtitle = "Extract text from notes, receipts, slides, or documents",
    defaultPrompt = "Extract all readable text accurately, then explain what this document means in simple language.",
  ),
  CUSTOM_QA(
    title = "Ask Question",
    subtitle = "Ask AIRA anything specific about the uploaded image",
    defaultPrompt = "Answer the user's question about this image clearly and simply.",
  ),
}

enum class StudioTab(val title: String) {
  IMAGE_GEN("AI Image"),
  WRITING("AI Writing"),
  SUMMARIZER("Summarizer"),
  TRANSLATOR("Translator"),
}

enum class AiToolType(
  val title: String,
  val subtitle: String,
  val placeholder: String,
  val supportsImage: Boolean = false,
) {
  TRANSLATION(
    title = "AI Translator",
    subtitle = "Instant multilingual translation with automatic language detection",
    placeholder = "Enter text to translate into any supported language...",
  ),
  SUMMARIZATION(
    title = "AI Summarizer",
    subtitle = "Summarize long articles or simplify complex concepts",
    placeholder = "Paste notes, an article, or difficult text to summarize or simplify...",
  ),
  WRITING_ASSISTANT(
    title = "AI Writing",
    subtitle = "Write stories, emails, social captions, ideas, and articles",
    placeholder = "Describe what you want to write (topic, length, audience, key details)...",
  ),
  HOMEWORK(
    title = "Homework Tutor",
    subtitle = "Step-by-step explanations for math, science, coding, and essays",
    placeholder = "Type a question or attach a photo of your homework problem...",
    supportsImage = true,
  ),
  GENERAL_KNOWLEDGE(
    title = "General Knowledge",
    subtitle = "Clear explanations, facts, comparisons, and study breakdowns",
    placeholder = "Ask about science, history, tech, or any topic...",
  ),
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
  @DocumentId val id: String = "",
  val userId: String = "",
  val assistantName: String = "AIRA",
  val preferredLanguage: String = PreferredLanguage.AUTO.name,
  val selectedVoiceName: String? = null,
  val speechRate: Double = 1.0,
  val themeMode: String = ThemeMode.DARK.name,
  val memoryEnabled: Boolean = true,
  val saveHistoryEnabled: Boolean = true,
  val notificationsEnabled: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val languageEnum: PreferredLanguage
    get() = PreferredLanguage.fromRaw(preferredLanguage)

  val themeEnum: ThemeMode
    get() = ThemeMode.fromRaw(themeMode)
}

@Keep
@IgnoreExtraProperties
data class Conversation(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "New Conversation",
  val lastMessagePreview: String = "",
  val mode: String = ConversationMode.CHAT.name,
  val messageCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val modeEnum: ConversationMode
    get() = ConversationMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val userId: String = "",
  val conversationId: String = "",
  val role: String = "user",
  val text: String = "",
  val hasImage: Boolean = false,
  val detectedLanguage: String? = null,
  val toolTag: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val content: String = "",
  val category: String = MemoryCategory.PREFERENCE.name,
  val approved: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val categoryEnum: MemoryCategory
    get() = MemoryCategory.fromRaw(category)
}

data class MemorySuggestion(
  val content: String,
  val category: MemoryCategory,
)

data class WebSearchSource(
  val title: String,
  val url: String,
  val domain: String,
  val retrievedAtLabel: String,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamEvent {
  data object Started : AiStreamEvent
  data class Delta(val accumulatedText: String) : AiStreamEvent
  data class Completed(val fullText: String, val detectedLanguage: String) : AiStreamEvent
  data class Error(val message: String) : AiStreamEvent
}

sealed interface WebSearchStreamEvent {
  data object Started : WebSearchStreamEvent
  data class Delta(
    val accumulatedText: String,
    val sources: List<WebSearchSource> = emptyList(),
    val queries: List<String> = emptyList(),
  ) : WebSearchStreamEvent
  data class Completed(
    val fullText: String,
    val sources: List<WebSearchSource>,
    val queries: List<String>,
  ) : WebSearchStreamEvent
  data class Error(val message: String) : WebSearchStreamEvent
}

sealed interface ImageGenUiState {
  data object Idle : ImageGenUiState
  data object Loading : ImageGenUiState
  data class Success(
    val bitmap: Bitmap,
    val prompt: String,
    val savedToGallery: Boolean = false,
  ) : ImageGenUiState
  data class Error(val message: String) : ImageGenUiState
}
