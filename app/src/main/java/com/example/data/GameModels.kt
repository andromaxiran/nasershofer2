package com.example.data

enum class GameScreen {
    MAIN_MENU,
    MARKETPLACE,
    GARAGE,
    STORY,
    SETTINGS,
    BAZAAR_SHOP,
    LEADERBOARD,
    GAMEPLAY
}

enum class GraphicsQuality(val titleFa: String, val tier: Int) {
    LOW("اقتصادی", 0),
    MEDIUM("متعادل", 1),
    HIGH("بالا", 2),
    ULTRA("فوق‌العاده", 3)
}

enum class DrivePhase {
    APPROACHING_PICKUP,
    LOADING,
    HAULING,
    UNLOADING,
    COMPLETED,
    FAILED
}

enum class CameraMode(val titleFa: String) {
    CHASE("تعقیب"),
    CINEMATIC("سینمایی"),
    CABIN("کابین"),
    INSPECTION("بازرسی بار")
}

enum class GearMode(val label: String) {
    DRIVE("D"),
    NEUTRAL("N"),
    REVERSE("R")
}

enum class CargoType(val titleFa: String, val unitDescFa: String) {
    SAND("شن طلایی", "کمپرسی شن نرم ساختمانی"),
    GRAVEL("مصالح و بیس", "سنگ‌ریزه جاده‌سازی"),
    STEEL("تیرآهن و فولاد", "پروفیل سنگین ذوب‌آهن"),
    CEMENT("سیمان ممتاز", "پالت‌های سیمان صادراتی"),
    CONTAINER("کانتینر ۴۰ فوت", "بار پلمپ‌شده بندرعباس"),
    CONSTRUCTION("تجهیزات عمرانی", "میکسر و ژنراتور پروژه"),
    AGRICULTURAL("محصولات کشاورزی", "جعبه پرتقال و هندوانه"),
    TIMBER("الوار جنگلی", "چوب‌بری شمال"),
    MACHINERY("ماشین‌آلات صنعتی", "توربین و موتور صنعتی")
}

enum class RouteBiome(
    val titleFa: String,
    val skyTop: Int,
    val skyMid: Int,
    val skyHorizon: Int,
    val fogColor: Int,
    val terrainColor: Int,
    val terrainAltColor: Int,
    val mountainColor: Int,
    val sunDirX: Float,
    val sunDirY: Float,
    val sunDirZ: Float,
    val sunColor: Int,
    val ambientColor: Int
) {
    ZAGROS_PASS(
        titleFa = "گردنه زاگرس",
        skyTop = 0xFF282046.toInt(),
        skyMid = 0xFF9E4B3B.toInt(),
        skyHorizon = 0xFFFFB454.toInt(),
        fogColor = 0xFFE89B5A.toInt(),
        terrainColor = 0xFFC68A56.toInt(),
        terrainAltColor = 0xFF9E613B.toInt(),
        mountainColor = 0xFF8B4F3E.toInt(),
        sunDirX = -0.58f, sunDirY = 0.28f, sunDirZ = 0.76f,
        sunColor = 0xFFFFD180.toInt(),
        ambientColor = 0xFF5D4B63.toInt()
    ),
    KAVIR_DESERT(
        titleFa = "بزرگراه کویر",
        skyTop = 0xFF1F547C.toInt(),
        skyMid = 0xFF5D9FC7.toInt(),
        skyHorizon = 0xFFF7D59C.toInt(),
        fogColor = 0xFFEDD09F.toInt(),
        terrainColor = 0xFFD9AE6E.toInt(),
        terrainAltColor = 0xFFBC8A49.toInt(),
        mountainColor = 0xFFA47A5B.toInt(),
        sunDirX = 0.45f, sunDirY = 0.56f, sunDirZ = 0.69f,
        sunColor = 0xFFFFF0C2.toInt(),
        ambientColor = 0xFF5B6D82.toInt()
    ),
    ISFAHAN_TERMINAL(
        titleFa = "ترمینال اصفهان",
        skyTop = 0xFF25345E.toInt(),
        skyMid = 0xFF6B7BA1.toInt(),
        skyHorizon = 0xFFF4B678.toInt(),
        fogColor = 0xFFDDA87B.toInt(),
        terrainColor = 0xFFB89B74.toInt(),
        terrainAltColor = 0xFF8E7C64.toInt(),
        mountainColor = 0xFF7B675E.toInt(),
        sunDirX = -0.4f, sunDirY = 0.42f, sunDirZ = 0.81f,
        sunColor = 0xFFFFE0A3.toInt(),
        ambientColor = 0xFF555972.toInt()
    ),
    SHIRAZ_VILLAGE(
        titleFa = "جاده روستایی شیراز",
        skyTop = 0xFF2A4F78.toInt(),
        skyMid = 0xFF72A7C4.toInt(),
        skyHorizon = 0xFFFFDAB0.toInt(),
        fogColor = 0xFFEBC99E.toInt(),
        terrainColor = 0xFF859956.toInt(),
        terrainAltColor = 0xFFB0935A.toInt(),
        mountainColor = 0xFF766F58.toInt(),
        sunDirX = 0.52f, sunDirY = 0.46f, sunDirZ = 0.72f,
        sunColor = 0xFFFFEAB5.toInt(),
        ambientColor = 0xFF52666B.toInt()
    ),
    CASPIAN_FOREST(
        titleFa = "جاده جنگلی شمال",
        skyTop = 0xFF1D4159.toInt(),
        skyMid = 0xFF5B8C99.toInt(),
        skyHorizon = 0xFFD7E8DD.toInt(),
        fogColor = 0xFFAEC8C2.toInt(),
        terrainColor = 0xFF477244.toInt(),
        terrainAltColor = 0xFF335733.toInt(),
        mountainColor = 0xFF3D5E56.toInt(),
        sunDirX = -0.35f, sunDirY = 0.62f, sunDirZ = 0.70f,
        sunColor = 0xFFF2F8E1.toInt(),
        ambientColor = 0xFF4B696E.toInt()
    )
}

enum class NaserMood(val labelFa: String) {
    HAPPY("سرحال"),
    LAUGHING("خنده‌رو"),
    PROUD("مغرور"),
    WORRIED("نگران"),
    ANGRY("عصبانی")
}

data class CargoContract(
    val id: String,
    val titleFa: String,
    val cargoType: CargoType,
    val originFa: String,
    val destinationFa: String,
    val biome: RouteBiome,
    val routeLengthMeters: Float,
    val weightTons: Int,
    val rewardTomans: Int,
    val timeLimitSec: Int,
    val difficultyStars: Int,
    val comedyIntroFa: String
)

data class TruckLivery(
    val id: String,
    val nameFa: String,
    val primaryColorHex: Int,
    val stripeColorHex: Int,
    val priceTomans: Int,
    val metallic: Float = 0.85f,
    val roughness: Float = 0.16f,
    val flakeIntensity: Float = 0.80f
)

enum class UpgradeType(val titleFa: String, val descFa: String, val baseCost: Int) {
    ENGINE("موتور و توربو", "قدرت کشش و حداکثر سرعت", 850000),
    BRAKES("ترمز بادی", "توقف نرم و ایمن در سرازیری", 650000),
    SUSPENSION("سیستم تعلیق", "پایداری و محافظت از بار", 750000),
    FUEL_TANK("باک اضافی", "ظرفیت سوخت و مصرف بهینه", 600000)
}

data class NaserDialogue(
    val textFa: String,
    val mood: NaserMood,
    val speakerNameFa: String = "ناصر شوفر",
    val isMechanic: Boolean = false,
    val isRahman: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class StorySlide(
    val chapterTitleFa: String,
    val sceneImageIndex: Int, // 0 = Khavar Benz Naser scene, 1 = Terminal dispatch scene
    val speakerFa: String,
    val roleBadgeFa: String,
    val dialogueFa: String,
    val isRahman: Boolean = false
)

data class BazaarProduct(
    val sku: String,
    val titleFa: String,
    val subtitleFa: String,
    val priceLabelFa: String,
    val bonusTomans: Int,
    val isConsumable: Boolean,
    val isFeatured: Boolean = false,
    val badgeFa: String? = null
)

data class PlayerProgress(
    val moneyTomans: Int = 1500000,
    val xp: Int = 120,
    val completedContractIds: Set<String> = emptySet(),
    val ownedLiveryIds: Set<String> = setOf("saffron_classic"),
    val activeLiveryId: String = "saffron_classic",
    val engineLevel: Int = 1,
    val brakesLevel: Int = 1,
    val suspensionLevel: Int = 1,
    val fuelLevel: Int = 1,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val steeringWheelMode: Boolean = false,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.LOW,
    val reflectionsEnabled: Boolean = false,
    val targetFps: Int = 60,
    val cameraFovDeg: Int = 56,
    val sfxVolume: Float = 0.85f,
    val voiceVolume: Float = 1.0f,
    val musicVolume: Float = 0.55f,
    val autoShuffleMusic: Boolean = true,
    val steerSensitivity: Float = 1.0f,
    val vibrationEnabled: Boolean = true,
    val autoHeadlights: Boolean = true,
    val showFpsCounter: Boolean = false,
    val vipUnlocked: Boolean = false,
    val processedPurchaseTokens: Set<String> = emptySet(),
    val totalDeliveries: Int = 0,
    val totalDistanceMeters: Long = 0L,
    val totalEarnedTomans: Long = 0L,
    val bestDeliveryPayout: Int = 0,
    val bestDeliveryIntegrityPct: Int = 0,
    val fastestDeliverySec: Int = 0,
    val cleanDeliveries: Int = 0,
    val totalStarsEarned: Int = 0,
    val bestScore: Int = 0,
    val routeBestTimes: Map<String, Int> = emptyMap(),
    val routeBestStars: Map<String, Int> = emptyMap()
) {
    val level: Int get() = (xp / 250) + 1
    val xpInLevel: Float get() = (xp % 250) / 250f
    val leaderboardScore: Int
        get() = xp +
            (totalStarsEarned * 120) +
            (cleanDeliveries * 180) +
            (totalDistanceMeters / 250L).toInt() +
            (completedContractIds.size * 150)

    fun levelFor(type: UpgradeType): Int = when (type) {
        UpgradeType.ENGINE -> engineLevel
        UpgradeType.BRAKES -> brakesLevel
        UpgradeType.SUSPENSION -> suspensionLevel
        UpgradeType.FUEL_TANK -> fuelLevel
    }

    fun upgradeCost(type: UpgradeType): Int {
        val lvl = levelFor(type)
        return type.baseCost * lvl
    }
}

data class DeliverySummary(
    val contractTitleFa: String,
    val baseReward: Int,
    val integrityBonus: Int,
    val speedBonus: Int,
    val fineDeducted: Int,
    val totalEarned: Int,
    val xpGained: Int,
    val stars: Int,
    val cargoIntegrityPct: Int,
    val verdictFa: String
)

data class LeaderboardEntry(
    val id: String,
    val driverNameFa: String,
    val titleFa: String,
    val score: Int,
    val deliveries: Int,
    val level: Int,
    val isCurrentPlayer: Boolean = false
)

data class HudTelemetry(
    val speedKmh: Int = 0,
    val rpmRatio: Float = 0.2f,
    val gearNumber: Int = 1,
    val gearMode: GearMode = GearMode.DRIVE,
    val fuelPct: Float = 1f,
    val cargoIntegrityPct: Float = 1f,
    val truckHealthPct: Float = 1f,
    val distanceRemainingMeters: Int = 0,
    val routeProgress: Float = 0f,
    val elapsedSec: Int = 0,
    val timeRemainingSec: Int = 240,
    val headlightsOn: Boolean = true,
    val inPickupZone: Boolean = false,
    val inDeliveryZone: Boolean = false,
    val inFuelZone: Boolean = false,
    val nearPoliceCheckpoint: Boolean = false,
    val loadingProgress: Float = 0f,
    val phase: DrivePhase = DrivePhase.APPROACHING_PICKUP,
    val cameraMode: CameraMode = CameraMode.CHASE
)

data class GameUiState(
    val screen: GameScreen = GameScreen.MAIN_MENU,
    val progress: PlayerProgress = PlayerProgress(),
    val contracts: List<CargoContract> = emptyList(),
    val selectedContract: CargoContract? = null,
    val activeBiome: RouteBiome = RouteBiome.ZAGROS_PASS,
    val hud: HudTelemetry = HudTelemetry(),
    val dialogue: NaserDialogue? = null,
    val policeFineAlertFa: String? = null,
    val isPaused: Boolean = false,
    val deliverySummary: DeliverySummary? = null,
    val failReasonFa: String? = null,
    val selectedRouteFilter: RouteBiome? = null,
    val garageTab: Int = 0,
    val currentTrackNameFa: String = "",
    val measuredFps: Int = 60,
    val settingsReturnScreen: GameScreen = GameScreen.MAIN_MENU,
    val billingStatusFa: String = "آماده اتصال به کافه‌بازار",
    val billingConnected: Boolean = false,
    val billingKeyConfigured: Boolean = false,
    val billingBusySku: String? = null,
    val billingNoticeFa: String? = null,
    val billingNoticeIsError: Boolean = false
)
