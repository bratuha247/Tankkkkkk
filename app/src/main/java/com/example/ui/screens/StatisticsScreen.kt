package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalStrings
import com.example.ui.components.ResourceTopBar
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.PurpleSpecial
import com.example.ui.theme.SteelBackground
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelDarkest
import com.example.ui.theme.SteelSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel

@Composable
fun StatisticsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val missions by viewModel.missions.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val completedMissions = missions.count { it.completed }
    val starsEarned = missions.sumOf { it.stars }
    val totalGames = (profile.totalWins + profile.totalLosses).coerceAtLeast(1)
    val winRatePct = if (profile.totalWins + profile.totalLosses == 0) 0 else (profile.totalWins * 100 / totalGames)
    val minutes = profile.totalPlayTimeSec / 60
    val seconds = profile.totalPlayTimeSec % 60

    val statsList = listOf(
        Triple(strings.statsMissionsDone, "$completedMissions / 100", EmeraldHealth),
        Triple(strings.statsStarsEarned, "$starsEarned / 300 ★", TacticalAmber),
        Triple(strings.statsTotalKills, "${profile.totalKills}", Color(0xFFEF4444)),
        Triple(strings.statsWins, "${profile.totalWins}", EmeraldHealth),
        Triple(strings.statsLosses, "${profile.totalLosses}", Color(0xFFFB923C)),
        Triple(strings.statsWinRate, "$winRatePct%", DiamondCyan),
        Triple(strings.statsTotalCoins, "${profile.totalCoinsEarned}", TacticalAmber),
        Triple(strings.statsDamageDealt, "${profile.totalDamageDealt}", PurpleSpecial),
        Triple(strings.statsPlayTime, "${minutes}m ${seconds}s", DiamondCyan),
        Triple(strings.statsAdsWatched, "${profile.adsWatchedCount}", EmeraldHealth)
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
            title = strings.statistics,
            profile = profile,
            isOnline = isOnline,
            onBack = {
                viewModel.playClick()
                onBack()
            }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(statsList) { (label, value, color) ->
                Surface(
                    color = SteelSurfaceElevated,
                    border = BorderStroke(1.dp, SteelBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineMedium,
                            color = color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
