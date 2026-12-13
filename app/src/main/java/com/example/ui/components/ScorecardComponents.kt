package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BattingScoreRow
import com.example.data.model.BowlingScoreRow
import com.example.data.model.CricketInningsScorecard
import com.example.data.model.MatchDetail
import com.example.data.model.PlayerBoxscoreTable
import com.example.data.model.SportCategory
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun DetailedScorecardSection(
    detail: MatchDetail,
    onPlayerClick: (playerName: String, teamAbbr: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("detailed_scorecard_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (detail.event.league.category == SportCategory.CRICKET && detail.cricketScorecards.isNotEmpty()) {
            CricketDetailedScorecard(
                scorecards = detail.cricketScorecards,
                onPlayerClick = onPlayerClick
            )
        } else if (detail.playerBoxscores.isNotEmpty()) {
            MultiSportPlayerBoxscoreSection(
                tables = detail.playerBoxscores,
                awayAbbr = detail.event.awayTeam.abbreviation,
                homeAbbr = detail.event.homeTeam.abbreviation,
                onPlayerClick = onPlayerClick
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CricketDetailedScorecard(
    scorecards: List<CricketInningsScorecard>,
    onPlayerClick: (playerName: String, teamAbbr: String) -> Unit
) {
    val pulseColors = LocalPulseColors.current
    var selectedInningsIndex by rememberSaveable(scorecards.size) { mutableIntStateOf(0) }
    val safeIndex = selectedInningsIndex.coerceIn(0, scorecards.lastIndex)
    val innings = scorecards[safeIndex]

    // Innings selector pills
    if (scorecards.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            scorecards.forEachIndexed { idx, card ->
                val selected = idx == safeIndex
                Surface(
                    modifier = Modifier
                        .testTag("cricket_innings_tab_$idx")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedInningsIndex = idx },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = card.teamAbbr.ifBlank { "INN ${idx + 1}" },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        if (card.totalScore.isNotBlank() && card.totalScore != "-") {
                            Text(
                                text = card.totalScore,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    // Innings Overview Header
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Icon(
                        imageVector = Icons.Rounded.SportsCricket,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = innings.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = innings.totalScore,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    val meta = listOf(
                        innings.overs.takeIf { it.isNotBlank() },
                        innings.runRate.takeIf { it.isNotBlank() }?.let { "RR $it" }
                    ).filterNotNull().joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Batting Scorecard Table
            if (innings.battingRows.isNotEmpty()) {
                HorizontalDivider(color = pulseColors.cardBorder)
                Text(
                    text = "BATTING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                // Batting Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(pulseColors.cardElevated)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BATTER",
                        modifier = Modifier.weight(2.6f),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf("R", "B", "4s", "6s", "SR").forEachIndexed { idx, col ->
                        Text(
                            text = col,
                            modifier = Modifier.weight(if (idx == 4) 1.15f else 0.75f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ScoreMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End
                        )
                    }
                }

                innings.battingRows.forEachIndexed { rIdx, row ->
                    CricketBattingRowItem(
                        row = row,
                        onClick = { onPlayerClick(row.playerName, innings.teamAbbr) }
                    )
                    if (rIdx < innings.battingRows.lastIndex) {
                        HorizontalDivider(color = pulseColors.cardBorder.copy(alpha = 0.55f))
                    }
                }
            } else {
                Text(
                    text = "Full ball-by-ball batting card updates automatically as deliveries are recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Extras & Total Footer
            if (innings.extras.isNotBlank()) {
                HorizontalDivider(color = pulseColors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Extras",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = innings.extras,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Did Not Bat / Playing XI
            if (innings.didNotBat.isNotEmpty()) {
                HorizontalDivider(color = pulseColors.cardBorder)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (innings.battingRows.isEmpty()) "PLAYING XI / SQUAD" else "YET TO BAT / DID NOT BAT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        innings.didNotBat.forEach { name ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPlayerClick(name, innings.teamAbbr) },
                                shape = RoundedCornerShape(8.dp),
                                color = pulseColors.cardElevated,
                                border = BorderStroke(1.dp, pulseColors.cardBorder)
                            ) {
                                Text(
                                    text = name,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Fall of Wickets
            if (innings.fallOfWickets.isNotEmpty()) {
                HorizontalDivider(color = pulseColors.cardBorder)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "FALL OF WICKETS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        innings.fallOfWickets.forEach { fow ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = pulseColors.cardElevated
                            ) {
                                Text(
                                    text = fow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Bowling Scorecard Card
    if (innings.bowlingRows.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BOWLING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.secondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(pulseColors.cardElevated)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOWLER",
                        modifier = Modifier.weight(2.4f),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf("O", "M", "R", "W", "ECON").forEachIndexed { idx, col ->
                        Text(
                            text = col,
                            modifier = Modifier.weight(if (idx == 4) 1.15f else 0.75f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ScoreMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End
                        )
                    }
                }

                innings.bowlingRows.forEachIndexed { idx, row ->
                    CricketBowlingRowItem(
                        row = row,
                        onClick = { onPlayerClick(row.playerName, "") }
                    )
                    if (idx < innings.bowlingRows.lastIndex) {
                        HorizontalDivider(color = pulseColors.cardBorder.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CricketBattingRowItem(
    row: BattingScoreRow,
    onClick: () -> Unit
) {
    val pulseColors = LocalPulseColors.current
    val runsInt = row.runs.toIntOrNull() ?: 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(2.6f)) {
            Text(
                text = if (row.isNotOut) "${row.playerName}*" else row.playerName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (row.isNotOut || runsInt >= 50) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (row.isNotOut) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = row.dismissal,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = row.runs,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = ScoreMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = if (runsInt >= 50) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
        Text(
            text = row.balls,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
        Text(
            text = row.fours,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
        Text(
            text = row.sixes,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
        Text(
            text = row.strikeRate,
            modifier = Modifier.weight(1.15f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun CricketBowlingRowItem(
    row: BowlingScoreRow,
    onClick: () -> Unit
) {
    val pulseColors = LocalPulseColors.current
    val wicketsInt = row.wickets.toIntOrNull() ?: 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.playerName,
            modifier = Modifier.weight(2.4f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (wicketsInt >= 2) FontWeight.Bold else FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = row.overs,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
        Text(
            text = row.maidens,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
        Text(
            text = row.runs,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
        Text(
            text = row.wickets,
            modifier = Modifier.weight(0.75f),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = ScoreMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = if (wicketsInt >= 2) pulseColors.winHighlight else MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End
        )
        Text(
            text = row.economy,
            modifier = Modifier.weight(1.15f),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun MultiSportPlayerBoxscoreSection(
    tables: List<PlayerBoxscoreTable>,
    awayAbbr: String,
    homeAbbr: String,
    onPlayerClick: (playerName: String, teamAbbr: String) -> Unit
) {
    val pulseColors = LocalPulseColors.current
    var selectedTeamFilter by rememberSaveable { mutableStateOf("ALL") }

    val distinctTeams = tables.map { it.teamAbbr }.distinct()
    val filteredTables = if (selectedTeamFilter == "ALL") {
        tables
    } else {
        tables.filter { it.teamAbbr.equals(selectedTeamFilter, ignoreCase = true) }
    }

    if (distinctTeams.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All Players", awayAbbr to awayAbbr, homeAbbr to homeAbbr)
                .distinctBy { it.first }
                .forEach { (key, label) ->
                    val selected = selectedTeamFilter == key
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTeamFilter = key },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                        )
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
        }
    }

    filteredTables.forEach { table ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${table.teamName} • ${table.categoryTitle}".uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Horizontally scrollable table for wide boxscore stat lines
                val hScroll = rememberScrollState()
                val visibleHeaders = table.headers.take(8)
                Column(modifier = Modifier.horizontalScroll(hScroll)) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(pulseColors.cardElevated)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PLAYER",
                            modifier = Modifier.width(136.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        visibleHeaders.forEach { header ->
                            Text(
                                text = header,
                                modifier = Modifier.width(46.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    table.rows.take(16).forEachIndexed { idx, row ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onPlayerClick(row.playerName, table.teamAbbr) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.width(136.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (row.isStarter) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                Column {
                                    Text(
                                        text = row.playerName,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (row.isStarter) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (row.position.isNotBlank()) {
                                        Text(
                                            text = row.position,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            visibleHeaders.indices.forEach { cIdx ->
                                val statVal = row.stats.getOrElse(cIdx) { "-" }
                                Text(
                                    text = statVal,
                                    modifier = Modifier.width(46.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = if (cIdx == 0) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (cIdx == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 1
                                )
                            }
                        }
                        if (idx < table.rows.take(16).lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.width((136 + visibleHeaders.size * 46 + 16).dp),
                                color = pulseColors.cardBorder.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }
        }
    }
}
