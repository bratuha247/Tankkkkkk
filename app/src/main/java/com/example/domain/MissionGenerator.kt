package com.example.domain

import kotlin.random.Random

object MissionGenerator {

    const val ARENA_COLS = 18
    const val ARENA_ROWS = 11

    private val worldPrefixes = mapOf(
        1 to listOf(
            "Meadow Patrol", "River Crossing", "Timber Ridge", "Forward Outpost", "Valley Ambush",
            "Greenwatch", "Orchard Line", "Bridgehead", "Brook Sector", "Hilltop Bunker",
            "Pine Barricade", "Clover Field", "Canyon Mouth", "Mill Garrison", "Stone Arch",
            "Sunlit Trench", "Scout Nest", "Border Gate", "Iron Meadow", "Valley Titan"
        ),
        2 to listOf(
            "Dune Sweep", "Mirage Pass", "Oasis Raid", "Scorpion Trail", "Red Canyon",
            "Dust Devil", "Sunstone Fort", "Sandpit Duel", "Nomad Convoy", "Pyre Ridge",
            "Dry Basin", "Canyon Gate", "Heatwave", "Obsidian Dune", "Mesa Siege",
            "Salt Flat", "Bunker Alpha", "Solar Spire", "Storm Front", "Desert Overlord"
        ),
        3 to listOf(
            "Snowdrift", "Glacier Edge", "Icebound Pass", "Frost Bunker", "Whiteout",
            "Frozen Creek", "Crystal Ridge", "Tundra Line", "Blizzard Run", "Permafrost",
            "Polar Convoy", "Iceberg Gate", "Subzero", "North Watch", "Avalanche",
            "Glacial Core", "Cryo Depot", "Shattered Bay", "Winter Citadel", "Arctic Leviathan"
        ),
        4 to listOf(
            "Foundry Gate", "Steel Yard", "Reactor Pipe", "Cargo Rail", "Smelter Core",
            "Turbine Hall", "Scrap Fortress", "Acid Trench", "Crane Sector", "Refinery Nine",
            "Blast Furnace", "Dockyard", "Assembly Line", "Conduit X", "Power Grid",
            "Warehouse", "Hazard Zone", "Heavy Foundry", "Core Breach", "Mecha Goliath"
        ),
        5 to listOf(
            "Outer Gate", "Shadow Wall", "Obsidian Yard", "Lava Moat", "Dark Bastion",
            "Iron Spire", "Cinder Keep", "Ash Trench", "Dread Watch", "Crimson Hall",
            "Ember Forge", "Night Siege", "Void Corridor", "Magma Bridge", "Demon Gate",
            "Black Citadel", "Throne Approach", "Doom Rampart", "Final Guard", "Dark Emperor"
        )
    )

    val allMissions: List<MissionDefinition> by lazy {
        (1..100).map { generateMission(it) }
    }

    fun getMission(missionId: Int): MissionDefinition =
        allMissions[(missionId - 1).coerceIn(0, 99)]

    fun missionsForWorld(worldId: Int): List<MissionDefinition> =
        allMissions.filter { it.worldId == worldId }

    private fun generateMission(missionId: Int): MissionDefinition {
        val worldId = ((missionId - 1) / 20) + 1
        val indexInWorld = ((missionId - 1) % 20) + 1
        val rng = Random(missionId * 9173 + worldId * 313)

        val objectiveType = when {
            indexInWorld == 20 || indexInWorld == 10 -> MissionObjectiveType.BOSS_DUEL
            indexInWorld % 5 == 4 -> MissionObjectiveType.BASE_DEFENSE
            indexInWorld % 5 == 3 -> MissionObjectiveType.SURVIVAL
            indexInWorld % 5 == 2 -> MissionObjectiveType.CONVOY_DESTROY
            else -> MissionObjectiveType.ELIMINATE_ALL
        }

        val playerSpawnCol = 2
        val playerSpawnRow = ARENA_ROWS / 2

        val grid = MutableList(ARENA_ROWS) { MutableList(ARENA_COLS) { TileType.EMPTY } }

        // Perimeter border steel walls with interior tactical cover
        for (r in 0 until ARENA_ROWS) {
            for (c in 0 until ARENA_COLS) {
                if (r == 0 || r == ARENA_ROWS - 1 || c == 0 || c == ARENA_COLS - 1) {
                    grid[r][c] = TileType.WALL_STEEL
                }
            }
        }

        // Symmetrical + seeded tactical cover generation
        val layoutStyle = missionId % 6
        for (r in 2 until ARENA_ROWS - 2) {
            for (c in 4 until ARENA_COLS - 3) {
                val roll = rng.nextFloat()
                val isSymCover = when (layoutStyle) {
                    0 -> (c == 6 || c == 11) && (r in 2..3 || r in 7..8)
                    1 -> (r == 3 || r == 7) && (c in 5..7 || c in 10..12)
                    2 -> (c == 8 || c == 9) && (r != 5)
                    3 -> ((c + r) % 4 == 0) && c in 5..13
                    4 -> (c == 7 && r in 3..7) || (c == 12 && (r == 2 || r == 8))
                    else -> (r == 5 && c in 7..10) || (c == 11 && r in 2..8 && r != 5)
                }

                if (isSymCover) {
                    grid[r][c] = if (rng.nextFloat() < 0.38f) TileType.WALL_STEEL else TileType.WALL_BRICK
                } else if (roll < 0.10f) {
                    grid[r][c] = TileType.WALL_BRICK
                } else if (roll < 0.16f) {
                    grid[r][c] = TileType.HAZARD
                }
            }
        }

        // Place destructible supply crates (repair / ammo)
        val crateCount = 2 + (missionId % 3)
        repeat(crateCount) { i ->
            val cc = 5 + ((i * 4 + rng.nextInt(3)) % (ARENA_COLS - 8))
            val cr = 2 + rng.nextInt(ARENA_ROWS - 4)
            grid[cr][cc] = if (i % 2 == 0) TileType.CRATE_REPAIR else TileType.CRATE_AMMO
        }

        // Base defense core placement & clear safe zone around player
        if (objectiveType == MissionObjectiveType.BASE_DEFENSE) {
            grid[playerSpawnRow][1] = TileType.BASE_CORE
            grid[playerSpawnRow - 1][2] = TileType.WALL_BRICK
            grid[playerSpawnRow + 1][2] = TileType.WALL_BRICK
        }

        // Guarantee player spawn area and immediate exit lanes are clear
        for (r in (playerSpawnRow - 1)..(playerSpawnRow + 1)) {
            for (c in 1..4) {
                if (grid[r][c] != TileType.BASE_CORE && c > 0 && r > 0 && r < ARENA_ROWS - 1) {
                    grid[r][c] = TileType.EMPTY
                }
            }
        }

        val difficultyMultiplier = 1f + (missionId - 1) * 0.032f
        val enemyCount = when (objectiveType) {
            MissionObjectiveType.BOSS_DUEL -> 3 + (worldId / 2)
            MissionObjectiveType.SURVIVAL -> 6 + (indexInWorld / 3)
            else -> (3 + (indexInWorld / 4) + (worldId - 1)).coerceAtMost(10)
        }

        val candidateEnemyCols = listOf(12, 13, 14, 15)
        val enemySpawns = mutableListOf<EnemySpawnSpec>()

        for (i in 0 until enemyCount) {
            val col = candidateEnemyCols[i % candidateEnemyCols.size]
            val row = 2 + ((i * 2 + rng.nextInt(3)) % (ARENA_ROWS - 4))
            // Ensure spawn tile is passable
            grid[row][col] = TileType.EMPTY
            if (col - 1 > 1) grid[row][col - 1] = TileType.EMPTY

            val archetype = pickArchetype(missionId, worldId, indexInWorld, i, objectiveType, rng)
            val waveDelay = when (objectiveType) {
                MissionObjectiveType.SURVIVAL -> (i / 2) * 5.5f
                MissionObjectiveType.BASE_DEFENSE -> (i / 3) * 6.0f
                else -> if (i >= 4) 4.0f * (i - 3) else 0f
            }
            enemySpawns.add(EnemySpawnSpec(archetype, col, row, waveDelay))
        }

        val targetDurationSec = when (objectiveType) {
            MissionObjectiveType.SURVIVAL -> 26 + worldId * 3
            MissionObjectiveType.BASE_DEFENSE -> 35 + worldId * 3
            else -> 90 + worldId * 10
        }

        val titleList = worldPrefixes[worldId] ?: emptyList()
        val baseTitle = titleList.getOrElse(indexInWorld - 1) { "Sector $indexInWorld" }

        val coinReward = 140 + missionId * 18 + if (objectiveType == MissionObjectiveType.BOSS_DUEL) 220 else 0
        val diamondReward = when {
            indexInWorld == 20 -> 20 + worldId * 5
            indexInWorld == 10 -> 10 + worldId * 2
            indexInWorld % 5 == 0 -> 5
            else -> 0
        }
        val xpReward = 60 + missionId * 8

        return MissionDefinition(
            missionId = missionId,
            worldId = worldId,
            indexInWorld = indexInWorld,
            title = baseTitle,
            objectiveType = objectiveType,
            arenaCols = ARENA_COLS,
            arenaRows = ARENA_ROWS,
            tiles = grid.map { it.toList() },
            playerSpawnCol = playerSpawnCol,
            playerSpawnRow = playerSpawnRow,
            enemySpawns = enemySpawns,
            difficultyMultiplier = difficultyMultiplier,
            targetDurationSec = targetDurationSec,
            threeStarTimeSec = 32 + worldId * 5,
            coinReward = coinReward,
            diamondReward = diamondReward,
            xpReward = xpReward
        )
    }

    private fun pickArchetype(
        missionId: Int,
        worldId: Int,
        indexInWorld: Int,
        spawnIndex: Int,
        objectiveType: MissionObjectiveType,
        rng: Random
    ): EnemyTankArchetype {
        if (objectiveType == MissionObjectiveType.BOSS_DUEL && spawnIndex == 0) {
            return EnemyTankArchetype.BOSS
        }
        if (objectiveType == MissionObjectiveType.CONVOY_DESTROY && spawnIndex < 2) {
            return EnemyTankArchetype.BRUISER
        }
        val pool = buildList {
            add(EnemyTankArchetype.SCOUT)
            if (missionId >= 3) add(EnemyTankArchetype.BRUISER)
            if (missionId >= 7) add(EnemyTankArchetype.SNIPER)
            if (missionId >= 15 || worldId >= 2) add(EnemyTankArchetype.ARTILLERY)
            if (missionId >= 25 || worldId >= 3 || indexInWorld >= 15) add(EnemyTankArchetype.SHIELDED)
        }
        return pool[rng.nextInt(pool.size)]
    }
}
