package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.ImageUtils
import com.example.core.VoiceEngineState
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.ChatUiModel
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveAiraVtuberAvatar
import com.example.ui.components.MemorySuggestionBanner
import com.example.ui.components.VtuberAvatarState
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAiraColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
  settings: UserSettings,
  chatState: ChatUiModel,
  conversationsState: UiState<List<Conversation>>,
  voiceState: VoiceEngineState,
  onSendMessage: (String) -> Unit,
  onRegenerateLastResponse: () -> Unit,
  onStopGeneration: () -> Unit,
  onAttachImage: (Bitmap?) -> Unit,
  onNewChat: (Boolean) -> Unit,
  onTogglePrivateSession: () -> Unit,
  onSelectConversation: (String) -> Unit,
  onRenameConversation: (String, String) -> Unit,
  onDeleteConversation: (String) -> Unit,
  onApproveMemory: () -> Unit,
  onDismissMemory: () -> Unit,
  onClearError: () -> Unit,
  onSpeakText: (String) -> Unit,
  onStartVoiceDictation: ((String) -> Unit) -> Unit,
  onStopVoiceDictation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var inputText by remember { mutableStateOf("") }
  var showHistorySheet by remember { mutableStateOf(false) }
  var permissionMessage by remember { mutableStateOf<String?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  val listState = rememberLazyListState()
  val airaColors = LocalAiraColors.current

  val headerAvatarState = when {
    voiceState.isSpeaking -> VtuberAvatarState.SPEAKING
    voiceState.isListening -> VtuberAvatarState.LISTENING
    chatState.isGenerating -> VtuberAvatarState.THINKING
    else -> VtuberAvatarState.IDLE
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val bitmap = ImageUtils.decodeSampledBitmap(context, uri)
      if (bitmap != null) {
        onAttachImage(bitmap)
      } else {
        permissionMessage = "Could not load the selected image."
      }
    }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture()
  ) { success ->
    val uri = pendingCameraUri
    if (success && uri != null) {
      val bitmap = ImageUtils.decodeSampledBitmap(context, uri)
      if (bitmap != null) {
        onAttachImage(bitmap)
      }
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      val uri = ImageUtils.createTempCameraUri(context)
      pendingCameraUri = uri
      cameraLauncher.launch(uri)
    } else {
      permissionMessage = "Camera permission is required to capture a photo."
    }
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      onStartVoiceDictation { spoken ->
        inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
      }
    } else {
      permissionMessage = "Microphone permission is required for voice dictation."
    }
  }

  LaunchedEffect(chatState.messages.size, chatState.streamingReply) {
    val totalCount = chatState.messages.size + if (chatState.streamingReply != null) 1 else 0
    if (totalCount > 0) {
      listState.animateScrollToItem(totalCount - 1)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = { showHistorySheet = true },
            modifier = Modifier.testTag("chat_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = "Open conversation history",
            )
          }
        },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            LiveAiraVtuberAvatar(
              state = headerAvatarState,
              size = 42.dp,
              isSpeaking = voiceState.isSpeaking,
              speechRmsOrPulse = voiceState.speechPulse,
              listeningRms = voiceState.rmsLevel,
              interactiveGreeting = false,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = settings.assistantName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (chatState.isPrivateSession) MaterialTheme.colorScheme.secondary else EmeraldSuccess)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = if (chatState.isPrivateSession) {
                    "Private Mode"
                  } else {
                    "Gemini · ${settings.languageEnum.shortCode}"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        },
        actions = {
          IconButton(
            onClick = onTogglePrivateSession,
            modifier = Modifier.testTag("toggle_private_mode_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = "Toggle private mode",
              tint = if (chatState.isPrivateSession) {
                MaterialTheme.colorScheme.secondary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
          IconButton(
            onClick = { onNewChat(false) },
            modifier = Modifier.testTag("new_chat_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AddComment,
              contentDescription = "Start new conversation",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(airaColors.backdropBrush)
        .padding(innerPadding)
        .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 780.dp)
          .fillMaxSize(),
      ) {
        if (chatState.isPrivateSession) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.private_mode_active),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }

        if (chatState.errorMessage != null || permissionMessage != null) {
          val msg = chatState.errorMessage ?: permissionMessage.orEmpty()
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = {
                  onClearError()
                  permissionMessage = null
                },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Dismiss error",
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          if (chatState.messages.isEmpty() && chatState.streamingReply == null) {
            ChatWelcomeEmptyState(
              assistantName = settings.assistantName,
              onSelectPrompt = { prompt ->
                inputText = ""
                onSendMessage(prompt)
              },
              onPickImage = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
            )
          } else {
            val lastModelIdx = chatState.messages.indexOfLast { it.role == "model" }
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(
                items = chatState.messages,
                key = { it.id.ifBlank { it.hashCode().toString() } },
              ) { msg ->
                val isLastModel = lastModelIdx >= 0 && chatState.messages.getOrNull(lastModelIdx)?.id == msg.id
                ChatMessageBubble(
                  message = msg,
                  assistantName = settings.assistantName,
                  canRegenerate = isLastModel && !chatState.isGenerating,
                  onCopy = { clipboardManager.setText(AnnotatedString(msg.text)) },
                  onShare = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, msg.text)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share AIRA Response"))
                  },
                  onRegenerate = onRegenerateLastResponse,
                  onSpeak = { onSpeakText(msg.text) },
                )
              }

              if (chatState.streamingReply != null) {
                item(key = "streaming_reply_bubble") {
                  StreamingMessageBubble(
                    assistantName = settings.assistantName,
                    partialText = chatState.streamingReply,
                  )
                }
              }
            }
          }
        }

        MemorySuggestionBanner(
          suggestion = chatState.pendingMemorySuggestion,
          onApprove = onApproveMemory,
          onDismiss = onDismissMemory,
        )

        ChatComposerBar(
          inputText = inputText,
          onInputChange = { inputText = it },
          attachedImage = chatState.attachedImage,
          isGenerating = chatState.isGenerating,
          isListening = voiceState.isListening,
          partialTranscript = voiceState.partialTranscript,
          onRemoveImage = { onAttachImage(null) },
          onPickGalleryImage = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          onCaptureCameraImage = {
            val granted = ContextCompat.checkSelfPermission(
              context,
              Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
              val uri = ImageUtils.createTempCameraUri(context)
              pendingCameraUri = uri
              cameraLauncher.launch(uri)
            } else {
              cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
          },
          onMicClick = {
            if (voiceState.isListening) {
              onStopVoiceDictation()
            } else {
              val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
              ) == PackageManager.PERMISSION_GRANTED
              if (granted) {
                onStartVoiceDictation { spoken ->
                  inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
              } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            }
          },
          onSend = {
            val textToSend = inputText
            inputText = ""
            onSendMessage(textToSend)
          },
          onStop = onStopGeneration,
        )
      }
    }
  }

  if (showHistorySheet) {
    ConversationHistoryBottomSheet(
      conversationsState = conversationsState,
      activeConversationId = chatState.activeConversationId,
      onDismiss = { showHistorySheet = false },
      onSelectConversation = { id ->
        onSelectConversation(id)
        showHistorySheet = false
      },
      onNewChat = { isPrivate ->
        onNewChat(isPrivate)
        showHistorySheet = false
      },
      onRenameConversation = onRenameConversation,
      onDeleteConversation = onDeleteConversation,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatWelcomeEmptyState(
  assistantName: String,
  onSelectPrompt: (String) -> Unit,
  onPickImage: () -> Unit,
) {
  val quickPrompts = listOf(
    "Explain quantum computing simply",
    "आज के लिए एक प्रोडक्टिव रूटीन बनाओ",
    "Write a crisp Kotlin coroutines example",
    "Compare dark matter vs dark energy",
  )

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 20.dp),
  ) {
    LiveAiraVtuberAvatar(
      state = VtuberAvatarState.GREETING,
      size = 128.dp,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = "Hello, I'm $assistantName",
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Ask in English, Hindi, or any supported language. Attach photos or switch to Voice anytime.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(22.dp))

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      quickPrompts.forEach { prompt ->
        AssistChip(
          onClick = { onSelectPrompt(prompt) },
          label = { Text(prompt, style = MaterialTheme.typography.bodySmall) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = CyanPulse,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
      AssistChip(
        onClick = onPickImage,
        label = { Text("Analyze a Photo", style = MaterialTheme.typography.bodySmall) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp),
          )
        },
      )
    }
  }
}

@Composable
private fun ChatMessageBubble(
  message: ChatMessage,
  assistantName: String,
  canRegenerate: Boolean,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  onRegenerate: () -> Unit,
  onSpeak: () -> Unit,
) {
  val isUser = message.role == "user"
  val airaColors = LocalAiraColors.current

  Column(
    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (isUser) {
      Box(
        modifier = Modifier
          .widthIn(max = 320.dp)
          .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
          .background(airaColors.userBubbleBrush)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        Column {
          if (message.hasImage) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(bottom = 4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Photo attached",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }
          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
        color = airaColors.assistantBubbleSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, airaColors.glassBorder),
        modifier = Modifier.widthIn(max = 580.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            LiveAiraVtuberAvatar(
              state = VtuberAvatarState.IDLE,
              size = 26.dp,
              interactiveGreeting = false,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = assistantName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            if (!message.detectedLanguage.isNullOrBlank()) {
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
              ) {
                Text(
                  text = message.detectedLanguage.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onSpeak, modifier = Modifier.size(34.dp)) {
              Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = "Read response aloud",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
              )
            }
            IconButton(
              onClick = onCopy,
              modifier = Modifier
                .size(34.dp)
                .testTag("chat_copy_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy response",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
            IconButton(
              onClick = onShare,
              modifier = Modifier
                .size(34.dp)
                .testTag("chat_share_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "Share response",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
            if (canRegenerate) {
              IconButton(
                onClick = onRegenerate,
                modifier = Modifier
                  .size(34.dp)
                  .testTag("chat_regenerate_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Regenerate response",
                  tint = CyanPulse,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          FormattedMessageText(
            text = message.text,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun StreamingMessageBubble(
  assistantName: String,
  partialText: String,
) {
  val airaColors = LocalAiraColors.current
  Surface(
    shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
    color = airaColors.assistantBubbleSurface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    modifier = Modifier.widthIn(max = 580.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        LiveAiraVtuberAvatar(
          state = VtuberAvatarState.THINKING,
          size = 26.dp,
          interactiveGreeting = false,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "$assistantName is thinking…",
          style = MaterialTheme.typography.labelMedium,
          color = CyanPulse,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      if (partialText.isBlank()) {
        LinearProgressIndicator(
          modifier = Modifier
            .fillMaxWidth(0.6f)
            .clip(RoundedCornerShape(4.dp)),
        )
      } else {
        FormattedMessageText(
          text = partialText,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun ChatComposerBar(
  inputText: String,
  onInputChange: (String) -> Unit,
  attachedImage: Bitmap?,
  isGenerating: Boolean,
  isListening: Boolean,
  partialTranscript: String,
  onRemoveImage: () -> Unit,
  onPickGalleryImage: () -> Unit,
  onCaptureCameraImage: () -> Unit,
  onMicClick: () -> Unit,
  onSend: () -> Unit,
  onStop: () -> Unit,
) {
  val airaColors = LocalAiraColors.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(airaColors.glassSurface)
      .border(
        width = 1.dp,
        color = airaColors.glassBorder,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      )
      .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    if (isListening) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 4.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Mic,
          contentDescription = null,
          tint = CyanPulse,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = partialTranscript.ifBlank { "Listening…" },
          style = MaterialTheme.typography.bodySmall,
          color = CyanPulse,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    if (attachedImage != null) {
      Box(
        modifier = Modifier
          .padding(bottom = 8.dp, start = 4.dp)
          .size(76.dp),
      ) {
        Image(
          bitmap = attachedImage.asImageBitmap(),
          contentDescription = "Attached image preview",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
        )
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.72f),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp)
            .size(24.dp)
            .clickable { onRemoveImage() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Remove attached photo",
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      modifier = Modifier.fillMaxWidth(),
    ) {
      IconButton(
        onClick = onPickGalleryImage,
        modifier = Modifier
          .size(48.dp)
          .testTag("pick_gallery_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PhotoLibrary,
          contentDescription = "Upload photo from gallery",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onCaptureCameraImage,
        modifier = Modifier
          .size(48.dp)
          .testTag("capture_photo_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.CameraAlt,
          contentDescription = "Capture photo with camera",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedTextField(
        value = inputText,
        onValueChange = onInputChange,
        placeholder = {
          Text(
            text = stringResource(R.string.chat_input_hint),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        maxLines = 4,
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = airaColors.glassBorder,
        ),
        modifier = Modifier
          .weight(1f)
          .testTag("chat_input_field"),
      )

      Spacer(modifier = Modifier.width(6.dp))

      IconButton(
        onClick = onMicClick,
        modifier = Modifier
          .size(48.dp)
          .testTag("chat_mic_button"),
      ) {
        Icon(
          imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
          contentDescription = if (isListening) "Stop listening" else "Voice input",
          tint = if (isListening) CyanPulse else MaterialTheme.colorScheme.secondary,
        )
      }

      if (isGenerating) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier
            .size(48.dp)
            .testTag("stop_generation_button")
            .clickable { onStop() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Stop,
              contentDescription = "Stop generating",
              tint = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      } else {
        val canSend = inputText.isNotBlank() || attachedImage != null
        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
              brush = if (canSend) airaColors.accentBrush else Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.surfaceVariant,
                  MaterialTheme.colorScheme.surfaceVariant,
                )
              )
            )
            .testTag("send_message_button")
            .clickable(enabled = canSend) { onSend() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = "Send message",
              tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationHistoryBottomSheet(
  conversationsState: UiState<List<Conversation>>,
  activeConversationId: String?,
  onDismiss: () -> Unit,
  onSelectConversation: (String) -> Unit,
  onNewChat: (Boolean) -> Unit,
  onRenameConversation: (String, String) -> Unit,
  onDeleteConversation: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var renameTarget by remember { mutableStateOf<Conversation?>(null) }
  var renameText by remember { mutableStateOf("") }
  var searchQuery by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Conversation History",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { onNewChat(true) }) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Private")
        }
        TextButton(onClick = { onNewChat(false) }) {
          Text("+ New Chat")
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search saved chats…") },
        leadingIcon = {
          Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("history_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      when (conversationsState) {
        is UiState.Loading -> {
          Text(
            text = "Loading conversations…",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        }
        is UiState.Error -> {
          Text(
            text = conversationsState.message,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        }
        is UiState.Success -> {
          val q = searchQuery.trim()
          val list = conversationsState.data.filter {
            q.isBlank() || it.title.contains(q, ignoreCase = true) || it.lastMessagePreview.contains(q, ignoreCase = true)
          }
          if (list.isEmpty()) {
            Text(
              text = if (q.isBlank()) "No saved conversations yet. Start chatting below!" else "No chats matching \"$q\".",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 24.dp),
            )
          } else {
            LazyColumn(
              verticalArrangement = Arrangement.spacedBy(8.dp),
              contentPadding = PaddingValues(bottom = 28.dp),
              modifier = Modifier.height(320.dp),
            ) {
              items(list, key = { it.id }) { conv ->
                val isSelected = conv.id == activeConversationId
                GlassCard(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectConversation(conv.id) },
                  contentPadding = PaddingValues(12.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = conv.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (conv.lastMessagePreview.isNotBlank()) {
                        Text(
                          text = conv.lastMessagePreview,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    IconButton(
                      onClick = {
                        renameTarget = conv
                        renameText = conv.title
                      },
                      modifier = Modifier.size(38.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Rename conversation",
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    IconButton(
                      onClick = { onDeleteConversation(conv.id) },
                      modifier = Modifier.size(38.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete conversation",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  renameTarget?.let { conv ->
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      title = { Text("Rename Conversation") },
      text = {
        OutlinedTextField(
          value = renameText,
          onValueChange = { if (it.length <= 120) renameText = it },
          singleLine = true,
          label = { Text("Title") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onRenameConversation(conv.id, renameText)
            renameTarget = null
          },
          enabled = renameText.isNotBlank(),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
      },
    )
  }
}
