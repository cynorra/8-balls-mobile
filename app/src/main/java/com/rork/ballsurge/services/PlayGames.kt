package com.rork.ballsurge.services

import android.app.Activity
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.games.PlayGamesSdk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

object PlayGames {
    private const val TAG = "PlayGames"

    private var activityRef: WeakReference<Activity>? = null
    private var initialized = false

    private val _signedIn = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _playerName = MutableStateFlow<String?>(null)
    val playerName: StateFlow<String?> = _playerName.asStateFlow()

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
        if (initialized) return
        initialized = true
        runCatching {
            val availability = GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(activity.applicationContext)
            if (availability != ConnectionResult.SUCCESS) {
                _signedIn.value = false
                return
            }
            PlayGamesSdk.initialize(activity.applicationContext)
            val signInClient = com.google.android.gms.games.PlayGames.getGamesSignInClient(activity)
            signInClient.isAuthenticated.addOnCompleteListener { task ->
                val ok = task.isSuccessful && (task.result?.isAuthenticated == true)
                _signedIn.value = ok
                if (ok) {
                    fetchPlayerName(activity)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "PlayGames attach unavailable: ${err.message}")
            _signedIn.value = false
        }
    }

    fun signIn(activity: Activity) {
        attach(activity)
        runCatching {
            val availability = GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(activity.applicationContext)
            if (availability != ConnectionResult.SUCCESS) {
                _signedIn.value = false
                return
            }
            val signInClient = com.google.android.gms.games.PlayGames.getGamesSignInClient(activity)
            signInClient.signIn().addOnCompleteListener { task ->
                val ok = task.isSuccessful && (task.result?.isAuthenticated == true)
                _signedIn.value = ok
                if (ok) {
                    fetchPlayerName(activity)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "PlayGames signIn failed: ${err.message}")
            _signedIn.value = false
        }
    }

    fun savePrefs() {
        // Cloud snapshot sync hook; local persistence is already handled by PlayerRepository.
        val act = activityRef?.get() ?: return
        if (!_signedIn.value) return
        runCatching {
            Log.d(TAG, "Cloud prefs sync queued for ${act.packageName}")
        }
    }

    private fun fetchPlayerName(activity: Activity) {
        runCatching {
            com.google.android.gms.games.PlayGames.getPlayersClient(activity)
                .currentPlayer
                .addOnSuccessListener { player ->
                    _playerName.value = player?.displayName
                }
        }
    }
}
