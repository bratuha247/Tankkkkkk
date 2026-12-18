package com.example.data

import com.example.data.local.AchievementEntity
import com.example.data.local.DailyRewardEntity
import com.example.data.local.GameDao
import com.example.data.local.MissionProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TankProgressEntity
import com.example.domain.CurrencyType
import com.example.domain.GameCatalog
import com.example.domain.MissionGenerator
import com.example.domain.ShopPackOffer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull

sealed class ActionResult {
    data object Success : ActionResult()
    data class Error(val reason: String) : ActionResult()
}

enum class UpgradeType {
    HEALTH, SPEED, ABILITY
}

class GameRepository(private val dao: GameDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().filterNotNull()
    val missionsFlow: Flow<List<MissionProgressEntity>> = dao.observeMissions()
    val tanksFlow: Flow<List<TankProgressEntity>> = dao.observeTanks()
    val achievementsFlow: Flow<List<AchievementEntity>> = dao.observeAchievements()
    val dailyRewardFlow: Flow<DailyRewardEntity> = dao.observeDailyReward().filterNotNull()

    suspend fun ensureInitialized() {
        val existingProfile = dao.getProfileOnce()
        val existingMissions = dao.getMissionsOnce()
        val existingTanks = dao.getTanksOnce()
        val existingAchievements = dao.getAchievementsOnce()
        val existingDaily = dao.getDailyRewardOnce()

        if (existingProfile == null ||
            existingMissions.size < 100 ||
            existingTanks.size < GameCatalog.tanks.size ||
            existingAchievements.size < GameCatalog.achievements.size ||
            existingDaily == null
        ) {
            dao.resetAllTables(
                profile = initialProfile(),
                missions = initialMissions(),
                tanks = initialTanks(),
                achievements = initialAchievements(),
                dailyReward = DailyRewardEntity()
            )
        }
    }

    suspend fun resetAllProgress() {
        dao.resetAllTables(
            profile = initialProfile(),
            missions = initialMissions(),
            tanks = initialTanks(),
            achievements = initialAchievements(),
            dailyReward = DailyRewardEntity()
        )
    }

    suspend fun selectTank(tankId: Int): ActionResult {
        val tank = dao.getTankOnce(tankId) ?: return ActionResult.Error("Tank not found")
        if (!tank.unlocked) return ActionResult.Error("Tank locked")
        val profile = dao.getProfileOnce() ?: return ActionResult.Error("Profile missing")
        dao.upsertProfile(profile.copy(selectedTankId = tankId))
        return ActionResult.Success
    }

    suspend fun unlockTank(tankId: Int): ActionResult {
        val def = GameCatalog.tankById(tankId)
        val tank = dao.getTankOnce(tankId) ?: return ActionResult.Error("Tank not found")
        if (tank.unlocked) return ActionResult.Success
        val profile = dao.getProfileOnce() ?: return ActionResult.Error("Profile missing")

        val updatedProfile = when (def.unlockCurrency) {
            CurrencyType.COINS -> {
                if (profile.coins < def.unlockCost) return ActionResult.Error("Insufficient coins")
                profile.copy(coins = profile.coins - def.unlockCost, selectedTankId = tankId)
            }
            CurrencyType.DIAMONDS -> {
                if (profile.diamonds < def.unlockCost) return ActionResult.Error("Insufficient diamonds")
                profile.copy(diamonds = profile.diamonds - def.unlockCost, selectedTankId = tankId)
            }
        }
        dao.upsertTank(tank.copy(unlocked = true))
        dao.upsertProfile(updatedProfile)
        evaluateAchievements()
        return ActionResult.Success
    }

    suspend fun unlockOrEquipSkin(tankId: Int, skinId: String): ActionResult {
        val skin = GameCatalog.skinById(skinId)
        val tank = dao.getTankOnce(tankId) ?: return ActionResult.Error("Tank not found")
        if (!tank.unlocked) return ActionResult.Error("Unlock tank first")
        val profile = dao.getProfileOnce() ?: return ActionResult.Error("Profile missing")

        val owned = tank.unlockedSkinSet()
        if (skinId in owned) {
            dao.upsertTank(tank.copy(selectedSkinId = skinId))
            return ActionResult.Success
        }

        val updatedProfile = when (skin.currency) {
            CurrencyType.COINS -> {
                if (profile.coins < skin.price) return ActionResult.Error("Insufficient coins")
                profile.copy(coins = profile.coins - skin.price)
            }
            CurrencyType.DIAMONDS -> {
                if (profile.diamonds < skin.price) return ActionResult.Error("Insufficient diamonds")
                profile.copy(diamonds = profile.diamonds - skin.price)
            }
        }
        val nextSkins = (owned + skinId).joinToString(",")
        dao.upsertTank(tank.copy(unlockedSkinsCsv = nextSkins, selectedSkinId = skinId))
        dao.upsertProfile(updatedProfile)
        evaluateAchievements()
        return ActionResult.Success
    }

    suspend fun upgradeTank(tankId: Int, type: UpgradeType): ActionResult {
        val tank = dao.getTankOnce(tankId) ?: return ActionResult.Error("Tank not found")
        if (!tank.unlocked) return ActionResult.Error("Tank locked")
        val currentLvl = when (type) {
            UpgradeType.HEALTH -> tank.healthLevel
            UpgradeType.SPEED -> tank.speedLevel
            UpgradeType.ABILITY -> tank.abilityLevel
        }
        if (currentLvl >= 10) return ActionResult.Error("Max level")
        val cost = GameCatalog.upgradeCostCoins(currentLvl)
        val profile = dao.getProfileOnce() ?: return ActionResult.Error("Profile missing")
        if (profile.coins < cost) return ActionResult.Error("Insufficient coins")

        val updatedTank = when (type) {
            UpgradeType.HEALTH -> tank.copy(healthLevel = currentLvl + 1)
            UpgradeType.SPEED -> tank.copy(speedLevel = currentLvl + 1)
            UpgradeType.ABILITY -> tank.copy(abilityLevel = currentLvl + 1)
        }
        dao.upsertTank(updatedTank)
        dao.upsertProfile(profile.copy(coins = profile.coins - cost))
        evaluateAchievements()
        return ActionResult.Success
    }

    suspend fun purchaseShopOffer(offer: ShopPackOffer): ActionResult {
        val profile = dao.getProfileOnce() ?: return ActionResult.Error("Profile missing")
        val afterCost = when (offer.costCurrency) {
            CurrencyType.COINS -> {
                if (profile.coins < offer.costAmount) return ActionResult.Error("Insufficient coins")
                profile.copy(coins = profile.coins - offer.costAmount)
            }
            CurrencyType.DIAMONDS -> {
                if (profile.diamonds < offer.costAmount) return ActionResult.Error("Insufficient diamonds")
                profile.copy(diamonds = profile.diamonds - offer.costAmount)
            }
        }
        val finalProfile = afterCost.copy(
            coins = afterCost.coins + offer.grantCoins,
            diamonds = afterCost.diamonds + offer.grantDiamonds,
            totalCoinsEarned = afterCost.totalCoinsEarned + offer.grantCoins
        )
        dao.upsertProfile(finalProfile)
        evaluateAchievements()
        return ActionResult.Success
    }

    suspend fun grantAdReward(coins: Int, diamonds: Int) {
        val profile = dao.getProfileOnce() ?: return
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + coins,
                diamonds = profile.diamonds + diamonds,
                totalCoinsEarned = profile.totalCoinsEarned + coins,
                adsWatchedCount = profile.adsWatchedCount + 1
            )
        )
        evaluateAchievements()
    }

    suspend fun recordAdReviveUsed() {
        val profile = dao.getProfileOnce() ?: return
        dao.upsertProfile(profile.copy(adsWatchedCount = profile.adsWatchedCount + 1))
    }

    suspend fun recordMissionOutcome(
        missionId: Int,
        victory: Boolean,
        starsEarned: Int,
        elapsedSec: Int,
        killsInBattle: Int,
        damageDealtInBattle: Long,
        coinsCollectedInBattle: Int
    ): BattleRewardSummary {
        val profile = dao.getProfileOnce() ?: initialProfile()
        val missionDef = MissionGenerator.getMission(missionId)
        val existingMission = dao.getMissionOnce(missionId)
            ?: MissionProgressEntity(missionId, missionDef.worldId, unlocked = true, completed = false, stars = 0, bestTimeSec = 0)

        var coinsGranted = coinsCollectedInBattle
        var diamondsGranted = 0
        var xpGranted = if (victory) missionDef.xpReward else (missionDef.xpReward / 4)

        if (victory) {
            val isFirstCompletion = !existingMission.completed
            coinsGranted += if (isFirstCompletion) missionDef.coinReward else (missionDef.coinReward * 0.45f).toInt()
            if (isFirstCompletion) {
                diamondsGranted = missionDef.diamondReward
            }

            val updatedMission = existingMission.copy(
                unlocked = true,
                completed = true,
                stars = maxOf(existingMission.stars, starsEarned.coerceIn(1, 3)),
                bestTimeSec = if (existingMission.bestTimeSec == 0) elapsedSec else minOf(existingMission.bestTimeSec, elapsedSec)
            )
            dao.upsertMission(updatedMission)

            if (missionId < 100) {
                val nextDef = MissionGenerator.getMission(missionId + 1)
                val nextMission = dao.getMissionOnce(missionId + 1)
                    ?: MissionProgressEntity(missionId + 1, nextDef.worldId, unlocked = true, completed = false, stars = 0, bestTimeSec = 0)
                if (!nextMission.unlocked) {
                    dao.upsertMission(nextMission.copy(unlocked = true))
                }
            }
        }

        // Level calculation
        var newXp = profile.xp + xpGranted
        var newLevel = profile.level
        while (newXp >= GameCatalog.xpForNextLevel(newLevel)) {
            newXp -= GameCatalog.xpForNextLevel(newLevel)
            newLevel += 1
        }

        val gainedPerfect = if (victory && starsEarned == 3 && existingMission.stars < 3) 1 else 0

        val updatedProfile = profile.copy(
            level = newLevel,
            xp = newXp,
            coins = profile.coins + coinsGranted,
            diamonds = profile.diamonds + diamondsGranted,
            totalKills = profile.totalKills + killsInBattle,
            totalWins = profile.totalWins + if (victory) 1 else 0,
            totalLosses = profile.totalLosses + if (!victory) 1 else 0,
            totalPlayTimeSec = profile.totalPlayTimeSec + elapsedSec.coerceAtLeast(1),
            totalCoinsEarned = profile.totalCoinsEarned + coinsGranted,
            totalDamageDealt = profile.totalDamageDealt + damageDealtInBattle,
            perfectMissionsCount = profile.perfectMissionsCount + gainedPerfect
        )
        dao.upsertProfile(updatedProfile)
        evaluateAchievements()

        return BattleRewardSummary(
            coinsEarned = coinsGranted,
            diamondsEarned = diamondsGranted,
            xpEarned = xpGranted,
            leveledUp = newLevel > profile.level,
            newLevel = newLevel
        )
    }

    suspend fun claimDailyReward(epochDay: Long, doubledByAd: Boolean = false): ActionResult {
        val daily = dao.getDailyRewardOnce() ?: DailyRewardEntity()
        if (daily.lastClaimEpochDay == epochDay) {
            return ActionResult.Error("Already claimed today")
        }
        val dayIndex = ((daily.currentDay - 1) % 7) + 1
        val item = GameCatalog.dailyRewards[dayIndex - 1]
        val multiplier = if (doubledByAd) 2 else 1
        val grantCoins = item.coins * multiplier
        val grantDiamonds = item.diamonds * multiplier

        val profile = dao.getProfileOnce() ?: initialProfile()
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + grantCoins,
                diamonds = profile.diamonds + grantDiamonds,
                totalCoinsEarned = profile.totalCoinsEarned + grantCoins,
                adsWatchedCount = profile.adsWatchedCount + if (doubledByAd) 1 else 0
            )
        )

        // Day 5 special bonus also unlocks Carbon Stealth skin on Tank 1 if not yet owned
        if (item.isSpecial) {
            val starterTank = dao.getTankOnce(1)
            if (starterTank != null && "carbon_stealth" !in starterTank.unlockedSkinSet()) {
                val updatedCsv = (starterTank.unlockedSkinSet() + "carbon_stealth").joinToString(",")
                dao.upsertTank(starterTank.copy(unlockedSkinsCsv = updatedCsv))
            }
        }

        val nextDay = if (dayIndex >= 7) 1 else dayIndex + 1
        dao.upsertDailyReward(
            daily.copy(
                currentDay = nextDay,
                lastClaimEpochDay = epochDay,
                totalClaimedCount = daily.totalClaimedCount + 1,
                adDoubledToday = doubledByAd
            )
        )
        evaluateAchievements()
        return ActionResult.Success
    }

    suspend fun claimAchievementReward(achievementId: Int): ActionResult {
        val entity = dao.getAchievementsOnce().firstOrNull { it.achievementId == achievementId }
            ?: return ActionResult.Error("Not found")
        if (!entity.unlocked || entity.rewardClaimed) {
            return ActionResult.Error("Cannot claim")
        }
        val def = GameCatalog.achievements.firstOrNull { it.id == achievementId }
            ?: return ActionResult.Error("Definition missing")
        val profile = dao.getProfileOnce() ?: return ActionResult.Error("Profile missing")

        dao.upsertAchievement(entity.copy(rewardClaimed = true))
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + def.rewardCoins,
                diamonds = profile.diamonds + def.rewardDiamonds,
                totalCoinsEarned = profile.totalCoinsEarned + def.rewardCoins
            )
        )
        evaluateAchievements()
        return ActionResult.Success
    }

    suspend fun evaluateAchievements() {
        val profile = dao.getProfileOnce() ?: return
        val missions = dao.getMissionsOnce()
        val tanks = dao.getTanksOnce()
        val daily = dao.getDailyRewardOnce() ?: DailyRewardEntity()
        val currentAchievements = dao.getAchievementsOnce().associateBy { it.achievementId }

        val completedMissions = missions.count { it.completed }
        val totalStars = missions.sumOf { it.stars }
        val unlockedTanks = tanks.count { it.unlocked }
        val maxUpgradeLevel = tanks.maxOfOrNull { maxOf(it.healthLevel, it.speedLevel, it.abilityLevel) } ?: 1
        val unlockedWorlds = missions.filter { it.unlocked }.map { it.worldId }.distinct().size
        val distinctSkinsUnlocked = tanks.flatMap { it.unlockedSkinSet() }.distinct().size
        val worldCompletedCounts = (1..5).associateWith { w -> missions.count { it.worldId == w && it.completed } }

        val updated = GameCatalog.achievements.map { def ->
            val existing = currentAchievements[def.id] ?: AchievementEntity(def.id, 0, unlocked = false, rewardClaimed = false)
            val progress = when (def.id) {
                1, 3, 4, 5, 6 -> completedMissions
                2, 23, 24 -> unlockedTanks
                7, 27 -> profile.totalCoinsEarned.toInt().coerceAtMost(def.target)
                8, 25 -> maxUpgradeLevel
                9 -> profile.perfectMissionsCount
                10 -> unlockedWorlds
                11, 12, 13, 14 -> profile.totalKills
                15 -> worldCompletedCounts[1] ?: 0
                16 -> worldCompletedCounts[2] ?: 0
                17 -> worldCompletedCounts[3] ?: 0
                18 -> worldCompletedCounts[4] ?: 0
                19 -> worldCompletedCounts[5] ?: 0
                20, 21, 22 -> totalStars
                26 -> distinctSkinsUnlocked
                28 -> daily.totalClaimedCount
                else -> existing.progress
            }
            val isUnlocked = existing.unlocked || progress >= def.target
            existing.copy(
                progress = progress.coerceAtMost(def.target),
                unlocked = isUnlocked
            )
        }
        dao.upsertAchievements(updated)
    }

    private fun initialProfile() = PlayerProfileEntity()

    private fun initialMissions(): List<MissionProgressEntity> =
        MissionGenerator.allMissions.map { def ->
            MissionProgressEntity(
                missionId = def.missionId,
                worldId = def.worldId,
                unlocked = def.missionId == 1,
                completed = false,
                stars = 0,
                bestTimeSec = 0
            )
        }

    private fun initialTanks(): List<TankProgressEntity> =
        GameCatalog.tanks.map { tank ->
            TankProgressEntity(
                tankId = tank.id,
                unlocked = tank.id == 1,
                selectedSkinId = "default",
                unlockedSkinsCsv = "default",
                healthLevel = 1,
                speedLevel = 1,
                abilityLevel = 1
            )
        }

    private fun initialAchievements(): List<AchievementEntity> =
        GameCatalog.achievements.map { def ->
            AchievementEntity(
                achievementId = def.id,
                progress = 0,
                unlocked = false,
                rewardClaimed = false
            )
        }
}

data class BattleRewardSummary(
    val coinsEarned: Int,
    val diamondsEarned: Int,
    val xpEarned: Int,
    val leveledUp: Boolean,
    val newLevel: Int
)
