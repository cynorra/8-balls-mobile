package com.rork.ballsurge.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.rork.ballsurge.i18n.UiText
import java.io.File
import java.io.FileOutputStream

object ShareHelper {
    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.cynorra.eightball"

    fun copyToClipboard(context: Context, label: String, text: String, toastMsg: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
        }
    }

    fun buildInviteText(referralCode: String): String {
        return if (UiText.isTurkish()) {
            "🎱 8 Ball Bilardo: Pro Pool'da benimle bilardo oyna!\n" +
                "Davet kodumu gir, anında 3.000 Coin + 20 Elmas kazan: $referralCode\n" +
                "İndir: $PLAY_STORE_URL"
        } else {
            "🎱 Challenge me in 8 Ball Pool: Pro Billiards!\n" +
                "Use my invite code for 3,000 FREE Coins + 20 Gems: $referralCode\n" +
                "Download: $PLAY_STORE_URL"
        }
    }

    fun buildRoomChallengeText(roomCode: String, referralCode: String): String {
        return if (UiText.isTurkish()) {
            "🔥 8 Ball Bilardo 1v1 Meydan Okuma!\n" +
                "Oda Kodu: $roomCode | Davet Kodum: $referralCode\n" +
                "Hemen katıl: $PLAY_STORE_URL"
        } else {
            "🔥 8 Ball Pool: Pro Billiards 1v1 Challenge!\n" +
                "Room Code: $roomCode | Invite Code: $referralCode\n" +
                "Join now: $PLAY_STORE_URL"
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Share 8 Ball Surge") {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun shareToWhatsAppOrChooser(context: Context, text: String) {
        val launched = runCatching {
            val wa = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(wa)
            true
        }.getOrDefault(false)
        if (!launched) {
            shareText(context, text)
        }
    }

    fun shareVictoryCard(
        context: Context,
        playerName: String,
        salonName: String,
        prizeCoins: Long,
        ballsPotted: Int,
        winStreak: Int,
        rankLabel: String,
        referralCode: String,
    ) {
        val bitmap = renderShareCardBitmap(
            badge = if (UiText.isTurkish()) "ZAFER!" else "VICTORY!",
            accentColor = Color.parseColor("#FF7A1A"),
            headline = playerName.uppercase(),
            subtitle = "$salonName • $rankLabel",
            stat1Label = if (UiText.isTurkish()) "ÖDÜL" else "PRIZE WON",
            stat1Value = "+${Catalog.formatChips(prizeCoins)}",
            stat2Label = if (UiText.isTurkish()) "TOPLAR" else "POTTED",
            stat2Value = "$ballsPotted",
            stat3Label = if (UiText.isTurkish()) "SERİ" else "STREAK",
            stat3Value = "${winStreak.coerceAtLeast(1)}x",
            referralCode = referralCode,
        )
        val caption = if (UiText.isTurkish()) {
            "🏆 $salonName masasında +${Catalog.formatChips(prizeCoins)} Coin kazandım! ($ballsPotted top, ${winStreak.coerceAtLeast(1)}x seri)\n" +
                "Davet kodum: $referralCode — $PLAY_STORE_URL"
        } else {
            "🏆 Just won +${Catalog.formatChips(prizeCoins)} Coins at $salonName! ($ballsPotted potted, ${winStreak.coerceAtLeast(1)}x streak)\n" +
                "Use code $referralCode — $PLAY_STORE_URL"
        }
        shareBitmap(context, bitmap, "victory_card.png", caption)
    }

    fun shareProfileCard(context: Context, profile: PlayerProfile) {
        val total = (profile.wins + profile.losses).coerceAtLeast(1)
        val winRate = (profile.wins * 100) / total
        val rank = Catalog.rankLabel(profile.trophies)
        val bitmap = renderShareCardBitmap(
            badge = "8 BALL PRO BILLIARDS • LV.${profile.level}",
            accentColor = Color.parseColor("#22D3EE"),
            headline = profile.name.uppercase(),
            subtitle = "$rank • ${profile.trophies} TROPHIES",
            stat1Label = if (UiText.isTurkish()) "GALİBİYET" else "WINS",
            stat1Value = "${profile.wins}",
            stat2Label = if (UiText.isTurkish()) "KAZANMA %" else "WIN RATE",
            stat2Value = "$winRate%",
            stat3Label = if (UiText.isTurkish()) "EN İYİ SERİ" else "BEST STREAK",
            stat3Value = "${profile.bestStreak}x",
            referralCode = profile.referralCode,
        )
        val caption = buildInviteText(profile.referralCode)
        shareBitmap(context, bitmap, "profile_card.png", caption)
    }

    private fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, caption: String) {
        runCatching {
            val dir = File(context.cacheDir, "shares").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Share 8 Ball Surge").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            shareText(context, caption)
        }
    }

    private fun renderShareCardBitmap(
        badge: String,
        accentColor: Int,
        headline: String,
        subtitle: String,
        stat1Label: String,
        stat1Value: String,
        stat2Label: String,
        stat2Value: String,
        stat3Label: String,
        stat3Value: String,
        referralCode: String,
    ): Bitmap {
        val w = 1080
        val h = 608
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // Rich dark pool-hall gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.parseColor("#081022"),
                    Color.parseColor("#0D2C26"),
                    Color.parseColor("#0B0F1A"),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Outer golden card border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#FFC83D")
        }
        c.drawRoundRect(RectF(24f, 24f, w - 24f, h - 24f), 32f, 32f, borderPaint)

        // Decorative 8-ball emblem on right
        val ballCx = w - 185f
        val ballCy = 180f
        val ballR = 92f
        c.drawCircle(ballCx, ballCy, ballR + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 55
        })
        c.drawCircle(ballCx, ballCy, ballR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111319")
        })
        c.drawCircle(ballCx, ballCy, ballR * 0.48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        })
        val eightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("8", ballCx, ballCy + 22f, eightPaint)

        // Top badge pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        c.drawRoundRect(RectF(64f, 64f, 390f, 122f), 29f, 29f, pillPaint)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(badge, 90f, 104f, pillText)

        // Headline & subtitle
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(headline.take(18), 64f, 210f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFC83D")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(subtitle, 64f, 258f, subPaint)

        // 3 Stat boxes
        val stats = listOf(
            stat1Label to stat1Value,
            stat2Label to stat2Value,
            stat3Label to stat3Value,
        )
        val boxW = 296f
        val boxGap = 32f
        val boxTop = 306f
        val boxBottom = 452f
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CC141B2D")
        }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.parseColor("#55FFFFFF")
        }
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val statLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9A9FB8")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        stats.forEachIndexed { idx, (lbl, value) ->
            val left = 64f + idx * (boxW + boxGap)
            val rect = RectF(left, boxTop, left + boxW, boxBottom)
            c.drawRoundRect(rect, 22f, 22f, boxBg)
            c.drawRoundRect(rect, 22f, 22f, boxStroke)
            c.drawText(value, rect.centerX(), boxTop + 74f, statValPaint)
            c.drawText(lbl, rect.centerX(), boxTop + 118f, statLblPaint)
        }

        // Bottom viral referral banner
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("8 BALL POOL: PRO BILLIARDS  •  CODE: $referralCode", 64f, 536f, footerPaint)

        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9A9FB8")
            textSize = 24f
            textAlign = Paint.Align.RIGHT
        }
        c.drawText("+3,000 FREE COINS", w - 64f, 536f, ctaPaint)

        return bmp
    }
}
