package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.VoiceAssistantManager
import com.example.data.ai.GeminiAssistantRepository
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.firebase.AiraFirestoreRepository
import com.example.data.model.StudioTab
import com.example.data.model.ThemeMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.screens.WebSearchScreen
import com.example.ui.theme.AiraAiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_CHAT = "chat"
const val ROUTE_VOICE = "voice"
const val ROUTE_VISION = "vision"
const val ROUTE_STUDIO = "studio"
const val ROUTE_SEARCH = "search"
const val ROUTE_MEMORY = "memory"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val COMPACT_BOTTOM_TABS = listOf(
  NavTab(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_tab_home"),
  NavTab(ROUTE_CHAT, R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_tab_chat"),
  NavTab(ROUTE_VOICE, R.string.nav_voice, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_tab_voice"),
  NavTab(ROUTE_VISION, R.string.nav_vision, Icons.Rounded.CenterFocusStrong, Icons.Outlined.CenterFocusStrong, "nav_tab_vision"),
  NavTab(ROUTE_STUDIO, R.string.nav_studio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_tab_studio"),
)

private val EXPANDED_RAIL_TABS = COMPACT_BOTTOM_TABS + listOf(
  NavTab(ROUTE_SEARCH, R.string.nav_search, Icons.Rounded.TravelExplore, Icons.Outlined.TravelExplore, "nav_tab_search"),
  NavTab(ROUTE_MEMORY, R.string.nav_memory, Icons.Rounded.Psychology, Icons.Outlined.Psychology, "nav_tab_memory"),
  NavTab(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_tab_settings"),
)

@Composable
fun AiraApp(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    AiraAiTheme(themeMode = ThemeMode.DARK) {
      AuthScreen(onAuthSuccess = {})
    }
  } else {
    key(user.uid) {
      AuthenticatedAiraShell(user = user)
    }
  }
}

@Composable
private fun AuthenticatedAiraShell(user: FirebaseUser) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: AiraViewModel = viewModel(
    key = user.uid,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val dbId = app.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(dbId)
        AiraViewModel(
          firestoreRepo = AiraFirestoreRepository(firestore),
          geminiRepo = GeminiAssistantRepository(),
          currentUserId = user.uid,
        )
      }
    }
  )

  val voiceManager = remember(context) { VoiceAssistantManager(context) }
  DisposableEffect(voiceManager) {
    onDispose { voiceManager.release() }
  }

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val chatState by viewModel.chatState.collectAsStateWithLifecycle()
  val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
  val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
  val visionState by viewModel.visionState.collectAsStateWithLifecycle()
  val studioState by viewModel.studioState.collectAsStateWithLifecycle()
  val webSearchState by viewModel.webSearchState.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val voiceState by voiceManager.state.collectAsStateWithLifecycle()

  var autoSpeakVoiceResponses by remember { mutableStateOf(true) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(statusBanner) {
    val msg = statusBanner
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusBanner()
    }
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val navigateToTopTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val navigateSecondary: (String) -> Unit = { route ->
    navController.navigate(route) {
      launchSingleTop = true
    }
  }

  AiraAiTheme(themeMode = settings.themeEnum) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 700.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              windowInsets = WindowInsets.navigationBars,
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ) {
              COMPACT_BOTTOM_TABS.forEach { tab ->
                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTopTab(tab.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes)) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useRail) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ) {
              EXPANDED_RAIL_TABS.forEach { tab ->
                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTopTab(tab.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes)) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            NavHost(
              navController = navController,
              startDestination = ROUTE_HOME,
            ) {
              composable(ROUTE_HOME) {
                HomeScreen(
                  settings = settings,
                  chatState = chatState,
                  voiceState = voiceState,
                  conversationsState = conversationsState,
                  onNewChatClick = {
                    viewModel.startNewConversation(false)
                    navigateToTopTab(ROUTE_CHAT)
                  },
                  onVoiceAssistantClick = { navigateToTopTab(ROUTE_VOICE) },
                  onVisionClick = { navigateToTopTab(ROUTE_VISION) },
                  onTranslateClick = {
                    viewModel.selectStudioTab(StudioTab.TRANSLATOR)
                    navigateToTopTab(ROUTE_STUDIO)
                  },
                  onStudioClick = { navigateToTopTab(ROUTE_STUDIO) },
                  onWebSearchClick = { navigateSecondary(ROUTE_SEARCH) },
                  onMemoryClick = { navigateSecondary(ROUTE_MEMORY) },
                  onSettingsClick = { navigateSecondary(ROUTE_SETTINGS) },
                  onSelectConversation = { id ->
                    viewModel.selectConversation(id)
                    navigateToTopTab(ROUTE_CHAT)
                  },
                )
              }

              composable(ROUTE_CHAT) {
                ChatScreen(
                  settings = settings,
                  chatState = chatState,
                  conversationsState = conversationsState,
                  voiceState = voiceState,
                  onSendMessage = { prompt -> viewModel.sendMessage(prompt) },
                  onRegenerateLastResponse = { viewModel.regenerateLastResponse() },
                  onStopGeneration = { viewModel.stopGeneration() },
                  onAttachImage = { bmp -> viewModel.attachImage(bmp) },
                  onNewChat = { isPrivate -> viewModel.startNewConversation(isPrivate) },
                  onTogglePrivateSession = { viewModel.togglePrivateSession() },
                  onSelectConversation = { id -> viewModel.selectConversation(id) },
                  onRenameConversation = { id, title -> viewModel.renameConversation(id, title) },
                  onDeleteConversation = { id -> viewModel.deleteConversation(id) },
                  onApproveMemory = { viewModel.approvePendingMemory() },
                  onDismissMemory = { viewModel.dismissPendingMemory() },
                  onClearError = { viewModel.clearChatError() },
                  onSpeakText = { text ->
                    voiceManager.speak(
                      text = text,
                      preferredLanguage = settings.languageEnum,
                      selectedVoiceName = settings.selectedVoiceName,
                      speechRate = settings.speechRate.toFloat(),
                      ignoreMute = true,
                    )
                  },
                  onStartVoiceDictation = { onDictated ->
                    voiceManager.startListening(settings.languageEnum, onDictated)
                  },
                  onStopVoiceDictation = { voiceManager.stopListening() },
                )
              }

              composable(ROUTE_VOICE) {
                VoiceScreen(
                  settings = settings,
                  chatState = chatState,
                  voiceState = voiceState,
                  autoSpeakEnabled = autoSpeakVoiceResponses,
                  onToggleAutoSpeak = { autoSpeakVoiceResponses = it },
                  onStartVoiceTurn = {
                    voiceManager.startListening(settings.languageEnum) { spokenText ->
                      viewModel.sendMessage(
                        rawPrompt = spokenText,
                        isVoiceTurn = true,
                        onVoiceReplyReady = { reply ->
                          if (autoSpeakVoiceResponses && !voiceState.isMuted) {
                            voiceManager.speak(
                              text = reply,
                              preferredLanguage = settings.languageEnum,
                              selectedVoiceName = settings.selectedVoiceName,
                              speechRate = settings.speechRate.toFloat(),
                            )
                          }
                        },
                      )
                    }
                  },
                  onStopListening = { voiceManager.stopListening() },
                  onSpeakReply = { reply ->
                    voiceManager.speak(
                      text = reply,
                      preferredLanguage = settings.languageEnum,
                      selectedVoiceName = settings.selectedVoiceName,
                      speechRate = settings.speechRate.toFloat(),
                      ignoreMute = true,
                    )
                  },
                  onStopSpeaking = { voiceManager.stopSpeaking() },
                  onToggleMute = { voiceManager.toggleMute() },
                  onSelectVoice = { voiceName -> viewModel.updateVoice(voiceName) },
                  onUpdateLanguage = { lang -> viewModel.updateLanguage(lang) },
                  onClearVoiceError = {
                    voiceManager.clearError()
                    viewModel.clearChatError()
                  },
                )
              }

              composable(ROUTE_VISION) {
                VisionScreen(
                  settings = settings,
                  visionState = visionState,
                  onSelectMode = { mode -> viewModel.selectVisionMode(mode) },
                  onQuestionChange = { text -> viewModel.updateVisionQuestion(text) },
                  onSetImage = { bmp -> viewModel.setVisionImage(bmp) },
                  onAnalyze = { viewModel.analyzeVisionImage() },
                  onSaveToHistory = { viewModel.saveVisionToHistory() },
                  onSpeakOutput = { text ->
                    voiceManager.speak(
                      text = text,
                      preferredLanguage = settings.languageEnum,
                      selectedVoiceName = settings.selectedVoiceName,
                      speechRate = settings.speechRate.toFloat(),
                      ignoreMute = true,
                    )
                  },
                )
              }

              composable(ROUTE_STUDIO) {
                StudioScreen(
                  settings = settings,
                  studioState = studioState,
                  isImageGenConfigured = viewModel.geminiRepo.isImageGenConfigured,
                  onSelectTab = { tab -> viewModel.selectStudioTab(tab) },
                  onImagePromptChange = { prompt -> viewModel.updateStudioImagePrompt(prompt) },
                  onGenerateImage = { viewModel.generateStudioImage() },
                  onSaveGeneratedImage = { viewModel.saveGeneratedStudioImage(context) },
                  onOptionChange = { opt -> viewModel.updateStudioOption(opt) },
                  onInputChange = { txt -> viewModel.updateStudioInput(txt) },
                  onRunTextTool = { viewModel.runStudioTextTool() },
                  onSaveToHistory = { viewModel.saveStudioToHistory() },
                  onSpeakOutput = { text ->
                    voiceManager.speak(
                      text = text,
                      preferredLanguage = settings.languageEnum,
                      selectedVoiceName = settings.selectedVoiceName,
                      speechRate = settings.speechRate.toFloat(),
                      ignoreMute = true,
                    )
                  },
                )
              }

              composable(ROUTE_SEARCH) {
                WebSearchScreen(
                  settings = settings,
                  searchState = webSearchState,
                  isSearchConfigured = viewModel.geminiRepo.isSearchGroundingConfigured,
                  onQueryChange = { q -> viewModel.updateSearchQuery(q) },
                  onRunSearch = { viewModel.runWebSearch() },
                  onSaveToHistory = { viewModel.saveWebSearchToHistory() },
                  onNavigateBack = { navController.popBackStack() },
                )
              }

              composable(ROUTE_MEMORY) {
                MemoryScreen(
                  settings = settings,
                  memoriesState = memoriesState,
                  onAddMemory = { content, category -> viewModel.addManualMemory(content, category) },
                  onUpdateMemory = { id, content, category -> viewModel.updateMemory(id, content, category) },
                  onDeleteMemory = { id -> viewModel.deleteMemory(id) },
                  onClearAllMemories = { viewModel.clearAllMemories() },
                  onNavigateBack = { navController.popBackStack() },
                )
              }

              composable(ROUTE_SETTINGS) {
                SettingsScreen(
                  user = user,
                  settings = settings,
                  voiceState = voiceState,
                  onSaveAssistantName = { name -> viewModel.updateAssistantName(name) },
                  onUpdateLanguage = { lang -> viewModel.updateLanguage(lang) },
                  onUpdateVoice = { voice -> viewModel.updateVoice(voice) },
                  onPreviewVoice = { voice ->
                    val sample = "Hello, I am ${settings.assistantName}, your AI personal assistant. नमस्ते, मैं आपकी मदद के लिए तैयार हूँ।"
                    voiceManager.speak(
                      text = sample,
                      preferredLanguage = settings.languageEnum,
                      selectedVoiceName = voice,
                      speechRate = settings.speechRate.toFloat(),
                      ignoreMute = true,
                    )
                  },
                  onUpdateSpeechRate = { rate -> viewModel.updateSpeechRate(rate) },
                  onUpdateThemeMode = { mode -> viewModel.updateThemeMode(mode) },
                  onUpdateMemoryEnabled = { enabled -> viewModel.updateMemoryEnabled(enabled) },
                  onUpdateSaveHistoryEnabled = { enabled -> viewModel.updateSaveHistoryEnabled(enabled) },
                  onUpdateNotificationsEnabled = { enabled -> viewModel.updateNotificationsEnabled(enabled) },
                  onClearAllChatHistory = { viewModel.clearAllConversations() },
                  onSignOut = {
                    voiceManager.stopSpeaking()
                    voiceManager.stopListening()
                    signOutUser(credentialManager, scope)
                  },
                  onNavigateBack = { navController.popBackStack() },
                )
              }
            }
          }
        }
      }
    }
  }
}
