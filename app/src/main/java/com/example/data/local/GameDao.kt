package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM mission_progress ORDER BY missionId ASC")
    fun observeMissions(): Flow<List<MissionProgressEntity>>

    @Query("SELECT * FROM mission_progress ORDER BY missionId ASC")
    suspend fun getMissionsOnce(): List<MissionProgressEntity>

    @Query("SELECT * FROM mission_progress WHERE missionId = :missionId")
    suspend fun getMissionOnce(missionId: Int): MissionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissions(missions: List<MissionProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(mission: MissionProgressEntity)

    @Query("SELECT * FROM tank_progress ORDER BY tankId ASC")
    fun observeTanks(): Flow<List<TankProgressEntity>>

    @Query("SELECT * FROM tank_progress ORDER BY tankId ASC")
    suspend fun getTanksOnce(): List<TankProgressEntity>

    @Query("SELECT * FROM tank_progress WHERE tankId = :tankId")
    suspend fun getTankOnce(tankId: Int): TankProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTanks(tanks: List<TankProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTank(tank: TankProgressEntity)

    @Query("SELECT * FROM achievements ORDER BY achievementId ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements ORDER BY achievementId ASC")
    suspend fun getAchievementsOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(achievements: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM daily_reward WHERE id = 1")
    fun observeDailyReward(): Flow<DailyRewardEntity?>

    @Query("SELECT * FROM daily_reward WHERE id = 1")
    suspend fun getDailyRewardOnce(): DailyRewardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyReward(dailyReward: DailyRewardEntity)

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM mission_progress")
    suspend fun clearMissions()

    @Query("DELETE FROM tank_progress")
    suspend fun clearTanks()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM daily_reward")
    suspend fun clearDailyReward()

    @Transaction
    suspend fun resetAllTables(
        profile: PlayerProfileEntity,
        missions: List<MissionProgressEntity>,
        tanks: List<TankProgressEntity>,
        achievements: List<AchievementEntity>,
        dailyReward: DailyRewardEntity
    ) {
        clearProfile()
        clearMissions()
        clearTanks()
        clearAchievements()
        clearDailyReward()
        upsertProfile(profile)
        upsertMissions(missions)
        upsertTanks(tanks)
        upsertAchievements(achievements)
        upsertDailyReward(dailyReward)
    }
}
