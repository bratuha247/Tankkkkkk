package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BattleRewardSummary
import com.example.domain.MissionGenerator
import com.example.domain.MissionObjectiveType
import com.example.game.BattleCanvas
import com.example.game.BattleOutcome
import com.example.game.CombatEngine
import com.example.game.CombatEventCallbacks
import com.example.localization.LocalStrings
import com.example.platform.AdAvailability
import com.example.platform.MusicTrack
import com.example.ui.components.TacticalButton
import com.example.ui.components.worldName
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.PurpleSpecial
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelDarkest
import com.example.ui.theme.SteelSurface
import com.example.ui.theme.SteelSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.hypot

@Composable
fun BattleScreen(
    missionId: Int,
    viewModel: MainViewModel,
    onExitToMenu: () -> Unit,
    onStartNextMission: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val adAvailability by viewModel.adAvailability.collectAsStateWithLifecycle()

    var runAttemptKey by remember(missionId) { mutableIntStateOf(0) }
    val missionDef = remember(missionId) { MissionGenerator.getMission(missionId) }

    val engine = remember(missionId, runAttemptKey) {
        CombatEngine(
            mission = missionDef,
            tankProgress = viewModel.getSelectedTankProgress(),
            graphicsQuality = settings.graphicsQuality,
            callbacks = CombatEventCallbacks(
                onSfx = { viewModel.soundEngine.playSfx(it) },
                onVibrateShot = { viewModel.hapticHelper.vibrateShot() },
                onVibrateExplosion = { viewModel.hapticHelper.vibrateExplosion() }
            )
        )
    }

    var snapshot by remember(engine) { mutableStateOf(engine.snapshot()) }
    var rewardSummary by remember(engine) { mutableStateOf<BattleRewardSummary?>(null) }
    var outcomeRecorded by remember(engine) { mutableStateOf(false) }
    var statusBanner by remember(engine) { mutableStateOf<String?>(null) }

    var joystickKnob by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(missionId, runAttemptKey) {
        viewModel.setMusicTrack(MusicTrack.BATTLE)
        onDispose { }
    }

    BackHandler {
        when (snapshot.outcome) {
            BattleOutcome.PLAYING -> {
                engine.setPaused(true)
                snapshot = engine.snapshot()
            }
            BattleOutcome.PAUSED -> {
                engine.setPaused(false)
                snapshot = engine.snapshot()
            }
            else -> onExitToMenu()
        }
    }

    // 60 FPS Simulation Loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) lastNanos = frameNanos
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos
                engine.step(dt)
                snapshot = engine.snapshot()
            }
        }
    }

    // Outcome music & reward persistence
    LaunchedEffect(snapshot.outcome) {
        when (snapshot.outcome) {
            BattleOutcome.VICTORY -> {
                viewModel.setMusicTrack(MusicTrack.VICTORY)
                if (!outcomeRecorded) {
                    outcomeRecorded = true
                    rewardSummary = viewModel.recordMissionOutcome(
                        missionId = missionId,
                        victory = true,
                        starsEarned = snapshot.starsPreview,
                        elapsedSec = snapshot.elapsedSec.toInt(),
                        killsInBattle = snapshot.killsCount,
                        damageDealtInBattle = snapshot.damageDealt,
                        coinsCollectedInBattle = snapshot.coinsCollected
                    )
                }
            }
            BattleOutcome.DEFEAT_PENDING_REVIVE, BattleOutcome.DEFEAT_FINAL -> {
                viewModel.setMusicTrack(MusicTrack.DEFEAT)
                if (snapshot.outcome == BattleOutcome.DEFEAT_FINAL && !outcomeRecorded) {
                    outcomeRecorded = true
                    viewModel.recordMissionOutcome(
                        missionId = missionId,
                        victory = false,
                        starsEarned = 0,
                        elapsedSec = snapshot.elapsedSec.toInt(),
                        killsInBattle = snapshot.killsCount,
                        damageDealtInBattle = snapshot.damageDealt,
                        coinsCollectedInBattle = snapshot.coinsCollected
                    )
                }
            }
            BattleOutcome.PLAYING -> {
                viewModel.setMusicTrack(MusicTrack.BATTLE)
            }
            BattleOutcome.PAUSED -> {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SteelDarkest)
    ) {
        // 1. 2D Canvas Arena
        BattleCanvas(
            snapshot = snapshot,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Tactical HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player HP + Shield
            Surface(
                color = SteelSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "HP ${snapshot.player.hp.toInt()}/${snapshot.player.maxHp.toInt()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        if (snapshot.player.shieldTimer > 0f) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "SHIELD ${snapshot.player.shieldTimer.toInt()}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = DiamondCyan
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (snapshot.player.hp / snapshot.player.maxHp).coerceIn(0f, 1f) },
                        color = EmeraldHealth,
                        trackColor = SteelDarkest,
                        modifier = Modifier
                            .width(160.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Center Mission & Objective Status
            Surface(
                color = SteelSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val objText = when (missionDef.objectiveType) {
                        MissionObjectiveType.ELIMINATE_ALL -> "${strings.objEliminateAll}: ${snapshot.killsCount}/${snapshot.totalEnemyCount}"
                        MissionObjectiveType.BOSS_DUEL -> "${strings.objBossDuel} (${snapshot.killsCount}/${snapshot.totalEnemyCount})"
                        MissionObjectiveType.BASE_DEFENSE -> "${strings.objBaseDefense}: ${snapshot.baseCoreHp.toInt()} HP"
                        MissionObjectiveType.SURVIVAL -> {
                            val rem = (missionDef.targetDurationSec - snapshot.elapsedSec.toInt()).coerceAtLeast(0)
                            "${strings.objSurvival}: ${rem}s"
                        }
                        MissionObjectiveType.CONVOY_DESTROY -> "${strings.objConvoyDestroy}: ${snapshot.killsCount}/${snapshot.totalEnemyCount}"
                    }
                    Text(
                        text = "M-${missionDef.missionId} • ${worldName(missionDef.worldId, strings)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber
                    )
                    Text(
                        text = objText,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }

            // Right Coins + Pause Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = SteelSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "+${snapshot.coinsCollected} ${strings.coins}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    color = SteelSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, SteelBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.playClick()
                            engine.setPaused(true)
                            snapshot = engine.snapshot()
                        },
                        modifier = Modifier.testTag("battle_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = strings.paused,
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // 3. Bottom Combat Controls (Left Virtual Touch Joystick + Right Special & Fire Buttons)
        if (snapshot.outcome == BattleOutcome.PLAYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Virtual Joystick
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(136.dp)
                        .testTag("battle_joystick")
                        .pointerInput(engine) {
                            val maxRadius = size.width * 0.36f
                            detectDragGestures(
                                onDragStart = { start ->
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val delta = start - center
                                    val dist = hypot(delta.x, delta.y)
                                    val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                                    joystickKnob = clamped
                                    engine.setJoystick(clamped.x / maxRadius, clamped.y / maxRadius)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val delta = change.position - center
                                    val dist = hypot(delta.x, delta.y)
                                    val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                                    joystickKnob = clamped
                                    engine.setJoystick(clamped.x / maxRadius, clamped.y / maxRadius)
                                },
                                onDragEnd = {
                                    joystickKnob = Offset.Zero
                                    engine.setJoystick(0f, 0f)
                                },
                                onDragCancel = {
                                    joystickKnob = Offset.Zero
                                    engine.setJoystick(0f, 0f)
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color.Black.copy(alpha = 0.35f), radius = size.width * 0.44f, center = c)
                        drawCircle(TacticalAmber.copy(alpha = 0.45f), radius = size.width * 0.44f, center = c, style = Stroke(3f))
                        drawCircle(TacticalAmber.copy(alpha = 0.85f), radius = 26f, center = c + joystickKnob)
                    }
                }

                // Special Ability + Fire Buttons
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val specialReady = snapshot.player.currentSpecialTimer <= 0f
                    Surface(
                        color = if (specialReady) PurpleSpecial.copy(alpha = 0.85f) else SteelSurface.copy(alpha = 0.7f),
                        border = BorderStroke(2.dp, if (specialReady) Color.White else SteelBorder),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("battle_special_button")
                            .pointerInput(engine) {
                                detectTapGestures(onTap = { engine.triggerSpecialAbility() })
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = strings.special,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = if (specialReady) strings.special else "${snapshot.player.currentSpecialTimer.toInt() + 1}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Fire Button (Tap or Hold)
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.88f),
                        border = BorderStroke(3.dp, TacticalAmber),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(94.dp)
                            .testTag("battle_fire_button")
                            .pointerInput(engine) {
                                detectTapGestures(
                                    onPress = {
                                        engine.setFireHeld(true)
                                        engine.triggerFireOnce()
                                        tryAwaitRelease()
                                        engine.setFireHeld(false)
                                    }
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.fire,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 4. Pause Overlay
        if (snapshot.outcome == BattleOutcome.PAUSED) {
            BattleModalOverlay {
                Text(
                    text = strings.paused,
                    style = MaterialTheme.typography.headlineLarge,
                    color = TacticalAmber
                )
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.width(240.dp)) {
                    TacticalButton(
                        text = strings.resume,
                        onClick = {
                            viewModel.playClick()
                            engine.setPaused(false)
                            snapshot = engine.snapshot()
                        },
                        testTag = "pause_resume_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    TacticalButton(
                        text = strings.restart,
                        containerColor = SteelSurfaceElevated,
                        contentColor = TextPrimary,
                        onClick = {
                            viewModel.playClick()
                            runAttemptKey++
                        },
                        testTag = "pause_restart_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    TacticalButton(
                        text = strings.mainMenu,
                        containerColor = CrimsonAlert,
                        contentColor = Color.White,
                        onClick = {
                            viewModel.playClick()
                            onExitToMenu()
                        },
                        testTag = "pause_menu_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 5. Victory Overlay
        if (snapshot.outcome == BattleOutcome.VICTORY) {
            BattleModalOverlay {
                Text(
                    text = strings.victory,
                    style = MaterialTheme.typography.headlineLarge,
                    color = EmeraldHealth
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..3).forEach { idx ->
                        val earned = idx <= snapshot.starsPreview
                        Icon(
                            imageVector = if (earned) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (earned) TacticalAmber else TextSecondary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                rewardSummary?.let { summary ->
                    Text(
                        text = "+${summary.coinsEarned} ${strings.coins}  •  +${summary.xpEarned} XP" +
                            if (summary.diamondsEarned > 0) "  •  +${summary.diamondsEarned} ${strings.diamonds}" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = TacticalAmber
                    )
                    if (summary.leveledUp) {
                        Text(
                            text = "${strings.levelLabel} ${summary.newLevel}!",
                            style = MaterialTheme.typography.labelLarge,
                            color = DiamondCyan
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (missionId < 100) {
                        TacticalButton(
                            text = strings.nextMission,
                            onClick = {
                                viewModel.playClick()
                                onStartNextMission(missionId + 1)
                            },
                            testTag = "victory_next_button"
                        )
                    }
                    TacticalButton(
                        text = strings.retry,
                        containerColor = SteelSurfaceElevated,
                        contentColor = TextPrimary,
                        onClick = {
                            viewModel.playClick()
                            runAttemptKey++
                        },
                        testTag = "victory_retry_button"
                    )
                    TacticalButton(
                        text = strings.mainMenu,
                        containerColor = SteelSurfaceElevated,
                        contentColor = TextPrimary,
                        onClick = {
                            viewModel.playClick()
                            onExitToMenu()
                        },
                        testTag = "victory_menu_button"
                    )
                }
            }
        }

        // 6. Mission Failed Overlay + REVIVE WITH AD Flow
        if (snapshot.outcome == BattleOutcome.DEFEAT_PENDING_REVIVE || snapshot.outcome == BattleOutcome.DEFEAT_FINAL) {
            BattleModalOverlay {
                Text(
                    text = strings.missionFailed,
                    style = MaterialTheme.typography.headlineLarge,
                    color = CrimsonAlert
                )
                statusBanner?.let { msg ->
                    Spacer(Modifier.height(6.dp))
                    Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = TacticalAmber)
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.width(260.dp)) {
                    if (!snapshot.reviveUsed && isOnline && snapshot.outcome == BattleOutcome.DEFEAT_PENDING_REVIVE) {
                        val ready = adAvailability == AdAvailability.READY
                        TacticalButton(
                            text = if (ready) strings.reviveWithAd else strings.loadingAd,
                            containerColor = EmeraldHealth,
                            contentColor = SteelDarkest,
                            enabled = ready,
                            onClick = {
                                viewModel.requestAdRevive(
                                    activity = activity,
                                    onReviveGranted = {
                                        statusBanner = strings.revivedMessage
                                        engine.revivePlayer()
                                        snapshot = engine.snapshot()
                                    },
                                    onAdNotCompleted = {
                                        statusBanner = strings.adNotReady
                                    },
                                    onUnavailable = {
                                        statusBanner = strings.offlineAdsUnavailable
                                    }
                                )
                            },
                            testTag = "defeat_revive_ad_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    TacticalButton(
                        text = strings.retry,
                        onClick = {
                            viewModel.playClick()
                            scope.launch {
                                engine.finalizeDefeatWithoutRevive()
                                runAttemptKey++
                            }
                        },
                        testTag = "defeat_retry_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    TacticalButton(
                        text = strings.mainMenu,
                        containerColor = SteelSurfaceElevated,
                        contentColor = TextPrimary,
                        onClick = {
                            viewModel.playClick()
                            scope.launch {
                                engine.finalizeDefeatWithoutRevive()
                                onExitToMenu()
                            }
                        },
                        testTag = "defeat_menu_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BattleModalOverlay(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SteelSurface,
            border = BorderStroke(2.dp, TacticalAmber.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                content()
            }
        }
    }
}
