package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UpgradeType
import com.example.domain.CurrencyType
import com.example.domain.GameCatalog
import com.example.localization.LocalStrings
import com.example.platform.AdAvailability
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel

private enum class ShopTab {
    TANKS, SKINS, UPGRADES, COINS, DIAMONDS, OFFERS
}

@Composable
fun ShopScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? Activity

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val tanksProgress by viewModel.tanks.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val adAvailability by viewModel.adAvailability.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(ShopTab.TANKS) }
    val progressMap = tanksProgress.associateBy { it.tankId }
    val currentTankProg = viewModel.getSelectedTankProgress()
    val currentTankDef = GameCatalog.tankById(currentTankProg.tankId)

    val tabs = listOf(
        ShopTab.TANKS to strings.tanks,
        ShopTab.SKINS to strings.skins,
        ShopTab.UPGRADES to strings.upgrades,
        ShopTab.COINS to strings.coins,
        ShopTab.DIAMONDS to strings.diamonds,
        ShopTab.OFFERS to strings.specialOffers
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151D28), SteelBackground, SteelDarkest)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ResourceTopBar(
            title = strings.shop,
            profile = profile,
            isOnline = isOnline,
            onBack = {
                viewModel.playClick()
                onBack()
            }
        )

        // Category Tabs + Optional Rewarded Ad Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(tabs) { (tab, label) ->
                    val selected = activeTab == tab
                    Surface(
                        color = if (selected) TacticalAmber.copy(alpha = 0.22f) else SteelSurface,
                        border = BorderStroke(1.dp, if (selected) TacticalAmber else SteelBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("shop_tab_${tab.name.lowercase()}")
                            .clickable {
                                viewModel.playClick()
                                activeTab = tab
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TacticalAmber else TextPrimary
                            )
                        }
                    }
                }
            }

            if (isOnline) {
                Spacer(Modifier.width(8.dp))
                TacticalButton(
                    text = if (adAvailability == AdAvailability.READY) strings.watchAdCoins else strings.loadingAd,
                    containerColor = EmeraldHealth,
                    enabled = adAvailability == AdAvailability.READY,
                    onClick = { viewModel.watchAdForBonusCoins(activity) },
                    testTag = "shop_watch_ad_coins"
                )
            }
        }

        // Active Tab Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (activeTab) {
                ShopTab.TANKS -> {
                    items(GameCatalog.tanks, key = { it.id }) { tank ->
                        val unlocked = progressMap[tank.id]?.unlocked ?: (tank.id == 1)
                        val equipped = profile.selectedTankId == tank.id
                        ShopItemCard(
                            title = tank.name,
                            subtitle = "${tank.roleTag} • ${tank.specialAbility.title}",
                            preview = {
                                TankTurntableCanvas(
                                    primaryColor = tank.primaryColor,
                                    secondaryColor = SteelDarkest,
                                    accentColor = tank.accentColor,
                                    hullStyle = tank.hullStyle,
                                    scaleMultiplier = 0.9f,
                                    showTurntable = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                )
                            },
                            buttonLabel = when {
                                equipped -> strings.equipped
                                unlocked -> strings.equip
                                else -> "${tank.unlockCost} ${if (tank.unlockCurrency == CurrencyType.DIAMONDS) "◆" else strings.coins}"
                            },
                            buttonColor = when {
                                equipped -> EmeraldHealth
                                unlocked -> TacticalAmber
                                tank.unlockCurrency == CurrencyType.DIAMONDS -> DiamondCyan
                                else -> TacticalAmber
                            },
                            enabled = !equipped,
                            onAction = {
                                if (unlocked) viewModel.selectTank(tank.id) else viewModel.unlockTank(tank.id)
                            }
                        )
                    }
                }

                ShopTab.SKINS -> {
                    val ownedSkins = currentTankProg.unlockedSkinSet()
                    items(GameCatalog.skins, key = { it.id }) { skin ->
                        val owned = skin.id in ownedSkins
                        val equipped = currentTankProg.selectedSkinId == skin.id
                        ShopItemCard(
                            title = skin.name,
                            subtitle = currentTankDef.name,
                            preview = {
                                TankTurntableCanvas(
                                    primaryColor = skin.primaryTint,
                                    secondaryColor = skin.secondaryTint,
                                    accentColor = skin.accentTint,
                                    hullStyle = currentTankDef.hullStyle,
                                    scaleMultiplier = 0.9f,
                                    showTurntable = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                )
                            },
                            buttonLabel = when {
                                equipped -> strings.equipped
                                owned -> strings.equip
                                else -> "${skin.price} ${if (skin.currency == CurrencyType.DIAMONDS) "◆" else strings.coins}"
                            },
                            buttonColor = if (equipped) EmeraldHealth else skin.accentTint,
                            enabled = !equipped,
                            onAction = { viewModel.unlockOrEquipSkin(currentTankDef.id, skin.id) }
                        )
                    }
                }

                ShopTab.UPGRADES -> {
                    val rows = listOf(
                        Triple(UpgradeType.HEALTH, strings.armorStat, currentTankProg.healthLevel),
                        Triple(UpgradeType.SPEED, strings.speedStat, currentTankProg.speedLevel),
                        Triple(UpgradeType.ABILITY, strings.abilityStat, currentTankProg.abilityLevel)
                    )
                    items(rows) { (type, label, level) ->
                        val cost = viewModel.upgradeCost(level)
                        ShopItemCard(
                            title = label,
                            subtitle = "${currentTankDef.name} • LVL $level/10",
                            preview = {},
                            buttonLabel = if (level >= 10) strings.maxLevel else "${strings.upgrade} ($cost)",
                            buttonColor = PurpleSpecial,
                            enabled = level < 10,
                            onAction = { viewModel.upgradeTank(currentTankDef.id, type) }
                        )
                    }
                }

                ShopTab.COINS -> {
                    val coinOffers = GameCatalog.shopOffers.filter { it.grantCoins > 0 && it.grantDiamonds == 0 }
                    items(coinOffers, key = { it.id }) { offer ->
                        ShopItemCard(
                            title = offer.title,
                            subtitle = offer.subtitle,
                            badge = offer.badge,
                            preview = {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    tint = TacticalAmber,
                                    modifier = Modifier.size(44.dp)
                                )
                            },
                            buttonLabel = "${offer.costAmount} ◆",
                            buttonColor = DiamondCyan,
                            enabled = true,
                            onAction = { viewModel.purchaseShopOffer(offer) }
                        )
                    }
                    if (isOnline) {
                        item {
                            ShopItemCard(
                                title = strings.watchAdCoins,
                                subtitle = "+300 ${strings.coins}",
                                badge = "FREE",
                                preview = {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = EmeraldHealth,
                                        modifier = Modifier.size(44.dp)
                                    )
                                },
                                buttonLabel = if (adAvailability == AdAvailability.READY) strings.claim else strings.loadingAd,
                                buttonColor = EmeraldHealth,
                                enabled = adAvailability == AdAvailability.READY,
                                onAction = { viewModel.watchAdForBonusCoins(activity) }
                            )
                        }
                    }
                }

                ShopTab.DIAMONDS -> {
                    val diamondOffers = GameCatalog.shopOffers.filter { it.grantDiamonds > 0 }
                    items(diamondOffers, key = { it.id }) { offer ->
                        ShopItemCard(
                            title = offer.title,
                            subtitle = offer.subtitle,
                            badge = offer.badge,
                            preview = {
                                Icon(
                                    imageVector = Icons.Default.Diamond,
                                    contentDescription = null,
                                    tint = DiamondCyan,
                                    modifier = Modifier.size(44.dp)
                                )
                            },
                            buttonLabel = "${offer.costAmount} ${if (offer.costCurrency == CurrencyType.DIAMONDS) "◆" else strings.coins}",
                            buttonColor = TacticalAmber,
                            enabled = true,
                            onAction = { viewModel.purchaseShopOffer(offer) }
                        )
                    }
                    if (isOnline) {
                        item {
                            ShopItemCard(
                                title = strings.watchAdBonus,
                                subtitle = "+200 ${strings.coins} & +5 ◆",
                                badge = "AD BONUS",
                                preview = {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = EmeraldHealth,
                                        modifier = Modifier.size(44.dp)
                                    )
                                },
                                buttonLabel = if (adAvailability == AdAvailability.READY) strings.claim else strings.loadingAd,
                                buttonColor = EmeraldHealth,
                                enabled = adAvailability == AdAvailability.READY,
                                onAction = { viewModel.watchAdForBonusCrate(activity) }
                            )
                        }
                    }
                }

                ShopTab.OFFERS -> {
                    val specialOffers = GameCatalog.shopOffers.filter { it.badge != null }
                    items(specialOffers, key = { it.id }) { offer ->
                        ShopItemCard(
                            title = offer.title,
                            subtitle = offer.subtitle,
                            badge = offer.badge,
                            preview = {
                                Icon(
                                    imageVector = Icons.Default.Diamond,
                                    contentDescription = null,
                                    tint = TacticalAmber,
                                    modifier = Modifier.size(44.dp)
                                )
                            },
                            buttonLabel = "${offer.costAmount} ${if (offer.costCurrency == CurrencyType.DIAMONDS) "◆" else strings.coins}",
                            buttonColor = TacticalAmber,
                            enabled = true,
                            onAction = { viewModel.purchaseShopOffer(offer) }
                        )
                    }
                    if (isOnline) {
                        item {
                            ShopItemCard(
                                title = strings.watchAdBonus,
                                subtitle = "+200 ${strings.coins} & +5 ◆",
                                badge = "AD",
                                preview = {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = EmeraldHealth,
                                        modifier = Modifier.size(44.dp)
                                    )
                                },
                                buttonLabel = if (adAvailability == AdAvailability.READY) strings.claim else strings.loadingAd,
                                buttonColor = EmeraldHealth,
                                enabled = adAvailability == AdAvailability.READY,
                                onAction = { viewModel.watchAdForBonusCrate(activity) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    title: String,
    subtitle: String,
    badge: String? = null,
    preview: @Composable () -> Unit,
    buttonLabel: String,
    buttonColor: Color,
    enabled: Boolean,
    onAction: () -> Unit
) {
    Surface(
        color = SteelSurfaceElevated,
        border = BorderStroke(1.dp, SteelBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badge != null) {
                    Surface(
                        color = TacticalAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            preview()

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            TacticalButton(
                text = buttonLabel,
                containerColor = buttonColor,
                enabled = enabled,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
