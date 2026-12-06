package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.MatchPlayItem
import com.example.data.model.SportCategory
import kotlin.math.abs
import kotlin.math.sin

enum class LivePlayAction {
    OPEN_PLAY_RALLY,
    GOAL_OR_SCORE,
    BIG_SIX_OR_HOMERUN,
    WICKET_OR_SAVE,
    THREE_POINT_OR_DUNK,
    SET_PIECE_SHOT,
    WARMUP_DRILL,
    FULL_TIME_CELEBRATION
}

data class MinionPlayer3D(
    val id: Int,
    val isHome: Boolean,
    val isOneEye: Boolean,
    val role: MinionRole,
    var x: Float,      // -1f..1f
    var y: Float,      // height above ground (0f = standing)
    var z: Float,      // 0.12f (near) .. 0.90f (far)
    val baseX: Float,
    val baseZ: Float,
    var vy: Float = 0f,
    var phase: Float = 0f,
    var diveOffsetX: Float = 0f,
    var hasBat: Boolean = false
)

enum class MinionRole {
    STRIKER, MIDFIELDER, KEEPER_OR_BATTER
}

data class Confetti3D(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Float
)

data class WeatherParticle(
    var x: Float,
    var y: Float,
    val speed: Float
)

fun parseTeamAccentColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6) return fallback
    return runCatching {
        val rgb = cleaned.toLong(16)
        Color(
            red = ((rgb shr 16) and 0xFF).toInt(),
            green = ((rgb shr 8) and 0xFF).toInt(),
            blue = (rgb and 0xFF).toInt()
        )
    }.getOrDefault(fallback)
}

fun classifyPlayAction(play: MatchPlayItem, category: SportCategory): LivePlayAction {
    val text = play.text.lowercase()
    return when {
        text.contains("six") || text.contains("6 runs") || text.contains("home run") || text.contains("homer") ->
            LivePlayAction.BIG_SIX_OR_HOMERUN
        text.contains("wicket") || text.contains("bowled") || text.contains("caught") ||
            text.contains("save") || text.contains("blocked") || text.contains("interception") || text.contains("strikeout") ->
            LivePlayAction.WICKET_OR_SAVE
        text.contains("three point") || text.contains("3-pt") || text.contains("3pt") || text.contains("dunk") || text.contains("alley oop") ->
            LivePlayAction.THREE_POINT_OR_DUNK
        text.contains("penalty") || text.contains("free kick") || text.contains("corner") || text.contains("free throw") ->
            LivePlayAction.SET_PIECE_SHOT
        play.isScoringPlay || text.contains("goal") || text.contains("touchdown") || text.contains("four") || text.contains("scores") ->
            LivePlayAction.GOAL_OR_SCORE
        else -> when (category) {
            SportCategory.CRICKET -> LivePlayAction.BIG_SIX_OR_HOMERUN
            SportCategory.BASKETBALL -> LivePlayAction.THREE_POINT_OR_DUNK
            else -> LivePlayAction.OPEN_PLAY_RALLY
        }
    }
}

fun DrawScope.drawSport3DField(
    w: Float,
    h: Float,
    horizonY: Float,
    category: SportCategory
) {
    val turfGradient = when (category) {
        SportCategory.BASKETBALL -> listOf(Color(0xFF7B4C24), Color(0xFFA96E38), Color(0xFF845228))
        SportCategory.HOCKEY -> listOf(Color(0xFFB8D9F2), Color(0xFFE3F2FD), Color(0xFFCDE6FA))
        SportCategory.TENNIS -> listOf(Color(0xFF1A4F8B), Color(0xFF2563EB), Color(0xFF1D4ED8))
        SportCategory.BASEBALL -> listOf(Color(0xFF14532D), Color(0xFF166534), Color(0xFF14532D))
        else -> listOf(Color(0xFF0B4627), Color(0xFF167340), Color(0xFF0E5830))
    }

    drawRect(
        brush = Brush.verticalGradient(colors = turfGradient, startY = horizonY, endY = h),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    val lineColor = if (category == SportCategory.HOCKEY) Color(0x44DC2626) else Color(0x2EFFFFFF)
    val vanishingX = w * 0.5f

    // Perspective vertical stripes converging to vanishing point
    for (s in -7..7) {
        val bottomX = vanishingX + s * (w * 0.14f)
        val topX = vanishingX + s * (w * 0.044f)
        drawLine(
            color = lineColor,
            start = Offset(topX, horizonY),
            end = Offset(bottomX, h),
            strokeWidth = 2f
        )
    }

    // Perspective horizontal yard / pitch lines
    for (row in 1..5) {
        val t = row / 5f
        val y = horizonY + (h - horizonY) * (t * t)
        drawLine(
            color = lineColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = if (category == SportCategory.AMERICAN_FOOTBALL) 2.5f else 1.8f
        )
    }

    // Sport-specific 3D pitch overlay (Cricket strip / Basketball painted key / Soccer penalty box)
    when (category) {
        SportCategory.CRICKET -> {
            val pitchPath = Path().apply {
                moveTo(w * 0.45f, horizonY + 8f)
                lineTo(w * 0.55f, horizonY + 8f)
                lineTo(w * 0.65f, h - 6f)
                lineTo(w * 0.35f, h - 6f)
                close()
            }
            drawPath(pitchPath, color = Color(0xFFD6B485))
            // Batting & bowling crease lines
            drawLine(
                color = Color.White,
                start = Offset(w * 0.37f, h * 0.85f),
                end = Offset(w * 0.63f, h * 0.85f),
                strokeWidth = 3f
            )
            // Far & near stumps
            for (dx in listOf(-10f, 0f, 10f)) {
                drawLine(
                    color = Color(0xFFFFD54F),
                    start = Offset(w * 0.5f + dx, horizonY + 12f),
                    end = Offset(w * 0.5f + dx, horizonY - 16f),
                    strokeWidth = 3.8f,
                    cap = StrokeCap.Round
                )
            }
        }

        SportCategory.BASKETBALL -> {
            // Painted key & 3-point backboard + rim
            val keyPath = Path().apply {
                moveTo(w * 0.41f, horizonY)
                lineTo(w * 0.59f, horizonY)
                lineTo(w * 0.68f, h * 0.62f)
                lineTo(w * 0.32f, h * 0.62f)
                close()
            }
            drawPath(keyPath, color = Color(0x440284C7))
            drawPath(keyPath, color = Color.White, style = Stroke(width = 2.5f))

            // 3D Backboard & Rim
            drawRoundRect(
                color = Color(0xE6FFFFFF),
                topLeft = Offset(w * 0.41f, horizonY - 46f),
                size = Size(w * 0.18f, 32f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRect(
                color = Color(0xFFFF5722),
                topLeft = Offset(w * 0.47f, horizonY - 26f),
                size = Size(w * 0.06f, 10f),
                style = Stroke(width = 2.5f)
            )
            drawOval(
                color = Color(0xFFFF5722),
                topLeft = Offset(w * 0.455f, horizonY - 17f),
                size = Size(w * 0.09f, 10f),
                style = Stroke(width = 3.5f)
            )
        }

        SportCategory.AMERICAN_FOOTBALL -> {
            // Yellow field-goal uprights
            val postColor = Color(0xFFFFD600)
            drawLine(postColor, Offset(w * 0.5f, horizonY + 2f), Offset(w * 0.5f, horizonY - 22f), strokeWidth = 5f)
            drawLine(postColor, Offset(w * 0.42f, horizonY - 22f), Offset(w * 0.58f, horizonY - 22f), strokeWidth = 5f)
            drawLine(postColor, Offset(w * 0.42f, horizonY - 22f), Offset(w * 0.42f, horizonY - 56f), strokeWidth = 4.5f)
            drawLine(postColor, Offset(w * 0.58f, horizonY - 22f), Offset(w * 0.58f, horizonY - 56f), strokeWidth = 4.5f)
        }

        else -> {
            // 3D Football/Hockey Goalposts + Penalty Area
            val boxPath = Path().apply {
                moveTo(w * 0.30f, horizonY)
                lineTo(w * 0.70f, horizonY)
                lineTo(w * 0.80f, h * 0.56f)
                lineTo(w * 0.20f, h * 0.56f)
                close()
            }
            drawPath(boxPath, color = Color(0x55FFFFFF), style = Stroke(width = 2.5f))

            val goalW = w * 0.34f
            val goalLeft = (w - goalW) / 2f
            val goalTop = horizonY - 46f
            drawRect(
                color = Color(0x28FFFFFF),
                topLeft = Offset(goalLeft, goalTop),
                size = Size(goalW, 48f)
            )
            // Net grid
            for (gx in 1..5) {
                val x = goalLeft + goalW * (gx / 6f)
                drawLine(Color(0x38FFFFFF), Offset(x, goalTop), Offset(x, horizonY + 2f), strokeWidth = 1.5f)
            }
            drawRect(
                color = Color.White,
                topLeft = Offset(goalLeft, goalTop),
                size = Size(goalW, 48f),
                style = Stroke(width = 4.2f)
            )
        }
    }
}

fun DrawScope.draw3DGameBall(
    pos: Triple<Float, Float, Float>,
    ground: Triple<Float, Float, Float>,
    category: SportCategory,
    trailPoints: List<Offset>
) {
    // Glowing 3D flight trail
    if (trailPoints.size >= 2) {
        val trailColor = when (category) {
            SportCategory.CRICKET -> Color(0x88FF3B5C)
            SportCategory.BASKETBALL -> Color(0x88FF9100)
            else -> Color(0x8800E676)
        }
        for (i in 1 until trailPoints.size) {
            val alpha = (i.toFloat() / trailPoints.size) * 0.55f
            drawLine(
                color = trailColor.copy(alpha = alpha),
                start = trailPoints[i - 1],
                end = trailPoints[i],
                strokeWidth = 3f + i * 0.6f,
                cap = StrokeCap.Round
            )
        }
    }

    val (bx, by, scale) = pos
    val (_, gy, _) = ground
    val radius = (11.5f * scale).coerceIn(5.5f, 18f)
    val heightFactor = ((gy - by) / 140f).coerceIn(0f, 1f)

    // 3D Ground Shadow
    drawOval(
        color = Color.Black.copy(alpha = (0.42f * (1f - heightFactor * 0.62f)).coerceIn(0.08f, 0.45f)),
        topLeft = Offset(bx - radius * 1.15f, gy - radius * 0.32f),
        size = Size(radius * 2.3f, radius * 0.68f)
    )

    val mainColor = when (category) {
        SportCategory.BASKETBALL -> Color(0xFFFF6D00)
        SportCategory.CRICKET -> Color(0xFFD50032)
        SportCategory.TENNIS -> Color(0xFFC6FF00)
        SportCategory.AMERICAN_FOOTBALL -> Color(0xFF795548)
        SportCategory.HOCKEY -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }
    val shadowColor = when (category) {
        SportCategory.BASKETBALL -> Color(0xFF9A3412)
        SportCategory.CRICKET -> Color(0xFF6B0018)
        SportCategory.TENNIS -> Color(0xFF64DD17)
        SportCategory.AMERICAN_FOOTBALL -> Color(0xFF3E2723)
        SportCategory.HOCKEY -> Color(0xFF000000)
        else -> Color(0xFF94A3B8)
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, mainColor, shadowColor),
            center = Offset(bx - radius * 0.32f, by - radius * 0.32f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = Offset(bx, by)
    )
}

fun DrawScope.draw3DMinionPlayer(
    screenX: Float,
    screenY: Float,
    groundY: Float,
    scale: Float,
    jerseyColor: Color,
    isOneEye: Boolean,
    hasBat: Boolean,
    isKeeper: Boolean,
    lookTarget: Offset,
    animPhase: Float,
    isCheering: Boolean,
    isSwingingBat: Boolean
) {
    val bodyW = 32f * scale
    val bodyH = 51f * scale
    val headTopY = screenY - bodyH
    val jumpOffset = ((groundY - screenY) / 110f).coerceIn(0f, 1f)

    // 1. Soft 3D Ground Shadow
    drawOval(
        color = Color.Black.copy(alpha = (0.38f * (1f - jumpOffset * 0.55f)).coerceIn(0.08f, 0.4f)),
        topLeft = Offset(screenX - bodyW * 0.65f, groundY - bodyW * 0.2f),
        size = Size(bodyW * 1.3f, bodyW * 0.42f)
    )

    // 2. Animated Legs
    val stride = sin(animPhase * 2.1f) * 5f * scale
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(screenX - bodyW * 0.22f, screenY - 6f * scale),
        end = Offset(screenX - bodyW * 0.25f, screenY + 4f * scale + stride),
        strokeWidth = 5.6f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(screenX + bodyW * 0.22f, screenY - 6f * scale),
        end = Offset(screenX + bodyW * 0.25f, screenY + 4f * scale - stride),
        strokeWidth = 5.6f * scale,
        cap = StrokeCap.Round
    )

    // 3. Animated 3D Arms & Gloves
    val armWave = if (isCheering) {
        -bodyH * 0.44f + sin(animPhase * 4.2f) * 6f * scale
    } else {
        sin(animPhase * 2.3f) * 7f * scale
    }
    val armShoulderY = headTopY + bodyH * 0.56f
    val leftHand = Offset(screenX - bodyW * 0.78f, armShoulderY + armWave)
    val rightHand = Offset(screenX + bodyW * 0.78f, armShoulderY + (if (isCheering) armWave else -armWave))

    drawLine(Color(0xFFEAB308), Offset(screenX - bodyW * 0.45f, armShoulderY), leftHand, strokeWidth = 4.8f * scale, cap = StrokeCap.Round)
    drawLine(Color(0xFFEAB308), Offset(screenX + bodyW * 0.45f, armShoulderY), rightHand, strokeWidth = 4.8f * scale, cap = StrokeCap.Round)

    val gloveColor = if (isKeeper) Color(0xFFFF6D00) else Color(0xFF111827)
    val gloveRadius = if (isKeeper) 5.2f * scale else 3.8f * scale
    drawCircle(color = gloveColor, radius = gloveRadius, center = leftHand)
    drawCircle(color = gloveColor, radius = gloveRadius, center = rightHand)

    // Optional 3D Cricket/Baseball Bat held by batter minion!
    if (hasBat) {
        val batEnd = if (isSwingingBat) {
            Offset(rightHand.x + 28f * scale, rightHand.y - 20f * scale)
        } else {
            Offset(rightHand.x + 12f * scale, rightHand.y + 24f * scale)
        }
        drawLine(
            color = Color(0xFFD7A86E),
            start = rightHand,
            end = batEnd,
            strokeWidth = 6.5f * scale,
            cap = StrokeCap.Round
        )
    }

    // 4. 3D Shaded Yellow Capsule Body
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF59D), Color(0xFFFFD600), Color(0xFFB47B00)),
            center = Offset(screenX - bodyW * 0.22f, headTopY + bodyH * 0.24f),
            radius = bodyH * 0.95f
        ),
        topLeft = Offset(screenX - bodyW / 2f, headTopY),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.5f, bodyW * 0.5f)
    )

    // 5. Team-Colored 3D Sports Overalls / Jersey
    val overallsTop = headTopY + bodyH * 0.58f
    val overallsH = bodyH * 0.42f
    val kitColor = if (isKeeper) Color(0xFFFFB300) else jerseyColor
    drawRoundRect(
        brush = Brush.verticalGradient(colors = listOf(kitColor, kitColor.copy(alpha = 0.72f))),
        topLeft = Offset(screenX - bodyW * 0.49f, overallsTop),
        size = Size(bodyW * 0.98f, overallsH),
        cornerRadius = CornerRadius(bodyW * 0.35f, bodyW * 0.35f)
    )
    drawCircle(color = Color(0xFFE2E8F0), radius = 2.1f * scale, center = Offset(screenX - bodyW * 0.24f, overallsTop + 5f * scale))
    drawCircle(color = Color(0xFFE2E8F0), radius = 2.1f * scale, center = Offset(screenX + bodyW * 0.24f, overallsTop + 5f * scale))

    // 6. Glossy 3D Goggles with Live Ball-Tracking Pupils
    val eyeY = headTopY + bodyH * 0.32f
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(screenX - bodyW * 0.50f, eyeY),
        end = Offset(screenX + bodyW * 0.50f, eyeY),
        strokeWidth = 4.6f * scale
    )

    val dx = (lookTarget.x - screenX).coerceIn(-80f, 80f) / 80f
    val dy = (lookTarget.y - eyeY).coerceIn(-80f, 80f) / 80f

    if (isOneEye) {
        drawChromeGoggle(screenX, eyeY, 9.6f * scale, dx, dy)
    } else {
        drawChromeGoggle(screenX - 7.2f * scale, eyeY, 7.5f * scale, dx, dy)
        drawChromeGoggle(screenX + 7.2f * scale, eyeY, 7.5f * scale, dx, dy)
    }

    // 7. Expressive Mouth
    val mouthY = headTopY + bodyH * 0.48f
    if (isCheering) {
        drawOval(
            color = Color(0xFF7F1D1D),
            topLeft = Offset(screenX - 6f * scale, mouthY - 2f * scale),
            size = Size(12f * scale, 8f * scale)
        )
    } else {
        val smilePath = Path().apply {
            moveTo(screenX - 5.5f * scale, mouthY)
            quadraticTo(screenX, mouthY + 4.2f * scale, screenX + 5.5f * scale, mouthY)
        }
        drawPath(
            path = smilePath,
            color = Color(0xFF3E2723),
            style = Stroke(width = 2.1f * scale, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawChromeGoggle(
    cx: Float,
    cy: Float,
    radius: Float,
    lookX: Float,
    lookY: Float
) {
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF475569)),
            start = Offset(cx - radius, cy - radius),
            end = Offset(cx + radius, cy + radius)
        ),
        radius = radius + 2.2f,
        center = Offset(cx, cy)
    )
    drawCircle(color = Color.White, radius = radius * 0.86f, center = Offset(cx, cy))
    val px = cx + lookX * radius * 0.30f
    val py = cy + lookY * radius * 0.25f
    drawCircle(color = Color(0xFF5D4037), radius = radius * 0.44f, center = Offset(px, py))
    drawCircle(color = Color(0xFF0F172A), radius = radius * 0.24f, center = Offset(px, py))
    drawCircle(color = Color.White, radius = radius * 0.14f, center = Offset(px - radius * 0.16f, py - radius * 0.16f))
}
