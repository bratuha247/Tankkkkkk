package com.example.domain

import androidx.compose.ui.graphics.Color

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    RU("ru", "Русский"),
    ES("es", "Español");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class GraphicsQuality {
    LOW, MEDIUM, HIGH
}

enum class WorldTheme(
    val id: Int,
    val groundPrimary: Color,
    val groundSecondary: Color,
    val accentColor: Color,
    val wallBrickColor: Color,
    val wallSteelColor: Color,
    val hazardColor: Color,
    val hazardType: HazardType
) {
    GREEN_VALLEY(
        id = 1,
        groundPrimary = Color(0xFF233828),
        groundSecondary = Color(0xFF1B2C1F),
        accentColor = Color(0xFF4ADE80),
        wallBrickColor = Color(0xFF8B5A3C),
        wallSteelColor = Color(0xFF475569),
        hazardColor = Color(0xFF3F2E21),
        hazardType = HazardType.MUD
    ),
    DESERT_STORM(
        id = 2,
        groundPrimary = Color(0xFF4A3B26),
        groundSecondary = Color(0xFF3C2F1D),
        accentColor = Color(0xFFFBBF24),
        wallBrickColor = Color(0xFFB47B44),
        wallSteelColor = Color(0xFF57534E),
        hazardColor = Color(0xFF78572A),
        hazardType = HazardType.QUICKSAND
    ),
    FROZEN_BATTLEFIELD(
        id = 3,
        groundPrimary = Color(0xFF1D3347),
        groundSecondary = Color(0xFF162738),
        accentColor = Color(0xFF38BDF8),
        wallBrickColor = Color(0xFF5B82A6),
        wallSteelColor = Color(0xFF64748B),
        hazardColor = Color(0xFF7DD3FC),
        hazardType = HazardType.ICE
    ),
    INDUSTRIAL_ZONE(
        id = 4,
        groundPrimary = Color(0xFF252A30),
        groundSecondary = Color(0xFF1C2026),
        accentColor = Color(0xFFFB923C),
        wallBrickColor = Color(0xFF9A5026),
        wallSteelColor = Color(0xFF334155),
        hazardColor = Color(0xFF65A30D),
        hazardType = HazardType.ACID
    ),
    DARK_FORTRESS(
        id = 5,
        groundPrimary = Color(0xFF1D1524),
        groundSecondary = Color(0xFF140F1A),
        accentColor = Color(0xFFF43F5E),
        wallBrickColor = Color(0xFF581C3E),
        wallSteelColor = Color(0xFF2E293A),
        hazardColor = Color(0xFFEA580C),
        hazardType = HazardType.LAVA
    );

    companion object {
        fun fromId(id: Int): WorldTheme = entries.firstOrNull { it.id == id } ?: GREEN_VALLEY
    }
}

enum class HazardType {
    MUD, QUICKSAND, ICE, ACID, LAVA
}

enum class TileType {
    EMPTY,
    WALL_BRICK,
    WALL_STEEL,
    CRATE_REPAIR,
    CRATE_AMMO,
    HAZARD,
    BASE_CORE
}

enum class MissionObjectiveType {
    ELIMINATE_ALL,
    BOSS_DUEL,
    BASE_DEFENSE,
    SURVIVAL,
    CONVOY_DESTROY
}

enum class EnemyTankArchetype(
    val baseHp: Float,
    val baseSpeed: Float,
    val baseDamage: Float,
    val fireIntervalSec: Float,
    val radius: Float,
    val bodyColor: Color,
    val accentColor: Color,
    val scoreValue: Int
) {
    SCOUT(55f, 155f, 11f, 1.35f, 17f, Color(0xFF991B1B), Color(0xFFFCA5A5), 100),
    BRUISER(115f, 92f, 20f, 1.7f, 21f, Color(0xFFB45309), Color(0xFFFCD34D), 175),
    SNIPER(75f, 82f, 28f, 2.2f, 18f, Color(0xFF6B21A8), Color(0xFFD8B4FE), 200),
    ARTILLERY(105f, 70f, 26f, 2.5f, 22f, Color(0xFF3F6212), Color(0xFFBEF264), 225),
    SHIELDED(155f, 85f, 19f, 1.65f, 22f, Color(0xFF155E75), Color(0xFF67E8F9), 260),
    BOSS(480f, 76f, 32f, 1.15f, 31f, Color(0xFF7F1D1D), Color(0xFFF59E0B), 750)
}

enum class SpecialAbilityType(
    val title: String,
    val description: String,
    val cooldownSec: Float
) {
    OVERDRIVE_SHIELD("Aegis Shield", "Generates an energy barrier absorbing incoming hits.", 9f),
    NITRO_RAM("Turbo Surge", "Boosts engine speed and rapid-fires kinetic shells.", 8f),
    CRYO_NOVA("Cryo Shockwave", "Blasts a frost ring that slows nearby enemies.", 10f),
    CLUSTER_BARRAGE("Cluster Salvo", "Launches 5 spread arcade shells in a fan.", 8.5f),
    TESLA_ARC("Tesla Pulse", "Zaps closest enemies with arc lightning.", 9.5f),
    LASER_BEAM("Ion Beam", "Fires a piercing high-energy arcade beam.", 10f),
    REPAIR_PULSE("Nano Repair", "Restores armor integrity mid-combat.", 11f),
    EMP_BLAST("EMP Overload", "Stuns nearby hostile turrets briefly.", 10f),
    ORBITAL_STRIKE("Sky Strike", "Drops explosive energy bursts around targets.", 11f),
    TITAN_FORTRESS("Titan Mode", "Combines heavy shield and triple cannon salvo.", 12f)
}

enum class HullStyle {
    STANDARD, BUGGY, SNIPER, HEAVY, COIL, LASER, SUPPORT, STEALTH, APEX, TITAN
}

enum class CurrencyType {
    COINS, DIAMONDS
}

data class TankDefinition(
    val id: Int,
    val name: String,
    val roleTag: String,
    val description: String,
    val baseHp: Float,
    val baseSpeed: Float,
    val baseDamage: Float,
    val fireCooldownSec: Float,
    val projectileSpeed: Float,
    val specialAbility: SpecialAbilityType,
    val hullStyle: HullStyle,
    val primaryColor: Color,
    val accentColor: Color,
    val unlockCurrency: CurrencyType,
    val unlockCost: Int
)

data class TankSkin(
    val id: String,
    val name: String,
    val primaryTint: Color,
    val secondaryTint: Color,
    val accentTint: Color,
    val currency: CurrencyType,
    val price: Int
)

data class EnemySpawnSpec(
    val archetype: EnemyTankArchetype,
    val col: Int,
    val row: Int,
    val waveDelaySec: Float = 0f
)

data class MissionDefinition(
    val missionId: Int,
    val worldId: Int,
    val indexInWorld: Int,
    val title: String,
    val objectiveType: MissionObjectiveType,
    val arenaCols: Int,
    val arenaRows: Int,
    val tiles: List<List<TileType>>,
    val playerSpawnCol: Int,
    val playerSpawnRow: Int,
    val enemySpawns: List<EnemySpawnSpec>,
    val difficultyMultiplier: Float,
    val targetDurationSec: Int,
    val threeStarTimeSec: Int,
    val coinReward: Int,
    val diamondReward: Int,
    val xpReward: Int
)

data class AchievementDefinition(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardDiamonds: Int
)

data class DailyRewardItem(
    val day: Int,
    val title: String,
    val coins: Int,
    val diamonds: Int,
    val isSpecial: Boolean = false,
    val isPremium: Boolean = false
)

data class ShopPackOffer(
    val id: String,
    val title: String,
    val subtitle: String,
    val grantCoins: Int,
    val grantDiamonds: Int,
    val costCurrency: CurrencyType,
    val costAmount: Int,
    val badge: String? = null
)
