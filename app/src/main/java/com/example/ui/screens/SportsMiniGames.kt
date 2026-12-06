package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// 1. CRICKET SUPER OVER (IPL STYLE 6-BALL BATTING CHALLENGE)
@Composable
fun CricketSuperOverGame(
    bestRuns: Int,
    onFinishOver: (Int) -> Unit
) {
    val pulseColors = LocalPulseColors.current
    var runs by remember { mutableIntStateOf(0) }
    var wickets by remember { mutableIntStateOf(0) }
    var ballsBowled by remember { mutableIntStateOf(0) }
    var deliverySpeed by remember { mutableFloatStateOf(0.022f) }
    var deliveryLabel by remember { mutableStateOf("Fast Delivery") }
    var ballProgress by remember { mutableFloatStateOf(0f) } // 0 = bowler, 0.82 = sweet crease, 1.0 = stumps
    var isBowling by remember { mutableStateOf(false) }
    var hitArcProgress by remember { mutableFloatStateOf(0f) }
    var lastShotBanner by remember { mutableStateOf("Tap BOWL to start the Super Over!") }
    var lastShotColor by remember { mutableStateOf(Color(0xFF00E676)) }
    val ballLog = remember { mutableStateListOf<String>() }

    val overComplete = ballsBowled >= 6 || wickets >= 2

    fun launchNextBall() {
        val types = listOf(
            "Express Pace • 146 km/h" to 0.027f,
            "Off-Spin • 89 km/h" to 0.017f,
            "Yorker • 142 km/h" to 0.025f,
            "Slower Ball • 112 km/h" to 0.019f
        )
        val pick = types[Random.nextInt(types.size)]
        deliveryLabel = pick.first
        deliverySpeed = pick.second
        ballProgress = 0f
        hitArcProgress = 0f
        isBowling = true
        lastShotBanner = "Watch the pitch — SWING in the green zone!"
        lastShotColor = Color(0xFF38BDF8)
    }

    fun resetOver() {
        runs = 0
        wickets = 0
        ballsBowled = 0
        ballProgress = 0f
        hitArcProgress = 0f
        isBowling = false
        ballLog.clear()
        lastShotBanner = "Tap BOWL to start the Super Over!"
        lastShotColor = Color(0xFF00E676)
    }

    LaunchedEffect(isBowling) {
        while (isBowling) {
            delay(16L)
            ballProgress += deliverySpeed
            if (ballProgress >= 1.02f) {
                isBowling = false
                ballsBowled++
                wickets++
                ballLog.add("W")
                lastShotBanner = "CLEAN BOWLED! Too late on the swing."
                lastShotColor = Color(0xFFFF3B5C)
                if (ballsBowled >= 6 || wickets >= 2) {
                    onFinishOver(runs)
                }
            }
        }
    }

    LaunchedEffect(hitArcProgress) {
        if (hitArcProgress in 0.01f..0.99f) {
            delay(16L)
            hitArcProgress = (hitArcProgress + 0.06f).coerceAtMost(1f)
        }
    }

    fun swingBat() {
        if (!isBowling) return
        isBowling = false
        ballsBowled++
        val delta = abs(ballProgress - 0.80f)
        val outcome = when {
            delta <= 0.048f -> Triple(6, "MASSIVE SIX! Into the stands!", Color(0xFF00E676))
            delta <= 0.095f -> Triple(4, "CRACKING FOUR! Raced to the rope!", Color(0xFF38BDF8))
            delta <= 0.15f -> Triple(2, "Good placement — 2 runs!", Color(0xFFFFB300))
            delta <= 0.21f -> Triple(1, "Quick single taken!", Color(0xFFCBD5E1))
            delta <= 0.28f -> Triple(0, "Dot ball — solid defense.", Color(0xFF94A3B8))
            else -> Triple(-1, "OUT! Caught in the deep!", Color(0xFFFF3B5C))
        }
        if (outcome.first == -1) {
            wickets++
            ballLog.add("W")
        } else {
            runs += outcome.first
            ballLog.add(outcome.first.toString())
            if (outcome.first >= 4) hitArcProgress = 0.02f
        }
        lastShotBanner = outcome.second
        lastShotColor = outcome.third
        if (ballsBowled >= 6 || wickets >= 2) {
            onFinishOver(runs)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scoreboard strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SUPER OVER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$runs / $wickets",
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "BALLS: $ballsBowled / 6",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "BEST: $bestRuns RUNS",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = pulseColors.goldAccent
                    )
                }
            }
        }

        // Ball-by-ball badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 0 until 6) {
                val entry = ballLog.getOrNull(i) ?: "·"
                val bg = when (entry) {
                    "6" -> MaterialTheme.colorScheme.primary
                    "4" -> MaterialTheme.colorScheme.secondary
                    "W" -> pulseColors.liveBadge
                    else -> pulseColors.cardElevated
                }
                val fg = when (entry) {
                    "6" -> MaterialTheme.colorScheme.onPrimary
                    "4" -> MaterialTheme.colorScheme.onSecondary
                    "W" -> Color.White
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entry,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = fg
                    )
                }
            }
        }

        // Cricket Pitch Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Lush stadium outfield
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A2E1E), Color(0xFF114B2F), Color(0xFF0D3B24))
                    )
                )

                // Pitch strip
                val pitchWidth = w * 0.28f
                val pitchLeft = (w - pitchWidth) / 2f
                drawRoundRect(
                    color = Color(0xFFD6B588),
                    topLeft = Offset(pitchLeft, h * 0.08f),
                    size = Size(pitchWidth, h * 0.84f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                // Sweet-spot batting zone (around 0.72..0.88)
                val sweetTop = h * (0.08f + 0.84f * 0.72f)
                val sweetHeight = h * 0.84f * 0.16f
                drawRect(
                    color = Color(0x5500E676),
                    topLeft = Offset(pitchLeft, sweetTop),
                    size = Size(pitchWidth, sweetHeight)
                )

                // Popping crease lines
                drawLine(
                    color = Color.White,
                    start = Offset(pitchLeft - 14f, h * 0.80f),
                    end = Offset(pitchLeft + pitchWidth + 14f, h * 0.80f),
                    strokeWidth = 4f
                )

                // Stumps at batting end
                for (offset in listOf(-10f, 0f, 10f)) {
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = Offset(w / 2f + offset, h * 0.89f),
                        end = Offset(w / 2f + offset, h * 0.95f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }

                // Cricket ball
                if (isBowling || ballProgress > 0f) {
                    val ballY = h * (0.10f + 0.80f * ballProgress.coerceAtMost(1f))
                    val radius = 7f + 8f * ballProgress.coerceAtMost(1f)
                    drawCircle(
                        color = Color(0xFFD50032),
                        radius = radius,
                        center = Offset(w / 2f, ballY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = radius * 0.35f,
                        center = Offset(w / 2f - radius * 0.25f, ballY - radius * 0.2f)
                    )
                }

                // Hit trajectory arc on 4 or 6!
                if (hitArcProgress > 0f && hitArcProgress < 1f) {
                    val x = w * 0.5f + w * 0.42f * hitArcProgress
                    val y = h * 0.78f - sin(hitArcProgress * PI).toFloat() * h * 0.65f
                    drawCircle(
                        color = Color(0xFF00E676),
                        radius = 12f,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Text(
            text = if (overComplete) "Innings Complete! Final Score: $runs/$wickets" else "$deliveryLabel • $lastShotBanner",
            style = MaterialTheme.typography.titleSmall,
            color = lastShotColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        if (overComplete) {
            Button(
                onClick = { resetOver() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("cricket_replay_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Play Another Super Over", style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Button(
                onClick = { if (isBowling) swingBat() else launchNextBall() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cricket_action_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBowling) pulseColors.liveBadge else MaterialTheme.colorScheme.primary,
                    contentColor = if (isBowling) Color.White else MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.SportsCricket, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBowling) "SWING BAT NOW!" else "BOWL BALL #${ballsBowled + 1}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

// 2. FOOTBALL PENALTY SHOOTOUT
@Composable
fun PenaltyShootoutGame(
    bestGoals: Int,
    onFinishShootout: (Int) -> Unit
) {
    val pulseColors = LocalPulseColors.current
    var goals by remember { mutableIntStateOf(0) }
    var kicksTaken by remember { mutableIntStateOf(0) }
    var selectedAim by remember { mutableIntStateOf(1) } // 0 = Left, 1 = Center, 2 = Right
    var keeperDive by remember { mutableIntStateOf(1) }
    var animProgress by remember { mutableFloatStateOf(0f) }
    var isKicking by remember { mutableStateOf(false) }
    var bannerText by remember { mutableStateOf("Choose corner & strike past the keeper!") }
    var bannerColor by remember { mutableStateOf(Color(0xFF38BDF8)) }
    val kickHistory = remember { mutableStateListOf<Boolean>() }

    val shootoutOver = kicksTaken >= 5

    LaunchedEffect(isKicking) {
        if (isKicking) {
            animProgress = 0f
            while (animProgress < 1f) {
                delay(16L)
                animProgress = (animProgress + 0.065f).coerceAtMost(1f)
            }
            val scored = selectedAim != keeperDive
            kicksTaken++
            kickHistory.add(scored)
            if (scored) {
                goals++
                bannerText = "GOAL!! Top corner rocket!"
                bannerColor = Color(0xFF00E676)
            } else {
                bannerText = "SAVED! Goalkeeper guessed right!"
                bannerColor = Color(0xFFFF3B5C)
            }
            isKicking = false
            if (kicksTaken >= 5) {
                onFinishShootout(goals)
            }
        }
    }

    fun shoot() {
        if (isKicking || shootoutOver) return
        keeperDive = Random.nextInt(3)
        isKicking = true
    }

    fun reset() {
        goals = 0
        kicksTaken = 0
        animProgress = 0f
        isKicking = false
        kickHistory.clear()
        bannerText = "Choose corner & strike past the keeper!"
        bannerColor = Color(0xFF38BDF8)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PENALTY SHOOTOUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "$goals / $kicksTaken GOALS",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 0 until 5) {
                            val res = kickHistory.getOrNull(i)
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (res) {
                                            true -> MaterialTheme.colorScheme.primary
                                            false -> pulseColors.liveBadge
                                            null -> pulseColors.cardElevated
                                        }
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "BEST: $bestGoals / 5",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = pulseColors.goldAccent
                    )
                }
            }
        }

        // Stadium Goal Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A1628), Color(0xFF0E3E26), Color(0xFF145634))
                    )
                )

                // Goal frame
                val goalLeft = w * 0.14f
                val goalRight = w * 0.86f
                val goalTop = h * 0.14f
                val goalBottom = h * 0.56f
                drawRect(
                    color = Color(0x22FFFFFF),
                    topLeft = Offset(goalLeft, goalTop),
                    size = Size(goalRight - goalLeft, goalBottom - goalTop)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(goalLeft, goalTop),
                    size = Size(goalRight - goalLeft, goalBottom - goalTop),
                    style = Stroke(width = 6f)
                )

                // Target marker
                val targetX = when (selectedAim) {
                    0 -> w * 0.25f
                    1 -> w * 0.50f
                    else -> w * 0.75f
                }
                drawCircle(
                    color = Color(0x6600E676),
                    radius = 18f,
                    center = Offset(targetX, h * 0.30f),
                    style = Stroke(
                        width = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                )

                // Goalkeeper
                val keeperTargetX = when (keeperDive) {
                    0 -> w * 0.27f
                    1 -> w * 0.50f
                    else -> w * 0.73f
                }
                val keeperX = w * 0.50f + (keeperTargetX - w * 0.50f) * animProgress
                drawRoundRect(
                    color = Color(0xFFFFB300),
                    topLeft = Offset(keeperX - 18f, h * 0.32f),
                    size = Size(36f, 44f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawCircle(
                    color = Color(0xFFFFE0B2),
                    radius = 12f,
                    center = Offset(keeperX, h * 0.26f)
                )

                // Soccer Ball
                val ballX = w * 0.50f + (targetX - w * 0.50f) * animProgress
                val ballY = h * 0.86f - (h * 0.56f) * animProgress - sin(animProgress * PI).toFloat() * 28f
                val ballRadius = 15f - 5f * animProgress
                drawCircle(color = Color.White, radius = ballRadius, center = Offset(ballX, ballY))
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = ballRadius * 0.45f,
                    center = Offset(ballX, ballY)
                )
            }
        }

        // Aim direction buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Left Corner", "Center", "Right Corner").forEachIndexed { idx, label ->
                val active = selectedAim == idx
                OutlinedButton(
                    onClick = { if (!isKicking) selectedAim = idx },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("penalty_aim_$idx"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.2.dp,
                        if (active) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        Text(
            text = bannerText,
            style = MaterialTheme.typography.titleSmall,
            color = bannerColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        if (shootoutOver) {
            Button(
                onClick = { reset() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("penalty_replay_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Play New Shootout ($goals/5)")
            }
        } else {
            Button(
                onClick = { shoot() },
                enabled = !isKicking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("penalty_shoot_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.SportsSoccer, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("STRIKE KICK #${kicksTaken + 1}", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// 3. 3-POINT SWISH BASKETBALL CHALLENGE
@Composable
fun ThreePointSwishGame(
    bestScore: Int,
    onFinishRound: (Int) -> Unit
) {
    val pulseColors = LocalPulseColors.current
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var isPlaying by remember { mutableStateOf(false) }
    var meterPos by remember { mutableFloatStateOf(0.5f) } // oscillates 0..1
    var meterDir by remember { mutableFloatStateOf(1f) }
    var shotAnim by remember { mutableFloatStateOf(0f) }
    var lastShotMade by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Tap START — release in the green arc for 3 pts!") }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (isPlaying && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
            if (secondsLeft <= 0) {
                isPlaying = false
                statusText = "BUZZER! Final Score: $score points"
                onFinishRound(score)
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(16L)
            val speed = 0.024f + (streak.coerceAtMost(6) * 0.0025f)
            meterPos += meterDir * speed
            if (meterPos >= 1f) {
                meterPos = 1f
                meterDir = -1f
            } else if (meterPos <= 0f) {
                meterPos = 0f
                meterDir = 1f
            }
            if (shotAnim in 0.01f..0.99f) {
                shotAnim = (shotAnim + 0.08f).coerceAtMost(1f)
            }
        }
    }

    fun startRound() {
        score = 0
        streak = 0
        secondsLeft = 30
        meterPos = 0.2f
        shotAnim = 0f
        isPlaying = true
        statusText = "Release in the green sweet spot!"
    }

    fun takeShot() {
        if (!isPlaying) return
        val dist = abs(meterPos - 0.5f)
        shotAnim = 0.02f
        if (dist <= 0.12f) {
            streak++
            val pts = if (streak >= 3) 6 else 3
            score += pts
            lastShotMade = true
            statusText = if (streak >= 3) "ON FIRE!! +$pts MONEYBALL SWISH!" else "SWISH! +3 pts (Streak $streak)"
        } else {
            streak = 0
            lastShotMade = false
            statusText = "Rimmed out! Reset rhythm!"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("3-POINT CONTEST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (streak >= 3) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "On Fire Bonus",
                                modifier = Modifier.size(16.dp),
                                tint = pulseColors.liveBadge
                            )
                        }
                    }
                    Text(
                        text = "$score PTS",
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${secondsLeft}s",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ScoreMonoFontFamily),
                        color = if (secondsLeft <= 7 && isPlaying) pulseColors.liveBadge else MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "BEST: $bestScore PTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = pulseColors.goldAccent
                    )
                }
            }
        }

        // Court & Shot Arc Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Hardwood arena backdrop
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF141B29), Color(0xFF2B2118), Color(0xFF4A311C))
                    )
                )

                // Backboard & Rim
                val rimCenterX = w * 0.78f
                val rimY = h * 0.34f
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.87f, h * 0.14f),
                    end = Offset(w * 0.87f, h * 0.40f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFF5722),
                    start = Offset(rimCenterX - 24f, rimY),
                    end = Offset(w * 0.86f, rimY),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )

                // Shot Power Meter bar at bottom
                val barLeft = w * 0.10f
                val barWidth = w * 0.80f
                val barY = h * 0.82f
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(barLeft, barY),
                    size = Size(barWidth, 20f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Green sweet spot (0.38..0.62)
                drawRoundRect(
                    color = Color(0xFF00E676),
                    topLeft = Offset(barLeft + barWidth * 0.38f, barY),
                    size = Size(barWidth * 0.24f, 20f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                // Moving release cursor
                val cursorX = barLeft + barWidth * meterPos
                drawCircle(
                    color = Color.White,
                    radius = 14f,
                    center = Offset(cursorX, barY + 10f)
                )

                // Animated Basketball Arc
                val bx = w * 0.18f + (rimCenterX - w * 0.18f) * shotAnim
                val arcHeight = if (lastShotMade) h * 0.44f else h * 0.28f
                val by = h * 0.62f - (h * 0.28f) * shotAnim - sin(shotAnim * PI).toFloat() * arcHeight
                drawCircle(
                    color = Color(0xFFFF6D00),
                    radius = 16f,
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = Color(0xFF3E2723),
                    radius = 16f,
                    center = Offset(bx, by),
                    style = Stroke(width = 2.5f)
                )
            }
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.titleSmall,
            color = if (streak >= 3) pulseColors.goldAccent else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { if (isPlaying) takeShot() else startRound() },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("basketball_action_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Icon(Icons.Rounded.SportsBasketball, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPlaying) "SHOOT 3-POINTER!" else "START 30s SHOOTOUT",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
