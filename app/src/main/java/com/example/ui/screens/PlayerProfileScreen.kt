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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timeline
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.PlayerHonour
import com.example.data.model.PlayerMilestone
import com.example.data.model.PlayerProfile
import com.example.data.model.PlayerTeamHistory
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ImportantFactCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.safeBottomInset
import com.example.ui.theme.safeDetailHeaderInsets
import com.example.ui.viewmodel.PlayerProfileUiState

@Composable
fun PlayerProfileScreen(
    profileState: PlayerProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val pulseColors = LocalPulseColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val headerName = when (profileState) {
        is PlayerProfileUiState.Loading -> profileState.playerName
        is PlayerProfileUiState.Success -> profileState.profile.name
        is PlayerProfileUiState.Error -> profileState.playerName
        PlayerProfileUiState.Idle -> "Player Profile"
    }

    val loadedProfile = (profileState as? PlayerProfileUiState.Success)?.profile

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDetailHeaderInsets()
    ) {
        // Top Bar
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
                    modifier = Modifier.testTag("player_profile_back")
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
                        text = loadedProfile?.sport ?: "Life Achievements & History",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (loadedProfile != null) {
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                append("${loadedProfile.name} (${loadedProfile.sport})\n")
                                append("${loadedProfile.subtitle}\n\n")
                                append(loadedProfile.lifeStory.take(260))
                                if (!loadedProfile.wikiUrl.isNullOrBlank()) {
                                    append("\n\nFull Biography: ${loadedProfile.wikiUrl}")
                                }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${loadedProfile.name} — Life Achievements & History")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Athlete Profile"))
                        },
                        modifier = Modifier.testTag("player_profile_share")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share player biography",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("player_profile_refresh")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload player profile",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        when (profileState) {
            PlayerProfileUiState.Idle -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is PlayerProfileUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(pulseColors.cardElevated)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profileState.portraitHint.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = profileState.portraitHint,
                                contentDescription = profileState.playerName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Loading ${profileState.playerName}'s achievements & life story...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is PlayerProfileUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        title = "Profile Unavailable",
                        subtitle = profileState.message,
                        actionLabel = stringResource(R.string.retry_action),
                        onAction = onRetry
                    )
                }
            }

            is PlayerProfileUiState.Success -> {
                val profile = profileState.profile
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hero Portrait Card
                    item(key = "player_hero") {
                        PlayerHeroCard(profile = profile)
                    }

                    item(key = "player_profile_inline_ad") {
                        AdsterraInlineBannerCard(slotKey = "player_profile_main")
                    }

                    // Bio Quick Facts Card
                    val hasFacts = listOfNotNull(
                        profile.birthDate,
                        profile.birthPlace,
                        profile.position.takeIf { it.isNotBlank() },
                        profile.height,
                        profile.weight
                    ).isNotEmpty()

                    if (hasFacts) {
                        item(key = "player_bio_facts") {
                            PlayerQuickFactsCard(profile = profile)
                        }
                    }

                    // 4 Segmented Tabs: Key Facts | Trophies | Career | Bio
                    item(key = "player_tabs") {
                        val tabs = listOf(
                            "Key Facts",
                            "Trophies",
                            "Career",
                            "Story"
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
                                            .testTag("player_tab_$index")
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
                        // Tab 0: Important Facts (Distilled Achievements & History Highlights)
                        0 -> {
                            item(key = "player_facts_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "IMPORTANT FACTS & HIGHLIGHTS",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${profile.importantFacts.size} facts",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(
                                items = profile.importantFacts.withIndex().toList(),
                                key = { "player_fact_${it.index}_${it.value.label}" }
                            ) { (idx, fact) ->
                                ImportantFactCard(
                                    fact = fact,
                                    index = idx + 1
                                )
                            }

                            if (profile.honours.isNotEmpty()) {
                                item(key = "player_top_trophies_preview") {
                                    Text(
                                        text = "SIGNATURE ACHIEVEMENTS",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = pulseColors.goldAccent,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                                items(
                                    items = profile.honours.take(3),
                                    key = { "preview_honour_${it.title}_${it.season}" }
                                ) { honour ->
                                    HonourCard(honour = honour)
                                }
                            }
                        }

                        // Tab 1: Achievements & Trophies
                        1 -> {
                            if (profile.honours.isEmpty()) {
                                item(key = "no_honours") {
                                    EmptyStatePanel(
                                        title = "Honours Archive Updating",
                                        subtitle = "Explore the Life Story and Career tabs for full historical highlights."
                                    )
                                }
                            } else {
                                item(key = "honours_summary_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "TROPHIES & MAJOR HONOURS",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pulseColors.goldAccent
                                        )
                                        Text(
                                            text = "${profile.honours.size} listed",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(
                                    items = profile.honours,
                                    key = { "${it.title}_${it.season}_${it.team}" }
                                ) { honour ->
                                    HonourCard(honour = honour)
                                }
                            }
                        }

                        // Tab 2: Career History (Clubs + Milestones)
                        2 -> {
                            if (profile.teamHistory.isEmpty() && profile.milestones.isEmpty()) {
                                item(key = "no_career_history") {
                                    EmptyStatePanel(
                                        title = "Career Timeline Unavailable",
                                        subtitle = "Check the Life Story tab for complete career background and history."
                                    )
                                }
                            } else {
                                if (profile.teamHistory.isNotEmpty()) {
                                    item(key = "teams_header") {
                                        Text(
                                            text = "CLUBS & TEAMS JOURNEY",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    items(
                                        items = profile.teamHistory,
                                        key = { "${it.teamName}_${it.joined}_${it.departed}" }
                                    ) { history ->
                                        TeamHistoryCard(history = history)
                                    }
                                }

                                if (profile.milestones.isNotEmpty()) {
                                    item(key = "milestones_header") {
                                        Text(
                                            text = "HISTORIC MILESTONES",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(top = if (profile.teamHistory.isNotEmpty()) 6.dp else 0.dp)
                                        )
                                    }
                                    items(
                                        items = profile.milestones,
                                        key = { "${it.date}_${it.title.take(32)}" }
                                    ) { milestone ->
                                        MilestoneCard(milestone = milestone)
                                    }
                                }
                            }
                        }

                        // Tab 3: Life Story & Full Biography
                        3 -> {
                            item(key = "life_summary_card") {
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoStories,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "LIFE OVERVIEW",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = profile.lifeStory,
                                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            val extraParagraphs = profile.earlyLifeAndCareer
                                .filter { para -> para.trim() != profile.lifeStory.trim() }

                            if (extraParagraphs.isNotEmpty()) {
                                item(key = "early_life_header") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HistoryEdu,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "EARLY LIFE & CAREER HISTORY",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                items(
                                    items = extraParagraphs.withIndex().toList(),
                                    key = { "bio_para_${it.index}" }
                                ) { (_, paragraph) ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        color = pulseColors.cardSurface,
                                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                                    ) {
                                        Text(
                                            text = paragraph,
                                            modifier = Modifier.padding(15.dp),
                                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            val wikiUrl = profile.wikiUrl
                            if (!wikiUrl.isNullOrBlank() && wikiUrl.startsWith("https://")) {
                                item(key = "wiki_link_button") {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(wikiUrl)))
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("player_open_wiki"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.read_full_biography),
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

                    item(key = "profile_bottom_spacer") {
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
private fun PlayerHeroCard(profile: PlayerProfile) {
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
                            colors = listOf(
                                Color(0xCC0B0E14),
                                Color(0xEC0B0E14)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A2232))
                            .border(2.5.dp, Color(0xFFFBBF24), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile.portraitUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = profile.portraitUrl,
                                contentDescription = profile.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                error = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(44.dp),
                                        tint = Color(0xFFFBBF24)
                                    )
                                }
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                tint = Color(0xFFFBBF24)
                            )
                        }
                    }

                    if (!profile.jerseyNumber.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFBBF24),
                            border = BorderStroke(2.dp, Color(0xFF0B0E14))
                        ) {
                            Text(
                                text = "#${profile.jerseyNumber}",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color(0xFF0B0E14)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = profile.subtitle,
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
                    HeroPill(label = profile.sport, highlight = true)
                    HeroPill(label = profile.currentTeam, highlight = false)
                    HeroPill(label = profile.nationality, highlight = false)
                }
            }
        }
    }
}

@Composable
private fun HeroPill(label: String, highlight: Boolean) {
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
private fun PlayerQuickFactsCard(profile: PlayerProfile) {
    val pulseColors = LocalPulseColors.current
    val facts = buildList {
        profile.birthDate?.let { add(Triple(Icons.Rounded.Cake, "Born", it)) }
        profile.birthPlace?.let { add(Triple(Icons.Rounded.Place, "Birthplace", it)) }
        if (profile.position.isNotBlank()) {
            add(Triple(Icons.Rounded.Sports, "Role / Position", profile.position))
        }
        val measurements = listOfNotNull(profile.height, profile.weight).joinToString(" • ")
        if (measurements.isNotBlank()) {
            add(Triple(Icons.Rounded.Straighten, "Height / Weight", measurements))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ATHLETE BIO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            facts.chunked(2).forEach { rowFacts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowFacts.forEach { (icon, label, value) ->
                        FactItem(
                            icon = icon,
                            label = label,
                            value = value,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowFacts.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FactItem(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HonourCard(honour: PlayerHonour) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.35f))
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pulseColors.goldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Trophy achievement",
                    modifier = Modifier.size(22.dp),
                    tint = pulseColors.goldAccent
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = honour.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (honour.team.isNotBlank()) {
                    Text(
                        text = honour.team,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (honour.season.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pulseColors.cardElevated
                ) {
                    Text(
                        text = honour.season,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = pulseColors.goldAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamHistoryCard(history: PlayerTeamHistory) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(pulseColors.cardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!history.badgeUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = history.badgeUrl,
                        contentDescription = history.teamName,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Fit,
                        error = {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = history.teamName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (history.moveType.isNotBlank()) {
                    Text(
                        text = history.moveType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val span = listOf(history.joined, history.departed)
                .filter { it.isNotBlank() }
                .joinToString(" – ")
            if (span.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pulseColors.cardElevated
                ) {
                    Text(
                        text = span,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneCard(milestone: PlayerMilestone) {
    val pulseColors = LocalPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = milestone.date.ifBlank { "Milestone" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ScoreMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = milestone.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
