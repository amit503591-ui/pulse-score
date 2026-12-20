package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonPinCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchLeaderItem
import com.example.data.model.MatchPlayItem
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.VenueWeather
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive 2D Tactical Live Gameplay Field.
 * Renders every player's real-time movement (Cricket 11 fielders + 2 batters + bowler, Soccer 11v11,
 * Basketball 5v5, Baseball 9+1), supports tapping any player spot to reveal name/position/live status,
 * and animates Fours, Sixes, Wickets, Runs, Goals, and 3-Pointers with wagon-wheel trails.
 */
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
    leaders: List<MatchLeaderItem> = emptyList(),
    awayLineup: List<String> = emptyList(),
    homeLineup: List<String> = emptyList(),
    onInspectPlayer: ((String) -> Unit)? = null,
    showArcadeScoreButtons: Boolean = false,
    onInteractiveGoal: ((isHome: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val awayJersey = remember(awayColorHex) { parseTeamAccentColor(awayColorHex, Color(0xFF0284C7)) }
    val homeJersey = remember(homeColorHex) { parseTeamAccentColor(homeColorHex, Color(0xFF00C853)) }
    val isCricket = sportCategory == SportCategory.CRICKET
    val isBatSport = isCricket || sportCategory == SportCategory.BASEBALL

    var cricketPreset by remember { mutableStateOf(CricketFieldPreset.POWERPLAY) }
    var showFullNames by remember { mutableStateOf(false) }
    var selectedPlayerId by remember { mutableStateOf<Int?>(null) }
    var homeBatting by remember { mutableStateOf(true) }

    var prevAwayScore by remember(awayAbbr) { mutableStateOf(awayScoreText) }
    var prevHomeScore by remember(homeAbbr) { mutableStateOf(homeScoreText) }
    var lastEnactedPlayId by remember(awayAbbr, homeAbbr) { mutableStateOf<String?>(null) }

    var activePlayIndex by remember { mutableIntStateOf(0) }
    var shotCounter by remember { mutableIntStateOf(0) }
    var actionBanner by remember {
        mutableStateOf(
            if (isCricket) "2D Live Field • Tap any fielder for name, or tap grass for 4 / 6"
            else "2D Tactical View • Tap any player spot for name & position"
        )
    }
    var activeCommentary by remember(latestPlayText) {
        mutableStateOf(
            latestPlayText ?: keyPlays.firstOrNull()?.text
                ?: if (isCricket) "11 fielders & 2 batters tracking live ball movement" else "Full 2D squad formation active"
        )
    }
    var bannerColor by remember { mutableStateOf(Color(0xFF00E676)) }
    var bigEventStamp by remember { mutableStateOf<String?>(null) }
    var bigEventColor by remember { mutableStateOf(Color(0xFFFFD600)) }
    var bigEventTimer by remember { mutableFloatStateOf(0f) }
    var wicketsBrokenTimer by remember { mutableFloatStateOf(0f) }
    var battersRunningTimer by remember { mutableFloatStateOf(0f) }
    var bowlerRunUpTimer by remember { mutableFloatStateOf(0f) }
    var possessionHome by remember { mutableStateOf(true) }
    var clockTick by remember { mutableFloatStateOf(0f) }

    // 2D Ball trajectory state (normalized 0f..1f)
    var ballX by remember { mutableFloatStateOf(0.50f) }
    var ballY by remember { mutableFloatStateOf(if (isCricket) 0.59f else 0.50f) }
    var ballStartX by remember { mutableFloatStateOf(0.50f) }
    var ballStartY by remember { mutableFloatStateOf(if (isCricket) 0.59f else 0.50f) }
    var ballTargetX by remember { mutableFloatStateOf(0.50f) }
    var ballTargetY by remember { mutableFloatStateOf(if (isCricket) 0.59f else 0.50f) }
    var ballFlightProgress by remember { mutableFloatStateOf(1f) }
    var ballFlightSpeed by remember { mutableFloatStateOf(0.03f) }
    var ballPeakAltitude by remember { mutableFloatStateOf(0f) }
    var ballAltitude by remember { mutableFloatStateOf(0f) }
    var ballTrailColor by remember { mutableStateOf(Color(0xFF00E676)) }
    var isRelayReturn by remember { mutableStateOf(false) }

    val liveTrailPoints = remember { mutableStateListOf<Offset>() }
    val shotHistory = remember { mutableStateListOf<ShotTrail2D>() }
    val confetti = remember { mutableStateListOf<Confetti3D>() }
    val weatherParticles = remember {
        mutableStateListOf<WeatherParticle>().apply {
            repeat(24) { add(WeatherParticle(Random.nextFloat(), Random.nextFloat(), 0.015f + Random.nextFloat() * 0.018f)) }
        }
    }

    var scoreFlashTimer by remember { mutableFloatStateOf(0f) }

    // Keep latest live inputs accessible from long-running physics/director loops and pointerInput
    val latestKeyPlays by rememberUpdatedState(keyPlays)
    val latestHomeBatting by rememberUpdatedState(homeBatting)
    val latestCommentary by rememberUpdatedState(activeCommentary)
    val latestIsCricket by rememberUpdatedState(isCricket)
    val latestAwayAbbr by rememberUpdatedState(awayAbbr)
    val latestHomeAbbr by rememberUpdatedState(homeAbbr)

    // Single stable 2D Tactical Players list so the 60 FPS physics loop and tap handler NEVER hold a stale reference!
    val players = remember(sportCategory, awayAbbr, homeAbbr) {
        mutableStateListOf<TacticalPlayer2D>().apply {
            addAll(
                buildTacticalPlayers2D(
                    category = sportCategory,
                    awayAbbr = awayAbbr,
                    homeAbbr = homeAbbr,
                    awayLineup = awayLineup,
                    homeLineup = homeLineup,
                    leaders = leaders,
                    keyPlays = keyPlays,
                    cricketPreset = cricketPreset,
                    homeBatting = homeBatting
                )
            )
        }
    }

    // Update player names, stats, roles, and target base spots IN-PLACE whenever live API data or fielding preset changes
    LaunchedEffect(awayLineup, homeLineup, leaders, keyPlays.size, homeBatting, cricketPreset, sportCategory) {
        val refreshed = buildTacticalPlayers2D(
            category = sportCategory,
            awayAbbr = awayAbbr,
            homeAbbr = homeAbbr,
            awayLineup = awayLineup,
            homeLineup = homeLineup,
            leaders = leaders,
            keyPlays = keyPlays,
            cricketPreset = cricketPreset,
            homeBatting = homeBatting
        )
        if (players.size != refreshed.size) {
            players.clear()
            players.addAll(refreshed)
        } else {
            for (i in refreshed.indices) {
                val existing = players[i]
                val next = refreshed[i]
                players[i] = next.copy(
                    x = existing.x,
                    y = existing.y
                )
            }
        }
    }

    LaunchedEffect(cricketPreset) {
        if (isCricket) {
            actionBanner = "Fielding shift → ${cricketPreset.label} positions!"
            bannerColor = Color(0xFF38BDF8)
        }
    }

    fun spawnConfetti(primary: Color, secondary: Color) {
        confetti.clear()
        val palette = listOf(Color(0xFFFFD600), primary, secondary, Color(0xFFFF3B5C), Color.White)
        repeat(36) {
            confetti.add(
                Confetti3D(
                    x = 0.5f + (Random.nextFloat() - 0.5f) * 0.35f,
                    y = 0.45f,
                    vx = (Random.nextFloat() - 0.5f) * 0.028f,
                    vy = -0.018f - Random.nextFloat() * 0.026f,
                    color = palette[it % palette.size],
                    life = 1f
                )
            )
        }
    }

    fun launchBall2D(
        fromX: Float,
        fromY: Float,
        toX: Float,
        toY: Float,
        speed: Float,
        peakAlt: Float,
        color: Color,
        recordBadge: String? = null,
        isLofted: Boolean = false,
        relayBack: Boolean = false
    ) {
        ballStartX = fromX
        ballStartY = fromY
        ballX = fromX
        ballY = fromY
        ballTargetX = toX.coerceIn(0.04f, 0.96f)
        ballTargetY = toY.coerceIn(0.04f, 0.96f)
        ballFlightProgress = 0f
        ballFlightSpeed = speed
        ballPeakAltitude = peakAlt
        ballTrailColor = color
        isRelayReturn = relayBack
        liveTrailPoints.clear()

        if (recordBadge != null) {
            shotHistory.add(
                ShotTrail2D(
                    startX = fromX,
                    startY = fromY,
                    endX = ballTargetX,
                    endY = ballTargetY,
                    color = color,
                    badge = recordBadge,
                    isLofted = isLofted
                )
            )
            while (shotHistory.size > 7) shotHistory.removeAt(0)
        }
    }

    fun triggerEventStamp(text: String, color: Color, duration: Float = 2.4f) {
        bigEventStamp = text
        bigEventColor = color
        bigEventTimer = duration
    }

    fun enactLivePlay2D(
        action: LivePlayAction,
        homeActing: Boolean,
        label: String,
        commentary: String,
        customTarget: Offset? = null
    ) {
        possessionHome = homeActing
        actionBanner = label
        activeCommentary = commentary
        shotCounter++

        if (isCricket) {
            val strikeX = 0.50f
            val strikeY = 0.59f
            bowlerRunUpTimer = 0.7f

            when (action) {
                LivePlayAction.BIG_SIX_OR_HOMERUN -> {
                    val target = if (customTarget != null) {
                        CricketShotTarget(customTarget.x, customTarget.y, "Over the Rope")
                    } else {
                        resolveCricketShotTarget(commentary, isSix = true, isFour = false, fallbackIndex = shotCounter)
                    }
                    bannerColor = Color(0xFFFFD600)
                    triggerEventStamp("MAXIMUM SIX! +6", Color(0xFFFFD600), 2.8f)
                    launchBall2D(
                        fromX = strikeX, fromY = strikeY,
                        toX = target.endX, toY = target.endY,
                        speed = 0.022f, peakAlt = 1.0f,
                        color = Color(0xFFFFD600),
                        recordBadge = "6", isLofted = true
                    )
                    actionBanner = "SIX! Over ${target.zoneName}!"
                    spawnConfetti(homeJersey, awayJersey)
                }

                LivePlayAction.BOUNDARY_FOUR -> {
                    val target = if (customTarget != null) {
                        CricketShotTarget(customTarget.x, customTarget.y, "Boundary")
                    } else {
                        resolveCricketShotTarget(commentary, isSix = false, isFour = true, fallbackIndex = shotCounter)
                    }
                    bannerColor = Color(0xFF00E676)
                    triggerEventStamp("CRACKING FOUR! +4", Color(0xFF00E676), 2.4f)
                    launchBall2D(
                        fromX = strikeX, fromY = strikeY,
                        toX = target.endX, toY = target.endY,
                        speed = 0.030f, peakAlt = 0.22f,
                        color = Color(0xFF00E676),
                        recordBadge = "4", isLofted = false
                    )
                    actionBanner = "FOUR! Pierces ${target.zoneName}!"
                    spawnConfetti(Color(0xFF00E676), homeJersey)
                }

                LivePlayAction.WICKET_OR_SAVE -> {
                    bannerColor = Color(0xFFFF3B5C)
                    wicketsBrokenTimer = 2.6f
                    triggerEventStamp("WICKET! OUT!", Color(0xFFFF3B5C), 2.6f)
                    val isCatch = commentary.contains("caught", ignoreCase = true)
                    val endX = if (isCatch) 0.34f else 0.50f
                    val endY = if (isCatch) 0.44f else 0.625f
                    launchBall2D(
                        fromX = 0.50f, fromY = 0.36f,
                        toX = endX, toY = endY,
                        speed = 0.036f, peakAlt = if (isCatch) 0.55f else 0.08f,
                        color = Color(0xFFFF3B5C),
                        recordBadge = "W", isLofted = isCatch
                    )
                }

                else -> {
                    // 1 or 2 runs — batters sprint between wickets & fielder relays throw back!
                    val target = if (customTarget != null) {
                        CricketShotTarget(customTarget.x, customTarget.y, "Infield Gap")
                    } else {
                        resolveCricketShotTarget(commentary, isSix = false, isFour = false, fallbackIndex = shotCounter)
                    }
                    battersRunningTimer = 2.2f
                    bannerColor = Color(0xFF38BDF8)
                    triggerEventStamp("QUICK RUNS • CROSSING!", Color(0xFF38BDF8), 1.6f)
                    launchBall2D(
                        fromX = strikeX, fromY = strikeY,
                        toX = target.endX, toY = target.endY,
                        speed = 0.028f, peakAlt = 0.14f,
                        color = Color(0xFF38BDF8),
                        recordBadge = "1", isLofted = false, relayBack = true
                    )
                    actionBanner = "Pushed to ${target.zoneName} • Batters running!"
                }
            }
            return
        }

        // Non-cricket sports (Soccer / Basketball / Baseball / NFL / Hockey)
        when (action) {
            LivePlayAction.GOAL_OR_SCORE, LivePlayAction.THREE_POINT_OR_DUNK, LivePlayAction.BIG_SIX_OR_HOMERUN -> {
                val goalX = if (homeActing) 0.08f else 0.92f
                val goalY = 0.50f + (Random.nextFloat() - 0.5f) * 0.14f
                val stamp = when (sportCategory) {
                    SportCategory.BASKETBALL -> "SWISH! +3 PTS"
                    SportCategory.BASEBALL -> "HOME RUN!"
                    SportCategory.AMERICAN_FOOTBALL -> "TOUCHDOWN!"
                    else -> "GOAL!"
                }
                bannerColor = Color(0xFF00E676)
                triggerEventStamp(stamp, Color(0xFF00E676), 2.6f)
                launchBall2D(
                    fromX = ballX, fromY = ballY,
                    toX = customTarget?.x ?: goalX,
                    toY = customTarget?.y ?: goalY,
                    speed = 0.028f,
                    peakAlt = if (sportCategory == SportCategory.BASKETBALL || sportCategory == SportCategory.BASEBALL) 0.85f else 0.25f,
                    color = Color(0xFF00E676),
                    recordBadge = "★",
                    isLofted = sportCategory == SportCategory.BASKETBALL || sportCategory == SportCategory.BASEBALL
                )
                spawnConfetti(homeJersey, awayJersey)
            }

            LivePlayAction.WICKET_OR_SAVE -> {
                val saveX = if (homeActing) 0.10f else 0.90f
                bannerColor = Color(0xFFFF3B5C)
                triggerEventStamp("BIG SAVE / STOP!", Color(0xFFFF3B5C), 2.0f)
                launchBall2D(ballX, ballY, saveX, 0.48f, 0.036f, 0.2f, Color(0xFFFF3B5C))
            }

            else -> {
                val tx = customTarget?.x ?: if (homeActing) (0.20f + Random.nextFloat() * 0.35f) else (0.45f + Random.nextFloat() * 0.35f)
                val ty = customTarget?.y ?: (0.18f + Random.nextFloat() * 0.64f)
                bannerColor = Color(0xFF38BDF8)
                launchBall2D(ballX, ballY, tx, ty, 0.030f, 0.18f, Color(0xFF38BDF8))
            }
        }
    }

    // 1. Live Score Change Detector (parses cricket runs/wickets/overs & non-cricket point deltas accurately)
    LaunchedEffect(awayScoreText, homeScoreText, latestPlayText) {
        val awayUpdate = detectScoreUpdateAction(prevAwayScore, awayScoreText, awayAbbr, sportCategory)
        val homeUpdate = detectScoreUpdateAction(prevHomeScore, homeScoreText, homeAbbr, sportCategory)

        val chosen = when {
            homeUpdate != null -> true to homeUpdate
            awayUpdate != null -> false to awayUpdate
            else -> null
        }

        if (chosen != null) {
            val (homeScored, event) = chosen
            if (isCricket) {
                homeBatting = homeScored
            }
            scoreFlashTimer = 1.6f
            val teamTag = if (homeScored) homeAbbr else awayAbbr
            val commentaryLine = latestPlayText?.takeIf { it.isNotBlank() }
                ?: latestKeyPlays.firstOrNull()?.text
                ?: "$teamTag live score updated to ${if (homeScored) homeScoreText else awayScoreText}"
            enactLivePlay2D(
                action = event.action,
                homeActing = homeScored,
                label = event.label,
                commentary = commentaryLine
            )
            triggerEventStamp(
                text = event.stamp,
                color = when (event.action) {
                    LivePlayAction.BIG_SIX_OR_HOMERUN -> Color(0xFFFFD600)
                    LivePlayAction.WICKET_OR_SAVE -> Color(0xFFFF3B5C)
                    LivePlayAction.BOUNDARY_FOUR, LivePlayAction.GOAL_OR_SCORE, LivePlayAction.THREE_POINT_OR_DUNK -> Color(0xFF00E676)
                    else -> Color(0xFF38BDF8)
                },
                duration = 2.6f
            )
        }
        prevAwayScore = awayScoreText
        prevHomeScore = homeScoreText
    }

    // 2. Real Play-by-Play Enactment Detector
    LaunchedEffect(keyPlays.firstOrNull()?.id) {
        val newest = keyPlays.firstOrNull() ?: return@LaunchedEffect
        if (newest.id != lastEnactedPlayId) {
            lastEnactedPlayId = newest.id
            activePlayIndex = 0
            val action = classifyPlayAction(newest, sportCategory)
            val homeActing = newest.text.contains(homeAbbr, ignoreCase = true) ||
                !newest.text.contains(awayAbbr, ignoreCase = true)
            if (isCricket && action != LivePlayAction.WICKET_OR_SAVE) {
                homeBatting = homeActing
            }
            val prefix = listOf(newest.periodLabel, newest.clock).filter { it.isNotBlank() }.joinToString(" ")
            enactLivePlay2D(
                action = action,
                homeActing = homeActing,
                label = if (prefix.isNotBlank()) "LIVE • $prefix" else "LIVE PLAY",
                commentary = newest.text
            )
        }
    }

    // 3. Autonomous Live Flow Director (reads latestKeyPlays/latestHomeBatting so polled updates flow in live)
    LaunchedEffect(matchState, sportCategory) {
        while (true) {
            delay(if (matchState == MatchState.LIVE) 4600L else 6200L)
            if (bigEventTimer <= 0f) {
                val playsSnapshot = latestKeyPlays
                if (playsSnapshot.isNotEmpty()) {
                    val window = playsSnapshot.take(8)
                    val nextIdx = (activePlayIndex + 1) % window.size
                    activePlayIndex = nextIdx
                    val play = window[nextIdx]
                    val homeAct = play.text.contains(latestHomeAbbr, ignoreCase = true) ||
                        (!play.text.contains(latestAwayAbbr, ignoreCase = true) && nextIdx % 2 == 0)
                    enactLivePlay2D(
                        action = classifyPlayAction(play, sportCategory),
                        homeActing = homeAct,
                        label = "LIVE PLAY • ${play.periodLabel} ${play.clock}".trim(),
                        commentary = play.text
                    )
                } else if (latestIsCricket) {
                    val cycle = listOf(
                        LivePlayAction.OPEN_PLAY_RALLY,
                        LivePlayAction.BOUNDARY_FOUR,
                        LivePlayAction.OPEN_PLAY_RALLY,
                        LivePlayAction.BIG_SIX_OR_HOMERUN
                    )[shotCounter % 4]
                    enactLivePlay2D(
                        action = cycle,
                        homeActing = latestHomeBatting,
                        label = "LIVE DELIVERY • ${if (latestHomeBatting) latestHomeAbbr else latestAwayAbbr} BATTING",
                        commentary = latestCommentary
                    )
                } else {
                    possessionHome = !possessionHome
                    enactLivePlay2D(
                        action = LivePlayAction.OPEN_PLAY_RALLY,
                        homeActing = possessionHome,
                        label = "POSSESSION • ${if (possessionHome) latestHomeAbbr else latestAwayAbbr}",
                        commentary = latestCommentary
                    )
                }
            }
        }
    }

    // 4. 60 FPS 2D Tactical Physics & Full-Squad Movement Loop
    var activeChaserId by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(16L)
            clockTick += 0.06f
            if (bigEventTimer > 0f) {
                bigEventTimer = (bigEventTimer - 0.016f).coerceAtLeast(0f)
                if (bigEventTimer <= 0f) bigEventStamp = null
            }
            if (scoreFlashTimer > 0f) scoreFlashTimer = (scoreFlashTimer - 0.016f).coerceAtLeast(0f)
            if (wicketsBrokenTimer > 0f) wicketsBrokenTimer = (wicketsBrokenTimer - 0.016f).coerceAtLeast(0f)
            if (battersRunningTimer > 0f) battersRunningTimer = (battersRunningTimer - 0.016f).coerceAtLeast(0f)
            if (bowlerRunUpTimer > 0f) bowlerRunUpTimer = (bowlerRunUpTimer - 0.016f).coerceAtLeast(0f)

            // Update ball trajectory along smooth arc
            if (ballFlightProgress < 1f) {
                ballFlightProgress = (ballFlightProgress + ballFlightSpeed).coerceAtMost(1f)
                val t = ballFlightProgress
                val eased = 1f - (1f - t) * (1f - t)
                ballX = ballStartX + (ballTargetX - ballStartX) * eased
                ballY = ballStartY + (ballTargetY - ballStartY) * eased
                ballAltitude = (sin(t * Math.PI).toFloat() * ballPeakAltitude).coerceAtLeast(0f)
                liveTrailPoints.add(Offset(ballX, ballY))
                while (liveTrailPoints.size > 16) liveTrailPoints.removeAt(0)

                // Once ball reaches outfield on a run, relay throw back to Wicketkeeper!
                if (ballFlightProgress >= 1f && isRelayReturn && isCricket) {
                    isRelayReturn = false
                    launchBall2D(
                        fromX = ballX, fromY = ballY,
                        toX = 0.50f, toY = 0.66f,
                        speed = 0.042f, peakAlt = 0.35f,
                        color = Color(0xFF94A3B8),
                        recordBadge = null,
                        relayBack = false
                    )
                }
            } else {
                ballAltitude *= 0.85f
            }

            // Pick closest active fielder/outfielder to chase the ball
            var closestId = -1
            var closestDist = Float.MAX_VALUE
            val ballAwayFromPitch = !isCricket || hypot(ballX - 0.50f, ballY - 0.50f) > 0.14f
            if (ballAwayFromPitch) {
                for (p in players) {
                    val canChase = when (p.role) {
                        FieldPlayerRole.FIELDER, FieldPlayerRole.OUTFIELD -> true
                        else -> false
                    }
                    if (canChase) {
                        val d = hypot(p.baseX - ballTargetX, p.baseY - ballTargetY)
                        if (d < closestDist) {
                            closestDist = d
                            closestId = p.id
                        }
                    }
                }
            }
            activeChaserId = closestId

            // Update every single player's 2D tactical movement
            for (i in players.indices) {
                val p = players[i]
                var tx = p.baseX
                var ty = p.baseY

                when (p.role) {
                    FieldPlayerRole.BOWLER -> {
                        if (bowlerRunUpTimer > 0f) {
                            // Bowler sprints from bowling mark down to popping crease
                            val runPhase = 1f - (bowlerRunUpTimer / 0.7f).coerceIn(0f, 1f)
                            tx = 0.50f
                            ty = 0.28f + runPhase * 0.11f
                        } else {
                            tx = p.baseX + sin(clockTick * 0.8f) * 0.008f
                            ty = p.baseY + cos(clockTick * 0.8f) * 0.012f
                        }
                    }

                    FieldPlayerRole.WICKETKEEPER -> {
                        tx = (0.50f + (ballX - 0.50f) * 0.12f).coerceIn(0.45f, 0.55f)
                        ty = p.baseY + sin(clockTick * 1.1f) * 0.006f
                    }

                    FieldPlayerRole.BATTER_STRIKER -> {
                        if (battersRunningTimer > 0f) {
                            // Striker sprints down the 22-yard pitch to bowler's crease and back!
                            val stride = abs(sin(battersRunningTimer * 3.1f))
                            tx = 0.47f
                            ty = 0.595f - stride * 0.18f
                        } else {
                            tx = p.baseX + sin(clockTick * 1.4f) * 0.006f
                            ty = p.baseY
                        }
                    }

                    FieldPlayerRole.BATTER_NON_STRIKER -> {
                        if (battersRunningTimer > 0f) {
                            val stride = abs(sin(battersRunningTimer * 3.1f))
                            tx = 0.53f
                            ty = 0.415f + stride * 0.18f
                        } else {
                            tx = p.baseX
                            ty = p.baseY + if (bowlerRunUpTimer > 0f) 0.025f else 0f
                        }
                    }

                    FieldPlayerRole.FIELDER -> {
                        if (p.id == activeChaserId && ballFlightProgress < 0.98f) {
                            // Nearest fielder sprints hard to intercept ball!
                            tx = ballTargetX.coerceIn(0.08f, 0.92f)
                            ty = ballTargetY.coerceIn(0.08f, 0.92f)
                        } else if (bowlerRunUpTimer > 0f) {
                            // All fielders walk in 2 steps toward the pitch as bowler runs in!
                            tx = p.baseX + (0.50f - p.baseX) * 0.06f
                            ty = p.baseY + (0.50f - p.baseY) * 0.06f
                        } else {
                            // Subtle alert breathing/shifting around assigned fielding spot
                            tx = p.baseX + sin(clockTick * 0.9f + p.phase) * 0.012f
                            ty = p.baseY + cos(clockTick * 0.8f + p.phase) * 0.012f
                        }
                    }

                    FieldPlayerRole.GOALKEEPER -> {
                        tx = p.baseX
                        ty = (0.50f + (ballY - 0.50f) * 0.25f).coerceIn(0.38f, 0.62f)
                    }

                    FieldPlayerRole.OUTFIELD -> {
                        if (p.id == activeChaserId) {
                            tx = ballX
                            ty = ballY
                        } else {
                            val shiftX = if (possessionHome) -0.07f else 0.07f
                            val pullTowardBallX = (ballX - p.baseX) * 0.14f
                            val pullTowardBallY = (ballY - p.baseY) * 0.12f
                            tx = (p.baseX + shiftX + pullTowardBallX + sin(clockTick * 0.8f + p.phase) * 0.02f).coerceIn(0.08f, 0.92f)
                            ty = (p.baseY + pullTowardBallY + cos(clockTick * 0.7f + p.phase) * 0.02f).coerceIn(0.08f, 0.92f)
                        }
                    }
                }

                val lerp = if (p.id == activeChaserId || battersRunningTimer > 0f) 0.12f else 0.055f
                players[i] = p.copy(
                    x = p.x + (tx - p.x) * lerp,
                    y = p.y + (ty - p.y) * lerp
                )
            }

            // Confetti & Weather particles
            for (i in confetti.indices.reversed()) {
                val c = confetti[i]
                c.x += c.vx; c.y += c.vy; c.vy += 0.0012f; c.life -= 0.014f
                if (c.life <= 0f) confetti.removeAt(i)
            }
            for (i in weatherParticles.indices) {
                val wp = weatherParticles[i]
                wp.y += wp.speed
                if (wp.y > 1f) { wp.y = 0f; wp.x = Random.nextFloat() }
            }
        }
    }

    val selectedPlayer = players.firstOrNull { it.id == selectedPlayerId }
    val isRaining = venueWeather?.weatherCode in 51..67 || venueWeather?.weatherCode in 80..82 || venueWeather?.weatherCode in 95..99

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live 2D Tactical Score & Status Strip (displays live scoreboard directly inside the 2D field widget)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_2d_scoreboard"),
            shape = RoundedCornerShape(16.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(
                width = if (scoreFlashTimer > 0f) 1.5.dp else 1.dp,
                color = if (scoreFlashTimer > 0f) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "2D LIVE FIELD • ${statusClock.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

                    Spacer(modifier = Modifier.width(6.dp))

                    // Toggle showing player names vs short position tags directly on field
                    Surface(
                        modifier = Modifier
                            .testTag("toggle_field_names")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFullNames = !showFullNames },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showFullNames) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardElevated,
                        border = BorderStroke(1.dp, if (showFullNames) MaterialTheme.colorScheme.primary else pulseColors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "Toggle player names on field",
                                modifier = Modifier.size(13.dp),
                                tint = if (showFullNames) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (showFullNames) "Names" else "Spots",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (showFullNames) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Inline live score ticker synced to real polling updates
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(pulseColors.cardElevated.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$awayAbbr  $awayScoreText",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (!possessionHome) awayJersey else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (scoreFlashTimer > 0f) "UPDATED!" else if (matchState == MatchState.LIVE) "LIVE" else matchState.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        ),
                        color = if (scoreFlashTimer > 0f || matchState == MatchState.LIVE) pulseColors.liveBadge else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$homeScoreText  $homeAbbr",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (possessionHome) homeJersey else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Cricket Fielding Preset Strip (Powerplay / Attacking / Death Overs)
        if (isCricket) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CricketFieldPreset.entries.forEach { preset ->
                    val active = cricketPreset == preset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("field_preset_${preset.name.lowercase()}")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { cricketPreset = preset },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else pulseColors.cardSurface,
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder)
                    ) {
                        Text(
                            text = preset.label,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        // Interactive 2D Top-Down Tactical Field Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isCricket) Modifier.aspectRatio(1.06f) else Modifier.height(296.dp))
                .testTag("minion_3d_canvas"),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = if (bigEventTimer > 0f) 2.dp else 1.dp,
                color = if (bigEventTimer > 0f) bigEventColor else pulseColors.cardBorder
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
                                val normX = (tapOffset.x / w).coerceIn(0f, 1f)
                                val normY = (tapOffset.y / h).coerceIn(0f, 1f)

                                // 1. Check if user touched a player spot!
                                val hit = findTouchedPlayer2D(normX, normY, players, maxRadius = 0.085f)
                                if (hit != null) {
                                    selectedPlayerId = hit.id
                                    actionBanner = "${hit.playerName} • ${hit.positionLabel}"
                                    bannerColor = Color(0xFFFFD600)
                                } else {
                                    selectedPlayerId = null
                                    // 2. Empty grass tap -> Interactive 4 / 6 / Run / Pass directly to tapped spot!
                                    if (latestIsCricket) {
                                        val distFromCenter = hypot(normX - 0.50f, normY - 0.50f)
                                        val tapAction = when {
                                            distFromCenter >= 0.415f -> LivePlayAction.BIG_SIX_OR_HOMERUN
                                            distFromCenter >= 0.31f -> LivePlayAction.BOUNDARY_FOUR
                                            else -> LivePlayAction.OPEN_PLAY_RALLY
                                        }
                                        enactLivePlay2D(
                                            action = tapAction,
                                            homeActing = latestHomeBatting,
                                            label = "Interactive Shot!",
                                            commentary = latestCommentary,
                                            customTarget = Offset(normX, normY)
                                        )
                                    } else {
                                        enactLivePlay2D(
                                            action = LivePlayAction.OPEN_PLAY_RALLY,
                                            homeActing = possessionHome,
                                            label = "2D Pass to Tapped Spot!",
                                            commentary = latestCommentary,
                                            customTarget = Offset(normX, normY)
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    // 1. Sport-specific 2D Tactical Field
                    drawTactical2DField(
                        category = sportCategory,
                        awayColor = awayJersey,
                        homeColor = homeJersey,
                        wicketsBroken = wicketsBrokenTimer > 0f
                    )

                    // 2. Wagon-Wheel Shot History & Live Ball Trail
                    val livePointsPx = liveTrailPoints.map { Offset(it.x * size.width, it.y * size.height) }
                    drawShotTrails2D(
                        trails = shotHistory,
                        liveTrailPoints = livePointsPx,
                        activeColor = ballTrailColor
                    )

                    // 3. Draw Every Player on the 2D Field
                    players.forEach { p ->
                        drawTacticalPlayer2D(
                            player = p,
                            teamColor = if (p.isHome) homeJersey else awayJersey,
                            isSelected = p.id == selectedPlayerId,
                            isChasingBall = p.id == activeChaserId && ballFlightProgress < 0.96f,
                            showFullNames = showFullNames,
                            pulsePhase = clockTick
                        )
                    }

                    // 4. Draw 2D Ball (with altitude lift & shadow separation for SIXES!)
                    drawTacticalBall2D(
                        normX = ballX,
                        normY = ballY,
                        altitude = ballAltitude,
                        category = sportCategory
                    )

                    // 5. Rain overlay if venue is raining
                    if (isRaining) {
                        weatherParticles.forEach { wp ->
                            drawLine(
                                color = Color(0x6693C5FD),
                                start = Offset(wp.x * size.width, wp.y * size.height),
                                end = Offset(wp.x * size.width - 4f, wp.y * size.height + 12f),
                                strokeWidth = 1.6f
                            )
                        }
                    }

                    // 6. Confetti on SIX / FOUR / GOAL
                    confetti.forEach { c ->
                        drawCircle(
                            color = c.color.copy(alpha = c.life.coerceIn(0f, 1f)),
                            radius = 5f,
                            center = Offset(c.x * size.width, c.y * size.height)
                        )
                    }
                }

                // Top Floating Action Pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 12.dp, end = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xD90B0E14),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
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

                // Giant Broadcast Event Stamp (SIX! +6 / FOUR! +4 / WICKET! / GOAL!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = bigEventStamp != null,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xE60B0E14),
                        border = BorderStroke(2.dp, bigEventColor)
                    ) {
                        Text(
                            text = bigEventStamp.orEmpty(),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ScoreMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = bigEventColor
                        )
                    }
                }

                // Bottom Team Color Legend Chips
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TeamKitChip(
                        abbr = if (isCricket) "$awayAbbr ${if (!homeBatting) "• BAT" else "• FLD"}" else awayAbbr,
                        color = awayJersey,
                        hasBall = !possessionHome
                    )
                    TeamKitChip(
                        abbr = if (isCricket) "$homeAbbr ${if (homeBatting) "• BAT" else "• FLD"}" else homeAbbr,
                        color = homeJersey,
                        hasBall = possessionHome
                    )
                }
            }
        }

        // Touched Player Spot Inspector Card (reveals exact name, fielding position, movement & bio link!)
        AnimatedVisibility(visible = selectedPlayer != null) {
            selectedPlayer?.let { p ->
                val teamAbbr = if (p.isHome) homeAbbr else awayAbbr
                val teamColor = if (p.isHome) homeJersey else awayJersey
                val liveActivity = when {
                    p.id == activeChaserId && ballFlightProgress < 0.96f -> "Sprinting to intercept ball"
                    p.role == FieldPlayerRole.BATTER_STRIKER && battersRunningTimer > 0f -> "Running between wickets!"
                    p.role == FieldPlayerRole.BATTER_STRIKER -> "On strike at batting crease"
                    p.role == FieldPlayerRole.BATTER_NON_STRIKER -> "Backing up at non-striker end"
                    p.role == FieldPlayerRole.BOWLER -> "Bowling attack • Run-up active"
                    p.role == FieldPlayerRole.WICKETKEEPER -> "Keeping behind the stumps"
                    else -> "Holding ${p.positionLabel} spot"
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_player_spot_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = pulseColors.cardElevated,
                    border = BorderStroke(1.5.dp, Color(0xFFFFD600))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(teamColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonPinCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = p.playerName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = teamColor.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "$teamAbbr • #${p.jerseyNumber}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ScoreMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = "${p.positionLabel} • $liveActivity",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!p.statLine.isNullOrBlank()) {
                                Text(
                                    text = p.statLine,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        if (p.isRealName && onInspectPlayer != null) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onInspectPlayer(p.playerName) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Bio",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open player profile",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { selectedPlayerId = null },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close player spot tooltip",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Interactive Real Match Key-Play Chips (tap any real ball/event to replay in 2D!)
        if (keyPlays.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(keyPlays.take(8), key = { idx, p -> "play2d_${p.id}_$idx" }) { idx, play ->
                    val selected = activePlayIndex == idx
                    Surface(
                        modifier = Modifier
                            .testTag("minion_play_chip_$idx")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                activePlayIndex = idx
                                val action = classifyPlayAction(play, sportCategory)
                                val homeAct = play.text.contains(homeAbbr, ignoreCase = true) ||
                                    (!play.text.contains(awayAbbr, ignoreCase = true) && idx % 2 == 0)
                                enactLivePlay2D(
                                    action = action,
                                    homeActing = homeAct,
                                    label = "2D REPLAY • ${play.periodLabel} ${play.clock}".trim(),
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
                                contentDescription = "Replay play in 2D",
                                modifier = Modifier.size(14.dp),
                                tint = if (play.isScoringPlay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = listOf(play.periodLabel, play.clock).filter { it.isNotBlank() }.joinToString(" ")
                                    .ifBlank { "Ball #${idx + 1}" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Interactive 2D Gameplay Action Buttons
        if (isCricket) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CricketActionChipButton(
                    label = "4 FOUR",
                    accent = Color(0xFF00E676),
                    testTag = "cricket_2d_four",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        enactLivePlay2D(
                            action = LivePlayAction.BOUNDARY_FOUR,
                            homeActing = homeBatting,
                            label = "CRACKING FOUR!",
                            commentary = "Driven cleanly through the covers for FOUR!"
                        )
                    }
                )
                CricketActionChipButton(
                    label = "6 SIX",
                    accent = Color(0xFFFFD600),
                    testTag = "cricket_2d_six",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        enactLivePlay2D(
                            action = LivePlayAction.BIG_SIX_OR_HOMERUN,
                            homeActing = homeBatting,
                            label = "MASSIVE SIX!",
                            commentary = "Launched high over deep mid-wicket for SIX!"
                        )
                    }
                )
                CricketActionChipButton(
                    label = "WICKET",
                    accent = Color(0xFFFF3B5C),
                    testTag = "cricket_2d_wicket",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        enactLivePlay2D(
                            action = LivePlayAction.WICKET_OR_SAVE,
                            homeActing = !homeBatting,
                            label = "WICKET! BOWLED!",
                            commentary = "Timber! Clean bowled through the gate!"
                        )
                    }
                )
                CricketActionChipButton(
                    label = "RUN 1-2",
                    accent = Color(0xFF38BDF8),
                    testTag = "cricket_2d_run",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        enactLivePlay2D(
                            action = LivePlayAction.OPEN_PLAY_RALLY,
                            homeActing = homeBatting,
                            label = "QUICK RUNS!",
                            commentary = "Worked into the gap, batters sprinting across!"
                        )
                    }
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val action = when (sportCategory) {
                            SportCategory.BASEBALL -> LivePlayAction.BIG_SIX_OR_HOMERUN
                            SportCategory.BASKETBALL -> LivePlayAction.THREE_POINT_OR_DUNK
                            else -> LivePlayAction.GOAL_OR_SCORE
                        }
                        enactLivePlay2D(
                            action = action,
                            homeActing = possessionHome,
                            label = "2D Attack Shot!",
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
                    Icon(
                        imageVector = if (isBatSport) Icons.Rounded.SportsCricket else Icons.Rounded.SportsSoccer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBatSport) "Power Hit" else "Shoot / Pass", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = {
                        if (keyPlays.isNotEmpty()) {
                            val nextIdx = (activePlayIndex + 1) % keyPlays.take(8).size
                            activePlayIndex = nextIdx
                            val play = keyPlays[nextIdx]
                            enactLivePlay2D(
                                action = classifyPlayAction(play, sportCategory),
                                homeActing = nextIdx % 2 == 0,
                                label = "2D PLAY • ${play.periodLabel} ${play.clock}".trim(),
                                commentary = play.text
                            )
                        } else {
                            possessionHome = !possessionHome
                            enactLivePlay2D(
                                action = LivePlayAction.OPEN_PLAY_RALLY,
                                homeActing = possessionHome,
                                label = "Switch Possession • ${if (possessionHome) homeAbbr else awayAbbr}",
                                commentary = activeCommentary
                            )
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
                    Text(if (keyPlays.isNotEmpty()) "Next Play" else "Switch Ball", style = MaterialTheme.typography.labelLarge)
                }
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
                        enactLivePlay2D(LivePlayAction.GOAL_OR_SCORE, homeActing = false, label = "$awayAbbr SCORES!", commentary = "$awayAbbr takes the point on the 2D field!")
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
                        enactLivePlay2D(LivePlayAction.GOAL_OR_SCORE, homeActing = true, label = "$homeAbbr SCORES!", commentary = "$homeAbbr scores on the 2D field!")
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
private fun CricketActionChipButton(
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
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
        color = Color(0xCC0B0E14),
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
                text = abbr,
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
