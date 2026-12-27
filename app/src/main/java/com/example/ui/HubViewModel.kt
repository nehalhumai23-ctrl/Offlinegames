package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.DailyChallenge
import com.example.data.Difficulty
import com.example.data.GameCatalog
import com.example.data.GameCategory
import com.example.data.GameDefinition
import com.example.data.HubTab
import com.example.data.LeaderboardEntry
import com.example.data.local.DailyProgressEntity
import com.example.data.local.GameHubDatabase
import com.example.data.local.GameHubRepository
import com.example.data.local.GameRecordEntity
import com.example.data.local.HubPreferences
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HubUiState(
    val activeTab: HubTab = HubTab.HOME,
    val selectedCategory: GameCategory? = null,
    val searchQuery: String = "",
    val searchCategoryFilter: GameCategory? = null,
    val activeGame: GameDefinition? = null,
    val activeProfile: PlayerProfileEntity? = null,
    val allProfiles: List<PlayerProfileEntity> = emptyList(),
    val recordsByGame: Map<String, GameRecordEntity> = emptyMap(),
    val recentlyPlayedGames: List<GameDefinition> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val dailyChallenges: List<DailyChallenge> = GameCatalog.dailyChallenges(),
    val dailyProgressMap: Map<String, DailyProgressEntity> = emptyMap(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val preferences: HubPreferences = HubPreferences(),
    val authMessage: String? = null,
    val authError: String? = null,
    val toastBanner: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class HubViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = GameHubDatabase.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    private val repository = GameHubRepository(database.gameHubDao(), prefsManager)
    val soundEngine = SoundEngine(application)

    private val _activeTab = MutableStateFlow(HubTab.HOME)
    private val _selectedCategory = MutableStateFlow<GameCategory?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _searchCategoryFilter = MutableStateFlow<GameCategory?>(null)
    private val _activeGame = MutableStateFlow<GameDefinition?>(null)
    private val _authMessage = MutableStateFlow<String?>(null)
    private val _authError = MutableStateFlow<String?>(null)
    private val _toastBanner = MutableStateFlow<String?>(null)

    private val prefsFlow = repository.preferences

    private val recordsFlow = prefsFlow.flatMapLatest { repository.observeRecords(it.activeProfileId) }
    private val favoritesFlow = prefsFlow.flatMapLatest { repository.observeFavorites(it.activeProfileId) }
    private val achievementsFlow = prefsFlow.flatMapLatest { repository.observeAchievements(it.activeProfileId) }
    private val dailyProgressFlow = prefsFlow.flatMapLatest { repository.observeDailyProgress(it.activeProfileId) }

    private data class NavSlice(
        val tab: HubTab,
        val category: GameCategory?,
        val query: String,
        val filter: GameCategory?,
        val activeGame: GameDefinition?
    )

    private data class DataSlice(
        val profiles: List<PlayerProfileEntity>,
        val records: List<GameRecordEntity>,
        val favIds: Set<String>,
        val achIds: Set<String>,
        val daily: Map<String, DailyProgressEntity>
    )

    private val navSlice = combine(
        _activeTab, _selectedCategory, _searchQuery, _searchCategoryFilter, _activeGame
    ) { tab, cat, q, f, game -> NavSlice(tab, cat, q, f, game) }

    private val dataSlice = combine(
        repository.allProfiles, recordsFlow, favoritesFlow, achievementsFlow, dailyProgressFlow
    ) { profiles, records, favs, achs, daily ->
        DataSlice(
            profiles = profiles,
            records = records,
            favIds = favs.map { it.gameId }.toSet(),
            achIds = achs.map { it.achievementId }.toSet(),
            daily = daily.associateBy { it.challengeId }
        )
    }

    val uiState: StateFlow<HubUiState> = combine(
        navSlice,
        dataSlice,
        repository.topScores,
        prefsFlow,
        combine(_authMessage, _authError, _toastBanner) { m, e, t -> Triple(m, e, t) }
    ) { nav, data, scores, prefs, messages ->
        soundEngine.soundEnabled = prefs.soundEnabled
        soundEngine.musicEnabled = prefs.musicEnabled
        soundEngine.hapticsEnabled = prefs.hapticsEnabled

        val activeProfile = data.profiles.firstOrNull { it.id == prefs.activeProfileId }
            ?: data.profiles.firstOrNull()
        val recentGames = data.records
            .sortedByDescending { it.lastPlayedAt }
            .mapNotNull { GameCatalog.byId[it.gameId] }
            .take(12)

        HubUiState(
            activeTab = nav.tab,
            selectedCategory = nav.category,
            searchQuery = nav.query,
            searchCategoryFilter = nav.filter,
            activeGame = nav.activeGame,
            activeProfile = activeProfile,
            allProfiles = data.profiles,
            recordsByGame = data.records.associateBy { it.gameId },
            recentlyPlayedGames = recentGames,
            favoriteIds = data.favIds,
            unlockedAchievementIds = data.achIds,
            dailyChallenges = GameCatalog.dailyChallenges(),
            dailyProgressMap = data.daily,
            leaderboard = repository.buildLeaderboardEntries(scores, prefs.activeProfileId),
            preferences = prefs,
            authMessage = messages.first,
            authError = messages.second,
            toastBanner = messages.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HubUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: HubTab) {
        soundEngine.playTap()
        _activeTab.value = tab
        if (tab != HubTab.CATEGORIES) _selectedCategory.value = null
    }

    fun openCategory(category: GameCategory?) {
        soundEngine.playTap()
        _selectedCategory.value = category
        _activeTab.value = HubTab.CATEGORIES
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchCategoryFilter(category: GameCategory?) {
        soundEngine.playTap()
        _searchCategoryFilter.value = if (_searchCategoryFilter.value == category) null else category
    }

    fun launchGame(game: GameDefinition) {
        soundEngine.playTap()
        soundEngine.vibrateLight()
        _activeGame.value = game
    }

    fun launchRandomGame(category: GameCategory? = null) {
        val pool = if (category != null) GameCatalog.gamesInCategory(category) else GameCatalog.allGames
        if (pool.isNotEmpty()) {
            val pick = pool.random()
            launchGame(pick)
        }
    }

    fun closeActiveGame() {
        soundEngine.playTap()
        soundEngine.setAmbientLoopActive(false)
        _activeGame.value = null
    }

    fun toggleFavorite(gameId: String) {
        val state = uiState.value
        val profileId = state.preferences.activeProfileId
        val isFav = state.favoriteIds.contains(gameId)
        soundEngine.playTap()
        soundEngine.vibrateLight()
        viewModelScope.launch {
            repository.toggleFavorite(profileId, gameId, isFav)
        }
    }

    fun submitGameScore(gameId: String, score: Int, difficulty: Difficulty, levelReached: Int = 1) {
        val profileId = uiState.value.preferences.activeProfileId
        viewModelScope.launch {
            val unlocked = repository.recordGameSession(profileId, gameId, score, difficulty, levelReached)
            if (unlocked.isNotEmpty()) {
                _toastBanner.value = "Achievement Unlocked: ${unlocked.first()}"
            }
        }
    }

    fun clearToast() {
        _toastBanner.value = null
    }

    fun clearAuthFeedback() {
        _authMessage.value = null
        _authError.value = null
    }

    fun registerLocalProfile(username: String, email: String, password: String) {
        clearAuthFeedback()
        viewModelScope.launch {
            repository.registerAccount(username, email, password)
                .onSuccess {
                    _authMessage.value = "Welcome, ${it.username}! Profile saved locally."
                    soundEngine.playWin()
                }
                .onFailure {
                    _authError.value = it.message ?: "Registration failed"
                    soundEngine.playFail()
                }
        }
    }

    fun loginLocalProfile(email: String, password: String) {
        clearAuthFeedback()
        viewModelScope.launch {
            repository.loginAccount(email, password)
                .onSuccess {
                    _authMessage.value = "Signed in as ${it.username}"
                    soundEngine.playWin()
                }
                .onFailure {
                    _authError.value = it.message ?: "Login failed"
                    soundEngine.playFail()
                }
        }
    }

    fun continueAsGuest() {
        clearAuthFeedback()
        viewModelScope.launch {
            repository.switchToGuest()
            _authMessage.value = "Switched to Guest Mode"
        }
    }

    fun switchToProfile(profileId: String) {
        clearAuthFeedback()
        viewModelScope.launch {
            repository.switchProfile(profileId)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMusicEnabled(enabled)
            if (!enabled) soundEngine.setAmbientLoopActive(false)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setDefaultDifficulty(difficulty: Difficulty) {
        viewModelScope.launch { repository.setDefaultDifficulty(difficulty) }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
