package com.rork.ballsurge.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.ballsurge.R
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.data.ShareHelper
import com.rork.ballsurge.i18n.tx
import com.rork.ballsurge.ui.theme.Surge
import kotlin.random.Random

@Composable
fun InviteShareScreen(onBack: () -> Unit) {
    val profile by PlayerRepository.profile.collectAsState()
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var shareBonusToast by remember { mutableStateOf<String?>(null) }
    var roomCode by remember { mutableStateOf("ROOM-${Random.nextInt(100000, 999999)}") }
    val shareBonusReady = remember(profile.lastShareRewardDay) { PlayerRepository.canClaimDailyShareBonus() }

    val onShared: () -> Unit = {
        val granted = PlayerRepository.recordSocialShare()
        if (granted) {
            SoundManager.play(Sfx.COIN_BURST)
            shareBonusToast = "+1,500 Coins Daily Share Bonus!"
        } else {
            SoundManager.play(Sfx.UI)
        }
    }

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
                        listOf(Color(0xD9070B16), Color(0xCC0C1224), Color(0xEB060912)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            ScreenTopBar(
                title = tx("INVITE & EARN", "DAVET ET & KAZAN"),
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
                // LEFT COLUMN: Referral Code, Social Share Buttons, Challenge Room
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Golden Referral Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xEE18213A), Color(0xEE0F172A)),
                                ),
                            )
                            .border(1.5.dp, Surge.Gold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = tx("YOUR INVITE CODE", "SENİN DAVET KODUN"),
                                    color = Surge.Gold,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                )
                                Text(
                                    text = tx(
                                        "Friends get +3,000 Coins & +20 Gems!",
                                        "Arkadaşın +3.000 Coin & +20 Elmas kazanır!",
                                    ),
                                    color = Surge.TextDim,
                                    fontSize = 12.sp,
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.icon_gift),
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                            )
                        }

                        // Code Box + Copy
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A0F1E))
                                .border(1.dp, Surge.Cyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = profile.referralCode,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Surge.Cyan)
                                    .clickable {
                                        SoundManager.play(Sfx.UI)
                                        ShareHelper.copyToClipboard(
                                            context,
                                            "Invite Code",
                                            profile.referralCode,
                                            "Copied ${profile.referralCode}!",
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = Color(0xFF06101C),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = tx("COPY", "KOPYALA"),
                                        color = Color(0xFF06101C),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        }

                        // Social Share Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    ShareHelper.shareToWhatsAppOrChooser(
                                        context,
                                        ShareHelper.buildInviteText(profile.referralCode),
                                    )
                                    onShared()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(40.dp),
                            ) {
                                Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("WHATSAPP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                            Button(
                                onClick = {
                                    ShareHelper.shareText(
                                        context,
                                        ShareHelper.buildInviteText(profile.referralCode),
                                    )
                                    onShared()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Surge.Orange),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(40.dp),
                            ) {
                                Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(tx("SHARE", "PAYLAŞ"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        // Share PNG Profile Flex Card (Instagram / Stories / X)
                        Button(
                            onClick = {
                                ShareHelper.shareProfileCard(context, profile)
                                onShared()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Surge.Royal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                        ) {
                            Icon(Icons.Default.Image, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tx(
                                    "SHARE VIRAL STATS CARD (INSTAGRAM / X)",
                                    "VİRAL İSTATİSTİK KARTI PAYLAŞ (INSTAGRAM / X)",
                                ),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }

                        // Daily Share Bonus status
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (shareBonusReady) Surge.Emerald.copy(alpha = 0.22f)
                                    else Color(0x33FFFFFF),
                                )
                                .border(
                                    1.dp,
                                    if (shareBonusReady) Surge.Emerald else Surge.Stroke,
                                    RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = shareBonusToast ?: if (shareBonusReady) {
                                    tx(
                                        "🎁 Daily Share Bonus: +1,500 Coins READY!",
                                        "🎁 Günlük Paylaşım Ödülü: +1.500 Coin HAZIR!",
                                    )
                                } else {
                                    tx(
                                        "✓ Daily Share Bonus Claimed (${profile.totalShares} total shares)",
                                        "✓ Günlük Paylaşım Ödülü Alındı (${profile.totalShares} paylaşım)",
                                    )
                                },
                                color = if (shareBonusReady) Surge.Win else Surge.TextDim,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Private 1v1 Room Challenge Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surge.Panel)
                            .border(1.dp, Surge.Stroke, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = tx("1v1 CHALLENGE ROOM", "1v1 MEYDAN OKUMA ODASI"),
                                    color = Surge.Cyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Text(
                                    text = roomCode,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        SoundManager.play(Sfx.UI)
                                        roomCode = "ROOM-${Random.nextInt(100000, 999999)}"
                                    },
                                ) {
                                    Icon(Icons.Default.Refresh, null, tint = Surge.TextDim)
                                }
                                Button(
                                    onClick = {
                                        ShareHelper.shareToWhatsAppOrChooser(
                                            context,
                                            ShareHelper.buildRoomChallengeText(roomCode, profile.referralCode),
                                        )
                                        onShared()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Surge.Orange),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = tx("CHALLENGE", "MEYDAN OKU"),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        }
                    }
                }

                // RIGHT COLUMN: Invite Milestones + Redeem Friend's Code
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Milestones Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Surge.Panel)
                            .border(1.dp, Surge.Stroke, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tx("INVITE REWARD TRACK", "DAVET ÖDÜL YOLU"),
                                color = Surge.Gold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "${profile.invitedCount} / 10",
                                color = Surge.Cyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (profile.invitedCount / 10f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Surge.Gold,
                            trackColor = Color(0x33FFFFFF),
                        )

                        PlayerRepository.inviteMilestones.forEach { m ->
                            val claimed = m.count in profile.claimedInviteMilestones
                            val unlocked = profile.invitedCount >= m.count
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xCC11182C))
                                    .border(
                                        1.dp,
                                        if (unlocked && !claimed) Surge.Gold else Surge.Stroke,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx(m.titleEn, m.titleTr),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "+${Catalog.formatChips(m.rewardCoins)} Coins  •  +${m.rewardGems} Gems",
                                        color = Surge.Gold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                claimed -> Color(0x33FFFFFF)
                                                unlocked -> Surge.Emerald
                                                else -> Color(0x22FFFFFF)
                                            },
                                        )
                                        .clickable(enabled = unlocked && !claimed) {
                                            if (PlayerRepository.claimInviteMilestone(m)) {
                                                SoundManager.play(Sfx.COIN_BURST)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = when {
                                            claimed -> tx("CLAIMED", "ALINDI")
                                            unlocked -> tx("CLAIM", "AL")
                                            else -> "${profile.invitedCount}/${m.count}"
                                        },
                                        color = if (unlocked && !claimed) Color.White else Surge.TextDim,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        }
                    }

                    // Redeem Friend's Code Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surge.Panel)
                            .border(1.dp, Surge.Stroke, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = tx("HAVE A FRIEND'S CODE?", "ARKADAŞININ KODU VAR MI?"),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it.uppercase().take(12) },
                                singleLine = true,
                                placeholder = { Text("SURGE-1234", color = Surge.TextDim, fontSize = 13.sp) },
                                enabled = profile.redeemedReferralCode == null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Surge.Cyan,
                                    unfocusedBorderColor = Surge.Stroke,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    val res = PlayerRepository.redeemReferralCode(codeInput)
                                    feedback = res
                                    if (res.first) {
                                        SoundManager.play(Sfx.COIN_BURST)
                                        codeInput = ""
                                    } else {
                                        SoundManager.play(Sfx.FOUL)
                                    }
                                },
                                enabled = profile.redeemedReferralCode == null && codeInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Surge.Emerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(50.dp),
                            ) {
                                Text(
                                    text = if (profile.redeemedReferralCode != null) {
                                        tx("DONE", "ALINDI")
                                    } else {
                                        tx("REDEEM", "KULLAN")
                                    },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        feedback?.let { (ok, msg) ->
                            Text(
                                text = msg,
                                color = if (ok) Surge.Win else Surge.Loss,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
