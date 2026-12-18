package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.GameCatalog
import com.example.localization.LocalStrings
import com.example.ui.components.ResourceTopBar
import com.example.ui.components.TacticalButton
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.SteelBackground
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelDarkest
import com.example.ui.theme.SteelSurface
import com.example.ui.theme.SteelSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AchievementsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val stateMap = achievements.associateBy { it.achievementId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151D28), SteelBackground, SteelDarkest)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ResourceTopBar(
            title = "${strings.achievements} (${achievements.count { it.unlocked }}/${GameCatalog.achievements.size})",
            profile = profile,
            isOnline = isOnline,
            onBack = {
                viewModel.playClick()
                onBack()
            }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(GameCatalog.achievements, key = { it.id }) { def ->
                val state = stateMap[def.id]
                val progress = state?.progress ?: 0
                val unlocked = state?.unlocked ?: false
                val claimed = state?.rewardClaimed ?: false

                Surface(
                    color = if (unlocked) SteelSurfaceElevated else SteelSurface,
                    border = BorderStroke(
                        width = if (unlocked && !claimed) 2.dp else 1.dp,
                        color = when {
                            claimed -> EmeraldHealth.copy(alpha = 0.5f)
                            unlocked -> TacticalAmber
                            else -> SteelBorder
                        }
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (unlocked) TacticalAmber else TextMuted,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = def.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) TextPrimary else TextSecondary
                                )
                                Text(
                                    text = def.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (progress.toFloat() / def.target).coerceIn(0f, 1f) },
                                    color = if (unlocked) EmeraldHealth else TacticalAmber,
                                    trackColor = SteelDarkest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "$progress / ${def.target}  •  +${def.rewardCoins} ${strings.coins}  +${def.rewardDiamonds} ◆",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DiamondCyan
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        when {
                            claimed -> TacticalButton(
                                text = strings.claimed,
                                containerColor = EmeraldHealth,
                                enabled = false,
                                onClick = {},
                                modifier = Modifier.width(104.dp)
                            )
                            unlocked -> TacticalButton(
                                text = strings.claim,
                                containerColor = TacticalAmber,
                                onClick = { viewModel.claimAchievement(def.id) },
                                testTag = "claim_achievement_${def.id}",
                                modifier = Modifier.width(104.dp)
                            )
                            else -> TacticalButton(
                                text = strings.locked,
                                enabled = false,
                                onClick = {},
                                modifier = Modifier.width(104.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
