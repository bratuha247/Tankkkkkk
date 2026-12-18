package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.local.TankProgressEntity
import com.example.domain.EnemySpawnSpec
import com.example.domain.EnemyTankArchetype
import com.example.domain.GameCatalog
import com.example.domain.GraphicsQuality
import com.example.domain.HazardType
import com.example.domain.MissionDefinition
import com.example.domain.MissionObjectiveType
import com.example.domain.SpecialAbilityType
import com.example.domain.TileType
import com.example.domain.WorldTheme
import com.example.platform.SoundEffect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class CombatEventCallbacks(
    val onSfx: (SoundEffect) -> Unit = {},
    val onVibrateShot: () -> Unit = {},
    val onVibrateExplosion: () -> Unit = {}
)

class CombatEngine(
    private val mission: MissionDefinition,
    tankProgress: TankProgressEntity,
    private val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    private val callbacks: CombatEventCallbacks = CombatEventCallbacks()
) {
    companion object {
        const val TILE_SIZE = 64f
    }

    val worldTheme = WorldTheme.fromId(mission.worldId)
    val arenaWidth = mission.arenaCols * TILE_SIZE
    val arenaHeight = mission.arenaRows * TILE_SIZE

    private val rng = Random(mission.missionId * 31 + 7)
    private var nextId = 1

    private val tileGrid: MutableList<MutableList<TileCell>> = mission.tiles.mapIndexed { r, row ->
        row.mapIndexed { c, tileType ->
            val maxHp = when (tileType) {
                TileType.WALL_BRICK -> 65f
                TileType.CRATE_REPAIR, TileType.CRATE_AMMO -> 35f
                TileType.BASE_CORE -> 320f
                else -> 9999f
            }
            TileCell(c, r, tileType, maxHp, maxHp)
        }.toMutableList()
    }.toMutableList()

    private var player: PlayerTankState
    private val enemies = mutableListOf<EnemyTankState>()
    private val pendingSpawns = mission.enemySpawns.toMutableList()
    private val projectiles = mutableListOf<Projectile>()
    private val particles = mutableListOf<Particle>()
    private val laserFlashes = mutableListOf<LaserFlash>()
    private val floatingTexts = mutableListOf<FloatingText>()
    private val pickups = mutableListOf<PickupItem>()
    private val treadMarks = mutableListOf<TreadMark>()

    private var elapsedSec = 0f
    private var killsCount = 0
    private var coinsCollected = 0
    private var damageDealt = 0L
    private var shakeMagnitude = 0f
    private var reviveUsed = false
    private var outcome = BattleOutcome.PLAYING
    private var treadDropTimer = 0f
    private var hazardTickTimer = 0f
    private var lockedTargetId: Int? = null

    private var joyX = 0f
    private var joyY = 0f
    private var fireHeld = false

    init {
        val def = GameCatalog.tankById(tankProgress.tankId)
        val skin = GameCatalog.skinById(tankProgress.selectedSkinId)
        val effectiveHp = GameCatalog.effectiveHp(def, tankProgress.healthLevel)
        val effectiveSpeed = GameCatalog.effectiveSpeed(def, tankProgress.speedLevel)
        val effectiveDamage = GameCatalog.effectiveDamage(def, tankProgress.abilityLevel)
        val effectiveSpecialCd = GameCatalog.effectiveSpecialCooldown(def, tankProgress.abilityLevel)

        val useSkin = skin.id != "default"
        player = PlayerTankState(
            x = (mission.playerSpawnCol + 0.5f) * TILE_SIZE,
            y = (mission.playerSpawnRow + 0.5f) * TILE_SIZE,
            hp = effectiveHp,
            maxHp = effectiveHp,
            speed = effectiveSpeed,
            damage = effectiveDamage,
            fireCooldownSec = def.fireCooldownSec,
            specialAbility = def.specialAbility,
            specialCooldownSec = effectiveSpecialCd,
            primaryColor = if (useSkin) skin.primaryTint else def.primaryColor,
            secondaryColor = if (useSkin) skin.secondaryTint else Color(0xFF1E293B),
            accentColor = if (useSkin) skin.accentTint else def.accentColor,
            hullStyle = def.hullStyle
        )

        spawnDueEnemies(0f)
    }

    fun setJoystick(x: Float, y: Float) {
        val mag = hypot(x, y)
        if (mag > 1f) {
            joyX = x / mag
            joyY = y / mag
        } else {
            joyX = x
            joyY = y
        }
    }

    fun setFireHeld(held: Boolean) {
        fireHeld = held
    }

    fun triggerFireOnce() {
        if (outcome == BattleOutcome.PLAYING) {
            tryPlayerFire()
        }
    }

    fun triggerSpecialAbility() {
        if (outcome != BattleOutcome.PLAYING) return
        if (player.currentSpecialTimer > 0f) return

        player = player.copy(currentSpecialTimer = player.specialCooldownSec)
        callbacks.onSfx(SoundEffect.SHIELD_UP)
        callbacks.onVibrateShot()

        when (player.specialAbility) {
            SpecialAbilityType.OVERDRIVE_SHIELD -> {
                player = player.copy(shieldTimer = 5.0f)
                spawnRing(player.x, player.y, Color(0xFF38BDF8), 54f)
                addFloatingText(player.x, player.y - 26f, "SHIELD!", Color(0xFF38BDF8))
            }
            SpecialAbilityType.NITRO_RAM -> {
                player = player.copy(turboTimer = 4.5f)
                spawnRing(player.x, player.y, Color(0xFFFBBF24), 48f)
                addFloatingText(player.x, player.y - 26f, "TURBO!", Color(0xFFFBBF24))
            }
            SpecialAbilityType.CRYO_NOVA -> {
                spawnRing(player.x, player.y, Color(0xFF7DD3FC), 190f)
                enemies.forEachIndexed { idx, enemy ->
                    val d = hypot(enemy.x - player.x, enemy.y - player.y)
                    if (d <= 220f) {
                        enemies[idx] = enemy.copy(slowTimer = 4.5f)
                        damageEnemy(idx, player.damage * 0.9f)
                    }
                }
                addFloatingText(player.x, player.y - 26f, "CRYO NOVA!", Color(0xFF7DD3FC))
            }
            SpecialAbilityType.CLUSTER_BARRAGE -> {
                val baseAngle = player.turretAngleRad
                for (offset in -2..2) {
                    val ang = baseAngle + offset * 0.18f
                    spawnPlayerProjectile(ang, player.damage * 0.85f, 520f, explosive = 34f, color = Color(0xFFFB923C))
                }
                callbacks.onSfx(SoundEffect.CANNON_FIRE)
            }
            SpecialAbilityType.TESLA_ARC -> {
                val targets = enemies.sortedBy { hypot(it.x - player.x, it.y - player.y) }.take(3)
                targets.forEach { target ->
                    laserFlashes.add(LaserFlash(player.x, player.y, target.x, target.y, Color(0xFF2DD4BF), 5f, 0.25f, 0.25f))
                    val idx = enemies.indexOfFirst { it.id == target.id }
                    if (idx >= 0) damageEnemy(idx, player.damage * 1.6f)
                }
                addFloatingText(player.x, player.y - 26f, "TESLA ARC!", Color(0xFF2DD4BF))
            }
            SpecialAbilityType.LASER_BEAM -> {
                val ang = player.turretAngleRad
                val endX = player.x + cos(ang) * 700f
                val endY = player.y + sin(ang) * 700f
                laserFlashes.add(LaserFlash(player.x, player.y, endX, endY, Color(0xFF38BDF8), 9f, 0.30f, 0.30f))
                spawnPlayerProjectile(ang, player.damage * 2.2f, 820f, piercing = true, color = Color(0xFF38BDF8))
                callbacks.onSfx(SoundEffect.LASER_FIRE)
            }
            SpecialAbilityType.REPAIR_PULSE -> {
                val heal = player.maxHp * 0.38f
                player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp))
                spawnRing(player.x, player.y, Color(0xFF4ADE80), 56f)
                addFloatingText(player.x, player.y - 26f, "+${heal.toInt()} HP", Color(0xFF4ADE80))
            }
            SpecialAbilityType.EMP_BLAST -> {
                spawnRing(player.x, player.y, Color(0xFFA855F7), 240f)
                enemies.forEachIndexed { idx, enemy ->
                    val d = hypot(enemy.x - player.x, enemy.y - player.y)
                    if (d <= 260f) {
                        enemies[idx] = enemy.copy(stunTimer = 3.2f, shieldTimer = 0f)
                    }
                }
                addFloatingText(player.x, player.y - 26f, "EMP STUN!", Color(0xFFA855F7))
            }
            SpecialAbilityType.ORBITAL_STRIKE -> {
                val targets = enemies.take(3)
                targets.forEach { target ->
                    spawnExplosion(target.x, target.y, Color(0xFFFBBF24), big = true)
                    val idx = enemies.indexOfFirst { it.id == target.id }
                    if (idx >= 0) damageEnemy(idx, player.damage * 2.1f)
                }
                callbacks.onSfx(SoundEffect.EXPLOSION_BIG)
            }
            SpecialAbilityType.TITAN_FORTRESS -> {
                player = player.copy(shieldTimer = 4.5f)
                val baseAngle = player.turretAngleRad
                for (offset in -1..1) {
                    spawnPlayerProjectile(baseAngle + offset * 0.14f, player.damage * 1.3f, 640f, explosive = 26f, color = Color(0xFFF59E0B))
                }
                spawnRing(player.x, player.y, Color(0xFFF59E0B), 64f)
            }
        }
    }

    fun setPaused(paused: Boolean) {
        if (outcome == BattleOutcome.PLAYING && paused) {
            outcome = BattleOutcome.PAUSED
        } else if (outcome == BattleOutcome.PAUSED && !paused) {
            outcome = BattleOutcome.PLAYING
        }
    }

    /**
     * Strictly called after Google AdMob OnUserEarnedRewardListener verifies ad completion.
     */
    fun revivePlayer() {
        if (outcome != BattleOutcome.DEFEAT_PENDING_REVIVE) return
        reviveUsed = true
        player = player.copy(
            hp = player.maxHp,
            shieldTimer = 3.5f,
            currentSpecialTimer = 0f
        )
        // Clear projectiles right next to player for safe recovery
        projectiles.removeAll { hypot(it.x - player.x, it.y - player.y) < 160f }
        spawnRing(player.x, player.y, Color(0xFF22C55E), 75f)
        addFloatingText(player.x, player.y - 30f, "REVIVED!", Color(0xFF22C55E))
        callbacks.onSfx(SoundEffect.POWERUP)
        outcome = BattleOutcome.PLAYING
    }

    fun finalizeDefeatWithoutRevive() {
        if (outcome == BattleOutcome.DEFEAT_PENDING_REVIVE) {
            outcome = BattleOutcome.DEFEAT_FINAL
        }
    }

    fun step(dtRaw: Float) {
        if (outcome != BattleOutcome.PLAYING) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        elapsedSec += dt
        shakeMagnitude = (shakeMagnitude - dt * 28f).coerceAtLeast(0f)

        // Survival wave replenishment
        if (mission.objectiveType == MissionObjectiveType.SURVIVAL && pendingSpawns.isEmpty() && enemies.size < 3 && elapsedSec < mission.targetDurationSec - 3f) {
            val col = listOf(13, 14, 15).random(rng)
            val row = (2 until mission.arenaRows - 2).random(rng)
            pendingSpawns.add(EnemySpawnSpec(EnemyTankArchetype.SCOUT, col, row, 0f))
        }

        spawnDueEnemies(elapsedSec)
        updatePlayer(dt)
        updateAutoAim()
        if (fireHeld) {
            tryPlayerFire()
        }
        updateEnemies(dt)
        updateProjectiles(dt)
        updatePickups(dt)
        updateEffects(dt)
        evaluateBattleOutcome()
    }

    fun snapshot(): CombatSnapshot {
        val coreTile = findBaseCoreTile()
        val stars = computeCurrentStars()
        return CombatSnapshot(
            missionId = mission.missionId,
            worldId = mission.worldId,
            arenaWidth = arenaWidth,
            arenaHeight = arenaHeight,
            tileSize = TILE_SIZE,
            tiles = tileGrid.map { it.toList() },
            player = player,
            enemies = enemies.toList(),
            projectiles = projectiles.toList(),
            particles = particles.toList(),
            laserFlashes = laserFlashes.toList(),
            floatingTexts = floatingTexts.toList(),
            pickups = pickups.toList(),
            treadMarks = treadMarks.toList(),
            baseCoreHp = coreTile?.hp ?: 0f,
            baseCoreMaxHp = coreTile?.maxHp ?: 0f,
            elapsedSec = elapsedSec,
            remainingSpawns = pendingSpawns.size,
            killsCount = killsCount,
            totalEnemyCount = mission.enemySpawns.size,
            coinsCollected = coinsCollected,
            damageDealt = damageDealt,
            starsPreview = stars,
            shakeMagnitude = shakeMagnitude,
            reviveUsed = reviveUsed,
            lockedTargetEnemyId = lockedTargetId,
            outcome = outcome
        )
    }

    private fun spawnDueEnemies(nowSec: Float) {
        val iterator = pendingSpawns.iterator()
        while (iterator.hasNext()) {
            val spec = iterator.next()
            if (spec.waveDelaySec <= nowSec) {
                val scale = mission.difficultyMultiplier
                val arch = spec.archetype
                val hp = arch.baseHp * scale
                enemies.add(
                    EnemyTankState(
                        id = nextId++,
                        archetype = arch,
                        x = (spec.col + 0.5f) * TILE_SIZE,
                        y = (spec.row + 0.5f) * TILE_SIZE,
                        radius = arch.radius,
                        hp = hp,
                        maxHp = hp,
                        speed = arch.baseSpeed * (1f + (mission.worldId - 1) * 0.04f),
                        damage = arch.baseDamage * (1f + (mission.missionId - 1) * 0.015f),
                        fireCooldownSec = arch.fireIntervalSec,
                        currentFireTimer = 0.6f + rng.nextFloat() * 0.8f,
                        aiStrafeSign = if (rng.nextBoolean()) 1f else -1f
                    )
                )
                iterator.remove()
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        val fireTimer = (player.currentFireTimer - dt).coerceAtLeast(0f)
        val specialTimer = (player.currentSpecialTimer - dt).coerceAtLeast(0f)
        val shieldTimer = (player.shieldTimer - dt).coerceAtLeast(0f)
        val turboTimer = (player.turboTimer - dt).coerceAtLeast(0f)
        val recoil = (player.recoilOffset - dt * 28f).coerceAtLeast(0f)

        val currentTile = tileAt(player.x, player.y)
        var speedMult = if (turboTimer > 0f) 1.48f else 1.0f
        if (currentTile?.type == TileType.HAZARD) {
            when (worldTheme.hazardType) {
                HazardType.MUD, HazardType.QUICKSAND -> speedMult *= 0.65f
                HazardType.ICE -> speedMult *= 1.24f
                HazardType.ACID, HazardType.LAVA -> {
                    hazardTickTimer += dt
                    if (hazardTickTimer >= 0.45f) {
                        hazardTickTimer = 0f
                        applyDamageToPlayer(6f)
                    }
                }
            }
        }

        var nextX = player.x
        var nextY = player.y
        var nextHullAngle = player.hullAngleRad

        val joyMag = hypot(joyX, joyY)
        if (joyMag > 0.08f) {
            val moveSpeed = player.speed * speedMult
            val dx = joyX * moveSpeed * dt
            val dy = joyY * moveSpeed * dt

            val resolved = moveWithTileCollision(player.x, player.y, player.radius, dx, dy)
            nextX = resolved.first
            nextY = resolved.second
            nextHullAngle = atan2(joyY, joyX)

            if (graphicsQuality != GraphicsQuality.LOW) {
                treadDropTimer += dt
                if (treadDropTimer >= 0.09f) {
                    treadDropTimer = 0f
                    treadMarks.add(TreadMark(nextX, nextY, nextHullAngle, 0.42f))
                    if (treadMarks.size > 60) treadMarks.removeAt(0)
                }
            }
        }

        player = player.copy(
            x = nextX,
            y = nextY,
            hullAngleRad = nextHullAngle,
            currentFireTimer = fireTimer,
            currentSpecialTimer = specialTimer,
            shieldTimer = shieldTimer,
            turboTimer = turboTimer,
            recoilOffset = recoil
        )
    }

    private fun updateAutoAim() {
        val nearest = enemies.minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        lockedTargetId = nearest?.id
        val targetAngle = if (nearest != null) {
            atan2(nearest.y - player.y, nearest.x - player.x)
        } else {
            player.hullAngleRad
        }
        player = player.copy(turretAngleRad = lerpAngle(player.turretAngleRad, targetAngle, 0.28f))
    }

    private fun tryPlayerFire() {
        if (player.currentFireTimer > 0f) return
        val fireRateMult = if (player.turboTimer > 0f) 0.65f else 1f
        val def = GameCatalog.tanks.firstOrNull { it.specialAbility == player.specialAbility }
        val projSpeed = def?.projectileSpeed ?: 480f
        spawnPlayerProjectile(
            angleRad = player.turretAngleRad,
            damage = player.damage,
            speed = projSpeed,
            color = player.accentColor
        )
        player = player.copy(
            currentFireTimer = player.fireCooldownSec * fireRateMult,
            recoilOffset = 6f
        )
        callbacks.onSfx(
            if (player.specialAbility == SpecialAbilityType.LASER_BEAM) SoundEffect.LASER_FIRE
            else SoundEffect.CANNON_FIRE
        )
        callbacks.onVibrateShot()
    }

    private fun spawnPlayerProjectile(
        angleRad: Float,
        damage: Float,
        speed: Float,
        explosive: Float = 0f,
        piercing: Boolean = false,
        color: Color = player.accentColor
    ) {
        val muzzleDist = player.radius + 10f
        projectiles.add(
            Projectile(
                id = nextId++,
                fromPlayer = true,
                x = player.x + cos(angleRad) * muzzleDist,
                y = player.y + sin(angleRad) * muzzleDist,
                vx = cos(angleRad) * speed,
                vy = sin(angleRad) * speed,
                radius = if (explosive > 0f) 7f else 5.5f,
                damage = damage,
                color = color,
                explosiveRadius = explosive,
                piercing = piercing
            )
        )
    }

    private fun updateEnemies(dt: Float) {
        val baseCore = findBaseCoreTile()
        for (i in enemies.indices) {
            var e = enemies[i]
            val stun = (e.stunTimer - dt).coerceAtLeast(0f)
            val slow = (e.slowTimer - dt).coerceAtLeast(0f)
            val shield = (e.shieldTimer - dt).coerceAtLeast(0f)
            var fireTimer = (e.currentFireTimer - dt).coerceAtLeast(0f)
            var aiTimer = e.aiTimer + dt
            var strafeSign = e.aiStrafeSign
            if (aiTimer > 2.4f) {
                aiTimer = 0f
                strafeSign = -strafeSign
            }

            if (stun > 0f) {
                enemies[i] = e.copy(stunTimer = stun, slowTimer = slow, shieldTimer = shield, aiTimer = aiTimer, aiStrafeSign = strafeSign)
                continue
            }

            // Determine primary target (base core in Base Defense if closer or randomly prioritized, else player)
            val targetX: Float
            val targetY: Float
            if (mission.objectiveType == MissionObjectiveType.BASE_DEFENSE && baseCore != null && i % 2 == 1) {
                targetX = (baseCore.col + 0.5f) * TILE_SIZE
                targetY = (baseCore.row + 0.5f) * TILE_SIZE
            } else {
                targetX = player.x
                targetY = player.y
            }

            val dxToTarget = targetX - e.x
            val dyToTarget = targetY - e.y
            val dist = hypot(dxToTarget, dyToTarget).coerceAtLeast(1f)
            val angleToTarget = atan2(dyToTarget, dxToTarget)

            val preferredDist = when (e.archetype) {
                EnemyTankArchetype.SCOUT -> 120f
                EnemyTankArchetype.BRUISER -> 175f
                EnemyTankArchetype.SNIPER -> 320f
                EnemyTankArchetype.ARTILLERY -> 340f
                EnemyTankArchetype.SHIELDED -> 190f
                EnemyTankArchetype.BOSS -> 220f
            }

            val speedFactor = if (slow > 0f) 0.5f else 1f
            val moveSpeed = e.speed * speedFactor

            val forwardComponent = when {
                dist > preferredDist + 35f -> 1f
                dist < preferredDist - 35f -> -0.55f
                else -> 0.15f
            }
            val strafeAngle = angleToTarget + (PI.toFloat() / 2f) * strafeSign
            val vx = (cos(angleToTarget) * forwardComponent + cos(strafeAngle) * 0.55f) * moveSpeed
            val vy = (sin(angleToTarget) * forwardComponent + sin(strafeAngle) * 0.55f) * moveSpeed

            val moved = moveWithTileCollision(e.x, e.y, e.radius, vx * dt, vy * dt)
            val hullAngle = atan2(vy, vx)

            // Shielded archetype toggles energy shield periodically
            val nextShield = if (e.archetype == EnemyTankArchetype.SHIELDED && shield <= 0f && aiTimer < 0.05f) {
                2.5f
            } else shield

            // Firing logic
            if (fireTimer <= 0f && dist < 680f) {
                fireTimer = e.fireCooldownSec
                val muzzle = e.radius + 10f
                when (e.archetype) {
                    EnemyTankArchetype.BOSS -> {
                        val spread = if (e.hp < e.maxHp * 0.5f) listOf(-0.28f, -0.14f, 0f, 0.14f, 0.28f) else listOf(-0.18f, 0f, 0.18f)
                        spread.forEach { offset ->
                            val a = angleToTarget + offset
                            projectiles.add(
                                Projectile(
                                    id = nextId++,
                                    fromPlayer = false,
                                    x = e.x + cos(a) * muzzle,
                                    y = e.y + sin(a) * muzzle,
                                    vx = cos(a) * 320f,
                                    vy = sin(a) * 320f,
                                    radius = 7.5f,
                                    damage = e.damage,
                                    color = Color(0xFFF59E0B),
                                    explosiveRadius = 24f
                                )
                            )
                        }
                    }
                    EnemyTankArchetype.SNIPER -> {
                        projectiles.add(
                            Projectile(
                                id = nextId++,
                                fromPlayer = false,
                                x = e.x + cos(angleToTarget) * muzzle,
                                y = e.y + sin(angleToTarget) * muzzle,
                                vx = cos(angleToTarget) * 480f,
                                vy = sin(angleToTarget) * 480f,
                                radius = 5f,
                                damage = e.damage,
                                color = Color(0xFFD8B4FE)
                            )
                        )
                    }
                    EnemyTankArchetype.ARTILLERY -> {
                        projectiles.add(
                            Projectile(
                                id = nextId++,
                                fromPlayer = false,
                                x = e.x + cos(angleToTarget) * muzzle,
                                y = e.y + sin(angleToTarget) * muzzle,
                                vx = cos(angleToTarget) * 265f,
                                vy = sin(angleToTarget) * 265f,
                                radius = 8f,
                                damage = e.damage,
                                color = Color(0xFFBEF264),
                                explosiveRadius = 46f
                            )
                        )
                    }
                    else -> {
                        projectiles.add(
                            Projectile(
                                id = nextId++,
                                fromPlayer = false,
                                x = e.x + cos(angleToTarget) * muzzle,
                                y = e.y + sin(angleToTarget) * muzzle,
                                vx = cos(angleToTarget) * 330f,
                                vy = sin(angleToTarget) * 330f,
                                radius = 5.5f,
                                damage = e.damage,
                                color = e.archetype.accentColor
                            )
                        )
                    }
                }
            }

            enemies[i] = e.copy(
                x = moved.first,
                y = moved.second,
                hullAngleRad = hullAngle,
                turretAngleRad = angleToTarget,
                currentFireTimer = fireTimer,
                shieldTimer = nextShield,
                stunTimer = stun,
                slowTimer = slow,
                aiTimer = aiTimer,
                aiStrafeSign = strafeSign
            )
        }
    }

    private fun updateProjectiles(dt: Float) {
        val toRemove = mutableSetOf<Int>()
        for (idx in projectiles.indices) {
            val p = projectiles[idx]
            val nx = p.x + p.vx * dt
            val ny = p.y + p.vy * dt
            val life = p.lifeSec - dt

            if (life <= 0f || nx < 0f || ny < 0f || nx > arenaWidth || ny > arenaHeight) {
                toRemove.add(idx)
                continue
            }

            // Tile collision
            val hitTile = tileAt(nx, ny)
            if (hitTile != null && isSolidTile(hitTile.type)) {
                if (!p.piercing || hitTile.type == TileType.WALL_STEEL) {
                    handleTileHit(hitTile, p)
                    toRemove.add(idx)
                    continue
                }
            }

            if (p.fromPlayer) {
                var hitEnemy = false
                for (eIdx in enemies.indices.reversed()) {
                    val e = enemies[eIdx]
                    if (hypot(nx - e.x, ny - e.y) <= e.radius + p.radius) {
                        damageEnemy(eIdx, p.damage)
                        if (p.explosiveRadius > 0f) {
                            spawnExplosion(nx, ny, p.color, big = false)
                        } else {
                            spawnHitSparks(nx, ny, p.color)
                        }
                        hitEnemy = true
                        if (!p.piercing) break
                    }
                }
                if (hitEnemy && !p.piercing) {
                    toRemove.add(idx)
                    continue
                }
            } else {
                if (hypot(nx - player.x, ny - player.y) <= player.radius + p.radius) {
                    applyDamageToPlayer(p.damage)
                    spawnHitSparks(nx, ny, p.color)
                    toRemove.add(idx)
                    continue
                }
            }

            projectiles[idx] = p.copy(x = nx, y = ny, lifeSec = life)
        }

        toRemove.sortedDescending().forEach { idx ->
            if (idx in projectiles.indices) projectiles.removeAt(idx)
        }
    }

    private fun handleTileHit(cell: TileCell, projectile: Projectile) {
        when (cell.type) {
            TileType.WALL_BRICK, TileType.CRATE_REPAIR, TileType.CRATE_AMMO -> {
                val nextHp = cell.hp - projectile.damage
                if (nextHp <= 0f) {
                    tileGrid[cell.row][cell.col] = cell.copy(type = TileType.EMPTY, hp = 0f)
                    val cx = (cell.col + 0.5f) * TILE_SIZE
                    val cy = (cell.row + 0.5f) * TILE_SIZE
                    spawnExplosion(cx, cy, worldTheme.wallBrickColor, big = false)
                    callbacks.onSfx(SoundEffect.EXPLOSION_SMALL)
                    if (cell.type == TileType.CRATE_REPAIR) {
                        pickups.add(PickupItem(nextId++, cx, cy, PickupType.REPAIR_HP))
                    } else if (cell.type == TileType.CRATE_AMMO) {
                        pickups.add(PickupItem(nextId++, cx, cy, PickupType.COIN_PACK))
                    }
                } else {
                    tileGrid[cell.row][cell.col] = cell.copy(hp = nextHp)
                    spawnHitSparks(projectile.x, projectile.y, worldTheme.wallBrickColor)
                }
            }
            TileType.BASE_CORE -> {
                if (!projectile.fromPlayer) {
                    val nextHp = (cell.hp - projectile.damage).coerceAtLeast(0f)
                    tileGrid[cell.row][cell.col] = cell.copy(hp = nextHp)
                    spawnHitSparks(projectile.x, projectile.y, Color(0xFF38BDF8))
                }
            }
            TileType.WALL_STEEL -> {
                spawnHitSparks(projectile.x, projectile.y, Color(0xFFCBD5E1))
            }
            else -> {}
        }
    }

    private fun damageEnemy(enemyIndex: Int, rawDamage: Float) {
        if (enemyIndex !in enemies.indices) return
        val e = enemies[enemyIndex]
        val finalDamage = if (e.shieldTimer > 0f) rawDamage * 0.5f else rawDamage
        damageDealt += finalDamage.toLong()
        val nextHp = e.hp - finalDamage
        addFloatingText(e.x, e.y - e.radius, "-${finalDamage.toInt()}", Color(0xFFFBBF24))

        if (nextHp <= 0f) {
            enemies.removeAt(enemyIndex)
            killsCount++
            val isBoss = e.archetype == EnemyTankArchetype.BOSS
            spawnExplosion(e.x, e.y, e.archetype.accentColor, big = isBoss)
            callbacks.onSfx(if (isBoss) SoundEffect.EXPLOSION_BIG else SoundEffect.EXPLOSION_SMALL)
            if (isBoss) callbacks.onVibrateExplosion()
            if (graphicsQuality != GraphicsQuality.LOW) {
                shakeMagnitude = if (isBoss) 14f else 6f
            }
            if (rng.nextFloat() < 0.45f || isBoss) {
                val pType = if (rng.nextFloat() < 0.35f) PickupType.REPAIR_HP else PickupType.COIN_PACK
                pickups.add(PickupItem(nextId++, e.x, e.y, pType))
            }
        } else {
            enemies[enemyIndex] = e.copy(hp = nextHp)
            callbacks.onSfx(SoundEffect.HIT_ARMOR)
        }
    }

    private fun applyDamageToPlayer(rawDamage: Float) {
        if (player.shieldTimer > 0f) {
            addFloatingText(player.x, player.y - player.radius, "SHIELDED", Color(0xFF38BDF8))
            callbacks.onSfx(SoundEffect.HIT_ARMOR)
            return
        }
        val nextHp = (player.hp - rawDamage).coerceAtLeast(0f)
        player = player.copy(hp = nextHp)
        if (graphicsQuality != GraphicsQuality.LOW) {
            shakeMagnitude = 7f
        }
        addFloatingText(player.x, player.y - player.radius, "-${rawDamage.toInt()}", Color(0xFFEF4444))
        callbacks.onSfx(SoundEffect.HIT_ARMOR)
    }

    private fun updatePickups(dt: Float) {
        val iterator = pickups.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            if (hypot(item.x - player.x, item.y - player.y) <= player.radius + 18f) {
                when (item.type) {
                    PickupType.REPAIR_HP -> {
                        val heal = player.maxHp * 0.25f
                        player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp))
                        addFloatingText(player.x, player.y - 24f, "+${heal.toInt()} HP", Color(0xFF4ADE80))
                    }
                    PickupType.COIN_PACK -> {
                        val bonus = 25 + mission.worldId * 10
                        coinsCollected += bonus
                        addFloatingText(player.x, player.y - 24f, "+$bonus COINS", Color(0xFFFBBF24))
                    }
                    PickupType.SHIELD_CHARGE -> {
                        player = player.copy(shieldTimer = 3.5f)
                        addFloatingText(player.x, player.y - 24f, "+SHIELD", Color(0xFF38BDF8))
                    }
                }
                callbacks.onSfx(SoundEffect.POWERUP)
                iterator.remove()
            } else if (item.lifeSec - dt <= 0f) {
                iterator.remove()
            } else {
                val idx = pickups.indexOf(item)
                if (idx >= 0) pickups[idx] = item.copy(lifeSec = item.lifeSec - dt)
            }
        }
    }

    private fun updateEffects(dt: Float) {
        for (i in particles.indices.reversed()) {
            val pt = particles[i]
            val rem = pt.lifeSec - dt
            if (rem <= 0f) particles.removeAt(i)
            else particles[i] = pt.copy(
                x = pt.x + pt.vx * dt,
                y = pt.y + pt.vy * dt,
                lifeSec = rem
            )
        }
        for (i in laserFlashes.indices.reversed()) {
            val lf = laserFlashes[i]
            val rem = lf.lifeSec - dt
            if (rem <= 0f) laserFlashes.removeAt(i)
            else laserFlashes[i] = lf.copy(lifeSec = rem)
        }
        for (i in floatingTexts.indices.reversed()) {
            val ft = floatingTexts[i]
            val rem = ft.lifeSec - dt
            if (rem <= 0f) floatingTexts.removeAt(i)
            else floatingTexts[i] = ft.copy(y = ft.y - 26f * dt, lifeSec = rem)
        }
        for (i in treadMarks.indices.reversed()) {
            val tm = treadMarks[i]
            val nextAlpha = tm.alpha - dt * 0.14f
            if (nextAlpha <= 0f) treadMarks.removeAt(i)
            else treadMarks[i] = tm.copy(alpha = nextAlpha)
        }
    }

    private fun evaluateBattleOutcome() {
        if (player.hp <= 0f) {
            spawnExplosion(player.x, player.y, Color(0xFFEF4444), big = true)
            callbacks.onSfx(SoundEffect.EXPLOSION_BIG)
            callbacks.onVibrateExplosion()
            outcome = if (!reviveUsed) BattleOutcome.DEFEAT_PENDING_REVIVE else BattleOutcome.DEFEAT_FINAL
            return
        }

        if (mission.objectiveType == MissionObjectiveType.BASE_DEFENSE) {
            val core = findBaseCoreTile()
            if (core != null && core.hp <= 0f) {
                outcome = if (!reviveUsed) BattleOutcome.DEFEAT_PENDING_REVIVE else BattleOutcome.DEFEAT_FINAL
                return
            }
            if (elapsedSec >= mission.targetDurationSec && enemies.isEmpty() && pendingSpawns.isEmpty()) {
                outcome = BattleOutcome.VICTORY
                return
            }
        }

        if (mission.objectiveType == MissionObjectiveType.SURVIVAL) {
            if (elapsedSec >= mission.targetDurationSec) {
                outcome = BattleOutcome.VICTORY
            }
            return
        }

        if (enemies.isEmpty() && pendingSpawns.isEmpty()) {
            outcome = BattleOutcome.VICTORY
        }
    }

    private fun computeCurrentStars(): Int {
        val hpRatio = player.hp / player.maxHp
        return when {
            hpRatio >= 0.65f && elapsedSec <= mission.threeStarTimeSec -> 3
            hpRatio >= 0.35f -> 2
            else -> 1
        }
    }

    private fun moveWithTileCollision(x: Float, y: Float, radius: Float, dx: Float, dy: Float): Pair<Float, Float> {
        var nx = (x + dx).coerceIn(TILE_SIZE + radius, arenaWidth - TILE_SIZE - radius)
        if (collidesWithSolidTile(nx, y, radius)) {
            nx = x
        }
        var ny = (y + dy).coerceIn(TILE_SIZE + radius, arenaHeight - TILE_SIZE - radius)
        if (collidesWithSolidTile(nx, ny, radius)) {
            ny = y
        }
        return nx to ny
    }

    private fun collidesWithSolidTile(cx: Float, cy: Float, radius: Float): Boolean {
        val minCol = ((cx - radius) / TILE_SIZE).toInt().coerceIn(0, mission.arenaCols - 1)
        val maxCol = ((cx + radius) / TILE_SIZE).toInt().coerceIn(0, mission.arenaCols - 1)
        val minRow = ((cy - radius) / TILE_SIZE).toInt().coerceIn(0, mission.arenaRows - 1)
        val maxRow = ((cy + radius) / TILE_SIZE).toInt().coerceIn(0, mission.arenaRows - 1)

        for (r in minRow..maxRow) {
            for (c in minCol..maxCol) {
                if (isSolidTile(tileGrid[r][c].type)) return true
            }
        }
        return false
    }

    private fun isSolidTile(type: TileType): Boolean = when (type) {
        TileType.WALL_BRICK, TileType.WALL_STEEL, TileType.CRATE_REPAIR, TileType.CRATE_AMMO, TileType.BASE_CORE -> true
        else -> false
    }

    private fun tileAt(x: Float, y: Float): TileCell? {
        val c = (x / TILE_SIZE).toInt()
        val r = (y / TILE_SIZE).toInt()
        return tileGrid.getOrNull(r)?.getOrNull(c)
    }

    private fun findBaseCoreTile(): TileCell? {
        for (row in tileGrid) {
            for (cell in row) {
                if (cell.type == TileType.BASE_CORE) return cell
            }
        }
        return null
    }

    private fun spawnHitSparks(x: Float, y: Float, color: Color) {
        val count = when (graphicsQuality) {
            GraphicsQuality.LOW -> 2
            GraphicsQuality.MEDIUM -> 5
            GraphicsQuality.HIGH -> 8
        }
        repeat(count) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 60f + rng.nextFloat() * 140f
            particles.add(Particle(x, y, cos(ang) * spd, sin(ang) * spd, 3.5f, color, 0.25f, 0.25f))
        }
    }

    private fun spawnExplosion(x: Float, y: Float, accent: Color, big: Boolean) {
        val count = when (graphicsQuality) {
            GraphicsQuality.LOW -> if (big) 8 else 4
            GraphicsQuality.MEDIUM -> if (big) 14 else 8
            GraphicsQuality.HIGH -> if (big) 24 else 13
        }
        spawnRing(x, y, accent, if (big) 85f else 48f)
        repeat(count) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = (40f + rng.nextFloat() * 200f) * if (big) 1.3f else 1f
            val col = if (it % 2 == 0) accent else Color(0xFFEF4444)
            particles.add(Particle(x, y, cos(ang) * spd, sin(ang) * spd, if (big) 6.5f else 4.5f, col, 0.45f, 0.45f))
        }
    }

    private fun spawnRing(x: Float, y: Float, color: Color, radius: Float) {
        particles.add(Particle(x, y, 0f, 0f, radius, color, 0.35f, 0.35f, isRing = true))
    }

    private fun addFloatingText(x: Float, y: Float, text: String, color: Color) {
        if (graphicsQuality == GraphicsQuality.LOW) return
        floatingTexts.add(FloatingText(x, y, text, color, 0.85f))
    }

    private fun lerpAngle(from: Float, to: Float, fraction: Float): Float {
        var diff = (to - from) % (2f * PI.toFloat())
        if (diff > PI) diff -= 2f * PI.toFloat()
        if (diff < -PI) diff += 2f * PI.toFloat()
        return from + diff * fraction
    }
}
