package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Scoreboard
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.SportCategory
import com.example.data.model.SportsLeague
import com.example.data.repository.MediaRepository
import com.example.ui.components.InAppStreamPlayerDialog
import com.example.ui.components.LiveRadioAndStreamsSheet
import com.example.ui.components.RadioMiniPlayerBar
import com.example.ui.screens.FollowingScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.MajorEventDetailScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.ScoresScreen
import com.example.ui.screens.TeamProfileScreen
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseScoreTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.MatchDetailUiState
import com.example.ui.viewmodel.SportsViewModel

object PulseRoutes {
    const val SCORES = "scores"
    const val NEWS = "news"
    const val PLAYERS = "players"
    const val GAMES = "games"
    const val FOLLOWING = "following"
    const val MATCH_DETAIL = "match_detail"
    const val PLAYER_PROFILE = "player_profile"
    const val TEAM_PROFILE = "team_profile"
    const val MAJOR_EVENT_DETAIL = "major_event_detail"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    NavDestination(
        route = PulseRoutes.SCORES,
        labelRes = R.string.nav_scores,
        selectedIcon = Icons.Rounded.Scoreboard,
        unselectedIcon = Icons.Outlined.Scoreboard,
        testTag = "nav_scores"
    ),
    NavDestination(
        route = PulseRoutes.NEWS,
        labelRes = R.string.nav_news,
        selectedIcon = Icons.Rounded.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper,
        testTag = "nav_news"
    ),
    NavDestination(
        route = PulseRoutes.PLAYERS,
        labelRes = R.string.nav_players,
        selectedIcon = Icons.Rounded.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_players"
    ),
    NavDestination(
        route = PulseRoutes.GAMES,
        labelRes = R.string.nav_games,
        selectedIcon = Icons.Rounded.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_games"
    ),
    NavDestination(
        route = PulseRoutes.FOLLOWING,
        labelRes = R.string.nav_following,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_following"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureDisplayCutoutMode()
        setContent {
            val viewModel: SportsViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (uiState.preferences.themePreference) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            PulseScoreTheme(themePreference = uiState.preferences.themePreference) {
                PulseScoreApp(
                    viewModel = viewModel,
                    isDarkTheme = isDark
                )
            }
        }
    }

    private fun configureDisplayCutoutMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }
}

@Composable
private fun PulseScoreApp(
    viewModel: SportsViewModel,
    isDarkTheme: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: PulseRoutes.SCORES
    val detailRoutes = setOf(
        PulseRoutes.MATCH_DETAIL,
        PulseRoutes.PLAYER_PROFILE,
        PulseRoutes.TEAM_PROFILE,
        PulseRoutes.MAJOR_EVENT_DETAIL
    )
    val showTopLevelNav = currentRoute !in detailRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showTopLevelNav) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(
                                        WindowInsetsSides.Vertical + WindowInsetsSides.Start
                                    )
                                ),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = {
                                        NavDestinationIcon(
                                            dest = dest,
                                            selected = selected,
                                            liveCount = uiState.liveCount
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(
                                if (showTopLevelNav) {
                                    WindowInsets.safeDrawing.only(
                                        WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                    )
                                } else {
                                    WindowInsets(0)
                                }
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            PulseNavHost(
                                navController = navController,
                                viewModel = viewModel,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .widthIn(max = 1040.dp)
                            )
                            if (uiState.radioPlayerState.isActive) {
                                RadioMiniPlayerBar(
                                    playerState = uiState.radioPlayerState,
                                    onTogglePlayPause = viewModel::toggleRadioPlayPause,
                                    onToggleMute = viewModel::toggleRadioMute,
                                    onStop = viewModel::stopRadio,
                                    onExpand = { viewModel.openRadioSheet(uiState.selectedRadioTag) }
                                )
                            }
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    bottomBar = {
                        Column {
                            if (uiState.radioPlayerState.isActive) {
                                RadioMiniPlayerBar(
                                    playerState = uiState.radioPlayerState,
                                    onTogglePlayPause = viewModel::toggleRadioPlayPause,
                                    onToggleMute = viewModel::toggleRadioMute,
                                    onStop = viewModel::stopRadio,
                                    onExpand = { viewModel.openRadioSheet(uiState.selectedRadioTag) }
                                )
                            }
                            if (showTopLevelNav) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    topLevelDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(dest.route) },
                                            modifier = Modifier.testTag(dest.testTag),
                                            icon = {
                                                NavDestinationIcon(
                                                    dest = dest,
                                                    selected = selected,
                                                    liveCount = uiState.liveCount
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(dest.labelRes),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    PulseNavHost(
                        navController = navController,
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                if (showTopLevelNav || uiState.radioPlayerState.isActive) innerPadding else PaddingValues(0.dp)
                            )
                    )
                }
            }

            if (uiState.isRadioSheetVisible) {
                val activeMatchEvent = when (val detailState = uiState.matchDetailState) {
                    is MatchDetailUiState.Success -> detailState.detail.event
                    is MatchDetailUiState.Loading -> detailState.previewEvent
                    is MatchDetailUiState.Error -> detailState.previewEvent
                    MatchDetailUiState.Idle -> null
                }
                LiveRadioAndStreamsSheet(
                    radioStations = uiState.radioStations,
                    isLoadingRadio = uiState.isLoadingRadio,
                    radioError = uiState.radioError,
                    selectedRadioTag = uiState.selectedRadioTag,
                    radioPlayerState = uiState.radioPlayerState,
                    eventStreamLinks = activeMatchEvent?.let { MediaRepository.streamLinksForEvent(it) }.orEmpty(),
                    onSelectTag = viewModel::selectRadioTag,
                    onSearchStations = viewModel::searchRadioStations,
                    onRetryLoad = viewModel::retryRadioLoad,
                    onPlayStation = viewModel::playRadioStation,
                    onStopRadio = viewModel::stopRadio,
                    onOpenStream = viewModel::openInAppStream,
                    onDismiss = viewModel::closeRadioSheet
                )
            }

            uiState.activeStreamLink?.let { streamLink ->
                InAppStreamPlayerDialog(
                    streamLink = streamLink,
                    onDismiss = viewModel::closeInAppStream,
                    onFallbackToAudio = viewModel::playStreamAsRadio
                )
            }
        }
    }
}

@Composable
private fun NavDestinationIcon(
    dest: NavDestination,
    selected: Boolean,
    liveCount: Int
) {
    val pulseColors = LocalPulseColors.current
    if (dest.route == PulseRoutes.SCORES && liveCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = pulseColors.liveBadge,
                    contentColor = MaterialTheme.colorScheme.onError
                ) {
                    Text(liveCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = stringResource(dest.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = stringResource(dest.labelRes)
        )
    }
}

@Composable
private fun PulseNavHost(
    navController: NavHostController,
    viewModel: SportsViewModel,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = PulseRoutes.SCORES,
        modifier = modifier
    ) {
        composable(PulseRoutes.SCORES) {
            ScoresScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onToggleDayNight = { viewModel.toggleDayNightMode(isDarkTheme) },
                onSelectCategory = viewModel::selectSportCategory,
                onSelectLeague = viewModel::selectScoreLeague,
                onSelectDate = viewModel::selectDateFilter,
                onToggleLiveOnly = viewModel::toggleLiveOnly,
                onRefresh = { viewModel.refreshScores(silent = false) },
                onEventClick = { event ->
                    viewModel.openMatchDetail(event)
                    navController.navigate(PulseRoutes.MATCH_DETAIL)
                },
                onMajorEventClick = { majorEvent ->
                    viewModel.openMajorEvent(majorEvent)
                    navController.navigate(PulseRoutes.MAJOR_EVENT_DETAIL)
                },
                onOpenLiveRadio = {
                    val smartTag = when {
                        uiState.selectedLeague == SportsLeague.IPL ||
                            uiState.selectedLeague == SportsLeague.WPL_CRICKET ||
                            uiState.selectedLeague == SportsLeague.U19_CRICKET ||
                            uiState.selectedLeague == SportsLeague.CLUB_CRICKET -> MediaRepository.TAG_INDIA
                        uiState.selectedCategory == SportCategory.CRICKET -> "cricket"
                        else -> MediaRepository.TAG_INDIA
                    }
                    viewModel.openRadioSheet(smartTag)
                }
            )
        }

        composable(PulseRoutes.NEWS) {
            NewsScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onToggleDayNight = { viewModel.toggleDayNightMode(isDarkTheme) },
                onSelectCategory = viewModel::selectNewsCategory,
                onSelectLeague = viewModel::selectNewsLeague,
                onSearchQueryChange = viewModel::updateNewsSearchQuery,
                onRefresh = { viewModel.refreshNews(silent = false) },
                onToggleSaveArticle = viewModel::toggleSavedArticle
            )
        }

        composable(PulseRoutes.PLAYERS) {
            PlayersScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onToggleDayNight = { viewModel.toggleDayNightMode(isDarkTheme) },
                onSelectExploreTab = viewModel::selectExploreTab,
                onSelectCategory = viewModel::selectPlayerCategory,
                onSearchQueryChange = viewModel::updatePlayerSearchQuery,
                onTeamSearchQueryChange = viewModel::updateTeamSearchQuery,
                onSelectPlayer = { name, sportHint, portraitHint ->
                    viewModel.openPlayerProfile(
                        playerName = name,
                        sportHint = sportHint,
                        portraitHint = portraitHint
                    )
                    navController.navigate(PulseRoutes.PLAYER_PROFILE)
                },
                onSelectTeam = { name, sportHint, badgeHint ->
                    viewModel.openTeamProfile(
                        teamName = name,
                        sportHint = sportHint,
                        badgeHint = badgeHint
                    )
                    navController.navigate(PulseRoutes.TEAM_PROFILE)
                },
                onSelectMajorEvent = { majorEvent ->
                    viewModel.openMajorEvent(majorEvent)
                    navController.navigate(PulseRoutes.MAJOR_EVENT_DETAIL)
                }
            )
        }

        composable(PulseRoutes.GAMES) {
            GamesScreen(
                highScores = uiState.preferences.gameHighScores,
                liveEvents = uiState.events,
                isDarkTheme = isDarkTheme,
                onToggleDayNight = { viewModel.toggleDayNightMode(isDarkTheme) },
                onRecordCricket = viewModel::recordCricketScore,
                onRecordPenalty = viewModel::recordPenaltyScore,
                onRecordBasketball = viewModel::recordBasketballScore,
                onRecord2048 = viewModel::record2048Score,
                onRecordPuzzleMoves = viewModel::recordPuzzleMoves,
                onRecordSudokuWin = viewModel::recordSudokuWin,
                onRecordChessWin = viewModel::recordChessWin,
                onRecordSolitaireWin = viewModel::recordSolitaireWin,
                onRecordBlackjackWin = viewModel::recordBlackjackWin,
                onRecordFreeCellWin = viewModel::recordFreeCellWin,
                onRecordSpiderWin = viewModel::recordSpiderWin,
                onRecordMinesweeperWin = viewModel::recordMinesweeperWin,
                onRecordConnectFourWin = viewModel::recordConnectFourWin,
                onRecordSnakeScore = viewModel::recordSnakeScore,
                onRecordMemoryMoves = viewModel::recordMemoryMoves
            )
        }

        composable(PulseRoutes.FOLLOWING) {
            FollowingScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onToggleDayNight = { viewModel.toggleDayNightMode(isDarkTheme) },
                onToggleLeague = viewModel::togglePinnedLeague,
                onToggleAutoRefresh = viewModel::setAutoRefreshEnabled,
                onSelectInterval = viewModel::setRefreshInterval,
                onSelectTheme = viewModel::setThemePreference,
                onToggleSaveArticle = viewModel::toggleSavedArticle,
                onCheckForUpdates = viewModel::checkForAppUpdates
            )
        }

        composable(PulseRoutes.MATCH_DETAIL) {
            val activeSportHint = when (val detailState = uiState.matchDetailState) {
                is MatchDetailUiState.Success -> detailState.detail.event.league.category.label
                is MatchDetailUiState.Loading -> detailState.previewEvent.league.category.label
                is MatchDetailUiState.Error -> detailState.previewEvent.league.category.label
                MatchDetailUiState.Idle -> null
            }
            MatchDetailScreen(
                detailState = uiState.matchDetailState,
                onBack = {
                    viewModel.closeMatchDetail()
                    navController.popBackStack()
                },
                onRefresh = viewModel::refreshMatchDetail,
                onLeaderClick = { leader ->
                    viewModel.openPlayerProfile(
                        playerName = leader.playerName,
                        sportHint = activeSportHint,
                        portraitHint = leader.headshotUrl
                    )
                    navController.navigate(PulseRoutes.PLAYER_PROFILE)
                },
                onTeamClick = { team ->
                    viewModel.openTeamProfile(
                        teamName = team.name.ifBlank { team.shortName },
                        sportHint = activeSportHint,
                        badgeHint = team.logoUrl,
                        liveRecordHint = team.record
                    )
                    navController.navigate(PulseRoutes.TEAM_PROFILE)
                },
                onOpenLiveRadio = { tag -> viewModel.openRadioSheet(tag) },
                onOpenStream = viewModel::openInAppStream
            )
        }

        composable(PulseRoutes.PLAYER_PROFILE) {
            PlayerProfileScreen(
                profileState = uiState.playerProfileState,
                onBack = {
                    viewModel.closePlayerProfile()
                    navController.popBackStack()
                },
                onRetry = viewModel::retryPlayerProfile
            )
        }

        composable(PulseRoutes.TEAM_PROFILE) {
            TeamProfileScreen(
                teamState = uiState.teamProfileState,
                onBack = {
                    viewModel.closeTeamProfile()
                    navController.popBackStack()
                },
                onRetry = viewModel::retryTeamProfile
            )
        }

        composable(PulseRoutes.MAJOR_EVENT_DETAIL) {
            MajorEventDetailScreen(
                eventState = uiState.majorEventState,
                onBack = {
                    viewModel.closeMajorEvent()
                    navController.popBackStack()
                }
            )
        }
    }
}
