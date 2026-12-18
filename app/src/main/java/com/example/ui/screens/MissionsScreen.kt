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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.MissionGenerator
import com.example.domain.MissionObjectiveType
import com.example.domain.WorldTheme
import com.example.localization.LocalStrings
import com.example.ui.components.ResourceTopBar
import com.example.ui.components.worldName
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
fun MissionsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onLaunchMission: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val missionsProgress by viewModel.missions.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val selectedWorld by viewModel.selectedWorldTab.collectAsStateWithLifecycle()

    val progressMap = missionsProgress.associateBy { it.missionId }
    val worldMissions = MissionGenerator.missionsForWorld(selectedWorld)
    val worldTheme = WorldTheme.fromId(selectedWorld)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF141C27), SteelBackground, SteelDarkest)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ResourceTopBar(
            title = strings.missions,
            profile = profile,
            isOnline = isOnline,
            onBack = {
                viewModel.playClick()
                onBack()
            }
        )

        // 5 World Selector Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { wId ->
                val theme = WorldTheme.fromId(wId)
                val isSelected = selectedWorld == wId
                val worldStars = missionsProgress.filter { it.worldId == wId }.sumOf { it.stars }
                val worldUnlocked = missionsProgress.any { it.worldId == wId && it.unlocked }

                Surface(
                    color = if (isSelected) theme.accentColor.copy(alpha = 0.22f) else SteelSurface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) theme.accentColor else SteelBorder
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("world_tab_$wId")
                        .clickable { viewModel.selectWorldTab(wId) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = worldName(wId, strings),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) theme.accentColor else if (worldUnlocked) TextPrimary else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$worldStars / 60 ★",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 20 Missions Grid for Selected World
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(worldMissions, key = { it.missionId }) { mission ->
                val prog = progressMap[mission.missionId]
                val isUnlocked = prog?.unlocked ?: (mission.missionId == 1)
                val stars = prog?.stars ?: 0
                val isBoss = mission.objectiveType == MissionObjectiveType.BOSS_DUEL

                Surface(
                    color = when {
                        !isUnlocked -> SteelDarkest.copy(alpha = 0.85f)
                        isBoss -> worldTheme.accentColor.copy(alpha = 0.16f)
                        else -> SteelSurfaceElevated
                    },
                    border = BorderStroke(
                        width = if (isBoss && isUnlocked) 1.5.dp else 1.dp,
                        color = when {
                            !isUnlocked -> SteelBorder.copy(alpha = 0.4f)
                            prog?.completed == true -> worldTheme.accentColor
                            else -> SteelBorder
                        }
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .testTag("mission_card_${mission.missionId}")
                        .clickable(enabled = isUnlocked) {
                            viewModel.playClick()
                            onLaunchMission(mission.missionId)
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${mission.missionId}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isUnlocked) worldTheme.accentColor else TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "+${mission.coinReward}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) TacticalAmber else TextMuted
                            )
                        }

                        Text(
                            text = mission.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlocked) TextPrimary else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = strings.locked,
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                (1..3).forEach { idx ->
                                    Icon(
                                        imageVector = if (idx <= stars) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        tint = if (idx <= stars) TacticalAmber else TextMuted,
                                        modifier = Modifier.size(16.dp)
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
