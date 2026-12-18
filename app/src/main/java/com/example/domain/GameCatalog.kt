package com.example.domain

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

object GameCatalog {

    val tanks: List<TankDefinition> = listOf(
        TankDefinition(
            id = 1,
            name = "Vanguard MK-I",
            roleTag = "BALANCED",
            description = "Reliable tactical battle tank with balanced armor and Aegis Shield.",
            baseHp = 140f,
            baseSpeed = 165f,
            baseDamage = 28f,
            fireCooldownSec = 0.42f,
            projectileSpeed = 460f,
            specialAbility = SpecialAbilityType.OVERDRIVE_SHIELD,
            hullStyle = HullStyle.STANDARD,
            primaryColor = Color(0xFF4D6B53),
            accentColor = Color(0xFFF59E0B),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 0
        ),
        TankDefinition(
            id = 2,
            name = "Sandstorm Striker",
            roleTag = "RAPID",
            description = "High-mobility skirmisher engineered for swift flanking maneuvers.",
            baseHp = 125f,
            baseSpeed = 205f,
            baseDamage = 24f,
            fireCooldownSec = 0.30f,
            projectileSpeed = 510f,
            specialAbility = SpecialAbilityType.NITRO_RAM,
            hullStyle = HullStyle.BUGGY,
            primaryColor = Color(0xFFB45309),
            accentColor = Color(0xFFFDE047),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 800
        ),
        TankDefinition(
            id = 3,
            name = "Frostbite Rail",
            roleTag = "PRECISION",
            description = "Long-barrel marksman tank firing high-velocity armor bolts.",
            baseHp = 135f,
            baseSpeed = 158f,
            baseDamage = 44f,
            fireCooldownSec = 0.56f,
            projectileSpeed = 620f,
            specialAbility = SpecialAbilityType.CRYO_NOVA,
            hullStyle = HullStyle.SNIPER,
            primaryColor = Color(0xFF0369A1),
            accentColor = Color(0xFF7DD3FC),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 1600
        ),
        TankDefinition(
            id = 4,
            name = "Volcano Bruiser",
            roleTag = "HEAVY",
            description = "Reinforced assault chassis built to break fortified lines.",
            baseHp = 210f,
            baseSpeed = 140f,
            baseDamage = 38f,
            fireCooldownSec = 0.48f,
            projectileSpeed = 430f,
            specialAbility = SpecialAbilityType.CLUSTER_BARRAGE,
            hullStyle = HullStyle.HEAVY,
            primaryColor = Color(0xFF991B1B),
            accentColor = Color(0xFFFB923C),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 2800
        ),
        TankDefinition(
            id = 5,
            name = "Volt Arc-9",
            roleTag = "ENERGY",
            description = "Experimental arc-coil tank unleashing rapid electric discharges.",
            baseHp = 175f,
            baseSpeed = 175f,
            baseDamage = 35f,
            fireCooldownSec = 0.36f,
            projectileSpeed = 540f,
            specialAbility = SpecialAbilityType.TESLA_ARC,
            hullStyle = HullStyle.COIL,
            primaryColor = Color(0xFF0F766E),
            accentColor = Color(0xFF2DD4BF),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 4200
        ),
        TankDefinition(
            id = 6,
            name = "Pulse Laser X",
            roleTag = "ION TECH",
            description = "Futuristic twin-capacitor hull equipped with a piercing Ion Beam.",
            baseHp = 185f,
            baseSpeed = 182f,
            baseDamage = 46f,
            fireCooldownSec = 0.38f,
            projectileSpeed = 660f,
            specialAbility = SpecialAbilityType.LASER_BEAM,
            hullStyle = HullStyle.LASER,
            primaryColor = Color(0xFF4338CA),
            accentColor = Color(0xFF38BDF8),
            unlockCurrency = CurrencyType.DIAMONDS,
            unlockCost = 65
        ),
        TankDefinition(
            id = 7,
            name = "Medic Bastion",
            roleTag = "SUSTAIN",
            description = "Field-repair armored cruiser with self-healing nano-emitters.",
            baseHp = 240f,
            baseSpeed = 154f,
            baseDamage = 40f,
            fireCooldownSec = 0.40f,
            projectileSpeed = 480f,
            specialAbility = SpecialAbilityType.REPAIR_PULSE,
            hullStyle = HullStyle.SUPPORT,
            primaryColor = Color(0xFF15803D),
            accentColor = Color(0xFF86EFAC),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 6500
        ),
        TankDefinition(
            id = 8,
            name = "Shadow Phantom",
            roleTag = "STEALTH",
            description = "Stealth-angled hull with high rate of fire and EMP disruption.",
            baseHp = 205f,
            baseSpeed = 212f,
            baseDamage = 48f,
            fireCooldownSec = 0.31f,
            projectileSpeed = 590f,
            specialAbility = SpecialAbilityType.EMP_BLAST,
            hullStyle = HullStyle.STEALTH,
            primaryColor = Color(0xFF334155),
            accentColor = Color(0xFFA855F7),
            unlockCurrency = CurrencyType.DIAMONDS,
            unlockCost = 110
        ),
        TankDefinition(
            id = 9,
            name = "Apex Predator",
            roleTag = "COMMAND",
            description = "Elite siege platform calling precision sky strikes onto enemy waves.",
            baseHp = 275f,
            baseSpeed = 178f,
            baseDamage = 58f,
            fireCooldownSec = 0.34f,
            projectileSpeed = 610f,
            specialAbility = SpecialAbilityType.ORBITAL_STRIKE,
            hullStyle = HullStyle.APEX,
            primaryColor = Color(0xFF7C2D12),
            accentColor = Color(0xFFFBBF24),
            unlockCurrency = CurrencyType.COINS,
            unlockCost = 9500
        ),
        TankDefinition(
            id = 10,
            name = "Titan Sovereign",
            roleTag = "ULTIMATE",
            description = "Apex super-heavy command dreadnought with Titan Fortress mode.",
            baseHp = 340f,
            baseSpeed = 185f,
            baseDamage = 68f,
            fireCooldownSec = 0.30f,
            projectileSpeed = 650f,
            specialAbility = SpecialAbilityType.TITAN_FORTRESS,
            hullStyle = HullStyle.TITAN,
            primaryColor = Color(0xFF1E293B),
            accentColor = Color(0xFFF59E0B),
            unlockCurrency = CurrencyType.DIAMONDS,
            unlockCost = 180
        )
    )

    val skins: List<TankSkin> = listOf(
        TankSkin(
            id = "default",
            name = "Factory Steel",
            primaryTint = Color(0xFF4D6B53),
            secondaryTint = Color(0xFF2B3A2F),
            accentTint = Color(0xFFF59E0B),
            currency = CurrencyType.COINS,
            price = 0
        ),
        TankSkin(
            id = "desert_viper",
            name = "Desert Viper",
            primaryTint = Color(0xFFC28E4C),
            secondaryTint = Color(0xFF7C5329),
            accentTint = Color(0xFFFDE047),
            currency = CurrencyType.COINS,
            price = 600
        ),
        TankSkin(
            id = "arctic_frost",
            name = "Arctic Frost",
            primaryTint = Color(0xFF64748B),
            secondaryTint = Color(0xFFCBD5E1),
            accentTint = Color(0xFF38BDF8),
            currency = CurrencyType.COINS,
            price = 900
        ),
        TankSkin(
            id = "carbon_stealth",
            name = "Carbon Stealth",
            primaryTint = Color(0xFF1E293B),
            secondaryTint = Color(0xFF0F172A),
            accentTint = Color(0xFFA855F7),
            currency = CurrencyType.DIAMONDS,
            price = 35
        ),
        TankSkin(
            id = "crimson_guard",
            name = "Crimson Guard",
            primaryTint = Color(0xFF991B1B),
            secondaryTint = Color(0xFF450A0A),
            accentTint = Color(0xFFFB923C),
            currency = CurrencyType.COINS,
            price = 1800
        ),
        TankSkin(
            id = "gold_commander",
            name = "Gold Commander",
            primaryTint = Color(0xFFD97706),
            secondaryTint = Color(0xFF78350F),
            accentTint = Color(0xFFFEF08A),
            currency = CurrencyType.DIAMONDS,
            price = 80
        )
    )

    val dailyRewards: List<DailyRewardItem> = listOf(
        DailyRewardItem(day = 1, title = "Supply Crate", coins = 250, diamonds = 0),
        DailyRewardItem(day = 2, title = "Ammo Cache", coins = 500, diamonds = 0),
        DailyRewardItem(day = 3, title = "Crystal Shard", coins = 0, diamonds = 15),
        DailyRewardItem(day = 4, title = "War Chest", coins = 1000, diamonds = 0),
        DailyRewardItem(day = 5, title = "Special Armory", coins = 1500, diamonds = 15, isSpecial = true),
        DailyRewardItem(day = 6, title = "Diamond Vault", coins = 0, diamonds = 35),
        DailyRewardItem(day = 7, title = "Commander Jackpot", coins = 3000, diamonds = 75, isPremium = true)
    )

    val shopOffers: List<ShopPackOffer> = listOf(
        ShopPackOffer(
            id = "coins_small",
            title = "Coin Pouch",
            subtitle = "1,200 Battle Coins",
            grantCoins = 1200,
            grantDiamonds = 0,
            costCurrency = CurrencyType.DIAMONDS,
            costAmount = 10
        ),
        ShopPackOffer(
            id = "coins_large",
            title = "Armored Vault",
            subtitle = "4,500 Battle Coins",
            grantCoins = 4500,
            grantDiamonds = 0,
            costCurrency = CurrencyType.DIAMONDS,
            costAmount = 30,
            badge = "+50% VALUE"
        ),
        ShopPackOffer(
            id = "diamonds_bundle",
            title = "Diamond Exchange",
            subtitle = "25 Tactical Diamonds",
            grantCoins = 0,
            grantDiamonds = 25,
            costCurrency = CurrencyType.COINS,
            costAmount = 2000
        ),
        ShopPackOffer(
            id = "starter_offer",
            title = "Vanguard Bundle",
            subtitle = "3,000 Coins + 20 Diamonds",
            grantCoins = 3000,
            grantDiamonds = 20,
            costCurrency = CurrencyType.DIAMONDS,
            costAmount = 25,
            badge = "HOT OFFER"
        ),
        ShopPackOffer(
            id = "commander_offer",
            title = "Warlord Crate",
            subtitle = "10,000 Coins + 15 Diamonds",
            grantCoins = 10000,
            grantDiamonds = 15,
            costCurrency = CurrencyType.DIAMONDS,
            costAmount = 60,
            badge = "BEST DEAL"
        )
    )

    // 28 rich achievements covering every progression axis
    val achievements: List<AchievementDefinition> = listOf(
        AchievementDefinition(1, "First Victory", "Complete your very first campaign mission.", "CAMPAIGN", 1, 200, 5),
        AchievementDefinition(2, "Tank Commander", "Unlock 3 distinct battle tanks in the Garage.", "GARAGE", 3, 400, 10),
        AchievementDefinition(3, "10 Missions Completed", "Complete 10 campaign missions.", "CAMPAIGN", 10, 500, 10),
        AchievementDefinition(4, "25 Missions Completed", "Complete 25 campaign missions.", "CAMPAIGN", 25, 1000, 20),
        AchievementDefinition(5, "50 Missions Completed", "Complete 50 campaign missions.", "CAMPAIGN", 50, 2000, 35),
        AchievementDefinition(6, "100 Missions Completed", "Conquer all 100 campaign missions!", "CAMPAIGN", 100, 5000, 100),
        AchievementDefinition(7, "Coin Collector", "Accumulate 5,000 total coins earned.", "ECONOMY", 5000, 500, 10),
        AchievementDefinition(8, "Upgrade Master", "Upgrade any tank attribute to level 5.", "GARAGE", 5, 600, 15),
        AchievementDefinition(9, "Perfect Mission", "Earn a 3-star rating on any mission.", "SKILL", 1, 300, 5),
        AchievementDefinition(10, "World Explorer", "Unlock all 5 campaign worlds.", "CAMPAIGN", 5, 1500, 30),
        AchievementDefinition(11, "Rookie Gunner", "Destroy 25 enemy tanks.", "COMBAT", 25, 250, 5),
        AchievementDefinition(12, "Armored Ace", "Destroy 100 enemy tanks.", "COMBAT", 100, 600, 12),
        AchievementDefinition(13, "Steel Legend", "Destroy 350 enemy tanks.", "COMBAT", 350, 1500, 25),
        AchievementDefinition(14, "Titan Slayer", "Destroy 750 enemy tanks.", "COMBAT", 750, 3000, 50),
        AchievementDefinition(15, "Green Valley Hero", "Complete all 20 missions in World 1.", "WORLD", 20, 800, 15),
        AchievementDefinition(16, "Desert Conqueror", "Complete all 20 missions in World 2.", "WORLD", 20, 1200, 20),
        AchievementDefinition(17, "Frost Breaker", "Complete all 20 missions in World 3.", "WORLD", 20, 1600, 25),
        AchievementDefinition(18, "Factory Liberator", "Complete all 20 missions in World 4.", "WORLD", 20, 2200, 35),
        AchievementDefinition(19, "Fortress Champion", "Complete all 20 missions in World 5.", "WORLD", 20, 3500, 60),
        AchievementDefinition(20, "Star Hunter", "Collect 50 campaign stars.", "SKILL", 50, 750, 15),
        AchievementDefinition(21, "Constellation", "Collect 150 campaign stars.", "SKILL", 150, 1800, 35),
        AchievementDefinition(22, "Supreme Perfection", "Collect 250 campaign stars.", "SKILL", 250, 3500, 75),
        AchievementDefinition(23, "Halfway Fleet", "Unlock 5 tanks in the Garage.", "GARAGE", 5, 900, 20),
        AchievementDefinition(24, "Full Arsenal", "Unlock all 10 tanks in the Garage.", "GARAGE", 10, 3000, 80),
        AchievementDefinition(25, "Maxed Out", "Upgrade any tank attribute to max level 10.", "GARAGE", 10, 1500, 35),
        AchievementDefinition(26, "Skin Collector", "Unlock 3 custom tank skins.", "GARAGE", 3, 600, 15),
        AchievementDefinition(27, "Tycoon", "Accumulate 25,000 total coins earned.", "ECONOMY", 25000, 2000, 40),
        AchievementDefinition(28, "Loyal Defender", "Claim 3 daily rewards.", "LOYALTY", 3, 500, 15)
    )

    fun tankById(id: Int): TankDefinition = tanks.firstOrNull { it.id == id } ?: tanks.first()

    fun skinById(id: String): TankSkin = skins.firstOrNull { it.id == id } ?: skins.first()

    fun upgradeCostCoins(currentLevel: Int): Int = 180 + (currentLevel * currentLevel * 95)

    fun effectiveHp(tank: TankDefinition, healthLevel: Int): Float =
        (tank.baseHp * (1f + (healthLevel - 1) * 0.14f)).roundToInt().toFloat()

    fun effectiveSpeed(tank: TankDefinition, speedLevel: Int): Float =
        tank.baseSpeed * (1f + (speedLevel - 1) * 0.06f)

    fun effectiveDamage(tank: TankDefinition, abilityLevel: Int): Float =
        tank.baseDamage * (1f + (abilityLevel - 1) * 0.11f)

    fun effectiveSpecialCooldown(tank: TankDefinition, abilityLevel: Int): Float =
        (tank.specialAbility.cooldownSec * (1f - (abilityLevel - 1) * 0.045f)).coerceAtLeast(4.0f)

    fun xpForNextLevel(level: Int): Int = 250 + (level - 1) * 180
}
