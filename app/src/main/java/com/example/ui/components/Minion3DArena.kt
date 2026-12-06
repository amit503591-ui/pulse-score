package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchPlayItem
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.VenueWeather
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun Minion3DArena(
    awayAbbr: String,
    homeAbbr: String,
    awayScoreText: String,
    homeScoreText: String,
    sportCategory: SportCategory,
    venueWeather: VenueWeather?,
    matchState: MatchState = MatchState.LIVE,
    statusClock: String = "LIVE",
    awayColorHex: String? = null,
    homeColorHex: String? = null,
    keyPlays: List<MatchPlayItem> = emptyList(),
    latestPlayText: String? = null,
    showArcadeScoreButtons: Boolean = false,
    onInteractiveGoal: ((isHome: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val awayJersey = remember(awayColorHex) { parseTeamAccentColor(awayColorHex, Color(0xFF0284C7)) }
    val homeJersey = remember(homeColorHex) { parseTeamAccentColor(homeColorHex, Color(0xFF00C853)) }

    var prevAwayScore by remember(awayAbbr) { mutableStateOf(awayScoreText) }
    var prevHomeScore by remember(homeAbbr) { mutableStateOf(homeScoreText) }
    var lastEnactedPlayId by remember(awayAbbr, homeAbbr) { mutableStateOf<String?>(null) }

    var activePlayIndex by remember { mutableIntStateOf(0) }
    var actionBanner by remember {
        mutableStateOf(
            when (matchState) {
                MatchState.LIVE -> "3D Minions playing live! Tap pitch to pass or shoot"
                MatchState.UPCOMING -> "Pre-match 3D warm-up drill — waiting for kickoff"
                MatchState.FINAL -> "Full-time 3D match replay — tap any key play below!"
            }
        )
    }
    var activeCommentary by remember(latestPlayText) {
        mutableStateOf(latestPlayText ?: keyPlays.firstOrNull()?.text ?: "3v3 Minion squads live on the pitch")
    }
    var bannerColor by remember { mutableStateOf(Color(0xFF00E676)) }
    var celebrationTimer by remember { mutableFloatStateOf(0f) }
    var celebratingSide by remember { mutableIntStateOf(0) } // 0=both, -1=away, 1=home
    var possessionHome by remember { mutableStateOf(true) }
    var batSwingTimer by remember { mutableFloatStateOf(0f) }
    var clockTick by remember { mutableFloatStateOf(0f) }

    // 3D Ball state + flight trail
    var ballX by remember { mutableFloatStateOf(0f) }
    var ballY by remember { mutableFloatStateOf(0.08f) }
    var ballZ by remember { mutableFloatStateOf(0.46f) }
    var ballVx by remember { mutableFloatStateOf(0.015f) }
    var ballVy by remember { mutableFloatStateOf(0.036f) }
    var ballVz by remember { mutableFloatStateOf(0.010f) }
    val ballWorldTrail = remember { ArrayDeque<Triple<Float, Float, Float>>(12) }

    // 6-player (3v3) 3D Minion squad matching sport roles (Keeper/Batter + Strikers + Midfielders)
    val isBatSport = sportCategory == SportCategory.CRICKET || sportCategory == SportCategory.BASEBALL
    val players = remember(sportCategory) {
        mutableStateListOf(
            // Away team (3 minions)
            MinionPlayer3D(0, isHome = false, isOneEye = false, role = MinionRole.STRIKER, x = -0.42f, y = 0f, z = 0.34f, baseX = -0.44f, baseZ = 0.36f, phase = 0.2f),
            MinionPlayer3D(1, isHome = false, isOneEye = true, role = MinionRole.MIDFIELDER, x = -0.62f, y = 0f, z = 0.62f, baseX = -0.58f, baseZ = 0.62f, phase = 1.4f),
            MinionPlayer3D(2, isHome = false, isOneEye = false, role = MinionRole.KEEPER_OR_BATTER, x = -0.10f, y = 0f, z = 0.84f, baseX = 0.0f, baseZ = 0.84f, phase = 2.6f, hasBat = false),
            // Home team (3 minions)
            MinionPlayer3D(3, isHome = true, isOneEye = false, role = MinionRole.STRIKER, x = 0.42f, y = 0f, z = 0.36f, baseX = 0.44f, baseZ = 0.36f, phase = 3.2f),
            MinionPlayer3D(4, isHome = true, isOneEye = true, role = MinionRole.MIDFIELDER, x = 0.62f, y = 0f, z = 0.60f, baseX = 0.58f, baseZ = 0.60f, phase = 4.5f),
            MinionPlayer3D(5, isHome = true, isOneEye = true, role = MinionRole.KEEPER_OR_BATTER, x = 0.08f, y = 0f, z = 0.22f, baseX = 0.0f, baseZ = 0.22f, phase = 5.4f, hasBat = isBatSport)
        )
    }

    val confetti = remember { mutableStateListOf<Confetti3D>() }
    val weatherParticles = remember {
        mutableStateListOf<WeatherParticle>().apply {
            repeat(28) {
                add(WeatherParticle(Random.nextFloat(), Random.nextFloat(), 0.015f + Random.nextFloat() * 0.02f))
            }
        }
    }

    fun spawnConfetti(primary: Color, secondary: Color) {
        confetti.clear()
        val palette = listOf(Color(0xFFFFD600), primary, secondary, Color(0xFFFF3B5C), Color.White)
        repeat(40) {
            confetti.add(
                Confetti3D(
                    x = 0.5f + (Random.nextFloat() - 0.5f) * 0.36f,
                    y = 0.32f,
                    vx = (Random.nextFloat() - 0.5f) * 0.032f,
                    vy = -0.020f - Random.nextFloat() * 0.030f,
                    color = palette[it % palette.size],
                    life = 1f
                )
            )
        }
    }

    fun enactLivePlay(action: LivePlayAction, homeActing: Boolean, label: String, commentary: String) {
        possessionHome = homeActing
        actionBanner = label
        activeCommentary = commentary
        ballWorldTrail.clear()

        when (action) {
            LivePlayAction.BIG_SIX_OR_HOMERUN -> {
                batSwingTimer = 0.55f
                celebratingSide = if (homeActing) 1 else -1
                celebrationTimer = 3.0f
                bannerColor = Color(0xFF00E676)
                ballX = 0f; ballY = 0.14f; ballZ = 0.26f
                ballVx = (if (homeActing) 0.018f else -0.018f) + (Random.nextFloat() - 0.5f) * 0.015f
                ballVy = 0.115f
                ballVz = 0.028f
                spawnConfetti(homeJersey, awayJersey)
            }

            LivePlayAction.GOAL_OR_SCORE, LivePlayAction.THREE_POINT_OR_DUNK -> {
                celebratingSide = if (homeActing) 1 else -1
                celebrationTimer = 3.2f
                bannerColor = if (homeActing) Color(0xFF00E676) else Color(0xFF38BDF8)
                ballX = if (homeActing) 0.24f else -0.24f
                ballY = 0.14f
                ballZ = 0.34f
                ballVx = -ballX * 0.065f
                ballVy = if (action == LivePlayAction.THREE_POINT_OR_DUNK) 0.105f else 0.088f
                ballVz = 0.030f
                for (i in players.indices) {
                    if (players[i].isHome == homeActing) {
                        players[i] = players[i].copy(vy = 0.090f + Random.nextFloat() * 0.02f)
                    }
                }
                spawnConfetti(homeJersey, awayJersey)
            }

            LivePlayAction.WICKET_OR_SAVE -> {
                celebratingSide = if (homeActing) -1 else 1
                celebrationTimer = 1.8f
                bannerColor = Color(0xFFFF3B5C)
                ballX = 0.16f; ballY = 0.26f; ballZ = 0.80f
                ballVx = if (Random.nextBoolean()) 0.038f else -0.038f
                ballVy = 0.055f
                ballVz = -0.026f
                // Trigger goalkeeper dive animation
                for (i in players.indices) {
                    if (players[i].role == MinionRole.KEEPER_OR_BATTER) {
                        players[i] = players[i].copy(
                            diveOffsetX = if (ballVx > 0) 0.22f else -0.22f,
                            vy = 0.065f
                        )
                    }
                }
            }

            LivePlayAction.SET_PIECE_SHOT -> {
                bannerColor = Color(0xFFFFB300)
                ballX = if (homeActing) 0.28f else -0.28f
                ballY = 0.08f
                ballZ = 0.30f
                ballVx = -ballX * 0.06f
                ballVy = 0.086f
                ballVz = 0.028f
            }

            LivePlayAction.OPEN_PLAY_RALLY, LivePlayAction.WARMUP_DRILL -> {
                bannerColor = Color(0xFF38BDF8)
                ballVx = (Random.nextFloat() - 0.5f) * 0.044f
                ballVz = (if (homeActing) 0.022f else -0.022f)
                ballVy = 0.062f
            }

            LivePlayAction.FULL_TIME_CELEBRATION -> {
                celebratingSide = 0
                celebrationTimer = 3.5f
                bannerColor = Color(0xFFFFB300)
                spawnConfetti(homeJersey, awayJersey)
            }
        }
    }

    // 1. Live Score Change Detector -> Enact immediate 3D scoring sequence when REST scores update!
    LaunchedEffect(awayScoreText, homeScoreText) {
        val awayChanged = awayScoreText != prevAwayScore && awayScoreText != "-"
        val homeChanged = homeScoreText != prevHomeScore && homeScoreText != "-"
        if (awayChanged || homeChanged) {
            val homeScored = homeChanged
            val teamTag = if (homeScored) homeAbbr else awayAbbr
            val action = when (sportCategory) {
                SportCategory.CRICKET, SportCategory.BASEBALL -> LivePlayAction.BIG_SIX_OR_HOMERUN
                SportCategory.BASKETBALL -> LivePlayAction.THREE_POINT_OR_DUNK
                else -> LivePlayAction.GOAL_OR_SCORE
            }
            enactLivePlay(
                action = action,
                homeActing = homeScored,
                label = "LIVE SCORE UPDATE! $teamTag SCORES!",
                commentary = keyPlays.firstOrNull()?.text ?: "$teamTag updated the scoreboard ($awayAbbr $awayScoreText - $homeScoreText $homeAbbr)"
            )
        }
        prevAwayScore = awayScoreText
        prevHomeScore = homeScoreText
    }

    // 2. Live Play-by-Play Choreography Detector -> Whenever a new play arrives from ESPN REST API, enact it in 3D!
    LaunchedEffect(keyPlays.firstOrNull()?.id) {
        val newest = keyPlays.firstOrNull() ?: return@LaunchedEffect
        if (newest.id != lastEnactedPlayId) {
            lastEnactedPlayId = newest.id
            activePlayIndex = 0
            val action = classifyPlayAction(newest, sportCategory)
            val mentionsHome = newest.text.contains(homeAbbr, ignoreCase = true)
            val mentionsAway = newest.text.contains(awayAbbr, ignoreCase = true)
            val homeActing = when {
                mentionsHome -> true
                mentionsAway -> false
                else -> Random.nextBoolean()
            }
            val clockPrefix = listOf(newest.periodLabel, newest.clock).filter { it.isNotBlank() }.joinToString(" ")
            enactLivePlay(
                action = action,
                homeActing = homeActing,
                label = if (clockPrefix.isNotBlank()) "LIVE PLAY • $clockPrefix" else "LIVE PLAY IN ACTION",
                commentary = newest.text
            )
        }
    }

    // 3. Autonomous Live Match Flow Director (keeps the 3v3 Minions genuinely playing live match sequences continuously!)
    LaunchedEffect(matchState, sportCategory) {
        while (true) {
            delay(if (matchState == MatchState.LIVE) 4200L else 6000L)
            if (celebrationTimer <= 0f) {
                if (matchState == MatchState.FINAL && keyPlays.isNotEmpty()) {
                    // Cycle through real key plays from the match automatically!
                    val nextIdx = (activePlayIndex + 1) % keyPlays.take(8).size
                    activePlayIndex = nextIdx
                    val play = keyPlays[nextIdx]
                    val action = classifyPlayAction(play, sportCategory)
                    enactLivePlay(
                        action = action,
                        homeActing = nextIdx % 2 == 0,
                        label = "REPLAY • ${play.periodLabel} ${play.clock}".trim(),
                        commentary = play.text
                    )
                } else {
                    // Live ongoing match rally (pass -> attack -> shot / bowl -> swing!)
                    possessionHome = !possessionHome
                    if (isBatSport) {
                        // Bowler minion delivers down the 3D pitch, batter minion swings!
                        ballX = 0f; ballY = 0.16f; ballZ = 0.80f
                        ballVx = (Random.nextFloat() - 0.5f) * 0.008f
                        ballVz = -0.032f
                        ballVy = 0.042f
                        batSwingTimer = 0.45f
                        actionBanner = "LIVE DELIVERY • ${if (possessionHome) homeAbbr else awayAbbr} AT THE CREASE"
                        bannerColor = Color(0xFF38BDF8)
                    } else {
                        val action = if (Random.nextFloat() < 0.35f) LivePlayAction.SET_PIECE_SHOT else LivePlayAction.OPEN_PLAY_RALLY
                        val team = if (possessionHome) homeAbbr else awayAbbr
                        enactLivePlay(
                            action = action,
                            homeActing = possessionHome,
                            label = if (matchState == MatchState.UPCOMING) "WARM-UP • $team DRILL" else "LIVE POSSESSION • $team",
                            commentary = keyPlays.firstOrNull()?.text ?: "$team building an attack in 3D!"
                        )
                    }
                }
            }
        }
    }

    // 4. 60 FPS 3D Physics, Team AI Formation & Goggle Tracking Loop
    LaunchedEffect(Unit) {
        while (true) {
            delay(16L)
            clockTick += 0.085f
            if (celebrationTimer > 0f) celebrationTimer = (celebrationTimer - 0.016f).coerceAtLeast(0f)
            if (batSwingTimer > 0f) batSwingTimer = (batSwingTimer - 0.016f).coerceAtLeast(0f)

            // 3D ball physics
            ballX += ballVx
            ballZ += ballVz
            ballY += ballVy
            ballVy -= 0.0040f

            if (ballY <= 0.05f) {
                ballY = 0.05f
                ballVy = if (abs(ballVy) > 0.012f) -ballVy * 0.56f else 0f
                ballVx *= 0.968f
                ballVz *= 0.968f
            }

            if (ballX < -0.88f || ballX > 0.88f) {
                ballVx = -ballVx * 0.82f
                ballX = ballX.coerceIn(-0.88f, 0.88f)
            }
            if (ballZ < 0.14f || ballZ > 0.90f) {
                ballVz = -ballVz * 0.82f
                ballZ = ballZ.coerceIn(0.14f, 0.90f)
            }

            ballWorldTrail.addLast(Triple(ballX, ballY, ballZ))
            while (ballWorldTrail.size > 10) {
                ballWorldTrail.removeFirst()
            }

            // Pick closest outfield minion on each team to actively contest the ball
            var closestOutfieldIdx = 0
            var minDist = Float.MAX_VALUE
            players.forEachIndexed { idx, p ->
                if (p.role != MinionRole.KEEPER_OR_BATTER) {
                    val d = abs(p.x - ballX) + abs(p.z - ballZ)
                    if (d < minDist) {
                        minDist = d
                        closestOutfieldIdx = idx
                    }
                }
            }

            for (i in players.indices) {
                val p = players[i]
                val targetX: Float
                val targetZ: Float

                when (p.role) {
                    MinionRole.KEEPER_OR_BATTER -> {
                        // Goalkeeper tracks ball laterally along goal line; batter holds crease
                        targetX = if (isBatSport) 0f else (ballX * 0.35f + p.diveOffsetX).coerceIn(-0.34f, 0.34f)
                        targetZ = p.baseZ
                    }
                    else -> {
                        if (i == closestOutfieldIdx) {
                            targetX = ballX
                            targetZ = ballZ
                        } else {
                            // Dynamic tactical 3v3 movement shifting with possession
                            val pushZ = if (p.isHome == possessionHome) 0.12f else -0.08f
                            targetX = (p.baseX + sin(clockTick * 0.7f + p.phase) * 0.18f).coerceIn(-0.82f, 0.82f)
                            targetZ = (p.baseZ + pushZ + cos(clockTick * 0.55f + p.phase) * 0.08f).coerceIn(0.20f, 0.80f)
                        }
                    }
                }

                val speedLerp = if (i == closestOutfieldIdx) 0.082f else 0.036f
                val nx = p.x + (targetX - p.x) * speedLerp
                val nz = p.z + (targetZ - p.z) * speedLerp
                val nextDive = p.diveOffsetX * 0.90f

                var ny = p.y + p.vy
                var nvy = p.vy - 0.0046f
                if (ny <= 0f) {
                    ny = 0f
                    val shouldJump = celebrationTimer > 0f && (celebratingSide == 0 || (celebratingSide == 1 && p.isHome) || (celebratingSide == -1 && !p.isHome))
                    nvy = if (shouldJump) 0.070f else 0f
                }

                // Contact! Outfield minion kicks / passes, or cricket batter smashes incoming ball!
                val nearBall = abs(nx - ballX) < 0.09f && abs(nz - ballZ) < 0.09f && ballY < 0.18f
                if (nearBall) {
                    if (isBatSport && p.hasBat && ballVz < 0f) {
                        batSwingTimer = 0.45f
                        ballVx = (Random.nextFloat() - 0.5f) * 0.052f
                        ballVz = 0.034f
                        ballVy = 0.088f
                    } else if (i == closestOutfieldIdx) {
                        // Pass to a teammate or shoot toward far goal!
                        val teammate = players.firstOrNull { it.isHome == p.isHome && it.id != p.id }
                        if (teammate != null && Random.nextFloat() < 0.55f) {
                            ballVx = (teammate.x - ballX) * 0.075f
                            ballVz = (teammate.z - ballZ) * 0.075f
                            ballVy = 0.048f
                        } else {
                            ballVx = (-ballX) * 0.045f + (Random.nextFloat() - 0.5f) * 0.025f
                            ballVz = if (p.isHome) 0.032f else -0.026f
                            ballVy = 0.068f
                        }
                    }
                }

                players[i] = p.copy(x = nx, y = ny, z = nz, vy = nvy, diveOffsetX = nextDive)
            }

            // Update confetti
            for (i in confetti.indices.reversed()) {
                val c = confetti[i]
                c.x += c.vx; c.y += c.vy; c.vy += 0.0014f; c.life -= 0.012f
                if (c.life <= 0f) confetti.removeAt(i)
            }

            // Update venue weather rain/snow particles
            for (i in weatherParticles.indices) {
                val wp = weatherParticles[i]
                wp.y += wp.speed
                if (wp.y > 1f) {
                    wp.y = 0f
                    wp.x = Random.nextFloat()
                }
            }
        }
    }

    val isRaining = venueWeather?.weatherCode in 51..67 || venueWeather?.weatherCode in 80..82 || venueWeather?.weatherCode in 95..99
    val isSnowing = venueWeather?.weatherCode in 71..77 || venueWeather?.weatherCode in 85..86
    val isDaySky = venueWeather?.isDay ?: true

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Broadcast Jumbotron Top Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (possessionHome) homeJersey else awayJersey)
                    )
                    Column {
                        Text(
                            text = "3D LIVE MATCH SIM • ${statusClock.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Text(
                            text = activeCommentary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = pulseColors.cardElevated,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Text(
                        text = "$awayAbbr $awayScoreText - $homeScoreText $homeAbbr",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Interactive 3D Stadium Viewport
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(292.dp)
                .testTag("minion_3d_canvas"),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = if (celebrationTimer > 0f) 1.8.dp else 1.dp,
                color = if (celebrationTimer > 0f) bannerColor else pulseColors.cardBorder
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val targetX = ((tapOffset.x / w) * 2f - 1f).coerceIn(-0.85f, 0.85f)
                                val horizon = h * 0.33f
                                val normalizedDepth = (1f - ((tapOffset.y - horizon) / (h - horizon))).coerceIn(0.16f, 0.88f)
                                ballVx = (targetX - ballX) * 0.088f
                                ballVz = (normalizedDepth - ballZ) * 0.088f
                                ballVy = 0.078f
                                actionBanner = "Manual 3D Pass! Minions sprinting to ball!"
                                bannerColor = Color(0xFF38BDF8)
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val horizonY = h * 0.34f

                    // 1. Live Venue Weather Sky
                    val skyTop = when {
                        isRaining -> Color(0xFF101926)
                        isDaySky -> Color(0xFF0E64B5)
                        else -> Color(0xFF070B14)
                    }
                    val skyBottom = when {
                        isRaining -> Color(0xFF283A52)
                        isDaySky -> Color(0xFF67C6F5)
                        else -> Color(0xFF162238)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(colors = listOf(skyTop, skyBottom)),
                        size = Size(w, horizonY + 12f)
                    )

                    if (isDaySky && !isRaining) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xCCFFE082), Color(0x00FFE082)),
                                center = Offset(w * 0.82f, h * 0.14f),
                                radius = w * 0.24f
                            ),
                            radius = w * 0.24f,
                            center = Offset(w * 0.82f, h * 0.14f)
                        )
                    } else {
                        for (fx in listOf(w * 0.16f, w * 0.84f)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xAAFFFFFF), Color(0x00FFFFFF)),
                                    center = Offset(fx, h * 0.11f),
                                    radius = w * 0.18f
                                ),
                                radius = w * 0.18f,
                                center = Offset(fx, h * 0.11f)
                            )
                        }
                    }

                    // Stadium crowd deck & team-colored LED ribbon
                    drawRect(Color(0xFF141C2B), Offset(0f, horizonY - 26f), Size(w, 28f))
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(awayJersey, Color(0xFFFFD600), homeJersey)),
                        topLeft = Offset(0f, horizonY - 5f),
                        size = Size(w, 5f)
                    )

                    // 2. Sport-specific 3D Field / Pitch / Court
                    drawSport3DField(w, h, horizonY, sportCategory)

                    fun project(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
                        val depthScale = 1f / (0.68f + z * 0.92f)
                        val sx = w * 0.5f + x * (w * 0.44f) * depthScale
                        val groundY = horizonY + (h - horizonY) * (1f - z * 0.84f)
                        val sy = groundY - y * (h * 0.58f) * depthScale
                        return Triple(sx, sy, depthScale)
                    }

                    // Project read-only 3D ball trail without mutating state during draw
                    val ballProj = project(ballX, ballY, ballZ)
                    val projectedTrail = ballWorldTrail.map { (tx, ty, tz) ->
                        val p = project(tx, ty, tz)
                        Offset(p.first, p.second)
                    }

                    // 3. Painter's Algorithm Depth Sorting (far Z -> near Z)
                    val sortedPlayers = players.sortedByDescending { it.z }
                    var ballDrawn = false

                    sortedPlayers.forEach { p ->
                        if (!ballDrawn && ballZ > p.z) {
                            draw3DGameBall(ballProj, project(ballX, 0f, ballZ), sportCategory, projectedTrail)
                            ballDrawn = true
                        }
                        val pos = project(p.x, p.y, p.z)
                        val ground = project(p.x, 0f, p.z)
                        val cheering = celebrationTimer > 0f && (celebratingSide == 0 || (celebratingSide == 1 && p.isHome) || (celebratingSide == -1 && !p.isHome))
                        draw3DMinionPlayer(
                            screenX = pos.first,
                            screenY = pos.second,
                            groundY = ground.second,
                            scale = pos.third,
                            jerseyColor = if (p.isHome) homeJersey else awayJersey,
                            isOneEye = p.isOneEye,
                            hasBat = p.hasBat,
                            isKeeper = p.role == MinionRole.KEEPER_OR_BATTER && !isBatSport,
                            lookTarget = Offset(ballProj.first, ballProj.second),
                            animPhase = clockTick + p.phase,
                            isCheering = cheering,
                            isSwingingBat = batSwingTimer > 0f && p.hasBat
                        )
                    }
                    if (!ballDrawn) {
                        draw3DGameBall(ballProj, project(ballX, 0f, ballZ), sportCategory, projectedTrail)
                    }

                    // 4. Live Weather Particles (Rain / Snow)
                    if (isRaining) {
                        weatherParticles.forEach { wp ->
                            drawLine(
                                color = Color(0x8893C5FD),
                                start = Offset(wp.x * w, wp.y * h),
                                end = Offset(wp.x * w - 5f, wp.y * h + 16f),
                                strokeWidth = 2f
                            )
                        }
                    } else if (isSnowing) {
                        weatherParticles.forEach { wp ->
                            drawCircle(Color(0xCCFFFFFF), radius = 3.5f, center = Offset(wp.x * w, wp.y * h))
                        }
                    }

                    // 5. Confetti Burst
                    confetti.forEach { c ->
                        drawCircle(
                            color = c.color.copy(alpha = c.life.coerceIn(0f, 1f)),
                            radius = 5.5f,
                            center = Offset(c.x * w, c.y * h)
                        )
                    }
                }

                // Floating Live Broadcast Action Pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 12.dp, end = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xCC0B0E14),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (celebrationTimer > 0f) Icons.Rounded.Celebration else Icons.Rounded.TouchApp,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = bannerColor
                        )
                        Text(
                            text = actionBanner,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Team Jersey Legend at Bottom Corners
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TeamKitChip(abbr = awayAbbr, color = awayJersey, hasBall = !possessionHome)
                    TeamKitChip(abbr = homeAbbr, color = homeJersey, hasBall = possessionHome)
                }
            }
        }

        // Interactive Real Match Key-Play Chips (tap any real play to watch 3D Minions re-enact it!)
        if (keyPlays.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(keyPlays.take(8), key = { idx, p -> "play3d_${p.id}_$idx" }) { idx, play ->
                    val selected = activePlayIndex == idx
                    Surface(
                        modifier = Modifier
                            .testTag("minion_play_chip_$idx")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                activePlayIndex = idx
                                val action = classifyPlayAction(play, sportCategory)
                                val homeAct = play.text.contains(homeAbbr, ignoreCase = true) || (!play.text.contains(awayAbbr, ignoreCase = true) && idx % 2 == 0)
                                enactLivePlay(
                                    action = action,
                                    homeActing = homeAct,
                                    label = "3D REPLAY • ${play.periodLabel} ${play.clock}".trim(),
                                    commentary = play.text
                                )
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Replay play in 3D",
                                modifier = Modifier.size(14.dp),
                                tint = if (play.isScoringPlay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = listOf(play.periodLabel, play.clock).filter { it.isNotBlank() }.joinToString(" ")
                                    .ifBlank { "Play #${idx + 1}" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Interactive Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val action = when (sportCategory) {
                        SportCategory.CRICKET, SportCategory.BASEBALL -> LivePlayAction.BIG_SIX_OR_HOMERUN
                        SportCategory.BASKETBALL -> LivePlayAction.THREE_POINT_OR_DUNK
                        else -> LivePlayAction.SET_PIECE_SHOT
                    }
                    enactLivePlay(
                        action = action,
                        homeActing = possessionHome,
                        label = "Interactive 3D Power Shot!",
                        commentary = activeCommentary
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("minion_kick_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.SportsSoccer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBatSport) "Smash Hit" else "Shoot / Pass", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = {
                    if (keyPlays.isNotEmpty()) {
                        val nextIdx = (activePlayIndex + 1) % keyPlays.take(8).size
                        activePlayIndex = nextIdx
                        val play = keyPlays[nextIdx]
                        enactLivePlay(
                            action = classifyPlayAction(play, sportCategory),
                            homeActing = nextIdx % 2 == 0,
                            label = "3D PLAY • ${play.periodLabel} ${play.clock}".trim(),
                            commentary = play.text
                        )
                    } else {
                        celebratingSide = 0
                        celebrationTimer = 2.0f
                        for (i in players.indices) players[i] = players[i].copy(vy = 0.088f)
                        actionBanner = "3D Minion Squad Stadium Wave!"
                        bannerColor = Color(0xFFFFB300)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("minion_cheer_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, pulseColors.cardBorder)
            ) {
                Icon(
                    imageVector = if (keyPlays.isNotEmpty()) Icons.Rounded.Replay else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (keyPlays.isNotEmpty()) "Next Live Play" else "Cheer Wave", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (showArcadeScoreButtons && onInteractiveGoal != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onInteractiveGoal(false)
                        enactLivePlay(LivePlayAction.GOAL_OR_SCORE, homeActing = false, label = "$awayAbbr SCORES IN 3D!", commentary = "$awayAbbr 3D Minion squad takes the point!")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("minion_score_away"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Score $awayAbbr (+1)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                OutlinedButton(
                    onClick = {
                        onInteractiveGoal(true)
                        enactLivePlay(LivePlayAction.GOAL_OR_SCORE, homeActing = true, label = "$homeAbbr SCORES IN 3D!", commentary = "$homeAbbr 3D Minion squad celebrates!")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("minion_score_home"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text("Score $homeAbbr (+1)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun TeamKitChip(
    abbr: String,
    color: Color,
    hasBall: Boolean
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xBB0B0E14),
        border = BorderStroke(1.dp, if (hasBall) color else Color(0x44FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = if (hasBall) "$abbr • BALL" else abbr,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}
