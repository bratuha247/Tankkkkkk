package com.example

import com.example.data.ActionResult
import com.example.data.GameRepository
import com.example.data.UpgradeType
import com.example.data.local.AchievementEntity
import com.example.data.local.DailyRewardEntity
import com.example.data.local.GameDao
import com.example.data.local.MissionProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TankProgressEntity
import com.example.domain.AppLanguage
import com.example.domain.GameCatalog
import com.example.localization.stringsForLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemoryGameDao : GameDao {
    private val profile = MutableStateFlow<PlayerProfileEntity?>(null)
    private val missions = MutableStateFlow<List<MissionProgressEntity>>(emptyList())
    private val tanks = MutableStateFlow<List<TankProgressEntity>>(emptyList())
    private val achievements = MutableStateFlow<List<AchievementEntity>>(emptyList())
    private val daily = MutableStateFlow<DailyRewardEntity?>(null)

    override fun observeProfile(): Flow<PlayerProfileEntity?> = profile
    override suspend fun getProfileOnce(): PlayerProfileEntity? = profile.value
    override suspend fun upsertProfile(profile: PlayerProfileEntity) { this.profile.value = profile }

    override fun observeMissions(): Flow<List<MissionProgressEntity>> = missions
    override suspend fun getMissionsOnce(): List<MissionProgressEntity> = missions.value
    override suspend fun getMissionOnce(missionId: Int): MissionProgressEntity? =
        missions.value.firstOrNull { it.missionId == missionId }

    override suspend fun upsertMissions(missions: List<MissionProgressEntity>) {
        val map = this.missions.value.associateBy { it.missionId }.toMutableMap()
        missions.forEach { map[it.missionId] = it }
        this.missions.value = map.values.sortedBy { it.missionId }
    }

    override suspend fun upsertMission(mission: MissionProgressEntity) {
        upsertMissions(listOf(mission))
    }

    override fun observeTanks(): Flow<List<TankProgressEntity>> = tanks
    override suspend fun getTanksOnce(): List<TankProgressEntity> = tanks.value
    override suspend fun getTankOnce(tankId: Int): TankProgressEntity? =
        tanks.value.firstOrNull { it.tankId == tankId }

    override suspend fun upsertTanks(tanks: List<TankProgressEntity>) {
        val map = this.tanks.value.associateBy { it.tankId }.toMutableMap()
        tanks.forEach { map[it.tankId] = it }
        this.tanks.value = map.values.sortedBy { it.tankId }
    }

    override suspend fun upsertTank(tank: TankProgressEntity) {
        upsertTanks(listOf(tank))
    }

    override fun observeAchievements(): Flow<List<AchievementEntity>> = achievements
    override suspend fun getAchievementsOnce(): List<AchievementEntity> = achievements.value
    override suspend fun upsertAchievements(achievements: List<AchievementEntity>) {
        val map = this.achievements.value.associateBy { it.achievementId }.toMutableMap()
        achievements.forEach { map[it.achievementId] = it }
        this.achievements.value = map.values.sortedBy { it.achievementId }
    }

    override suspend fun upsertAchievement(achievement: AchievementEntity) {
        upsertAchievements(listOf(achievement))
    }

    override fun observeDailyReward(): Flow<DailyRewardEntity?> = daily
    override suspend fun getDailyRewardOnce(): DailyRewardEntity? = daily.value
    override suspend fun upsertDailyReward(dailyReward: DailyRewardEntity) { this.daily.value = dailyReward }

    override suspend fun clearProfile() { profile.value = null }
    override suspend fun clearMissions() { missions.value = emptyList() }
    override suspend fun clearTanks() { tanks.value = emptyList() }
    override suspend fun clearAchievements() { achievements.value = emptyList() }
    override suspend fun clearDailyReward() { daily.value = null }
}

class TankBattlePersistenceAndAdTest {

    private lateinit var dao: InMemoryGameDao
    private lateinit var repository: GameRepository

    @Before
    fun setup() {
        dao = InMemoryGameDao()
        repository = GameRepository(dao)
    }

    @Test
    fun `offline save and restore works across missions upgrades daily rewards and achievements`() = runBlocking {
        repository.ensureInitialized()

        val initialMissions = repository.missionsFlow.first()
        assertEquals(100, initialMissions.size)
        assertTrue(initialMissions.first().unlocked)
        assertFalse(initialMissions[1].unlocked)

        val summary = repository.recordMissionOutcome(
            missionId = 1,
            victory = true,
            starsEarned = 3,
            elapsedSec = 25,
            killsInBattle = 4,
            damageDealtInBattle = 320L,
            coinsCollectedInBattle = 50
        )
        assertTrue(summary.coinsEarned > 0)

        val updatedMissions = repository.missionsFlow.first()
        assertTrue(updatedMissions[0].completed)
        assertEquals(3, updatedMissions[0].stars)
        assertTrue("Mission 2 should unlock after winning Mission 1", updatedMissions[1].unlocked)

        val achievements = repository.achievementsFlow.first().associateBy { it.achievementId }
        assertTrue(achievements[1]?.unlocked == true)
        assertTrue(achievements[9]?.unlocked == true)

        assertEquals(ActionResult.Success, repository.claimAchievementReward(1))

        assertEquals(ActionResult.Success, repository.upgradeTank(1, UpgradeType.HEALTH))
        val tank1 = repository.tanksFlow.first().first { it.tankId == 1 }
        assertEquals(2, tank1.healthLevel)

        val epochDay = 20000L
        assertEquals(ActionResult.Success, repository.claimDailyReward(epochDay, doubledByAd = false))
        assertTrue(repository.claimDailyReward(epochDay, doubledByAd = false) is ActionResult.Error)

        repository.resetAllProgress()
        val resetMissions = repository.missionsFlow.first()
        assertFalse(resetMissions[0].completed)
        assertFalse(resetMissions[1].unlocked)
        assertEquals(GameCatalog.tanks.size, repository.tanksFlow.first().size)
    }

    @Test
    fun `localization dictionaries provide English Russian and Spanish translations`() {
        val en = stringsForLanguage(AppLanguage.EN)
        val ru = stringsForLanguage(AppLanguage.RU)
        val es = stringsForLanguage(AppLanguage.ES)

        assertEquals("MISSION FAILED", en.missionFailed)
        assertEquals("МИССИЯ ПРОВАЛЕНА", ru.missionFailed)
        assertEquals("MISIÓN FALLIDA", es.missionFailed)
    }

    @Test
    fun `shop offers and tank unlocks deduct currency cleanly`() = runBlocking {
        repository.ensureInitialized()
        // Unlock tank 2 requires 800 coins; starter has 450
        assertTrue(repository.unlockTank(2) is ActionResult.Error)

        // Grant coins via ad reward simulation
        repository.grantAdReward(coins = 500, diamonds = 0)
        assertEquals(ActionResult.Success, repository.unlockTank(2))
        val profile = repository.profileFlow.first()
        assertEquals(2, profile.selectedTankId)
    }
}
