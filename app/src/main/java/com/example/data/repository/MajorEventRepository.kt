package com.example.data.repository

import com.example.data.model.MajorEventDetail
import com.example.data.model.MajorSportsEvent
import com.example.data.model.SportCategory
import com.example.data.remote.CricketSourcesApiService
import com.example.data.remote.WikipediaApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class MajorEventRepository(
    private val wikiApi: WikipediaApiService = WikipediaApiService.create(),
    private val cricketSourcesApi: CricketSourcesApiService = CricketSourcesApiService.create()
) {
    private val cache = ConcurrentHashMap<String, MajorEventDetail>()

    suspend fun fetchEventDetail(event: MajorSportsEvent): MajorEventDetail = withContext(Dispatchers.IO) {
        cache[event.id]?.let { return@withContext it }

        val slug = event.wikiArticleTitle.trim().replace(" ", "_")

        val (summary, leagueExtra) = coroutineScope {
            val wikiJob = async { runCatching { wikiApi.getPageSummary(slug) }.getOrNull() }
            val sportsDbLeagueId = resolveSportsDbLeagueId(event)
            val dbJob = async {
                if (sportsDbLeagueId != null) {
                    runCatching { cricketSourcesApi.lookupLeague(sportsDbLeagueId).leagues?.firstOrNull() }.getOrNull()
                } else {
                    null
                }
            }
            wikiJob.await() to dbJob.await()
        }

        val wikiExtract = summary?.extract?.takeIf { it.isNotBlank() }
        val sportsDbDesc = leagueExtra?.strDescriptionEN
            ?.trim()
            ?.takeIf { it.length > 40 }
            ?.take(420)

        val liveOverview = buildString {
            if (!wikiExtract.isNullOrBlank()) {
                append(wikiExtract)
            } else {
                append("${event.title} (${event.editionNumber}) takes place in ${event.hostLocation} (${event.datesLabel}), featuring ${event.teamsScale}.")
            }
            if (!sportsDbDesc.isNullOrBlank() && (wikiExtract == null || !wikiExtract.contains(sportsDbDesc.take(40), ignoreCase = true))) {
                append("\n\nTheSportsDB Archive: ")
                append(sportsDbDesc)
                if (sportsDbDesc.length >= 420) append("...")
            }
        }

        val detail = MajorEventDetail(
            event = event,
            liveOverview = liveOverview,
            heroImageUrl = summary?.originalimage?.source?.takeIf { it.isNotBlank() }
                ?: summary?.thumbnail?.source?.takeIf { it.isNotBlank() }
                ?: leagueExtra?.strTrophy?.takeIf { it.isNotBlank() }
                ?: leagueExtra?.strBadge?.takeIf { it.isNotBlank() },
            wikiUrl = summary?.content_urls?.mobile?.page ?: summary?.content_urls?.desktop?.page
        )
        cache[event.id] = detail
        detail
    }

    private fun resolveSportsDbLeagueId(event: MajorSportsEvent): String? {
        if (event.category != SportCategory.CRICKET) return null
        return when (event.id) {
            "ipl_2027" -> "4460"
            "the_ashes_2027", "icc_wtc_2027" -> "4844"
            else -> null
        }
    }
}
