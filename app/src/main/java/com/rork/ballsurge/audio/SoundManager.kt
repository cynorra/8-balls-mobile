package com.rork.ballsurge.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.rork.ballsurge.R

data class MusicTrack(
    val id: String,
    @StringRes val title: Int,
    @StringRes val mood: Int,
    @RawRes val res: Int,
)

object MusicTracks {
    val all: List<MusicTrack> = listOf(
        MusicTrack("lounge", R.string.track_lounge, R.string.track_lounge_mood, R.raw.music_lounge),
        MusicTrack("midnight_jazz", R.string.track_jazz, R.string.track_jazz_mood, R.raw.music_midnight_jazz),
        MusicTrack("neon_groove", R.string.track_neon, R.string.track_neon_mood, R.raw.music_neon_groove),
        MusicTrack("golden_hour", R.string.track_golden, R.string.track_golden_mood, R.raw.music_golden_hour),
    )

    fun get(id: String): MusicTrack = all.firstOrNull { it.id == id } ?: all.first()
}

enum class Sfx(@RawRes val resId: Int) {
    CUE(R.raw.sfx_cue),
    CLACK(R.raw.sfx_clack),
    POCKET(R.raw.sfx_pocket),
    CUSHION(R.raw.sfx_cushion),
    BREAK(R.raw.sfx_break),
    VICTORY(R.raw.sfx_victory),
    CHEST(R.raw.sfx_chest),
    UI(R.raw.sfx_ui_tap),
    DEFEAT(R.raw.sfx_defeat),
    START(R.raw.sfx_match_start),
    CHIPS(R.raw.sfx_chips_pool),
    WHEEL_TICK(R.raw.sfx_wheel_tick),
    WHEEL_WIN(R.raw.sfx_wheel_win),
    ENTER(R.raw.sfx_enter_whoosh),
    ENTER_CARD(R.raw.sfx_enter_card),
    EXIT(R.raw.sfx_exit_whoosh),
    VS(R.raw.sfx_vs_slam),
    SEARCH(R.raw.sfx_search_roll),
    CUE_POWER(R.raw.sfx_cue_power),
    APPLAUSE(R.raw.sfx_applause),
    CROWD_OOH(R.raw.sfx_crowd_ooh),
    SCRATCH(R.raw.sfx_scratch),
    BALL_RETURN(R.raw.sfx_ball_return),
    CLACK_SOFT(R.raw.sfx_clack_soft),
    CLACK_HARD(R.raw.sfx_clack_hard),
    RAIL_THUD(R.raw.sfx_rail_thud),
    POCKET_RATTLE(R.raw.sfx_pocket_rattle),
    BALL_ROLL(R.raw.sfx_ball_roll),
    CHALK(R.raw.sfx_chalk),
    CUE_MISS(R.raw.sfx_cue_miss),
    FOUL(R.raw.sfx_foul),
    TURN_YOURS(R.raw.sfx_turn_yours),
    TIMER_TICK(R.raw.sfx_timer_tick),
    LEVEL_UP(R.raw.sfx_level_up),
    COIN_BURST(R.raw.sfx_coin_burst),
    GEM(R.raw.sfx_gem),
    SCRATCH_CARD(R.raw.sfx_scratch_card),
    CASE_OPEN(R.raw.sfx_case_open),
    RARE_REVEAL(R.raw.sfx_rare_reveal),
    PURCHASE(R.raw.sfx_purchase),
}

enum class Voice(@RawRes val resId: Int) {
    COMBO(R.raw.vo_combo),
    HATTRICK(R.raw.vo_hattrick),
    SURGE(R.raw.vo_surge),
    UNSTOPPABLE(R.raw.vo_unstoppable),
    PERFECT_BREAK(R.raw.vo_perfect_break),
}

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object SoundManager {
    private var appContext: Context? = null
    private var pool: SoundPool? = null
    private val sfxIds = ConcurrentHashMap<Sfx, Int>()
    private val voiceIds = ConcurrentHashMap<Voice, Int>()
    private val loadExecutor = Executors.newSingleThreadExecutor()
    private var musicPlayer: MediaPlayer? = null
    private var currentTrackId: String? = null

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.35f

    fun init(context: Context) {
        if (pool != null) return
        val app = context.applicationContext
        appContext = app
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()
        pool = sp
        // Load all 45 raw SFX/voice assets off the main thread to eliminate startup stall
        loadExecutor.execute {
            // Prioritize UI & core gameplay SFX first
            val priority = listOf(Sfx.UI, Sfx.CUE, Sfx.CLACK, Sfx.CUSHION, Sfx.POCKET, Sfx.BREAK, Sfx.CUE_POWER)
            priority.forEach { sfx ->
                runCatching { sfxIds[sfx] = sp.load(app, sfx.resId, 1) }
            }
            Sfx.entries.forEach { sfx ->
                if (!sfxIds.containsKey(sfx)) {
                    runCatching { sfxIds[sfx] = sp.load(app, sfx.resId, 1) }
                }
            }
            Voice.entries.forEach { vo ->
                runCatching { voiceIds[vo] = sp.load(app, vo.resId, 1) }
            }
        }
    }

    fun play(sfx: Sfx, volume: Float = 1f, rate: Float = 1f) {
        if (!sfxEnabled) return
        val id = sfxIds[sfx] ?: return
        val v = (volume * sfxVolume).coerceIn(0f, 1f)
        runCatching { pool?.play(id, v, v, 1, 0, rate.coerceIn(0.5f, 2f)) }
    }

    fun voice(voice: Voice) {
        if (!sfxEnabled) return
        val id = voiceIds[voice] ?: return
        val v = sfxVolume.coerceIn(0f, 1f)
        runCatching { pool?.play(id, v, v, 2, 0, 1f) }
    }

    fun playMusic(trackId: String = "lounge") {
        val ctx = appContext ?: return
        if (!musicEnabled) {
            stopMusic()
            return
        }
        if (currentTrackId == trackId && musicPlayer?.isPlaying == true) return
        stopMusic()
        val track = MusicTracks.get(trackId)
        currentTrackId = track.id
        runCatching {
            musicPlayer = MediaPlayer.create(ctx, track.res)?.apply {
                isLooping = true
                setVolume(musicVolume, musicVolume)
                start()
            }
        }
    }

    fun setMusicEnabled(enabled: Boolean, trackId: String = currentTrackId ?: "lounge") {
        musicEnabled = enabled
        if (enabled) playMusic(trackId) else stopMusic()
    }

    fun stopMusic() {
        runCatching {
            musicPlayer?.stop()
            musicPlayer?.release()
        }
        musicPlayer = null
    }

    fun pauseAll() {
        runCatching { musicPlayer?.pause() }
        runCatching { pool?.autoPause() }
    }

    fun resumeAll() {
        runCatching {
            if (musicEnabled) musicPlayer?.start()
            pool?.autoResume()
        }
    }

    fun vibrate(ms: Long = 20L) {
        if (!vibrationEnabled) return
        val ctx = appContext ?: return
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(ms)
            }
        }
    }
}
