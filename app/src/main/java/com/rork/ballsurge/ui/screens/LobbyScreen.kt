package com.rork.ballsurge.ui.screens

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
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
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge

private data class LobbyModeCard(
    val title: String,
    val subtitle: String,
    val badge: String?,
    val accent: Color,
    @DrawableRes val imageRes: Int,
    val featured: Boolean = false,
    val onClick: () -> Unit,
)

private data class DockItem(
    val label: String,
    @DrawableRes val iconRes: Int,
    val badge: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun LobbyScreen(
    onPlay1v1: () -> Unit,
    onPractice: () -> Unit,
    onPassAndPlay: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenCues: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWheel: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenSocial: (String) -> Unit,
) {
    val profile by PlayerRepository.profile.collectAsState()
    val avatar = Catalog.avatar(profile.avatarId)
    val xpMax = Catalog.xpForLevel(profile.level).coerceAtLeast(1L)
    val xpFraction = (profile.xp.toFloat() / xpMax.toFloat()).coerceIn(0f, 1f)
    val rankLabel = Catalog.rankLabel(profile.trophies)

    val hasClaimableMission = Catalog.dailyMissions.any { m ->
        m.id !in profile.claimedMissions && (profile.missionProgress[m.id] ?: 0) >= m.target
    }
    val today = System.currentTimeMillis() / 86_400_000L
    val freeSpinAvailable = profile.lastSpinDay < today

    val modeCards = listOf(
        LobbyModeCard(
            title = "1v1 MATCH",
            subtitle = "22 World Salons • Win Chips",
            badge = "LIVE",
            accent = Surge.Orange,
            imageRes = R.drawable.card_1v1,
            featured = true,
            onClick = {
                SoundManager.play(Sfx.UI)
                onPlay1v1()
            },
        ),
        LobbyModeCard(
            title = "RANKED",
            subtitle = "$rankLabel • ${profile.trophies} Trophies",
            badge = "SEASON",
            accent = Surge.Gold,
            imageRes = R.drawable.tile_ranked,
            onClick = {
                SoundManager.play(Sfx.UI)
                onOpenSocial("ranked")
            },
        ),
        LobbyModeCard(
            title = "PRACTICE LAB",
            subtitle = "Free Table • Sharpen Aim",
            badge = null,
            accent = Surge.Cyan,
            imageRes = R.drawable.tile_shotlab,
            onClick = {
                SoundManager.play(Sfx.UI)
                onPractice()
            },
        ),
        LobbyModeCard(
            title = "PASS & PLAY",
            subtitle = "Local 2-Player Match",
            badge = "2P",
            accent = Surge.Emerald,
            imageRes = R.drawable.tile_8ball,
            onClick = {
                SoundManager.play(Sfx.UI)
                onPassAndPlay()
            },
        ),
        LobbyModeCard(
            title = "TOURNAMENTS",
            subtitle = "Bracket Cups • Big Prizes",
            badge = "CUP",
            accent = Surge.Amber,
            imageRes = R.drawable.card_tournaments,
            onClick = {
                SoundManager.play(Sfx.UI)
                onOpenSocial("tournaments")
            },
        ),
        LobbyModeCard(
            title = "SURGE PASS",
            subtitle = "20 Tiers of Rewards",
            badge = "PRO",
            accent = Surge.Pink,
            imageRes = R.drawable.card_pass,
            onClick = {
                SoundManager.play(Sfx.UI)
                onOpenSocial("pass")
            },
        ),
        LobbyModeCard(
            title = "CLUBS",
            subtitle = if (profile.clubId != null) "Active Member" else "Join a Billiard Club",
            badge = null,
            accent = Surge.Royal,
            imageRes = R.drawable.card_clubs,
            onClick = {
                SoundManager.play(Sfx.UI)
                onOpenSocial("clubs")
            },
        ),
    )

    val dockItems = listOf(
        DockItem("SHOP", R.drawable.icon_shop, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenShop()
        }),
        DockItem("CUES", R.drawable.icon_cues, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenCues()
        }),
        DockItem("CUSTOMIZE", R.drawable.tile_balls, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenCustomize()
        }),
        DockItem("SPIN WHEEL", R.drawable.shop_spin_wheel, badge = freeSpinAvailable, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenWheel()
        }),
        DockItem("REWARDS", R.drawable.icon_tasks, badge = hasClaimableMission, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenRewards()
        }),
        DockItem("PROFILE", R.drawable.rank_emblem, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenProfile()
        }),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_lobby),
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
                            Color(0xBB060C20),
                            Color(0x660C0E14),
                            Color(0xDD060C20),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top HUD bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Player badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.GoldTrim.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .clickable {
                            SoundManager.play(Sfx.UI)
                            onOpenProfile()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Image(
                            painter = painterResource(avatar.res),
                            contentDescription = profile.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(2.dp, Surge.Gold, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Surge.Orange)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "LV ${profile.level}",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp,
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.width(136.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = profile.name,
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Surge.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = rankLabel.uppercase(),
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Surge.Gold,
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF1F2740))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(xpFraction.coerceAtLeast(0.05f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(Surge.Cyan, Surge.Gold))
                                    )
                            )
                        }
                    }
                }

                // Right HUD: Coins, Gems, Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Coins pill with + button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Surge.Panel)
                            .border(1.dp, Surge.GoldTrim.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                onOpenShop()
                            }
                            .padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.icon_coin),
                            contentDescription = "Coins",
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Catalog.formatChips(profile.coins),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Surge.Gold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Surge.Emerald),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Buy Coins",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    // Gems pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Surge.Panel)
                            .border(1.dp, Surge.Cyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                onOpenShop()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.icon_gem),
                            contentDescription = "Gems",
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = profile.gems.toString(),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Surge.Cyan,
                        )
                    }

                    // Settings button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Surge.Panel)
                            .border(1.dp, Surge.Stroke, CircleShape)
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                onOpenSettings()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Surge.Text,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Center Mode Cards Carousel
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(modeCards) { card ->
                    LobbyModeCardView(card = card)
                }
            }

            // Bottom Dock Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surge.Panel)
                    .border(1.dp, Surge.Stroke, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dockItems.forEach { item ->
                    DockButton(item = item)
                }
            }
        }
    }
}

@Composable
private fun LobbyModeCardView(card: LobbyModeCard) {
    val width = if (card.featured) 232.dp else 174.dp
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .background(Surge.PanelHi)
            .border(
                width = if (card.featured) 2.dp else 1.dp,
                color = if (card.featured) card.accent else Surge.Stroke,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable { card.onClick() }
    ) {
        Image(
            painter = painterResource(card.imageRes),
            contentDescription = card.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x33060C20),
                            Color(0x55060C20),
                            Color(0xEE060C20),
                        )
                    )
                )
        )

        if (card.badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(card.accent)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = card.badge,
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = Color.White,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Text(
                text = card.title,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = if (card.featured) 24.sp else 19.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = card.subtitle,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Surge.Text.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.featured) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Surge.Orange, Surge.Gold))
                        )
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "PLAY NOW",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Color(0xFF1A0B00),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockButton(item: DockItem) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { item.onClick() }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Image(
                painter = painterResource(item.iconRes),
                contentDescription = item.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp),
            )
            if (item.badge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Surge.Loss)
                        .border(1.dp, Color.White, CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Surge.Text,
        )
    }
}
