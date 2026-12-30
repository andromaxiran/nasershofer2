package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.naserDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "naser_shoofer_prefs"
)

class GameRepository(private val context: Context) {

    private object Keys {
        val MONEY = intPreferencesKey("money_tomans")
        val XP = intPreferencesKey("xp")
        val COMPLETED = stringSetPreferencesKey("completed_contracts")
        val OWNED_LIVERIES = stringSetPreferencesKey("owned_liveries")
        val ACTIVE_LIVERY = stringPreferencesKey("active_livery")
        val ENGINE_LVL = intPreferencesKey("engine_lvl")
        val BRAKES_LVL = intPreferencesKey("brakes_lvl")
        val SUSP_LVL = intPreferencesKey("susp_lvl")
        val FUEL_LVL = intPreferencesKey("fuel_lvl")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val MUSIC_ON = booleanPreferencesKey("music_on")
        val WHEEL_MODE = booleanPreferencesKey("wheel_mode")
    }

    val progressFlow: Flow<PlayerProgress> = context.naserDataStore.data.map { prefs ->
        PlayerProgress(
            moneyTomans = prefs[Keys.MONEY] ?: 185000,
            xp = prefs[Keys.XP] ?: 120,
            completedContractIds = prefs[Keys.COMPLETED] ?: emptySet(),
            ownedLiveryIds = prefs[Keys.OWNED_LIVERIES] ?: setOf("saffron_classic"),
            activeLiveryId = prefs[Keys.ACTIVE_LIVERY] ?: "saffron_classic",
            engineLevel = prefs[Keys.ENGINE_LVL] ?: 1,
            brakesLevel = prefs[Keys.BRAKES_LVL] ?: 1,
            suspensionLevel = prefs[Keys.SUSP_LVL] ?: 1,
            fuelLevel = prefs[Keys.FUEL_LVL] ?: 1,
            soundEnabled = prefs[Keys.SOUND_ON] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ON] ?: true,
            steeringWheelMode = prefs[Keys.WHEEL_MODE] ?: false
        )
    }

    suspend fun saveProgress(progress: PlayerProgress) {
        context.naserDataStore.edit { prefs ->
            prefs[Keys.MONEY] = progress.moneyTomans
            prefs[Keys.XP] = progress.xp
            prefs[Keys.COMPLETED] = progress.completedContractIds
            prefs[Keys.OWNED_LIVERIES] = progress.ownedLiveryIds
            prefs[Keys.ACTIVE_LIVERY] = progress.activeLiveryId
            prefs[Keys.ENGINE_LVL] = progress.engineLevel
            prefs[Keys.BRAKES_LVL] = progress.brakesLevel
            prefs[Keys.SUSP_LVL] = progress.suspensionLevel
            prefs[Keys.FUEL_LVL] = progress.fuelLevel
            prefs[Keys.SOUND_ON] = progress.soundEnabled
            prefs[Keys.MUSIC_ON] = progress.musicEnabled
            prefs[Keys.WHEEL_MODE] = progress.steeringWheelMode
        }
    }
}
