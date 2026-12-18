package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.domain.EnemyTankArchetype
import com.example.domain.HullStyle
import com.example.domain.TileType
import com.example.domain.WorldTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun BattleCanvas(
    snapshot: CombatSnapshot,
    modifier: Modifier = Modifier
) {
    val worldTheme = remember(snapshot.worldId) { WorldTheme.fromId(snapshot.worldId) }
    val textPaint = remember {
        Paint().apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val scale = min(size.width / snapshot.arenaWidth, size.height / snapshot.arenaHeight)
        val drawWidth = snapshot.arenaWidth * scale
        val drawHeight = snapshot.arenaHeight * scale
        val offsetX = (size.width - drawWidth) / 2f
        val offsetY = (size.height - drawHeight) / 2f

        val shakeX = if (snapshot.shakeMagnitude > 0f) ((Math.random().toFloat() - 0.5f) * snapshot.shakeMagnitude) else 0f
        val shakeY = if (snapshot.shakeMagnitude > 0f) ((Math.random().toFloat() - 0.5f) * snapshot.shakeMagnitude) else 0f

        drawRect(Color(0xFF090D12))

        translate(left = offsetX + shakeX, top = offsetY + shakeY) {
            drawContext.transform.scale(scale, scale, Offset.Zero)

            // 1. Tiled Battlefield Floor
            drawArenaFloor(snapshot, worldTheme)

            // 2. Tread Marks
            snapshot.treadMarks.forEach { tm ->
                rotate(degrees = (tm.angleRad * 180f / PI.toFloat()), pivot = Offset(tm.x, tm.y)) {
                    drawRect(
                        color = Color.Black.copy(alpha = tm.alpha * 0.45f),
                        topLeft = Offset(tm.x - 12f, tm.y - 13f),
                        size = Size(20f, 5f)
                    )
                    drawRect(
                        color = Color.Black.copy(alpha = tm.alpha * 0.45f),
                        topLeft = Offset(tm.x - 12f, tm.y + 8f),
                        size = Size(20f, 5f)
                    )
                }
            }

            // 3. Tiles (Walls, Crates, Hazards, Base Core)
            drawArenaTiles(snapshot, worldTheme)

            // 4. Pickups
            snapshot.pickups.forEach { pickup ->
                val pulse = 1f + 0.14f * sin(snapshot.elapsedSec * 7f)
                val pColor = when (pickup.type) {
                    PickupType.REPAIR_HP -> Color(0xFF22C55E)
                    PickupType.COIN_PACK -> Color(0xFFFBBF24)
                    PickupType.SHIELD_CHARGE -> Color(0xFF38BDF8)
                }
                drawCircle(pColor.copy(alpha = 0.25f), radius = 19f * pulse, center = Offset(pickup.x, pickup.y))
                drawRoundRect(
                    color = pColor,
                    topLeft = Offset(pickup.x - 11f, pickup.y - 11f),
                    size = Size(22f, 22f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.7f),
                    topLeft = Offset(pickup.x - 11f, pickup.y - 11f),
                    size = Size(22f, 22f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = 2f)
                )
            }

            // 5. Auto-Aim Target Reticle
            val lockedEnemy = snapshot.enemies.firstOrNull { it.id == snapshot.lockedTargetEnemyId }
            if (lockedEnemy != null) {
                val r = lockedEnemy.radius + 11f
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = 0.75f),
                    radius = r,
                    center = Offset(lockedEnemy.x, lockedEnemy.y),
                    style = Stroke(width = 2.5f)
                )
                drawLine(
                    color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                    start = Offset(snapshot.player.x, snapshot.player.y),
                    end = Offset(lockedEnemy.x, lockedEnemy.y),
                    strokeWidth = 2f
                )
            }

            // 6. Enemy Tanks
            snapshot.enemies.forEach { enemy ->
                drawDetailedTank(
                    x = enemy.x,
                    y = enemy.y,
                    radius = enemy.radius,
                    hullAngleRad = enemy.hullAngleRad,
                    turretAngleRad = enemy.turretAngleRad,
                    primaryColor = enemy.archetype.bodyColor,
                    secondaryColor = Color(0xFF1F2937),
                    accentColor = enemy.archetype.accentColor,
                    hullStyle = if (enemy.archetype == EnemyTankArchetype.BOSS) HullStyle.TITAN else HullStyle.HEAVY,
                    shieldActive = enemy.shieldTimer > 0f,
                    recoilOffset = 0f,
                    isStunned = enemy.stunTimer > 0f
                )
                // Enemy HP Bar
                val barW = enemy.radius * 2.1f
                val hpFrac = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)
                drawRect(Color.Black.copy(alpha = 0.65f), Offset(enemy.x - barW / 2f, enemy.y - enemy.radius - 12f), Size(barW, 5f))
                drawRect(
                    color = if (enemy.archetype == EnemyTankArchetype.BOSS) Color(0xFFF59E0B) else Color(0xFFEF4444),
                    topLeft = Offset(enemy.x - barW / 2f, enemy.y - enemy.radius - 12f),
                    size = Size(barW * hpFrac, 5f)
                )
            }

            // 7. Player Tank
            val p = snapshot.player
            drawDetailedTank(
                x = p.x,
                y = p.y,
                radius = p.radius,
                hullAngleRad = p.hullAngleRad,
                turretAngleRad = p.turretAngleRad,
                primaryColor = p.primaryColor,
                secondaryColor = p.secondaryColor,
                accentColor = p.accentColor,
                hullStyle = p.hullStyle,
                shieldActive = p.shieldTimer > 0f,
                recoilOffset = p.recoilOffset,
                isStunned = false
            )

            // 8. Laser Flashes
            snapshot.laserFlashes.forEach { lf ->
                val alpha = (lf.lifeSec / lf.maxLifeSec).coerceIn(0f, 1f)
                drawLine(
                    color = lf.color.copy(alpha = alpha),
                    start = Offset(lf.x1, lf.y1),
                    end = Offset(lf.x2, lf.y2),
                    strokeWidth = lf.width * alpha,
                    cap = StrokeCap.Round
                )
            }

            // 9. Projectiles
            snapshot.projectiles.forEach { proj ->
                drawCircle(proj.color.copy(alpha = 0.35f), radius = proj.radius * 2.1f, center = Offset(proj.x, proj.y))
                drawCircle(proj.color, radius = proj.radius, center = Offset(proj.x, proj.y))
                drawCircle(Color.White, radius = proj.radius * 0.45f, center = Offset(proj.x, proj.y))
            }

            // 10. Particles & Shockwave Rings
            snapshot.particles.forEach { pt ->
                val frac = (pt.lifeSec / pt.maxLifeSec).coerceIn(0f, 1f)
                if (pt.isRing) {
                    val curR = pt.radius * (1.15f - frac * 0.85f)
                    drawCircle(
                        color = pt.color.copy(alpha = frac * 0.7f),
                        radius = curR,
                        center = Offset(pt.x, pt.y),
                        style = Stroke(width = 5f * frac)
                    )
                } else {
                    drawCircle(
                        color = pt.color.copy(alpha = frac),
                        radius = pt.radius * frac,
                        center = Offset(pt.x, pt.y)
                    )
                }
            }

            // 11. Floating Combat Text
            snapshot.floatingTexts.forEach { ft ->
                textPaint.color = ft.color.copy(alpha = (ft.lifeSec / 0.85f).coerceIn(0f, 1f)).toArgb()
                textPaint.textSize = 18f
                drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, textPaint)
            }
        }
    }
}

private fun DrawScope.drawArenaFloor(snapshot: CombatSnapshot, theme: WorldTheme) {
    val ts = snapshot.tileSize
    for (r in snapshot.tiles.indices) {
        for (c in snapshot.tiles[r].indices) {
            val isAlt = (r + c) % 2 == 0
            val baseCol = if (isAlt) theme.groundPrimary else theme.groundSecondary
            drawRect(
                color = baseCol,
                topLeft = Offset(c * ts, r * ts),
                size = Size(ts + 0.5f, ts + 0.5f)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.08f),
                topLeft = Offset(c * ts, r * ts),
                size = Size(ts, ts),
                style = Stroke(width = 1f)
            )
        }
    }
}

private fun DrawScope.drawArenaTiles(snapshot: CombatSnapshot, theme: WorldTheme) {
    val ts = snapshot.tileSize
    for (row in snapshot.tiles) {
        for (cell in row) {
            val x = cell.col * ts
            val y = cell.row * ts
            when (cell.type) {
                TileType.WALL_STEEL -> {
                    drawRoundRect(theme.wallSteelColor, Offset(x + 2f, y + 2f), Size(ts - 4f, ts - 4f), CornerRadius(6f, 6f))
                    drawRoundRect(Color.White.copy(alpha = 0.18f), Offset(x + 5f, y + 5f), Size(ts - 10f, ts - 10f), CornerRadius(4f, 4f), style = Stroke(2f))
                    // Rivets
                    drawCircle(Color.Black.copy(alpha = 0.4f), 3f, Offset(x + 11f, y + 11f))
                    drawCircle(Color.Black.copy(alpha = 0.4f), 3f, Offset(x + ts - 11f, y + 11f))
                    drawCircle(Color.Black.copy(alpha = 0.4f), 3f, Offset(x + 11f, y + ts - 11f))
                    drawCircle(Color.Black.copy(alpha = 0.4f), 3f, Offset(x + ts - 11f, y + ts - 11f))
                }
                TileType.WALL_BRICK -> {
                    drawRoundRect(theme.wallBrickColor, Offset(x + 3f, y + 3f), Size(ts - 6f, ts - 6f), CornerRadius(4f, 4f))
                    drawLine(Color.Black.copy(alpha = 0.3f), Offset(x + 3f, y + ts * 0.5f), Offset(x + ts - 3f, y + ts * 0.5f), 2f)
                    drawLine(Color.Black.copy(alpha = 0.3f), Offset(x + ts * 0.5f, y + 3f), Offset(x + ts * 0.5f, y + ts * 0.5f), 2f)
                    if (cell.hp < cell.maxHp * 0.65f) {
                        drawLine(Color.Black.copy(alpha = 0.7f), Offset(x + 12f, y + 12f), Offset(x + ts - 14f, y + ts - 14f), 3f)
                    }
                }
                TileType.CRATE_REPAIR -> {
                    drawRoundRect(Color(0xFF15803D), Offset(x + 7f, y + 7f), Size(ts - 14f, ts - 14f), CornerRadius(6f, 6f))
                    drawRect(Color.White, Offset(x + ts * 0.44f, y + ts * 0.28f), Size(ts * 0.12f, ts * 0.44f))
                    drawRect(Color.White, Offset(x + ts * 0.28f, y + ts * 0.44f), Size(ts * 0.44f, ts * 0.12f))
                }
                TileType.CRATE_AMMO -> {
                    drawRoundRect(Color(0xFFB45309), Offset(x + 7f, y + 7f), Size(ts - 14f, ts - 14f), CornerRadius(6f, 6f))
                    drawRoundRect(Color(0xFFFDE047), Offset(x + 14f, y + 14f), Size(ts - 28f, ts - 28f), CornerRadius(4f, 4f), style = Stroke(3f))
                }
                TileType.HAZARD -> {
                    drawRoundRect(theme.hazardColor.copy(alpha = 0.55f), Offset(x + 4f, y + 4f), Size(ts - 8f, ts - 8f), CornerRadius(12f, 12f))
                }
                TileType.BASE_CORE -> {
                    val hpFrac = (cell.hp / cell.maxHp).coerceIn(0f, 1f)
                    drawCircle(Color(0xFF0EA5E9).copy(alpha = 0.25f), ts * 0.48f, Offset(x + ts / 2f, y + ts / 2f))
                    drawCircle(Color(0xFF0284C7), ts * 0.36f, Offset(x + ts / 2f, y + ts / 2f))
                    drawCircle(Color(0xFFE0F2FE), ts * 0.16f, Offset(x + ts / 2f, y + ts / 2f))
                    drawRect(Color.Black.copy(alpha = 0.7f), Offset(x + 6f, y - 6f), Size(ts - 12f, 6f))
                    drawRect(Color(0xFF38BDF8), Offset(x + 6f, y - 6f), Size((ts - 12f) * hpFrac, 6f))
                }
                TileType.EMPTY -> {}
            }
        }
    }
}

fun DrawScope.drawDetailedTank(
    x: Float,
    y: Float,
    radius: Float,
    hullAngleRad: Float,
    turretAngleRad: Float,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    hullStyle: HullStyle,
    shieldActive: Boolean,
    recoilOffset: Float,
    isStunned: Boolean
) {
    // Ground shadow
    drawCircle(Color.Black.copy(alpha = 0.38f), radius = radius * 1.15f, center = Offset(x + 3f, y + 4f))

    // Hull + Treads
    rotate(degrees = hullAngleRad * 180f / PI.toFloat(), pivot = Offset(x, y)) {
        val hullW = radius * 1.85f
        val hullH = radius * 1.45f
        val treadH = radius * 0.38f

        // Left & right armored treads
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(x - hullW * 0.54f, y - hullH * 0.58f),
            size = Size(hullW * 1.08f, treadH),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(x - hullW * 0.54f, y + hullH * 0.58f - treadH),
            size = Size(hullW * 1.08f, treadH),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Main hull plate
        if (hullStyle == HullStyle.STEALTH || hullStyle == HullStyle.APEX) {
            val path = Path().apply {
                moveTo(x + hullW * 0.56f, y)
                lineTo(x + hullW * 0.15f, y - hullH * 0.45f)
                lineTo(x - hullW * 0.5f, y - hullH * 0.42f)
                lineTo(x - hullW * 0.5f, y + hullH * 0.42f)
                lineTo(x + hullW * 0.15f, y + hullH * 0.45f)
                close()
            }
            drawPath(path, primaryColor)
            drawPath(path, accentColor.copy(alpha = 0.65f), style = Stroke(2f))
        } else {
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(x - hullW * 0.5f, y - hullH * 0.42f),
                size = Size(hullW, hullH * 0.84f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = secondaryColor,
                topLeft = Offset(x - hullW * 0.38f, y - hullH * 0.28f),
                size = Size(hullW * 0.72f, hullH * 0.56f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Front directional headlights / accent stripe
        drawRect(accentColor, Offset(x + hullW * 0.36f, y - hullH * 0.26f), Size(4f, 6f))
        drawRect(accentColor, Offset(x + hullW * 0.36f, y + hullH * 0.26f - 6f), Size(4f, 6f))
    }

    // Rotating Turret + Barrel
    rotate(degrees = turretAngleRad * 180f / PI.toFloat(), pivot = Offset(x, y)) {
        val barrelLen = when (hullStyle) {
            HullStyle.SNIPER, HullStyle.LASER -> radius * 1.65f
            HullStyle.TITAN, HullStyle.HEAVY -> radius * 1.4f
            else -> radius * 1.25f
        }
        val barrelH = when (hullStyle) {
            HullStyle.HEAVY, HullStyle.TITAN -> 9f
            else -> 6.5f
        }

        // Dual barrel for Titan/Coil, single for others
        if (hullStyle == HullStyle.TITAN || hullStyle == HullStyle.COIL) {
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(x - recoilOffset, y - barrelH - 2f),
                size = Size(barrelLen, barrelH * 0.75f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(x - recoilOffset, y + 2f),
                size = Size(barrelLen, barrelH * 0.75f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        } else {
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(x - recoilOffset, y - barrelH / 2f),
                size = Size(barrelLen, barrelH),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        // Glowing muzzle tip
        drawCircle(accentColor, radius = 3.2f, center = Offset(x + barrelLen - recoilOffset, y))

        // Turret dome
        drawCircle(primaryColor, radius = radius * 0.56f, center = Offset(x, y))
        drawCircle(secondaryColor, radius = radius * 0.36f, center = Offset(x, y))
        drawCircle(accentColor, radius = radius * 0.14f, center = Offset(x, y))
    }

    // Active Energy Shield
    if (shieldActive) {
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.20f),
            radius = radius * 1.45f,
            center = Offset(x, y)
        )
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.85f),
            radius = radius * 1.45f,
            center = Offset(x, y),
            style = Stroke(width = 3f)
        )
    }

    if (isStunned) {
        drawCircle(
            color = Color(0xFFA855F7).copy(alpha = 0.85f),
            radius = radius * 1.3f,
            center = Offset(x, y),
            style = Stroke(width = 2.5f)
        )
    }
}
