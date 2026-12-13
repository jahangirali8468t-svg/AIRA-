package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.VoiceEngineState
import com.example.data.model.Conversation
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.ChatUiModel
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveAiraVtuberAvatar
import com.example.ui.components.VtuberAvatarState
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAiraColors
import com.example.ui.theme.RoyalViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  settings: UserSettings,
  chatState: ChatUiModel,
  voiceState: VoiceEngineState,
  conversationsState: UiState<List<Conversation>>,
  onNewChatClick: () -> Unit,
  onVoiceAssistantClick: () -> Unit,
  onVisionClick: () -> Unit,
  onTranslateClick: () -> Unit,
  onStudioClick: () -> Unit,
  onWebSearchClick: () -> Unit,
  onMemoryClick: () -> Unit,
  onSettingsClick: () -> Unit,
  onSelectConversation: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val airaColors = LocalAiraColors.current
  var historySearch by remember { mutableStateOf("") }

  val avatarState = when {
    voiceState.isSpeaking -> VtuberAvatarState.SPEAKING
    voiceState.isListening -> VtuberAvatarState.LISTENING
    chatState.isGenerating -> VtuberAvatarState.THINKING
    else -> VtuberAvatarState.GREETING
  }

  val statusLabel = when {
    voiceState.isSpeaking -> "Speaking aloud"
    voiceState.isListening -> "Listening"
    chatState.isGenerating -> "Thinking…"
    else -> "Online · ${settings.languageEnum.shortCode}"
  }

  val statusDotColor = when {
    voiceState.isSpeaking || voiceState.isListening -> CyanPulse
    chatState.isGenerating -> RoyalViolet
    else -> EmeraldSuccess
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = R.drawable.img_aira_avatar),
              contentDescription = "AIRA AI logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "AIRA AI",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        },
        actions = {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.padding(end = 6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(statusDotColor)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
          IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
              .size(48.dp)
              .testTag("home_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = "Open settings",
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
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        // Hero Greeting Card with Live Anime VTuber Avatar
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(18.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
          ) {
            LiveAiraVtuberAvatar(
              state = avatarState,
              size = 154.dp,
              isSpeaking = voiceState.isSpeaking,
              speechRmsOrPulse = voiceState.speechPulse,
              listeningRms = voiceState.rmsLevel,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Hello, I'm ${settings.assistantName}.",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Tap me to wave, or choose chat, voice, vision, creative studio, or live web search below.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Primary 2x2 Quick Launch Grid
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          HomeActionTile(
            title = "New Chat",
            subtitle = "Streaming Gemini chat",
            icon = Icons.Rounded.AddComment,
            accent = ElectricBlue,
            onClick = onNewChatClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_new_chat_button"),
          )
          HomeActionTile(
            title = "Voice Assistant",
            subtitle = "Talk in Hindi & English",
            icon = Icons.Rounded.GraphicEq,
            accent = CyanPulse,
            onClick = onVoiceAssistantClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_voice_button"),
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          HomeActionTile(
            title = "Image Understanding",
            subtitle = "Camera, docs & objects",
            icon = Icons.Rounded.CenterFocusStrong,
            accent = RoyalViolet,
            onClick = onVisionClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_vision_button"),
          )
          HomeActionTile(
            title = "Translation",
            subtitle = "10+ languages auto-detect",
            icon = Icons.Rounded.Translate,
            accent = EmeraldSuccess,
            onClick = onTranslateClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_translation_button"),
          )
        }

        // Secondary Tools Row: Creative Studio, Web Search, Personal Memory
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          CompactShortcutChip(
            label = "Creative Studio",
            icon = Icons.Rounded.AutoAwesome,
            onClick = onStudioClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_studio_button"),
          )
          CompactShortcutChip(
            label = "Web Search",
            icon = Icons.Rounded.TravelExplore,
            onClick = onWebSearchClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_search_button"),
          )
          CompactShortcutChip(
            label = "Memory",
            icon = Icons.Rounded.Psychology,
            onClick = onMemoryClick,
            modifier = Modifier
              .weight(1f)
              .testTag("home_memory_button"),
          )
        }

        // Recent Conversations with Search
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Recent Conversations",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )

          OutlinedTextField(
            value = historySearch,
            onValueChange = { historySearch = it },
            placeholder = { Text("Search previous conversations…") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = airaColors.glassBorder,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("home_history_search_field"),
          )

          when (conversationsState) {
            is UiState.Loading -> {
              Text(
                text = "Loading recent conversations…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            is UiState.Error -> {
              Text(
                text = conversationsState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
            is UiState.Success -> {
              val query = historySearch.trim()
              val filtered = conversationsState.data.filter { conv ->
                query.isBlank() ||
                  conv.title.contains(query, ignoreCase = true) ||
                  conv.lastMessagePreview.contains(query, ignoreCase = true)
              }.take(6)

              if (filtered.isEmpty()) {
                GlassCard(
                  modifier = Modifier.fillMaxWidth(),
                  contentPadding = PaddingValues(14.dp),
                ) {
                  Text(
                    text = if (query.isBlank()) {
                      "No recent conversations yet. Start a New Chat or tap Voice Assistant!"
                    } else {
                      "No conversations match \"$query\"."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              } else {
                filtered.forEach { conv ->
                  GlassCard(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable { onSelectConversation(conv.id) },
                    contentPadding = PaddingValues(14.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = conv.title,
                          style = MaterialTheme.typography.titleSmall,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (conv.lastMessagePreview.isNotBlank()) {
                          Spacer(modifier = Modifier.height(2.dp))
                          Text(
                            text = conv.lastMessagePreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      Spacer(modifier = Modifier.width(8.dp))
                      Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                      ) {
                        Text(
                          text = conv.modeEnum.name,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun HomeActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.18f),
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CompactShortcutChip(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val airaColors = LocalAiraColors.current
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = airaColors.glassSurface,
    border = BorderStroke(1.dp, airaColors.glassBorder),
    modifier = modifier
      .height(48.dp)
      .clickable(onClick = onClick),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
