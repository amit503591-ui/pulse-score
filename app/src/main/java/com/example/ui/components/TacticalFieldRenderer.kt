package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.model.SportCategory
import kotlin.math.min
import kotlin.math.sin

/**
 * Top-down 2D broadcast tactical field renderer for Cricket (oval + 30-yard circle + 22-yard pitch
 * + wagon-wheel trails), Football/Soccer, Basketball, Baseball, and American Football.
 */
fun DrawScope.drawTactical2DField(
    category: SportCategory,
    awayColor: Color,
    homeColor: Color,
    wicketsBroken: Boolean = false
) {
    val w = size.width
    val h = size.height

    when (category) {
        SportCategory.CRICKET -> drawCricketOval2D(w, h, awayColor, homeColor, wicketsBroken)
        SportCategory.BASKETBALL -> drawBasketballCourt2D(w, h, awayColor, homeColor)
        SportCategory.BASEBALL -> drawBaseballDiamond2D(w, h)
        SportCategory.AMERICAN_FOOTBALL -> drawGridiron2D(w, h, awayColor, homeColor)
        SportCategory.HOCKEY -> drawHockeyRink2D(w, h)
        else -> drawSoccerPitch2D(w, h, awayColor, homeColor)
    }
}

private fun DrawScope.drawCricketOval2D(
    w: Float,
    h: Float,
    awayColor: Color,
    homeColor: Color,
    wicketsBroken: Boolean
) {
    val cx = w * 0.5f
    val cy = h * 0.5f
    val rx = w * 0.45f
    val ry = h * 0.455f

    // Outer stadium apron
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0A2E1A), Color(0xFF06160E)),
            center = Offset(cx, cy),
            radius = maxOf(w, h) * 0.72f
        )
    )

    // Stadium seating ring accent
    drawOval(
        brush = Brush.sweepGradient(
            colors = listOf(awayColor.copy(alpha = 0.35f), homeColor.copy(alpha = 0.35f), awayColor.copy(alpha = 0.35f)),
            center = Offset(cx, cy)
        ),
        topLeft = Offset(cx - rx * 1.07f, cy - ry * 1.07f),
        size = Size(rx * 2.14f, ry * 2.14f),
        style = Stroke(width = 6f)
    )

    // Outfield lush grass with concentric mowed turf rings
    val ringColors = listOf(
        Color(0xFF146334),
        Color(0xFF19753E),
        Color(0xFF146334),
        Color(0xFF1B7E43),
        Color(0xFF156B38)
    )
    ringColors.forEachIndexed { idx, color ->
        val factor = 1.0f - idx * 0.18f
        drawOval(
            color = color,
            topLeft = Offset(cx - rx * factor, cy - ry * factor),
            size = Size(rx * 2f * factor, ry * 2f * factor)
        )
    }

    // White Boundary Rope (4 / 6 line!)
    val ropeRx = rx * 0.90f
    val ropeRy = ry * 0.90f
    drawOval(
        color = Color.White.copy(alpha = 0.92f),
        topLeft = Offset(cx - ropeRx, cy - ropeRy),
        size = Size(ropeRx * 2f, ropeRy * 2f),
        style = Stroke(width = 3.2f)
    )

    // 30-yard Powerplay Inner Circle (dashed white oval)
    val innerRx = rx * 0.54f
    val innerRy = ry * 0.56f
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(cx - innerRx, cy - innerRy),
        size = Size(innerRx * 2f, innerRy * 2f),
        style = Stroke(
            width = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    )

    // Central 22-Yard Pitch Strip
    val pitchW = w * 0.072f
    val pitchH = h * 0.25f
    val pitchLeft = cx - pitchW / 2f
    val pitchTop = cy - pitchH / 2f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFD9BC8C), Color(0xFFE7CFA4), Color(0xFFD4B37F)),
            startY = pitchTop,
            endY = pitchTop + pitchH
        ),
        topLeft = Offset(pitchLeft, pitchTop),
        size = Size(pitchW, pitchH),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0x55FFFFFF),
        topLeft = Offset(pitchLeft, pitchTop),
        size = Size(pitchW, pitchH),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 1.2f)
    )

    // Bowling & Batting Popping Creases
    val topCreaseY = pitchTop + pitchH * 0.14f
    val bottomCreaseY = pitchTop + pitchH * 0.86f
    drawLine(Color.White, Offset(pitchLeft - 5f, topCreaseY), Offset(pitchLeft + pitchW + 5f, topCreaseY), strokeWidth = 2f)
    drawLine(Color.White, Offset(pitchLeft - 5f, bottomCreaseY), Offset(pitchLeft + pitchW + 5f, bottomCreaseY), strokeWidth = 2f)

    // Top & Bottom 3 Stumps
    val topStumpY = pitchTop + pitchH * 0.06f
    val bottomStumpY = pitchTop + pitchH * 0.94f
    for (dx in listOf(-4.5f, 0f, 4.5f)) {
        drawCircle(Color(0xFFFFD54F), radius = 2.1f, center = Offset(cx + dx, topStumpY))
        if (!wicketsBroken) {
            drawCircle(Color(0xFFFFD54F), radius = 2.1f, center = Offset(cx + dx, bottomStumpY))
        }
    }
    if (wicketsBroken) {
        // Scattered red/gold stumps & bails on WICKET!
        drawLine(Color(0xFFFF3B5C), Offset(cx - 8f, bottomStumpY + 4f), Offset(cx - 16f, bottomStumpY + 12f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawLine(Color(0xFFFFD54F), Offset(cx + 2f, bottomStumpY + 2f), Offset(cx + 12f, bottomStumpY + 10f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    }

    // Subtle Compass Labels (OFF SIDE / LEG SIDE / 30 YD)
    drawIntoCanvas { canvas ->
        val labelPaint = Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(120, 255, 255, 255)
            textSize = min(w, h) * 0.028f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.nativeCanvas.drawText("OFF SIDE", cx - rx * 0.64f, cy - ry * 0.72f, labelPaint)
        canvas.nativeCanvas.drawText("LEG SIDE", cx + rx * 0.64f, cy - ry * 0.72f, labelPaint)
    }
}

private fun DrawScope.drawSoccerPitch2D(w: Float, h: Float, awayColor: Color, homeColor: Color) {
    // Alternating vertical mowed stripes
    val stripes = 10
    val stripeW = w / stripes
    for (i in 0 until stripes) {
        drawRect(
            color = if (i % 2 == 0) Color(0xFF146535) else Color(0xFF19753E),
            topLeft = Offset(i * stripeW, 0f),
            size = Size(stripeW + 1f, h)
        )
    }

    val padX = w * 0.05f
    val padY = h * 0.07f
    val fieldW = w - padX * 2
    val fieldH = h - padY * 2
    val lineColor = Color.White.copy(alpha = 0.78f)

    // Outer boundary & halfway line
    drawRect(lineColor, Offset(padX, padY), Size(fieldW, fieldH), style = Stroke(2.4f))
    drawLine(lineColor, Offset(w * 0.5f, padY), Offset(w * 0.5f, padY + fieldH), strokeWidth = 2.2f)
    drawCircle(lineColor, radius = min(fieldW, fieldH) * 0.16f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(2.2f))
    drawCircle(lineColor, radius = 3.5f, center = Offset(w * 0.5f, h * 0.5f))

    // Left & Right penalty areas & goals
    val boxW = fieldW * 0.15f
    val boxH = fieldH * 0.48f
    val boxTop = (h - boxH) / 2f
    drawRect(lineColor, Offset(padX, boxTop), Size(boxW, boxH), style = Stroke(2.2f))
    drawRect(lineColor, Offset(padX + fieldW - boxW, boxTop), Size(boxW, boxH), style = Stroke(2.2f))

    val goalH = fieldH * 0.22f
    val goalTop = (h - goalH) / 2f
    drawRect(awayColor.copy(alpha = 0.45f), Offset(padX - 10f, goalTop), Size(10f, goalH))
    drawRect(Color.White, Offset(padX - 10f, goalTop), Size(10f, goalH), style = Stroke(2.4f))
    drawRect(homeColor.copy(alpha = 0.45f), Offset(padX + fieldW, goalTop), Size(10f, goalH))
    drawRect(Color.White, Offset(padX + fieldW, goalTop), Size(10f, goalH), style = Stroke(2.4f))
}

private fun DrawScope.drawBasketballCourt2D(w: Float, h: Float, awayColor: Color, homeColor: Color) {
    drawRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFA86C35), Color(0xFFC28246), Color(0xFFA86C35)))
    )
    val padX = w * 0.05f
    val padY = h * 0.08f
    val cw = w - padX * 2
    val ch = h - padY * 2
    val line = Color.White.copy(alpha = 0.85f)

    drawRect(line, Offset(padX, padY), Size(cw, ch), style = Stroke(2.5f))
    drawLine(line, Offset(w * 0.5f, padY), Offset(w * 0.5f, padY + ch), strokeWidth = 2.2f)
    drawCircle(Color(0x330284C7), radius = ch * 0.16f, center = Offset(w * 0.5f, h * 0.5f))
    drawCircle(line, radius = ch * 0.16f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(2.2f))

    val keyW = cw * 0.18f
    val keyH = ch * 0.36f
    val keyTop = (h - keyH) / 2f
    drawRect(awayColor.copy(alpha = 0.35f), Offset(padX, keyTop), Size(keyW, keyH))
    drawRect(line, Offset(padX, keyTop), Size(keyW, keyH), style = Stroke(2f))
    drawRect(homeColor.copy(alpha = 0.35f), Offset(padX + cw - keyW, keyTop), Size(keyW, keyH))
    drawRect(line, Offset(padX + cw - keyW, keyTop), Size(keyW, keyH), style = Stroke(2f))

    // 3-point arcs
    drawArc(line, startAngle = -80f, sweepAngle = 160f, useCenter = false, topLeft = Offset(padX - cw * 0.12f, padY + ch * 0.08f), size = Size(cw * 0.44f, ch * 0.84f), style = Stroke(2.2f))
    drawArc(line, startAngle = 100f, sweepAngle = 160f, useCenter = false, topLeft = Offset(padX + cw * 0.68f, padY + ch * 0.08f), size = Size(cw * 0.44f, ch * 0.84f), style = Stroke(2.2f))
}

private fun DrawScope.drawBaseballDiamond2D(w: Float, h: Float) {
    drawRect(Color(0xFF145C30))
    val home = Offset(w * 0.50f, h * 0.82f)
    val first = Offset(w * 0.72f, h * 0.60f)
    val second = Offset(w * 0.50f, h * 0.38f)
    val third = Offset(w * 0.28f, h * 0.60f)

    // Outfield warning track arc
    drawArc(
        color = Color(0xFF1E7B42),
        startAngle = 212f,
        sweepAngle = 116f,
        useCenter = true,
        topLeft = Offset(w * 0.03f, h * 0.06f),
        size = Size(w * 0.94f, h * 1.48f)
    )
    // Dirt infield diamond
    val diamond = Path().apply {
        moveTo(home.x, home.y)
        lineTo(first.x, first.y)
        lineTo(second.x, second.y)
        lineTo(third.x, third.y)
        close()
    }
    drawPath(diamond, Color(0xFFC59966))
    drawPath(diamond, Color.White.copy(alpha = 0.8f), style = Stroke(2f))
    // Inner grass
    drawCircle(Color(0xFF19753E), radius = min(w, h) * 0.13f, center = Offset(w * 0.50f, h * 0.60f))
    // Pitcher mound
    drawCircle(Color(0xFFD4A773), radius = 10f, center = Offset(w * 0.50f, h * 0.60f))
    // Bases
    listOf(home, first, second, third).forEach { b ->
        drawRect(Color.White, Offset(b.x - 5f, b.y - 5f), Size(10f, 10f))
    }
}

private fun DrawScope.drawGridiron2D(w: Float, h: Float, awayColor: Color, homeColor: Color) {
    drawRect(Color(0xFF145C30))
    val endZoneW = w * 0.10f
    drawRect(awayColor.copy(alpha = 0.55f), Offset(0f, 0f), Size(endZoneW, h))
    drawRect(homeColor.copy(alpha = 0.55f), Offset(w - endZoneW, 0f), Size(endZoneW, h))
    for (i in 0..10) {
        val x = endZoneW + (w - endZoneW * 2) * (i / 10f)
        drawLine(Color.White.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, h), strokeWidth = if (i == 5) 3f else 1.5f)
    }
}

private fun DrawScope.drawHockeyRink2D(w: Float, h: Float) {
    drawRoundRect(Color(0xFFDCEEFB), Offset(8f, 8f), Size(w - 16f, h - 16f), CornerRadius(48f, 48f))
    drawRoundRect(Color(0xFF1D4ED8), Offset(8f, 8f), Size(w - 16f, h - 16f), CornerRadius(48f, 48f), style = Stroke(3f))
    drawLine(Color(0xFFDC2626), Offset(w * 0.5f, 8f), Offset(w * 0.5f, h - 8f), strokeWidth = 3f)
    drawLine(Color(0xFF2563EB), Offset(w * 0.34f, 8f), Offset(w * 0.34f, h - 8f), strokeWidth = 2.5f)
    drawLine(Color(0xFF2563EB), Offset(w * 0.66f, 8f), Offset(w * 0.66f, h - 8f), strokeWidth = 2.5f)
    drawCircle(Color(0xFF2563EB), radius = min(w, h) * 0.14f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(2f))
}

/**
 * Draws the wagon-wheel shot history lines + active glowing trajectory on the 2D field.
 */
fun DrawScope.drawShotTrails2D(
    trails: List<ShotTrail2D>,
    liveTrailPoints: List<Offset>,
    activeColor: Color
) {
    val w = size.width
    val h = size.height

    // Historical wagon-wheel lines (subtle broadcast style)
    trails.forEachIndexed { idx, shot ->
        val alpha = 0.22f + (idx.toFloat() / (trails.size.coerceAtLeast(1))) * 0.42f
        val start = Offset(shot.startX * w, shot.startY * h)
        val end = Offset(shot.endX * w, shot.endY * h)
        drawLine(
            color = shot.color.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = if (shot.isLofted) 3.4f else 2.4f,
            cap = StrokeCap.Round,
            pathEffect = if (shot.isLofted) PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f) else null
        )
        drawCircle(
            color = shot.color.copy(alpha = alpha + 0.18f),
            radius = 5.5f,
            center = end
        )
    }

    // Active ball motion trail
    if (liveTrailPoints.size >= 2) {
        for (i in 1 until liveTrailPoints.size) {
            val frac = i.toFloat() / liveTrailPoints.size
            drawLine(
                color = activeColor.copy(alpha = frac * 0.85f),
                start = liveTrailPoints[i - 1],
                end = liveTrailPoints[i],
                strokeWidth = 2.2f + frac * 4.5f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Draws a single 2D player tactical marker with shadow, role glyph, pulse highlight on touch,
 * and crisp position/name tag.
 */
fun DrawScope.drawTacticalPlayer2D(
    player: TacticalPlayer2D,
    teamColor: Color,
    isSelected: Boolean,
    isChasingBall: Boolean,
    showFullNames: Boolean,
    pulsePhase: Float
) {
    val px = player.x * size.width
    val py = player.y * size.height
    val baseRadius = when (player.role) {
        FieldPlayerRole.BATTER_STRIKER, FieldPlayerRole.BATTER_NON_STRIKER -> 12.5f
        FieldPlayerRole.BOWLER, FieldPlayerRole.WICKETKEEPER, FieldPlayerRole.GOALKEEPER -> 12f
        else -> 10.5f
    }

    // Selection sonar ring or ball-chaser highlight
    if (isSelected) {
        val pulseR = baseRadius + 9f + sin(pulsePhase * 4f) * 3.5f
        drawCircle(
            color = Color(0xFFFFD600).copy(alpha = 0.28f),
            radius = pulseR,
            center = Offset(px, py)
        )
        drawCircle(
            color = Color(0xFFFFD600),
            radius = baseRadius + 5.5f,
            center = Offset(px, py),
            style = Stroke(width = 2.6f)
        )
    } else if (isChasingBall) {
        drawCircle(
            color = Color(0xFF00E676).copy(alpha = 0.35f),
            radius = baseRadius + 6f,
            center = Offset(px, py),
            style = Stroke(width = 2f)
        )
    }

    // Soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.38f),
        radius = baseRadius,
        center = Offset(px + 1.5f, py + 2.5f)
    )

    // Main jersey circle
    val fillColor = when (player.role) {
        FieldPlayerRole.WICKETKEEPER, FieldPlayerRole.GOALKEEPER -> Color(0xFFFFB300)
        else -> teamColor
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.38f), fillColor, fillColor.copy(alpha = 0.85f)),
            center = Offset(px - baseRadius * 0.28f, py - baseRadius * 0.28f),
            radius = baseRadius * 1.4f
        ),
        radius = baseRadius,
        center = Offset(px, py)
    )
    drawCircle(
        color = if (isSelected) Color(0xFFFFD600) else Color.White,
        radius = baseRadius,
        center = Offset(px, py),
        style = Stroke(width = if (isSelected) 2.5f else 1.8f)
    )

    // Cricket bat micro-indicator for Striker / Non-Striker
    if (player.role == FieldPlayerRole.BATTER_STRIKER || player.role == FieldPlayerRole.BATTER_NON_STRIKER) {
        drawLine(
            color = Color(0xFFF5D08A),
            start = Offset(px + baseRadius * 0.7f, py - 2f),
            end = Offset(px + baseRadius * 1.45f, py - 10f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )
    }

    // Crisp label inside + below marker
    drawIntoCanvas { canvas ->
        val innerPaint = Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = baseRadius * 0.85f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(2f, 0f, 1f, android.graphics.Color.BLACK)
        }
        val innerText = when (player.role) {
            FieldPlayerRole.WICKETKEEPER -> "WK"
            FieldPlayerRole.BOWLER -> "B"
            FieldPlayerRole.BATTER_STRIKER -> "★"
            FieldPlayerRole.GOALKEEPER -> "GK"
            else -> player.jerseyNumber.toString()
        }
        canvas.nativeCanvas.drawText(innerText, px, py + baseRadius * 0.32f, innerPaint)

        // Beneath marker: short position tag (or player surname when Show Names is on / selected)
        val subLabel = when {
            isSelected || showFullNames -> {
                if (player.isRealName) player.playerName.split(" ").last().take(10)
                else player.shortTag
            }
            else -> player.shortTag
        }
        val tagPaint = Paint().apply {
            isAntiAlias = true
            color = if (isSelected) android.graphics.Color.rgb(255, 214, 0) else android.graphics.Color.argb(235, 241, 245, 249)
            textSize = if (isSelected) 23f else 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(3f, 0f, 1f, android.graphics.Color.argb(220, 0, 0, 0))
        }
        canvas.nativeCanvas.drawText(subLabel, px, py + baseRadius + 16f, tagPaint)
    }
}

/**
 * Draws the 2D ball with altitude-aware shadow separation (so SIXES visibly arc high over the rope!).
 */
fun DrawScope.drawTacticalBall2D(
    normX: Float,
    normY: Float,
    altitude: Float, // 0f (ground) .. 1f (high SIX loft!)
    category: SportCategory
) {
    val bx = normX * size.width
    val by = normY * size.height
    val loftPx = altitude * 26f
    val ballRadius = 5.5f + altitude * 5.2f

    // Ground shadow stays on turf while lofted ball rises above it
    drawOval(
        color = Color.Black.copy(alpha = (0.45f - altitude * 0.25f).coerceIn(0.12f, 0.45f)),
        topLeft = Offset(bx - ballRadius * 0.9f, by - ballRadius * 0.4f),
        size = Size(ballRadius * 1.8f, ballRadius * 0.8f)
    )

    val mainColor = when (category) {
        SportCategory.CRICKET -> Color(0xFFFF1744)
        SportCategory.BASKETBALL -> Color(0xFFFF6D00)
        SportCategory.TENNIS -> Color(0xFFC6FF00)
        SportCategory.AMERICAN_FOOTBALL -> Color(0xFF8D6E63)
        SportCategory.HOCKEY -> Color(0xFF0F172A)
        else -> Color(0xFFFFFFFF)
    }

    val visualCenter = Offset(bx, by - loftPx)
    if (altitude > 0.2f) {
        drawCircle(
            color = Color(0xFFFFD600).copy(alpha = altitude * 0.35f),
            radius = ballRadius + 5f,
            center = visualCenter
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, mainColor),
            center = Offset(visualCenter.x - ballRadius * 0.3f, visualCenter.y - ballRadius * 0.3f),
            radius = ballRadius * 1.3f
        ),
        radius = ballRadius,
        center = visualCenter
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.45f),
        radius = ballRadius,
        center = visualCenter,
        style = Stroke(width = 1.1f)
    )
}
