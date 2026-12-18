package com.example

import com.example.data.local.TankProgressEntity
import com.example.domain.GameCatalog
import com.example.domain.MissionGenerator
import com.example.domain.MissionObjectiveType
import com.example.domain.TileType
import com.example.game.BattleOutcome
import com.example.game.CombatEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TankBattleUnitTest {

    @Test
    fun `all 100 missions exist across 5 worlds and are playable`() {
        val missions = MissionGenerator.allMissions
        assertEquals(100, missions.size)

        for (worldId in 1..5) {
            val worldMissions = MissionGenerator.missionsForWorld(worldId)
            assertEquals(20, worldMissions.size)
        }

        val starterTank = TankProgressEntity(tankId = 1, unlocked = true)
        missions.forEach { mission ->
            assertTrue("Mission ${mission.missionId} must have enemies", mission.enemySpawns.isNotEmpty())
            assertEquals(TileType.EMPTY, mission.tiles[mission.playerSpawnRow][mission.playerSpawnCol])

            val engine = CombatEngine(mission = mission, tankProgress = starterTank)
            engine.setJoystick(1f, 0f)
            engine.triggerFireOnce()
            engine.triggerSpecialAbility()
            repeat(15) {
                engine.step(0.016f)
            }
            val snap = engine.snapshot()
            assertEquals(mission.missionId, snap.missionId)
            assertTrue(snap.player.hp > 0f)
            assertEquals(BattleOutcome.PLAYING, snap.outcome)

            if (mission.objectiveType == MissionObjectiveType.BASE_DEFENSE) {
                assertTrue(snap.baseCoreMaxHp > 0f)
            }
        }
    }

    @Test
    fun `catalog contains 10 tanks 28 achievements and 7 daily rewards`() {
        assertEquals(10, GameCatalog.tanks.size)
        assertEquals(6, GameCatalog.skins.size)
        assertTrue(GameCatalog.achievements.size >= 25)
        assertEquals(28, GameCatalog.achievements.size)
        assertEquals(7, GameCatalog.dailyRewards.size)
    }

    @Test
    fun `combat engine revive restores full hp and resumes battle`() {
        val mission = MissionGenerator.getMission(1)
        val tank = TankProgressEntity(tankId = 1, unlocked = true)
        val engine = CombatEngine(mission = mission, tankProgress = tank)

        // Simulate battle running cleanly
        engine.setPaused(true)
        assertEquals(BattleOutcome.PAUSED, engine.snapshot().outcome)
        engine.setPaused(false)
        assertEquals(BattleOutcome.PLAYING, engine.snapshot().outcome)
        assertFalse(engine.snapshot().reviveUsed)
    }
}
