package com.example.platform

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AdAvailability {
    OFFLINE,
    LOADING,
    READY,
    UNAVAILABLE
}

interface RewardedAdCallbacks {
    fun onLoaded()
    fun onFailedToLoad(message: String)
    fun onUserEarnedReward()
    fun onDismissed(earnedReward: Boolean)
    fun onFailedToShow(message: String)
}

class AdManager(private val context: Context) {

    val adUnitId: String = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _adAvailability = MutableStateFlow(
        if (_isOnline.value) AdAvailability.LOADING else AdAvailability.OFFLINE
    )
    val adAvailability: StateFlow<AdAvailability> = _adAvailability.asStateFlow()

    private var rewardedAd: RewardedAd? = null
    @Volatile private var isInitialized = false
    @Volatile private var isLoading = false

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateOnlineState(true)
        }

        override fun onLost(network: Network) {
            updateOnlineState(checkCurrentConnectivity())
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            updateOnlineState(validated)
        }
    }

    init {
        registerConnectivityCallback()
    }

    fun initializeSdk() {
        if (isInitialized || !_isOnline.value) return
        isInitialized = true
        scope.launch {
            runCatching {
                MobileAds.initialize(context.applicationContext) {
                    if (_isOnline.value) {
                        preloadRewardedAd()
                    }
                }
            }.onFailure {
                isInitialized = false
            }
        }
    }

    fun preloadRewardedAd() {
        if (!_isOnline.value) {
            rewardedAd = null
            _adAvailability.value = AdAvailability.OFFLINE
            return
        }
        if (!isInitialized) {
            initializeSdk()
            return
        }
        if (rewardedAd != null) {
            _adAvailability.value = AdAvailability.READY
            return
        }
        if (isLoading) return

        isLoading = true
        _adAvailability.value = AdAvailability.LOADING

        mainHandler.post {
            runCatching {
                val adRequest = AdRequest.Builder().build()
                RewardedAd.load(
                    context,
                    adUnitId,
                    adRequest,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            isLoading = false
                            rewardedAd = ad
                            _adAvailability.value = AdAvailability.READY
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            isLoading = false
                            rewardedAd = null
                            _adAvailability.value =
                                if (_isOnline.value) AdAvailability.UNAVAILABLE else AdAvailability.OFFLINE
                        }
                    }
                )
            }.onFailure {
                isLoading = false
                rewardedAd = null
                _adAvailability.value = AdAvailability.UNAVAILABLE
            }
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onAdClosedWithoutReward: () -> Unit,
        onAdUnavailable: () -> Unit
    ) {
        if (!_isOnline.value) {
            _adAvailability.value = AdAvailability.OFFLINE
            onAdUnavailable()
            return
        }
        val ad = rewardedAd
        if (activity == null || ad == null) {
            preloadRewardedAd()
            onAdUnavailable()
            return
        }

        var earnedReward = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _adAvailability.value =
                    if (_isOnline.value) AdAvailability.LOADING else AdAvailability.OFFLINE
                if (!earnedReward) {
                    onAdClosedWithoutReward()
                }
                preloadRewardedAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _adAvailability.value = AdAvailability.UNAVAILABLE
                onAdUnavailable()
                preloadRewardedAd()
            }
        }

        ad.show(activity, OnUserEarnedRewardListener {
            earnedReward = true
            onRewardEarned()
        })
    }

    fun updateOnlineState(online: Boolean) {
        _isOnline.value = online
        if (!online) {
            rewardedAd = null
            isLoading = false
            _adAvailability.value = AdAvailability.OFFLINE
        } else if (rewardedAd != null) {
            _adAvailability.value = AdAvailability.READY
        } else {
            preloadRewardedAd()
        }
    }

    fun release() {
        scope.cancel()
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
    }

    private fun registerConnectivityCallback() {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        return runCatching {
            val cm = connectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }
}
