package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.SportCategory
import com.example.ui.theme.LocalPulseColors

/**
 * Normalizes remote image URLs so HTTPS-only Android networking can fetch them reliably:
 * - Trims whitespace
 * - Upgrades protocol-relative `//host/...` to `https://host/...`
 * - Upgrades `http://` to `https://` (required by `cleartextTrafficPermitted="false"`)
 * - Rejects blank, malformed, or unsupported schemes (`data:`, `file:`, `javascript:`).
 */
fun normalizeImageUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val upgraded = when {
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("http://", ignoreCase = true) -> "https://${trimmed.substring(7)}"
        trimmed.startsWith("//") -> "https:$trimmed"
        else -> return null
    }
    if (upgraded.length < 12 || upgraded.contains(" ")) return null
    return upgraded
}

fun sportFallbackGradient(category: SportCategory): List<Color> = when (category) {
    SportCategory.CRICKET -> listOf(Color(0xFF0A4D3C), Color(0xFF132A2E))
    SportCategory.SOCCER -> listOf(Color(0xFF103F6E), Color(0xFF0F1D32))
    SportCategory.AMERICAN_FOOTBALL -> listOf(Color(0xFF4B2816), Color(0xFF1B1924))
    SportCategory.BASKETBALL -> listOf(Color(0xFF6B2D16), Color(0xFF1F1622))
    SportCategory.BASEBALL -> listOf(Color(0xFF19355C), Color(0xFF281726))
    SportCategory.TENNIS -> listOf(Color(0xFF1D4F31), Color(0xFF2D3F1C))
    SportCategory.HOCKEY -> listOf(Color(0xFF123E56), Color(0xFF0D1B2A))
    SportCategory.MOTORSPORT -> listOf(Color(0xFF5A161D), Color(0xFF171923))
    SportCategory.COMBAT -> listOf(Color(0xFF4A1828), Color(0xFF14161E))
    SportCategory.GOLF -> listOf(Color(0xFF17492E), Color(0xFF0E261B))
    SportCategory.RUGBY -> listOf(Color(0xFF1A423A), Color(0xFF16202A))
    SportCategory.ALL -> listOf(Color(0xFF142847), Color(0xFF0C1422))
}

@Composable
fun PulseRemoteImage(
    url: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    category: SportCategory = SportCategory.ALL,
    useStadiumPhotoFallback: Boolean = false
) {
    val context = LocalContext.current
    val safeUrl = remember(url) { normalizeImageUrl(url) }
    val pulseColors = LocalPulseColors.current

    if (safeUrl == null) {
        SportArtworkFallback(
            category = category,
            contentDescription = contentDescription,
            useStadiumPhoto = useStadiumPhotoFallback,
            modifier = modifier
        )
        return
    }

    val request = remember(safeUrl, context) {
        ImageRequest.Builder(context)
            .data(safeUrl)
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        alignment = alignment,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pulseColors.cardElevated)
            )
        },
        error = {
            SportArtworkFallback(
                category = category,
                contentDescription = contentDescription,
                useStadiumPhoto = useStadiumPhotoFallback,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

@Composable
private fun SportArtworkFallback(
    category: SportCategory,
    contentDescription: String,
    useStadiumPhoto: Boolean,
    modifier: Modifier = Modifier
) {
    if (useStadiumPhoto) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_stadium_1796566971017),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .background(Brush.linearGradient(sportFallbackGradient(category))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIconFor(category),
                contentDescription = contentDescription,
                modifier = Modifier.size(30.dp),
                tint = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

/**
 * Portrait image aligned at `Alignment.TopCenter` so athlete heads and faces are never clipped.
 */
@Composable
fun PulsePortraitImage(
    url: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackTint: Color = MaterialTheme.colorScheme.primary
) {
    val context = LocalContext.current
    val safeUrl = remember(url) { normalizeImageUrl(url) }
    if (safeUrl == null) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = contentDescription,
            tint = fallbackTint,
            modifier = modifier.padding(6.dp)
        )
        return
    }
    val request = remember(safeUrl, context) {
        ImageRequest.Builder(context)
            .data(safeUrl)
            .crossfade(true)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        error = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = fallbackTint
                )
            }
        }
    )
}

/**
 * Team crest / shield badge image using `ContentScale.Fit` without aggressive circular cropping
 * so rectangular flags and wide crests remain crisp and undistorted.
 */
@Composable
fun PulseBadgeImage(
    url: String?,
    contentDescription: String,
    fallbackText: String? = null,
    fallbackTint: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val safeUrl = remember(url) { normalizeImageUrl(url) }
    if (safeUrl == null) {
        BadgeFallback(fallbackText, fallbackTint)
        return
    }
    val request = remember(safeUrl, context) {
        ImageRequest.Builder(context)
            .data(safeUrl)
            .crossfade(true)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        loading = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BadgeFallback(fallbackText, fallbackTint)
            }
        },
        error = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BadgeFallback(fallbackText, fallbackTint)
            }
        }
    )
}

@Composable
private fun BadgeFallback(fallbackText: String?, fallbackTint: Color) {
    if (!fallbackText.isNullOrBlank()) {
        Text(
            text = fallbackText.take(3),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = fallbackTint
        )
    }
}
