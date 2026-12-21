package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.AdsterraInlineBannerCard
import com.example.data.model.DateFilterOption
import com.example.data.model.MajorEventsCatalog
import com.example.data.model.MajorSportsEvent
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.data.model.SportsLeague
import com.example.ui.components.DayNightToggleButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MatchScoreCard
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.TeamCrest
import com.example.ui.components.categoryIconFor
import com.example.ui.components.leagueIconFor
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.gridColumnsFor
import com.example.ui.viewmodel.PulseUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoresScreen(
    uiState: PulseUiState,
    isDarkTheme: Boolean,
    onToggleDayNight: () -> Unit,
    onSelectCategory: (SportCategory) -> Unit,
    onSelectLeague: (SportsLeague?) -> Unit,
    onSelectDate: (DateFilterOption) -> Unit,
    onToggleLiveOnly: () -> Unit,
    onRefresh: () -> Unit,
    onEventClick: (SportEvent) -> Unit,
    onMajorEventClick: (MajorSportsEvent) -> Unit = {},
    onOpenLiveRadio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val displayedEvents = uiState.displayedEvents
    val liveEvents = displayedEvents.filter { it.state == MatchState.LIVE }
    val upcomingEvents = displayedEvents.filter { it.state == MatchState.UPCOMING }
    val finalEvents = displayedEvents.filter { it.state == MatchState.FINAL }
    val featuredLive = liveEvents.firstOrNull()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = gridColumnsFor(maxWidth).coerceAtMost(2)

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshingScores,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("scores_list"),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Broadcast Header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = "PULSESCORE",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    letterSpacing = 1.2.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "REST WIRE • UPDATED ${uiState.lastScoresSyncTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .testTag("open_live_radio_button")
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onOpenLiveRadio),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Box(
                                modifier = Modifier.padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = "Open Live Sports Radio & Streams",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        DayNightToggleButton(
                            isDark = isDarkTheme,
                            onToggle = onToggleDayNight
                        )
                        SyncStatusPill(
                            autoRefreshEnabled = uiState.preferences.autoRefreshEnabled,
                            secondsRemaining = uiState.secondsUntilNextSync,
                            isSyncing = uiState.isRefreshingScores,
                            onManualRefresh = onRefresh
                        )
                    }
                }
            }

            // Hero Stadium Banner / Live Marquee Card
            item(key = "hero_banner") {
                StadiumHeroCard(
                    featuredLive = featuredLive,
                    liveCount = uiState.liveCount,
                    totalEventsCount = uiState.events.size,
                    selectedLeagueLabel = uiState.selectedLeague?.displayName
                        ?: if (uiState.selectedCategory != SportCategory.ALL) {
                            uiState.selectedCategory.label
                        } else {
                            "All Followed Sports"
                        },
                    onEventClick = onEventClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Upcoming Global Mega Events Quick Strip (FIFA World Cup, Cricket World Cup, Olympics, IPL...)
            item(key = "upcoming_world_events_strip") {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = pulseColors.goldAccent
                            )
                            Text(
                                text = "UPCOMING WORLD EVENTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Tap for Facts ›",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(MajorEventsCatalog.events.take(6), key = { "strip_${it.id}" }) { major ->
                            Surface(
                                modifier = Modifier
                                    .width(228.dp)
                                    .testTag("home_major_event_${major.id}")
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onMajorEventClick(major) },
                                shape = RoundedCornerShape(16.dp),
                                color = pulseColors.cardSurface,
                                border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = major.editionNumber.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ScoreMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = pulseColors.goldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = major.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Place,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = major.hostLocation,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sport Category Selector (Cricket, Football, Baseball, Basketball, Tennis, F1, UFC, Golf, Rugby)
            item(key = "sport_categories") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SportCategory.entries, key = { "cat_${it.name}" }) { category ->
                        val selected = uiState.selectedCategory == category && uiState.selectedLeague == null
                        Surface(
                            modifier = Modifier
                                .testTag("category_chip_${category.name.lowercase()}")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectCategory(category) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else pulseColors.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIconFor(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = category.label,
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

            // League Filter Chips
            item(key = "league_chips") {
                val visibleLeagues = if (uiState.selectedCategory == SportCategory.ALL) {
                    SportsLeague.entries
                } else {
                    SportsLeague.entries.filter { it.category == uiState.selectedCategory }
                }
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "all_pinned") {
                        FilterChip(
                            selected = uiState.selectedLeague == null,
                            onClick = { onSelectLeague(null) },
                            modifier = Modifier.testTag("league_chip_all"),
                            label = {
                                Text(
                                    text = if (uiState.selectedCategory == SportCategory.ALL) {
                                        stringResource(R.string.all_pinned)
                                    } else {
                                        "All ${uiState.selectedCategory.label}"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = pulseColors.cardSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = uiState.selectedLeague == null,
                                borderColor = pulseColors.cardBorder
                            )
                        )
                    }

                    items(visibleLeagues, key = { it.id }) { league ->
                        val isSelected = uiState.selectedLeague == league
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectLeague(league) },
                            modifier = Modifier.testTag("league_chip_${league.id}"),
                            leadingIcon = {
                                Icon(
                                    imageVector = leagueIconFor(league),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = league.shortLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = pulseColors.cardSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = pulseColors.cardBorder
                            )
                        )
                    }
                }
            }

            // Date Picker Strip + Live Only Toggle
            item(key = "date_and_live_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DateFilterOption.entries.forEach { option ->
                            val selected = uiState.selectedDate == option
                            val label = when (option) {
                                DateFilterOption.YESTERDAY -> stringResource(R.string.date_yesterday)
                                DateFilterOption.TODAY -> stringResource(R.string.date_today)
                                DateFilterOption.TOMORROW -> stringResource(R.string.date_tomorrow)
                            }
                            Surface(
                                modifier = Modifier
                                    .testTag("date_chip_${option.name.lowercase()}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDate(option) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    pulseColors.cardSurface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder
                                )
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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

                    Surface(
                        modifier = Modifier
                            .testTag("live_only_toggle")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleLiveOnly),
                        shape = RoundedCornerShape(10.dp),
                        color = if (uiState.liveOnlyFilter) pulseColors.liveBadgeBg else pulseColors.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.liveOnlyFilter) pulseColors.liveBadge else pulseColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.liveOnlyFilter) pulseColors.liveBadge
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                            )
                            Text(
                                text = "Live (${uiState.liveCount})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.liveOnlyFilter) {
                                    pulseColors.liveBadge
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Error Banner (if offline)
            if (uiState.scoresError != null) {
                item(key = "error_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = uiState.scoresError,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Loading State
            if (uiState.isLoadingScores && displayedEvents.isEmpty()) {
                item(key = "loading_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Fetching real-time scoreboards...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (displayedEvents.isEmpty()) {
                item(key = "empty_state") {
                    EmptyStatePanel(
                        title = if (uiState.liveOnlyFilter) {
                            "No Live Matches Right Now"
                        } else {
                            stringResource(R.string.empty_scores_title)
                        },
                        subtitle = if (uiState.liveOnlyFilter) {
                            "Disable Live Only to browse upcoming tip-offs and completed final scores."
                        } else {
                            stringResource(R.string.empty_scores_subtitle)
                        },
                        actionLabel = if (uiState.liveOnlyFilter) "Show All Matches" else stringResource(R.string.retry_action),
                        onAction = {
                            if (uiState.liveOnlyFilter) onToggleLiveOnly() else onRefresh()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                var emittedMatchRows = 0

                fun renderMatchSection(
                    sectionKey: String,
                    title: String,
                    accentColor: @Composable () -> Color,
                    sectionEvents: List<SportEvent>
                ) {
                    if (sectionEvents.isEmpty()) return
                    item(key = "section_$sectionKey") {
                        ScoreSectionHeader(
                            title = title,
                            count = sectionEvents.size,
                            accentColor = accentColor()
                        )
                    }
                    sectionEvents.chunked(columns).forEach { row ->
                        emittedMatchRows += 1
                        val rowKey = "${sectionKey}_row_${row.first().league.id}_${row.first().id}"
                        item(key = rowKey) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (columns > 1) 12.dp else 0.dp)
                            ) {
                                row.forEach { event ->
                                    MatchScoreCard(
                                        event = event,
                                        onClick = { onEventClick(event) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                        // Place inline Adsterra banners cleanly between match cards
                        if (emittedMatchRows == 2 || emittedMatchRows == 7) {
                            val slot = "scores_inline_$emittedMatchRows"
                            item(key = slot) {
                                AdsterraInlineBannerCard(
                                    slotKey = slot,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                renderMatchSection(
                    sectionKey = "live",
                    title = "IN PLAY NOW",
                    accentColor = { pulseColors.liveBadge },
                    sectionEvents = liveEvents
                )
                renderMatchSection(
                    sectionKey = "upcoming",
                    title = "UPCOMING SCHEDULE",
                    accentColor = { MaterialTheme.colorScheme.secondary },
                    sectionEvents = upcomingEvents
                )
                renderMatchSection(
                    sectionKey = "final",
                    title = "FINAL SCORES",
                    accentColor = { MaterialTheme.colorScheme.primary },
                    sectionEvents = finalEvents
                )

                // If fewer than 2 rows were shown, display one inline ad below the match card
                if (emittedMatchRows in 1..1) {
                    item(key = "scores_inline_tail") {
                        AdsterraInlineBannerCard(
                            slotKey = "scores_inline_tail",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun StadiumHeroCard(
    featuredLive: SportEvent?,
    liveCount: Int,
    totalEventsCount: Int,
    selectedLeagueLabel: String,
    onEventClick: (SportEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (featuredLive != null) {
                    Modifier.clickable { onEventClick(featuredLive) }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.dp,
            if (featuredLive != null) pulseColors.liveBadge.copy(alpha = 0.55f) else pulseColors.cardBorder
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_stadium_1796566971017),
                contentDescription = "Night stadium floodlights banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEE0B0E14),
                                Color(0xCC0B0E14),
                                Color(0x880B0E14)
                            )
                        )
                    )
            )

            if (featuredLive != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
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
                            LivePulseBadge(label = "FEATURED LIVE")
                            Text(
                                text = featuredLive.league.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        Text(
                            text = featuredLive.statusShortDetail,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ScoreMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF00E676)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroTeamSide(
                            logoUrl = featuredLive.awayTeam.logoUrl,
                            abbr = featuredLive.awayTeam.abbreviation,
                            name = featuredLive.awayTeam.shortName,
                            modifier = Modifier.weight(1f)
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            val isWideScore = featuredLive.awayTeam.score.length > 5 ||
                                featuredLive.homeTeam.score.length > 5
                            if (isWideScore) {
                                Text(
                                    text = "${featuredLive.awayTeam.abbreviation} ${featuredLive.awayTeam.score}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${featuredLive.homeTeam.abbreviation} ${featuredLive.homeTeam.score}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "${featuredLive.awayTeam.score} - ${featuredLive.homeTeam.score}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 30.sp
                                    ),
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "TAP FOR LIVE STATS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color(0xFF00E676)
                            )
                        }

                        HeroTeamSide(
                            logoUrl = featuredLive.homeTeam.logoUrl,
                            abbr = featuredLive.homeTeam.abbreviation,
                            name = featuredLive.homeTeam.shortName,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF00E676).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFF00E676).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = Color(0xFF00E676)
                            )
                            Text(
                                text = "LIVE REST SCOREBOARD",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF00E676)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = selectedLeagueLabel.uppercase(),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalEventsCount events tracked • $liveCount live right now • Auto-syncing scores & news",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroTeamSide(
    logoUrl: String?,
    abbr: String,
    name: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TeamCrest(logoUrl = logoUrl, abbreviation = abbr, size = 44.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScoreSectionHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 18.sp,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accentColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = count.toString(),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ScoreMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )
        }
    }
}
