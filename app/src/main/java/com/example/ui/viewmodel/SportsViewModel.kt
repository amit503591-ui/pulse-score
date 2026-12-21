package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserPreferences
import com.example.data.model.ApiEndpointHealth
import com.example.data.model.DateFilterOption
import com.example.data.model.MatchDetail
import com.example.data.model.MatchState
import com.example.data.model.MajorEventDetail
import com.example.data.model.MajorSportsEvent
import com.example.data.model.NewsArticle
import com.example.data.model.PlayerProfile
import com.example.data.model.PlayerSearchItem
import com.example.data.model.RadioPlayerState
import com.example.data.model.RadioStation
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.data.model.SportsLeague
import com.example.data.model.StreamLink
import com.example.data.model.TeamProfile
import com.example.data.model.TeamSearchItem
import com.example.data.repository.AppUpdateCheckResult
import com.example.data.repository.AppUpdateRepository
import com.example.data.repository.MajorEventRepository
import com.example.data.repository.MediaRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.SportsRepository
import com.example.data.repository.TeamRepository
import com.example.media.SportsRadioPlayer
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface PlayerProfileUiState {
    data object Idle : PlayerProfileUiState
    data class Loading(
        val playerName: String,
        val sportHint: String? = null,
        val portraitHint: String? = null
    ) : PlayerProfileUiState

    data class Success(val profile: PlayerProfile) : PlayerProfileUiState
    data class Error(val playerName: String, val message: String) : PlayerProfileUiState
}

sealed interface TeamProfileUiState {
    data object Idle : TeamProfileUiState
    data class Loading(val teamName: String) : TeamProfileUiState
    data class Success(val profile: TeamProfile) : TeamProfileUiState
    data class Error(val teamName: String, val message: String) : TeamProfileUiState
}

sealed interface MajorEventUiState {
    data object Idle : MajorEventUiState
    data class Loading(val event: MajorSportsEvent) : MajorEventUiState
    data class Success(val detail: MajorEventDetail) : MajorEventUiState
}

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class Checked(val result: AppUpdateCheckResult) : AppUpdateUiState
}

sealed interface MatchDetailUiState {
    data object Idle : MatchDetailUiState
    data class Loading(val previewEvent: SportEvent) : MatchDetailUiState
    data class Success(val detail: MatchDetail, val lastUpdated: String) : MatchDetailUiState
    data class Error(val previewEvent: SportEvent, val message: String) : MatchDetailUiState
}

data class PulseUiState(
    val selectedCategory: SportCategory = SportCategory.ALL,
    val selectedLeague: SportsLeague? = null, // null = All Pinned or All in Category
    val selectedDate: DateFilterOption = DateFilterOption.TODAY,
    val liveOnlyFilter: Boolean = false,
    val events: List<SportEvent> = emptyList(),
    val isLoadingScores: Boolean = true,
    val isRefreshingScores: Boolean = false,
    val scoresError: String? = null,
    val lastScoresSyncTime: String = "--:--:--",
    val endpointHealth: List<ApiEndpointHealth> = emptyList(),
    val secondsUntilNextSync: Int = 30,

    val selectedNewsCategory: SportCategory = SportCategory.ALL,
    val selectedNewsLeague: SportsLeague? = null, // null = All Sports Wire or All in News Category
    val newsSearchQuery: String = "",
    val articles: List<NewsArticle> = emptyList(),
    val isLoadingNews: Boolean = true,
    val isRefreshingNews: Boolean = false,
    val newsError: String? = null,
    val lastNewsSyncTime: String = "--:--:--",

    val matchDetailState: MatchDetailUiState = MatchDetailUiState.Idle,
    val selectedExploreTab: Int = 0,
    val selectedPlayerCategory: SportCategory = SportCategory.ALL,
    val playerSearchQuery: String = "",
    val playerSearchResults: List<PlayerSearchItem> = emptyList(),
    val isSearchingPlayers: Boolean = false,
    val playerProfileState: PlayerProfileUiState = PlayerProfileUiState.Idle,
    val teamSearchQuery: String = "",
    val teamSearchResults: List<TeamSearchItem> = emptyList(),
    val isSearchingTeams: Boolean = false,
    val teamProfileState: TeamProfileUiState = TeamProfileUiState.Idle,
    val majorEventState: MajorEventUiState = MajorEventUiState.Idle,
    val appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    val preferences: UserPreferences = UserPreferences(),

    val isRadioSheetVisible: Boolean = false,
    val selectedRadioTag: String = "sports",
    val radioStations: List<RadioStation> = emptyList(),
    val isLoadingRadio: Boolean = false,
    val radioError: String? = null,
    val radioPlayerState: RadioPlayerState = RadioPlayerState(),
    val activeStreamLink: StreamLink? = null
) {
    val displayedEvents: List<SportEvent>
        get() = if (liveOnlyFilter) {
            events.filter { it.state == MatchState.LIVE }
        } else {
            events
        }

    val liveCount: Int
        get() = events.count { it.state == MatchState.LIVE }

    val filteredArticles: List<NewsArticle>
        get() {
            val q = newsSearchQuery.trim()
            if (q.isEmpty()) return articles
            return articles.filter { article ->
                article.headline.contains(q, ignoreCase = true) ||
                    article.description.contains(q, ignoreCase = true) ||
                    article.league.displayName.contains(q, ignoreCase = true) ||
                    article.tags.any { it.contains(q, ignoreCase = true) }
            }
        }

    val savedArticleIds: Set<String>
        get() = preferences.savedArticles.map { it.id }.toSet()
}

class SportsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SportsRepository()
    private val playerRepository = PlayerRepository()
    private val teamRepository = TeamRepository()
    private val majorEventRepository = MajorEventRepository()
    private val appUpdateRepository = AppUpdateRepository()
    private val mediaRepository = MediaRepository()
    private val radioPlayer = SportsRadioPlayer(application.applicationContext)
    private val preferencesRepo = PreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(PulseUiState())
    val uiState: StateFlow<PulseUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var scoresFetchJob: Job? = null
    private var newsFetchJob: Job? = null
    private var detailPollingJob: Job? = null
    private var playerSearchJob: Job? = null
    private var playerProfileJob: Job? = null
    private var teamSearchJob: Job? = null
    private var teamProfileJob: Job? = null
    private var majorEventJob: Job? = null
    private var updateCheckJob: Job? = null
    private var radioLoadJob: Job? = null
    private var lastRadioQuery: String = ""
    private var activeDetailEvent: SportEvent? = null
    private var activePlayerRequest: Triple<String, String?, String?>? = null
    private var activeTeamRequest: Pair<Triple<String, String?, String?>, String?>? = null
    private var initialLoaded = false

    init {
        observePreferences()
        observeRadioPlayer()
        startAutoRefreshLoop()
    }

    private fun observeRadioPlayer() {
        viewModelScope.launch {
            radioPlayer.state.collect { playerState ->
                _uiState.update { it.copy(radioPlayerState = playerState) }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepo.userPreferencesFlow.collect { prefs ->
                val pinnedChanged = prefs.pinnedLeagueIds != _uiState.value.preferences.pinnedLeagueIds
                _uiState.update { state ->
                    state.copy(
                        preferences = prefs,
                        secondsUntilNextSync = if (!initialLoaded) prefs.refreshIntervalSeconds else state.secondsUntilNextSync
                    )
                }
                if (!initialLoaded || pinnedChanged) {
                    initialLoaded = true
                    refreshScores(silent = false)
                    refreshNews(silent = false)
                }
            }
        }
    }

    private fun startAutoRefreshLoop() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val state = _uiState.value
                if (!state.preferences.autoRefreshEnabled) {
                    continue
                }
                val nextTick = state.secondsUntilNextSync - 1
                if (nextTick <= 0) {
                    _uiState.update { it.copy(secondsUntilNextSync = it.preferences.refreshIntervalSeconds) }
                    refreshScores(silent = true)
                    // Refresh news quietly as well
                    refreshNews(silent = true)
                } else {
                    _uiState.update { it.copy(secondsUntilNextSync = nextTick) }
                }
            }
        }
    }

    private fun resolveTargetLeagues(
        selected: SportsLeague?,
        category: SportCategory = SportCategory.ALL
    ): List<SportsLeague> {
        if (selected != null) return listOf(selected)
        if (category != SportCategory.ALL) {
            return SportsLeague.entries.filter { it.category == category }
        }
        val pinnedIds = _uiState.value.preferences.pinnedLeagueIds
        return SportsLeague.entries.filter { it.id in pinnedIds }
            .ifEmpty { listOf(SportsLeague.IPL, SportsLeague.PREMIER_LEAGUE, SportsLeague.NBA, SportsLeague.MLB) }
    }

    fun selectSportCategory(category: SportCategory) {
        if (_uiState.value.selectedCategory == category && _uiState.value.selectedLeague == null) return
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedLeague = null,
                events = emptyList(),
                isLoadingScores = true,
                scoresError = null
            )
        }
        refreshScores(silent = false)
    }

    fun selectScoreLeague(league: SportsLeague?) {
        if (_uiState.value.selectedLeague == league) return
        _uiState.update {
            it.copy(
                selectedLeague = league,
                selectedCategory = league?.category ?: it.selectedCategory,
                events = emptyList(),
                isLoadingScores = true,
                scoresError = null
            )
        }
        refreshScores(silent = false)
    }

    fun selectDateFilter(option: DateFilterOption) {
        if (_uiState.value.selectedDate == option) return
        _uiState.update {
            it.copy(
                selectedDate = option,
                events = emptyList(),
                isLoadingScores = true,
                scoresError = null
            )
        }
        refreshScores(silent = false)
    }

    fun toggleLiveOnly() {
        _uiState.update { it.copy(liveOnlyFilter = !it.liveOnlyFilter) }
    }

    fun refreshScores(silent: Boolean = false) {
        scoresFetchJob?.cancel()
        scoresFetchJob = viewModelScope.launch {
            val current = _uiState.value
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isRefreshingScores = true,
                        isLoadingScores = it.events.isEmpty(),
                        scoresError = null
                    )
                }
            }
            val leagues = resolveTargetLeagues(current.selectedLeague, current.selectedCategory)
            val result = repository.fetchScoreboards(leagues, current.selectedDate)
            _uiState.update { state ->
                state.copy(
                    events = if (result.anySucceeded) result.events else state.events,
                    endpointHealth = result.health,
                    isLoadingScores = false,
                    isRefreshingScores = false,
                    scoresError = if (!result.anySucceeded) result.errorMessage else null,
                    lastScoresSyncTime = if (result.anySucceeded) result.fetchedAtFormatted else state.lastScoresSyncTime,
                    secondsUntilNextSync = state.preferences.refreshIntervalSeconds
                )
            }
        }
    }

    fun selectNewsCategory(category: SportCategory) {
        if (_uiState.value.selectedNewsCategory == category && _uiState.value.selectedNewsLeague == null) return
        _uiState.update {
            it.copy(
                selectedNewsCategory = category,
                selectedNewsLeague = null,
                articles = emptyList(),
                isLoadingNews = true,
                newsError = null
            )
        }
        refreshNews(silent = false)
    }

    fun selectNewsLeague(league: SportsLeague?) {
        if (_uiState.value.selectedNewsLeague == league) return
        _uiState.update {
            it.copy(
                selectedNewsLeague = league,
                selectedNewsCategory = league?.category ?: it.selectedNewsCategory,
                articles = emptyList(),
                isLoadingNews = true,
                newsError = null
            )
        }
        refreshNews(silent = false)
    }

    fun updateNewsSearchQuery(query: String) {
        _uiState.update { it.copy(newsSearchQuery = query) }
    }

    fun refreshNews(silent: Boolean = false) {
        newsFetchJob?.cancel()
        newsFetchJob = viewModelScope.launch {
            val current = _uiState.value
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isRefreshingNews = true,
                        isLoadingNews = it.articles.isEmpty(),
                        newsError = null
                    )
                }
            }
            val fetchAllSports = current.selectedNewsLeague == null && current.selectedNewsCategory == SportCategory.ALL
            val leagues = if (fetchAllSports) {
                emptyList()
            } else {
                resolveTargetLeagues(current.selectedNewsLeague, current.selectedNewsCategory)
            }
            val result = repository.fetchNews(
                leagues = leagues,
                includeAllSportsWire = fetchAllSports
            )
            _uiState.update { state ->
                state.copy(
                    articles = if (result.anySucceeded) result.articles else state.articles,
                    isLoadingNews = false,
                    isRefreshingNews = false,
                    newsError = if (!result.anySucceeded) result.errorMessage else null,
                    lastNewsSyncTime = if (result.anySucceeded) result.fetchedAtFormatted else state.lastNewsSyncTime
                )
            }
        }
    }

    fun openMatchDetail(event: SportEvent) {
        activeDetailEvent = event
        _uiState.update { it.copy(matchDetailState = MatchDetailUiState.Loading(event)) }
        fetchActiveMatchDetail(event)

        detailPollingJob?.cancel()
        detailPollingJob = viewModelScope.launch {
            while (isActive) {
                val intervalMs = (_uiState.value.preferences.refreshIntervalSeconds * 1000L).coerceAtLeast(15_000L)
                delay(intervalMs)
                val target = activeDetailEvent
                if (target != null && _uiState.value.preferences.autoRefreshEnabled) {
                    fetchActiveMatchDetail(target)
                }
            }
        }
    }

    fun refreshMatchDetail() {
        val target = activeDetailEvent ?: return
        fetchActiveMatchDetail(target)
    }

    fun closeMatchDetail() {
        activeDetailEvent = null
        detailPollingJob?.cancel()
        _uiState.update { it.copy(matchDetailState = MatchDetailUiState.Idle) }
    }

    private fun fetchActiveMatchDetail(event: SportEvent) {
        viewModelScope.launch {
            val result = repository.fetchMatchDetail(event)
            result.fold(
                onSuccess = { detail ->
                    activeDetailEvent = detail.event
                    val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                        .format(java.util.Date())
                    _uiState.update { state ->
                        val updatedList = state.events.map { existing ->
                            if (existing.id == detail.event.id) detail.event else existing
                        }
                        state.copy(
                            events = updatedList,
                            matchDetailState = MatchDetailUiState.Success(detail, timestamp)
                        )
                    }
                },
                onFailure = { error ->
                    val current = _uiState.value.matchDetailState
                    if (current !is MatchDetailUiState.Success) {
                        _uiState.update {
                            it.copy(
                                matchDetailState = MatchDetailUiState.Error(
                                    previewEvent = event,
                                    message = error.localizedMessage ?: "Failed to load match stats."
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    fun togglePinnedLeague(league: SportsLeague) {
        viewModelScope.launch {
            preferencesRepo.togglePinnedLeague(league.id)
        }
    }

    fun setAutoRefreshEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setAutoRefreshEnabled(enabled)
        }
    }

    fun setRefreshInterval(seconds: Int) {
        viewModelScope.launch {
            preferencesRepo.setRefreshInterval(seconds)
            _uiState.update { it.copy(secondsUntilNextSync = seconds) }
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepo.setThemePreference(preference)
        }
    }

    fun toggleDayNightMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        setThemePreference(next)
    }

    fun toggleSavedArticle(article: NewsArticle) {
        viewModelScope.launch {
            preferencesRepo.toggleSavedArticle(article)
        }
    }

    fun recordCricketScore(runs: Int) {
        viewModelScope.launch {
            preferencesRepo.recordCricketScore(runs)
        }
    }

    fun recordPenaltyScore(goals: Int) {
        viewModelScope.launch {
            preferencesRepo.recordPenaltyScore(goals)
        }
    }

    fun recordBasketballScore(points: Int) {
        viewModelScope.launch {
            preferencesRepo.recordBasketballScore(points)
        }
    }

    fun record2048Score(score: Int) {
        viewModelScope.launch {
            preferencesRepo.record2048Score(score)
        }
    }

    fun recordPuzzleMoves(moves: Int) {
        viewModelScope.launch {
            preferencesRepo.recordPuzzleMoves(moves)
        }
    }

    fun recordSudokuWin() {
        viewModelScope.launch {
            preferencesRepo.incrementSudokuWins()
        }
    }

    fun recordChessWin() {
        viewModelScope.launch {
            preferencesRepo.incrementChessWins()
        }
    }

    fun recordSolitaireWin() {
        viewModelScope.launch {
            preferencesRepo.incrementSolitaireWins()
        }
    }

    fun recordBlackjackWin() {
        viewModelScope.launch {
            preferencesRepo.incrementBlackjackWins()
        }
    }

    fun recordFreeCellWin() {
        viewModelScope.launch {
            preferencesRepo.incrementFreeCellWins()
        }
    }

    fun recordSpiderWin() {
        viewModelScope.launch {
            preferencesRepo.incrementSpiderWins()
        }
    }

    fun recordMinesweeperWin() {
        viewModelScope.launch {
            preferencesRepo.incrementMinesweeperWins()
        }
    }

    fun recordConnectFourWin() {
        viewModelScope.launch {
            preferencesRepo.incrementConnectFourWins()
        }
    }

    fun recordSnakeScore(score: Int) {
        viewModelScope.launch {
            preferencesRepo.recordSnakeBestScore(score)
        }
    }

    fun recordMemoryMoves(moves: Int) {
        viewModelScope.launch {
            preferencesRepo.recordMemoryBestMoves(moves)
        }
    }

    fun selectPlayerCategory(category: SportCategory) {
        _uiState.update { it.copy(selectedPlayerCategory = category) }
    }

    fun updatePlayerSearchQuery(query: String) {
        _uiState.update { it.copy(playerSearchQuery = query) }
        playerSearchJob?.cancel()
        val cleaned = query.trim()
        if (cleaned.length < 2) {
            _uiState.update {
                it.copy(
                    playerSearchResults = emptyList(),
                    isSearchingPlayers = false
                )
            }
            return
        }
        playerSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingPlayers = true) }
            delay(350L)
            val results = playerRepository.searchPlayers(cleaned)
            _uiState.update { state ->
                if (state.playerSearchQuery.trim() == cleaned) {
                    state.copy(
                        playerSearchResults = results,
                        isSearchingPlayers = false
                    )
                } else {
                    state
                }
            }
        }
    }

    fun openPlayerProfile(
        playerName: String,
        sportHint: String? = null,
        portraitHint: String? = null
    ) {
        val cleaned = playerName.trim()
        if (cleaned.isBlank()) return
        activePlayerRequest = Triple(cleaned, sportHint, portraitHint)
        playerProfileJob?.cancel()
        _uiState.update {
            it.copy(
                playerProfileState = PlayerProfileUiState.Loading(
                    playerName = cleaned,
                    sportHint = sportHint,
                    portraitHint = portraitHint
                )
            )
        }
        playerProfileJob = viewModelScope.launch {
            val result = playerRepository.fetchPlayerProfile(
                playerName = cleaned,
                sportHint = sportHint,
                portraitHint = portraitHint
            )
            result.fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(playerProfileState = PlayerProfileUiState.Success(profile))
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            playerProfileState = PlayerProfileUiState.Error(
                                playerName = cleaned,
                                message = err.localizedMessage
                                    ?: "Unable to load biography and achievements right now."
                            )
                        )
                    }
                }
            )
        }
    }

    fun retryPlayerProfile() {
        val req = activePlayerRequest ?: return
        openPlayerProfile(req.first, req.second, req.third)
    }

    fun closePlayerProfile() {
        playerProfileJob?.cancel()
        _uiState.update { it.copy(playerProfileState = PlayerProfileUiState.Idle) }
    }

    fun selectExploreTab(tab: Int) {
        _uiState.update { it.copy(selectedExploreTab = tab.coerceIn(0, 2)) }
    }

    fun updateTeamSearchQuery(query: String) {
        _uiState.update { it.copy(teamSearchQuery = query) }
        teamSearchJob?.cancel()
        val cleaned = query.trim()
        if (cleaned.length < 2) {
            _uiState.update {
                it.copy(teamSearchResults = emptyList(), isSearchingTeams = false)
            }
            return
        }
        teamSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingTeams = true) }
            delay(350L)
            val results = teamRepository.searchTeams(cleaned)
            _uiState.update { state ->
                if (state.teamSearchQuery.trim() == cleaned) {
                    state.copy(teamSearchResults = results, isSearchingTeams = false)
                } else {
                    state
                }
            }
        }
    }

    fun openTeamProfile(
        teamName: String,
        sportHint: String? = null,
        badgeHint: String? = null,
        liveRecordHint: String? = null
    ) {
        val cleaned = teamName.trim()
        if (cleaned.isBlank()) return
        activeTeamRequest = Triple(cleaned, sportHint, badgeHint) to liveRecordHint
        teamProfileJob?.cancel()
        _uiState.update {
            it.copy(teamProfileState = TeamProfileUiState.Loading(cleaned))
        }
        teamProfileJob = viewModelScope.launch {
            val result = teamRepository.fetchTeamProfile(
                teamName = cleaned,
                sportHint = sportHint,
                badgeHint = badgeHint,
                liveRecordHint = liveRecordHint
            )
            result.fold(
                onSuccess = { profile ->
                    _uiState.update { it.copy(teamProfileState = TeamProfileUiState.Success(profile)) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            teamProfileState = TeamProfileUiState.Error(
                                teamName = cleaned,
                                message = err.localizedMessage ?: "Unable to load team history right now."
                            )
                        )
                    }
                }
            )
        }
    }

    fun retryTeamProfile() {
        val req = activeTeamRequest ?: return
        openTeamProfile(req.first.first, req.first.second, req.first.third, req.second)
    }

    fun closeTeamProfile() {
        teamProfileJob?.cancel()
        _uiState.update { it.copy(teamProfileState = TeamProfileUiState.Idle) }
    }

    fun openMajorEvent(event: MajorSportsEvent) {
        majorEventJob?.cancel()
        _uiState.update { it.copy(majorEventState = MajorEventUiState.Loading(event)) }
        majorEventJob = viewModelScope.launch {
            val detail = majorEventRepository.fetchEventDetail(event)
            _uiState.update { it.copy(majorEventState = MajorEventUiState.Success(detail)) }
        }
    }

    fun closeMajorEvent() {
        majorEventJob?.cancel()
        _uiState.update { it.copy(majorEventState = MajorEventUiState.Idle) }
    }

    fun checkForAppUpdates() {
        updateCheckJob?.cancel()
        _uiState.update { it.copy(appUpdateState = AppUpdateUiState.Checking) }
        updateCheckJob = viewModelScope.launch {
            val result = appUpdateRepository.checkForUpdate(BuildConfig.VERSION_NAME)
            _uiState.update { it.copy(appUpdateState = AppUpdateUiState.Checked(result)) }
        }
    }

    fun openRadioSheet(suggestedTag: String = "sports") {
        val tagToUse = suggestedTag.ifBlank { "sports" }
        val previousTag = _uiState.value.selectedRadioTag
        val hadStations = _uiState.value.radioStations.isNotEmpty()
        val shouldReload = !hadStations || previousTag != tagToUse || lastRadioQuery.isNotBlank()
        _uiState.update {
            it.copy(
                isRadioSheetVisible = true,
                selectedRadioTag = tagToUse,
                radioStations = if (previousTag != tagToUse) emptyList() else it.radioStations,
                radioError = if (shouldReload) null else it.radioError
            )
        }
        if (shouldReload) {
            lastRadioQuery = ""
            loadRadioStations(tag = tagToUse, query = "")
        }
    }

    fun closeRadioSheet() {
        _uiState.update { it.copy(isRadioSheetVisible = false) }
    }

    fun selectRadioTag(tag: String) {
        lastRadioQuery = ""
        _uiState.update {
            it.copy(
                selectedRadioTag = tag,
                radioStations = emptyList(),
                radioError = null
            )
        }
        loadRadioStations(tag = tag, query = "")
    }

    fun searchRadioStations(query: String) {
        radioLoadJob?.cancel()
        val cleaned = query.trim()
        lastRadioQuery = cleaned
        if (cleaned.isEmpty()) {
            loadRadioStations(tag = _uiState.value.selectedRadioTag, query = "")
            return
        }
        if (cleaned.length < 2) return
        radioLoadJob = viewModelScope.launch {
            delay(350L)
            loadRadioStations(tag = _uiState.value.selectedRadioTag, query = cleaned)
        }
    }

    fun retryRadioLoad() {
        loadRadioStations(tag = _uiState.value.selectedRadioTag, query = lastRadioQuery)
    }

    private fun loadRadioStations(tag: String, query: String) {
        radioLoadJob?.cancel()
        radioLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRadio = true, radioError = null) }
            val result = mediaRepository.fetchLiveSportsRadio(tag = tag, query = query)
            result.fold(
                onSuccess = { stations ->
                    _uiState.update {
                        it.copy(
                            radioStations = stations,
                            isLoadingRadio = false,
                            radioError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingRadio = false,
                            radioError = err.localizedMessage ?: "Unable to fetch live sports radio stations."
                        )
                    }
                }
            )
        }
    }

    fun playRadioStation(station: RadioStation) {
        radioPlayer.playStation(station)
    }

    fun toggleRadioPlayPause() {
        radioPlayer.togglePlayPause()
    }

    fun toggleRadioMute() {
        radioPlayer.toggleMute()
    }

    fun stopRadio() {
        radioPlayer.stop()
    }

    fun openInAppStream(link: StreamLink) {
        if (!MediaRepository.isValidHttpsStreamUrl(link.url)) return
        // Direct HTTPS audio files play far more reliably in the native radio player than WebView
        if (MediaRepository.isDirectAudioStreamUrl(link.url)) {
            playStreamAsRadio(link)
            return
        }
        // Pause radio cleanly if opening a video stream so audio doesn't overlap
        if (_uiState.value.radioPlayerState.isActive && link.isVideo) {
            radioPlayer.stop()
        }
        _uiState.update { it.copy(activeStreamLink = link, isRadioSheetVisible = false) }
    }

    fun playStreamAsRadio(link: StreamLink) {
        if (!MediaRepository.isValidHttpsStreamUrl(link.url)) return
        val audioStation = RadioStation(
            id = "stream_${link.url.hashCode()}",
            name = link.title.ifBlank { "Live Sports Audio" },
            country = link.provider.ifBlank { "Live Stream" },
            tags = listOf("live", "stream"),
            streamUrl = link.url,
            faviconUrl = null,
            bitrateKbps = 0,
            votes = 0
        )
        _uiState.update { it.copy(activeStreamLink = null) }
        radioPlayer.playStation(audioStation)
    }

    fun closeInAppStream() {
        _uiState.update { it.copy(activeStreamLink = null) }
    }

    override fun onCleared() {
        radioPlayer.release()
        super.onCleared()
    }
}
