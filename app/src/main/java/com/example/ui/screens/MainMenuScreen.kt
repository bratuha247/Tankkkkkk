package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.GameCatalog
import com.example.domain.MissionGenerator
import com.example.localization.LocalStrings
import com.example.platform.AdAvailability
import com.example.ui.components.ResourceTopBar
import com.example.ui.components.TacticalButton
import com.example.ui.components.TankTurntableCanvas
import com.example.ui.components.worldName
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.PurpleSpecial
import com.example.ui.theme.SteelBackground
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelDarkest
import com.example.ui.theme.SteelSurface
import com.example.ui.theme.SteelSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel

private data class MenuTileSpec(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val badgeCount: Int = 0,
    val onClick: () -> Unit
)

@Composable
fun MainMenuScreen(
    viewModel: MainViewModel,
    onPlayNextMission: (Int) -> Unit,
    onOpenMissions: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenDailyRewards: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStatistics: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? Activity

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val tanks by viewModel.tanks.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val adAvailability by viewModel.adAvailability.collectAsStateWithLifecycle()

    val selectedTankProgress = tanks.firstOrNull { it.tankId == profile.selectedTankId }
    val tankDef = GameCatalog.tankById(profile.selectedTankId)
    val skin = GameCatalog.skinById(selectedTankProgress?.selectedSkinId ?: "default")
    val useSkin = skin.id != "default"

    val nextMissionId = viewModel.nextPlayableMissionId()
    val nextMission = MissionGenerator.getMission(nextMissionId)

    val dailyBadge = if (viewModel.canClaimDailyToday()) 1 else 0
    val achievementBadge = viewModel.unclaimedAchievementsCount()

    val menuTiles = listOf(
        MenuTileSpec(strings.missions, Icons.Default.Map, EmeraldHealth, "menu_missions", onClick = onOpenMissions),
        MenuTileSpec(strings.garage, Icons.Default.Build, TacticalAmber, "menu_garage", onClick = onOpenGarage),
        MenuTileSpec(strings.shop, Icons.Default.ShoppingCart, DiamondCyan, "menu_shop", onClick = onOpenShop),
        MenuTileSpec(strings.achievements, Icons.Default.EmojiEvents, PurpleSpecial, "menu_achievements", badgeCount = achievementBadge, onClick = onOpenAchievements),
        MenuTileSpec(strings.dailyRewards, Icons.Default.CardGiftcard, Color(0xFFFB923C), "menu_daily", badgeCount = dailyBadge, onClick = onOpenDailyRewards),
        MenuTileSpec(strings.statistics, Icons.Default.BarChart, Color(0xFF2DD4BF), "menu_stats", onClick = onOpenStatistics),
        MenuTileSpec(strings.settings, Icons.Default.Settings, TextSecondary, "menu_settings", onClick = onOpenSettings)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF151E2B), SteelBackground, SteelDarkest)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ResourceTopBar(
            title = "${strings.commander} • ${strings.appTitle}",
            profile = profile,
            isOnline = isOnline
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Hero Tank Showcase + Primary PLAY Card
            Surface(
                color = SteelSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = tankDef.name.uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = TacticalAmber
                            )
                            Text(
                                text = "${tankDef.roleTag} • ${tankDef.specialAbility.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            color = SteelDarkest,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SteelBorder)
                        ) {
                            Text(
                                text = "M-$nextMissionId • ${worldName(nextMission.worldId, strings)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    TankTurntableCanvas(
                        primaryColor = if (useSkin) skin.primaryTint else tankDef.primaryColor,
                        secondaryColor = if (useSkin) skin.secondaryTint else SteelDarkest,
                        accentColor = if (useSkin) skin.accentTint else tankDef.accentColor,
                        hullStyle = tankDef.hullStyle,
                        scaleMultiplier = 1.05f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TacticalButton(
                            text = "${strings.play} #${nextMissionId}",
                            onClick = {
                                viewModel.playClick()
                                onPlayNextMission(nextMissionId)
                            },
                            testTag = "menu_play_button",
                            modifier = Modifier.weight(1f)
                        )

                        if (isOnline) {
                            TacticalButton(
                                text = "+300",
                                containerColor = EmeraldHealth,
                                contentColor = SteelDarkest,
                                enabled = adAvailability == AdAvailability.READY,
                                onClick = { viewModel.watchAdForBonusCoins(activity) },
                                testTag = "menu_watch_ad_coins",
                                modifier = Modifier.width(96.dp)
                            )
                        }
                    }
                }
            }

            // Right Navigation Grid
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(menuTiles) { tile ->
                        Surface(
                            color = SteelSurfaceElevated.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .testTag(tile.tag)
                                .clickable {
                                    viewModel.playClick()
                                    tile.onClick()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (tile.badgeCount > 0) {
                                                Badge(containerColor = CrimsonAlert) {
                                                    Text(
                                                        text = tile.badgeCount.toString(),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(tile.accent.copy(alpha = 0.16f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.title,
                                                tint = tile.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = tile.accent.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 8th slot in the 2x4 grid: Quick Play / Bonus Ad Card
                    item {
                        Surface(
                            color = if (isOnline) EmeraldHealth.copy(alpha = 0.15f) else SteelSurface.copy(alpha = 0.7f),
                            border = BorderStroke(
                                1.dp,
                                if (isOnline) EmeraldHealth.copy(alpha = 0.6f) else SteelBorder
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .testTag("menu_quick_deploy_or_ad")
                                .clickable {
                                    if (isOnline && adAvailability == AdAvailability.READY) {
                                        viewModel.watchAdForBonusCrate(activity)
                                    } else {
                                        viewModel.playClick()
                                        onPlayNextMission(nextMissionId)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Default.PlayCircle else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isOnline) EmeraldHealth else TacticalAmber,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isOnline) strings.watchAdBonus else "${strings.startMission} #$nextMissionId",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isOnline) {
                                            if (adAvailability == AdAvailability.READY) "+200 Coins • +5 Diamonds" else strings.loadingAd
                                        } else strings.offlineAdsUnavailable,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
