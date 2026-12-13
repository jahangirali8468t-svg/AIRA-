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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.ImageUtils
import com.example.data.model.UserSettings
import com.example.data.model.VisionTaskMode
import com.example.ui.VisionUiModel
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.LocalAiraColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VisionScreen(
  settings: UserSettings,
  visionState: VisionUiModel,
  onSelectMode: (VisionTaskMode) -> Unit,
  onQuestionChange: (String) -> Unit,
  onSetImage: (Bitmap?) -> Unit,
  onAnalyze: () -> Unit,
  onSaveToHistory: () -> Unit,
  onSpeakOutput: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val airaColors = LocalAiraColors.current
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  var localError by remember { mutableStateOf<String?>(null) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val bmp = ImageUtils.decodeSampledBitmap(context, uri)
      if (bmp != null) {
        localError = null
        onSetImage(bmp)
      } else {
        localError = "Could not load selected image."
      }
    }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture()
  ) { success ->
    val uri = pendingCameraUri
    if (success && uri != null) {
      val bmp = ImageUtils.decodeSampledBitmap(context, uri)
      if (bmp != null) {
        localError = null
        onSetImage(bmp)
      }
    }
  }

  val cameraPermLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      val uri = ImageUtils.createTempCameraUri(context)
      pendingCameraUri = uri
      cameraLauncher.launch(uri)
    } else {
      localError = "Camera permission is required to capture a photo."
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
              text = "AI Vision",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Object ID, document OCR & simple photo explanations",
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
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(16.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedButton(
                onClick = {
                  photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("vision_gallery_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PhotoLibrary,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload Photo")
              }

              OutlinedButton(
                onClick = {
                  val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                  ) == PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    val uri = ImageUtils.createTempCameraUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                  } else {
                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                  }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("vision_camera_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CameraAlt,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Take Photo")
              }
            }

            if (visionState.selectedImage != null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(220.dp),
              ) {
                Image(
                  bitmap = visionState.selectedImage.asImageBitmap(),
                  contentDescription = "Selected image for AI vision analysis",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
                )
                Surface(
                  shape = CircleShape,
                  color = Color.Black.copy(alpha = 0.72f),
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clickable { onSetImage(null) },
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Remove image",
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            } else {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(120.dp),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(16.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = null,
                    tint = CyanPulse,
                    modifier = Modifier.size(32.dp),
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Select a photo or capture with camera to identify objects, read documents, or ask questions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Text(
              text = "Analysis Mode",
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              VisionTaskMode.entries.forEach { mode ->
                FilterChip(
                  selected = visionState.selectedMode == mode,
                  onClick = { onSelectMode(mode) },
                  label = { Text(mode.title, style = MaterialTheme.typography.labelMedium) },
                  modifier = Modifier.testTag("vision_mode_${mode.name.lowercase()}"),
                )
              }
            }

            OutlinedTextField(
              value = visionState.questionText,
              onValueChange = onQuestionChange,
              label = { Text("Question (optional)") },
              placeholder = { Text(visionState.selectedMode.subtitle) },
              minLines = 2,
              maxLines = 4,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("vision_question_input"),
            )

            val err = localError ?: visionState.errorMessage
            if (!err.isNullOrBlank()) {
              Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            GradientActionButton(
              text = if (visionState.isAnalyzing) "Analyzing Image…" else "Analyze Image",
              onClick = {
                localError = null
                onAnalyze()
              },
              enabled = !visionState.isAnalyzing,
              leadingIcon = {
                if (visionState.isAnalyzing) {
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
                .testTag("vision_analyze_button"),
            )
          }
        }

        if (visionState.outputText.isNotBlank()) {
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
                  text = "${settings.assistantName} Vision Analysis",
                  style = MaterialTheme.typography.titleMedium,
                  color = CyanPulse,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { onSpeakOutput(visionState.outputText) },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(Icons.Rounded.VolumeUp, contentDescription = "Read vision explanation aloud")
                }
                IconButton(
                  onClick = { clipboardManager.setText(AnnotatedString(visionState.outputText)) },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy explanation")
                }
                IconButton(
                  onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, visionState.outputText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Vision Explanation"))
                  },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = "Share explanation")
                }
                if (settings.saveHistoryEnabled) {
                  IconButton(
                    onClick = onSaveToHistory,
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save to history")
                  }
                }
              }

              FormattedMessageText(
                text = visionState.outputText,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}
