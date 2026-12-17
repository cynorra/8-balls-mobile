package com.rork.ballsurge.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random

data class InviteMilestone(
    val count: Int,
    val titleEn: String,
    val titleTr: String,
    val rewardCoins: Long,
    val rewardGems: Int,
    val unlockCueId: String? = null,
    val unlockTableId: String? = null,
    val grantsVip: Boolean = false,
)

@Serializable
data class OwnedChest(
    val id: String,
    val chestId: String,
    val earnedAtMs: Long,
)

@Serializable
data class Settings(
    val language: String = "auto",
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val musicTrackId: String = "lounge",
    val aimSensitivity: Float = 1.0f,
    val leftHanded: Boolean = false,
    val aimGuideLevel: Int = 2,
    val tapToAim: Boolean = true,
    val showGuideline: Boolean = true,
)

@Serializable
data class PlayerProfile(
    val playerId: String = "SURGE-1001",
    val name: String = "Player",
    val country: String = "TR",
    val avatarId: String = "avatar_player",
    val coins: Long = 5000L,
    val gems: Int = 50,
    val xp: Long = 0L,
    val level: Int = 1,
    val trophies: Int = 120,
    val wins: Int = 0,
    val losses: Int = 0,
    val winStreak: Int = 0,
    val bestStreak: Int = 0,
    val ballsPotted: Int = 0,
    val equippedCueId: String = "classic",
    val equippedBallSkinId: String = "classic",
    val equippedTableSkinId: String = "classic",
    val equippedChalkId: String = "classic",
    val ownedCues: List<String> = listOf("classic"),
    val ownedBallSkins: List<String> = listOf("classic"),
    val ownedTableSkins: List<String> = listOf("classic"),
    val ownedChalks: List<String> = listOf("classic"),
    val missionProgress: Map<String, Int> = emptyMap(),
    val claimedMissions: List<String> = emptyList(),
    val lastSpinDay: Long = 0L,
    val lastScratchDay: Long = 0L,
    val dailyClaimDay: Int = 0,
    val lastDailyClaimDay: Long = 0L,
    val claimedPassTiers: List<Int> = emptyList(),
    val ownedChests: List<OwnedChest> = listOf(OwnedChest("starter_chest", "bronze", 0L)),
    val referralCode: String = "SURGE-7842",
    val invitedCount: Int = 0,
    val redeemedReferralCode: String? = null,
    val claimedInviteMilestones: List<Int> = emptyList(),
    val lastShareRewardDay: Long = 0L,
    val totalShares: Int = 0,
    val hasReviewedApp: Boolean = false,
    val lastReviewPromptDay: Long = 0L,
    val clubId: String? = null,
    val vipActive: Boolean = false,
    val profileCreated: Boolean = true,
    val tutorialDone: Boolean = false,
    val settings: Settings = Settings(),
)

object PlayerRepository {
    private const val PREFS_NAME = "ballsurge_prefs"
    private const val KEY_PROFILE = "player_profile_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var prefs: SharedPreferences? = null

    private val _profile = MutableStateFlow(PlayerProfile())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val raw = sp.getString(KEY_PROFILE, null)
        if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<PlayerProfile>(raw) }
                .onSuccess { loaded -> _profile.value = loaded }
        } else {
            // Generate a unique per-install referral code on first launch
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
            val fresh = PlayerProfile(referralCode = "SURGE-$suffix")
            _profile.value = fresh
            persist(fresh)
        }
    }

    private fun persist(p: PlayerProfile) {
        val sp = prefs ?: return
        runCatching {
            sp.edit().putString(KEY_PROFILE, json.encodeToString(p)).apply()
        }
    }

    fun update(transform: (PlayerProfile) -> PlayerProfile) {
        val updated = transform(_profile.value)
        _profile.value = updated
        persist(updated)
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        update { it.copy(settings = transform(it.settings)) }
    }

    fun addCoins(delta: Long) {
        update { it.copy(coins = (it.coins + delta).coerceAtLeast(0L)) }
    }

    fun addGems(delta: Int) {
        update { it.copy(gems = (it.gems + delta).coerceAtLeast(0)) }
    }

    fun recordMatchResult(won: Boolean, stake: Long, prize: Long, ballsPotted: Int) {
        update { p ->
            val netCoins = if (won) prize - stake else -stake
            val nextCoins = (p.coins + netCoins).coerceAtLeast(0L)
            val nextWins = if (won) p.wins + 1 else p.wins
            val nextLosses = if (won) p.losses else p.losses + 1
            val nextStreak = if (won) p.winStreak + 1 else 0
            val nextBestStreak = maxOf(p.bestStreak, nextStreak)
            val nextTrophies = (p.trophies + if (won) 28 else -12).coerceAtLeast(0)
            val gainedXp = (if (won) 65L else 25L) + (ballsPotted.coerceAtLeast(0) * 5L)

            var nextXp = p.xp + gainedXp
            var nextLevel = p.level
            while (nextXp >= Catalog.xpForLevel(nextLevel)) {
                nextXp -= Catalog.xpForLevel(nextLevel)
                nextLevel += 1
            }

            val progress = p.missionProgress.toMutableMap()
            val potted = ballsPotted.coerceAtLeast(0)
            progress["play_5"] = (progress["play_5"] ?: 0) + 1
            progress["pot_10"] = (progress["pot_10"] ?: 0) + potted
            progress["pot_25"] = (progress["pot_25"] ?: 0) + potted
            if (won) {
                progress["win_1"] = (progress["win_1"] ?: 0) + 1
                progress["win_3"] = (progress["win_3"] ?: 0) + 1
            }
            progress["streak_2"] = maxOf(progress["streak_2"] ?: 0, nextStreak)

            val nextChests = if (won && p.ownedChests.size < 4) {
                val chestId = when {
                    prize >= 100_000L -> "diamond"
                    prize >= 10_000L -> "gold"
                    prize >= 1_000L -> "silver"
                    else -> "bronze"
                }
                val nowMs = System.currentTimeMillis()
                p.ownedChests + OwnedChest(
                    id = "chest_$nowMs",
                    chestId = chestId,
                    earnedAtMs = nowMs,
                )
            } else {
                p.ownedChests
            }

            p.copy(
                coins = nextCoins,
                xp = nextXp,
                level = nextLevel,
                trophies = nextTrophies,
                wins = nextWins,
                losses = nextLosses,
                winStreak = nextStreak,
                bestStreak = nextBestStreak,
                ballsPotted = p.ballsPotted + potted,
                missionProgress = progress,
                ownedChests = nextChests,
            )
        }
    }

    fun buyCue(cue: CueDef): Boolean {
        val p = _profile.value
        if (cue.id in p.ownedCues) {
            equipCue(cue.id)
            return true
        }
        val canBuyWithGems = cue.priceGems > 0 && p.gems >= cue.priceGems && cue.priceCoins <= 0L
        val canBuyWithCoins = cue.priceCoins > 0L && p.coins >= cue.priceCoins
        val canBuyFallbackGems = cue.priceGems > 0 && p.gems >= cue.priceGems
        return when {
            cue.priceCoins == 0L && cue.priceGems == 0 -> {
                update {
                    it.copy(
                        ownedCues = (it.ownedCues + cue.id).distinct(),
                        equippedCueId = cue.id,
                    )
                }
                true
            }
            canBuyWithCoins -> {
                update {
                    it.copy(
                        coins = it.coins - cue.priceCoins,
                        ownedCues = (it.ownedCues + cue.id).distinct(),
                        equippedCueId = cue.id,
                    )
                }
                true
            }
            canBuyWithGems || canBuyFallbackGems -> {
                update {
                    it.copy(
                        gems = it.gems - cue.priceGems,
                        ownedCues = (it.ownedCues + cue.id).distinct(),
                        equippedCueId = cue.id,
                    )
                }
                true
            }
            else -> false
        }
    }

    fun equipCue(id: String) {
        update { p ->
            if (id in p.ownedCues) p.copy(equippedCueId = id) else p
        }
    }

    fun buyBallSkin(skin: BallSkin): Boolean {
        val p = _profile.value
        if (skin.id in p.ownedBallSkins) {
            equipBallSkin(skin.id)
            return true
        }
        return when {
            skin.priceCoins == 0L && skin.priceGems == 0 -> {
                update {
                    it.copy(
                        ownedBallSkins = (it.ownedBallSkins + skin.id).distinct(),
                        equippedBallSkinId = skin.id,
                    )
                }
                true
            }
            skin.priceCoins > 0L && p.coins >= skin.priceCoins -> {
                update {
                    it.copy(
                        coins = it.coins - skin.priceCoins,
                        ownedBallSkins = (it.ownedBallSkins + skin.id).distinct(),
                        equippedBallSkinId = skin.id,
                    )
                }
                true
            }
            skin.priceGems > 0 && p.gems >= skin.priceGems -> {
                update {
                    it.copy(
                        gems = it.gems - skin.priceGems,
                        ownedBallSkins = (it.ownedBallSkins + skin.id).distinct(),
                        equippedBallSkinId = skin.id,
                    )
                }
                true
            }
            else -> false
        }
    }

    fun equipBallSkin(id: String) {
        update { p ->
            if (id in p.ownedBallSkins) p.copy(equippedBallSkinId = id) else p
        }
    }

    fun buyTableSkin(skin: TableSkin): Boolean {
        val p = _profile.value
        if (skin.id in p.ownedTableSkins) {
            equipTableSkin(skin.id)
            return true
        }
        return when {
            skin.priceCoins == 0L && skin.priceGems == 0 -> {
                update {
                    it.copy(
                        ownedTableSkins = (it.ownedTableSkins + skin.id).distinct(),
                        equippedTableSkinId = skin.id,
                    )
                }
                true
            }
            skin.priceCoins > 0L && p.coins >= skin.priceCoins -> {
                update {
                    it.copy(
                        coins = it.coins - skin.priceCoins,
                        ownedTableSkins = (it.ownedTableSkins + skin.id).distinct(),
                        equippedTableSkinId = skin.id,
                    )
                }
                true
            }
            skin.priceGems > 0 && p.gems >= skin.priceGems -> {
                update {
                    it.copy(
                        gems = it.gems - skin.priceGems,
                        ownedTableSkins = (it.ownedTableSkins + skin.id).distinct(),
                        equippedTableSkinId = skin.id,
                    )
                }
                true
            }
            else -> false
        }
    }

    fun equipTableSkin(id: String) {
        update { p ->
            if (id in p.ownedTableSkins) p.copy(equippedTableSkinId = id) else p
        }
    }

    fun buyChalk(chalk: ChalkDef): Boolean {
        val p = _profile.value
        if (chalk.id in p.ownedChalks) {
            equipChalk(chalk.id)
            return true
        }
        if (chalk.priceCoins > p.coins) return false
        update {
            it.copy(
                coins = it.coins - chalk.priceCoins,
                ownedChalks = (it.ownedChalks + chalk.id).distinct(),
                equippedChalkId = chalk.id,
            )
        }
        return true
    }

    fun equipChalk(id: String) {
        update { p ->
            if (id in p.ownedChalks) p.copy(equippedChalkId = id) else p
        }
    }

    fun claimMission(mission: DailyMission): Boolean {
        val p = _profile.value
        if (mission.id in p.claimedMissions) return false
        val current = p.missionProgress[mission.id] ?: 0
        if (current < mission.target) return false
        update { cur ->
            var nextXp = cur.xp + mission.rewardXp
            var nextLevel = cur.level
            while (nextXp >= Catalog.xpForLevel(nextLevel)) {
                nextXp -= Catalog.xpForLevel(nextLevel)
                nextLevel += 1
            }
            cur.copy(
                coins = cur.coins + mission.rewardCoins,
                xp = nextXp,
                level = nextLevel,
                claimedMissions = (cur.claimedMissions + mission.id).distinct(),
            )
        }
        return true
    }

    fun spinWheelReward(coins: Long, gems: Int) {
        val today = System.currentTimeMillis() / 86_400_000L
        update {
            it.copy(
                coins = (it.coins + coins).coerceAtLeast(0L),
                gems = (it.gems + gems).coerceAtLeast(0),
                lastSpinDay = today,
            )
        }
    }

    fun openChest(ownedChestId: String): Pair<Long, Int>? {
        val current = _profile.value
        val owned = current.ownedChests.firstOrNull { it.id == ownedChestId } ?: return null
        val def = Catalog.chest(owned.chestId)
        val minC = def.minCoins.coerceAtLeast(0L)
        val maxC = def.maxCoins.coerceAtLeast(minC)
        val coinsWon = if (maxC > minC) Random.nextLong(minC, maxC + 1L) else minC
        val gemsWon = def.gems.coerceAtLeast(0)
        update { p ->
            p.copy(
                coins = (p.coins + coinsWon).coerceAtLeast(0L),
                gems = (p.gems + gemsWon).coerceAtLeast(0),
                ownedChests = p.ownedChests.filterNot { it.id == ownedChestId },
            )
        }
        return Pair(coinsWon, gemsWon)
    }

    fun canScratchToday(): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return _profile.value.lastScratchDay != today
    }

    fun claimScratchReward(coins: Long, gems: Int): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        if (_profile.value.lastScratchDay == today) return false
        update {
            it.copy(
                coins = (it.coins + coins).coerceAtLeast(0L),
                gems = (it.gems + gems).coerceAtLeast(0),
                lastScratchDay = today,
            )
        }
        return true
    }

    fun canClaimDailyToday(): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return _profile.value.lastDailyClaimDay != today
    }

    fun claimDailyReward(coins: Long, gems: Int): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        if (_profile.value.lastDailyClaimDay == today) return false
        update {
            it.copy(
                coins = (it.coins + coins).coerceAtLeast(0L),
                gems = (it.gems + gems).coerceAtLeast(0),
                dailyClaimDay = (it.dailyClaimDay % 7) + 1,
                lastDailyClaimDay = today,
            )
        }
        return true
    }

    val inviteMilestones: List<InviteMilestone> = listOf(
        InviteMilestone(1, "1 Friend", "1 Arkadaş", 5_000L, 25),
        InviteMilestone(3, "3 Friends • Cyber Cue", "3 Arkadaş • Cyber Istaka", 15_000L, 60, unlockCueId = "cyber"),
        InviteMilestone(5, "5 Friends • Neon Table", "5 Arkadaş • Neon Masa", 40_000L, 150, unlockTableId = "neon"),
        InviteMilestone(10, "10 Friends • VIP Crown", "10 Arkadaş • VIP Taç", 100_000L, 400, grantsVip = true),
    )

    fun canClaimDailyShareBonus(): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return _profile.value.lastShareRewardDay != today
    }

    fun recordSocialShare(): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        val bonus = _profile.value.lastShareRewardDay != today
        update { p ->
            p.copy(
                totalShares = p.totalShares + 1,
                coins = if (bonus) p.coins + 1_500L else p.coins,
                lastShareRewardDay = if (bonus) today else p.lastShareRewardDay,
            )
        }
        return bonus
    }

    fun redeemReferralCode(rawCode: String): Pair<Boolean, String> {
        val code = rawCode.trim().uppercase()
        val cur = _profile.value
        if (cur.redeemedReferralCode != null) {
            return false to "Already redeemed a friend's code."
        }
        if (code.length < 7 || !code.startsWith("SURGE-")) {
            return false to "Invalid code format (e.g. SURGE-1234)."
        }
        if (code == cur.referralCode.uppercase()) {
            return false to "You cannot redeem your own invite code."
        }
        update { p ->
            p.copy(
                coins = p.coins + 3_000L,
                gems = p.gems + 20,
                redeemedReferralCode = code,
            )
        }
        return true to "+3,000 Coins & +20 Gems!"
    }

    fun claimInviteMilestone(milestone: InviteMilestone): Boolean {
        val cur = _profile.value
        if (cur.invitedCount < milestone.count || milestone.count in cur.claimedInviteMilestones) return false
        update { p ->
            p.copy(
                coins = p.coins + milestone.rewardCoins,
                gems = p.gems + milestone.rewardGems,
                ownedCues = if (milestone.unlockCueId != null) (p.ownedCues + milestone.unlockCueId).distinct() else p.ownedCues,
                ownedTableSkins = if (milestone.unlockTableId != null) (p.ownedTableSkins + milestone.unlockTableId).distinct() else p.ownedTableSkins,
                vipActive = p.vipActive || milestone.grantsVip,
                claimedInviteMilestones = (p.claimedInviteMilestones + milestone.count).distinct(),
            )
        }
        return true
    }

    fun shouldShowReviewPrompt(): Boolean {
        val cur = _profile.value
        if (cur.hasReviewedApp) return false
        val today = System.currentTimeMillis() / 86_400_000L
        return cur.lastReviewPromptDay == 0L || (today - cur.lastReviewPromptDay) >= 3L
    }

    fun markReviewCompleted() {
        val today = System.currentTimeMillis() / 86_400_000L
        update { it.copy(hasReviewedApp = true, lastReviewPromptDay = today) }
    }

    fun snoozeReviewPrompt() {
        val today = System.currentTimeMillis() / 86_400_000L
        update { it.copy(lastReviewPromptDay = today) }
    }

    fun claimPassTier(tier: PassTier): Boolean {
        val current = _profile.value
        if (current.level < tier.level || tier.level in current.claimedPassTiers) return false
        update {
            it.copy(
                coins = it.coins + tier.freeCoins,
                gems = it.gems + if (it.vipActive) tier.proGems else 0,
                claimedPassTiers = it.claimedPassTiers + tier.level,
            )
        }
        return true
    }
}
