package com.example.data.repository

import com.example.data.model.MajorEventDetail
import com.example.data.model.MajorSportsEvent
import com.example.data.remote.WikipediaApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class MajorEventRepository(
    private val wikiApi: WikipediaApiService = WikipediaApiService.create()
) {
    private val cache = ConcurrentHashMap<String, MajorEventDetail>()

    suspend fun fetchEventDetail(event: MajorSportsEvent): MajorEventDetail = withContext(Dispatchers.IO) {
        cache[event.id]?.let { return@withContext it }

        val slug = event.wikiArticleTitle.trim().replace(" ", "_")
        val summary = runCatching { wikiApi.getPageSummary(slug) }.getOrNull()

        val liveOverview = summary?.extract?.takeIf { it.isNotBlank() }
            ?: "${event.title} (${event.editionNumber}) takes place in ${event.hostLocation} (${event.datesLabel}), featuring ${event.teamsScale}."

        val detail = MajorEventDetail(
            event = event,
            liveOverview = liveOverview,
            heroImageUrl = summary?.originalimage?.source?.takeIf { it.isNotBlank() }
                ?: summary?.thumbnail?.source?.takeIf { it.isNotBlank() },
            wikiUrl = summary?.content_urls?.mobile?.page ?: summary?.content_urls?.desktop?.page
        )
        cache[event.id] = detail
        detail
    }
}
