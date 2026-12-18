package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 450,
    val diamonds: Int = 15,
    val selectedTankId: Int = 1,
    val totalKills: Int = 0,
    val totalWins: Int = 0,
    val totalLosses: Int = 0,
    val totalPlayTimeSec: Long = 0L,
    val totalCoinsEarned: Long = 450L,
    val totalDamageDealt: Long = 0L,
    val perfectMissionsCount: Int = 0,
    val adsWatchedCount: Int = 0
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: Int,
    val worldId: Int,
    val unlocked: Boolean,
    val completed: Boolean,
    val stars: Int,
    val bestTimeSec: Int
)

@Entity(tableName = "tank_progress")
data class TankProgressEntity(
    @PrimaryKey val tankId: Int,
    val unlocked: Boolean,
    val selectedSkinId: String = "default",
    val unlockedSkinsCsv: String = "default",
    val healthLevel: Int = 1,
    val speedLevel: Int = 1,
    val abilityLevel: Int = 1
) {
    fun unlockedSkinSet(): Set<String> =
        unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toSet()
}

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val achievementId: Int,
    val progress: Int,
    val unlocked: Boolean,
    val rewardClaimed: Boolean
)

@Entity(tableName = "daily_reward")
data class DailyRewardEntity(
    @PrimaryKey val id: Int = 1,
    val currentDay: Int = 1,
    val lastClaimEpochDay: Long = -1L,
    val totalClaimedCount: Int = 0,
    val adDoubledToday: Boolean = false
)
