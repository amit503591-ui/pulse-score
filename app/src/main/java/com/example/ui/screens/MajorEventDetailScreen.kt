package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.ads.AdsterraInlineBannerCard
import com.example.data.model.MajorEventDetail
import com.example.data.model.MajorSportsEvent
import com.example.ui.components.ImportantFactCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import com.example.ui.theme.safeBottomInset
import com.example.ui.theme.safeDetailHeaderInsets
import com.example.ui.viewmodel.MajorEventUiState

@Composable
fun MajorEventDetailScreen(
    eventState: MajorEventUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val pulseColors = LocalPulseColors.current

    val previewEvent: MajorSportsEvent? = when (eventState) {
        is MajorEventUiState.Loading -> eventState.event
        is MajorEventUiState.Success -> eventState.detail.event
        MajorEventUiState.Idle -> null
    }
    val loadedDetail: MajorEventDetail? = (eventState as? MajorEventUiState.Success)?.detail

    if (previewEvent == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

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
                    modifier = Modifier.testTag("major_event_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_content_desc),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = previewEvent.title.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = previewEvent.editionNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = pulseColors.goldAccent
                    )
                }
            }

            IconButton(
                onClick = {
                    val shareText = buildString {
                        append("${previewEvent.title} — ${previewEvent.editionNumber}\n")
                        append("Where: ${previewEvent.hostLocation}\n")
                        append("When: ${previewEvent.datesLabel}\n")
                        append("Scale: ${previewEvent.teamsScale}\n")
                        append("Most Successful: ${previewEvent.mostSuccessful}")
                        loadedDetail?.wikiUrl?.let { append("\n\nMore Info: $it") }
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, previewEvent.title)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Upcoming Event Facts"))
                },
                modifier = Modifier.testTag("major_event_share")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share event facts",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Event Hero Banner
            item(key = "event_hero") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, pulseColors.goldAccent.copy(alpha = 0.5f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!loadedDetail?.heroImageUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = loadedDetail?.heroImageUrl,
                                contentDescription = previewEvent.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_hero_stadium_1796566971017),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_stadium_1796566971017),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x660B0E14), Color(0xEC0B0E14))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFBBF24).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFFFBBF24))
                            ) {
                                Text(
                                    text = previewEvent.editionNumber.uppercase(),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color(0xFFFDE68A)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = previewEvent.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "${previewEvent.hostLocation} • ${previewEvent.datesLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "major_event_inline_ad") {
                AdsterraInlineBannerCard(slotKey = "major_event_detail_main")
            }

            // Tournament Vital Specs Grid
            item(key = "event_specs_grid") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = pulseColors.cardSurface,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "TOURNAMENT AT A GLANCE",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SpecCell(Icons.Rounded.Numbers, "Edition Till Now", previewEvent.editionNumber, Modifier.weight(1f))
                            SpecCell(Icons.Rounded.CalendarMonth, "Dates", previewEvent.datesLabel, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SpecCell(Icons.Rounded.Place, "Where Held", previewEvent.hostLocation, Modifier.weight(1f))
                            SpecCell(Icons.Rounded.Groups, "Teams & Scale", previewEvent.teamsScale, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SpecCell(Icons.Rounded.History, "First Edition", previewEvent.firstEdition, Modifier.weight(1f))
                            SpecCell(Icons.Rounded.EmojiEvents, "Most Successful", previewEvent.mostSuccessful, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Important Facts Section
            item(key = "event_facts_header") {
                Text(
                    text = "IMPORTANT FACTS TO KNOW",
                    style = MaterialTheme.typography.labelLarge,
                    color = pulseColors.goldAccent
                )
            }

            items(
                items = previewEvent.keyFacts.withIndex().toList(),
                key = { "event_fact_${it.index}" }
            ) { (idx, fact) ->
                ImportantFactCard(fact = fact, index = idx + 1)
            }

            // Live Overview Card from Wikipedia HTTPS REST API
            item(key = "event_live_overview") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = pulseColors.cardSurface,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "EVENT BACKGROUND & LIVE BRIEF",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (eventState is MajorEventUiState.Loading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Fetching latest official brief...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (loadedDetail != null) {
                            Text(
                                text = loadedDetail.liveOverview,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            val wikiUrl = loadedDetail?.wikiUrl
            if (!wikiUrl.isNullOrBlank() && wikiUrl.startsWith("https://")) {
                item(key = "event_open_wiki") {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(wikiUrl)))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("major_event_open_wiki"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Read Full Tournament Guide",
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

            item(key = "event_bottom_spacer") {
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
private fun SpecCell(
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
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
