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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.ads.AdsterraInlineBannerCard
import com.example.data.model.GameHighScores
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.ui.components.DayNightToggleButton
import com.example.ui.components.Minion3DArena
import com.example.ui.screens.games.BlackjackBoard
import com.example.ui.screens.games.ChessBoard
import com.example.ui.screens.games.ConnectFourBoard
import com.example.ui.screens.games.FreeCellBoard
import com.example.ui.screens.games.Game2048Board
import com.example.ui.screens.games.MemoryMatchBoard
import com.example.ui.screens.games.MinesweeperBoard
import com.example.ui.screens.games.SlidingPuzzleBoard
import com.example.ui.screens.games.SnakeBoard
import com.example.ui.screens.games.SolitaireBoard
import com.example.ui.screens.games.SpiderSolitaireBoard
import com.example.ui.screens.games.SudokuBoard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

private enum class ArcadeFilter(val label: String) {
    ALL("All Games"),
    CARD_GAMES("Card Games"),
    CLASSICS_2D("2D Puzzles"),
    SPORTS_3D("Sports & Live")
}

private enum class ArcadeGameId(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val filterGroup: ArcadeFilter
) {
    MINION_3D("2D Field", "Live Tactical", Icons.Rounded.AutoAwesome, "game_tab_minion3d", ArcadeFilter.SPORTS_3D),
    BLACKJACK("Blackjack", "21 Casino", Icons.Rounded.Casino, "game_tab_blackjack", ArcadeFilter.CARD_GAMES),
    FREECELL("FreeCell", "52-Card Pro", Icons.Rounded.Style, "game_tab_freecell", ArcadeFilter.CARD_GAMES),
    SPIDER("Spider", "1 & 2 Suits", Icons.Rounded.Style, "game_tab_spider", ArcadeFilter.CARD_GAMES),
    SOLITAIRE("Solitaire", "Klondike", Icons.Rounded.Style, "game_tab_solitaire", ArcadeFilter.CARD_GAMES),
    CHESS("Chess", "vs AI & 2P", Icons.Rounded.Casino, "game_tab_chess", ArcadeFilter.CLASSICS_2D),
    GAME_2048("2048", "Merge Tiles", Icons.Rounded.Grid4x4, "game_tab_2048", ArcadeFilter.CLASSICS_2D),
    SUDOKU("Sudoku", "9×9 Logic", Icons.Rounded.GridOn, "game_tab_sudoku", ArcadeFilter.CLASSICS_2D),
    PUZZLE("Puzzle", "3×3 & 4×4", Icons.Rounded.Extension, "game_tab_puzzle", ArcadeFilter.CLASSICS_2D),
    MINESWEEPER("Mines", "8×8 & 9×9", Icons.Rounded.LocalFireDepartment, "game_tab_minesweeper", ArcadeFilter.CLASSICS_2D),
    CONNECT_FOUR("Connect 4", "vs AI & 2P", Icons.Rounded.ViewColumn, "game_tab_connect4", ArcadeFilter.CLASSICS_2D),
    SNAKE("Snake", "Retro 2D", Icons.Rounded.Timeline, "game_tab_snake", ArcadeFilter.CLASSICS_2D),
    MEMORY("Memory", "Sports Pairs", Icons.Rounded.Memory, "game_tab_memory", ArcadeFilter.CARD_GAMES),
    CRICKET("Cricket", "Super Over", Icons.Rounded.SportsCricket, "game_tab_cricket", ArcadeFilter.SPORTS_3D),
    PENALTIES("Penalties", "5-Kick Duel", Icons.Rounded.SportsSoccer, "game_tab_penalty", ArcadeFilter.SPORTS_3D),
    BASKETBALL("3-Pt Swish", "30s Contest", Icons.Rounded.SportsBasketball, "game_tab_basketball", ArcadeFilter.SPORTS_3D)
}

@Composable
fun GamesScreen(
    highScores: GameHighScores,
    liveEvents: List<SportEvent>,
    isDarkTheme: Boolean,
    onToggleDayNight: () -> Unit,
    onRecordCricket: (Int) -> Unit,
    onRecordPenalty: (Int) -> Unit,
    onRecordBasketball: (Int) -> Unit,
    onRecord2048: (Int) -> Unit,
    onRecordPuzzleMoves: (Int) -> Unit,
    onRecordSudokuWin: () -> Unit,
    onRecordChessWin: () -> Unit,
    onRecordSolitaireWin: () -> Unit,
    onRecordBlackjackWin: () -> Unit = {},
    onRecordFreeCellWin: () -> Unit = {},
    onRecordSpiderWin: () -> Unit = {},
    onRecordMinesweeperWin: () -> Unit = {},
    onRecordConnectFourWin: () -> Unit = {},
    onRecordSnakeScore: (Int) -> Unit = {},
    onRecordMemoryMoves: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var selectedFilter by rememberSaveable { mutableStateOf(ArcadeFilter.ALL) }
    var selectedGameId by rememberSaveable { mutableStateOf(ArcadeGameId.MINION_3D) }
    var syncedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var arcadeAwayScore by rememberSaveable { mutableIntStateOf(0) }
    var arcadeHomeScore by rememberSaveable { mutableIntStateOf(0) }

    val visibleGames = remember(selectedFilter) {
        when (selectedFilter) {
            ArcadeFilter.ALL -> ArcadeGameId.entries
            else -> ArcadeGameId.entries.filter { it.filterGroup == selectedFilter }
        }
    }

    val activeGame = if (selectedGameId in visibleGames) selectedGameId else visibleGames.first()

    val syncedEvent = remember(liveEvents, syncedEventId) {
        liveEvents.firstOrNull { it.id == syncedEventId }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("games_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            text = "SPORTS & 2D ARCADE",
                            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.1.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "MINES • CONNECT 4 • SNAKE • MEMORY • CHESS • 2048 • CARDS",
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

        // Category Filter Pills
        item(key = "arcade_filter_row") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ArcadeFilter.entries, key = { it.name }) { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedFilter = filter
                            val nextList = when (filter) {
                                ArcadeFilter.ALL -> ArcadeGameId.entries
                                else -> ArcadeGameId.entries.filter { it.filterGroup == filter }
                            }
                            if (selectedGameId !in nextList) {
                                selectedGameId = nextList.first()
                            }
                        },
                        modifier = Modifier.testTag("arcade_filter_${filter.name.lowercase()}"),
                        leadingIcon = if (filter == ArcadeFilter.ALL) {
                            { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else if (filter == ArcadeFilter.CARD_GAMES) {
                            { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else {
                            null
                        },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pulseColors.cardSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // Game Switcher Cards
        item(key = "game_selector") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleGames, key = { it.name }) { game ->
                    val selected = activeGame == game
                    Surface(
                        modifier = Modifier
                            .testTag(game.testTag)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedGameId = game },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = game.icon,
                                contentDescription = game.title,
                                modifier = Modifier.size(21.dp),
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = game.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Active Playable Game
        item(key = "active_game_${activeGame.name}") {
            when (activeGame) {
                ArcadeGameId.MINION_3D -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            awayAbbr = syncedEvent?.awayTeam?.abbreviation ?: "AUS",
                            homeAbbr = syncedEvent?.homeTeam?.abbreviation ?: "IND",
                            awayScoreText = syncedEvent?.awayTeam?.score ?: arcadeAwayScore.toString(),
                            homeScoreText = syncedEvent?.homeTeam?.score ?: arcadeHomeScore.toString(),
                            sportCategory = syncedEvent?.league?.category ?: SportCategory.CRICKET,
                            venueWeather = null,
                            matchState = syncedEvent?.state ?: MatchState.LIVE,
                            statusClock = syncedEvent?.statusShortDetail ?: "LIVE 2D FIELD",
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
                ArcadeGameId.BLACKJACK -> BlackjackBoard(
                    blackjackWins = highScores.blackjackWins,
                    onWin = onRecordBlackjackWin
                )
                ArcadeGameId.FREECELL -> FreeCellBoard(
                    freeCellWins = highScores.freeCellWins,
                    onWin = onRecordFreeCellWin
                )
                ArcadeGameId.SPIDER -> SpiderSolitaireBoard(
                    spiderWins = highScores.spiderWins,
                    onWin = onRecordSpiderWin
                )
                ArcadeGameId.CHESS -> ChessBoard(
                    chessWins = highScores.chessWins,
                    onWin = onRecordChessWin
                )
                ArcadeGameId.GAME_2048 -> Game2048Board(
                    bestScore = highScores.best2048Score,
                    onNewHighScore = onRecord2048
                )
                ArcadeGameId.SUDOKU -> SudokuBoard(
                    totalWins = highScores.sudokuWins,
                    onSolved = onRecordSudokuWin
                )
                ArcadeGameId.PUZZLE -> SlidingPuzzleBoard(
                    bestMoves = highScores.bestPuzzleMoves,
                    onSolved = onRecordPuzzleMoves
                )
                ArcadeGameId.MINESWEEPER -> MinesweeperBoard(
                    wins = highScores.minesweeperWins,
                    onWin = onRecordMinesweeperWin
                )
                ArcadeGameId.CONNECT_FOUR -> ConnectFourBoard(
                    wins = highScores.connectFourWins,
                    onWin = onRecordConnectFourWin
                )
                ArcadeGameId.SNAKE -> SnakeBoard(
                    bestScore = highScores.snakeBestScore,
                    onNewScore = onRecordSnakeScore
                )
                ArcadeGameId.MEMORY -> MemoryMatchBoard(
                    bestMoves = highScores.memoryBestMoves,
                    onWin = onRecordMemoryMoves
                )
                ArcadeGameId.SOLITAIRE -> SolitaireBoard(
                    solitaireWins = highScores.solitaireWins,
                    onWin = onRecordSolitaireWin
                )
                ArcadeGameId.CRICKET -> CricketSuperOverGame(
                    bestRuns = highScores.cricketBestRuns,
                    onFinishOver = onRecordCricket
                )
                ArcadeGameId.PENALTIES -> PenaltyShootoutGame(
                    bestGoals = highScores.penaltyBestGoals,
                    onFinishShootout = onRecordPenalty
                )
                ArcadeGameId.BASKETBALL -> ThreePointSwishGame(
                    bestScore = highScores.basketballBestScore,
                    onFinishRound = onRecordBasketball
                )
            }
        }

        // Inline Adsterra Banner cleanly between Game Board and Arcade Records
        item(key = "games_inline_ad") {
            AdsterraInlineBannerCard(slotKey = "games_between_content")
        }

        // Arcade Records Footer
        item(key = "arcade_records") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = pulseColors.cardSurface,
                border = BorderStroke(1.dp, pulseColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "YOUR ARCADE RECORDS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RecordStat("BLACKJACK", "${highScores.blackjackWins}")
                        RecordStat("FREECELL", "${highScores.freeCellWins}")
                        RecordStat("SPIDER", "${highScores.spiderWins}")
                        RecordStat("SOLITAIRE", "${highScores.solitaireWins}")
                    }
                    HorizontalDivider(color = pulseColors.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RecordStat("2048 BEST", "${highScores.best2048Score}")
                        RecordStat("CHESS", "${highScores.chessWins}")
                        RecordStat("SUDOKU", "${highScores.sudokuWins}")
                        RecordStat("CRICKET", "${highScores.cricketBestRuns}")
                    }
                    HorizontalDivider(color = pulseColors.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RecordStat("MINES", "${highScores.minesweeperWins}")
                        RecordStat("CONNECT 4", "${highScores.connectFourWins}")
                        RecordStat("SNAKE BEST", "${highScores.snakeBestScore}")
                        RecordStat("MEMORY", if (highScores.memoryBestMoves > 0) "${highScores.memoryBestMoves}" else "-")
                    }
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
            style = MaterialTheme.typography.titleMedium.copy(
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
