package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.domain.EnemyTankArchetype
import com.example.domain.HullStyle
import com.example.domain.SpecialAbilityType
import com.example.domain.TileType

enum class BattleOutcome {
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT_PENDING_REVIVE,
    DEFEAT_FINAL
}

enum class PickupType {
    REPAIR_HP,
    COIN_PACK,
    SHIELD_CHARGE
}

data class TileCell(
    val col: Int,
    val row: Int,
    val type: TileType,
    val hp: Float,
    val maxHp: Float
)

data class PlayerTankState(
    val x: Float,
    val y: Float,
    val radius: Float = 20f,
    val hullAngleRad: Float = 0f,
    val turretAngleRad: Float = 0f,
    val hp: Float,
    val maxHp: Float,
    val speed: Float,
    val damage: Float,
    val fireCooldownSec: Float,
    val currentFireTimer: Float = 0f,
    val specialAbility: SpecialAbilityType,
    val specialCooldownSec: Float,
    val currentSpecialTimer: Float = 0f,
    val shieldTimer: Float = 0f,
    val turboTimer: Float = 0f,
    val recoilOffset: Float = 0f,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val hullStyle: HullStyle
)

data class EnemyTankState(
    val id: Int,
    val archetype: EnemyTankArchetype,
    val x: Float,
    val y: Float,
    val radius: Float,
    val hullAngleRad: Float = Math.PI.toFloat(),
    val turretAngleRad: Float = Math.PI.toFloat(),
    val hp: Float,
    val maxHp: Float,
    val speed: Float,
    val damage: Float,
    val fireCooldownSec: Float,
    val currentFireTimer: Float,
    val shieldTimer: Float = 0f,
    val stunTimer: Float = 0f,
    val slowTimer: Float = 0f,
    val aiStrafeSign: Float = 1f,
    val aiTimer: Float = 0f
)

data class Projectile(
    val id: Int,
    val fromPlayer: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val damage: Float,
    val color: Color,
    val explosiveRadius: Float = 0f,
    val piercing: Boolean = false,
    val lifeSec: Float = 3.0f
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val lifeSec: Float,
    val maxLifeSec: Float,
    val isRing: Boolean = false
)

data class LaserFlash(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val color: Color,
    val width: Float,
    val lifeSec: Float,
    val maxLifeSec: Float
)

data class FloatingText(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val lifeSec: Float
)

data class PickupItem(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: PickupType,
    val lifeSec: Float = 14f
)

data class TreadMark(
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val alpha: Float
)

data class CombatSnapshot(
    val missionId: Int,
    val worldId: Int,
    val arenaWidth: Float,
    val arenaHeight: Float,
    val tileSize: Float,
    val tiles: List<List<TileCell>>,
    val player: PlayerTankState,
    val enemies: List<EnemyTankState>,
    val projectiles: List<Projectile>,
    val particles: List<Particle>,
    val laserFlashes: List<LaserFlash>,
    val floatingTexts: List<FloatingText>,
    val pickups: List<PickupItem>,
    val treadMarks: List<TreadMark>,
    val baseCoreHp: Float,
    val baseCoreMaxHp: Float,
    val elapsedSec: Float,
    val remainingSpawns: Int,
    val killsCount: Int,
    val totalEnemyCount: Int,
    val coinsCollected: Int,
    val damageDealt: Long,
    val starsPreview: Int,
    val shakeMagnitude: Float,
    val reviveUsed: Boolean,
    val lockedTargetEnemyId: Int?,
    val outcome: BattleOutcome
)
