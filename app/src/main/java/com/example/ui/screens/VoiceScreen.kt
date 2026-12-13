package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.VoiceEngineState
import com.example.core.VoiceOption
import com.example.data.model.PreferredLanguage
import com.example.data.model.UserSettings
import com.example.ui.ChatUiModel
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveAiraVtuberAvatar
import com.example.ui.components.VtuberAvatarState
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAiraColors
import com.example.ui.theme.RoyalViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(
  settings: UserSettings,
  chatState: ChatUiModel,
  voiceState: VoiceEngineState,
  autoSpeakEnabled: Boolean,
  onToggleAutoSpeak: (Boolean) -> Unit,
  onStartVoiceTurn: () -> Unit,
  onStopListening: () -> Unit,
  onSpeakReply: (String) -> Unit,
  onStopSpeaking: () -> Unit,
  onToggleMute: () -> Unit,
  onSelectVoice: (String) -> Unit,
  onUpdateLanguage: (PreferredLanguage) -> Unit,
  onClearVoiceError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }
  var showVoicePicker by remember { mutableStateOf(false) }
  val airaColors = LocalAiraColors.current

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      permissionDeniedMsg = null
      onStartVoiceTurn()
    } else {
      permissionDeniedMsg = "Microphone access is needed for push-to-talk voice conversations."
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "voice_wave")
  val wavePhase by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "wave_phase"
  )

  val avatarState = when {
    voiceState.isSpeaking -> VtuberAvatarState.SPEAKING
    voiceState.isListening -> VtuberAvatarState.LISTENING
    chatState.isGenerating -> VtuberAvatarState.THINKING
    else -> VtuberAvatarState.IDLE
  }

  val statusLabel = when {
    voiceState.isListening -> "Listening… Speak naturally"
    chatState.isGenerating -> "${settings.assistantName} is thinking…"
    voiceState.isSpeaking -> "${settings.assistantName} is speaking…"
    voiceState.isMuted -> "Audio muted · Push mic to talk"
    else -> "Push-to-talk ready · Tap mic below"
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "${settings.assistantName} Voice",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Push-to-Talk · Synced Live Avatar & Lip Sync",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          IconButton(
            onClick = { showVoicePicker = true },
            modifier = Modifier.testTag("voice_select_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.RecordVoiceOver,
              contentDescription = "Select assistant voice",
            )
          }
          IconButton(
            onClick = onToggleMute,
            modifier = Modifier.testTag("voice_mute_button"),
          ) {
            Icon(
              imageVector = if (voiceState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
              contentDescription = if (voiceState.isMuted) "Unmute voice output" else "Mute voice output",
              tint = if (voiceState.isMuted) MaterialTheme.colorScheme.error else CyanPulse,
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
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 10.dp),
      ) {
        // Multilingual Scrollable Selector
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        ) {
          Icon(
            imageVector = Icons.Rounded.Language,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          listOf(
            PreferredLanguage.AUTO,
            PreferredLanguage.EN,
            PreferredLanguage.HI,
            PreferredLanguage.BN,
            PreferredLanguage.AS,
            PreferredLanguage.UR,
            PreferredLanguage.ES,
            PreferredLanguage.FR,
            PreferredLanguage.DE,
            PreferredLanguage.AR,
            PreferredLanguage.JA,
          ).forEach { lang ->
            FilterChip(
              selected = settings.languageEnum == lang,
              onClick = { onUpdateLanguage(lang) },
              label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Anime VTuber Avatar with Animated Sound Waves + Lip Sync
        Box(
          modifier = Modifier.size(236.dp),
          contentAlignment = Alignment.Center,
        ) {
          val activeAnimation = voiceState.isListening || voiceState.isSpeaking || chatState.isGenerating
          if (activeAnimation) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val maxR = size.minDimension / 2f
              val rmsBoost = if (voiceState.isListening) voiceState.rmsLevel * 0.16f else voiceState.speechPulse * 0.10f
              listOf(0f, 0.33f, 0.66f).forEach { offset ->
                val p = (wavePhase + offset) % 1f
                val r = maxR * (0.64f + p * (0.28f + rmsBoost))
                val alpha = (1f - p) * 0.45f
                drawCircle(
                  color = if (voiceState.isListening) CyanPulse else RoyalViolet,
                  radius = r,
                  style = Stroke(width = 2.2.dp.toPx()),
                  alpha = alpha,
                )
              }
            }
          }

          LiveAiraVtuberAvatar(
            state = avatarState,
            size = 192.dp,
            isSpeaking = voiceState.isSpeaking,
            speechRmsOrPulse = voiceState.speechPulse,
            listeningRms = voiceState.rmsLevel,
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.GraphicEq,
              contentDescription = null,
              tint = CyanPulse,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = statusLabel,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val errorText = permissionDeniedMsg ?: voiceState.voiceError ?: chatState.errorMessage
        if (!errorText.isNullOrBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 12.dp)
              .clickable {
                permissionDeniedMsg = null
                onClearVoiceError()
              },
          ) {
            Text(
              text = errorText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        if (voiceState.partialTranscript.isNotBlank()) {
          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
          ) {
            Column {
              Text(
                text = "You said",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = voiceState.partialTranscript,
                style = MaterialTheme.typography.bodyLarge,
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
        }

        val displayReply = chatState.streamingReply ?: chatState.lastVoiceReply
        if (!displayReply.isNullOrBlank()) {
          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
          ) {
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = settings.assistantName,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = {
                    if (voiceState.isSpeaking) onStopSpeaking() else onSpeakReply(displayReply)
                  },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    imageVector = if (voiceState.isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                    contentDescription = if (voiceState.isSpeaking) "Stop speaking" else "Replay response",
                    tint = CyanPulse,
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              FormattedMessageText(
                text = displayReply,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
        }

        // Voice Control Row: Mute | Large Push-to-Talk Mic | Stop Speaking
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          OutlinedButton(
            onClick = onToggleMute,
            shape = CircleShape,
            modifier = Modifier
              .size(54.dp)
              .testTag("voice_mute_pill_button"),
            contentPadding = PaddingValues(0.dp),
          ) {
            Icon(
              imageVector = if (voiceState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
              contentDescription = if (voiceState.isMuted) "Unmute" else "Mute",
              tint = if (voiceState.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
          }

          Surface(
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
              .size(80.dp)
              .clip(CircleShape)
              .background(
                brush = if (voiceState.isListening) {
                  Brush.linearGradient(listOf(MaterialTheme.colorScheme.error, RoyalViolet))
                } else {
                  Brush.linearGradient(listOf(ElectricBlue, RoyalViolet))
                }
              )
              .testTag("voice_mic_button")
              .clickable {
                if (voiceState.isListening) {
                  onStopListening()
                } else {
                  val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                  ) == PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    onStartVoiceTurn()
                  } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                }
              },
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (voiceState.isListening) "Stop listening" else "Start speaking",
                tint = Color.White,
                modifier = Modifier.size(36.dp),
              )
            }
          }

          OutlinedButton(
            onClick = onStopSpeaking,
            enabled = voiceState.isSpeaking,
            shape = CircleShape,
            modifier = Modifier
              .size(54.dp)
              .testTag("voice_stop_speaking_button"),
            contentPadding = PaddingValues(0.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Stop,
              contentDescription = "Stop speaking",
              tint = if (voiceState.isSpeaking) CyanPulse else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Auto-Speak Responses",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Automatically match Hindi/English & move avatar lips during speech",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = autoSpeakEnabled,
              onCheckedChange = onToggleAutoSpeak,
              modifier = Modifier.testTag("auto_speak_switch"),
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  if (showVoicePicker) {
    VoiceSelectionDialog(
      voices = voiceState.availableVoices,
      selectedVoiceName = settings.selectedVoiceName,
      onSelectVoice = { name ->
        onSelectVoice(name)
        showVoicePicker = false
      },
      onDismiss = { showVoicePicker = false },
    )
  }
}

@Composable
private fun VoiceSelectionDialog(
  voices: List<VoiceOption>,
  selectedVoiceName: String?,
  onSelectVoice: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Select Assistant Voice") },
    text = {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.height(280.dp),
      ) {
        item(key = "auto_voice") {
          val isDefault = selectedVoiceName.isNullOrBlank()
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onSelectVoice("") }
              .padding(10.dp),
          ) {
            Text(
              text = "Auto Soft/Feminine Match (Hindi & English)",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            if (isDefault) {
              Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
        items(voices, key = { it.name }) { voice ->
          val isSelected = selectedVoiceName == voice.name
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onSelectVoice(voice.name) }
              .padding(10.dp),
          ) {
            Text(
              text = voice.displayLabel,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            if (isSelected) {
              Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
