package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.core.NotificationHelper
import com.example.core.VoiceEngineState
import com.example.core.VoiceOption
import com.example.data.model.PreferredLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAiraColors
import com.google.firebase.auth.FirebaseUser
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  user: FirebaseUser?,
  settings: UserSettings,
  voiceState: VoiceEngineState,
  onSaveAssistantName: (String) -> Unit,
  onUpdateLanguage: (PreferredLanguage) -> Unit,
  onUpdateVoice: (String) -> Unit,
  onPreviewVoice: (String?) -> Unit,
  onUpdateSpeechRate: (Double) -> Unit,
  onUpdateThemeMode: (ThemeMode) -> Unit,
  onUpdateMemoryEnabled: (Boolean) -> Unit,
  onUpdateSaveHistoryEnabled: (Boolean) -> Unit,
  onUpdateNotificationsEnabled: (Boolean) -> Unit,
  onClearAllChatHistory: () -> Unit,
  onSignOut: () -> Unit,
  onNavigateBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val airaColors = LocalAiraColors.current
  var assistantNameDraft by remember(settings.assistantName) {
    mutableStateOf(settings.assistantName)
  }
  var speechRateSlider by remember(settings.speechRate) {
    mutableFloatStateOf(settings.speechRate.toFloat())
  }
  var showVoicePicker by remember { mutableStateOf(false) }
  var showClearHistoryDialog by remember { mutableStateOf(false) }
  var notificationStatusMsg by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(settings.assistantName) {
    assistantNameDraft = settings.assistantName
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      onUpdateNotificationsEnabled(true)
      NotificationHelper.ensureChannel(context)
      notificationStatusMsg = "Notifications enabled."
    } else {
      onUpdateNotificationsEnabled(false)
      notificationStatusMsg = "Notification permission was denied in system settings."
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        navigationIcon = {
          if (onNavigateBack != null) {
            IconButton(onClick = onNavigateBack) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
              )
            }
          }
        },
        title = {
          Text(
            text = "Settings & Personalization",
            style = MaterialTheme.typography.titleLarge,
          )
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        // Profile Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            if (user?.photoUrl != null) {
              AsyncImage(
                model = user.photoUrl,
                contentDescription = "Google account profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(52.dp)
                  .clip(CircleShape),
              )
            } else {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Profile",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = user?.displayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = user?.email.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier.testTag("sign_out_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sign Out")
            }
          }
        }

        // Personalization Section
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Assistant Personalization",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedTextField(
                value = assistantNameDraft,
                onValueChange = { if (it.length <= 30) assistantNameDraft = it },
                label = { Text("Assistant Name") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("assistant_name_input"),
              )
              Button(
                onClick = { onSaveAssistantName(assistantNameDraft) },
                enabled = assistantNameDraft.isNotBlank() && assistantNameDraft.trim() != settings.assistantName,
                modifier = Modifier
                  .height(52.dp)
                  .testTag("save_assistant_name_button"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text("Save")
              }
            }

            Text(
              text = "Language & Auto-Detection",
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PreferredLanguage.entries.forEach { lang ->
                FilterChip(
                  selected = settings.languageEnum == lang,
                  onClick = { onUpdateLanguage(lang) },
                  label = { Text(lang.label, style = MaterialTheme.typography.labelMedium) },
                )
              }
            }

            Text(
              text = "Appearance Theme",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              ThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = settings.themeEnum == mode,
                  onClick = { onUpdateThemeMode(mode) },
                  label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("theme_${mode.name.lowercase()}_chip"),
                )
              }
            }
          }
        }

        // Voice Settings
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Voice & Speech",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )

            val currentVoiceLabel = voiceState.availableVoices
              .firstOrNull { it.name == settings.selectedVoiceName }
              ?.displayLabel
              ?: "System Default (Auto Hindi/English)"

            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = "Assistant Voice", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = currentVoiceLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = { showVoicePicker = true },
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.RecordVoiceOver,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Select")
              }
            }

            Text(
              text = "Speech Rate: ${((speechRateSlider * 10).roundToInt() / 10.0)}x",
              style = MaterialTheme.typography.labelLarge,
            )
            Slider(
              value = speechRateSlider,
              onValueChange = { speechRateSlider = it },
              onValueChangeFinished = { onUpdateSpeechRate(speechRateSlider.toDouble()) },
              valueRange = 0.6f..1.8f,
            )

            OutlinedButton(
              onClick = { onPreviewVoice(settings.selectedVoiceName) },
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("Preview Voice")
            }
          }
        }

        // Privacy & Chat History
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Privacy & Chat History",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )

            SettingsSwitchRow(
              title = "Personal Memory",
              subtitle = "Use your approved memories to personalize replies",
              checked = settings.memoryEnabled,
              onCheckedChange = onUpdateMemoryEnabled,
            )

            SettingsSwitchRow(
              title = "Save Chat History",
              subtitle = "Sync conversations securely to your private cloud account",
              checked = settings.saveHistoryEnabled,
              onCheckedChange = onUpdateSaveHistoryEnabled,
            )

            OutlinedButton(
              onClick = { showClearHistoryDialog = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("clear_history_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Clear All Chat History", color = MaterialTheme.colorScheme.error)
            }
          }
        }

        // Notifications
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Notifications",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            SettingsSwitchRow(
              title = "Assistant Alerts",
              subtitle = "Allow helpful reminders and daily AI summaries",
              checked = settings.notificationsEnabled,
              onCheckedChange = { enable ->
                if (enable) {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                  ) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    NotificationHelper.ensureChannel(context)
                    onUpdateNotificationsEnabled(true)
                  }
                } else {
                  onUpdateNotificationsEnabled(false)
                }
              },
            )
            if (settings.notificationsEnabled) {
              OutlinedButton(
                onClick = {
                  NotificationHelper.showAssistantNotification(
                    context = context,
                    title = "${settings.assistantName} is ready",
                    body = "Notifications are active for reminders and daily briefs.",
                  )
                },
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send Test Alert")
              }
            }
            if (!notificationStatusMsg.isNullOrBlank()) {
              Text(
                text = notificationStatusMsg.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // About AIRA AI
        GlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("about_aira_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "About AIRA AI",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = "AIRA AI v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = "Powered by Google Gemini via Firebase AI Logic with App Check, Cloud Firestore sync, push-to-talk voice + live VTuber lip sync, AI Vision, Creative Studio, and Google Search grounding.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(28.dp))
      }
    }
  }

  if (showVoicePicker) {
    VoicePickerDialog(
      voices = voiceState.availableVoices,
      selectedVoiceName = settings.selectedVoiceName,
      onSelectVoice = { voiceName ->
        onUpdateVoice(voiceName)
        showVoicePicker = false
      },
      onDismiss = { showVoicePicker = false },
    )
  }

  if (showClearHistoryDialog) {
    AlertDialog(
      onDismissRequest = { showClearHistoryDialog = false },
      title = { Text("Clear all chat history?") },
      text = {
        Text("All saved conversations and messages will be permanently deleted from your account.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onClearAllChatHistory()
            showClearHistoryDialog = false
          }
        ) {
          Text("Clear History", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun VoicePickerDialog(
  voices: List<VoiceOption>,
  selectedVoiceName: String?,
  onSelectVoice: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Select Voice") },
    text = {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.height(280.dp),
      ) {
        item(key = "default_voice") {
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
              text = "System Default (Auto Hindi/English)",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            if (isDefault) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
              )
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
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
              )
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
