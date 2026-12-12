package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsFootball
import androidx.compose.material.icons.rounded.SportsGolf
import androidx.compose.material.icons.rounded.SportsHockey
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.SportsRugby
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.data.model.SportsLeague
import com.example.data.model.TeamCompetitor
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

fun categoryIconFor(category: SportCategory): ImageVector {
    return when (category) {
        SportCategory.ALL -> Icons.Rounded.Sports
        SportCategory.CRICKET -> Icons.Rounded.SportsCricket
        SportCategory.SOCCER -> Icons.Rounded.SportsSoccer
        SportCategory.AMERICAN_FOOTBALL -> Icons.Rounded.SportsFootball
        SportCategory.BASKETBALL -> Icons.Rounded.SportsBasketball
        SportCategory.BASEBALL -> Icons.Rounded.SportsBaseball
        SportCategory.TENNIS -> Icons.Rounded.SportsTennis
        SportCategory.HOCKEY -> Icons.Rounded.SportsHockey
        SportCategory.MOTORSPORT -> Icons.Rounded.SportsMotorsports
        SportCategory.COMBAT -> Icons.Rounded.SportsMma
        SportCategory.GOLF -> Icons.Rounded.SportsGolf
        SportCategory.RUGBY -> Icons.Rounded.SportsRugby
    }
}

fun leagueIconFor(league: SportsLeague): ImageVector = categoryIconFor(league.category)

@Composable
fun DayNightToggleButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .testTag("day_night_toggle")
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        shape = CircleShape,
        color = pulseColors.cardElevated,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Box(
            modifier = Modifier.padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (isDark) "Switch to Day Mode" else "Switch to Night Mode",
                modifier = Modifier.size(18.dp),
                tint = if (isDark) pulseColors.goldAccent else MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
fun LivePulseBadge(
    label: String = "LIVE",
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = pulseColors.liveBadgeBg,
        border = BorderStroke(1.dp, pulseColors.liveBadge.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(pulseColors.liveBadge)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = pulseColors.liveBadge
            )
        }
    }
}

@Composable
fun SyncStatusPill(
    autoRefreshEnabled: Boolean,
    secondsRemaining: Int,
    isSyncing: Boolean,
    onManualRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .testTag("sync_status_pill")
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onManualRefresh),
        shape = RoundedCornerShape(50),
        color = pulseColors.cardElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (autoRefreshEnabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                pulseColors.cardBorder
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (autoRefreshEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                )
            }

            Text(
                text = when {
                    isSyncing -> "SYNCING"
                    autoRefreshEnabled -> "${secondsRemaining}s"
                    else -> "MANUAL"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (autoRefreshEnabled || isSyncing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh live scores now",
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TeamCrest(
    logoUrl: String?,
    abbreviation: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(pulseColors.cardElevated)
            .border(1.dp, pulseColors.cardBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = "$abbreviation team logo",
                modifier = Modifier
                    .size(size - 6.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Fit,
                error = {
                    TeamAbbreviationFallback(abbreviation)
                },
                loading = {
                    TeamAbbreviationFallback(abbreviation)
                }
            )
        } else {
            TeamAbbreviationFallback(abbreviation)
        }
    }
}

@Composable
private fun TeamAbbreviationFallback(abbreviation: String) {
    Text(
        text = abbreviation.take(3),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
    )
}

@Composable
fun MatchScoreCard(
    event: SportEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val isLive = event.state == MatchState.LIVE
    val showScores = event.state != MatchState.UPCOMING

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_card_${event.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(
            width = if (isLive) 1.25.dp else 1.dp,
            color = if (isLive) pulseColors.liveBadge.copy(alpha = 0.5f) else pulseColors.cardBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Card top strip: League badge + Status + Broadcast
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = leagueIconFor(event.league),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = event.league.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!event.broadcast.isNullOrBlank()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = event.broadcast,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                when (event.state) {
                    MatchState.LIVE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = event.statusShortDetail.take(18),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = pulseColors.liveBadge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LivePulseBadge()
                        }
                    }
                    MatchState.FINAL -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = pulseColors.cardElevated
                        ) {
                            Text(
                                text = event.statusShortDetail.ifBlank { "FINAL" }.take(20),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ScoreMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    MatchState.UPCOMING -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = event.formattedStartTime,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Away Team Row
            TeamScoreRow(
                team = event.awayTeam,
                showScore = showScores,
                isDimmed = event.state == MatchState.FINAL && !event.awayTeam.isWinner && event.homeTeam.isWinner
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Home Team Row
            TeamScoreRow(
                team = event.homeTeam,
                showScore = showScores,
                isDimmed = event.state == MatchState.FINAL && !event.homeTeam.isWinner && event.awayTeam.isWinner
            )

            // Optional cricket live match equation / series / venue footer
            val statusFooter = if (
                event.league.category == SportCategory.CRICKET &&
                event.statusDetail.isNotBlank() &&
                event.statusDetail != event.formattedStartTime &&
                event.statusDetail != event.statusShortDetail
            ) {
                event.statusDetail
            } else {
                null
            }
            val footerText = listOfNotNull(statusFooter, event.headlineNote ?: event.venueName)
                .distinct()
                .joinToString(" • ")
                .takeIf { it.isNotBlank() }
            if (footerText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(pulseColors.cardBorder.copy(alpha = 0.6f))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLive && statusFooter != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TeamScoreRow(
    team: TeamCompetitor,
    showScore: Boolean,
    isDimmed: Boolean
) {
    val contentAlpha = if (isDimmed) 0.58f else 1f
    val pulseColors = LocalPulseColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(contentAlpha),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamCrest(
            logoUrl = team.logoUrl,
            abbreviation = team.abbreviation,
            size = 34.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = team.shortName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (team.isWinner) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (team.isWinner) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(pulseColors.winHighlight)
                    )
                }
            }
            if (team.record.isNotBlank()) {
                Text(
                    text = team.record,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (showScore) {
            val isCricketFormattedScore = team.score.contains("/") ||
                team.score.contains("(") ||
                team.score.contains("&") ||
                team.score.length > 5
            if (!isCricketFormattedScore && team.lineScores.isNotEmpty() && team.lineScores.size <= 5) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    team.lineScores.forEach { periodVal ->
                        Text(
                            text = periodVal,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ScoreMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val scoreFontSize = when {
                team.score.length > 14 -> 13.sp
                team.score.length > 8 -> 15.sp
                team.score.length > 5 -> 17.sp
                else -> 22.sp
            }

            Text(
                text = team.score,
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = scoreFontSize,
                    lineHeight = scoreFontSize * 1.2f
                ),
                color = if (team.isWinner) {
                    pulseColors.winHighlight
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = if (team.isHome) "HOME" else "AWAY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_arena_1796566972115),
                contentDescription = "Empty scoreboard illustration",
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
