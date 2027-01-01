package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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
        val ECONOMY_V2 = booleanPreferencesKey("economy_v2_migrated")

        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val REFLECTIONS_ON = booleanPreferencesKey("reflections_on")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val CAMERA_FOV = intPreferencesKey("camera_fov_deg")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val AUTO_SHUFFLE_MUSIC = booleanPreferencesKey("auto_shuffle_music")
        val STEER_SENSITIVITY = floatPreferencesKey("steer_sensitivity")
        val VIBRATION_ON = booleanPreferencesKey("vibration_on")
        val AUTO_HEADLIGHTS = booleanPreferencesKey("auto_headlights")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val VIP_UNLOCKED = booleanPreferencesKey("vip_unlocked")
        val PROCESSED_TOKENS = stringSetPreferencesKey("processed_purchase_tokens")

        val TOTAL_DELIVERIES = intPreferencesKey("total_deliveries")
        val TOTAL_DISTANCE_M = longPreferencesKey("total_distance_meters")
        val TOTAL_EARNED_TOMANS = longPreferencesKey("total_earned_tomans")
        val BEST_PAYOUT = intPreferencesKey("best_delivery_payout")
        val BEST_INTEGRITY = intPreferencesKey("best_delivery_integrity")
        val FASTEST_SEC = intPreferencesKey("fastest_delivery_sec")
        val CLEAN_DELIVERIES = intPreferencesKey("clean_deliveries")
        val TOTAL_STARS = intPreferencesKey("total_stars_earned")
        val BEST_SCORE = intPreferencesKey("best_score")
        val ROUTE_BEST_TIMES = stringSetPreferencesKey("route_best_times")
        val ROUTE_BEST_STARS = stringSetPreferencesKey("route_best_stars")
    }

    private fun decodeIntMap(entries: Set<String>?): Map<String, Int> {
        if (entries.isNullOrEmpty()) return emptyMap()
        val out = mutableMapOf<String, Int>()
        for (item in entries) {
            val idx = item.indexOf('=')
            if (idx > 0 && idx < item.length - 1) {
                val key = item.substring(0, idx)
                val value = item.substring(idx + 1).toIntOrNull()
                if (value != null) out[key] = value
            }
        }
        return out
    }

    private fun encodeIntMap(map: Map<String, Int>): Set<String> =
        map.entries.mapTo(mutableSetOf()) { "${it.key}=${it.value}" }

    val progressFlow: Flow<PlayerProgress> = context.naserDataStore.data.map { prefs ->
        val rawMoney = prefs[Keys.MONEY] ?: 1500000
        val migrated = prefs[Keys.ECONOMY_V2] ?: false
        val adjustedMoney = if (!migrated && rawMoney < 1000000) 1500000 else rawMoney
        val quality = prefs[Keys.GRAPHICS_QUALITY]?.let { name ->
            GraphicsQuality.entries.firstOrNull { it.name == name }
        } ?: GraphicsQuality.LOW
        PlayerProgress(
            moneyTomans = adjustedMoney,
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
            steeringWheelMode = prefs[Keys.WHEEL_MODE] ?: false,
            graphicsQuality = quality,
            reflectionsEnabled = prefs[Keys.REFLECTIONS_ON] ?: false,
            targetFps = (prefs[Keys.TARGET_FPS] ?: 60).let { if (it == 30) 30 else 60 },
            cameraFovDeg = (prefs[Keys.CAMERA_FOV] ?: 56).coerceIn(45, 72),
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            voiceVolume = (prefs[Keys.VOICE_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.55f).coerceIn(0f, 1f),
            autoShuffleMusic = prefs[Keys.AUTO_SHUFFLE_MUSIC] ?: true,
            steerSensitivity = (prefs[Keys.STEER_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.6f),
            vibrationEnabled = prefs[Keys.VIBRATION_ON] ?: true,
            autoHeadlights = prefs[Keys.AUTO_HEADLIGHTS] ?: true,
            showFpsCounter = prefs[Keys.SHOW_FPS] ?: false,
            vipUnlocked = prefs[Keys.VIP_UNLOCKED] ?: false,
            processedPurchaseTokens = prefs[Keys.PROCESSED_TOKENS] ?: emptySet(),
            totalDeliveries = prefs[Keys.TOTAL_DELIVERIES] ?: 0,
            totalDistanceMeters = prefs[Keys.TOTAL_DISTANCE_M] ?: 0L,
            totalEarnedTomans = prefs[Keys.TOTAL_EARNED_TOMANS] ?: 0L,
            bestDeliveryPayout = prefs[Keys.BEST_PAYOUT] ?: 0,
            bestDeliveryIntegrityPct = prefs[Keys.BEST_INTEGRITY] ?: 0,
            fastestDeliverySec = prefs[Keys.FASTEST_SEC] ?: 0,
            cleanDeliveries = prefs[Keys.CLEAN_DELIVERIES] ?: 0,
            totalStarsEarned = prefs[Keys.TOTAL_STARS] ?: 0,
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            routeBestTimes = decodeIntMap(prefs[Keys.ROUTE_BEST_TIMES]),
            routeBestStars = decodeIntMap(prefs[Keys.ROUTE_BEST_STARS])
        )
    }

    suspend fun saveProgress(progress: PlayerProgress) {
        context.naserDataStore.edit { prefs ->
            prefs[Keys.ECONOMY_V2] = true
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
            prefs[Keys.GRAPHICS_QUALITY] = progress.graphicsQuality.name
            prefs[Keys.REFLECTIONS_ON] = progress.reflectionsEnabled
            prefs[Keys.TARGET_FPS] = progress.targetFps
            prefs[Keys.CAMERA_FOV] = progress.cameraFovDeg
            prefs[Keys.SFX_VOLUME] = progress.sfxVolume
            prefs[Keys.VOICE_VOLUME] = progress.voiceVolume
            prefs[Keys.MUSIC_VOLUME] = progress.musicVolume
            prefs[Keys.AUTO_SHUFFLE_MUSIC] = progress.autoShuffleMusic
            prefs[Keys.STEER_SENSITIVITY] = progress.steerSensitivity
            prefs[Keys.VIBRATION_ON] = progress.vibrationEnabled
            prefs[Keys.AUTO_HEADLIGHTS] = progress.autoHeadlights
            prefs[Keys.SHOW_FPS] = progress.showFpsCounter
            prefs[Keys.VIP_UNLOCKED] = progress.vipUnlocked
            prefs[Keys.PROCESSED_TOKENS] = progress.processedPurchaseTokens
            prefs[Keys.TOTAL_DELIVERIES] = progress.totalDeliveries
            prefs[Keys.TOTAL_DISTANCE_M] = progress.totalDistanceMeters
            prefs[Keys.TOTAL_EARNED_TOMANS] = progress.totalEarnedTomans
            prefs[Keys.BEST_PAYOUT] = progress.bestDeliveryPayout
            prefs[Keys.BEST_INTEGRITY] = progress.bestDeliveryIntegrityPct
            prefs[Keys.FASTEST_SEC] = progress.fastestDeliverySec
            prefs[Keys.CLEAN_DELIVERIES] = progress.cleanDeliveries
            prefs[Keys.TOTAL_STARS] = progress.totalStarsEarned
            prefs[Keys.BEST_SCORE] = progress.bestScore
            prefs[Keys.ROUTE_BEST_TIMES] = encodeIntMap(progress.routeBestTimes)
            prefs[Keys.ROUTE_BEST_STARS] = encodeIntMap(progress.routeBestStars)
        }
    }

    suspend fun resetAll(defaults: PlayerProgress) {
        saveProgress(defaults)
    }
}
