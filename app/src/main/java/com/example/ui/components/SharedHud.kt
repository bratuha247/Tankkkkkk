package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayerProfileEntity
import com.example.domain.GameCatalog
import com.example.domain.HullStyle
import com.example.game.drawDetailedTank
import com.example.localization.AppStrings
import com.example.localization.LocalStrings
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelDarkest
import com.example.ui.theme.SteelSurface
import com.example.ui.theme.SteelSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

fun worldName(worldId: Int, strings: AppStrings): String = when (worldId) {
    1 -> strings.world1Name
    2 -> strings.world2Name
    3 -> strings.world3Name
    4 -> strings.world4Name
    else -> strings.world5Name
}

@Composable
fun ResourceTopBar(
    title: String,
    profile: PlayerProfileEntity,
    isOnline: Boolean,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val nextXp = GameCatalog.xpForNextLevel(profile.level).coerceAtLeast(1)
    val xpFraction = (profile.xp.toFloat() / nextXp).coerceIn(0f, 1f)

    Surface(
        color = SteelSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, SteelBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("top_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back,
                            tint = TacticalAmber
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${strings.levelLabel} ${profile.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        LinearProgressIndicator(
                            progress = { xpFraction },
                            color = TacticalAmber,
                            trackColor = SteelDarkest,
                            modifier = Modifier
                                .width(72.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Connectivity indicator
                Surface(
                    color = if (isOnline) EmeraldHealth.copy(alpha = 0.14f) else SteelDarkest,
                    border = BorderStroke(1.dp, if (isOnline) EmeraldHealth.copy(alpha = 0.5f) else SteelBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = if (isOnline) EmeraldHealth else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isOnline) strings.onlineBadge else strings.offlineBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) EmeraldHealth else TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                CurrencyChip(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = strings.coins,
                            tint = TacticalAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    value = profile.coins.toString(),
                    accentColor = TacticalAmber
                )

                CurrencyChip(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Diamond,
                            contentDescription = strings.diamonds,
                            tint = DiamondCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    value = profile.diamonds.toString(),
                    accentColor = DiamondCyan
                )
            }
        }
    }
}

@Composable
fun CurrencyChip(
    icon: @Composable () -> Unit,
    value: String,
    accentColor: Color
) {
    Surface(
        color = SteelDarkest,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TacticalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TacticalAmber,
    contentColor: Color = SteelDarkest,
    enabled: Boolean = true,
    testTag: String = ""
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = SteelSurfaceElevated,
            disabledContentColor = TextSecondary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .height(48.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TankTurntableCanvas(
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    hullStyle: HullStyle,
    modifier: Modifier = Modifier,
    scaleMultiplier: Float = 1f,
    showTurntable: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "turntable")
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "hull_spin"
    )
    val turretSweep by infinite.animateFloat(
        initialValue = -0.55f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "turret_sweep"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "ring_pulse"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (minOf(size.width, size.height) * 0.22f) * scaleMultiplier

        if (showTurntable) {
            // 3D-style elliptical perspective turntable rings
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.24f * pulse), Color.Transparent),
                    center = Offset(cx, cy + radius * 0.35f),
                    radius = radius * 2.4f
                ),
                topLeft = Offset(cx - radius * 2.1f, cy - radius * 0.9f),
                size = androidx.compose.ui.geometry.Size(radius * 4.2f, radius * 2.3f)
            )
            drawOval(
                color = SteelSurfaceElevated,
                topLeft = Offset(cx - radius * 1.75f, cy - radius * 0.65f),
                size = androidx.compose.ui.geometry.Size(radius * 3.5f, radius * 1.85f)
            )
            drawOval(
                color = accentColor.copy(alpha = 0.65f * pulse),
                topLeft = Offset(cx - radius * 1.75f, cy - radius * 0.65f),
                size = androidx.compose.ui.geometry.Size(radius * 3.5f, radius * 1.85f),
                style = Stroke(width = 3f)
            )
        }

        val bobY = sin(spinAngle * 2f) * 3f
        drawDetailedTank(
            x = cx,
            y = cy + bobY,
            radius = radius,
            hullAngleRad = spinAngle,
            turretAngleRad = spinAngle + turretSweep,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            accentColor = accentColor,
            hullStyle = hullStyle,
            shieldActive = false,
            recoilOffset = 0f,
            isStunned = false
        )
    }
}
