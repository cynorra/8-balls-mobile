package com.rork.ballsurge.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.ballsurge.R
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val logoScale = remember { Animatable(0.78f) }
    val logoAlpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val settings = PlayerRepository.profile.value.settings
        SoundManager.sfxEnabled = settings.sfxEnabled
        SoundManager.vibrationEnabled = settings.vibrationEnabled
        SoundManager.setMusicEnabled(settings.musicEnabled, settings.musicTrackId)
        if (settings.musicEnabled) {
            SoundManager.playMusic(settings.musicTrackId)
        }

        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
        }
        launch {
            progress.animateTo(1f, tween(durationMillis = 1450, easing = FastOutSlowInEasing))
        }
        delay(1600L)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_splash),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x88060C20),
                            Color(0x550C0E14),
                            Color(0xDD060C20),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Image(
                painter = painterResource(R.drawable.logo_v2),
                contentDescription = "8 Ball Surge",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(340.dp)
                    .height(150.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "PRECISION 8-BALL CHAMPIONSHIP",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 3.sp,
                color = Surge.Gold.copy(alpha = 0.9f),
                modifier = Modifier.alpha(logoAlpha.value),
            )

            Spacer(modifier = Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(320.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xAA0C1020))
                        .border(1.dp, Surge.GoldTrim.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.value.coerceIn(0.02f, 1f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold)
                                )
                            )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "LOADING ARENA  ${(progress.value * 100).toInt()}%",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                    color = Surge.TextDim,
                )
            }
        }
    }
}
