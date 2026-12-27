package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hubDataStore: DataStore<Preferences> by preferencesDataStore(name = "hub_preferences")

data class HubPreferences(
    val activeProfileId: String = "guest_local",
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val defaultDifficulty: Difficulty = Difficulty.MEDIUM
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
    }

    val preferencesFlow: Flow<HubPreferences> = context.hubDataStore.data.map { prefs ->
        val diffName = prefs[Keys.DEFAULT_DIFFICULTY] ?: Difficulty.MEDIUM.name
        HubPreferences(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "guest_local",
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultDifficulty = Difficulty.entries.firstOrNull { it.name == diffName } ?: Difficulty.MEDIUM
        )
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.hubDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.hubDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.hubDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.hubDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultDifficulty(difficulty: Difficulty) {
        context.hubDataStore.edit { it[Keys.DEFAULT_DIFFICULTY] = difficulty.name }
    }
}
