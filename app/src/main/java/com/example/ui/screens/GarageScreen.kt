package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UpgradeType
import com.example.data.local.TankProgressEntity
import com.example.domain.CurrencyType
import com.example.domain.GameCatalog
import com.example.localization.LocalStrings
import com.example.ui.components.ResourceTopBar
import com.example.ui.components.TacticalButton
import com.example.ui.components.TankTurntableCanvas
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.PurpleSpecial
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
fun GarageScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val tanksProgress by viewModel.tanks.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var inspectedTankId by remember { mutableIntStateOf(profile.selectedTankId) }
    val progressMap = tanksProgress.associateBy { it.tankId }
    val tankDef = GameCatalog.tankById(inspectedTankId)
    val tankProg = progressMap[inspectedTankId] ?: TankProgressEntity(inspectedTankId, unlocked = inspectedTankId == 1)
    val activeSkin = GameCatalog.skinById(tankProg.selectedSkinId)
    val useSkin = activeSkin.id != "default"
    val ownedSkins = tankProg.unlockedSkinSet()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151D28), SteelBackground, SteelDarkest)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ResourceTopBar(
            title = strings.garage,
            profile = profile,
            isOnline = isOnline,
            onBack = {
                viewModel.playClick()
                onBack()
            }
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: 10 Unlockable Tanks List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight()
            ) {
                items(GameCatalog.tanks, key = { it.id }) { def ->
                    val prog = progressMap[def.id]
                    val unlocked = prog?.unlocked ?: (def.id == 1)
                    val isInspected = def.id == inspectedTankId
                    val isEquipped = profile.selectedTankId == def.id

                    Surface(
                        color = if (isInspected) SteelSurfaceElevated else SteelSurface,
                        border = BorderStroke(
                            width = if (isInspected) 2.dp else 1.dp,
                            color = if (isInspected) TacticalAmber else SteelBorder
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("garage_tank_item_${def.id}")
                            .clickable {
                                viewModel.playClick()
                                inspectedTankId = def.id
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = def.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = def.roleTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) def.accentColor else TextMuted
                                )
                            }
                            when {
                                isEquipped -> Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = strings.equipped,
                                    tint = EmeraldHealth,
                                    modifier = Modifier.size(18.dp)
                                )
                                !unlocked -> Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = strings.locked,
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Center: 3D-style 2D Turntable Presentation & Skins
            Surface(
                color = SteelSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = tankDef.name.uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TacticalAmber
                        )
                        Text(
                            text = tankDef.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TankTurntableCanvas(
                        primaryColor = if (useSkin) activeSkin.primaryTint else tankDef.primaryColor,
                        secondaryColor = if (useSkin) activeSkin.secondaryTint else SteelDarkest,
                        accentColor = if (useSkin) activeSkin.accentTint else tankDef.accentColor,
                        hullStyle = tankDef.hullStyle,
                        scaleMultiplier = 1.05f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    // Skins Strip
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.skins,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(GameCatalog.skins, key = { it.id }) { skin ->
                                val isOwned = skin.id in ownedSkins
                                val isActive = tankProg.selectedSkinId == skin.id
                                Surface(
                                    color = if (isActive) skin.accentTint.copy(alpha = 0.22f) else SteelDarkest,
                                    border = BorderStroke(
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) skin.accentTint else SteelBorder
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .testTag("garage_skin_${skin.id}")
                                        .clickable(enabled = tankProg.unlocked) {
                                            viewModel.unlockOrEquipSkin(tankDef.id, skin.id)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .background(skin.primaryTint, CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isOwned) skin.name else "${skin.price} ${if (skin.currency == CurrencyType.DIAMONDS) "◆" else "C"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) TextPrimary else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Upgrades & Unlock/Equip Action
            Surface(
                color = SteelSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(0.34f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UpgradeRow(
                            label = strings.armorStat,
                            valueText = "${GameCatalog.effectiveHp(tankDef, tankProg.healthLevel).toInt()} HP",
                            level = tankProg.healthLevel,
                            accent = EmeraldHealth,
                            canUpgrade = tankProg.unlocked && tankProg.healthLevel < 10,
                            costCoins = viewModel.upgradeCost(tankProg.healthLevel),
                            onUpgrade = { viewModel.upgradeTank(tankDef.id, UpgradeType.HEALTH) },
                            testTag = "upgrade_health_button"
                        )

                        UpgradeRow(
                            label = strings.speedStat,
                            valueText = "${GameCatalog.effectiveSpeed(tankDef, tankProg.speedLevel).toInt()} SPD",
                            level = tankProg.speedLevel,
                            accent = TacticalAmber,
                            canUpgrade = tankProg.unlocked && tankProg.speedLevel < 10,
                            costCoins = viewModel.upgradeCost(tankProg.speedLevel),
                            onUpgrade = { viewModel.upgradeTank(tankDef.id, UpgradeType.SPEED) },
                            testTag = "upgrade_speed_button"
                        )

                        UpgradeRow(
                            label = strings.abilityStat,
                            valueText = "${GameCatalog.effectiveDamage(tankDef, tankProg.abilityLevel).toInt()} DMG",
                            level = tankProg.abilityLevel,
                            accent = PurpleSpecial,
                            canUpgrade = tankProg.unlocked && tankProg.abilityLevel < 10,
                            costCoins = viewModel.upgradeCost(tankProg.abilityLevel),
                            onUpgrade = { viewModel.upgradeTank(tankDef.id, UpgradeType.ABILITY) },
                            testTag = "upgrade_ability_button"
                        )

                        Surface(
                            color = SteelDarkest,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PurpleSpecial.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = tankDef.specialAbility.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PurpleSpecial
                                )
                                Text(
                                    text = tankDef.specialAbility.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    // Bottom Unlock / Equip Button
                    when {
                        !tankProg.unlocked -> {
                            val unitLabel = if (tankDef.unlockCurrency == CurrencyType.DIAMONDS) strings.diamonds else strings.coins
                            TacticalButton(
                                text = "${strings.unlock} (${tankDef.unlockCost} $unitLabel)",
                                containerColor = if (tankDef.unlockCurrency == CurrencyType.DIAMONDS) DiamondCyan else TacticalAmber,
                                onClick = { viewModel.unlockTank(tankDef.id) },
                                testTag = "garage_unlock_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        profile.selectedTankId == tankDef.id -> {
                            TacticalButton(
                                text = strings.equipped,
                                containerColor = EmeraldHealth,
                                enabled = false,
                                onClick = {},
                                testTag = "garage_equipped_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            TacticalButton(
                                text = strings.equip,
                                onClick = { viewModel.selectTank(tankDef.id) },
                                testTag = "garage_equip_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    label: String,
    valueText: String,
    level: Int,
    accent: Color,
    canUpgrade: Boolean,
    costCoins: Int,
    onUpgrade: () -> Unit,
    testTag: String
) {
    val strings = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "LVL $level/10 • $valueText",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinearProgressIndicator(
                progress = { (level / 10f).coerceIn(0f, 1f) },
                color = accent,
                trackColor = SteelDarkest,
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            TacticalButton(
                text = if (level >= 10) strings.maxLevel else "$costCoins",
                enabled = canUpgrade,
                containerColor = accent,
                onClick = onUpgrade,
                testTag = testTag,
                modifier = Modifier.width(88.dp)
            )
        }
    }
}
