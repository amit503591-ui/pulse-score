package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameHighScores
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.ui.components.DayNightToggleButton
import com.example.ui.components.Minion3DArena
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

private data class ArcadeGameOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

private val arcadeGames = listOf(
    ArcadeGameOption("3D Minion", "Live Score 3D", Icons.Rounded.AutoAwesome, "game_tab_minion3d"),
    ArcadeGameOption("Cricket", "IPL Super Over", Icons.Rounded.SportsCricket, "game_tab_cricket"),
    ArcadeGameOption("Penalties", "5-Kick Duel", Icons.Rounded.SportsSoccer, "game_tab_penalty"),
    ArcadeGameOption("3-Pt Swish", "30s Contest", Icons.Rounded.SportsBasketball, "game_tab_basketball")
)

@Composable
fun GamesScreen(
    highScores: GameHighScores,
    liveEvents: List<SportEvent>,
    isDarkTheme: Boolean,
    onToggleDayNight: () -> Unit,
    onRecordCricket: (Int) -> Unit,
    onRecordPenalty: (Int) -> Unit,
    onRecordBasketball: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var selectedGameIndex by rememberSaveable { mutableIntStateOf(0) }
    var syncedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var arcadeAwayScore by rememberSaveable { mutableIntStateOf(0) }
    var arcadeHomeScore by rememberSaveable { mutableIntStateOf(0) }

    val syncedEvent = remember(liveEvents, syncedEventId) {
        liveEvents.firstOrNull { it.id == syncedEventId }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("games_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Day/Night toggle
        item(key = "games_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Column {
                        Text(
                            text = "SPORTS ARCADE",
                            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "3D MINION LIVE ARENA & MINI-GAMES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                DayNightToggleButton(
                    isDark = isDarkTheme,
                    onToggle = onToggleDayNight
                )
            }
        }

        // Game Switcher Cards
        item(key = "game_selector") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(arcadeGames.indices.toList(), key = { "tab_$it" }) { idx ->
                    val option = arcadeGames[idx]
                    val selected = selectedGameIndex == idx
                    Surface(
                        modifier = Modifier
                            .testTag(option.testTag)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedGameIndex = idx },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.title,
                                modifier = Modifier.size(22.dp),
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Active Playable Mini-Game
        item(key = "active_game_$selectedGameIndex") {
            when (selectedGameIndex) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Optional Live Match Sync Picker for 3D Minion Gameplay
                        if (liveEvents.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item(key = "arcade_freeplay") {
                                    val active = syncedEvent == null
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { syncedEventId = null },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else pulseColors.cardSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder
                                        )
                                    ) {
                                        Text(
                                            text = "Arcade Play",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(liveEvents.take(8), key = { "sync_${it.id}" }) { ev ->
                                    val active = syncedEvent?.id == ev.id
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { syncedEventId = ev.id },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else pulseColors.cardSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder
                                        )
                                    ) {
                                        Text(
                                            text = "Sync: ${ev.awayTeam.abbreviation} vs ${ev.homeTeam.abbreviation}",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Minion3DArena(
                            awayAbbr = syncedEvent?.awayTeam?.abbreviation ?: "BLU",
                            homeAbbr = syncedEvent?.homeTeam?.abbreviation ?: "GRN",
                            awayScoreText = syncedEvent?.awayTeam?.score ?: arcadeAwayScore.toString(),
                            homeScoreText = syncedEvent?.homeTeam?.score ?: arcadeHomeScore.toString(),
                            sportCategory = syncedEvent?.league?.category ?: SportCategory.SOCCER,
                            venueWeather = null,
                            matchState = syncedEvent?.state ?: com.example.data.model.MatchState.LIVE,
                            statusClock = syncedEvent?.statusShortDetail ?: "LIVE ARCADE",
                            awayColorHex = syncedEvent?.awayTeam?.accentHex,
                            homeColorHex = syncedEvent?.homeTeam?.accentHex,
                            latestPlayText = syncedEvent?.statusDetail,
                            showArcadeScoreButtons = syncedEvent == null,
                            onInteractiveGoal = { isHome ->
                                if (isHome) arcadeHomeScore++ else arcadeAwayScore++
                            }
                        )
                    }
                }
                1 -> CricketSuperOverGame(
                    bestRuns = highScores.cricketBestRuns,
                    onFinishOver = onRecordCricket
                )
                2 -> PenaltyShootoutGame(
                    bestGoals = highScores.penaltyBestGoals,
                    onFinishShootout = onRecordPenalty
                )
                else -> ThreePointSwishGame(
                    bestScore = highScores.basketballBestScore,
                    onFinishRound = onRecordBasketball
                )
            }
        }

        // Arcade Records Footer
        item(key = "arcade_records") {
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
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RecordStat("CRICKET BEST", "${highScores.cricketBestRuns}")
                    RecordStat("PENALTIES BEST", "${highScores.penaltyBestGoals}/5")
                    RecordStat("3-PT BEST", "${highScores.basketballBestScore}")
                }
            }
        }

        item(key = "games_bottom_space") {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun RecordStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = ScoreMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
