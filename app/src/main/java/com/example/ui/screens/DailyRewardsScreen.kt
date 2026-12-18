package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.GameCatalog
import com.example.localization.LocalStrings
import com.example.platform.AdAvailability
import com.example.ui.components.ResourceTopBar
import com.example.ui.components.TacticalButton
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

@Composable
fun DailyRewardsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? Activity

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val dailyState by viewModel.dailyReward.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val adAvailability by viewModel.adAvailability.collectAsStateWithLifecycle()

    val canClaim = viewModel.canClaimDailyToday()
    val activeDay = ((dailyState.currentDay - 1) % 7) + 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151D28), SteelBackground, SteelDarkest)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ResourceTopBar(
            title = strings.dailyRewards,
            profile = profile,
            isOnline = isOnline,
            onBack = {
                viewModel.playClick()
                onBack()
            }
        )

        // 7-Day Reward Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameCatalog.dailyRewards.forEach { item ->
                val isCurrent = item.day == activeDay
                val isPast = item.day < activeDay

                Surface(
                    color = when {
                        isCurrent -> TacticalAmber.copy(alpha = 0.16f)
                        item.isPremium -> PurpleSpecial.copy(alpha = 0.14f)
                        else -> SteelSurfaceElevated
                    },
                    border = BorderStroke(
                        width = if (isCurrent) 2.5.dp else 1.dp,
                        color = when {
                            isCurrent -> TacticalAmber
                            isPast -> EmeraldHealth.copy(alpha = 0.6f)
                            item.isPremium -> PurpleSpecial
                            else -> SteelBorder
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(210.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${strings.dayLabel} ${item.day}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isCurrent) TacticalAmber else TextPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        Icon(
                            imageVector = if (isPast) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                            contentDescription = item.title,
                            tint = when {
                                isPast -> EmeraldHealth
                                item.isPremium -> PurpleSpecial
                                item.isSpecial -> DiamondCyan
                                else -> TacticalAmber
                            },
                            modifier = Modifier.size(36.dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            if (item.coins > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.MonetizationOn, null, tint = TacticalAmber, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("${item.coins}", style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                                }
                            }
                            if (item.diamonds > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Diamond, null, tint = DiamondCyan, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("${item.diamonds}", style = MaterialTheme.typography.labelLarge, color = DiamondCyan)
                                }
                            }
                        }

                        Text(
                            text = when {
                                isPast -> strings.claimed
                                isCurrent && canClaim -> strings.claim
                                isCurrent -> strings.claimed
                                else -> strings.locked
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent && canClaim) TacticalAmber else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom Claim Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TacticalButton(
                text = if (canClaim) "${strings.claim} (${strings.dayLabel} $activeDay)" else strings.claimed,
                enabled = canClaim,
                onClick = { viewModel.claimDailyReward(doubledByAd = false, activity = activity) },
                testTag = "daily_claim_button",
                modifier = Modifier.width(240.dp)
            )

            if (isOnline && canClaim) {
                Spacer(Modifier.width(12.dp))
                TacticalButton(
                    text = if (adAvailability == AdAvailability.READY) strings.doubleWithAd else strings.loadingAd,
                    containerColor = EmeraldHealth,
                    enabled = adAvailability == AdAvailability.READY,
                    onClick = { viewModel.claimDailyReward(doubledByAd = true, activity = activity) },
                    testTag = "daily_double_ad_button",
                    modifier = Modifier.width(240.dp)
                )
            }
        }
    }
}
