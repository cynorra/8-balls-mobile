package com.rork.ballsurge.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.ballsurge.R
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.data.SalonDef
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge

@Composable
fun SalonSelectScreen(
    onBack: () -> Unit,
    onSelectSalon: (String) -> Unit,
    onOpenShop: () -> Unit,
) {
    val profile by PlayerRepository.profile.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_lounge),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xCC060C20), Color(0xAA0C0E14), Color(0xEE060C20))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "SELECT SALON",
                coins = profile.coins,
                gems = profile.gems,
                onBack = {
                    SoundManager.play(Sfx.UI)
                    onBack()
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(Catalog.salons, key = { it.id }) { salon ->
                    SalonCard(
                        salon = salon,
                        playerLevel = profile.level,
                        playerCoins = profile.coins,
                        onPlay = {
                            SoundManager.play(Sfx.ENTER_CARD)
                            onSelectSalon(salon.id)
                        },
                        onGetCoins = {
                            SoundManager.play(Sfx.UI)
                            onOpenShop()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SalonCard(
    salon: SalonDef,
    playerLevel: Int,
    playerCoins: Long,
    onPlay: () -> Unit,
    onGetCoins: () -> Unit,
) {
    val locked = playerLevel < salon.minLevel
    val needsCoins = !locked && playerCoins < salon.stake

    val (diffLabel, diffColor) = when {
        salon.aiDifficulty >= 0.85f -> "PRO AI" to Surge.Loss
        salon.aiDifficulty >= 0.70f -> "HARD AI" to Surge.Orange
        salon.aiDifficulty >= 0.58f -> "MED AI" to Surge.Gold
        else -> "EASY AI" to Surge.Win
    }

    Box(
        modifier = Modifier
            .width(214.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .background(Surge.PanelHi)
            .border(
                width = if (salon.isVip) 2.dp else 1.dp,
                color = if (salon.isVip) Surge.Gold else Surge.Stroke,
                shape = RoundedCornerShape(20.dp),
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Card Artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Image(
                    painter = painterResource(salon.cardRes),
                    contentDescription = salon.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x44000000), Color(0x00000000), Color(0xEE0C0E14))
                            )
                        )
                )

                // Top badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(diffColor.copy(alpha = 0.9f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = diffLabel,
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            color = Color.White,
                        )
                    }
                    if (salon.isVip) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Surge.Gold)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "VIP",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = Color(0xFF1A0B00),
                            )
                        }
                    }
                }

                // Salon Name & City
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = salon.city.uppercase(),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Cyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = salon.name,
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Prize & Entry details + Action Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101422))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "PRIZE POOL",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Surge.TextDim,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.icon_coin),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Catalog.formatChips(salon.prize),
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                color = Surge.Gold,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ENTRY",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Surge.TextDim,
                        )
                        Text(
                            text = Catalog.formatChips(salon.stake),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Surge.Text,
                        )
                    }
                }

                // Action Button
                when {
                    locked -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF232A3E)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = Surge.TextDim,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "UNLOCK LV ${salon.minLevel}",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Surge.TextDim,
                                )
                            }
                        }
                    }

                    needsCoins -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald))
                                )
                                .clickable { onGetCoins() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "GET COINS",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = Color.White,
                            )
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                                )
                                .clickable { onPlay() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "PLAY",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                letterSpacing = 1.sp,
                                color = Color(0xFF1A0B00),
                            )
                        }
                    }
                }
            }
        }

        // Lock Scrim Overlay
        if (locked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x77060C20)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC0C0E14))
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = Surge.Gold,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LEVEL ${salon.minLevel} REQUIRED",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Surge.Text,
                    )
                }
            }
        }
    }
}
