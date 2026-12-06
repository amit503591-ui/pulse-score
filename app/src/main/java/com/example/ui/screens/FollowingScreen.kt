package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ApiEndpointHealth
import com.example.data.model.NewsArticle
import com.example.data.model.SportsLeague
import com.example.ui.components.DayNightToggleButton
import com.example.ui.components.leagueIconFor
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.PulseUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FollowingScreen(
    uiState: PulseUiState,
    isDarkTheme: Boolean,
    onToggleDayNight: () -> Unit,
    onToggleLeague: (SportsLeague) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleSaveArticle: (NewsArticle) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val prefs = uiState.preferences
    var readingArticle by remember { mutableStateOf<NewsArticle?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("following_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "following_header") {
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
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = "MY FEED & SYNC",
                            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${prefs.pinnedLeagueIds.size} leagues followed • ${prefs.savedArticles.size} saved stories",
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

        // Followed Leagues Selector
        item(key = "followed_leagues") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = pulseColors.cardSurface,
                border = BorderStroke(1.dp, pulseColors.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.pinned_leagues_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Select leagues to auto-fetch in your main scoreboard and news wire.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SportsLeague.entries.forEach { league ->
                            val isPinned = league.id in prefs.pinnedLeagueIds
                            FilterChip(
                                selected = isPinned,
                                onClick = { onToggleLeague(league) },
                                modifier = Modifier.testTag("pin_league_${league.id}"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Rounded.Check else leagueIconFor(league),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(league.displayName, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = pulseColors.cardElevated,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isPinned,
                                    borderColor = pulseColors.cardBorder
                                )
                            )
                        }
                    }
                }
            }
        }

        // Real-Time Auto-Fetch & Appearance Card
        item(key = "sync_settings") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = pulseColors.cardSurface,
                border = BorderStroke(1.dp, pulseColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.sync_settings_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (prefs.autoRefreshEnabled) {
                                        "Next automatic REST fetch in ${uiState.secondsUntilNextSync}s"
                                    } else {
                                        "Auto-polling paused (pull down to refresh)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = prefs.autoRefreshEnabled,
                            onCheckedChange = onToggleAutoRefresh,
                            modifier = Modifier.testTag("auto_refresh_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    // Polling interval chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 60).forEach { seconds ->
                            val selected = prefs.refreshIntervalSeconds == seconds
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("interval_${seconds}s")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectInterval(seconds) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    pulseColors.cardElevated
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                                )
                            ) {
                                Text(
                                    text = "Every ${seconds}s",
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(pulseColors.cardBorder)
                    )

                    // Theme selector
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options = listOf(
                            Triple(ThemePreference.DARK, "Dark", Icons.Rounded.DarkMode),
                            Triple(ThemePreference.LIGHT, "Light", Icons.Rounded.LightMode),
                            Triple(ThemePreference.SYSTEM, "System", Icons.Rounded.PhoneAndroid)
                        )
                        options.forEach { (pref, label, icon) ->
                            val selected = prefs.themePreference == pref
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_${pref.name.lowercase()}")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectTheme(pref) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else pulseColors.cardElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Spacer(modifier = Modifier.size(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Articles Section
        item(key = "saved_header") {
            Text(
                text = stringResource(R.string.saved_articles_title).uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (prefs.savedArticles.isEmpty()) {
            item(key = "saved_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = pulseColors.cardSurface,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Text(
                        text = stringResource(R.string.empty_saved_articles),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(prefs.savedArticles, key = { "saved_${it.id}" }) { article ->
                NewsArticleCard(
                    article = article,
                    isSaved = true,
                    onOpen = { readingArticle = article },
                    onToggleSave = { onToggleSaveArticle(article) }
                )
            }
        }

        // Live REST API Telemetry Section
        if (uiState.endpointHealth.isNotEmpty()) {
            item(key = "api_health_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = pulseColors.cardSurface,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.api_status_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        uiState.endpointHealth.forEach { health ->
                            EndpointHealthRow(health = health)
                        }
                    }
                }
            }
        }

        // Google Play Protect & Release Compliance Card
        item(key = "play_protect_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = pulseColors.cardSurface,
                border = BorderStroke(1.dp, pulseColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Play Protect & Security",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "HTTPS-only network policy enforced • Minimal install-time permissions (Internet only) • Zero dynamic code loading • Release AAB/APK signing configured for GitHub Actions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "following_bottom_space") {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    readingArticle?.let { article ->
        ArticleReaderSheet(
            article = article,
            isSaved = article.id in uiState.savedArticleIds,
            onToggleSave = { onToggleSaveArticle(article) },
            onDismiss = { readingArticle = null }
        )
    }
}

@Composable
private fun EndpointHealthRow(health: ApiEndpointHealth) {
    val pulseColors = LocalPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(pulseColors.cardElevated)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (health.isHealthy) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
            )
            Column {
                Text(
                    text = health.league.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "/${health.league.sportPath}/${health.league.leaguePath}/scoreboard",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${health.latencyMs}ms",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (health.isHealthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text(
                text = "${health.itemCount} events",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
