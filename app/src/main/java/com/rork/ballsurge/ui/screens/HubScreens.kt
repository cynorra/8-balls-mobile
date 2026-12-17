package com.rork.ballsurge.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.ballsurge.R
import com.rork.ballsurge.ads.AdsManager
import com.rork.ballsurge.audio.MusicTracks
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.billing.BillingManager
import com.rork.ballsurge.data.BallSkin
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.ChalkDef
import com.rork.ballsurge.data.CueDef
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.data.ShareHelper
import com.rork.ballsurge.i18n.tx
import com.rork.ballsurge.services.ReviewHelper
import com.rork.ballsurge.data.Rarity
import com.rork.ballsurge.data.TableSkin
import com.rork.ballsurge.i18n.I18n
import com.rork.ballsurge.ui.components.CurrentActivity
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ScreenTopBar(
    title: String,
    coins: Long,
    gems: Int,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surge.Panel)
            .border(1.dp, Surge.Stroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Surge.PanelHi)
                    .border(1.dp, Surge.Stroke, CircleShape)
                    .clickable {
                        SoundManager.play(Sfx.UI)
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Surge.Text,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = title,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.sp,
                color = Color.White,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF101628))
                    .border(1.dp, Surge.GoldTrim.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.icon_coin),
                    contentDescription = "Coins",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = Catalog.formatChips(coins),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Surge.Gold,
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF101628))
                    .border(1.dp, Surge.Cyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.icon_gem),
                    contentDescription = "Gems",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = gems.toString(),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Surge.Cyan,
                )
            }
        }
    }
}

@Composable
private fun HubBackground(content: @Composable () -> Unit) {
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
                        listOf(Color(0xD8060C20), Color(0xCC0C0E14), Color(0xEE060C20))
                    )
                )
        )
        content()
    }
}

@Composable
private fun RarityBadge(rarity: Rarity) {
    val color = Color(rarity.colorHex)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.22f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(
            text = rarity.label.uppercase(),
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            color = color,
        )
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange))
                else Brush.horizontalGradient(listOf(Surge.PanelHi, Surge.PanelHi))
            )
            .border(
                1.dp,
                if (selected) Surge.Gold else Surge.Stroke,
                RoundedCornerShape(10.dp),
            )
            .clickable {
                SoundManager.play(Sfx.UI)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = if (selected) Color.White else Surge.TextDim,
        )
    }
}

// ---------------------------------------------------------------------------
// 1. SHOP SCREEN
// ---------------------------------------------------------------------------
@Composable
fun ShopScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    val livePrices by BillingManager.prices.collectAsState()
    var statusMessage by remember { mutableStateOf<String?>(null) }

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "SURGE SHOP",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            statusMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Surge.EmeraldDeep.copy(alpha = 0.85f))
                        .border(1.dp, Surge.Win, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = msg,
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                // Free Ad Reward Banner
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF132A4A), Color(0xFF1C3F30)))
                            )
                            .border(1.5.dp, Surge.Win.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.icon_gift),
                                contentDescription = "Free Reward",
                                modifier = Modifier.size(44.dp),
                            )
                            Column {
                                Text(
                                    text = "FREE CHIPS & GEMS",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Watch a short video to claim +2,500 Chips & +5 Gems",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Surge.Text.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald))
                                )
                                .clickable {
                                    SoundManager.play(Sfx.UI)
                                    val act = CurrentActivity.get()
                                    if (act != null) {
                                        AdsManager.showRewarded(act) {
                                            PlayerRepository.addCoins(2_500L)
                                            PlayerRepository.addGems(5)
                                            SoundManager.play(Sfx.COIN_BURST)
                                            statusMessage = "Reward claimed: +2,500 Chips & +5 Gems!"
                                        }
                                    } else {
                                        PlayerRepository.addCoins(2_500L)
                                        PlayerRepository.addGems(5)
                                        SoundManager.play(Sfx.COIN_BURST)
                                        statusMessage = "Reward claimed: +2,500 Chips & +5 Gems!"
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "WATCH AD",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Coin & Gem Packs
                item {
                    Text(
                        text = "CHIPS & VIP PACKS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Gold,
                    )
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(Catalog.shopPacks, key = { it.id }) { pack ->
                            val priceText = livePrices[pack.id] ?: pack.priceLabel
                            Column(
                                modifier = Modifier
                                    .width(172.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Surge.Panel)
                                    .border(
                                        1.dp,
                                        if (pack.badge != null) Surge.GoldTrim else Surge.Stroke,
                                        RoundedCornerShape(16.dp),
                                    )
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        painter = painterResource(pack.iconRes),
                                        contentDescription = pack.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .align(Alignment.Center),
                                    )
                                    if (pack.badge != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Surge.Orange)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = pack.badge,
                                                fontFamily = SairaCondensed,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = pack.title,
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pack.subtitle,
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = Surge.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                                        )
                                        .clickable {
                                            SoundManager.play(Sfx.UI)
                                            val grant = {
                                                PlayerRepository.addCoins(pack.coins)
                                                if (pack.gems > 0) PlayerRepository.addGems(pack.gems)
                                                if (pack.id.contains("vip")) {
                                                    PlayerRepository.update { it.copy(vipActive = true) }
                                                }
                                                SoundManager.play(Sfx.PURCHASE)
                                                statusMessage = "Purchased ${pack.title}!"
                                            }
                                            val act = CurrentActivity.get()
                                            if (act != null) {
                                                BillingManager.purchase(act, pack.id, grant)
                                            } else {
                                                grant()
                                            }
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = priceText,
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = Color(0xFF1A0B00),
                                    )
                                }
                            }
                        }
                    }
                }

                // Chests Preview
                item {
                    Text(
                        text = "REWARD CHESTS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Cyan,
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(Catalog.chests, key = { it.id }) { chest ->
                            Column(
                                modifier = Modifier
                                    .width(146.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Surge.Panel)
                                    .border(1.dp, Surge.Stroke, RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Image(
                                    painter = painterResource(chest.iconRes),
                                    contentDescription = chest.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(56.dp),
                                )
                                Text(
                                    text = chest.name,
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${Catalog.formatChips(chest.minCoins)}–${Catalog.formatChips(chest.maxCoins)}",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Surge.Gold,
                                )
                                Text(
                                    text = "+${chest.gems} Gems",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Surge.Cyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. COLLECTION SCREEN (CUES)
// ---------------------------------------------------------------------------
@Composable
fun CollectionScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "CUE COLLECTION",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(Catalog.cues, key = { it.id }) { cue ->
                    val owned = cue.id in profile.ownedCues
                    val equipped = profile.equippedCueId == cue.id
                    CueCard(
                        cue = cue,
                        owned = owned,
                        equipped = equipped,
                        playerCoins = profile.coins,
                        canAfford = (cue.priceCoins > 0L && profile.coins >= cue.priceCoins) ||
                            (cue.priceGems > 0 && profile.gems >= cue.priceGems) ||
                            (cue.priceCoins == 0L && cue.priceGems == 0),
                        onAction = {
                            if (owned) {
                                PlayerRepository.equipCue(cue.id)
                                SoundManager.play(Sfx.UI)
                            } else {
                                val ok = PlayerRepository.buyCue(cue)
                                SoundManager.play(if (ok) Sfx.PURCHASE else Sfx.FOUL)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CueCard(
    cue: CueDef,
    owned: Boolean,
    equipped: Boolean,
    playerCoins: Long,
    canAfford: Boolean,
    onAction: () -> Unit,
) {
    val rarityColor = Color(cue.rarity.colorHex)
    Column(
        modifier = Modifier
            .width(226.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(Surge.Panel)
            .border(
                width = if (equipped) 2.dp else 1.dp,
                color = if (equipped) Surge.Gold else rarityColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RarityBadge(cue.rarity)
                if (equipped) {
                    Text(
                        text = "EQUIPPED",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = Surge.Win,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = cue.name,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 19.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0F1D))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(cue.previewRes),
                    contentDescription = cue.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            StatBar("POWER", cue.power, Surge.Orange)
            Spacer(modifier = Modifier.height(4.dp))
            StatBar("AIM", cue.aim, Surge.Cyan)
            Spacer(modifier = Modifier.height(4.dp))
            StatBar("SPIN", cue.spin, Surge.Pink)
            Spacer(modifier = Modifier.height(4.dp))
            StatBar("TIME", cue.time, Surge.Gold)
        }

        val btnLabel = when {
            equipped -> "EQUIPPED"
            owned -> "EQUIP"
            cue.priceCoins > 0L && playerCoins >= cue.priceCoins -> "BUY • ${Catalog.formatChips(cue.priceCoins)}"
            cue.priceGems > 0 && (cue.priceCoins <= 0L || playerCoins < cue.priceCoins) -> "BUY • ${cue.priceGems} GEMS"
            cue.priceCoins > 0L -> "BUY • ${Catalog.formatChips(cue.priceCoins)}"
            else -> "FREE"
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        equipped -> Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald))
                        owned -> Brush.horizontalGradient(listOf(Surge.RoyalDeep, Surge.Royal))
                        canAfford -> Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                        else -> Brush.horizontalGradient(listOf(Color(0xFF242A3B), Color(0xFF242A3B)))
                    }
                )
                .clickable(enabled = !equipped) { onAction() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = btnLabel,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = if (!owned && canAfford) Color(0xFF1A0B00) else Color.White,
            )
        }
    }
}

@Composable
private fun StatBar(label: String, value: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Surge.TextDim,
            modifier = Modifier.width(42.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF1D2438))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((value / 10f).coerceIn(0.1f, 1f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
        Text(
            text = "$value",
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = Surge.Text,
            modifier = Modifier.width(18.dp),
            textAlign = TextAlign.End,
        )
    }
}

// ---------------------------------------------------------------------------
// 3. CUSTOMIZE SCREEN (BALLS / TABLES / CHALKS)
// ---------------------------------------------------------------------------
@Composable
fun CustomizeScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    var tab by remember { mutableStateOf("balls") }

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "CUSTOMIZE",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TabChip("BALLS", tab == "balls") { tab = "balls" }
                TabChip("TABLES", tab == "tables") { tab = "tables" }
                TabChip("CHALKS", tab == "chalks") { tab = "chalks" }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (tab) {
                "balls" -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(156.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(Catalog.ballSkins, key = { it.id }) { skin: BallSkin ->
                            val owned = skin.id in profile.ownedBallSkins
                            val equipped = profile.equippedBallSkinId == skin.id
                            val priceLabel = when {
                                skin.priceCoins > 0L && profile.coins >= skin.priceCoins -> Catalog.formatChips(skin.priceCoins)
                                skin.priceGems > 0 && (skin.priceCoins <= 0L || profile.coins < skin.priceCoins) -> "${skin.priceGems} GEMS"
                                skin.priceCoins > 0L -> Catalog.formatChips(skin.priceCoins)
                                else -> "FREE"
                            }
                            CustomizeItemCard(
                                name = skin.name,
                                rarity = skin.rarity,
                                imageRes = skin.iconRes,
                                owned = owned,
                                equipped = equipped,
                                priceLabel = priceLabel,
                                onAction = {
                                    if (owned) {
                                        PlayerRepository.equipBallSkin(skin.id)
                                        SoundManager.play(Sfx.UI)
                                    } else {
                                        val ok = PlayerRepository.buyBallSkin(skin)
                                        SoundManager.play(if (ok) Sfx.PURCHASE else Sfx.FOUL)
                                    }
                                },
                            )
                        }
                    }
                }

                "tables" -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(180.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(Catalog.tableSkins, key = { it.id }) { skin: TableSkin ->
                            val owned = skin.id in profile.ownedTableSkins
                            val equipped = profile.equippedTableSkinId == skin.id
                            val priceLabel = when {
                                skin.priceCoins > 0L && profile.coins >= skin.priceCoins -> Catalog.formatChips(skin.priceCoins)
                                skin.priceGems > 0 && (skin.priceCoins <= 0L || profile.coins < skin.priceCoins) -> "${skin.priceGems} GEMS"
                                skin.priceCoins > 0L -> Catalog.formatChips(skin.priceCoins)
                                else -> "FREE"
                            }
                            CustomizeItemCard(
                                name = skin.name,
                                rarity = skin.rarity,
                                imageRes = skin.previewRes,
                                owned = owned,
                                equipped = equipped,
                                priceLabel = priceLabel,
                                widePreview = true,
                                onAction = {
                                    if (owned) {
                                        PlayerRepository.equipTableSkin(skin.id)
                                        SoundManager.play(Sfx.UI)
                                    } else {
                                        val ok = PlayerRepository.buyTableSkin(skin)
                                        SoundManager.play(if (ok) Sfx.PURCHASE else Sfx.FOUL)
                                    }
                                },
                            )
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(156.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(Catalog.chalks, key = { it.id }) { chalk: ChalkDef ->
                            val owned = chalk.id in profile.ownedChalks
                            val equipped = profile.equippedChalkId == chalk.id
                            CustomizeItemCard(
                                name = chalk.name,
                                rarity = chalk.rarity,
                                imageRes = chalk.iconRes,
                                owned = owned,
                                equipped = equipped,
                                priceLabel = Catalog.formatChips(chalk.priceCoins),
                                onAction = {
                                    if (owned) {
                                        PlayerRepository.equipChalk(chalk.id)
                                        SoundManager.play(Sfx.CHALK)
                                    } else {
                                        val ok = PlayerRepository.buyChalk(chalk)
                                        SoundManager.play(if (ok) Sfx.PURCHASE else Sfx.FOUL)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeItemCard(
    name: String,
    rarity: Rarity,
    imageRes: Int,
    owned: Boolean,
    equipped: Boolean,
    priceLabel: String,
    widePreview: Boolean = false,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Surge.Panel)
            .border(
                width = if (equipped) 2.dp else 1.dp,
                color = if (equipped) Surge.Gold else Surge.Stroke,
                shape = RoundedCornerShape(14.dp),
            )
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RarityBadge(rarity)
        Image(
            painter = painterResource(imageRes),
            contentDescription = name,
            contentScale = if (widePreview) ContentScale.Crop else ContentScale.Fit,
            modifier = if (widePreview) {
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
            } else {
                Modifier.size(62.dp)
            },
        )
        Text(
            text = name,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    when {
                        equipped -> Surge.Emerald
                        owned -> Surge.Royal
                        else -> Surge.Orange
                    }
                )
                .clickable(enabled = !equipped) { onAction() }
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    equipped -> "EQUIPPED"
                    owned -> "EQUIP"
                    priceLabel == "FREE" -> "FREE"
                    else -> "BUY • $priceLabel"
                },
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                color = Color.White,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 4. PROFILE SCREEN
// ---------------------------------------------------------------------------
@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }
    val avatar = Catalog.avatar(profile.avatarId)
    val totalMatches = profile.wins + profile.losses
    val winRate = if (totalMatches > 0) (profile.wins * 100 / totalMatches) else 0

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "PLAYER PROFILE",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left: Identity + Career Stats
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(avatar.res),
                            contentDescription = profile.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, Surge.Gold, CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { if (it.length <= 18) nameDraft = it },
                                singleLine = true,
                                label = { Text("Display Name", fontFamily = SairaCondensed) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Surge.Orange,
                                    unfocusedBorderColor = Surge.Stroke,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Surge.Orange)
                                .clickable {
                                    val clean = nameDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        PlayerRepository.update { it.copy(name = clean) }
                                        SoundManager.play(Sfx.UI)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "SAVE",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = Color.White,
                            )
                        }
                    }

                    Text(
                        text = "CAREER STATISTICS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Gold,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatTile("WINS", profile.wins.toString(), Surge.Win, Modifier.weight(1f))
                        StatTile("LOSSES", profile.losses.toString(), Surge.Loss, Modifier.weight(1f))
                        StatTile("WIN RATE", "$winRate%", Surge.Cyan, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatTile("BEST STREAK", profile.bestStreak.toString(), Surge.Orange, Modifier.weight(1f))
                        StatTile("BALLS POTTED", profile.ballsPotted.toString(), Surge.Text, Modifier.weight(1f))
                        StatTile("TROPHIES", profile.trophies.toString(), Surge.Gold, Modifier.weight(1f))
                    }

                    val shareCtx = androidx.compose.ui.platform.LocalContext.current
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(Surge.Cyan, Surge.Royal)))
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                ShareHelper.shareProfileCard(shareCtx, profile)
                                if (PlayerRepository.recordSocialShare()) {
                                    SoundManager.play(Sfx.COIN_BURST)
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tx("SHARE PROFILE CARD (SOCIAL MEDIA)", "PROFİL KARTINI PAYLAŞ (SOSYAL MEDYA)"),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = Color.White,
                        )
                    }
                    StatTile(
                        label = "DIVISION RANK",
                        value = "${Catalog.rankLabel(profile.trophies).uppercase()} • LEVEL ${profile.level}",
                        accent = Surge.Gold,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Right: Avatar Picker
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = "SELECT AVATAR",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp,
                        color = Surge.Cyan,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(62.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(Catalog.avatars, key = { it.id }) { av ->
                            val selected = av.id == profile.avatarId
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Surge.Gold else Surge.Stroke,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        SoundManager.play(Sfx.UI)
                                        PlayerRepository.update { it.copy(avatarId = av.id) }
                                    },
                            ) {
                                Image(
                                    painter = painterResource(av.res),
                                    contentDescription = av.id,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101628))
            .border(1.dp, Surge.Stroke, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = Surge.TextDim,
        )
        Text(
            text = value,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            color = accent,
        )
    }
}

// ---------------------------------------------------------------------------
// 5. SETTINGS SCREEN
// ---------------------------------------------------------------------------
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    val settings = profile.settings

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "SETTINGS",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Left column: Toggles & Gameplay Controls
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = tx("AUDIO & CONTROLS", "SES & KONTROLLER"),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Surge.Gold,
                    )

                    SettingToggleRow(tx("Music", "Müzik"), settings.musicEnabled) { enabled ->
                        PlayerRepository.updateSettings { it.copy(musicEnabled = enabled) }
                        SoundManager.setMusicEnabled(enabled, settings.musicTrackId)
                    }
                    SettingToggleRow(tx("Sound Effects (SFX)", "Ses Efektleri (SFX)"), settings.sfxEnabled) { enabled ->
                        PlayerRepository.updateSettings { it.copy(sfxEnabled = enabled) }
                        SoundManager.sfxEnabled = enabled
                        if (enabled) SoundManager.play(Sfx.UI)
                    }
                    SettingToggleRow(tx("Vibration", "Titreşim"), settings.vibrationEnabled) { enabled ->
                        PlayerRepository.updateSettings { it.copy(vibrationEnabled = enabled) }
                        SoundManager.vibrationEnabled = enabled
                        if (enabled) SoundManager.vibrate(25L)
                    }
                    SettingToggleRow(tx("Left-Handed Mode", "Solak Modu"), settings.leftHanded) { enabled ->
                        PlayerRepository.updateSettings { it.copy(leftHanded = enabled) }
                        SoundManager.play(Sfx.UI)
                    }

                    // Aim Guide Level
                    Text(
                        text = tx("AIM GUIDE LEVEL", "NİŞAN KILAVUZU"),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Surge.TextDim,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to tx("Minimal", "Minimal"),
                            1 to tx("Standard", "Standart"),
                            2 to tx("Full", "Tam"),
                        ).forEach { (lvl, lbl) ->
                            TabChip(lbl, settings.aimGuideLevel == lvl) {
                                PlayerRepository.updateSettings { it.copy(aimGuideLevel = lvl) }
                            }
                        }
                    }

                    // Aim Sensitivity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = tx("AIM SENSITIVITY", "NİŞAN HASSASİYETİ"),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Surge.TextDim,
                        )
                        Text(
                            text = "${(settings.aimSensitivity * 100).toInt()}%",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Surge.Cyan,
                        )
                    }
                    Slider(
                        value = settings.aimSensitivity.coerceIn(0.4f, 1.8f),
                        onValueChange = { v ->
                            PlayerRepository.updateSettings { it.copy(aimSensitivity = v) }
                        },
                        valueRange = 0.4f..1.8f,
                        colors = SliderDefaults.colors(
                            thumbColor = Surge.Orange,
                            activeTrackColor = Surge.Orange,
                            inactiveTrackColor = Color(0xFF232B42),
                        ),
                    )
                }

                // Right column: Music Track & Language
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "MUSIC TRACK",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Surge.Cyan,
                    )
                    MusicTracks.all.forEach { track ->
                        val selected = settings.musicTrackId == track.id
                        val title = runCatching { stringResource(track.title) }.getOrDefault(track.id)
                        val mood = runCatching { stringResource(track.mood) }.getOrDefault("")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Color(0xFF1A2844) else Color(0xFF101628))
                                .border(
                                    1.dp,
                                    if (selected) Surge.Orange else Surge.Stroke,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    SoundManager.play(Sfx.UI)
                                    PlayerRepository.updateSettings { it.copy(musicTrackId = track.id) }
                                    if (settings.musicEnabled) SoundManager.playMusic(track.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = title,
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                )
                                if (mood.isNotBlank()) {
                                    Text(
                                        text = mood,
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = Surge.TextDim,
                                    )
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Surge.Gold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LANGUAGE",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Surge.Gold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(I18n.languages, key = { it.tag }) { lang ->
                            val selected = settings.language == lang.tag ||
                                (settings.language == "auto" && I18n.current.value.tag == lang.tag)
                            TabChip(lang.native, selected) {
                                PlayerRepository.updateSettings { it.copy(language = lang.tag) }
                                I18n.apply(lang.tag)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    val settingsCtx = androidx.compose.ui.platform.LocalContext.current
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(Surge.Orange, Surge.Gold)))
                            .clickable {
                                SoundManager.play(Sfx.UI)
                                PlayerRepository.markReviewCompleted()
                                ReviewHelper.launchInAppReview(CurrentActivity.get(), settingsCtx)
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tx("RATE 8 BALL SURGE ON GOOGLE PLAY ♥", "GOOGLE PLAY'DE DEĞERLENDİR ♥"),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = Color(0xFF120B04),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101628))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Surge.Text,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Surge.Orange,
                uncheckedThumbColor = Surge.TextDim,
                uncheckedTrackColor = Color(0xFF232B42),
            ),
        )
    }
}

// ---------------------------------------------------------------------------
// 6. LUCKY SURGE SCREEN (SPIN WHEEL + SCRATCH CARD)
// ---------------------------------------------------------------------------
private data class WheelWedge(
    val label: String,
    val coins: Long,
    val gems: Int,
    val color: Color,
)

private val WHEEL_WEDGES = listOf(
    WheelWedge("500", 500L, 0, Color(0xFF1E5BD8)),
    WheelWedge("5 GEMS", 0L, 5, Color(0xFF0EA5E9)),
    WheelWedge("1,000", 1_000L, 0, Color(0xFF23A84A)),
    WheelWedge("2,500", 2_500L, 0, Color(0xFFEA951E)),
    WheelWedge("15 GEMS", 0L, 15, Color(0xFF9333EA)),
    WheelWedge("5,000", 5_000L, 0, Color(0xFFFF7A1A)),
    WheelWedge("750", 750L, 0, Color(0xFFC0262E)),
    WheelWedge("10K!", 10_000L, 0, Color(0xFFD97706)),
)

private data class ScratchTilePrize(
    val id: String,
    val label: String,
    val coins: Long,
    val gems: Int,
    val isGem: Boolean,
)

private val SCRATCH_PRIZE_POOL = listOf(
    ScratchTilePrize("c1000", "1,000", 1_000L, 0, false),
    ScratchTilePrize("c2500", "2,500", 2_500L, 0, false),
    ScratchTilePrize("c5000", "5,000", 5_000L, 0, false),
    ScratchTilePrize("c10k", "10K!", 10_000L, 0, false),
    ScratchTilePrize("g5", "5 GEMS", 0L, 5, true),
    ScratchTilePrize("g15", "15 GEMS", 0L, 15, true),
)

private fun generateScratchBoard(): List<ScratchTilePrize> {
    val winner = SCRATCH_PRIZE_POOL[Random.nextInt(SCRATCH_PRIZE_POOL.size)]
    val decoys = SCRATCH_PRIZE_POOL.filter { it.id != winner.id }.shuffled().take(3)
    return (listOf(winner, winner, winner) + decoys).shuffled()
}

@Composable
fun WheelScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var lastRewardText by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf("wheel") }

    BackHandler(enabled = spinning) {}

    val today = System.currentTimeMillis() / 86_400_000L
    val hasFreeSpin = profile.lastSpinDay < today

    val textPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }

    fun triggerSpin(costGems: Int) {
        if (spinning) return
        if (costGems > 0) {
            if (profile.gems < costGems) {
                SoundManager.play(Sfx.FOUL)
                lastRewardText = "Not enough Gems!"
                return
            }
            PlayerRepository.addGems(-costGems)
        }
        spinning = true
        lastRewardText = null
        SoundManager.play(Sfx.WHEEL_TICK)

        val winnerIdx = Random.nextInt(WHEEL_WEDGES.size)
        val sweep = 360f / WHEEL_WEDGES.size
        // Pointer is at top (-90 deg). Wedge i center is at i*sweep + sweep/2.
        // We want (wedgeCenter + finalRot) % 360 == 270
        val wedgeCenter = winnerIdx * sweep + sweep / 2f
        val currentMod = ((rotation.value % 360f) + 360f) % 360f
        val desiredMod = ((270f - wedgeCenter) % 360f + 360f) % 360f
        val delta = ((desiredMod - currentMod) + 360f) % 360f
        val targetAngle = rotation.value + 360f * 5f + delta

        scope.launch {
            var lastWedgeTick = (rotation.value / 45f).toInt()
            rotation.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(
                    durationMillis = 3200,
                    easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1f),
                ),
            ) {
                val currentTick = (value / 45f).toInt()
                if (currentTick != lastWedgeTick) {
                    lastWedgeTick = currentTick
                    SoundManager.play(Sfx.WHEEL_TICK, 0.55f)
                }
            }
            val wedge = WHEEL_WEDGES[winnerIdx]
            PlayerRepository.spinWheelReward(wedge.coins, wedge.gems)
            SoundManager.play(Sfx.WHEEL_WIN)
            lastRewardText = if (wedge.gems > 0) {
                "YOU WON +${wedge.gems} GEMS!"
            } else {
                "YOU WON +${Catalog.formatChips(wedge.coins)} CHIPS!"
            }
            spinning = false
        }
    }

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "LUCKY SURGE",
                coins = profile.coins,
                gems = profile.gems,
                onBack = { if (!spinning) onBack() },
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sleek 2-tab pill header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Surge.Panel)
                        .border(1.dp, Surge.GoldTrim.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LuckySurgeTabPill(
                        label = "SPIN WHEEL",
                        selected = selectedTab == "wheel",
                        enabled = !spinning,
                        onClick = { selectedTab = "wheel" },
                    )
                    LuckySurgeTabPill(
                        label = "SCRATCH CARD",
                        selected = selectedTab == "scratch",
                        enabled = !spinning,
                        onClick = { selectedTab = "scratch" },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == "wheel") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    // Wheel Canvas
                    Box(
                        modifier = Modifier.size(236.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val radius = size.minDimension / 2f - 14f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val sweep = 360f / WHEEL_WEDGES.size

                            // Outer golden rim
                            drawCircle(
                                color = Surge.Gold,
                                radius = radius + 10f,
                                center = center,
                            )
                            drawCircle(
                                color = Color(0xFF0A0F1E),
                                radius = radius + 4f,
                                center = center,
                            )

                            rotate(degrees = rotation.value, pivot = center) {
                                WHEEL_WEDGES.forEachIndexed { i, wedge ->
                                    val startAngle = i * sweep
                                    drawArc(
                                        color = wedge.color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = Offset(center.x - radius, center.y - radius),
                                        size = Size(radius * 2f, radius * 2f),
                                    )
                                    drawArc(
                                        color = Color(0x66FFFFFF),
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = Offset(center.x - radius, center.y - radius),
                                        size = Size(radius * 2f, radius * 2f),
                                        style = Stroke(width = 2f),
                                    )

                                    val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                                    val tx = center.x + (radius * 0.62f * cos(midRad)).toFloat()
                                    val ty = center.y + (radius * 0.62f * sin(midRad)).toFloat() + 8f
                                    drawIntoCanvas { canvas ->
                                        canvas.nativeCanvas.drawText(wedge.label, tx, ty, textPaint)
                                    }
                                }
                            }

                            // Center hub
                            drawCircle(color = Surge.Gold, radius = 24f, center = center)
                            drawCircle(color = Color(0xFF121728), radius = 16f, center = center)

                            // Top pointer triangle
                            val pointer = Path().apply {
                                moveTo(center.x, center.y - radius + 14f)
                                lineTo(center.x - 14f, center.y - radius - 14f)
                                lineTo(center.x + 14f, center.y - radius - 14f)
                                close()
                            }
                            drawPath(pointer, color = Surge.Orange)
                        }
                    }

                    // Controls & Reward Display
                    Column(
                        modifier = Modifier
                            .width(280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Surge.Panel)
                            .border(1.dp, Surge.GoldTrim.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "SPIN TO WIN BIG!",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            color = Surge.Gold,
                        )
                        Text(
                            text = "Win up to 10,000 Chips or 15 Gems on every spin.",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Surge.TextDim,
                            textAlign = TextAlign.Center,
                        )

                        lastRewardText?.let { msg ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Surge.EmeraldDeep)
                                    .border(1.dp, Surge.Win, RoundedCornerShape(10.dp))
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = msg,
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    color = Surge.Gold,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (spinning) Brush.horizontalGradient(listOf(Color(0xFF2B3247), Color(0xFF2B3247)))
                                    else Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                                )
                                .clickable(enabled = !spinning) {
                                    triggerSpin(costGems = if (hasFreeSpin) 0 else 5)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when {
                                    spinning -> "SPINNING..."
                                    hasFreeSpin -> "FREE DAILY SPIN"
                                    else -> "SPIN AGAIN • 5 GEMS"
                                },
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = if (spinning) Surge.TextDim else Color(0xFF1A0B00),
                            )
                        }
                    }
                }
            } else {
                LuckyScratchCardPanel(
                    gems = profile.gems,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LuckySurgeTabPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                },
            )
            .clickable(enabled = enabled) {
                SoundManager.play(Sfx.UI)
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            letterSpacing = 0.8.sp,
            color = if (selected) Color(0xFF1A0B00) else Surge.TextDim,
        )
    }
}

@Composable
private fun LuckyScratchCardPanel(
    gems: Int,
    modifier: Modifier = Modifier,
) {
    val profile by PlayerRepository.profile.collectAsState()
    val canScratchFree = remember(profile) { PlayerRepository.canScratchToday() }

    var board by remember { mutableStateOf(generateScratchBoard()) }
    var scratched by remember { mutableStateOf(emptySet<Int>()) }
    var activeCardReady by remember { mutableStateOf(canScratchFree) }
    var isPaidExtraCard by remember { mutableStateOf(false) }
    var cardCompleted by remember { mutableStateOf(false) }
    var matchedPrizeId by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    fun unlockPaidCard() {
        if (gems < 10) {
            SoundManager.play(Sfx.FOUL)
            statusBanner = "Not enough Gems! Need 10 Gems."
            return
        }
        PlayerRepository.addGems(-10)
        SoundManager.play(Sfx.PURCHASE)
        board = generateScratchBoard()
        scratched = emptySet()
        activeCardReady = true
        isPaidExtraCard = true
        cardCompleted = false
        matchedPrizeId = null
        statusBanner = null
    }

    fun onTileTap(index: Int) {
        if (!activeCardReady) {
            SoundManager.play(Sfx.UI)
            statusBanner = "Daily free card used! Tap EXTRA CARD (10 Gems) to play."
            return
        }
        if (cardCompleted || index in scratched) return

        SoundManager.play(Sfx.SCRATCH_CARD)
        val nextScratched = scratched + index
        scratched = nextScratched

        // Check for 3 matching revealed prizes or all 6 scratched
        val revealedCounts = nextScratched
            .map { board[it] }
            .groupingBy { it.id }
            .eachCount()
        val matchEntry = revealedCounts.entries.firstOrNull { it.value >= 3 }
        val allRevealed = nextScratched.size >= board.size

        if (matchEntry != null || allRevealed) {
            val wonPrize = if (matchEntry != null) {
                board.first { it.id == matchEntry.key }
            } else {
                board.maxBy { it.coins + it.gems * 500L }
            }
            cardCompleted = true
            matchedPrizeId = wonPrize.id
            val claimed = PlayerRepository.claimScratchReward(wonPrize.coins, wonPrize.gems)
            if (!claimed && isPaidExtraCard) {
                if (wonPrize.coins > 0L) PlayerRepository.addCoins(wonPrize.coins)
                if (wonPrize.gems > 0) PlayerRepository.addGems(wonPrize.gems)
            }
            SoundManager.play(Sfx.COIN_BURST)
            statusBanner = if (wonPrize.isGem) {
                "🎉 GRAND PRIZE: +${wonPrize.gems} GEMS!"
            } else {
                "🎉 GRAND PRIZE: +${Catalog.formatChips(wonPrize.coins)} CHIPS!"
            }
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        // 3x2 Golden Foil Scratch Grid
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1D1A12), Color(0xFF111629))),
                )
                .border(1.5.dp, Surge.GoldTrim.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (row in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val prize = board[idx]
                        val isScratched = idx in scratched
                        val isWinnerTile = cardCompleted && matchedPrizeId == prize.id
                        ScratchFoilTile(
                            prize = prize,
                            isScratched = isScratched,
                            isWinnerTile = isWinnerTile,
                            locked = !activeCardReady,
                            onClick = { onTileTap(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp),
                        )
                    }
                }
            }
        }

        // Right Control & Reward Banner Card
        Column(
            modifier = Modifier
                .width(268.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Surge.Panel)
                .border(1.dp, Surge.GoldTrim.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "GOLDEN SCRATCH",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                color = Surge.Gold,
            )
            Text(
                text = "Scratch the 6 golden foil tiles! Match 3 prizes to win up to 10K Chips or 15 Gems.",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = Surge.TextDim,
                textAlign = TextAlign.Center,
            )

            statusBanner?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (cardCompleted) Surge.EmeraldDeep else Color(0xFF2C1B18))
                        .border(
                            1.dp,
                            if (cardCompleted) Surge.Win else Surge.Orange,
                            RoundedCornerShape(10.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = msg,
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = if (cardCompleted) Surge.Gold else Color.White,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (activeCardReady && !cardCompleted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF14213A))
                        .border(1.dp, Surge.Cyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "SCRATCHED ${scratched.size} / 6 — TAP TILES!",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Surge.Cyan,
                    )
                }
            } else if (canScratchFree && !cardCompleted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald)),
                        )
                        .clickable {
                            SoundManager.play(Sfx.UI)
                            board = generateScratchBoard()
                            scratched = emptySet()
                            activeCardReady = true
                            isPaidExtraCard = false
                            cardCompleted = false
                            matchedPrizeId = null
                            statusBanner = null
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "PLAY FREE DAILY CARD",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Color.White,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold)),
                        )
                        .clickable { unlockPaidCard() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "EXTRA CARD • 10 GEMS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Color(0xFF1A0B00),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScratchFoilTile(
    prize: ScratchTilePrize,
    isScratched: Boolean,
    isWinnerTile: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isWinnerTile -> Brush.verticalGradient(listOf(Color(0xFF3E2D07), Color(0xFF1E1706)))
                    isScratched -> Brush.verticalGradient(listOf(Color(0xFF152038), Color(0xFF0E1526)))
                    locked -> Brush.linearGradient(listOf(Color(0xFF4A3D22), Color(0xFF2B2416)))
                    else -> Brush.linearGradient(
                        listOf(Color(0xFFFFD86F), Color(0xFFE09F24), Color(0xFFB77211), Color(0xFFF6C445)),
                    )
                },
            )
            .border(
                width = if (isWinnerTile) 2.dp else 1.2.dp,
                color = when {
                    isWinnerTile -> Surge.Gold
                    isScratched -> Surge.Stroke
                    locked -> Surge.GoldTrim.copy(alpha = 0.4f)
                    else -> Color(0xFFFFF1B8)
                },
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isScratched) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(if (prize.isGem) R.drawable.icon_gem else R.drawable.icon_coin),
                    contentDescription = prize.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = prize.label,
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = if (prize.isGem) Surge.Cyan else Surge.Gold,
                    maxLines = 1,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.shop_daily_chest),
                    contentDescription = "Scratch Tile",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = if (locked) "LOCKED" else "SCRATCH",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    color = if (locked) Surge.TextDim else Color(0xFF2E1700),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 7. REWARDS SCREEN (DAILY CALENDAR + MISSIONS)
// ---------------------------------------------------------------------------
private val DAILY_REWARDS = listOf(
    1 to (500L to 0),
    2 to (1_000L to 0),
    3 to (1_500L to 5),
    4 to (2_500L to 0),
    5 to (4_000L to 10),
    6 to (6_000L to 15),
    7 to (15_000L to 30),
)

@Composable
fun RewardsScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    val canClaimToday = remember(profile.lastDailyClaimDay) {
        PlayerRepository.canClaimDailyToday()
    }
    val currentDayIndex = (profile.dailyClaimDay % 7) + 1

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "DAILY REWARDS & MISSIONS",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 7-Day Login Track
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surge.Panel)
                    .border(1.dp, Surge.GoldTrim.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DAILY_REWARDS.forEach { (day, reward) ->
                    val (coins, gems) = reward
                    val isClaimed = day <= profile.dailyClaimDay
                    val isToday = day == currentDayIndex && canClaimToday
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isToday -> Color(0xFF2B210E)
                                    isClaimed -> Color(0xFF10241A)
                                    else -> Color(0xFF101628)
                                }
                            )
                            .border(
                                width = if (isToday) 2.dp else 1.dp,
                                color = when {
                                    isToday -> Surge.Gold
                                    isClaimed -> Surge.Win
                                    else -> Surge.Stroke
                                },
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable(enabled = isToday) {
                                if (PlayerRepository.claimDailyReward(coins, gems)) {
                                    SoundManager.play(Sfx.COIN_BURST)
                                }
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "DAY $day",
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = if (isToday) Surge.Gold else Surge.TextDim,
                        )
                        Text(
                            text = Catalog.formatChips(coins),
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = Color.White,
                        )
                        if (gems > 0) {
                            Text(
                                text = "+$gems G",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Surge.Cyan,
                            )
                        }
                        Text(
                            text = when {
                                isClaimed -> "DONE"
                                isToday -> "CLAIM"
                                else -> "LOCKED"
                            },
                            fontFamily = SairaCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            color = when {
                                isClaimed -> Surge.Win
                                isToday -> Surge.Orange
                                else -> Surge.TextDim
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Daily Missions
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(Catalog.dailyMissions, key = { it.id }) { mission ->
                    val progress = (profile.missionProgress[mission.id] ?: 0).coerceAtMost(mission.target)
                    val claimed = mission.id in profile.claimedMissions
                    val ready = !claimed && progress >= mission.target
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surge.Panel)
                            .border(
                                1.dp,
                                if (ready) Surge.Gold else Surge.Stroke,
                                RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mission.title,
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(180.dp)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFF1D2438))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth((progress.toFloat() / mission.target.coerceAtLeast(1)).coerceIn(0f, 1f))
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (ready) Surge.Win else Surge.Cyan)
                                    )
                                }
                                Text(
                                    text = "$progress / ${mission.target}",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Surge.TextDim,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+${Catalog.formatChips(mission.rewardCoins)} Chips",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = Surge.Gold,
                                )
                                Text(
                                    text = "+${mission.rewardXp} XP",
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Surge.Cyan,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            claimed -> Color(0xFF1F2B24)
                                            ready -> Surge.Emerald
                                            else -> Color(0xFF232B40)
                                        }
                                    )
                                    .clickable(enabled = ready) {
                                        if (PlayerRepository.claimMission(mission)) {
                                            SoundManager.play(Sfx.COIN_BURST)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = when {
                                        claimed -> "CLAIMED"
                                        ready -> "CLAIM"
                                        else -> "IN PROGRESS"
                                    },
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = if (claimed) Surge.Win else Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 8. SOCIAL HUB SCREEN (RANKED / TOURNAMENTS / PASS / CLUBS)
// ---------------------------------------------------------------------------
@Composable
fun SocialHubScreen(
    initialTab: String,
    onBack: () -> Unit,
    onPlaySalon: (String) -> Unit,
) {
    val profile by PlayerRepository.profile.collectAsState()
    var tab by remember(initialTab) {
        mutableStateOf(
            if (initialTab in listOf("ranked", "tournaments", "pass", "clubs")) initialTab else "ranked"
        )
    }

    HubBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            ScreenTopBar(
                title = "SOCIAL & COMPETITIVE",
                coins = profile.coins,
                gems = profile.gems,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TabChip("RANKED", tab == "ranked") { tab = "ranked" }
                TabChip("TOURNAMENTS", tab == "tournaments") { tab = "tournaments" }
                TabChip("SURGE PASS", tab == "pass") { tab = "pass" }
                TabChip("CLUBS", tab == "clubs") { tab = "clubs" }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (tab) {
                "ranked" -> {
                    val leaderboard = remember(profile.name, profile.trophies) {
                        listOf(
                            Triple("ApexShark", 2940, "Legend"),
                            Triple("IstanbulPro", 2610, "Grandmaster"),
                            Triple("NeonAce", 2320, "Master"),
                            Triple("VelvetCue", 1980, "Diamond"),
                            Triple(profile.name, profile.trophies, Catalog.rankLabel(profile.trophies)),
                            Triple("BankShot99", 1140, "Silver"),
                        ).sortedByDescending { it.second }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Surge.Panel)
                                .border(1.dp, Surge.GoldTrim, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.rank_emblem),
                                contentDescription = "Division",
                                modifier = Modifier.size(72.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = Catalog.rankLabel(profile.trophies).uppercase(),
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp,
                                color = Surge.Gold,
                            )
                            Text(
                                text = "${profile.trophies} TROPHIES",
                                fontFamily = SairaCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Surge.Cyan,
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(leaderboard.withIndex().toList(), key = { "${it.index}_${it.value.first}" }) { (idx, entry) ->
                                val isPlayer = entry.first == profile.name && entry.second == profile.trophies
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isPlayer) Color(0xFF1A2A4A) else Surge.Panel)
                                        .border(
                                            1.dp,
                                            if (isPlayer) Surge.Gold else Surge.Stroke,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 18.sp,
                                            color = if (idx < 3) Surge.Gold else Surge.TextDim,
                                            modifier = Modifier.width(34.dp),
                                        )
                                        Text(
                                            text = entry.first,
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = Color.White,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = entry.third.uppercase(),
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Surge.Cyan,
                                        )
                                        Text(
                                            text = "${entry.second}",
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = Surge.Gold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "tournaments" -> {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(Catalog.tournaments, key = { it.id }) { t ->
                            val salonId = when (t.id) {
                                "bar" -> "klasik"
                                "saray" -> "kraliyet"
                                "neon" -> "neon"
                                "buz" -> "buz"
                                else -> "klasik"
                            }
                            Column(
                                modifier = Modifier
                                    .width(220.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Surge.Panel)
                                    .border(1.dp, Surge.GoldTrim.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                            ) {
                                Image(
                                    painter = painterResource(t.cardRes),
                                    contentDescription = t.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                )
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = t.name,
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${t.players} Players • Prize ${Catalog.formatChips(t.prizeCoins)}",
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Surge.Gold,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val canEnter = profile.coins >= t.entryCoins
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (canEnter) {
                                                    Brush.horizontalGradient(listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold))
                                                } else {
                                                    Brush.horizontalGradient(listOf(Color(0xFF2B3247), Color(0xFF2B3247)))
                                                },
                                            )
                                            .clickable {
                                                if (canEnter) {
                                                    SoundManager.play(Sfx.ENTER_CARD)
                                                    onPlaySalon(salonId)
                                                } else {
                                                    SoundManager.play(Sfx.FOUL)
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (canEnter) "ENTER • ${Catalog.formatChips(t.entryCoins)}" else "LOW COINS",
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = if (canEnter) Color(0xFF1A0B00) else Surge.Loss,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "pass" -> {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(Catalog.passTiers, key = { it.level }) { tier ->
                            val unlocked = profile.level >= tier.level
                            val claimed = tier.level in profile.claimedPassTiers
                            val canClaim = unlocked && !claimed
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Surge.Panel)
                                    .border(
                                        1.dp,
                                        if (unlocked) Surge.Gold else Surge.Stroke,
                                        RoundedCornerShape(16.dp),
                                    )
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (unlocked) Surge.Orange else Color(0xFF232B40))
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "TIER ${tier.level}",
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "FREE",
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Surge.TextDim,
                                    )
                                    Text(
                                        text = tier.freeLabel,
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Surge.Gold,
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "PRO PASS",
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Surge.Pink,
                                    )
                                    Text(
                                        text = tier.proLabel,
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Surge.Cyan,
                                    )
                                }

                                when {
                                    canClaim -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    Brush.horizontalGradient(listOf(Surge.EmeraldDeep, Surge.Emerald)),
                                                )
                                                .border(1.dp, Surge.Win, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    if (PlayerRepository.claimPassTier(tier)) {
                                                        SoundManager.play(Sfx.COIN_BURST)
                                                    }
                                                }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "CLAIM",
                                                fontFamily = SairaCondensed,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    claimed -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF1F2B24))
                                                .padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "CLAIMED",
                                                fontFamily = SairaCondensed,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 11.sp,
                                                color = Surge.Win,
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = "LV ${tier.level}",
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = Surge.TextDim,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(Catalog.clubs, key = { it.id }) { club ->
                            val isMember = profile.clubId == club.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Surge.Panel)
                                    .border(
                                        1.dp,
                                        if (isMember) Surge.Gold else Surge.Stroke,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.icon_club),
                                        contentDescription = club.name,
                                        modifier = Modifier.size(38.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "[${club.tag}] ${club.name}",
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 17.sp,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "${club.members}/50 Members • ${club.trophies} Trophies • Min ${club.minRank}",
                                            fontFamily = SairaCondensed,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = Surge.TextDim,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isMember) Surge.Crimson else Surge.Emerald)
                                        .clickable {
                                            SoundManager.play(Sfx.UI)
                                            PlayerRepository.update {
                                                it.copy(clubId = if (isMember) null else club.id)
                                            }
                                        }
                                        .padding(horizontal = 18.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = if (isMember) "LEAVE" else "JOIN",
                                        fontFamily = SairaCondensed,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
