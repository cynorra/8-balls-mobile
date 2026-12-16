package com.rork.ballsurge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.rork.ballsurge.ads.AdsManager
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.billing.BillingManager
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.i18n.I18n
import com.rork.ballsurge.i18n.LocalizedRoot
import com.rork.ballsurge.net.Backend
import com.rork.ballsurge.services.PlayGames
import com.rork.ballsurge.ui.components.CurrentActivity
import com.rork.ballsurge.ui.navigation.AppNavigation
import com.rork.ballsurge.ui.theme.AppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CurrentActivity.set(this)

        PlayerRepository.init(applicationContext)
        val settings = PlayerRepository.profile.value.settings
        I18n.init(applicationContext, settings.language)

        SoundManager.init(applicationContext)
        SoundManager.sfxEnabled = settings.sfxEnabled
        SoundManager.musicEnabled = settings.musicEnabled
        SoundManager.vibrationEnabled = settings.vibrationEnabled

        Backend.init(applicationContext)
        BillingManager.init(applicationContext)
        AdsManager.init(this)

        lifecycleScope.launch {
            Backend.config.collect { cfg ->
                if (cfg != null) {
                    BillingManager.queryProducts()
                }
            }
        }

        hideSystemBars()

        setContent {
            LocalizedRoot {
                AppTheme {
                    AppNavigation()
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        SoundManager.pauseAll()
        PlayGames.savePrefs()
        Backend.launch { Backend.flushAnalytics() }
    }

    override fun onResume() {
        super.onResume()
        CurrentActivity.set(this)
        SoundManager.resumeAll()
        PlayGames.attach(this)
        AdsManager.attach(this)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
