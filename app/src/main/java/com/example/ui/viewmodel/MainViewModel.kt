package com.example.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ActionResult
import com.example.data.BattleRewardSummary
import com.example.data.GameRepository
import com.example.data.UpgradeType
import com.example.data.local.AchievementEntity
import com.example.data.local.DailyRewardEntity
import com.example.data.local.GameSettings
import com.example.data.local.MissionProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TankProgressEntity
import com.example.domain.AppLanguage
import com.example.domain.GameCatalog
import com.example.domain.GraphicsQuality
import com.example.domain.ShopPackOffer
import com.example.platform.AdAvailability
import com.example.platform.AdManager
import com.example.platform.HapticHelper
import com.example.platform.MusicTrack
import com.example.platform.SoundEffect
import com.example.platform.SoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    val repository: GameRepository,
    val settingsStore: SettingsDataStore,
    val soundEngine: SoundEngine,
    val hapticHelper: HapticHelper,
    val adManager: AdManager
) : ViewModel() {

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity())

    val missions: StateFlow<List<MissionProgressEntity>> = repository.missionsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tanks: StateFlow<List<TankProgressEntity>> = repository.tanksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = repository.achievementsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dailyReward: StateFlow<DailyRewardEntity> = repository.dailyRewardFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, DailyRewardEntity())

    val settings: StateFlow<GameSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    val isOnline: StateFlow<Boolean> = adManager.isOnline
    val adAvailability: StateFlow<AdAvailability> = adManager.adAvailability

    private val _selectedWorldTab = MutableStateFlow(1)
    val selectedWorldTab: StateFlow<Int> = _selectedWorldTab.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.setVolumes(s.musicVolume, s.sfxVolume)
                hapticHelper.enabled = s.vibrationEnabled
            }
        }
    }

    fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun canClaimDailyToday(): Boolean {
        return dailyReward.value.lastClaimEpochDay != currentEpochDay()
    }

    fun nextPlayableMissionId(): Int {
        val list = missions.value
        val firstUncompleted = list.firstOrNull { it.unlocked && !it.completed }?.missionId
        val highestUnlocked = list.lastOrNull { it.unlocked }?.missionId
        return firstUncompleted ?: highestUnlocked ?: 1
    }

    fun selectWorldTab(worldId: Int) {
        playClick()
        _selectedWorldTab.value = worldId.coerceIn(1, 5)
    }

    fun playClick() {
        soundEngine.playSfx(SoundEffect.BUTTON_CLICK)
        hapticHelper.vibrateClick()
    }

    fun setMusicTrack(track: MusicTrack) {
        soundEngine.playMusic(track)
    }

    fun selectTank(tankId: Int) {
        playClick()
        viewModelScope.launch {
            repository.selectTank(tankId)
        }
    }

    fun unlockTank(tankId: Int) {
        playClick()
        viewModelScope.launch {
            when (val res = repository.unlockTank(tankId)) {
                is ActionResult.Success -> {
                    soundEngine.playSfx(SoundEffect.UPGRADE)
                    _events.tryEmit(UiEvent.PurchaseSuccess)
                }
                is ActionResult.Error -> _events.tryEmit(UiEvent.InsufficientFunds)
            }
        }
    }

    fun unlockOrEquipSkin(tankId: Int, skinId: String) {
        playClick()
        viewModelScope.launch {
            when (repository.unlockOrEquipSkin(tankId, skinId)) {
                is ActionResult.Success -> {
                    soundEngine.playSfx(SoundEffect.UPGRADE)
                }
                is ActionResult.Error -> _events.tryEmit(UiEvent.InsufficientFunds)
            }
        }
    }

    fun upgradeTank(tankId: Int, type: UpgradeType) {
        playClick()
        viewModelScope.launch {
            when (repository.upgradeTank(tankId, type)) {
                is ActionResult.Success -> {
                    soundEngine.playSfx(SoundEffect.UPGRADE)
                }
                is ActionResult.Error -> _events.tryEmit(UiEvent.InsufficientFunds)
            }
        }
    }

    fun purchaseShopOffer(offer: ShopPackOffer) {
        playClick()
        viewModelScope.launch {
            when (repository.purchaseShopOffer(offer)) {
                is ActionResult.Success -> {
                    soundEngine.playSfx(SoundEffect.POWERUP)
                    _events.tryEmit(UiEvent.PurchaseSuccess)
                }
                is ActionResult.Error -> _events.tryEmit(UiEvent.InsufficientFunds)
            }
        }
    }

    fun watchAdForBonusCoins(activity: Activity?) {
        playClick()
        adManager.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    repository.grantAdReward(coins = 300, diamonds = 0)
                    soundEngine.playSfx(SoundEffect.POWERUP)
                    _events.tryEmit(UiEvent.RewardGranted)
                }
            },
            onAdClosedWithoutReward = {
                _events.tryEmit(UiEvent.AdNotCompleted)
            },
            onAdUnavailable = {
                _events.tryEmit(UiEvent.AdUnavailable)
            }
        )
    }

    fun watchAdForBonusCrate(activity: Activity?) {
        playClick()
        adManager.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    repository.grantAdReward(coins = 200, diamonds = 5)
                    soundEngine.playSfx(SoundEffect.POWERUP)
                    _events.tryEmit(UiEvent.RewardGranted)
                }
            },
            onAdClosedWithoutReward = {
                _events.tryEmit(UiEvent.AdNotCompleted)
            },
            onAdUnavailable = {
                _events.tryEmit(UiEvent.AdUnavailable)
            }
        )
    }

    fun claimDailyReward(doubledByAd: Boolean, activity: Activity?) {
        playClick()
        if (!canClaimDailyToday()) return

        if (doubledByAd) {
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = {
                    viewModelScope.launch {
                        repository.claimDailyReward(currentEpochDay(), doubledByAd = true)
                        soundEngine.playSfx(SoundEffect.POWERUP)
                        _events.tryEmit(UiEvent.RewardGranted)
                    }
                },
                onAdClosedWithoutReward = {
                    _events.tryEmit(UiEvent.AdNotCompleted)
                },
                onAdUnavailable = {
                    _events.tryEmit(UiEvent.AdUnavailable)
                }
            )
        } else {
            viewModelScope.launch {
                val res = repository.claimDailyReward(currentEpochDay(), doubledByAd = false)
                if (res is ActionResult.Success) {
                    soundEngine.playSfx(SoundEffect.POWERUP)
                    _events.tryEmit(UiEvent.RewardGranted)
                }
            }
        }
    }

    fun claimAchievement(achievementId: Int) {
        playClick()
        viewModelScope.launch {
            if (repository.claimAchievementReward(achievementId) is ActionResult.Success) {
                soundEngine.playSfx(SoundEffect.POWERUP)
                _events.tryEmit(UiEvent.RewardGranted)
            }
        }
    }

    fun requestAdRevive(
        activity: Activity?,
        onReviveGranted: () -> Unit,
        onAdNotCompleted: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        playClick()
        adManager.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    repository.recordAdReviveUsed()
                }
                onReviveGranted()
            },
            onAdClosedWithoutReward = onAdNotCompleted,
            onAdUnavailable = onUnavailable
        )
    }

    suspend fun recordMissionOutcome(
        missionId: Int,
        victory: Boolean,
        starsEarned: Int,
        elapsedSec: Int,
        killsInBattle: Int,
        damageDealtInBattle: Long,
        coinsCollectedInBattle: Int
    ): BattleRewardSummary = repository.recordMissionOutcome(
        missionId = missionId,
        victory = victory,
        starsEarned = starsEarned,
        elapsedSec = elapsedSec,
        killsInBattle = killsInBattle,
        damageDealtInBattle = damageDealtInBattle,
        coinsCollectedInBattle = coinsCollectedInBattle
    )

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch { settingsStore.setMusicVolume(volume) }
    }

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch { settingsStore.setSfxVolume(volume) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        playClick()
        viewModelScope.launch { settingsStore.setVibrationEnabled(enabled) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        playClick()
        viewModelScope.launch { settingsStore.setGraphicsQuality(quality) }
    }

    fun setLanguage(language: AppLanguage) {
        playClick()
        viewModelScope.launch { settingsStore.setLanguage(language) }
    }

    fun resetAllProgress() {
        playClick()
        viewModelScope.launch {
            repository.resetAllProgress()
            settingsStore.resetSettings()
        }
    }

    fun getSelectedTankProgress(): TankProgressEntity {
        val selectedId = profile.value.selectedTankId
        return tanks.value.firstOrNull { it.tankId == selectedId }
            ?: TankProgressEntity(tankId = 1, unlocked = true)
    }

    fun unclaimedAchievementsCount(): Int =
        achievements.value.count { it.unlocked && !it.rewardClaimed }

    fun upgradeCost(currentLevel: Int): Int = GameCatalog.upgradeCostCoins(currentLevel)

    class Factory(
        private val repository: GameRepository,
        private val settingsStore: SettingsDataStore,
        private val soundEngine: SoundEngine,
        private val hapticHelper: HapticHelper,
        private val adManager: AdManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, settingsStore, soundEngine, hapticHelper, adManager) as T
        }
    }
}

sealed class UiEvent {
    data object InsufficientFunds : UiEvent()
    data object PurchaseSuccess : UiEvent()
    data object RewardGranted : UiEvent()
    data object AdNotCompleted : UiEvent()
    data object AdUnavailable : UiEvent()
}
