package com.rork.ballsurge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.ballsurge.R
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.ChestDef
import com.rork.ballsurge.data.OwnedChest
import androidx.compose.ui.platform.LocalContext
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.i18n.tx
import com.rork.ballsurge.services.ReviewHelper
import com.rork.ballsurge.ui.components.CurrentActivity
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge
import kotlinx.coroutines.launch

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
    val badgeCount: Int = 0,
    val onClick: () -> Unit,
)

private data class ChestReveal(
    val chest: ChestDef,
    val coins: Long,
    val gems: Int,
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
    onOpenInvite: () -> Unit = {},
    onOpenSocial: (String) -> Unit,
) {
    val profile by PlayerRepository.profile.collectAsState()
    val avatar = Catalog.avatar(profile.avatarId)
    val xpMax = Catalog.xpForLevel(profile.level).coerceAtLeast(1L)
    val xpFraction = (profile.xp.toFloat() / xpMax.toFloat()).coerceIn(0f, 1f)
    val rankLabel = Catalog.rankLabel(profile.trophies)
    var showChestsDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (PlayerRepository.shouldShowReviewPrompt()) {
            delay(1_200L)
            if (PlayerRepository.shouldShowReviewPrompt()) {
                showReviewDialog = true
            }
        }
    }

    BackHandler(enabled = showChestsDialog || showReviewDialog) {
        if (showReviewDialog) {
            PlayerRepository.snoozeReviewPrompt()
            showReviewDialog = false
        } else {
            showChestsDialog = false
        }
    }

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
        DockItem("CHESTS", R.drawable.chest_gold, badgeCount = profile.ownedChests.size, onClick = {
            SoundManager.play(Sfx.UI)
            showChestsDialog = true
        }),
        DockItem("SPIN WHEEL", R.drawable.shop_spin_wheel, badge = freeSpinAvailable, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenWheel()
        }),
        DockItem("REWARDS", R.drawable.icon_tasks, badge = hasClaimableMission, onClick = {
            SoundManager.play(Sfx.UI)
            onOpenRewards()
        }),
        DockItem(tx("INVITE", "DAVET"), R.drawable.icon_gift, badge = PlayerRepository.canClaimDailyShareBonus(), onClick = {
            SoundManager.play(Sfx.UI)
            onOpenInvite()
        }),
        DockItem(tx("PROFILE", "PROFİL"), R.drawable.rank_emblem, onClick = {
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

                // Right HUD: Victory Chests badge, Coins, Gems, Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Invite & Earn viral pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF0A3A2A), Color(0xFF0E5A3E)))
                            )
                            .border(1.5.dp, Surge.Win, RoundedCornerShape(999.dp))
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                onOpenInvite()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.icon_gift),
                            contentDescription = "Invite",
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = tx("INVITE +5K", "DAVET +5K"),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = Surge.Win,
                        )
                    }

                    if (profile.ownedChests.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF2B1C06), Color(0xFF42290A)))
                                )
                                .border(1.5.dp, Surge.Gold, RoundedCornerShape(999.dp))
                                .clickable {
                                    SoundManager.play(Sfx.UI)
                                    showChestsDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.chest_gold),
                                contentDescription = "Victory Chests",
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "${profile.ownedChests.size} READY",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = Surge.Gold,
                            )
                        }
                    }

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

        // Interactive Victory Chests Opening Dialog
        AnimatedVisibility(
            visible = showChestsDialog,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize(),
        ) {
            VictoryChestsDialog(
                ownedChests = profile.ownedChests,
                onDismiss = {
                    SoundManager.play(Sfx.UI)
                    showChestsDialog = false
                },
            )
        }

        // Sincere, Policy-Compliant Google Play Review Prompt (no rewards, no gating)
        AnimatedVisibility(
            visible = showReviewDialog && !showChestsDialog,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize(),
        ) {
            val ctx = LocalContext.current
            PlayStoreReviewDialog(
                onRateNow = {
                    SoundManager.play(Sfx.UI)
                    PlayerRepository.markReviewCompleted()
                    showReviewDialog = false
                    ReviewHelper.launchInAppReview(CurrentActivity.get(), ctx)
                },
                onLater = {
                    SoundManager.play(Sfx.UI)
                    PlayerRepository.snoozeReviewPrompt()
                    showReviewDialog = false
                },
                onAlreadyReviewed = {
                    SoundManager.play(Sfx.UI)
                    PlayerRepository.markReviewCompleted()
                    showReviewDialog = false
                },
            )
        }
    }
}

@Composable
private fun PlayStoreReviewDialog(
    onRateNow: () -> Unit,
    onLater: () -> Unit,
    onAlreadyReviewed: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC804060E))
            .clickable(onClick = onLater),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A223A), Color(0xFF0D1324)),
                    ),
                )
                .border(1.5.dp, Surge.Gold.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                .clickable(enabled = false, onClick = {})
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "♥  ★ ★ ★ ★ ★  ♥",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = Surge.Gold,
                letterSpacing = 2.sp,
            )
            Text(
                text = tx("ENJOYING 8 BALL PRO?", "8 BALL BİLARDO HOŞUNA GİDİYOR MU?"),
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                color = Color.White,
            )
            Text(
                text = tx(
                    "We build 8 Ball Pool: Pro Billiards with love for pool fans. Your honest review on Google Play helps us improve the game and reach more players ♥",
                    "8 Ball Bilardo: Pro Pool'u bilardo severler için büyük bir özenle geliştiriyoruz. Google Play'de samimi bir yorum bırakarak hem oyunu geliştirmemize hem de daha fazla oyuncuya ulaşmamıza destek olabilirsin ♥",
                ),
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = Surge.TextDim,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Surge.Orange, Surge.Gold)))
                    .clickable(onClick = onRateNow)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tx("RATE ON GOOGLE PLAY ♥", "GOOGLE PLAY'DE YORUM YAP ♥"),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Color(0xFF120B04),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x22FFFFFF))
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(12.dp))
                        .clickable(onClick = onLater)
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tx("MAYBE LATER", "SONRA HATIRLAT"),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Surge.Text,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x16FFFFFF))
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(12.dp))
                        .clickable(onClick = onAlreadyReviewed)
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tx("ALREADY REVIEWED", "ZATEN YORUM YAPTIM"),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Surge.TextDim,
                    )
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
            if (item.badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Surge.Orange)
                        .border(1.dp, Color.White, RoundedCornerShape(999.dp))
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.badgeCount.toString(),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = Color.White,
                    )
                }
            } else if (item.badge) {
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

@Composable
private fun VictoryChestsDialog(
    ownedChests: List<OwnedChest>,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var openingChestId by remember { mutableStateOf<String?>(null) }
    var revealedReward by remember { mutableStateOf<ChestReveal?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC040712))
            .clickable(enabled = openingChestId == null) { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF131B33), Color(0xFF0A0F1F)),
                    ),
                )
                .border(1.5.dp, Surge.GoldTrim.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(16.dp),
        ) {
            // Dialog Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.chest_gold),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = "VICTORY CHESTS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Gold,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Surge.Orange.copy(alpha = 0.22f))
                            .border(1.dp, Surge.Orange, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${ownedChests.size} READY",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = Surge.Gold,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Surge.PanelHi)
                        .border(1.dp, Surge.Stroke, CircleShape)
                        .clickable(enabled = openingChestId == null) { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Surge.Text,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val reveal = revealedReward
            if (reveal != null) {
                // Celebratory Reward Reveal Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF2B220C), Color(0xFF101628)),
                            ),
                        )
                        .border(2.dp, Surge.Gold, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "${reveal.chest.name.uppercase()} OPENED!",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Gold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Image(
                        painter = painterResource(reveal.chest.iconRes),
                        contentDescription = reveal.chest.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(84.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1A2238))
                                .border(1.dp, Surge.GoldTrim, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.icon_coin),
                                contentDescription = "Coins",
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "+${Catalog.formatChips(reveal.coins)} CHIPS",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = Surge.Gold,
                            )
                        }
                        if (reveal.gems > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF102438))
                                    .border(1.dp, Surge.Cyan, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.icon_gem),
                                    contentDescription = "Gems",
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "+${reveal.gems} GEMS",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = Surge.Cyan,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald)),
                            )
                            .border(1.dp, Surge.Win, RoundedCornerShape(12.dp))
                            .clickable {
                                SoundManager.play(Sfx.COIN_BURST)
                                revealedReward = null
                            }
                            .padding(horizontal = 32.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "COLLECT",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = Color.White,
                        )
                    }
                }
            } else if (ownedChests.isEmpty()) {
                // Empty state
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        listOf(
                            R.drawable.chest_bronze,
                            R.drawable.chest_silver,
                            R.drawable.chest_gold,
                            R.drawable.chest_diamond,
                        ).forEach { res ->
                            Image(
                                painter = painterResource(res),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(54.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "NO VICTORY CHESTS YET",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        color = Color.White,
                    )
                    Text(
                        text = "Win 1v1 salon matches to earn Bronze, Silver, Gold & Diamond Chests!",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Surge.TextDim,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                // Owned Chests Carousel
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    items(ownedChests, key = { it.id }) { owned ->
                        val chestDef = Catalog.chest(owned.chestId)
                        OwnedChestCard(
                            ownedChest = owned,
                            chestDef = chestDef,
                            isOpening = openingChestId == owned.id,
                            anyOpening = openingChestId != null,
                            onOpen = {
                                if (openingChestId != null) return@OwnedChestCard
                                openingChestId = owned.id
                                SoundManager.play(Sfx.CASE_OPEN)
                                scope.launch {
                                    kotlinx.coroutines.delay(460L)
                                    val reward = PlayerRepository.openChest(owned.id)
                                    if (reward != null) {
                                        SoundManager.play(Sfx.RARE_REVEAL)
                                        revealedReward = ChestReveal(
                                            chest = chestDef,
                                            coins = reward.first,
                                            gems = reward.second,
                                        )
                                    }
                                    openingChestId = null
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnedChestCard(
    ownedChest: OwnedChest,
    chestDef: ChestDef,
    isOpening: Boolean,
    anyOpening: Boolean,
    onOpen: () -> Unit,
) {
    val shakeAngle = remember(ownedChest.id) { Animatable(0f) }
    val scaleAnim = remember(ownedChest.id) { Animatable(1f) }

    androidx.compose.runtime.LaunchedEffect(isOpening) {
        if (isOpening) {
            scaleAnim.animateTo(1.12f, animationSpec = tween(90))
            val angles = listOf(-14f, 14f, -11f, 11f, -6f, 6f, 0f)
            for (angle in angles) {
                shakeAngle.animateTo(angle, animationSpec = tween(55))
            }
            scaleAnim.animateTo(1f, animationSpec = tween(80))
        } else {
            shakeAngle.snapTo(0f)
            scaleAnim.snapTo(1f)
        }
    }

    Column(
        modifier = Modifier
            .width(178.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF192340), Color(0xFF0E1426)),
                ),
            )
            .border(
                width = if (isOpening) 2.dp else 1.2.dp,
                color = if (isOpening) Surge.Gold else Surge.GoldTrim.copy(alpha = 0.65f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(enabled = !anyOpening) { onOpen() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Surge.Gold.copy(alpha = 0.18f))
                .border(1.dp, Surge.GoldTrim.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = chestDef.tier,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = Surge.Gold,
            )
        }

        Image(
            painter = painterResource(chestDef.iconRes),
            contentDescription = chestDef.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(82.dp)
                .graphicsLayer {
                    rotationZ = shakeAngle.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = chestDef.name,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${Catalog.formatChips(chestDef.minCoins)}–${Catalog.formatChips(chestDef.maxCoins)} • +${chestDef.gems}G",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Surge.Cyan,
                maxLines = 1,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isOpening) {
                        Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald))
                    } else {
                        Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                    },
                )
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isOpening) "OPENING..." else "TAP TO OPEN",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = if (isOpening) Color.White else Color(0xFF1A0B00),
            )
        }
    }
}
