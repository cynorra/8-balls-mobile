package com.rork.ballsurge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BOT_NAMES = listOf(
    "Viper_8", "IstanbulCue", "NeonShark", "Mara_Pro",
    "RyuStrike", "ApexBreak", "GoldenFelt", "ShadowBank",
    "KralMasa", "LondonAce", "CyberCue", "VelvetShot",
)

@Composable
fun MatchmakingScreen(
    salonId: String,
    onCancel: () -> Unit,
    onMatchReady: (salonId: String, oppName: String, oppAvatarRes: Int) -> Unit,
) {
    val profile by PlayerRepository.profile.collectAsState()
    val salon = remember(salonId) { Catalog.salon(salonId) }
    val playerAvatar = remember(profile.avatarId) { Catalog.avatar(profile.avatarId) }

    val opponent = remember(salonId) {
        val pool = Catalog.avatars.filter { it.id != profile.avatarId }
        val botAvatar = pool.randomOrNull() ?: Catalog.avatars.first()
        val botName = BOT_NAMES.random()
        val botLevel = (profile.level + (-1..3).random()).coerceAtLeast(1)
        Triple(botName, botAvatar, botLevel)
    }

    var matched by remember { mutableStateOf(false) }
    BackHandler(enabled = matched) {}
    val leftOffset = remember { Animatable(-240f) }
    val rightOffset = remember { Animatable(240f) }
    val vsScale = remember { Animatable(0.4f) }

    val pulse by rememberInfiniteTransition(label = "searchPulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    LaunchedEffect(salonId) {
        SoundManager.play(Sfx.SEARCH)
        launch {
            leftOffset.animateTo(0f, tween(550, easing = FastOutSlowInEasing))
        }
        delay(850L)
        matched = true
        SoundManager.play(Sfx.VS)
        launch {
            rightOffset.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            vsScale.animateTo(1.18f, tween(240, easing = FastOutSlowInEasing))
            vsScale.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
        }
        delay(950L)
        onMatchReady(salonId, opponent.first, opponent.second.res)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(salon.bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xAA060C20), Color(0xEE060C20))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Salon & Prize Banner
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${salon.name.uppercase()} • ${salon.city.uppercase()}",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    letterSpacing = 1.5.sp,
                    color = Surge.Text,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.GoldTrim.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "PRIZE POOL",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Surge.TextDim,
                    )
                    Image(
                        painter = painterResource(R.drawable.icon_coin),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = Catalog.formatChips(salon.prize),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        color = Surge.Gold,
                    )
                }
            }

            // Center VS Clash
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(36.dp),
            ) {
                // Player Card
                FighterCard(
                    name = profile.name,
                    level = profile.level,
                    subtitle = Catalog.rankLabel(profile.trophies),
                    avatarRes = playerAvatar.res,
                    borderColor = Surge.Cyan,
                    modifier = Modifier.offset(x = leftOffset.value.dp),
                )

                // VS Emblem
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(if (matched) vsScale.value else pulse)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "VS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 34.sp,
                        color = Color(0xFF1A0B00),
                    )
                }

                // Opponent Card
                if (matched) {
                    FighterCard(
                        name = opponent.first,
                        level = opponent.third,
                        subtitle = "CHALLENGER",
                        avatarRes = opponent.second.res,
                        borderColor = Surge.Orange,
                        modifier = Modifier.offset(x = rightOffset.value.dp),
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(170.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Surge.Panel)
                            .border(1.5.dp, Surge.Stroke, RoundedCornerShape(20.dp))
                            .padding(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .scale(pulse)
                                .clip(CircleShape)
                                .background(Color(0xFF1B2338))
                                .border(2.dp, Surge.Orange.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "?",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 36.sp,
                                color = Surge.Gold,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "SEARCHING...",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Surge.Text,
                        )
                        Text(
                            text = "Finding opponent",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = Surge.TextDim,
                        )
                    }
                }
            }

            // Bottom Status & Cancel Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = if (matched) "OPPONENT FOUND! ENTERING TABLE..." else "MATCHING SKILL LEVEL...",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 1.2.sp,
                    color = if (matched) Surge.Win else Surge.TextDim,
                )
                if (!matched) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2A1820))
                            .border(1.dp, Surge.Loss.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                onCancel()
                            }
                            .padding(horizontal = 18.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "CANCEL",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Surge.Loss,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterCard(
    name: String,
    level: Int,
    subtitle: String,
    avatarRes: Int,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Surge.Panel)
            .border(2.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Image(
            painter = painterResource(avatarRes),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .border(3.dp, borderColor, CircleShape),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = name,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = "LV $level • ${subtitle.uppercase()}",
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = borderColor,
        )
    }
}
