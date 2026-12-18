package com.example.model

enum class BodyStyle {
    WEDGE_V12,
    MID_ENGINE_GT,
    HYPER_TEARDROP,
    TRACK_WING,
    MUSCLE_COUPE
}

enum class RacingTrack(
    val displayName: String,
    val subtitle: String,
    val environmentType: Int // 0=City, 1=Mountain, 2=Forest, 3=Coastal
) {
    CITY_HIGHWAY("Neo Metro Highway", "Neon skyline & multi-lane expressway", 0),
    MOUNTAIN_PASS("Alpine Ridge Pass", "Snow-capped peaks & cliffside bends", 1),
    FOREST_EXPRESSWAY("Emerald Redwood", "Towering pines & misty woodland curves", 2),
    COASTAL_SUNSET("Pacific Coastway", "Ocean horizon & palm-lined asphalt", 3)
}

enum class TimeOfDay(val displayName: String) {
    DAY("Daylight"),
    NIGHT("Midnight")
}

enum class WeatherType(val displayName: String) {
    CLEAR("Clear"),
    RAIN("Storm Rain"),
    FOG("Dense Fog")
}

enum class DifficultyLevel(
    val displayName: String,
    val trafficDensity: Float,
    val trafficSpeedMultiplier: Float,
    val coinMultiplier: Float,
    val description: String
) {
    ROOKIE("Rookie", 0.65f, 0.85f, 1.0f, "Smooth cruising & light traffic"),
    PRO("Pro", 1.0f, 1.05f, 1.5f, "Fast lanes & denser overtaking"),
    APEX_LEGEND("Apex Legend", 1.45f, 1.25f, 2.5f, "Extreme speed & oncoming hazards")
}

enum class CameraMode(val displayName: String) {
    THIRD_PERSON("Chase Cam"),
    FIRST_PERSON("Cockpit Cam")
}

enum class RimFinish(val displayName: String, val colorHex: Long) {
    CHROME("Diamond Chrome", 0xFFDCE4EE),
    SATIN_BLACK("Satin Carbon", 0xFF1F242D),
    RACE_GOLD("Forged Gold", 0xFFE6B84C),
    TITANIUM("Brushed Titanium", 0xFF8C96A5)
}

data class PaintColor(
    val id: String,
    val name: String,
    val hex: Long,
    val metallic: Float = 0.85f
)

data class Supercar(
    val id: String,
    val name: String,
    val brand: String,
    val tagline: String,
    val priceCoins: Int,
    val baseTopSpeedKmh: Int,
    val baseAcceleration: Float, // 0..100 scale
    val baseHandling: Float,     // 0..100 scale
    val baseNitro: Float,        // 0..100 scale
    val bodyStyle: BodyStyle,
    val defaultPaintId: String,
    val hasRearWing: Boolean,
    val hasRacingStripe: Boolean,
    val exhaustCount: Int
)

data class CarCustomization(
    val carId: String,
    val isUnlocked: Boolean,
    val paintId: String,
    val rimFinish: RimFinish,
    val engineLevel: Int,   // 1..5
    val handlingLevel: Int, // 1..5
    val nitroLevel: Int     // 1..5
)

data class ControlInput(
    val leftPressed: Boolean = false,
    val rightPressed: Boolean = false,
    val accelPressed: Boolean = false,
    val brakePressed: Boolean = false,
    val nitroPressed: Boolean = false
)

data class HudTelemetry(
    val speedKmh: Int = 0,
    val rpmNormalized: Float = 0.15f,
    val gear: Int = 1,
    val distanceMeters: Float = 0f,
    val score: Int = 0,
    val coinsCollected: Int = 0,
    val nearMisses: Int = 0,
    val comboMultiplier: Int = 1,
    val nitroAmount: Float = 1.0f, // 0f..1f
    val shieldHealth: Int = 3,
    val maxShieldHealth: Int = 3,
    val isNitroActive: Boolean = false,
    val nearMissPopupText: String? = null,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false
)

object GameCatalog {
    val paintColors: List<PaintColor> = listOf(
        PaintColor("rosso_corsa", "Rosso Corsa", 0xFFD91E2A, 0.8f),
        PaintColor("giallo_orion", "Giallo Orion", 0xFFF5B700, 0.85f),
        PaintColor("french_blue", "French Racing Blue", 0xFF0077E6, 0.9f),
        PaintColor("verde_mantis", "Verde Mantis", 0xFF4CD924, 0.88f),
        PaintColor("papaya_spark", "Papaya Spark", 0xFFFF621A, 0.9f),
        PaintColor("obsidian_carbon", "Obsidian Carbon", 0xFF1A1E26, 0.7f),
        PaintColor("pearl_white", "Glacier Pearl", 0xFFEFF4FA, 0.75f),
        PaintColor("midnight_purple", "Midnight Violet", 0xFF6B21A8, 0.92f),
        PaintColor("electric_cyan", "Hyper Cyan", 0xFF00D4FF, 0.92f),
        PaintColor("brushed_titanium", "Liquid Silver", 0xFFA2AEBD, 0.95f),
        PaintColor("emerald_gt", "British Emerald", 0xFF056847, 0.85f),
        PaintColor("rose_copper", "Copper Flame", 0xFFD45D3B, 0.9f)
    )

    val supercars: List<Supercar> = listOf(
        Supercar(
            id = "lamborghini_svj",
            name = "Aventador SVJ",
            brand = "Lamborghini",
            tagline = "Naturally aspirated V12 scissor-door apex weapon",
            priceCoins = 0,
            baseTopSpeedKmh = 350,
            baseAcceleration = 86f,
            baseHandling = 82f,
            baseNitro = 84f,
            bodyStyle = BodyStyle.WEDGE_V12,
            defaultPaintId = "verde_mantis",
            hasRearWing = true,
            hasRacingStripe = false,
            exhaustCount = 2
        ),
        Supercar(
            id = "ferrari_pista",
            name = "488 Pista",
            brand = "Ferrari",
            tagline = "Twin-turbo V8 track special with aerodynamic S-Duct",
            priceCoins = 1800,
            baseTopSpeedKmh = 342,
            baseAcceleration = 88f,
            baseHandling = 87f,
            baseNitro = 80f,
            bodyStyle = BodyStyle.MID_ENGINE_GT,
            defaultPaintId = "rosso_corsa",
            hasRearWing = false,
            hasRacingStripe = true,
            exhaustCount = 2
        ),
        Supercar(
            id = "porsche_gt3rs",
            name = "911 GT3 RS",
            brand = "Porsche",
            tagline = "High-revving flat-six precision with swan-neck downforce",
            priceCoins = 2600,
            baseTopSpeedKmh = 325,
            baseAcceleration = 84f,
            baseHandling = 95f,
            baseNitro = 82f,
            bodyStyle = BodyStyle.TRACK_WING,
            defaultPaintId = "pearl_white",
            hasRearWing = true,
            hasRacingStripe = true,
            exhaustCount = 2
        ),
        Supercar(
            id = "nissan_gtr",
            name = "GT-R Nismo",
            brand = "Nissan",
            tagline = "Twin-turbo AWD legend engineered for relentless grip",
            priceCoins = 3200,
            baseTopSpeedKmh = 330,
            baseAcceleration = 85f,
            baseHandling = 88f,
            baseNitro = 86f,
            bodyStyle = BodyStyle.MUSCLE_COUPE,
            defaultPaintId = "brushed_titanium",
            hasRearWing = true,
            hasRacingStripe = false,
            exhaustCount = 4
        ),
        Supercar(
            id = "mclaren_720s",
            name = "720S Spider",
            brand = "McLaren",
            tagline = "Carbon monocoque featherweight with teardrop aero",
            priceCoins = 4200,
            baseTopSpeedKmh = 348,
            baseAcceleration = 90f,
            baseHandling = 90f,
            baseNitro = 85f,
            bodyStyle = BodyStyle.HYPER_TEARDROP,
            defaultPaintId = "papaya_spark",
            hasRearWing = false,
            hasRacingStripe = false,
            exhaustCount = 2
        ),
        Supercar(
            id = "ford_gt_carbon",
            name = "GT Carbon Series",
            brand = "Ford",
            tagline = "Le Mans flying-buttress aerodynamics & EcoBoost V6",
            priceCoins = 5000,
            baseTopSpeedKmh = 347,
            baseAcceleration = 87f,
            baseHandling = 91f,
            baseNitro = 88f,
            bodyStyle = BodyStyle.MID_ENGINE_GT,
            defaultPaintId = "electric_cyan",
            hasRearWing = false,
            hasRacingStripe = true,
            exhaustCount = 2
        ),
        Supercar(
            id = "aston_valkyrie",
            name = "Valkyrie AMR",
            brand = "Aston Martin",
            tagline = "F1-inspired Venturi tunnels & 11,000 RPM screamer",
            priceCoins = 6500,
            baseTopSpeedKmh = 365,
            baseAcceleration = 93f,
            baseHandling = 94f,
            baseNitro = 90f,
            bodyStyle = BodyStyle.HYPER_TEARDROP,
            defaultPaintId = "emerald_gt",
            hasRearWing = true,
            hasRacingStripe = false,
            exhaustCount = 2
        ),
        Supercar(
            id = "pagani_huayra_r",
            name = "Huayra R",
            brand = "Pagani",
            tagline = "Bespoke carbo-titanium art with quad symphony exhaust",
            priceCoins = 8000,
            baseTopSpeedKmh = 372,
            baseAcceleration = 92f,
            baseHandling = 93f,
            baseNitro = 92f,
            bodyStyle = BodyStyle.TRACK_WING,
            defaultPaintId = "obsidian_carbon",
            hasRearWing = true,
            hasRacingStripe = true,
            exhaustCount = 4
        ),
        Supercar(
            id = "koenigsegg_jesko",
            name = "Jesko Absolut",
            brand = "Koenigsegg",
            tagline = "9-speed Light Speed Transmission built to break records",
            priceCoins = 10000,
            baseTopSpeedKmh = 415,
            baseAcceleration = 96f,
            baseHandling = 92f,
            baseNitro = 95f,
            bodyStyle = BodyStyle.WEDGE_V12,
            defaultPaintId = "giallo_orion",
            hasRearWing = true,
            hasRacingStripe = true,
            exhaustCount = 2
        ),
        Supercar(
            id = "bugatti_chiron_ss",
            name = "Chiron Super Sport",
            brand = "Bugatti",
            tagline = "Quad-turbo W16 1,600 HP hypercar royalty",
            priceCoins = 12500,
            baseTopSpeedKmh = 440,
            baseAcceleration = 99f,
            baseHandling = 94f,
            baseNitro = 98f,
            bodyStyle = BodyStyle.HYPER_TEARDROP,
            defaultPaintId = "french_blue",
            hasRearWing = false,
            hasRacingStripe = true,
            exhaustCount = 4
        )
    )

    fun getCarById(id: String): Supercar =
        supercars.find { it.id == id } ?: supercars.first()

    fun getPaintById(id: String): PaintColor =
        paintColors.find { it.id == id } ?: paintColors.first()
}
