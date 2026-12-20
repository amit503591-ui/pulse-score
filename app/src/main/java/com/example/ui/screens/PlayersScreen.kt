package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.CricketFactCategory
import com.example.data.model.CricketFactEntry
import com.example.data.model.CricketFactsCatalog
import com.example.data.model.FeaturedAthlete
import com.example.data.model.FeaturedAthletesCatalog
import com.example.data.model.FeaturedTeam
import com.example.data.model.FeaturedTeamsCatalog
import com.example.data.model.MajorEventsCatalog
import com.example.data.model.MajorSportsEvent
import com.example.data.model.PlayerSearchItem
import com.example.data.model.SportCategory
import com.example.data.model.TeamSearchItem
import com.example.ui.components.DayNightToggleButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.gridColumnsFor
import com.example.ui.theme.horizontalContentPaddingFor
import com.example.ui.viewmodel.PulseUiState

@Composable
fun PlayersScreen(
    uiState: PulseUiState,
    isDarkTheme: Boolean,
    onToggleDayNight: () -> Unit,
    onSelectExploreTab: (Int) -> Unit,
    onSelectCategory: (SportCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTeamSearchQueryChange: (String) -> Unit,
    onSelectPlayer: (name: String, sportHint: String?, portraitHint: String?) -> Unit,
    onSelectTeam: (name: String, sportHint: String?, badgeHint: String?) -> Unit,
    onSelectMajorEvent: (MajorSportsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    val context = LocalContext.current
    val activeTab = uiState.selectedExploreTab
    var selectedCricketFactCategory by rememberSaveable { mutableStateOf(CricketFactCategory.ALL) }

    val availableCategories = remember {
        val present = (FeaturedAthletesCatalog.legends.map { it.category } +
            FeaturedTeamsCatalog.teams.map { it.category }).toSet()
        listOf(SportCategory.ALL) + SportCategory.entries.filter { it in present }
    }

    val filteredLegends = remember(uiState.selectedPlayerCategory) {
        if (uiState.selectedPlayerCategory == SportCategory.ALL) {
            FeaturedAthletesCatalog.legends
        } else {
            FeaturedAthletesCatalog.legends.filter { it.category == uiState.selectedPlayerCategory }
        }
    }

    val filteredTeams = remember(uiState.selectedPlayerCategory) {
        if (uiState.selectedPlayerCategory == SportCategory.ALL) {
            FeaturedTeamsCatalog.teams
        } else {
            FeaturedTeamsCatalog.teams.filter { it.category == uiState.selectedPlayerCategory }
        }
    }

    val filteredMajorEvents = remember(uiState.selectedPlayerCategory) {
        if (uiState.selectedPlayerCategory == SportCategory.ALL) {
            MajorEventsCatalog.events
        } else {
            MajorEventsCatalog.events.filter {
                it.category == uiState.selectedPlayerCategory || it.category == SportCategory.ALL
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val columns = gridColumnsFor(maxWidth)
        val sidePad = horizontalContentPaddingFor(maxWidth)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item(key = "explore_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sidePad, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.players_header_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.players_header_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    DayNightToggleButton(
                        isDark = isDarkTheme,
                        onToggle = onToggleDayNight
                    )
                }
            }

            // 3-Mode Segmented Switcher: Players | Teams | World Events
            item(key = "explore_mode_tabs") {
                val modes = listOf("Players", "Teams", "World Events")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sidePad),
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
                        modes.forEachIndexed { index, label ->
                            val selected = activeTab == index
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("explore_tab_$index")
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { onSelectExploreTab(index) },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardSurface
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) {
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

            // Search bar for Players (tab 0) or Teams (tab 1)
            if (activeTab == 0 || activeTab == 1) {
                val query = if (activeTab == 0) uiState.playerSearchQuery else uiState.teamSearchQuery
                val isSearching = if (activeTab == 0) uiState.isSearchingPlayers else uiState.isSearchingTeams
                val placeholder = if (activeTab == 0) {
                    R.string.search_players_hint
                } else {
                    R.string.search_teams_hint
                }
                val onChange = if (activeTab == 0) onSearchQueryChange else onTeamSearchQueryChange

                item(key = "explore_search_bar_$activeTab") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = sidePad)
                            .testTag(if (activeTab == 0) "player_search_input" else "team_search_input"),
                        placeholder = {
                            Text(
                                text = stringResource(placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            when {
                                isSearching -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                query.isNotEmpty() -> {
                                    IconButton(
                                        onClick = { onChange("") },
                                        modifier = Modifier.testTag("explore_search_clear")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = pulseColors.cardSurface,
                            unfocusedContainerColor = pulseColors.cardSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = pulseColors.cardBorder
                        )
                    )
                }
            }

            // Sport Category Filter Chips (when not actively showing search results)
            val isSearchingActive = (activeTab == 0 && uiState.playerSearchQuery.trim().length >= 2) ||
                (activeTab == 1 && uiState.teamSearchQuery.trim().length >= 2)

            if (!isSearchingActive) {
                item(key = "explore_category_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = sidePad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableCategories, key = { it.name }) { category ->
                            val selected = uiState.selectedPlayerCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(category) },
                                modifier = Modifier.testTag("player_cat_${category.name.lowercase()}"),
                                label = {
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIconFor(category),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = pulseColors.cardSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = pulseColors.cardBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                // TAB 0: PLAYERS
                0 -> {
                    val trimmed = uiState.playerSearchQuery.trim()
                    if (trimmed.length >= 2) {
                        if (uiState.isSearchingPlayers && uiState.playerSearchResults.isEmpty()) {
                            item(key = "player_search_loading") {
                                LoadingArchiveRow("Searching athletes worldwide...")
                            }
                        } else if (uiState.playerSearchResults.isEmpty()) {
                            item(key = "player_search_empty") {
                                EmptyStatePanel(
                                    title = "No Direct Matches",
                                    subtitle = "Look up \"$trimmed\" directly for important facts & achievements.",
                                    actionLabel = "Search \"$trimmed\"",
                                    onAction = { onSelectPlayer(trimmed, null, null) },
                                    modifier = Modifier.padding(horizontal = sidePad)
                                )
                            }
                        } else {
                            items(
                                items = uiState.playerSearchResults.chunked(columns),
                                key = { chunk -> "p_res_${chunk.first().id}" }
                            ) { rowItems ->
                                AdaptiveGridRow(columns = columns, sidePad = sidePad) {
                                    rowItems.forEach { item ->
                                        PlayerSearchResultCard(
                                            item = item,
                                            onClick = { onSelectPlayer(item.name, item.sport, item.thumbUrl) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    } else {
                        item(key = "legends_banner") {
                            ExploreHeroBanner(
                                badge = "PLAYER FACTS & ACHIEVEMENTS",
                                title = "Trophies, Records & Life History",
                                subtitle = "Tap any sports legend or search thousands of pro athletes.",
                                modifier = Modifier.padding(horizontal = sidePad)
                            )
                        }
                        val legendChunks = filteredLegends.chunked(columns)
                        legendChunks.forEachIndexed { idx, rowItems ->
                            item(key = "legend_row_${rowItems.first().name}") {
                                AdaptiveGridRow(columns = columns, sidePad = sidePad) {
                                    rowItems.forEach { athlete ->
                                        FeaturedLegendCard(
                                            athlete = athlete,
                                            onClick = { onSelectPlayer(athlete.name, athlete.sport, null) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                            if (idx == 1 && legendChunks.size > 2) {
                                item(key = "explore_players_inline_ad") {
                                    AdsterraInlineBannerCard(
                                        slotKey = "explore_players",
                                        modifier = Modifier.padding(horizontal = sidePad, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 1: TEAMS HISTORY
                1 -> {
                    val trimmed = uiState.teamSearchQuery.trim()
                    if (trimmed.length >= 2) {
                        if (uiState.isSearchingTeams && uiState.teamSearchResults.isEmpty()) {
                            item(key = "team_search_loading") {
                                LoadingArchiveRow("Searching teams & match history...")
                            }
                        } else if (uiState.teamSearchResults.isEmpty()) {
                            item(key = "team_search_empty") {
                                EmptyStatePanel(
                                    title = "No Direct Club Matches",
                                    subtitle = "Look up \"$trimmed\" directly for its first match & win/loss history.",
                                    actionLabel = "Open \"$trimmed\" History",
                                    onAction = { onSelectTeam(trimmed, null, null) },
                                    modifier = Modifier.padding(horizontal = sidePad)
                                )
                            }
                        } else {
                            items(
                                items = uiState.teamSearchResults.chunked(columns),
                                key = { chunk -> "t_res_${chunk.first().id}" }
                            ) { rowItems ->
                                AdaptiveGridRow(columns = columns, sidePad = sidePad) {
                                    rowItems.forEach { item ->
                                        TeamSearchResultCard(
                                            item = item,
                                            onClick = { onSelectTeam(item.name, item.sport, item.badgeUrl) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    } else {
                        item(key = "teams_banner") {
                            ExploreHeroBanner(
                                badge = "TEAM HISTORY & RECORDS",
                                title = "First Match, Wins, Losses & Legacy",
                                subtitle = "Tap any club or national team — or tap teams inside any live match.",
                                modifier = Modifier.padding(horizontal = sidePad)
                            )
                        }
                        val teamChunks = filteredTeams.chunked(columns)
                        teamChunks.forEachIndexed { idx, rowItems ->
                            item(key = "team_row_${rowItems.first().name}") {
                                AdaptiveGridRow(columns = columns, sidePad = sidePad) {
                                    rowItems.forEach { team ->
                                        FeaturedTeamCard(
                                            team = team,
                                            onClick = { onSelectTeam(team.name, team.sport, null) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                            if (idx == 1 && teamChunks.size > 2) {
                                item(key = "explore_teams_inline_ad") {
                                    AdsterraInlineBannerCard(
                                        slotKey = "explore_teams",
                                        modifier = Modifier.padding(horizontal = sidePad, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 2: UPCOMING WORLD SPORTS EVENTS & CRICKET FACTS
                else -> {
                    item(key = "events_banner") {
                        ExploreHeroBanner(
                            badge = "GLOBAL TOURNAMENTS & CRICKET ALMANAC",
                            title = "Upcoming World Events & Cricket Facts",
                            subtitle = "FIFA World Cup, ICC World Cups, WTC, Ashes, Olympics & verified multi-source cricket facts.",
                            modifier = Modifier.padding(horizontal = sidePad)
                        )
                    }
                    items(
                        items = filteredMajorEvents.chunked(columns),
                        key = { chunk -> "evt_row_${chunk.first().id}" }
                    ) { rowItems ->
                        AdaptiveGridRow(columns = columns, sidePad = sidePad) {
                            rowItems.forEach { event ->
                                MajorEventDirectoryCard(
                                    event = event,
                                    onClick = { onSelectMajorEvent(event) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }

                    item(key = "explore_events_inline_ad") {
                        AdsterraInlineBannerCard(
                            slotKey = "explore_events",
                            modifier = Modifier.padding(horizontal = sidePad, vertical = 4.dp)
                        )
                    }

                    if (uiState.selectedPlayerCategory == SportCategory.ALL ||
                        uiState.selectedPlayerCategory == SportCategory.CRICKET
                    ) {
                        item(key = "cricket_facts_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "CRICKET FACTS & RECORDS ALMANAC",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = pulseColors.goldAccent
                                )
                                Text(
                                    text = "Multi-source verified facts from ICC, Wisden, MCC Laws, ESPNcricinfo & Wikipedia",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(CricketFactCategory.entries, key = { "cf_cat_${it.name}" }) { cat ->
                                        val isSelected = selectedCricketFactCategory == cat
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedCricketFactCategory = cat },
                                            modifier = Modifier.testTag("cricket_fact_cat_${cat.name.lowercase()}"),
                                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = pulseColors.cardSurface,
                                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        val visibleFacts = if (selectedCricketFactCategory == CricketFactCategory.ALL) {
                            CricketFactsCatalog.facts
                        } else {
                            CricketFactsCatalog.facts.filter { it.category == selectedCricketFactCategory }
                        }

                        items(
                            items = visibleFacts.chunked(columns),
                            key = { chunk -> "cf_row_${chunk.first().id}" }
                        ) { rowFacts ->
                            AdaptiveGridRow(columns = columns, sidePad = sidePad) {
                                rowFacts.forEach { fact ->
                                    CricketFactAlmanacCard(
                                        fact = fact,
                                        onOpenSource = {
                                            val slug = fact.wikiArticleTitle.trim().replace(" ", "_")
                                            val url = "https://en.wikipedia.org/wiki/$slug"
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowFacts.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CricketFactAlmanacCard(
    fact: CricketFactEntry,
    onOpenSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cricket_fact_${fact.id}")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenSource),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = fact.highlightValue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = fact.sourceLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = pulseColors.goldAccent,
                    maxLines = 1
                )
            }
            Text(
                text = fact.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = fact.detail,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdaptiveGridRow(
    columns: Int,
    sidePad: androidx.compose.ui.unit.Dp,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad),
        horizontalArrangement = Arrangement.spacedBy(if (columns > 1) 12.dp else 0.dp),
        content = content
    )
}

@Composable
private fun LoadingArchiveRow(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExploreHeroBanner(
    badge: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_stadium_1796566971017),
                contentDescription = "Stadium backdrop",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xE80B0E14), Color(0xB80B0E14), Color(0x660B0E14))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color(0xFFFBBF24)
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(0xFFFBBF24)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedLegendCard(
    athlete: FeaturedAthlete,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("legend_card_${athlete.name.lowercase().replace(" ", "_")}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(athlete.category),
                    contentDescription = athlete.sport,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = athlete.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = athlete.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = pulseColors.cardElevated) {
                        Text(
                            text = athlete.sport,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = athlete.country,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ${athlete.name} profile",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FeaturedTeamCard(
    team: FeaturedTeam,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("featured_team_${team.name.lowercase().replace(" ", "_")}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = team.name,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = team.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = pulseColors.cardElevated) {
                        Text(
                            text = team.league,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = team.country,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ${team.name} history",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MajorEventDirectoryCard(
    event: MajorSportsEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("major_event_card_${event.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pulseColors.goldAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = event.editionNumber.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = pulseColors.goldAccent
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "View ${event.title} facts",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = event.hostLocation,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = event.datesLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = event.teamsScale,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlayerSearchResultCard(
    item: PlayerSearchItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("player_result_${item.id}")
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
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(pulseColors.cardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = item.thumbUrl,
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        error = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    )
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(item.sport, item.team, item.nationality).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ${item.name} facts",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TeamSearchResultCard(
    item: TeamSearchItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("team_result_${item.id}")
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
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(pulseColors.cardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!item.badgeUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = item.badgeUrl,
                        contentDescription = item.name,
                        modifier = Modifier.size(36.dp),
                        contentScale = ContentScale.Fit,
                        error = {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    )
                } else {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(item.sport, item.league, item.formedYear?.let { "Est. $it" })
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ${item.name} history",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
