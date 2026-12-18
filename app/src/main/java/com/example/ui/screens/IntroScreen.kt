package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.HullStyle
import com.example.game.drawDetailedTank
import com.example.localization.LocalStrings
import com.example.ui.theme.OliveArmor
import com.example.ui.theme.SteelBackground
import com.example.ui.theme.SteelDarkest
import com.example.ui.theme.SteelSurface
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalAmberLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun IntroScreen(
    onPlayClicked: () -> Unit
) {
    val strings = LocalStrings.current
    val loadProgress = remember { Animatable(0f) }
    val tankXProgress = remember { Animatable(-0.15f) }
    var readyToPlay by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "intro_pulse")
    val buttonPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "play_pulse"
    )
    val radarSweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "radar"
    )

    LaunchedEffect(Unit) {
        loadProgress.animateTo(1f, animationSpec = tween(1800, easing = LinearEasing))
        readyToPlay = true
    }

    LaunchedEffect(Unit) {
        while (true) {
            tankXProgress.snapTo(-0.15f)
            tankXProgress.animateTo(1.15f, animationSpec = tween(3400, easing = LinearEasing))
            delay(250)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A2636), SteelBackground, SteelDarkest)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Animated grid & rolling tank background canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStep = 56f
            var x = 0f
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(x, 0f), Offset(x, size.height), 1f)
                x += gridStep
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y), 1f)
                y += gridStep
            }

            // Road lane
            val roadY = size.height * 0.78f
            drawRect(
                color = Color(0xFF0E141D),
                topLeft = Offset(0f, roadY - 28f),
                size = androidx.compose.ui.geometry.Size(size.width, 56f)
            )
            drawLine(
                color = TacticalAmber.copy(alpha = 0.35f),
                start = Offset(0f, roadY),
                end = Offset(size.width, roadY),
                strokeWidth = 2f
            )

            // Rolling tank animation
            val tx = tankXProgress.value * size.width
            drawDetailedTank(
                x = tx,
                y = roadY,
                radius = 24f,
                hullAngleRad = 0f,
                turretAngleRad = -0.06f,
                primaryColor = OliveArmor,
                secondaryColor = Color(0xFF1E293B),
                accentColor = TacticalAmber,
                hullStyle = HullStyle.STANDARD,
                shieldActive = false,
                recoilOffset = 0f,
                isStunned = false
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Studio Logo Animation
            Surface(
                color = SteelSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = TacticalAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.studioName,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        letterSpacing = 2.sp
                    )
                }
            }

            // Animated Game Title
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                    color = TacticalAmberLight,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.loadingSystems,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { loadProgress.value },
                    color = TacticalAmber,
                    trackColor = SteelSurface,
                    modifier = Modifier
                        .width(280.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            // Play Button
            Box(
                modifier = Modifier.height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = readyToPlay,
                    enter = fadeIn(tween(300)) + scaleIn(tween(300))
                ) {
                    Button(
                        onClick = onPlayClicked,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalAmber,
                            contentColor = SteelDarkest
                        ),
                        modifier = Modifier
                            .scale(buttonPulse)
                            .width(210.dp)
                            .height(54.dp)
                            .testTag("intro_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.play,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
