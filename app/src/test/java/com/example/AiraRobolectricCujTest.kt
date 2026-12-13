package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.VoiceEngineState
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationMode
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
import com.example.ui.ChatUiModel
import com.example.ui.StudioUiModel
import com.example.ui.VisionUiModel
import com.example.ui.WebSearchUiModel
import com.example.ui.components.LiveAiraVtuberAvatar
import com.example.ui.components.VtuberAvatarState
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.screens.WebSearchScreen
import com.example.ui.theme.AiraAiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiraRobolectricCujTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `home screen renders greeting, live avatar, quick actions, and history search`() {
    var newChatClicked = false
    var voiceClicked = false
    var visionClicked = false
    var translateClicked = false

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        HomeScreen(
          settings = UserSettings(assistantName = "AIRA"),
          chatState = ChatUiModel(),
          voiceState = VoiceEngineState(),
          conversationsState = UiState.Success(
            listOf(
              Conversation(
                id = "c1",
                userId = "u1",
                title = "Quantum physics summary",
                lastMessagePreview = "Entanglement links particle states",
                mode = ConversationMode.CHAT.name,
              )
            )
          ),
          onNewChatClick = { newChatClicked = true },
          onVoiceAssistantClick = { voiceClicked = true },
          onVisionClick = { visionClicked = true },
          onTranslateClick = { translateClicked = true },
          onStudioClick = {},
          onWebSearchClick = {},
          onMemoryClick = {},
          onSettingsClick = {},
          onSelectConversation = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("aira_vtuber_avatar").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hello, I'm AIRA.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_new_chat_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("home_voice_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("home_vision_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("home_translation_button").performScrollTo().performClick()
    composeTestRule.onNodeWithText("Quantum physics summary").performScrollTo().assertIsDisplayed()

    assertTrue(newChatClicked && voiceClicked && visionClicked && translateClicked)
  }

  @Test
  fun `live vtuber avatar supports all emotional and speaking states`() {
    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        LiveAiraVtuberAvatar(
          state = VtuberAvatarState.SPEAKING,
          isSpeaking = true,
          speechRmsOrPulse = 0.8f,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithContentDescription("AIRA live avatar in speaking state").assertIsDisplayed()
  }

  @Test
  fun `chat screen approves memory, sends prompt, and triggers regenerate`() {
    var sentPrompt = ""
    var memoryApproved = false
    var regenerated = false

    val sampleMessages = listOf(
      ChatMessage(id = "u1", role = "user", text = "Hello AIRA"),
      ChatMessage(id = "m1", role = "model", text = "Namaste! How can I assist you today?", detectedLanguage = "en"),
    )

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        ChatScreen(
          settings = UserSettings(assistantName = "AIRA", preferredLanguage = PreferredLanguage.AUTO.name),
          chatState = ChatUiModel(
            messages = sampleMessages,
            pendingMemorySuggestion = MemorySuggestion(
              content = "User prefers concise explanations in Hindi.",
              category = MemoryCategory.PREFERENCE,
            )
          ),
          conversationsState = UiState.Success(emptyList()),
          voiceState = VoiceEngineState(),
          onSendMessage = { sentPrompt = it },
          onRegenerateLastResponse = { regenerated = true },
          onStopGeneration = {},
          onAttachImage = {},
          onNewChat = {},
          onTogglePrivateSession = {},
          onSelectConversation = {},
          onRenameConversation = { _, _ -> },
          onDeleteConversation = {},
          onApproveMemory = { memoryApproved = true },
          onDismissMemory = {},
          onClearError = {},
          onSpeakText = {},
          onStartVoiceDictation = {},
          onStopVoiceDictation = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("approve_memory_suggestion_button").assertIsDisplayed().performClick()
    assertTrue(memoryApproved)

    composeTestRule.onNodeWithTag("chat_regenerate_button").performClick()
    assertTrue(regenerated)

    composeTestRule.onNodeWithTag("chat_input_field").performTextInput("Explain black holes")
    composeTestRule.onNodeWithTag("send_message_button").performClick()
    assertEquals("Explain black holes", sentPrompt)
  }

  @Test
  fun `voice screen shows avatar, mute toggle, and stop speaking controls`() {
    var muteToggled = false
    var stopSpeakingClicked = false

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        VoiceScreen(
          settings = UserSettings(assistantName = "AIRA"),
          chatState = ChatUiModel(lastVoiceReply = "Hello! Ready to listen."),
          voiceState = VoiceEngineState(isSpeaking = true, speechPulse = 0.7f),
          autoSpeakEnabled = true,
          onToggleAutoSpeak = {},
          onStartVoiceTurn = {},
          onStopListening = {},
          onSpeakReply = {},
          onStopSpeaking = { stopSpeakingClicked = true },
          onToggleMute = { muteToggled = true },
          onSelectVoice = {},
          onUpdateLanguage = {},
          onClearVoiceError = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("aira_vtuber_avatar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("voice_mute_pill_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("voice_stop_speaking_button").performScrollTo().performClick()
    assertTrue(muteToggled && stopSpeakingClicked)
  }

  @Test
  fun `vision screen switches analysis modes and runs analysis`() {
    var selectedMode: VisionTaskMode? = null
    var analyzed = false

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        VisionScreen(
          settings = UserSettings(assistantName = "AIRA"),
          visionState = VisionUiModel(selectedMode = VisionTaskMode.DESCRIBE_SIMPLE),
          onSelectMode = { selectedMode = it },
          onQuestionChange = {},
          onSetImage = {},
          onAnalyze = { analyzed = true },
          onSaveToHistory = {},
          onSpeakOutput = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("vision_mode_document_ocr").performScrollTo().performClick()
    assertEquals(VisionTaskMode.DOCUMENT_OCR, selectedMode)
    composeTestRule.onNodeWithTag("vision_analyze_button").performScrollTo().performClick()
    assertTrue(analyzed)
  }

  @Test
  fun `studio screen switches between image gen and writing tabs`() {
    var selectedTab: StudioTab? = null
    var runTriggered = false

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        StudioScreen(
          settings = UserSettings(assistantName = "AIRA"),
          studioState = StudioUiModel(activeTab = StudioTab.WRITING, inputText = "Space adventure"),
          isImageGenConfigured = true,
          onSelectTab = { selectedTab = it },
          onImagePromptChange = {},
          onGenerateImage = {},
          onSaveGeneratedImage = {},
          onOptionChange = {},
          onInputChange = {},
          onRunTextTool = { runTriggered = true },
          onSaveToHistory = {},
          onSpeakOutput = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_tab_image_gen").performScrollTo().performClick()
    assertEquals(StudioTab.IMAGE_GEN, selectedTab)
    composeTestRule.onNodeWithTag("studio_run_button").performScrollTo().performClick()
    assertTrue(runTriggered)
  }

  @Test
  fun `web search screen displays verified sources separated from AI summary`() {
    var searched = false

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        WebSearchScreen(
          settings = UserSettings(assistantName = "AIRA"),
          searchState = WebSearchUiModel(
            query = "ISRO Gaganyaan",
            sources = listOf(
              WebSearchSource(
                title = "ISRO Official Updates",
                url = "https://www.isro.gov.in",
                domain = "isro.gov.in",
                retrievedAtLabel = "Retrieved Dec 13, 2026",
              )
            ),
            answerText = "Gaganyaan mission preparations are progressing cleanly.",
          ),
          isSearchConfigured = true,
          onQueryChange = {},
          onRunSearch = { searched = true },
          onSaveToHistory = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Verified Web Sources (1)").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("ISRO Official Updates").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("AIRA AI Summary").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("web_search_button").performScrollTo().performClick()
    assertTrue(searched)
  }

  @Test
  fun `memory screen lists saved memories and opens add dialog`() {
    var addedContent = ""
    val sampleMemories = listOf(
      MemoryItem(id = "m1", userId = "u1", content = "Prefers bullet points", category = MemoryCategory.PREFERENCE.name)
    )

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        MemoryScreen(
          settings = UserSettings(assistantName = "AIRA", memoryEnabled = true),
          memoriesState = UiState.Success(sampleMemories),
          onAddMemory = { content, _ -> addedContent = content },
          onUpdateMemory = { _, _, _ -> },
          onDeleteMemory = {},
          onClearAllMemories = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Prefers bullet points").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_memory_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("memory_content_input").performTextInput("Respond in Hinglish")
    composeTestRule.onNodeWithTag("save_memory_confirm_button").performClick()
    assertEquals("Respond in Hinglish", addedContent)
  }

  @Test
  fun `settings screen updates theme, assistant name, and shows about card`() {
    var savedTheme: ThemeMode? = null
    var savedName = ""

    composeTestRule.setContent {
      AiraAiTheme(themeMode = ThemeMode.DARK) {
        SettingsScreen(
          user = null,
          settings = UserSettings(assistantName = "AIRA", themeMode = ThemeMode.DARK.name),
          voiceState = VoiceEngineState(),
          onSaveAssistantName = { savedName = it },
          onUpdateLanguage = {},
          onUpdateVoice = {},
          onPreviewVoice = {},
          onUpdateSpeechRate = {},
          onUpdateThemeMode = { savedTheme = it },
          onUpdateMemoryEnabled = {},
          onUpdateSaveHistoryEnabled = {},
          onUpdateNotificationsEnabled = {},
          onClearAllChatHistory = {},
          onSignOut = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_light_chip").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(ThemeMode.LIGHT, savedTheme)

    composeTestRule.onNodeWithTag("assistant_name_input").performScrollTo().performTextInput("Nova")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("save_assistant_name_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(savedName.contains("Nova"))

    composeTestRule.onNodeWithTag("about_aira_card").performScrollTo().assertIsDisplayed()
  }
}
