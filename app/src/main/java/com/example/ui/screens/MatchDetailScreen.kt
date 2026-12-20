package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.ads.AdsterraInlineBannerCard
import com.example.data.model.MatchLeaderItem
import com.example.data.model.MatchPlayItem
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.data.model.TeamCompetitor
import com.example.data.model.TeamStatRow
import com.example.ui.components.DetailedScorecardSection
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.Minion3DArena
import com.example.ui.components.TeamCrest
import com.example.ui.components.VenueWeatherCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.safeBottomInset
import com.example.ui.theme.safeDetailHeaderInsets
import com.example.ui.viewmodel.MatchDetailUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MatchDetailScreen(
    detailState: MatchDetailUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLeaderClick: (MatchLeaderItem) -> Unit = {},
    onTeamClick: (TeamCompetitor) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val pulseColors = LocalPulseColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val previewEvent: SportEvent? = when (detailState) {
        is MatchDetailUiState.Loading -> detailState.previewEvent
        is MatchDetailUiState.Success -> detailState.detail.event
        is MatchDetailUiState.Error -> detailState.previewEvent
        MatchDetailUiState.Idle -> null
    }

    if (previewEvent == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val lastUpdated = (detailState as? MatchDetailUiState.Success)?.lastUpdated

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDetailHeaderInsets()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("match_detail_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_content_desc),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = previewEvent.league.displayName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (lastUpdated != null) "Synced $lastUpdated" else "Fetching live center...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("match_detail_refresh")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh match stats",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Big Scoreboard Hero Card (Tap either team for First Match & W/L History)
            item(key = "scoreboard_hero") {
                MatchDetailHeroScoreboard(
                    event = previewEvent,
                    onTeamClick = onTeamClick
                )
            }

            // Live Stadium Venue Weather Card (fetched via Open-Meteo REST API)
            val liveWeather = (detailState as? MatchDetailUiState.Success)?.detail?.venueWeather
            if (liveWeather != null) {
                item(key = "venue_weather") {
                    VenueWeatherCard(
                        weather = liveWeather,
                        venueName = previewEvent.venueName
                    )
                }
            }

            // Linescore / Innings Summary Table (if available)
            if (previewEvent.awayTeam.lineScores.isNotEmpty() || previewEvent.homeTeam.lineScores.isNotEmpty()) {
                item(key = "linescore") {
                    LineScoreCard(event = previewEvent)
                }
            }

            // Segmented Tabs: Detailed Scorecard, 2D Live Field, Key Plays, Overview
            item(key = "detail_tabs") {
                val tabs = listOf(
                    "Scorecard",
                    "2D Field",
                    "Plays",
                    "Info"
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = pulseColors.cardSurface,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, title ->
                            val active = selectedTab == index
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("match_tab_$index")
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { selectedTab = index },
                                shape = RoundedCornerShape(11.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else pulseColors.cardSurface
                            ) {
                                Text(
                                    text = title,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            when (detailState) {
                is MatchDetailUiState.Loading -> {
                    item(key = "detail_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is MatchDetailUiState.Error -> {
                    item(key = "detail_error") {
                        EmptyStatePanel(
                            title = "Match Data Unavailable",
                            subtitle = detailState.message,
                            actionLabel = stringResource(R.string.retry_action),
                            onAction = onRefresh
                        )
                    }
                }

                is MatchDetailUiState.Success -> {
                    val detail = detailState.detail
                    when (selectedTab) {
                        0 -> {
                            val hasScorecardData = detail.cricketScorecards.isNotEmpty() ||
                                detail.playerBoxscores.isNotEmpty() ||
                                detail.teamStats.isNotEmpty()

                            if (!hasScorecardData) {
                                item(key = "no_scorecard") {
                                    EmptyStatePanel(
                                        title = "Scorecard Pending Start",
                                        subtitle = "Full batting/bowling scorecards and player box scores will populate automatically once the match begins."
                                    )
                                }
                            } else {
                                if (detail.cricketScorecards.isNotEmpty() || detail.playerBoxscores.isNotEmpty()) {
                                    item(key = "detailed_scorecard") {
                                        DetailedScorecardSection(
                                            detail = detail,
                                            onPlayerClick = { playerName, teamAbbr ->
                                                val matchedLeader = detail.leaders.firstOrNull {
                                                    it.playerName.equals(playerName, ignoreCase = true)
                                                }
                                                onLeaderClick(
                                                    matchedLeader ?: MatchLeaderItem(
                                                        category = detail.event.league.category.label,
                                                        playerName = playerName,
                                                        position = "",
                                                        teamAbbreviation = teamAbbr.ifBlank { detail.event.homeTeam.abbreviation },
                                                        statLine = "",
                                                        headshotUrl = null
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }

                                item(key = "match_detail_inline_ad") {
                                    AdsterraInlineBannerCard(slotKey = "match_detail_scorecard")
                                }

                                if (detail.teamStats.isNotEmpty()) {
                                    item(key = "stats_card") {
                                        TeamStatsComparisonCard(
                                            awayAbbr = detail.event.awayTeam.abbreviation,
                                            homeAbbr = detail.event.homeTeam.abbreviation,
                                            stats = detail.teamStats
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            item(key = "minion_3d_live") {
                                Minion3DArena(
                                    awayAbbr = detail.event.awayTeam.abbreviation,
                                    homeAbbr = detail.event.homeTeam.abbreviation,
                                    awayScoreText = detail.event.awayTeam.score,
                                    homeScoreText = detail.event.homeTeam.score,
                                    sportCategory = detail.event.league.category,
                                    venueWeather = detail.venueWeather,
                                    matchState = detail.event.state,
                                    statusClock = detail.event.statusShortDetail,
                                    awayColorHex = detail.event.awayTeam.accentHex,
                                    homeColorHex = detail.event.homeTeam.accentHex,
                                    keyPlays = detail.keyPlays,
                                    latestPlayText = detail.keyPlays.firstOrNull()?.text,
                                    leaders = detail.leaders,
                                    awayLineup = detail.awayLineup,
                                    homeLineup = detail.homeLineup,
                                    onInspectPlayer = { playerName ->
                                        val matchedLeader = detail.leaders.firstOrNull {
                                            it.playerName.equals(playerName, ignoreCase = true)
                                        }
                                        onLeaderClick(
                                            matchedLeader ?: MatchLeaderItem(
                                                category = detail.event.league.category.label,
                                                playerName = playerName,
                                                position = "",
                                                teamAbbreviation = detail.event.homeTeam.abbreviation,
                                                statLine = "",
                                                headshotUrl = null
                                            )
                                        )
                                    }
                                )
                            }
                            item(key = "match_detail_2d_inline_ad") {
                                AdsterraInlineBannerCard(slotKey = "match_detail_2d_field")
                            }
                        }

                        2 -> {
                            if (detail.keyPlays.isEmpty()) {
                                item(key = "no_plays") {
                                    EmptyStatePanel(
                                        title = "No Play-by-Play Yet",
                                        subtitle = "Scoring drives and live match events will appear here automatically."
                                    )
                                }
                            } else {
                                detail.keyPlays.forEachIndexed { idx, play ->
                                    item(key = play.id) {
                                        PlayTimelineCard(play = play)
                                    }
                                    if (idx == 2 || (idx == detail.keyPlays.lastIndex && detail.keyPlays.size < 3)) {
                                        item(key = "match_detail_plays_ad_$idx") {
                                            AdsterraInlineBannerCard(slotKey = "match_detail_plays_$idx")
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            item(key = "venue_info") {
                                VenueInfoCard(
                                    event = detail.event,
                                    attendance = detail.attendance
                                )
                            }
                            item(key = "match_detail_overview_inline_ad") {
                                AdsterraInlineBannerCard(slotKey = "match_detail_overview")
                            }
                            if (detail.leaders.isNotEmpty()) {
                                item(key = "leaders_header") {
                                    Text(
                                        text = "GAME LEADERS",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(detail.leaders, key = { "${it.category}_${it.playerName}_${it.teamAbbreviation}" }) { leader ->
                                    LeaderPerformanceCard(
                                        leader = leader,
                                        onClick = { onLeaderClick(leader) }
                                    )
                                }
                            }
                        }
                    }
                }

                MatchDetailUiState.Idle -> Unit
            }

            item(key = "bottom_spacer") {
                Spacer(
                    modifier = Modifier
                        .height(24.dp)
                        .safeBottomInset()
                )
            }
        }
    }
}

@Composable
private fun MatchDetailHeroScoreboard(
    event: SportEvent,
    onTeamClick: (TeamCompetitor) -> Unit
) {
    val pulseColors = LocalPulseColors.current
    val showScores = event.state != MatchState.UPCOMING

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (event.state == MatchState.LIVE) pulseColors.liveBadge.copy(alpha = 0.55f) else pulseColors.cardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            pulseColors.cardElevated.copy(alpha = 0.7f),
                            pulseColors.cardSurface
                        )
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (event.state == MatchState.LIVE) {
                    LivePulseBadge()
                }
                Text(
                    text = event.statusDetail.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (event.state == MatchState.LIVE) {
                        pulseColors.liveBadge
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Away (Tap for Team History)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTeamClick(event.awayTeam) }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("match_away_team_history"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TeamCrest(
                        logoUrl = event.awayTeam.logoUrl,
                        abbreviation = event.awayTeam.abbreviation,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = event.awayTeam.shortName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (event.awayTeam.record.isNotBlank()) {
                        Text(
                            text = event.awayTeam.record,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "History ›",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Center Score
                val isWideScore = event.awayTeam.score.length > 5 || event.homeTeam.score.length > 5
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (showScores) {
                        if (isWideScore) {
                            Text(
                                text = event.awayTeam.score,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = if (event.awayTeam.isWinner) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                            Text(
                                text = event.homeTeam.score,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = if (event.homeTeam.isWinner) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = event.awayTeam.score,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontSize = 36.sp
                                    ),
                                    color = if (event.awayTeam.isWinner) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ":",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = event.homeTeam.score,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontSize = 36.sp
                                    ),
                                    color = if (event.homeTeam.isWinner) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "VS",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = event.formattedStartTime,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Home (Tap for Team History)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTeamClick(event.homeTeam) }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("match_home_team_history"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TeamCrest(
                        logoUrl = event.homeTeam.logoUrl,
                        abbreviation = event.homeTeam.abbreviation,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = event.homeTeam.shortName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (event.homeTeam.record.isNotBlank()) {
                        Text(
                            text = event.homeTeam.record,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "History ›",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun LineScoreCard(event: SportEvent) {
    val pulseColors = LocalPulseColors.current
    val isCricketOrWide = event.league.category == SportCategory.CRICKET ||
        event.awayTeam.lineScores.any { it.length > 5 } ||
        event.homeTeam.lineScores.any { it.length > 5 }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        if (isCricketOrWide) {
            // Clean Innings Breakdown layout for Cricket / long scores so columns never clip
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "INNINGS SUMMARY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                listOf(event.awayTeam, event.homeTeam).forEach { team ->
                    val summaryScore = team.lineScores.takeIf { it.isNotEmpty() }
                        ?.joinToString("  &  ")
                        ?: team.score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = team.shortName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = summaryScore,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = ScoreMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (team.isWinner) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        } else {
            val periodsCount = maxOf(event.awayTeam.lineScores.size, event.homeTeam.lineScores.size).coerceIn(1, 9)
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "TEAM",
                        modifier = Modifier.weight(1.6f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (i in 1..periodsCount) {
                        Text(
                            text = i.toString(),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = "T",
                        modifier = Modifier.weight(1.1f),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End
                    )
                }

                LineScoreRow(
                    abbr = event.awayTeam.abbreviation,
                    scores = event.awayTeam.lineScores,
                    periodsCount = periodsCount,
                    total = event.awayTeam.score
                )
                LineScoreRow(
                    abbr = event.homeTeam.abbreviation,
                    scores = event.homeTeam.lineScores,
                    periodsCount = periodsCount,
                    total = event.homeTeam.score
                )
            }
        }
    }
}

@Composable
private fun LineScoreRow(
    abbr: String,
    scores: List<String>,
    periodsCount: Int,
    total: String
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = abbr,
            modifier = Modifier.weight(1.6f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        for (i in 0 until periodsCount) {
            Text(
                text = scores.getOrElse(i) { "-" },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Text(
            text = total,
            modifier = Modifier.weight(1.1f),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = ScoreMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun TeamStatsComparisonCard(
    awayAbbr: String,
    homeAbbr: String,
    stats: List<TeamStatRow>
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = awayAbbr,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "TEAM COMPARISON",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = homeAbbr,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            stats.forEach { stat ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stat.awayValue,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScoreMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stat.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stat.homeValue,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScoreMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(stat.awayFraction)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Box(
                            modifier = Modifier
                                .weight(stat.homeFraction)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayTimelineCard(play: MatchPlayItem) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (play.isScoringPlay) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else pulseColors.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (play.isScoringPlay) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        text = listOf(play.periodLabel, play.clock).filter { it.isNotBlank() }.joinToString(" • ")
                            .ifBlank { "EVENT" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (play.isScoringPlay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                }

                if (!play.scoreSummary.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = pulseColors.cardElevated
                    ) {
                        Text(
                            text = play.scoreSummary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Text(
                text = play.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun VenueInfoCard(
    event: SportEvent,
    attendance: Int?
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "MATCH DETAILS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            InfoLine(
                icon = Icons.Rounded.Place,
                label = "Venue",
                value = listOfNotNull(event.venueName, event.venueLocation).joinToString(" — ")
                    .ifBlank { "Official League Venue" }
            )

            if (!event.broadcast.isNullOrBlank()) {
                InfoLine(
                    icon = Icons.Rounded.Tv,
                    label = "Broadcast",
                    value = event.broadcast
                )
            }

            if (attendance != null && attendance > 0) {
                InfoLine(
                    icon = Icons.Rounded.Groups,
                    label = "Attendance",
                    value = NumberFormat.getNumberInstance(Locale.US).format(attendance)
                )
            }
        }
    }
}

@Composable
private fun InfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LeaderPerformanceCard(
    leader: MatchLeaderItem,
    onClick: () -> Unit
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leader_card_${leader.playerName.lowercase().replace(" ", "_")}")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(pulseColors.cardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!leader.headshotUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = leader.headshotUrl,
                        contentDescription = leader.playerName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        error = {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = pulseColors.goldAccent
                            )
                        }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = pulseColors.goldAccent
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = leader.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = leader.playerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(leader.teamAbbreviation, leader.position)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pulseColors.cardElevated
            ) {
                Text(
                    text = leader.statLine,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "View ${leader.playerName} achievements and history",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
