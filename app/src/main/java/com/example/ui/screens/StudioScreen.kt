package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.model.AiToolType
import com.example.data.model.ImageGenUiState
import com.example.data.model.StudioTab
import com.example.data.model.UserSettings
import com.example.ui.StudioUiModel
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAiraColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
  settings: UserSettings,
  studioState: StudioUiModel,
  isImageGenConfigured: Boolean,
  onSelectTab: (StudioTab) -> Unit,
  onImagePromptChange: (String) -> Unit,
  onGenerateImage: () -> Unit,
  onSaveGeneratedImage: () -> Unit,
  onOptionChange: (String) -> Unit,
  onInputChange: (String) -> Unit,
  onRunTextTool: () -> Unit,
  onSaveToHistory: () -> Unit,
  onSpeakOutput: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val airaColors = LocalAiraColors.current

  val optionsForActiveTab = remember(studioState.activeTab) {
    when (studioState.activeTab) {
      StudioTab.IMAGE_GEN -> listOf("Futuristic Anime", "Cinematic Photo", "Digital Painting", "Minimalist 3D")
      StudioTab.WRITING -> listOf("Stories", "Emails", "Captions", "Ideas", "Articles")
      StudioTab.SUMMARIZER -> listOf("Bullet Points", "Simplify Content", "Executive Brief", "3 Key Takeaways")
      StudioTab.TRANSLATOR -> listOf(
        "Hindi", "English", "Bengali", "Assamese", "Urdu",
        "Spanish", "French", "German", "Arabic", "Japanese"
      )
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "${settings.assistantName} Creative Studio",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "AI Image Generator, Writing, Summarizer & Translator",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        // Horizontal Studio Tool Selector
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        ) {
          StudioTab.entries.forEach { tab ->
            val selected = studioState.activeTab == tab
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else airaColors.glassSurface,
              border = BorderStroke(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else airaColors.glassBorder,
              ),
              modifier = Modifier
                .testTag("studio_tab_${tab.name.lowercase()}")
                .clickable { onSelectTab(tab) },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              ) {
                Icon(
                  imageVector = studioTabIcon(tab),
                  contentDescription = null,
                  tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = tab.title,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        if (studioState.activeTab == StudioTab.IMAGE_GEN) {
          ImageGeneratorPanel(
            prompt = studioState.imagePrompt,
            stylePresets = optionsForActiveTab,
            imageGenState = studioState.imageGenState,
            isConfigured = isImageGenConfigured,
            onPromptChange = onImagePromptChange,
            onAppendStyle = { style ->
              val current = studioState.imagePrompt.trim()
              val next = if (current.isBlank()) style else "$current, $style style"
              onImagePromptChange(next)
            },
            onGenerate = onGenerateImage,
            onSaveImage = onSaveGeneratedImage,
          )
        } else {
          val mappedTool = when (studioState.activeTab) {
            StudioTab.WRITING -> AiToolType.WRITING_ASSISTANT
            StudioTab.SUMMARIZER -> AiToolType.SUMMARIZATION
            StudioTab.TRANSLATOR -> AiToolType.TRANSLATION
            StudioTab.IMAGE_GEN -> AiToolType.TRANSLATION
          }

          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = mappedTool.title,
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.weight(1f),
                )
                OperationalPill(label = "Gemini Ready")
              }
              Text(
                text = mappedTool.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                optionsForActiveTab.forEach { option ->
                  FilterChip(
                    selected = studioState.selectedOption == option,
                    onClick = { onOptionChange(option) },
                    label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                  )
                }
              }

              OutlinedTextField(
                value = studioState.inputText,
                onValueChange = onInputChange,
                placeholder = { Text(mappedTool.placeholder) },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("studio_input_field"),
              )

              if (!studioState.errorMessage.isNullOrBlank()) {
                Text(
                  text = studioState.errorMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }

              GradientActionButton(
                text = if (studioState.isRunning) "Generating…" else "Run ${mappedTool.title}",
                onClick = onRunTextTool,
                enabled = !studioState.isRunning,
                leadingIcon = {
                  if (studioState.isRunning) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      color = Color.White,
                      strokeWidth = 2.dp,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.AutoAwesome,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("studio_run_button"),
              )
            }
          }

          if (studioState.outputText.isNotBlank()) {
            GlassCard(
              modifier = Modifier.fillMaxWidth(),
              contentPadding = PaddingValues(16.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "Result",
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanPulse,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = { onSpeakOutput(studioState.outputText) },
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Read result aloud")
                  }
                  IconButton(
                    onClick = { clipboardManager.setText(AnnotatedString(studioState.outputText)) },
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result")
                  }
                  IconButton(
                    onClick = {
                      val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, studioState.outputText)
                      }
                      context.startActivity(Intent.createChooser(shareIntent, "Share AIRA Studio Result"))
                    },
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share result")
                  }
                  if (settings.saveHistoryEnabled) {
                    IconButton(
                      onClick = onSaveToHistory,
                      modifier = Modifier.size(40.dp),
                    ) {
                      Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save result to history")
                    }
                  }
                }
                FormattedMessageText(
                  text = studioState.outputText,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageGeneratorPanel(
  prompt: String,
  stylePresets: List<String>,
  imageGenState: ImageGenUiState,
  isConfigured: Boolean,
  onPromptChange: (String) -> Unit,
  onAppendStyle: (String) -> Unit,
  onGenerate: () -> Unit,
  onSaveImage: () -> Unit,
) {
  GlassCard(
    modifier = Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(16.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "AI Image Generator",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        OperationalPill(
          label = if (isConfigured) "Nano Banana 2.1" else "Not Configured",
          isReady = isConfigured,
        )
      }
      Text(
        text = "Describe any scene, artwork, or avatar concept to generate a custom image using Firebase AI Logic.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        stylePresets.forEach { preset ->
          FilterChip(
            selected = prompt.contains(preset, ignoreCase = true),
            onClick = { onAppendStyle(preset) },
            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
          )
        }
      }

      OutlinedTextField(
        value = prompt,
        onValueChange = onPromptChange,
        placeholder = { Text("e.g., Futuristic cyberpunk city skyline over glowing river at sunset") },
        minLines = 3,
        maxLines = 6,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("studio_image_prompt_input"),
      )

      GradientActionButton(
        text = if (imageGenState is ImageGenUiState.Loading) "Synthesizing Image…" else "Generate Image",
        onClick = onGenerate,
        enabled = isConfigured && imageGenState !is ImageGenUiState.Loading,
        leadingIcon = {
          if (imageGenState is ImageGenUiState.Loading) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = Color.White,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Image,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("studio_generate_image_button"),
      )

      when (imageGenState) {
        is ImageGenUiState.Idle -> Unit
        is ImageGenUiState.Loading -> {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier = Modifier.padding(16.dp),
            ) {
              CircularProgressIndicator(color = CyanPulse)
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Generating image (typically 20–60s)…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        is ImageGenUiState.Error -> {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = imageGenState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
        is ImageGenUiState.Success -> {
          Image(
            bitmap = imageGenState.bitmap.asImageBitmap(),
            contentDescription = "AI generated artwork for ${imageGenState.prompt}",
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .height(280.dp)
              .clip(RoundedCornerShape(16.dp))
              .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
          )
          OutlinedButton(
            onClick = onSaveImage,
            enabled = !imageGenState.savedToGallery,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("studio_save_image_button"),
          ) {
            Icon(
              imageVector = if (imageGenState.savedToGallery) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
              contentDescription = null,
              tint = if (imageGenState.savedToGallery) EmeraldSuccess else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (imageGenState.savedToGallery) "Saved to Pictures/AIRA AI" else "Save Generated Image")
          }
        }
      }
    }
  }
}

@Composable
private fun OperationalPill(label: String, isReady: Boolean = true) {
  Surface(
    shape = RoundedCornerShape(50),
    color = (if (isReady) EmeraldSuccess else MaterialTheme.colorScheme.error).copy(alpha = 0.16f),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (isReady) EmeraldSuccess else MaterialTheme.colorScheme.error,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

private fun studioTabIcon(tab: StudioTab): ImageVector = when (tab) {
  StudioTab.IMAGE_GEN -> Icons.Rounded.Image
  StudioTab.WRITING -> Icons.Rounded.EditNote
  StudioTab.SUMMARIZER -> Icons.Rounded.Summarize
  StudioTab.TRANSLATOR -> Icons.Rounded.Translate
}
