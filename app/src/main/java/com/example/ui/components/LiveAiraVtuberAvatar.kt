package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class VtuberAvatarState {
  IDLE,
  GREETING,
  LISTENING,
  THINKING,
  SPEAKING,
  HAPPY,
  SURPRISED,
}

private val HairBaseDark = Color(0xFF1E1038)
private val HairMidViolet = Color(0xFF331B5E)
private val HairHighlight = Color(0xFF7E4CE0)
private val SkinLight = Color(0xFFFFEDE8)
private val SkinShadow = Color(0xFFF3CFCB)
private val BlushPink = Color(0xFFFF7AA8)
private val EyeIrisTop = Color(0xFF3B1278)
private val EyeIrisMid = Color(0xFF7C3AED)
private val EyeIrisBottom = Color(0xFFC084FC)
private val OutfitBlack = Color(0xFF101324)
private val OutfitDarkSlate = Color(0xFF1A1F38)
private val NeonViolet = Color(0xFFA855F7)
private val NeonCyan = Color(0xFF22D3EE)
private val HeadphoneShell = Color(0xFF14182D)
private val MouthInterior = Color(0xFF5D1935)
private val MouthTongue = Color(0xFFFF8AA8)

@Composable
fun LiveAiraVtuberAvatar(
  state: VtuberAvatarState,
  modifier: Modifier = Modifier,
  size: Dp = 180.dp,
  isSpeaking: Boolean = false,
  speechRmsOrPulse: Float = 0f,
  listeningRms: Float = 0f,
  interactiveGreeting: Boolean = true,
  onAvatarTapped: (() -> Unit)? = null,
) {
  var tapOverrideState by remember { mutableStateOf<VtuberAvatarState?>(null) }
  var tapCycle by remember { mutableLongStateOf(0L) }

  LaunchedEffect(tapCycle) {
    if (tapCycle > 0L) {
      tapOverrideState = if (tapCycle % 2L == 1L) VtuberAvatarState.GREETING else VtuberAvatarState.HAPPY
      delay(1900L)
      tapOverrideState = null
    }
  }

  val effectiveState = if (isSpeaking) {
    VtuberAvatarState.SPEAKING
  } else {
    tapOverrideState ?: state
  }

  val infinite = rememberInfiniteTransition(label = "aira_vtuber_rig")

  // 1. Breathing cycle (smooth ~3.2s sine)
  val breathPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "breath_phase"
  )

  // 2. Hair sway & ambient ring cycle
  val swayPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 4200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "sway_phase"
  )

  // 3. Natural periodic blinking (closed briefly around t in 0.92..0.98)
  val blinkTimeline by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3900, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "blink_timeline"
  )

  // 4. Wave cycle for greeting / hand waving
  val wavePhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 760, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "wave_phase"
  )

  // 5. Strict lip sync: ONLY non-zero while actively speaking; closed otherwise
  val targetMouthOpen = if (isSpeaking) {
    speechRmsOrPulse.coerceIn(0.12f, 1.0f)
  } else {
    0f
  }
  val mouthOpen by animateFloatAsState(
    targetValue = targetMouthOpen,
    animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
    label = "mouth_open"
  )

  val targetHeadTilt = when (effectiveState) {
    VtuberAvatarState.THINKING -> 6.5f
    VtuberAvatarState.LISTENING -> -3.5f + sin(swayPhase) * 1.5f
    VtuberAvatarState.GREETING -> -4.0f + sin(wavePhase) * 2.0f
    VtuberAvatarState.HAPPY -> -2.5f
    VtuberAvatarState.SURPRISED -> 1.5f
    VtuberAvatarState.SPEAKING -> sin(swayPhase * 1.4f) * 2.5f
    VtuberAvatarState.IDLE -> sin(swayPhase) * 1.8f
  }
  val headTilt by animateFloatAsState(
    targetValue = targetHeadTilt,
    animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
    label = "head_tilt"
  )

  val headGlowAlpha by animateFloatAsState(
    targetValue = when (effectiveState) {
      VtuberAvatarState.LISTENING -> 0.95f
      VtuberAvatarState.SPEAKING -> 0.88f
      VtuberAvatarState.THINKING -> 0.78f
      VtuberAvatarState.HAPPY, VtuberAvatarState.GREETING -> 0.82f
      else -> 0.48f
    },
    animationSpec = tween(durationMillis = 320),
    label = "glow_alpha"
  )

  val blinkClosedFactor = when {
    effectiveState == VtuberAvatarState.HAPPY -> 1f
    blinkTimeline in 0.92f..0.95f -> ((blinkTimeline - 0.92f) / 0.03f).coerceIn(0f, 1f)
    blinkTimeline in 0.95f..0.985f -> (1f - (blinkTimeline - 0.95f) / 0.035f).coerceIn(0f, 1f)
    else -> 0f
  }

  val breathOffset = sin(breathPhase)
  val hairSway = sin(swayPhase)

  val interactionSource = remember { MutableInteractionSource() }
  val stateDesc = "AIRA live avatar in ${effectiveState.name.lowercase()} state"

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(size)
      .testTag("aira_vtuber_avatar")
      .semantics {
        contentDescription = stateDesc
      }
      .then(
        if (interactiveGreeting || onAvatarTapped != null) {
          Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
          ) {
            if (interactiveGreeting) tapCycle += 1L
            onAvatarTapped?.invoke()
          }
        } else {
          Modifier
        }
      )
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = this.size.width
      val h = this.size.height
      val cx = w / 2f
      val cy = h / 2f
      val radius = minOf(w, h) * 0.48f

      // Subtle holographic backdrop ring & frame
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            NeonViolet.copy(alpha = 0.28f * headGlowAlpha),
            NeonCyan.copy(alpha = 0.14f * headGlowAlpha),
            Color.Transparent,
          ),
          center = Offset(cx, cy),
          radius = radius * 1.05f,
        ),
        radius = radius * 1.05f,
        center = Offset(cx, cy),
      )

      // Listening / Speaking reactive pulse halo
      if (effectiveState == VtuberAvatarState.LISTENING || effectiveState == VtuberAvatarState.SPEAKING) {
        val pulseBoost = if (effectiveState == VtuberAvatarState.LISTENING) {
          listeningRms.coerceIn(0f, 1f) * 0.08f
        } else {
          mouthOpen * 0.06f
        }
        drawCircle(
          color = if (effectiveState == VtuberAvatarState.LISTENING) NeonCyan else NeonViolet,
          radius = radius * (0.94f + pulseBoost),
          center = Offset(cx, cy),
          style = Stroke(width = (2.4f).dp.toPx()),
          alpha = 0.65f,
        )
      }

      // Clip cleanly to circular avatar frame
      val clipPath = Path().apply {
        addOval(
          androidx.compose.ui.geometry.Rect(
            left = cx - radius * 0.92f,
            top = cy - radius * 0.92f,
            right = cx + radius * 0.92f,
            bottom = cy + radius * 0.92f,
          )
        )
      }

      // Dark cosmic aura background inside circle
      drawCircle(
        brush = Brush.verticalGradient(
          colors = listOf(Color(0xFF15183A), Color(0xFF0A0D22)),
        ),
        radius = radius * 0.92f,
        center = Offset(cx, cy),
      )

      clipPath(clipPath) {
        val breathPx = breathOffset * radius * 0.018f
        val headBobPx = breathOffset * radius * 0.022f

        // --- 1. LONG BACK HAIR (sways gently) ---
        drawBackHair(
          cx = cx,
          cy = cy + headBobPx,
          r = radius,
          sway = hairSway,
        )

        // --- 2. FUTURISTIC BLACK & PURPLE OUTFIT ---
        drawOutfitAndTorso(
          cx = cx,
          cy = cy + breathPx,
          r = radius,
          glowAlpha = headGlowAlpha,
        )

        // --- 3. NECK & HEAD RIG (rotates gently with headTilt) ---
        val headPivot = Offset(cx, cy + radius * 0.14f + headBobPx)
        rotate(degrees = headTilt, pivot = headPivot) {
          // Headphone rear band & glowing cat ears
          drawCatEarHeadphones(
            cx = cx,
            cy = cy + headBobPx,
            r = radius,
            glowAlpha = headGlowAlpha,
            isListening = effectiveState == VtuberAvatarState.LISTENING,
          )

          // Face contour + anime chin
          drawFaceAndNeck(
            cx = cx,
            cy = cy + headBobPx,
            r = radius,
            showBlush = effectiveState == VtuberAvatarState.HAPPY ||
              effectiveState == VtuberAvatarState.GREETING ||
              effectiveState == VtuberAvatarState.SPEAKING,
          )

          // Eyes (purple iris, blink, happy ^ ^, surprised wide, thinking glance)
          drawAnimeEyes(
            cx = cx,
            cy = cy + headBobPx,
            r = radius,
            state = effectiveState,
            blinkClosed = blinkClosedFactor,
          )

          // Mouth (smile when idle/greeting/happy, surprised 'o', lip-synced when speaking)
          drawMouth(
            cx = cx,
            cy = cy + headBobPx,
            r = radius,
            state = effectiveState,
            mouthOpen = mouthOpen,
          )

          // Side locks & bangs (sway subtly in front of temples/forehead)
          drawFrontHairAndSideLocks(
            cx = cx,
            cy = cy + headBobPx,
            r = radius,
            sway = hairSway,
          )

          // Ear cups overlapping temples
          drawHeadphoneCups(
            cx = cx,
            cy = cy + headBobPx,
            r = radius,
            glowAlpha = headGlowAlpha,
          )
        }

        // --- 4. HAND WAVING (on GREETING) ---
        if (effectiveState == VtuberAvatarState.GREETING) {
          drawWavingHand(
            cx = cx,
            cy = cy + breathPx,
            r = radius,
            waveAngle = sin(wavePhase) * 16f,
          )
        }

        // --- 5. THINKING / HAPPY SPARKLES ---
        if (effectiveState == VtuberAvatarState.THINKING) {
          drawThinkingIndicator(cx = cx, cy = cy, r = radius, phase = swayPhase)
        } else if (effectiveState == VtuberAvatarState.HAPPY || effectiveState == VtuberAvatarState.GREETING) {
          drawSparkleAccents(cx = cx, cy = cy, r = radius, phase = breathPhase)
        }
      }

      // Outer gradient border ring
      drawCircle(
        brush = Brush.linearGradient(
          colors = listOf(NeonCyan, Color(0xFF3B82F6), NeonViolet),
        ),
        radius = radius * 0.92f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx()),
        alpha = 0.85f,
      )
    }
  }
}

private fun DrawScope.drawBackHair(cx: Float, cy: Float, r: Float, sway: Float) {
  val swayX = sway * r * 0.045f
  val path = Path().apply {
    moveTo(cx - r * 0.46f, cy - r * 0.25f)
    cubicTo(
      cx - r * 0.68f, cy + r * 0.15f,
      cx - r * 0.72f + swayX, cy + r * 0.65f,
      cx - r * 0.54f + swayX, cy + r * 0.98f,
    )
    lineTo(cx + r * 0.56f + swayX, cy + r * 0.98f)
    cubicTo(
      cx + r * 0.72f + swayX, cy + r * 0.65f,
      cx + r * 0.68f, cy + r * 0.15f,
      cx + r * 0.46f, cy - r * 0.25f,
    )
    cubicTo(
      cx + r * 0.35f, cy - r * 0.64f,
      cx - r * 0.35f, cy - r * 0.64f,
      cx - r * 0.46f, cy - r * 0.25f,
    )
    close()
  }
  drawPath(
    path = path,
    brush = Brush.verticalGradient(
      colors = listOf(HairBaseDark, HairMidViolet, Color(0xFF140928)),
      startY = cy - r * 0.6f,
      endY = cy + r,
    ),
  )
}

private fun DrawScope.drawOutfitAndTorso(cx: Float, cy: Float, r: Float, glowAlpha: Float) {
  // Shoulders & futuristic dark jacket
  val bodyPath = Path().apply {
    moveTo(cx - r * 0.56f, cy + r * 0.96f)
    cubicTo(
      cx - r * 0.52f, cy + r * 0.55f,
      cx - r * 0.34f, cy + r * 0.38f,
      cx - r * 0.14f, cy + r * 0.34f,
    )
    lineTo(cx + r * 0.14f, cy + r * 0.34f)
    cubicTo(
      cx + r * 0.34f, cy + r * 0.38f,
      cx + r * 0.52f, cy + r * 0.55f,
      cx + r * 0.56f, cy + r * 0.96f,
    )
    close()
  }
  drawPath(
    path = bodyPath,
    brush = Brush.verticalGradient(
      colors = listOf(OutfitDarkSlate, OutfitBlack),
      startY = cy + r * 0.3f,
      endY = cy + r,
    ),
  )

  // Glowing purple lapels / trim
  val lapelPath = Path().apply {
    moveTo(cx - r * 0.26f, cy + r * 0.40f)
    lineTo(cx, cy + r * 0.72f)
    lineTo(cx + r * 0.26f, cy + r * 0.40f)
  }
  drawPath(
    path = lapelPath,
    brush = Brush.linearGradient(colors = listOf(NeonViolet, NeonCyan)),
    style = Stroke(width = r * 0.032f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    alpha = 0.85f * glowAlpha,
  )

  // Glowing chest core diamond emblem
  val coreY = cy + r * 0.78f
  val diamond = Path().apply {
    moveTo(cx, coreY - r * 0.065f)
    lineTo(cx + r * 0.052f, coreY)
    lineTo(cx, coreY + r * 0.065f)
    lineTo(cx - r * 0.052f, coreY)
    close()
  }
  drawPath(
    path = diamond,
    brush = Brush.radialGradient(
      colors = listOf(Color.White, NeonCyan, NeonViolet),
      center = Offset(cx, coreY),
      radius = r * 0.08f,
    ),
    alpha = 0.9f * glowAlpha,
  )
}

private fun DrawScope.drawCatEarHeadphones(
  cx: Float,
  cy: Float,
  r: Float,
  glowAlpha: Float,
  isListening: Boolean,
) {
  val headTopY = cy - r * 0.44f
  // Sleek headband arc
  drawArc(
    color = HeadphoneShell,
    startAngle = 195f,
    sweepAngle = 150f,
    useCenter = false,
    topLeft = Offset(cx - r * 0.46f, cy - r * 0.56f),
    size = Size(r * 0.92f, r * 0.92f),
    style = Stroke(width = r * 0.085f, cap = StrokeCap.Round),
  )
  drawArc(
    brush = Brush.linearGradient(colors = listOf(NeonViolet, NeonCyan, NeonViolet)),
    startAngle = 205f,
    sweepAngle = 130f,
    useCenter = false,
    topLeft = Offset(cx - r * 0.46f, cy - r * 0.56f),
    size = Size(r * 0.92f, r * 0.92f),
    style = Stroke(width = r * 0.018f, cap = StrokeCap.Round),
    alpha = 0.7f * glowAlpha,
  )

  // Left & Right Cat Ears
  listOf(-1f, 1f).forEach { dir ->
    val outerEar = Path().apply {
      moveTo(cx + dir * r * 0.16f, headTopY - r * 0.04f)
      lineTo(cx + dir * r * 0.38f, headTopY - r * 0.28f)
      lineTo(cx + dir * r * 0.42f, headTopY + r * 0.10f)
      close()
    }
    drawPath(path = outerEar, color = HeadphoneShell)
    drawPath(
      path = outerEar,
      color = NeonViolet,
      style = Stroke(width = r * 0.016f, join = StrokeJoin.Round),
      alpha = 0.7f * glowAlpha,
    )

    val innerEar = Path().apply {
      moveTo(cx + dir * r * 0.22f, headTopY - r * 0.03f)
      lineTo(cx + dir * r * 0.35f, headTopY - r * 0.20f)
      lineTo(cx + dir * r * 0.37f, headTopY + r * 0.05f)
      close()
    }
    drawPath(
      path = innerEar,
      brush = Brush.linearGradient(
        colors = if (isListening) listOf(NeonCyan, NeonViolet) else listOf(NeonViolet, Color(0xFF6366F1))
      ),
      alpha = glowAlpha,
    )
  }
}

private fun DrawScope.drawHeadphoneCups(cx: Float, cy: Float, r: Float, glowAlpha: Float) {
  listOf(-1f, 1f).forEach { dir ->
    val cupX = cx + dir * r * 0.39f
    val cupY = cy - r * 0.06f
    drawRoundRect(
      color = HeadphoneShell,
      topLeft = Offset(cupX - r * 0.065f, cupY - r * 0.13f),
      size = Size(r * 0.13f, r * 0.26f),
      cornerRadius = CornerRadius(r * 0.06f, r * 0.06f),
    )
    drawRoundRect(
      color = NeonCyan,
      topLeft = Offset(cupX - r * 0.028f, cupY - r * 0.08f),
      size = Size(r * 0.056f, r * 0.16f),
      cornerRadius = CornerRadius(r * 0.03f, r * 0.03f),
      style = Stroke(width = r * 0.018f),
      alpha = 0.85f * glowAlpha,
    )
  }
}

private fun DrawScope.drawFaceAndNeck(cx: Float, cy: Float, r: Float, showBlush: Boolean) {
  // Neck + futuristic choker
  drawRoundRect(
    color = SkinShadow,
    topLeft = Offset(cx - r * 0.095f, cy + r * 0.22f),
    size = Size(r * 0.19f, r * 0.20f),
    cornerRadius = CornerRadius(r * 0.04f, r * 0.04f),
  )
  drawRoundRect(
    color = OutfitBlack,
    topLeft = Offset(cx - r * 0.105f, cy + r * 0.29f),
    size = Size(r * 0.21f, r * 0.055f),
    cornerRadius = CornerRadius(r * 0.03f, r * 0.03f),
  )
  drawCircle(
    color = NeonCyan,
    radius = r * 0.02f,
    center = Offset(cx, cy + r * 0.318f),
  )

  // Anime face outline & gradient
  val facePath = Path().apply {
    moveTo(cx - r * 0.34f, cy - r * 0.16f)
    cubicTo(
      cx - r * 0.35f, cy - r * 0.44f,
      cx + r * 0.35f, cy - r * 0.44f,
      cx + r * 0.34f, cy - r * 0.16f,
    )
    cubicTo(
      cx + r * 0.34f, cy + r * 0.08f,
      cx + r * 0.20f, cy + r * 0.24f,
      cx, cy + r * 0.27f,
    )
    cubicTo(
      cx - r * 0.20f, cy + r * 0.24f,
      cx - r * 0.34f, cy + r * 0.08f,
      cx - r * 0.34f, cy - r * 0.16f,
    )
    close()
  }
  drawPath(
    path = facePath,
    brush = Brush.verticalGradient(
      colors = listOf(SkinLight, Color(0xFFFFE0DC)),
      startY = cy - r * 0.38f,
      endY = cy + r * 0.28f,
    ),
  )

  // Delicate anime blush on cheeks
  val blushAlpha = if (showBlush) 0.42f else 0.22f
  listOf(-1f, 1f).forEach { dir ->
    drawOval(
      color = BlushPink,
      topLeft = Offset(cx + dir * r * 0.18f - r * 0.07f, cy + r * 0.045f),
      size = Size(r * 0.14f, r * 0.065f),
      alpha = blushAlpha,
    )
  }

  // Tiny nose dot
  drawCircle(
    color = Color(0xFFD69F9E),
    radius = r * 0.012f,
    center = Offset(cx, cy + r * 0.065f),
  )
}

private fun DrawScope.drawAnimeEyes(
  cx: Float,
  cy: Float,
  r: Float,
  state: VtuberAvatarState,
  blinkClosed: Float,
) {
  val eyeY = cy - r * 0.055f
  val eyeOffsetX = r * 0.155f
  val gazeShiftX = if (state == VtuberAvatarState.THINKING) r * 0.025f else 0f
  val gazeShiftY = if (state == VtuberAvatarState.THINKING) -r * 0.02f else 0f
  val surprisedScale = if (state == VtuberAvatarState.SURPRISED) 1.18f else 1f

  listOf(-1f, 1f).forEach { dir ->
    val ex = cx + dir * eyeOffsetX

    // Eyebrows
    val browLift = when (state) {
      VtuberAvatarState.SURPRISED -> -r * 0.038f
      VtuberAvatarState.HAPPY, VtuberAvatarState.GREETING -> -r * 0.018f
      VtuberAvatarState.THINKING -> if (dir > 0) -r * 0.03f else 0f
      else -> 0f
    }
    val browPath = Path().apply {
      moveTo(ex - r * 0.07f, eyeY - r * 0.11f + browLift)
      quadraticTo(ex, eyeY - r * 0.135f + browLift, ex + r * 0.07f, eyeY - r * 0.11f + browLift)
    }
    drawPath(
      path = browPath,
      color = HairBaseDark,
      style = Stroke(width = r * 0.016f, cap = StrokeCap.Round),
    )

    if (state == VtuberAvatarState.HAPPY) {
      // Joyful ^ ^ curved anime eyes
      val happyArc = Path().apply {
        moveTo(ex - r * 0.075f, eyeY + r * 0.01f)
        quadraticTo(ex, eyeY - r * 0.065f, ex + r * 0.075f, eyeY + r * 0.01f)
      }
      drawPath(
        path = happyArc,
        color = HairBaseDark,
        style = Stroke(width = r * 0.028f, cap = StrokeCap.Round),
      )
    } else if (blinkClosed > 0.72f) {
      // Closed blink arc
      val blinkArc = Path().apply {
        moveTo(ex - r * 0.075f, eyeY)
        quadraticTo(ex, eyeY + r * 0.028f, ex + r * 0.075f, eyeY)
      }
      drawPath(
        path = blinkArc,
        color = HairBaseDark,
        style = Stroke(width = r * 0.026f, cap = StrokeCap.Round),
      )
    } else {
      val openRatio = (1f - blinkClosed).coerceIn(0.15f, 1f) * surprisedScale
      val eyeW = r * 0.135f
      val eyeH = r * 0.145f * openRatio

      // Sclera (white of eye)
      drawOval(
        color = Color.White,
        topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
        size = Size(eyeW, eyeH),
      )

      // Purple anime iris
      val irisW = eyeW * 0.74f
      val irisH = eyeH * 0.86f
      val ix = ex + gazeShiftX
      val iy = eyeY + gazeShiftY
      drawOval(
        brush = Brush.verticalGradient(
          colors = listOf(EyeIrisTop, EyeIrisMid, EyeIrisBottom),
          startY = iy - irisH / 2f,
          endY = iy + irisH / 2f,
        ),
        topLeft = Offset(ix - irisW / 2f, iy - irisH / 2f),
        size = Size(irisW, irisH),
      )

      // Dark pupil
      drawCircle(
        color = Color(0xFF1A0638),
        radius = irisW * 0.25f,
        center = Offset(ix, iy),
      )

      // Luminous anime catchlights
      drawCircle(
        color = Color.White,
        radius = irisW * 0.20f,
        center = Offset(ix - irisW * 0.22f, iy - irisH * 0.20f),
      )
      drawCircle(
        color = NeonCyan.copy(alpha = 0.85f),
        radius = irisW * 0.10f,
        center = Offset(ix + irisW * 0.20f, iy + irisH * 0.20f),
      )

      // Upper dark lash line
      val lash = Path().apply {
        moveTo(ex - eyeW * 0.56f, eyeY - eyeH * 0.15f)
        quadraticTo(ex, eyeY - eyeH * 0.58f, ex + eyeW * 0.56f, eyeY - eyeH * 0.15f)
      }
      drawPath(
        path = lash,
        color = HairBaseDark,
        style = Stroke(width = r * 0.026f, cap = StrokeCap.Round),
      )
    }
  }
}

private fun DrawScope.drawMouth(
  cx: Float,
  cy: Float,
  r: Float,
  state: VtuberAvatarState,
  mouthOpen: Float,
) {
  val my = cy + r * 0.145f

  when {
    // Lip-synced mouth ONLY moves when actively speaking (mouthOpen > 0.04)
    mouthOpen > 0.04f -> {
      val openW = r * (0.068f + mouthOpen * 0.032f)
      val openH = r * (0.025f + mouthOpen * 0.085f)
      drawOval(
        color = MouthInterior,
        topLeft = Offset(cx - openW, my - openH * 0.4f),
        size = Size(openW * 2f, openH * 1.4f),
      )
      // Soft pink tongue inside open mouth
      clipRect(
        left = cx - openW,
        top = my - openH * 0.4f,
        right = cx + openW,
        bottom = my + openH,
      ) {
        drawOval(
          color = MouthTongue,
          topLeft = Offset(cx - openW * 0.65f, my + openH * 0.25f),
          size = Size(openW * 1.3f, openH * 0.9f),
        )
      }
    }

    state == VtuberAvatarState.SURPRISED -> {
      drawOval(
        color = MouthInterior,
        topLeft = Offset(cx - r * 0.04f, my - r * 0.025f),
        size = Size(r * 0.08f, r * 0.085f),
      )
    }

    state == VtuberAvatarState.HAPPY || state == VtuberAvatarState.GREETING -> {
      val smile = Path().apply {
        moveTo(cx - r * 0.075f, my - r * 0.01f)
        quadraticTo(cx, my + r * 0.065f, cx + r * 0.075f, my - r * 0.01f)
      }
      drawPath(
        path = smile,
        color = Color(0xFFB24B6E),
        style = Stroke(width = r * 0.022f, cap = StrokeCap.Round),
      )
    }

    state == VtuberAvatarState.THINKING -> {
      val hmm = Path().apply {
        moveTo(cx - r * 0.04f, my + r * 0.01f)
        quadraticTo(cx, my - r * 0.01f, cx + r * 0.045f, my + r * 0.005f)
      }
      drawPath(
        path = hmm,
        color = Color(0xFF9F536E),
        style = Stroke(width = r * 0.018f, cap = StrokeCap.Round),
      )
    }

    else -> {
      // Gentle resting closed anime smile
      val gentleSmile = Path().apply {
        moveTo(cx - r * 0.058f, my)
        quadraticTo(cx, my + r * 0.036f, cx + r * 0.058f, my)
      }
      drawPath(
        path = gentleSmile,
        color = Color(0xFFB25978),
        style = Stroke(width = r * 0.019f, cap = StrokeCap.Round),
      )
    }
  }
}

private fun DrawScope.drawFrontHairAndSideLocks(cx: Float, cy: Float, r: Float, sway: Float) {
  val swayX = sway * r * 0.025f

  // Top hair crown & parted anime bangs
  val crownPath = Path().apply {
    moveTo(cx - r * 0.37f, cy - r * 0.14f)
    cubicTo(
      cx - r * 0.39f, cy - r * 0.54f,
      cx + r * 0.39f, cy - r * 0.54f,
      cx + r * 0.37f, cy - r * 0.14f,
    )
    // Bang strands across forehead
    lineTo(cx + r * 0.27f, cy - r * 0.25f)
    lineTo(cx + r * 0.20f + swayX * 0.4f, cy - r * 0.12f)
    lineTo(cx + r * 0.10f, cy - r * 0.25f)
    lineTo(cx + swayX * 0.6f, cy - r * 0.09f)
    lineTo(cx - r * 0.11f, cy - r * 0.25f)
    lineTo(cx - r * 0.21f + swayX * 0.4f, cy - r * 0.11f)
    lineTo(cx - r * 0.28f, cy - r * 0.24f)
    close()
  }
  drawPath(
    path = crownPath,
    brush = Brush.verticalGradient(
      colors = listOf(HairBaseDark, HairMidViolet),
      startY = cy - r * 0.52f,
      endY = cy - r * 0.08f,
    ),
  )

  // Anime hair shine halo arc on bangs
  drawArc(
    color = HairHighlight,
    startAngle = 215f,
    sweepAngle = 110f,
    useCenter = false,
    topLeft = Offset(cx - r * 0.26f, cy - r * 0.42f),
    size = Size(r * 0.52f, r * 0.26f),
    style = Stroke(width = r * 0.022f, cap = StrokeCap.Round),
    alpha = 0.45f,
  )

  // Long framing side locks on left & right cheeks (with subtle sway)
  listOf(-1f, 1f).forEach { dir ->
    val lockPath = Path().apply {
      moveTo(cx + dir * r * 0.35f, cy - r * 0.22f)
      cubicTo(
        cx + dir * r * 0.42f, cy + r * 0.12f,
        cx + dir * r * 0.36f + swayX, cy + r * 0.42f,
        cx + dir * r * 0.25f + swayX * 1.2f, cy + r * 0.62f,
      )
      cubicTo(
        cx + dir * r * 0.24f + swayX, cy + r * 0.35f,
        cx + dir * r * 0.30f, cy + r * 0.08f,
        cx + dir * r * 0.29f, cy - r * 0.18f,
      )
      close()
    }
    drawPath(path = lockPath, color = HairBaseDark)
  }
}

private fun DrawScope.drawWavingHand(cx: Float, cy: Float, r: Float, waveAngle: Float) {
  val wrist = Offset(cx + r * 0.48f, cy + r * 0.68f)
  rotate(degrees = waveAngle, pivot = wrist) {
    // Sleek futuristic sleeve cuff
    drawRoundRect(
      color = OutfitDarkSlate,
      topLeft = Offset(wrist.x - r * 0.07f, wrist.y - r * 0.16f),
      size = Size(r * 0.14f, r * 0.20f),
      cornerRadius = CornerRadius(r * 0.05f, r * 0.05f),
    )
    drawLine(
      color = NeonCyan,
      start = Offset(wrist.x - r * 0.06f, wrist.y - r * 0.14f),
      end = Offset(wrist.x + r * 0.06f, wrist.y - r * 0.14f),
      strokeWidth = r * 0.02f,
      cap = StrokeCap.Round,
    )
    // Hand palm + fingers silhouette
    drawOval(
      color = SkinLight,
      topLeft = Offset(wrist.x - r * 0.065f, wrist.y - r * 0.30f),
      size = Size(r * 0.13f, r * 0.16f),
    )
    listOf(-0.04f, -0.012f, 0.016f, 0.042f).forEach { fx ->
      drawLine(
        color = SkinLight,
        start = Offset(wrist.x + r * fx, wrist.y - r * 0.24f),
        end = Offset(wrist.x + r * fx * 1.15f, wrist.y - r * 0.35f),
        strokeWidth = r * 0.025f,
        cap = StrokeCap.Round,
      )
    }
  }
}

private fun DrawScope.drawThinkingIndicator(cx: Float, cy: Float, r: Float, phase: Float) {
  val pulse = (sin(phase * 2f) + 1f) / 2f
  val baseX = cx + r * 0.46f
  val baseY = cy - r * 0.34f
  drawCircle(color = NeonCyan, radius = r * 0.022f, center = Offset(baseX - r * 0.08f, baseY + r * 0.10f), alpha = 0.45f + pulse * 0.4f)
  drawCircle(color = NeonViolet, radius = r * 0.030f, center = Offset(baseX, baseY + r * 0.02f), alpha = 0.6f + (1f - pulse) * 0.35f)
  drawCircle(color = NeonCyan, radius = r * 0.040f, center = Offset(baseX + r * 0.08f, baseY - r * 0.07f), alpha = 0.8f)
}

private fun DrawScope.drawSparkleAccents(cx: Float, cy: Float, r: Float, phase: Float) {
  val alpha = 0.55f + abs(sin(phase)) * 0.45f
  listOf(
    Offset(cx - r * 0.56f, cy - r * 0.28f),
    Offset(cx + r * 0.55f, cy - r * 0.32f),
  ).forEach { pt ->
    val starSize = r * 0.055f
    drawLine(
      color = NeonCyan,
      start = Offset(pt.x - starSize, pt.y),
      end = Offset(pt.x + starSize, pt.y),
      strokeWidth = r * 0.016f,
      cap = StrokeCap.Round,
      alpha = alpha,
    )
    drawLine(
      color = NeonViolet,
      start = Offset(pt.x, pt.y - starSize),
      end = Offset(pt.x, pt.y + starSize),
      strokeWidth = r * 0.016f,
      cap = StrokeCap.Round,
      alpha = alpha,
    )
  }
}
