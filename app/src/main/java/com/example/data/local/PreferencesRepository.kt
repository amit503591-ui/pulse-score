package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GameHighScores
import com.example.data.model.NewsArticle
import com.example.data.model.SportsLeague
import com.example.ui.theme.ThemePreference
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsescore_prefs")

data class SavedArticleRecord(
    val id: String,
    val leagueId: String,
    val headline: String,
    val description: String,
    val publishedIso: String,
    val relativeTime: String,
    val byline: String,
    val imageUrl: String?,
    val webUrl: String?,
    val tags: List<String>
)

data class UserPreferences(
    val pinnedLeagueIds: Set<String> = SportsLeague.defaultPinnedIds,
    val autoRefreshEnabled: Boolean = true,
    val refreshIntervalSeconds: Int = 30,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val savedArticles: List<NewsArticle> = emptyList(),
    val gameHighScores: GameHighScores = GameHighScores()
)

class PreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val savedArticlesType = Types.newParameterizedType(
        List::class.java,
        SavedArticleRecord::class.java
    )
    private val savedArticlesAdapter = moshi.adapter<List<SavedArticleRecord>>(savedArticlesType)

    private object Keys {
        val PINNED_LEAGUES = stringSetPreferencesKey("pinned_leagues")
        val AUTO_REFRESH_ENABLED = booleanPreferencesKey("auto_refresh_enabled")
        val REFRESH_INTERVAL_SEC = intPreferencesKey("refresh_interval_sec")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val SAVED_ARTICLES_JSON = stringPreferencesKey("saved_articles_json")
        val CRICKET_BEST = intPreferencesKey("game_cricket_best")
        val PENALTY_BEST = intPreferencesKey("game_penalty_best")
        val BASKETBALL_BEST = intPreferencesKey("game_basketball_best")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.pulseDataStore.data.map { prefs ->
        val pinned = prefs[Keys.PINNED_LEAGUES]?.takeIf { it.isNotEmpty() }
            ?: SportsLeague.defaultPinnedIds
        val autoRefresh = prefs[Keys.AUTO_REFRESH_ENABLED] ?: true
        val interval = (prefs[Keys.REFRESH_INTERVAL_SEC] ?: 30).coerceIn(15, 120)
        val theme = prefs[Keys.THEME_PREFERENCE]?.let { raw ->
            runCatching { ThemePreference.valueOf(raw) }.getOrDefault(ThemePreference.LIGHT)
        } ?: ThemePreference.LIGHT

        val savedJson = prefs[Keys.SAVED_ARTICLES_JSON]
        val savedArticles = if (!savedJson.isNullOrBlank()) {
            runCatching {
                savedArticlesAdapter.fromJson(savedJson).orEmpty().map { record ->
                    NewsArticle(
                        id = record.id,
                        league = SportsLeague.fromId(record.leagueId) ?: SportsLeague.NBA,
                        headline = record.headline,
                        description = record.description,
                        publishedIso = record.publishedIso,
                        relativeTime = record.relativeTime,
                        byline = record.byline,
                        imageUrl = record.imageUrl,
                        webUrl = record.webUrl,
                        tags = record.tags
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        UserPreferences(
            pinnedLeagueIds = pinned,
            autoRefreshEnabled = autoRefresh,
            refreshIntervalSeconds = interval,
            themePreference = theme,
            savedArticles = savedArticles,
            gameHighScores = GameHighScores(
                cricketBestRuns = prefs[Keys.CRICKET_BEST] ?: 0,
                penaltyBestGoals = prefs[Keys.PENALTY_BEST] ?: 0,
                basketballBestScore = prefs[Keys.BASKETBALL_BEST] ?: 0
            )
        )
    }

    suspend fun togglePinnedLeague(leagueId: String) {
        context.pulseDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_LEAGUES]?.toMutableSet()
                ?: SportsLeague.defaultPinnedIds.toMutableSet()
            if (current.contains(leagueId)) {
                if (current.size > 1) {
                    current.remove(leagueId)
                }
            } else {
                current.add(leagueId)
            }
            prefs[Keys.PINNED_LEAGUES] = current
        }
    }

    suspend fun setAutoRefreshEnabled(enabled: Boolean) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.AUTO_REFRESH_ENABLED] = enabled
        }
    }

    suspend fun setRefreshInterval(seconds: Int) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.REFRESH_INTERVAL_SEC] = seconds.coerceIn(15, 120)
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = preference.name
        }
    }

    suspend fun toggleSavedArticle(article: NewsArticle) {
        context.pulseDataStore.edit { prefs ->
            val existing = prefs[Keys.SAVED_ARTICLES_JSON]?.let { json ->
                runCatching { savedArticlesAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
            } ?: emptyList()

            val updated = if (existing.any { it.id == article.id }) {
                existing.filterNot { it.id == article.id }
            } else {
                listOf(
                    SavedArticleRecord(
                        id = article.id,
                        leagueId = article.league.id,
                        headline = article.headline,
                        description = article.description,
                        publishedIso = article.publishedIso,
                        relativeTime = article.relativeTime,
                        byline = article.byline,
                        imageUrl = article.imageUrl,
                        webUrl = article.webUrl,
                        tags = article.tags
                    )
                ) + existing.take(49)
            }
            prefs[Keys.SAVED_ARTICLES_JSON] = savedArticlesAdapter.toJson(updated)
        }
    }

    suspend fun recordCricketScore(runs: Int) {
        context.pulseDataStore.edit { prefs ->
            val current = prefs[Keys.CRICKET_BEST] ?: 0
            if (runs > current) prefs[Keys.CRICKET_BEST] = runs
        }
    }

    suspend fun recordPenaltyScore(goals: Int) {
        context.pulseDataStore.edit { prefs ->
            val current = prefs[Keys.PENALTY_BEST] ?: 0
            if (goals > current) prefs[Keys.PENALTY_BEST] = goals
        }
    }

    suspend fun recordBasketballScore(points: Int) {
        context.pulseDataStore.edit { prefs ->
            val current = prefs[Keys.BASKETBALL_BEST] ?: 0
            if (points > current) prefs[Keys.BASKETBALL_BEST] = points
        }
    }
}
