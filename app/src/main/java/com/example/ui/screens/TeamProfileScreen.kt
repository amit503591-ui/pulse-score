package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.ads.AdsterraInlineBannerCard
import com.example.data.model.TeamMatchOutcome
import com.example.data.model.TeamProfile
import com.example.data.model.TeamRecentMatch
import com.example.data.model.TeamRecordSummary
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ImportantFactCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.safeBottomInset
import com.example.ui.theme.safeDetailHeaderInsets
import com.example.ui.viewmodel.TeamProfileUiState

@Composable
fun TeamProfileScreen(
    teamState: TeamProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val pulseColors = LocalPulseColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val headerName = when (teamState) {
        is TeamProfileUiState.Loading -> teamState.teamName
        is TeamProfileUiState.Success -> teamState.profile.name
        is TeamProfileUiState.Error -> teamState.teamName
        TeamProfileUiState.Idle -> "Team History"
    }

    val loadedTeam = (teamState as? TeamProfileUiState.Success)?.profile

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("team_profile_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_content_desc),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = headerName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = loadedTeam?.league ?: "Team History & Win/Loss Record",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (loadedTeam != null) {
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                append("${loadedTeam.name} (${loadedTeam.sport})\n")
                                loadedTeam.formedYear?.let { append("Founded: $it\n") }
                                if (loadedTeam.recordSummary.played > 0) {
                                    append("Record (${loadedTeam.recordSummary.sourceLabel}): ${loadedTeam.recordSummary.wins}W - ${loadedTeam.recordSummary.losses}L - ${loadedTeam.recordSummary.draws}D\n")
                                }
                                append("\nFirst Match & Origin: ${loadedTeam.firstMatchFact}")
                                if (!loadedTeam.wikiUrl.isNullOrBlank()) {
                                    append("\n\nFull History: ${loadedTeam.wikiUrl}")
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${loadedTeam.name} — Team History")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Team History"))
                        },
                        modifier = Modifier.testTag("team_profile_share")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share team history",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("team_profile_refresh")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload team history",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        when (teamState) {
            TeamProfileUiState.Idle -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is TeamProfileUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Loading ${teamState.teamName}'s first match, W/L record & history...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is TeamProfileUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        title = "Team History Unavailable",
                        subtitle = teamState.message,
                        actionLabel = stringResource(R.string.retry_action),
                        onAction = onRetry
                    )
                }
            }

            is TeamProfileUiState.Success -> {
                val team = teamState.profile
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "team_hero") {
                        TeamHeroBanner(team = team)
                    }

                    // Win / Loss / Draw Record Summary Card
                    item(key = "team_wld_record") {
                        TeamWinLossCard(record = team.recordSummary)
                    }

                    item(key = "team_profile_inline_ad") {
                        AdsterraInlineBannerCard(slotKey = "team_profile_main")
                    }

                    // First Match & Origin Highlight Card
                    item(key = "team_first_match") {
                        FirstMatchHighlightCard(
                            formedYear = team.formedYear,
                            firstMatchFact = team.firstMatchFact
                        )
                    }

                    // 3 Segmented Tabs: Key Facts | Matches | History
                    item(key = "team_tabs") {
                        val tabs = listOf("Key Facts", "Matches", "History")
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
                                            .testTag("team_tab_$index")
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

                    when (selectedTab) {
                        0 -> {
                            item(key = "team_facts_title") {
                                Text(
                                    text = "IMPORTANT TEAM FACTS",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(
                                items = team.importantFacts.withIndex().toList(),
                                key = { "team_fact_${it.index}_${it.value.label}" }
                            ) { (idx, fact) ->
                                ImportantFactCard(fact = fact, index = idx + 1)
                            }
                        }

                        1 -> {
                            if (team.recentMatches.isEmpty()) {
                                item(key = "no_recent_matches") {
                                    EmptyStatePanel(
                                        title = "Recent Boxscores Unavailable",
                                        subtitle = "Explore the Key Facts and History tabs for team records and historic milestones."
                                    )
                                }
                            } else {
                                item(key = "recent_matches_header") {
                                    Text(
                                        text = "RECENT OFFICIAL RESULTS",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(
                                    items = team.recentMatches,
                                    key = { it.id }
                                ) { match ->
                                    TeamRecentMatchCard(match = match)
                                }
                            }
                        }

                        2 -> {
                            if (team.historyParagraphs.isEmpty()) {
                                item(key = "no_history_text") {
                                    EmptyStatePanel(
                                        title = "Archive Updating",
                                        subtitle = "Check the Key Facts tab for origin and championship details."
                                    )
                                }
                            } else {
                                item(key = "team_history_header") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HistoryEdu,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "CLUB & TEAM CHRONICLE",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                items(
                                    items = team.historyParagraphs.withIndex().toList(),
                                    key = { "team_hist_${it.index}" }
                                ) { (_, para) ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        color = pulseColors.cardSurface,
                                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                                    ) {
                                        Text(
                                            text = para,
                                            modifier = Modifier.padding(15.dp),
                                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            val wikiUrl = team.wikiUrl
                            if (!wikiUrl.isNullOrBlank() && wikiUrl.startsWith("https://")) {
                                item(key = "team_wiki_btn") {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(wikiUrl)))
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("team_open_wiki"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(
                                            text = "Read Full Team History",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "team_bottom_spacer") {
                        Spacer(
                            modifier = Modifier
                                .height(24.dp)
                                .safeBottomInset()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamHeroBanner(team: TeamProfile) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_stadium_1796566971017),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xCC0B0E14), Color(0xEC0B0E14))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A2232))
                        .border(2.5.dp, Color(0xFFFBBF24), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!team.badgeUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = team.badgeUrl,
                            contentDescription = team.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Fit,
                            error = {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = Color(0xFFFBBF24)
                                )
                            }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = Color(0xFFFBBF24)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = team.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = team.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TeamHeroChip(team.sport, highlight = true)
                    team.formedYear?.let { TeamHeroChip("Est. $it", highlight = false) }
                    TeamHeroChip(team.country, highlight = false)
                }
            }
        }
    }
}

@Composable
private fun TeamHeroChip(label: String, highlight: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlight) Color(0xFF10B981).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) Color(0xFF34D399) else Color.White.copy(alpha = 0.25f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlight) Color(0xFF6EE7B7) else Color.White
        )
    }
}

@Composable
private fun TeamWinLossCard(record: TeamRecordSummary) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MATCHES WIN / LOSS RECORD",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = record.sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (record.played > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecordStatPill("PLAYED", record.played.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    RecordStatPill("WINS", record.wins.toString(), pulseColors.winHighlight, Modifier.weight(1f))
                    RecordStatPill("LOSSES", record.losses.toString(), pulseColors.liveBadge, Modifier.weight(1f))
                    if (record.draws > 0) {
                        RecordStatPill("DRAWS", record.draws.toString(), pulseColors.goldAccent, Modifier.weight(1f))
                    } else {
                        RecordStatPill("WIN %", "${record.winPercentage}%", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    }
                }

                // Proportional W / D / L bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (record.wins > 0) {
                        Box(
                            modifier = Modifier
                                .weight(record.wins.toFloat())
                                .fillMaxHeight()
                                .background(pulseColors.winHighlight)
                        )
                    }
                    if (record.draws > 0) {
                        Box(
                            modifier = Modifier
                                .weight(record.draws.toFloat())
                                .fillMaxHeight()
                                .background(pulseColors.goldAccent)
                        )
                    }
                    if (record.losses > 0) {
                        Box(
                            modifier = Modifier
                                .weight(record.losses.toFloat())
                                .fillMaxHeight()
                                .background(pulseColors.liveBadge)
                        )
                    }
                }
            }

            if (!record.historicalRecordNote.isNullOrBlank()) {
                Text(
                    text = record.historicalRecordNote,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecordStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = pulseColors.cardElevated
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FirstMatchHighlightCard(
    formedYear: String?,
    firstMatchFact: String
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = pulseColors.goldAccent
                    )
                    Text(
                        text = "FIRST MATCH & FOUNDING HISTORY",
                        style = MaterialTheme.typography.labelLarge,
                        color = pulseColors.goldAccent
                    )
                }
                if (!formedYear.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pulseColors.cardElevated
                    ) {
                        Text(
                            text = formedYear,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ScoreMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = pulseColors.goldAccent
                        )
                    }
                }
            }
            Text(
                text = firstMatchFact,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TeamRecentMatchCard(match: TeamRecentMatch) {
    val pulseColors = LocalPulseColors.current
    val (badgeLabel, badgeColor) = when (match.outcome) {
        TeamMatchOutcome.WIN -> "W" to pulseColors.winHighlight
        TeamMatchOutcome.LOSS -> "L" to pulseColors.liveBadge
        TeamMatchOutcome.DRAW -> "D" to pulseColors.goldAccent
        TeamMatchOutcome.SCHEDULED -> "VS" to MaterialTheme.colorScheme.secondary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = badgeColor
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = match.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(match.league, match.date).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pulseColors.cardElevated
            ) {
                Text(
                    text = "${match.homeScore} : ${match.awayScore}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
