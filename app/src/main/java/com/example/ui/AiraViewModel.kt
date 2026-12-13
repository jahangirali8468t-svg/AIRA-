package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ImageUtils
import com.example.data.ai.GeminiAssistantRepository
import com.example.data.firebase.AiraFirestoreRepository
import com.example.data.model.AiStreamEvent
import com.example.data.model.AiToolType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationMode
import com.example.data.model.ImageGenUiState
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.MemorySuggestion
import com.example.data.model.PreferredLanguage
import com.example.data.model.StudioTab
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.data.model.VisionTaskMode
import com.example.data.model.WebSearchSource
import com.example.data.model.WebSearchStreamEvent
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AiraViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class ChatUiModel(
  val activeConversationId: String? = null,
  val isPrivateSession: Boolean = false,
  val messages: List<ChatMessage> = emptyList(),
  val streamingReply: String? = null,
  val isGenerating: Boolean = false,
  val errorMessage: String? = null,
  val attachedImage: Bitmap? = null,
  val pendingMemorySuggestion: MemorySuggestion? = null,
  val lastVoiceReply: String? = null,
)

data class VisionUiModel(
  val selectedMode: VisionTaskMode = VisionTaskMode.DESCRIBE_SIMPLE,
  val questionText: String = "",
  val selectedImage: Bitmap? = null,
  val outputText: String = "",
  val isAnalyzing: Boolean = false,
  val errorMessage: String? = null,
)

data class StudioUiModel(
  val activeTab: StudioTab = StudioTab.WRITING,
  val selectedOption: String = "Stories",
  val inputText: String = "",
  val outputText: String = "",
  val isRunning: Boolean = false,
  val errorMessage: String? = null,
  val imagePrompt: String = "",
  val imageGenState: ImageGenUiState = ImageGenUiState.Idle,
)

data class WebSearchUiModel(
  val query: String = "",
  val answerText: String = "",
  val sources: List<WebSearchSource> = emptyList(),
  val searchQueries: List<String> = emptyList(),
  val isSearching: Boolean = false,
  val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiraViewModel(
  private val firestoreRepo: AiraFirestoreRepository,
  val geminiRepo: GeminiAssistantRepository,
  val currentUserId: String,
) : ViewModel() {

  val settings: StateFlow<UserSettings> = firestoreRepo.observeUserSettings(currentUserId)
    .map { it ?: UserSettings(userId = currentUserId) }
    .catch { error ->
      unwrapFirestoreErrorOrRethrow(error, "observeUserSettings")
      emit(UserSettings(userId = currentUserId))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      initialValue = UserSettings(userId = currentUserId)
    )

  val conversationsState: StateFlow<UiState<List<Conversation>>> = firestoreRepo.observeConversations(currentUserId)
    .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
    .catch { error ->
      val msg = unwrapFirestoreErrorOrRethrow(error, "observeConversations")
      emit(UiState.Error(msg))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      initialValue = UiState.Loading
    )

  val memoriesState: StateFlow<UiState<List<MemoryItem>>> = firestoreRepo.observeMemories(currentUserId)
    .map<List<MemoryItem>, UiState<List<MemoryItem>>> { UiState.Success(it) }
    .catch { error ->
      val msg = unwrapFirestoreErrorOrRethrow(error, "observeMemories")
      emit(UiState.Error(msg))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      initialValue = UiState.Loading
    )

  private val _activeConversationId = MutableStateFlow<String?>(null)
  private val _isPrivateSession = MutableStateFlow(false)
  private val _privateMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
  private val _streamingReply = MutableStateFlow<String?>(null)
  private val _isGenerating = MutableStateFlow(false)
  private val _chatError = MutableStateFlow<String?>(null)
  private val _attachedImage = MutableStateFlow<Bitmap?>(null)
  private val _pendingMemorySuggestion = MutableStateFlow<MemorySuggestion?>(null)
  private val _lastVoiceReply = MutableStateFlow<String?>(null)
  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _visionState = MutableStateFlow(VisionUiModel())
  val visionState: StateFlow<VisionUiModel> = _visionState.asStateFlow()

  private val _studioState = MutableStateFlow(StudioUiModel())
  val studioState: StateFlow<StudioUiModel> = _studioState.asStateFlow()

  private val _webSearchState = MutableStateFlow(WebSearchUiModel())
  val webSearchState: StateFlow<WebSearchUiModel> = _webSearchState.asStateFlow()

  private var chatJob: Job? = null
  private var visionJob: Job? = null
  private var studioJob: Job? = null
  private var imageGenJob: Job? = null
  private var searchJob: Job? = null

  private val cloudMessagesFlow = _activeConversationId.flatMapLatest { convId ->
    if (convId.isNullOrBlank()) {
      flowOf(emptyList())
    } else {
      firestoreRepo.observeMessages(currentUserId, convId)
        .catch { error ->
          val msg = unwrapFirestoreErrorOrRethrow(error, "observeMessages")
          _chatError.value = msg
          emit(emptyList())
        }
    }
  }

  val chatState: StateFlow<ChatUiModel> = combine(
    _activeConversationId,
    _isPrivateSession,
    cloudMessagesFlow,
    _privateMessages,
    _streamingReply,
    _isGenerating,
    _chatError,
    _attachedImage,
    _pendingMemorySuggestion,
    _lastVoiceReply,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    ChatUiModel(
      activeConversationId = values[0] as String?,
      isPrivateSession = values[1] as Boolean,
      messages = if ((values[1] as Boolean) || (values[0] as String?).isNullOrBlank()) {
        values[3] as List<ChatMessage>
      } else {
        values[2] as List<ChatMessage>
      },
      streamingReply = values[4] as String?,
      isGenerating = values[5] as Boolean,
      errorMessage = values[6] as String?,
      attachedImage = values[7] as Bitmap?,
      pendingMemorySuggestion = values[8] as MemorySuggestion?,
      lastVoiceReply = values[9] as String?,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
    initialValue = ChatUiModel()
  )

  init {
    viewModelScope.launch {
      firestoreRepo.ensureDefaultSettings(currentUserId)
    }
  }

  private fun unwrapFirestoreErrorOrRethrow(error: Throwable, tagOp: String): String {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val root = firestoreError ?: error
    Log.w(TAG, "Error in $tagOp", root)
    return root.localizedMessage ?: "Failed to sync data."
  }

  fun attachImage(bitmap: Bitmap?) {
    _attachedImage.value = bitmap
  }

  fun clearChatError() {
    _chatError.value = null
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun startNewConversation(privateMode: Boolean = false) {
    chatJob?.cancel()
    _activeConversationId.value = null
    _isPrivateSession.value = privateMode
    _privateMessages.value = emptyList()
    _streamingReply.value = null
    _isGenerating.value = false
    _chatError.value = null
    _attachedImage.value = null
    _pendingMemorySuggestion.value = null
  }

  fun togglePrivateSession() {
    val nextPrivate = !_isPrivateSession.value
    startNewConversation(privateMode = nextPrivate)
    _statusBanner.value = if (nextPrivate) {
      "Private Mode enabled — messages stay on device for this session only."
    } else {
      "Standard cloud sync enabled."
    }
  }

  fun selectConversation(conversationId: String) {
    chatJob?.cancel()
    _isPrivateSession.value = false
    _privateMessages.value = emptyList()
    _activeConversationId.value = conversationId
    _streamingReply.value = null
    _isGenerating.value = false
    _chatError.value = null
    _attachedImage.value = null
  }

  fun stopGeneration() {
    chatJob?.cancel()
    _isGenerating.value = false
    _streamingReply.value = null
  }

  fun regenerateLastResponse() {
    if (_isGenerating.value) return
    val currentMessages = chatState.value.messages
    val lastUserIndex = currentMessages.indexOfLast { it.role == "user" }
    if (lastUserIndex < 0) return

    val lastUserMsg = currentMessages[lastUserIndex]
    val priorHistory = currentMessages.take(lastUserIndex)
    val currentSettings = settings.value
    val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
    val usePrivate = _isPrivateSession.value || !currentSettings.saveHistoryEnabled
    val targetConvId = _activeConversationId.value

    _chatError.value = null
    _isGenerating.value = true
    _streamingReply.value = ""

    chatJob = viewModelScope.launch {
      geminiRepo.streamChatTurn(
        userPrompt = lastUserMsg.text,
        imageBitmap = null,
        historyMessages = priorHistory,
        settings = currentSettings,
        memories = memories,
        voiceMode = false,
      ).collect { event ->
        when (event) {
          is AiStreamEvent.Started -> _isGenerating.value = true
          is AiStreamEvent.Delta -> _streamingReply.value = event.accumulatedText
          is AiStreamEvent.Completed -> {
            _streamingReply.value = null
            _isGenerating.value = false
            if (!usePrivate && !targetConvId.isNullOrBlank()) {
              firestoreRepo.addMessage(
                userId = currentUserId,
                conversationId = targetConvId,
                role = "model",
                text = event.fullText,
                hasImage = false,
                detectedLanguage = event.detectedLanguage,
              )
              firestoreRepo.updateConversationSummary(
                userId = currentUserId,
                conversationId = targetConvId,
                lastMessagePreview = event.fullText,
                messageCount = (currentMessages.size + 1).toLong(),
              )
            } else {
              val localModelMsg = ChatMessage(
                id = "local_regen_${System.currentTimeMillis()}",
                userId = currentUserId,
                conversationId = "private",
                role = "model",
                text = event.fullText,
                hasImage = false,
                detectedLanguage = event.detectedLanguage,
                createdAt = Timestamp.now(),
              )
              _privateMessages.value = _privateMessages.value + localModelMsg
            }
          }
          is AiStreamEvent.Error -> {
            _streamingReply.value = null
            _isGenerating.value = false
            _chatError.value = event.message
          }
        }
      }
    }
  }

  fun sendMessage(
    rawPrompt: String,
    isVoiceTurn: Boolean = false,
    onVoiceReplyReady: ((String) -> Unit)? = null,
  ) {
    val image = _attachedImage.value
    val prompt = rawPrompt.trim()
    if (prompt.isEmpty() && image == null) return
    if (_isGenerating.value) return

    val currentSettings = settings.value
    val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
    val usePrivate = _isPrivateSession.value || !currentSettings.saveHistoryEnabled
    val historySnapshot = chatState.value.messages
    val effectiveText = prompt.ifBlank { "Analyze this image in simple language and explain what you see." }

    _attachedImage.value = null
    _chatError.value = null
    _isGenerating.value = true
    _streamingReply.value = ""

    chatJob = viewModelScope.launch {
      var targetConvId = _activeConversationId.value

      if (!usePrivate) {
        if (targetConvId.isNullOrBlank()) {
          val mode = when {
            isVoiceTurn -> ConversationMode.VOICE
            image != null -> ConversationMode.VISION
            else -> ConversationMode.CHAT
          }
          val initialTitle = effectiveText.take(48).let {
            if (effectiveText.length > 48) "$it…" else it
          }
          val created = firestoreRepo.createConversation(
            userId = currentUserId,
            title = initialTitle,
            preview = effectiveText,
            mode = mode,
          )
          created.onSuccess { newId ->
            targetConvId = newId
            _activeConversationId.value = newId
          }.onFailure { err ->
            _chatError.value = err.localizedMessage ?: "Failed to create conversation."
            _isGenerating.value = false
            _streamingReply.value = null
            return@launch
          }
        }

        val convIdNonNull = targetConvId!!
        val userLang = GeminiAssistantRepository.detectLanguageTag(effectiveText)
        firestoreRepo.addMessage(
          userId = currentUserId,
          conversationId = convIdNonNull,
          role = "user",
          text = effectiveText,
          hasImage = image != null,
          detectedLanguage = userLang,
        ).onFailure { err ->
          _chatError.value = err.localizedMessage ?: "Failed to save message."
        }
      } else {
        val localUserMsg = ChatMessage(
          id = "local_${System.currentTimeMillis()}",
          userId = currentUserId,
          conversationId = "private",
          role = "user",
          text = effectiveText,
          hasImage = image != null,
          detectedLanguage = GeminiAssistantRepository.detectLanguageTag(effectiveText),
          createdAt = Timestamp.now(),
        )
        _privateMessages.value = _privateMessages.value + localUserMsg
      }

      if (currentSettings.memoryEnabled && !_isPrivateSession.value && prompt.length >= 12) {
        launch {
          val suggestion = geminiRepo.suggestMemoryFromTurn(prompt)
          if (suggestion != null) {
            val existingMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
            val isDuplicate = existingMemories.any {
              it.content.equals(suggestion.content, ignoreCase = true)
            }
            if (!isDuplicate) {
              _pendingMemorySuggestion.value = suggestion
            }
          }
        }
      }

      geminiRepo.streamChatTurn(
        userPrompt = effectiveText,
        imageBitmap = image,
        historyMessages = historySnapshot,
        settings = currentSettings,
        memories = memories,
        voiceMode = isVoiceTurn,
      ).collect { event ->
        when (event) {
          is AiStreamEvent.Started -> _isGenerating.value = true
          is AiStreamEvent.Delta -> _streamingReply.value = event.accumulatedText
          is AiStreamEvent.Completed -> {
            _streamingReply.value = null
            _isGenerating.value = false
            if (isVoiceTurn) {
              _lastVoiceReply.value = event.fullText
              onVoiceReplyReady?.invoke(event.fullText)
            }
            if (!usePrivate && !targetConvId.isNullOrBlank()) {
              firestoreRepo.addMessage(
                userId = currentUserId,
                conversationId = targetConvId!!,
                role = "model",
                text = event.fullText,
                hasImage = false,
                detectedLanguage = event.detectedLanguage,
              )
              val nextCount = (historySnapshot.size + 2).toLong()
              firestoreRepo.updateConversationSummary(
                userId = currentUserId,
                conversationId = targetConvId!!,
                lastMessagePreview = event.fullText,
                messageCount = nextCount,
              )
            } else {
              val localModelMsg = ChatMessage(
                id = "local_model_${System.currentTimeMillis()}",
                userId = currentUserId,
                conversationId = "private",
                role = "model",
                text = event.fullText,
                hasImage = false,
                detectedLanguage = event.detectedLanguage,
                createdAt = Timestamp.now(),
              )
              _privateMessages.value = _privateMessages.value + localModelMsg
            }
          }
          is AiStreamEvent.Error -> {
            _streamingReply.value = null
            _isGenerating.value = false
            _chatError.value = event.message
          }
        }
      }
    }
  }

  // Vision
  fun selectVisionMode(mode: VisionTaskMode) {
    _visionState.value = _visionState.value.copy(selectedMode = mode, errorMessage = null)
  }

  fun updateVisionQuestion(text: String) {
    _visionState.value = _visionState.value.copy(questionText = text, errorMessage = null)
  }

  fun setVisionImage(bitmap: Bitmap?) {
    _visionState.value = _visionState.value.copy(selectedImage = bitmap, errorMessage = null)
  }

  fun analyzeVisionImage() {
    val state = _visionState.value
    val bitmap = state.selectedImage ?: run {
      _visionState.value = state.copy(errorMessage = "Please upload or capture an image first.")
      return
    }
    if (state.isAnalyzing) return

    val currentSettings = settings.value
    val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()

    visionJob?.cancel()
    _visionState.value = state.copy(isAnalyzing = true, outputText = "", errorMessage = null)

    visionJob = viewModelScope.launch {
      geminiRepo.streamVisionAnalysis(
        mode = state.selectedMode,
        question = state.questionText,
        imageBitmap = bitmap,
        settings = currentSettings,
        memories = memories,
      ).collect { event ->
        when (event) {
          is AiStreamEvent.Started -> _visionState.value = _visionState.value.copy(isAnalyzing = true)
          is AiStreamEvent.Delta -> _visionState.value = _visionState.value.copy(outputText = event.accumulatedText)
          is AiStreamEvent.Completed -> _visionState.value = _visionState.value.copy(
            isAnalyzing = false,
            outputText = event.fullText,
          )
          is AiStreamEvent.Error -> _visionState.value = _visionState.value.copy(
            isAnalyzing = false,
            errorMessage = event.message,
          )
        }
      }
    }
  }

  fun saveVisionToHistory() {
    val state = _visionState.value
    if (state.outputText.isBlank() || !settings.value.saveHistoryEnabled) return
    saveGeneratedSessionToHistory(
      title = "Vision: ${state.selectedMode.title}",
      userText = state.questionText.ifBlank { state.selectedMode.defaultPrompt },
      modelText = state.outputText,
      mode = ConversationMode.VISION,
      hasImage = true,
      toolTag = state.selectedMode.name,
    )
  }

  // Creative Studio
  fun selectStudioTab(tab: StudioTab) {
    val defaultOption = when (tab) {
      StudioTab.IMAGE_GEN -> "Futuristic Anime"
      StudioTab.WRITING -> "Stories"
      StudioTab.SUMMARIZER -> "Bullet Points"
      StudioTab.TRANSLATOR -> "Hindi"
    }
    _studioState.value = _studioState.value.copy(
      activeTab = tab,
      selectedOption = defaultOption,
      errorMessage = null,
    )
  }

  fun updateStudioOption(option: String) {
    _studioState.value = _studioState.value.copy(selectedOption = option)
  }

  fun updateStudioInput(text: String) {
    _studioState.value = _studioState.value.copy(inputText = text, errorMessage = null)
  }

  fun updateStudioImagePrompt(prompt: String) {
    _studioState.value = _studioState.value.copy(imagePrompt = prompt)
  }

  fun generateStudioImage() {
    val prompt = _studioState.value.imagePrompt.trim()
    if (prompt.isBlank()) {
      _studioState.value = _studioState.value.copy(
        imageGenState = ImageGenUiState.Error("Please enter a prompt to generate an image.")
      )
      return
    }
    if (_studioState.value.imageGenState is ImageGenUiState.Loading) return

    imageGenJob?.cancel()
    _studioState.value = _studioState.value.copy(imageGenState = ImageGenUiState.Loading)
    imageGenJob = viewModelScope.launch {
      val result = geminiRepo.generateStudioImage(prompt)
      result.onSuccess { bmp ->
        _studioState.value = _studioState.value.copy(
          imageGenState = ImageGenUiState.Success(bitmap = bmp, prompt = prompt)
        )
      }.onFailure { err ->
        _studioState.value = _studioState.value.copy(
          imageGenState = ImageGenUiState.Error(err.localizedMessage ?: "Image generation failed.")
        )
      }
    }
  }

  fun saveGeneratedStudioImage(context: Context) {
    val current = _studioState.value.imageGenState
    if (current !is ImageGenUiState.Success) return
    viewModelScope.launch {
      ImageUtils.saveBitmapToGallery(context, current.bitmap)
        .onSuccess {
          _studioState.value = _studioState.value.copy(
            imageGenState = current.copy(savedToGallery = true)
          )
          _statusBanner.value = "Image saved to Pictures/AIRA AI."
        }
        .onFailure { err ->
          _statusBanner.value = err.localizedMessage ?: "Failed to save generated image."
        }
    }
  }

  fun runStudioTextTool() {
    val state = _studioState.value
    if (state.activeTab == StudioTab.IMAGE_GEN) return
    if (state.inputText.isBlank()) {
      _studioState.value = state.copy(errorMessage = "Please enter text first.")
      return
    }
    if (state.isRunning) return

    val mappedTool = when (state.activeTab) {
      StudioTab.WRITING -> AiToolType.WRITING_ASSISTANT
      StudioTab.SUMMARIZER -> AiToolType.SUMMARIZATION
      StudioTab.TRANSLATOR -> AiToolType.TRANSLATION
      StudioTab.IMAGE_GEN -> AiToolType.TRANSLATION
    }

    val currentSettings = settings.value
    val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()

    studioJob?.cancel()
    _studioState.value = state.copy(isRunning = true, outputText = "", errorMessage = null)

    studioJob = viewModelScope.launch {
      geminiRepo.streamToolResponse(
        toolType = mappedTool,
        inputText = state.inputText,
        optionLabel = state.selectedOption,
        imageBitmap = null,
        settings = currentSettings,
        memories = memories,
      ).collect { event ->
        when (event) {
          is AiStreamEvent.Started -> _studioState.value = _studioState.value.copy(isRunning = true)
          is AiStreamEvent.Delta -> _studioState.value = _studioState.value.copy(outputText = event.accumulatedText)
          is AiStreamEvent.Completed -> _studioState.value = _studioState.value.copy(
            isRunning = false,
            outputText = event.fullText,
          )
          is AiStreamEvent.Error -> _studioState.value = _studioState.value.copy(
            isRunning = false,
            errorMessage = event.message,
          )
        }
      }
    }
  }

  fun saveStudioToHistory() {
    val state = _studioState.value
    if (state.outputText.isBlank() || !settings.value.saveHistoryEnabled) return
    saveGeneratedSessionToHistory(
      title = "${state.activeTab.title}: ${state.inputText.take(36)}",
      userText = state.inputText,
      modelText = state.outputText,
      mode = ConversationMode.STUDIO,
      hasImage = false,
      toolTag = state.activeTab.name,
    )
  }

  // Web Search Grounding
  fun updateSearchQuery(query: String) {
    _webSearchState.value = _webSearchState.value.copy(query = query, errorMessage = null)
  }

  fun runWebSearch() {
    val state = _webSearchState.value
    if (state.query.isBlank()) {
      _webSearchState.value = state.copy(errorMessage = "Please enter a query to search the web.")
      return
    }
    if (state.isSearching) return

    val currentSettings = settings.value
    val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()

    searchJob?.cancel()
    _webSearchState.value = state.copy(
      isSearching = true,
      answerText = "",
      sources = emptyList(),
      searchQueries = emptyList(),
      errorMessage = null,
    )

    searchJob = viewModelScope.launch {
      geminiRepo.streamWebSearch(
        query = state.query,
        settings = currentSettings,
        memories = memories,
      ).collect { event ->
        when (event) {
          is WebSearchStreamEvent.Started -> {
            _webSearchState.value = _webSearchState.value.copy(isSearching = true)
          }
          is WebSearchStreamEvent.Delta -> {
            _webSearchState.value = _webSearchState.value.copy(
              answerText = event.accumulatedText,
              sources = event.sources,
              searchQueries = event.queries,
            )
          }
          is WebSearchStreamEvent.Completed -> {
            _webSearchState.value = _webSearchState.value.copy(
              isSearching = false,
              answerText = event.fullText,
              sources = event.sources,
              searchQueries = event.queries,
            )
          }
          is WebSearchStreamEvent.Error -> {
            _webSearchState.value = _webSearchState.value.copy(
              isSearching = false,
              errorMessage = event.message,
            )
          }
        }
      }
    }
  }

  fun saveWebSearchToHistory() {
    val state = _webSearchState.value
    if (state.answerText.isBlank() || !settings.value.saveHistoryEnabled) return
    saveGeneratedSessionToHistory(
      title = "Search: ${state.query.take(36)}",
      userText = state.query,
      modelText = state.answerText,
      mode = ConversationMode.SEARCH,
      hasImage = false,
      toolTag = "WEB_SEARCH",
    )
  }

  private fun saveGeneratedSessionToHistory(
    title: String,
    userText: String,
    modelText: String,
    mode: ConversationMode,
    hasImage: Boolean,
    toolTag: String,
  ) {
    viewModelScope.launch {
      val convRes = firestoreRepo.createConversation(
        userId = currentUserId,
        title = title,
        preview = modelText,
        mode = mode,
      )
      convRes.onSuccess { convId ->
        firestoreRepo.addMessage(
          userId = currentUserId,
          conversationId = convId,
          role = "user",
          text = userText,
          hasImage = hasImage,
          toolTag = toolTag,
        )
        firestoreRepo.addMessage(
          userId = currentUserId,
          conversationId = convId,
          role = "model",
          text = modelText,
          hasImage = false,
          detectedLanguage = GeminiAssistantRepository.detectLanguageTag(modelText),
          toolTag = toolTag,
        )
        firestoreRepo.updateConversationSummary(
          userId = currentUserId,
          conversationId = convId,
          lastMessagePreview = modelText,
          messageCount = 2L,
        )
        _statusBanner.value = "Saved to Chat History."
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Could not save output."
      }
    }
  }

  // Memory Management
  fun approvePendingMemory() {
    val suggestion = _pendingMemorySuggestion.value ?: return
    _pendingMemorySuggestion.value = null
    viewModelScope.launch {
      firestoreRepo.addApprovedMemory(
        userId = currentUserId,
        content = suggestion.content,
        category = suggestion.category,
      ).onSuccess {
        _statusBanner.value = "Saved to ${settings.value.assistantName}'s memory."
      }.onFailure { err ->
        _statusBanner.value = err.localizedMessage ?: "Failed to save memory."
      }
    }
  }

  fun dismissPendingMemory() {
    _pendingMemorySuggestion.value = null
  }

  fun addManualMemory(content: String, category: MemoryCategory) {
    if (content.isBlank()) return
    viewModelScope.launch {
      firestoreRepo.addApprovedMemory(currentUserId, content, category)
        .onSuccess { _statusBanner.value = "Memory saved." }
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save memory." }
    }
  }

  fun updateMemory(memoryId: String, content: String, category: MemoryCategory) {
    if (content.isBlank()) return
    viewModelScope.launch {
      firestoreRepo.updateMemory(currentUserId, memoryId, content, category)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update memory." }
    }
  }

  fun deleteMemory(memoryId: String) {
    viewModelScope.launch {
      firestoreRepo.deleteMemory(currentUserId, memoryId)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete memory." }
    }
  }

  fun clearAllMemories() {
    viewModelScope.launch {
      firestoreRepo.clearAllMemories(currentUserId)
        .onSuccess { _statusBanner.value = "All saved memories cleared." }
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to clear memories." }
    }
  }

  // Conversation History Management
  fun renameConversation(conversationId: String, newTitle: String) {
    if (newTitle.isBlank()) return
    viewModelScope.launch {
      firestoreRepo.renameConversation(currentUserId, conversationId, newTitle)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to rename chat." }
    }
  }

  fun deleteConversation(conversationId: String) {
    viewModelScope.launch {
      if (_activeConversationId.value == conversationId) {
        startNewConversation(privateMode = _isPrivateSession.value)
      }
      firestoreRepo.deleteConversation(currentUserId, conversationId)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete chat." }
    }
  }

  fun clearAllConversations() {
    viewModelScope.launch {
      startNewConversation(privateMode = _isPrivateSession.value)
      firestoreRepo.clearAllConversations(currentUserId)
        .onSuccess { _statusBanner.value = "Chat history cleared." }
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to clear history." }
    }
  }

  // Personalization & Settings
  fun updateAssistantName(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, assistantName = name)
        .onSuccess { _statusBanner.value = "Assistant renamed to ${name.trim().take(30)}." }
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save name." }
    }
  }

  fun updateLanguage(language: PreferredLanguage) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, preferredLanguage = language)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update language." }
    }
  }

  fun updateVoice(voiceName: String) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, selectedVoiceName = voiceName)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update voice." }
    }
  }

  fun updateSpeechRate(rate: Double) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, speechRate = rate)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update speech rate." }
    }
  }

  fun updateThemeMode(themeMode: ThemeMode) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, themeMode = themeMode)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update theme." }
    }
  }

  fun updateMemoryEnabled(enabled: Boolean) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, memoryEnabled = enabled)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update memory preference." }
    }
  }

  fun updateSaveHistoryEnabled(enabled: Boolean) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, saveHistoryEnabled = enabled)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update privacy setting." }
    }
  }

  fun updateNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      firestoreRepo.updateSettings(currentUserId, notificationsEnabled = enabled)
        .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update notifications." }
    }
  }
}
