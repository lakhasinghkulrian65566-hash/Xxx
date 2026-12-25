package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.BladeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dojo_prefs")

data class UserSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val selectedBlade: BladeStyle = BladeStyle.STEEL_KATANA,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val BLADE_STYLE = stringPreferencesKey("blade_style")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val bladeName = prefs[Keys.BLADE_STYLE] ?: BladeStyle.STEEL_KATANA.name
        val blade = BladeStyle.entries.firstOrNull { it.name == bladeName } ?: BladeStyle.STEEL_KATANA
        UserSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            selectedBlade = blade,
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSelectedBlade(blade: BladeStyle) {
        context.dataStore.edit { it[Keys.BLADE_STYLE] = blade.name }
    }
}
