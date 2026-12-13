package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MemorySuggestion
import com.example.ui.theme.AiraMonoFontFamily
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAiraColors
import com.example.ui.theme.RoyalViolet

@Composable
fun AiraAvatarOrb(
  modifier: Modifier = Modifier,
  size: Dp = 84.dp,
  isActive: Boolean = true,
  pulseIntensity: Float = 0f,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "aira_orb")
  val breathing by infiniteTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "breathing"
  )
  val haloAlpha by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.85f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "halo_alpha"
  )

  val dynamicScale = if (isActive) {
    breathing + (pulseIntensity.coerceIn(0f, 1f) * 0.14f)
  } else {
    1f
  }
  val airaColors = LocalAiraColors.current

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = this.size.minDimension / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            ElectricBlue.copy(alpha = if (isActive) haloAlpha * 0.45f else 0.18f),
            RoyalViolet.copy(alpha = if (isActive) haloAlpha * 0.25f else 0.08f),
            Color.Transparent,
          )
        ),
        radius = radius * (1.0f + pulseIntensity * 0.18f),
      )
      drawCircle(
        brush = airaColors.glowBrush,
        radius = radius * 0.86f,
        style = Stroke(width = 2.dp.toPx()),
        alpha = if (isActive) haloAlpha else 0.45f,
      )
    }

    Image(
      painter = painterResource(id = R.drawable.img_aira_avatar),
      contentDescription = "AIRA AI assistant avatar",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(size * 0.78f)
        .scale(dynamicScale)
        .clip(CircleShape)
        .border(
          width = 1.5.dp,
          brush = airaColors.glowBrush,
          shape = CircleShape,
        )
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: RoundedCornerShape = RoundedCornerShape(22.dp),
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable () -> Unit,
) {
  val airaColors = LocalAiraColors.current
  Surface(
    modifier = modifier,
    shape = shape,
    color = airaColors.glassSurface,
    border = BorderStroke(1.dp, airaColors.glassBorder),
    tonalElevation = 2.dp,
  ) {
    Box(modifier = Modifier.padding(contentPadding)) {
      content()
    }
  }
}

@Composable
fun GradientActionButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: @Composable (() -> Unit)? = null,
) {
  val airaColors = LocalAiraColors.current
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(52.dp),
    shape = RoundedCornerShape(16.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = Color.White,
    ),
    contentPadding = PaddingValues(0.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          brush = if (enabled) airaColors.accentBrush else Brush.linearGradient(
            listOf(
              MaterialTheme.colorScheme.surfaceVariant,
              MaterialTheme.colorScheme.surfaceVariant,
            )
          ),
          shape = RoundedCornerShape(16.dp),
        )
        .padding(horizontal = 20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (leadingIcon != null) {
          leadingIcon()
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
          text = text,
          style = MaterialTheme.typography.labelLarge,
          color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun MemorySuggestionBanner(
  suggestion: MemorySuggestion?,
  onApprove: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = suggestion != null,
    enter = fadeIn() + expandVertically(),
    exit = fadeOut() + shrinkVertically(),
    modifier = modifier,
  ) {
    if (suggestion != null) {
      GlassCard(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = CyanPulse,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Save to Memory? (${suggestion.category.label})",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .size(36.dp)
                .testTag("dismiss_memory_suggestion_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss memory suggestion",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = suggestion.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("No Thanks")
            }
            Button(
              onClick = onApprove,
              modifier = Modifier
                .weight(1f)
                .testTag("approve_memory_suggestion_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Approve & Save")
            }
          }
        }
      }
    }
  }
}

private sealed interface MarkdownSegment {
  data class Prose(val text: String) : MarkdownSegment
  data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private fun splitMarkdownSegments(raw: String): List<MarkdownSegment> {
  val segments = mutableListOf<MarkdownSegment>()
  val fenceRegex = Regex("```([a-zA-Z0-9_+#.-]*)\\n([\\s\\S]*?)```")
  var lastIndex = 0
  for (match in fenceRegex.findAll(raw)) {
    if (match.range.first > lastIndex) {
      val prose = raw.substring(lastIndex, match.range.first).trim()
      if (prose.isNotEmpty()) segments += MarkdownSegment.Prose(prose)
    }
    val lang = match.groupValues[1].ifBlank { "code" }
    val code = match.groupValues[2].trimEnd()
    segments += MarkdownSegment.CodeBlock(lang, code)
    lastIndex = match.range.last + 1
  }
  if (lastIndex < raw.length) {
    val tail = raw.substring(lastIndex).trim()
    if (tail.isNotEmpty()) segments += MarkdownSegment.Prose(tail)
  }
  if (segments.isEmpty() && raw.isNotBlank()) {
    segments += MarkdownSegment.Prose(raw)
  }
  return segments
}

@Composable
fun FormattedMessageText(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current
  val codeBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
  val segments = remember(text) { splitMarkdownSegments(text) }

  Column(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier,
  ) {
    segments.forEach { segment ->
      when (segment) {
        is MarkdownSegment.Prose -> {
          val annotated = buildAnnotatedFormattedText(segment.text, codeBg, MaterialTheme.colorScheme.primary)
          Text(
            text = annotated,
            style = MaterialTheme.typography.bodyLarge.copy(color = color),
          )
        }
        is MarkdownSegment.CodeBlock -> {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0A0F24),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color(0xFF131A38))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text(
                  text = segment.language.lowercase(),
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = AiraMonoFontFamily),
                  color = CyanPulse,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { clipboardManager.setText(AnnotatedString(segment.code)) },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy code snippet",
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(12.dp),
              ) {
                Text(
                  text = segment.code,
                  style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = AiraMonoFontFamily,
                    color = Color(0xFFE2E8F0),
                    lineHeight = 19.sp,
                  ),
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun buildAnnotatedFormattedText(raw: String, codeBg: Color, accentColor: Color): AnnotatedString {
  return buildAnnotatedString {
    val lines = raw.lines()
    lines.forEachIndexed { lineIdx, line ->
      val trimmedStart = line.trimStart()
      when {
        trimmedStart.startsWith("### ") -> {
          withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = accentColor)) {
            appendInlineMarkdown(trimmedStart.removePrefix("### "), codeBg)
          }
        }
        trimmedStart.startsWith("## ") -> {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, color = accentColor)) {
            appendInlineMarkdown(trimmedStart.removePrefix("## "), codeBg)
          }
        }
        trimmedStart.startsWith("# ") -> {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, color = accentColor)) {
            appendInlineMarkdown(trimmedStart.removePrefix("# "), codeBg)
          }
        }
        trimmedStart.startsWith("- ") || trimmedStart.startsWith("* ") -> {
          append("  • ")
          appendInlineMarkdown(trimmedStart.drop(2), codeBg)
        }
        else -> {
          appendInlineMarkdown(line, codeBg)
        }
      }
      if (lineIdx < lines.lastIndex) {
        append('\n')
      }
    }
  }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(raw: String, codeBg: Color) {
  var i = 0
  val n = raw.length
  while (i < n) {
    when {
      raw.startsWith("**", i) -> {
        val end = raw.indexOf("**", i + 2)
        if (end != -1) {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(raw.substring(i + 2, end))
          }
          i = end + 2
        } else {
          append("**")
          i += 2
        }
      }
      raw[i] == '*' && (i + 1 < n && raw[i + 1] != ' ') -> {
        val end = raw.indexOf('*', i + 1)
        if (end != -1 && end > i + 1) {
          withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
            append(raw.substring(i + 1, end))
          }
          i = end + 1
        } else {
          append('*')
          i++
        }
      }
      raw[i] == '`' -> {
        val end = raw.indexOf('`', i + 1)
        if (end != -1) {
          withStyle(
            SpanStyle(
              fontFamily = AiraMonoFontFamily,
              background = codeBg,
            )
          ) {
            append(" ${raw.substring(i + 1, end)} ")
          }
          i = end + 1
        } else {
          append('`')
          i++
        }
      }
      else -> {
        append(raw[i])
        i++
      }
    }
  }
}
