package com.kyora.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class ClanSummary(
    val id: String,
    val name: String,
    val tag: String,
    val description: String,
    val logoUrl: String,
    val bannerUrl: String,
    val membershipType: String,
    val maxMembers: Int,
    val memberCount: Int,
    val status: String,
    /** Syarat masuk wajib: level pengguna minimal. Dicek server saat gabung/minta gabung. */
    val minLevel: Int = 1,
    /** Kebijakan join: open / approval / invite (cerminan membership_type). */
    val joinPolicy: String = "open",
    /** Target donasi harian leader dalam persen klaim harian (0–100). */
    val dailyTargetPct: Int = 0,
    val nameReviewStatus: String = "none",
    val tagReviewStatus: String = "none",
    val nameChangedAt: String? = null,
    val tagChangedAt: String? = null,
    val nameCooldownUntil: String? = null,
    val tagCooldownUntil: String? = null,
    val bulletinText: String = "",
    val bulletinPinned: Boolean = false,
    val bulletinUpdatedAt: String? = null,
    /** Level & total XP progression dari backend (daftar clan). */
    val level: Int = 1,
    val totalXp: Long = 0,
    /** Kosmetik gacha yang sedang dipasang clan (opsional). */
    val equippedColorHex: String = "",
    val equippedEmblemIcon: String = "",
    /** Slot anggota yang dibeli (5.000 Kyrstal/slot) di atas kapasitas level. */
    val extraMemberSlots: Int = 0,
    /** Pemilik clan: satu-satunya yang mengatur Leader tambahan, transfer, dan hapus clan. */
    val ownerId: String? = null,
)

data class ClanIdentityCheck(
    val nameAvailable: Boolean,
    val tagAvailable: Boolean,
    val nameReason: String?,
    val tagReason: String?,
)

data class ClanIdentityReview(
    val id: String,
    val kind: String,
    val oldValue: String,
    val newValue: String,
    val status: String,
    val costKyrstal: Long,
    val createdAt: String,
)

data class ClanSettings(
    val inviteCooldownSeconds: Int,
    val maxActiveInvites: Int,
)

data class ClanMeData(
    val clan: ClanSummary?,
    val role: String?,
    val permissions: Set<String>,
    val settings: ClanSettings?,
    val pendingRequestsCount: Int = 0,
    /** True bila pengguna adalah Pemilik clan (Leader pertama / hasil transfer). */
    val isOwner: Boolean = false,
)

/** Hasil pembelian slot anggota dari server. */
data class ClanSlotResult(
    val qty: Int,
    val cost: Long,
    val balance: Long,
    val extraMemberSlots: Int,
    val maxMembers: Int,
)

data class ClanDetailData(
    val clan: ClanSummary,
    val isMember: Boolean,
    val role: String?,
    val permissions: Set<String>,
    val pendingRequestId: String?,
    val pendingInviteId: String?,
)

data class ClanNotificationItem(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val readAt: String?,
    val createdAt: String,
)

data class ClanInviteCandidate(
    val userId: String,
    val name: String,
    val username: String?,
    val avatarUrl: String,
)

data class ClanProgression(
    val xp: Long,
    val level: Int,
    val currentLevelXp: Long,
    val nextLevelXp: Long,
    val xpToNextLevel: Long,
    val progress: Float,
)

data class ClanWalletSummary(
    val balance: Long,
    val totalIn: Long,
    val totalOut: Long,
)

data class ClanContributor(
    val userId: String,
    val name: String,
    val avatarUrl: String,
    val totalXp: Long,
    val dailyXp: Long,
    val totalDonated: Long,
    val dailyDonated: Long,
    val weeklyXp: Long = 0,
    val avatarFrame: String = "",
    val userRole: String = "member",
    val tag: String = "",
    val isDeveloper: Boolean = false,
    val devTagStyle: String = "",
    val adminTagStyle: String = "",
    val levelRank: Int = 0,
    val donorRank: Int = 0,
    val giveawayRank: Int = 0,
    val premium: Boolean? = null,
    val premiumStyle: String? = null,
)

/** Ringkasan kontribusi XP anggota (dipakai tab Anggota). */
data class ClanContributionInfo(
    val totalXp: Long,
    val weeklyXp: Long,
    val dailyXp: Long,
    val totalDonated: Long,
)

/** Pengaturan publik clan dari backend (`/clan/config`). */
data class ClanConfig(
    val createCostKyrstal: Long = 1000,
    val createMinLevel: Int = 20,
    val gachaCostSingle: Long = 500,
    val gachaCostTen: Long = 5000,
    val pityLegendary: Int = 50,
    val pityMythic: Int = 100,
    val memberSlotPrice: Long = 5000,
    val memberSlotMaxExtra: Int = 100,
    val leaderSlots: Int = 4,
)

/** Satu baris tingkat clan pada tab Level. */
data class ClanLevelItem(
    val level: Int,
    val name: String,
    val badgeTier: String,
    val badgeLabel: String,
    val minXp: Long,
    val nextXp: Long,
    val maxMembers: Int,
    val maxVice: Int,
    val achieved: Boolean,
    val maxOfficer: Int = maxVice,
    val badgePeringkat: Int = 1,
    val maxLeader: Int = 4,
    val maxAdmiral: Int = 1,
)

data class ClanLevelGroup(
    val badgeTier: String,
    val label: String,
    val from: Int,
    val to: Int,
    val levels: List<ClanLevelItem>,
)

data class ClanLevelData(
    val currentLevel: Int,
    val xp: Long,
    val maxMembers: Int,
    val badgeTier: String,
    val badgeLabel: String,
    val nextBadgeLevel: Int?,
    val groups: List<ClanLevelGroup>,
)

data class ClanProfileData(
    val clan: ClanSummary,
    val memberCount: Int,
    val progression: ClanProgression,
    val wallet: ClanWalletSummary,
    val topContributors: List<ClanContributor>,
    val badgeTier: String = "bulat",
    val nextBadgeLevel: Int? = null,
    val weeklyXp: Long = 0,
    val weeklyRank: Int? = null,
)

data class ClanGachaItem(
    val id: String,
    val kind: String,
    val name: String,
    val description: String,
    val rarity: String,
    val colorHex: String,
    val symbol: String,
    val owned: Boolean,
    val equipped: Boolean,
    val icon: String = "",
    val weight: Int = 1,
    val chancePercent: Double = 0.0,
)

data class ClanGachaPity(
    val pullsSinceLegendary: Int,
    val pullsSinceMythic: Int,
    val totalPulls: Long,
)

data class ClanGachaHistoryItem(
    val id: String,
    val itemId: String,
    val itemName: String = "",
    val kind: String = "",
    val icon: String = "",
    val colorHex: String = "#8B5CF6",
    val rarity: String,
    val isDuplicate: Boolean,
    val refundKyrstal: Long,
    val createdAt: String,
    val batchSize: Int = 1,
    val actorName: String = "",
    val actorAvatar: String = "",
    val actorPublicId: String = "",
    val actorRole: String = "",
)

data class ClanGachaInfo(
    val items: List<ClanGachaItem>,
    val pity: ClanGachaPity,
    val history: List<ClanGachaHistoryItem>,
    val rates: Map<String, Int> = mapOf("C" to 60, "R" to 25, "E" to 10, "L" to 4, "M" to 1),
    val refunds: Map<String, Long> = mapOf("C" to 10L, "R" to 25L, "E" to 60L, "L" to 150L, "M" to 400L),
    val costSingle: Long = 500,
    val costTen: Long = 5000,
)

data class ClanGachaResultItem(
    val itemId: String,
    val name: String,
    val kind: String,
    val rarity: String,
    val colorHex: String,
    val isDuplicate: Boolean,
    val refundKyrstal: Long,
    val icon: String = "",
    val weight: Int = 1,
)

data class ClanGachaPullResult(
    val cost: Long,
    val refundTotal: Long,
    val balanceAfter: Long,
    val results: List<ClanGachaResultItem>,
)

data class ClanMemberItem(
    val userId: String,
    val role: String,
    val joinedAt: String,
    val name: String,
    val username: String?,
    val avatarUrl: String,
    val online: Boolean,
    val level: Int = 1,
    val publicId: String = "",
    /** Bingkai avatar (border) milik anggota. */
    val avatarFrame: String = "",
    /** Peran global (admin/developer/member) untuk centang & lencana. */
    val userRole: String = "member",
    val tag: String = "",
    val isDeveloper: Boolean = false,
    val devTagStyle: String = "",
    val adminTagStyle: String = "",
    val levelRank: Int = 0,
    val donorRank: Int = 0,
    val giveawayRank: Int = 0,
    val premium: Boolean? = null,
    val premiumStyle: String? = null,
)

data class ClanJoinRequestItem(
    val id: String,
    val userId: String,
    val name: String,
    val avatarUrl: String,
    val message: String,
    val status: String,
    val createdAt: String,
    val username: String? = null,
)

data class ClanInviteItem(
    val id: String,
    val clanId: String,
    val clanName: String,
    val clanTag: String,
    val inviterName: String,
    val status: String,
    val createdAt: String,
    val expiresAt: String,
)

data class ClanLedgerItem(
    val id: String,
    val txType: String,
    val amount: Long,
    val actorName: String?,
    val balanceBefore: Long,
    val balanceAfter: Long,
    val note: String,
    val createdAt: String,
)

data class ClanDailyRewardStatus(
    val claimDate: String,
    val claimed: Boolean,
    val clanLevel: Int,
    val rewardKyrstal: Long,
    val rewardXp: Long,
    val baseKyrstal: Long = 10,
    val grade: Int = 0,
    val gradeBonusPct: Int = 0,
    val roleBonusPct: Int = 0,
    val dailyLimit: Long = 100,
    val todayDonated: Long = 0,
    val totalDonated: Long = 0,
    val nextGradeThreshold: Long? = null,
    val dailyTargetPct: Int = 0,
    val targetKyrstal: Long = 0,
    val targetMet: Boolean = true,
    /** Sisa detik sampai anggota baru boleh klaim (24 jam sejak bergabung); 0 = boleh. */
    val claimWaitSeconds: Long = 0,
)

/** Hasil cari pengguna (ID / username / nama) untuk diblacklist dari clan. */
data class ClanUserSearchItem(
    val userId: String,
    val name: String,
    val username: String?,
    val avatarUrl: String,
    /** Role di clan ini bila dia anggota; null bila bukan anggota. */
    val role: String?,
    val blacklisted: Boolean,
    /** Sudah memperhitungkan peringkat pelaku (tak bisa memblacklist yang setara/lebih tinggi). */
    val canBlacklist: Boolean,
)

/** Satu pengguna yang diblacklist dari clan. */
data class ClanBlacklistItem(
    val userId: String,
    val name: String,
    val username: String?,
    val avatarUrl: String,
    val reason: String,
    val createdAt: String,
)

data class ClanDonationRow(
    val userId: String,
    val name: String,
    val username: String?,
    val avatarUrl: String,
    val role: String,
    val grade: Int,
    val todayDonated: Long,
    val weekDonated: Long,
    val totalDonated: Long,
    val targetKyrstal: Long,
    val targetMet: Boolean,
)

data class ClanDonationReport(
    val dailyTargetPct: Int,
    val items: List<ClanDonationRow>,
)

data class ClanLeaderboardItem(
    val rank: Int,
    val clanId: String,
    val name: String,
    val tag: String,
    val logoUrl: String,
    val bannerUrl: String = "",
    val equippedColorHex: String = "",
    val equippedEmblemIcon: String = "",
    val level: Int,
    val totalXp: Long,
    val memberCount: Int,
    val score: Long,
)

data class ClanSeasonInfo(
    val id: String,
    val name: String,
    val startsAt: String,
    val endsAt: String,
    val status: String,
)

data class ClanCosmeticItem(
    val id: String,
    val kind: String,
    val name: String,
    val description: String,
    val assetUrl: String,
    val unlockType: String,
    val requiredLevel: Int,
    val priceKyrstal: Long,
    val owned: Boolean,
    val equipped: Boolean,
)

data class ClanChatMsg(
    val id: String,
    val userId: String,
    val role: String,
    val name: String,
    val avatarUrl: String,
    val online: Boolean,
    val body: String,
    val createdAt: String,
    /** Identitas pengirim yang sama dengan Chat Global (badge, tag, bingkai, ID publik). */
    val publicId: String = "",
    val userRole: String = "member",
    val userTag: String = "",
    val isDeveloper: Boolean = false,
    val devTagStyle: String = "",
    val adminTagStyle: String = "",
    val avatarFrame: String = "",
    /** Balasan: id pesan yang dibalas + nama & cuplikannya dari server (kosong bila bukan balasan). */
    val replyId: String = "",
    val replyName: String = "",
    val replyPreview: String = "",
    val edited: Boolean = false,
    /** Benar bila pesan yang dibalas berupa foto (kutipan menampilkan ikon, bukan URL). */
    val replyIsFoto: Boolean = false,
) {
    /** Foto dalam pesan (`#imgs url|url` + keterangan di baris berikutnya). */
    val images: List<String>
        get() {
            val t = body.trim()
            return if (t.startsWith(InboxItem.ImagesMark)) {
                t.lineSequence().first().removePrefix(InboxItem.ImagesMark)
                    .split("|").map { it.trim() }.filter { it.startsWith("http") }
            } else emptyList()
        }

    /** Alamat stiker bila pesan ini stiker (`#stk url`), selain itu kosong. */
    val sticker: String get() = stikerDari(body)

    /** Teks yang ditampilkan: keterangan foto, atau isi pesan biasa. URL tidak pernah tampil. */
    val caption: String
        get() {
            val t = body.trim()
            return when {
                t.startsWith(InboxItem.ImagesMark) -> t.lineSequence().drop(1).joinToString("\n").trim()
                t.startsWith(InboxItem.StickerMark) -> ""
                else -> t
            }
        }
}

data class ClanActivityItem(
    val id: String,
    val actionType: String,
    val actorName: String?,
    val summary: String,
    val createdAt: String,
    val category: String = "umum",
)

data class ClanHallRoom(
    val animeSlug: String,
    val animeTitle: String,
    val episodeSlug: String,
    val episodeTitle: String,
    val positionSeconds: Double,
    val isPlaying: Boolean,
    val hostId: String?,
    val updatedAt: String,
)

data class ClanHallViewer(
    val userId: String,
    val name: String,
    val avatarUrl: String,
)

data class ClanHallMessage(
    val id: String,
    val userId: String,
    val name: String,
    val avatarUrl: String,
    val body: String,
    val createdAt: String,
)

data class ClanHallData(
    val room: ClanHallRoom,
    val serverTime: String,
    val viewers: List<ClanHallViewer>,
    val messages: List<ClanHallMessage>,
)

data class PagedList<T>(val items: List<T>, val nextCursor: String?)

/** Klien API Clan terhubung langsung ke backend `/clan` via [KyoraCloud.clanCall]. */
class ClanApi(private val cloud: KyoraCloud) {

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** Catat lencana/bingkai anggota ke catatan bersama supaya tampil sama seperti di chat/profil. */
    private fun catatLencana(
        uid: String,
        roleGlobal: String,
        tag: String,
        isDeveloper: Boolean,
        devTagStyle: String,
        adminTagStyle: String,
        avatarFrame: String,
        levelRank: Int,
        donorRank: Int,
        giveawayRank: Int,
        premium: Boolean?,
        premiumStyle: String?,
    ) {
        if (uid.isBlank()) return
        val lama = ProfilLencana[uid]
        ProfilLencana.catat(
            uid,
            ProfilLencana.Info(
                developer = isDeveloper,
                role = UserRole.fromWire(roleGlobal),
                tag = tag,
                devTagStyle = devTagStyle,
                adminTagStyle = adminTagStyle,
                bingkai = avatarFrame,
                levelRank = levelRank,
                donorRank = donorRank,
                giveawayRank = giveawayRank,
                premium = premium ?: lama?.premium,
                premiumStyle = premiumStyle ?: lama?.premiumStyle,
            ),
            lengkapDeveloper = true,
        )
    }

    /** Ambil kelengkapan lencana/bingkai dari profil publik (cadangan bila server clan belum mengirimnya). */
    private suspend fun lengkapiDariProfil(uid: String): KyoraUser? {
        if (uid.isBlank()) return null
        val u = cloud.profile(uid).getOrNull() ?: return null
        catatLencana(
            uid = u.id,
            roleGlobal = u.role.wire,
            tag = u.tag,
            isDeveloper = u.isDeveloper || AccountConfig.isOwner(u.email),
            devTagStyle = u.devTagStyle,
            adminTagStyle = u.adminTagStyle,
            avatarFrame = u.avatarFrame,
            levelRank = u.levelRank,
            donorRank = u.donorRank,
            giveawayRank = u.giveawayRank,
            premium = u.premiumUntil > System.currentTimeMillis(),
            premiumStyle = u.premiumTagStyle,
        )
        return u
    }

    private fun parseClan(o: JSONObject): ClanSummary = ClanSummary(
        id = o.optString("id"),
        name = o.optString("name"),
        tag = o.optString("tag"),
        description = o.optString("description"),
        logoUrl = o.optString("logo_url"),
        bannerUrl = o.optString("banner_url"),
        membershipType = o.optString("membership_type", "public"),
        maxMembers = o.optInt("max_members", 30),
        memberCount = o.optInt("member_count", 0),
        status = o.optString("status", "active"),
        minLevel = o.optInt("min_level", 1).coerceAtLeast(1),
        joinPolicy = o.optString("join_policy", when (o.optString("membership_type", "public")) {
            "approval" -> "approval"
            "invite_only" -> "invite"
            else -> "open"
        }),
        dailyTargetPct = o.optInt("daily_target_pct", 0),
        nameReviewStatus = o.optString("name_review_status", "none"),
        tagReviewStatus = o.optString("tag_review_status", "none"),
        nameChangedAt = o.optStringOrNull("name_changed_at"),
        tagChangedAt = o.optStringOrNull("tag_changed_at"),
        nameCooldownUntil = o.optStringOrNull("name_cooldown_until"),
        tagCooldownUntil = o.optStringOrNull("tag_cooldown_until"),
        bulletinText = o.optString("bulletin_text", ""),
        bulletinPinned = o.optBoolean("bulletin_pinned", false),
        bulletinUpdatedAt = o.optStringOrNull("bulletin_updated_at"),
        level = o.optInt("level", 1).coerceAtLeast(1),
        totalXp = o.optLong("total_xp", 0),
        equippedColorHex = o.optString("equipped_color_hex", ""),
        equippedEmblemIcon = o.optString("equipped_emblem_icon", ""),
        extraMemberSlots = o.optInt("extra_member_slots", 0),
        ownerId = o.optStringOrNull("owner_id"),
    )

    private fun JSONObject.optStringOrNull(k: String): String? =
        if (has(k) && !isNull(k)) optString(k).takeIf { it.isNotBlank() } else null

    suspend fun getMyClan(): Result<ClanMeData> = runCatching {
        val data = cloud.clanCall("GET", "/clan/me").getJSONObject("data")
        val clanObj = data.optJSONObject("clan")
        val memObj = data.optJSONObject("membership")
        val setObj = data.optJSONObject("settings")
        val permsArr = data.optJSONArray("permissions") ?: JSONArray()
        val perms = buildSet {
            for (i in 0 until permsArr.length()) add(permsArr.optString(i))
        }
        val parsedClan = clanObj?.let(::parseClan)
        val uid = com.kyora.app.KyoraApplication.repo.currentUser?.id.orEmpty()
        if (uid.isNotBlank()) {
            if (parsedClan == null) {
                LencanaClanStore.catat(uid, null)
            } else {
                val tierLvl = when {
                    parsedClan.level >= 50 -> "mahkota"
                    parsedClan.level >= 35 -> "kristal"
                    parsedClan.level >= 20 -> "bintang"
                    parsedClan.level >= 10 -> "perisai"
                    else -> "bulat"
                }
                LencanaClanStore.catat(
                    uid,
                    LencanaClan(
                        tag = parsedClan.tag,
                        tier = tierLvl,
                        warnaHex = parsedClan.equippedColorHex,
                        emblem = parsedClan.equippedEmblemIcon,
                    ),
                )
            }
        }
        ClanMeData(
            clan = parsedClan,
            role = memObj?.optStringOrNull("role"),
            permissions = perms,
            settings = setObj?.let {
                ClanSettings(
                    inviteCooldownSeconds = it.optInt("invite_cooldown_seconds", 30),
                    maxActiveInvites = it.optInt("max_active_invites", 20),
                )
            },
            pendingRequestsCount = data.optInt("pending_requests_count", 0),
            isOwner = memObj?.optBoolean("is_owner", false) ?: false,
        )
    }

    suspend fun getClanDetail(clanId: String): Result<ClanDetailData> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId").getJSONObject("data")
        val v = data.optJSONObject("viewer") ?: JSONObject()
        val permsArr = v.optJSONArray("permissions") ?: JSONArray()
        val perms = buildSet { for (i in 0 until permsArr.length()) add(permsArr.optString(i)) }
        ClanDetailData(
            clan = parseClan(data.getJSONObject("clan")),
            isMember = v.optBoolean("is_member", false),
            role = v.optStringOrNull("role"),
            permissions = perms,
            pendingRequestId = v.optStringOrNull("pending_request_id"),
            pendingInviteId = v.optStringOrNull("pending_invite_id"),
        )
    }

    suspend fun listClans(
        query: String = "",
        membershipType: String = "",
        cursor: String? = null,
        section: String = "",
        sort: String = "new",
    ): Result<PagedList<ClanSummary>> = runCatching {
        val qs = buildString {
            append("limit=20")
            if (query.isNotBlank()) append("&q=${enc(query)}")
            if (membershipType.isNotBlank()) append("&membership_type=${enc(membershipType)}")
            if (section.isNotBlank()) append("&section=${enc(section)}")
            if (sort.isNotBlank()) append("&sort=${enc(sort)}")
            if (!cursor.isNullOrBlank()) append("&cursor=${enc(cursor)}")
        }
        val data = cloud.clanCall("GET", "/clan/list?$qs").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).map { parseClan(arr.getJSONObject(it)) }
        PagedList(items, data.optStringOrNull("next_cursor"))
    }

    suspend fun createClan(
        name: String,
        tag: String,
        description: String,
        membershipType: String,
        logoUrl: String = "",
        bannerUrl: String = "",
        minLevel: Int = 1,
    ): Result<ClanSummary> = runCatching {
        val body = JSONObject()
            .put("min_level", minLevel)
            .put("name", name)
            .put("tag", tag)
            .put("description", description)
            .put("membership_type", membershipType)
            .put("logo_url", logoUrl)
            .put("banner_url", bannerUrl)
        val data = cloud.clanCall("POST", "/clan", body).getJSONObject("data")
        parseClan(data.getJSONObject("clan"))
    }

    suspend fun updateClan(
        clanId: String,
        name: String? = null,
        tag: String? = null,
        description: String? = null,
        membershipType: String? = null,
        maxMembers: Int? = null,
        logoUrl: String? = null,
        bannerUrl: String? = null,
        minLevel: Int? = null,
    ): Result<ClanSummary> = runCatching {
        val body = JSONObject().apply {
            if (minLevel != null) put("min_level", minLevel)
            if (name != null) put("name", name)
            if (tag != null) put("tag", tag)
            if (description != null) put("description", description)
            if (membershipType != null) put("membership_type", membershipType)
            if (maxMembers != null) put("max_members", maxMembers)
            if (logoUrl != null) put("logo_url", logoUrl)
            if (bannerUrl != null) put("banner_url", bannerUrl)
        }
        val data = cloud.clanCall("PATCH", "/clan/$clanId", body).getJSONObject("data")
        parseClan(data.getJSONObject("clan"))
    }

    suspend fun getClanProfile(clanId: String): Result<ClanProfileData> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/profile").getJSONObject("data")
        val c = parseClan(data.getJSONObject("clan"))
        val mc = data.optInt("member_count", c.memberCount)
        val p = data.getJSONObject("progression")
        val w = data.getJSONObject("wallet")
        val topArr = data.optJSONArray("top_contributors") ?: JSONArray()
        val topLengkap = topArr.length() == 0 || topArr.getJSONObject(0).has("tag")
        val tops = (0 until topArr.length()).map {
            val o = topArr.getJSONObject(it)
            val uid = o.optString("user_id")
            if (topLengkap) {
                catatLencana(
                    uid,
                    roleGlobal = o.optString("role_global", "member"),
                    tag = o.optString("tag", ""),
                    isDeveloper = o.optBoolean("is_developer", false),
                    devTagStyle = o.optString("dev_tag_style", ""),
                    adminTagStyle = o.optString("admin_tag_style", ""),
                    avatarFrame = o.optString("avatar_frame", ""),
                    levelRank = o.optInt("leader_level_rank", 0),
                    donorRank = o.optInt("leader_donor_rank", 0),
                    giveawayRank = o.optInt("leader_giveaway_rank", 0),
                    premium = if (o.has("premium_aktif")) o.optBoolean("premium_aktif") else null,
                    premiumStyle = if (o.has("premium_tag_style")) o.optString("premium_tag_style") else null,
                )
            }
            ClanContributor(
                userId = uid,
                name = o.optString("name", "Pengguna"),
                avatarUrl = o.optString("avatar_url"),
                totalXp = o.optLong("total_xp"),
                dailyXp = o.optLong("daily_xp"),
                totalDonated = o.optLong("total_donated"),
                dailyDonated = o.optLong("daily_donated"),
                avatarFrame = o.optString("avatar_frame", ""),
                userRole = o.optString("role_global", "member"),
                tag = o.optString("tag", ""),
                isDeveloper = o.optBoolean("is_developer", false),
                devTagStyle = o.optString("dev_tag_style", ""),
                adminTagStyle = o.optString("admin_tag_style", ""),
                levelRank = o.optInt("leader_level_rank", 0),
                donorRank = o.optInt("leader_donor_rank", 0),
                giveawayRank = o.optInt("leader_giveaway_rank", 0),
                premium = if (o.has("premium_aktif")) o.optBoolean("premium_aktif") else null,
                premiumStyle = if (o.has("premium_tag_style")) o.optString("premium_tag_style") else null,
            )
        }.let { daftar ->
            // Backend lama belum mengirim lencana/bingkai kontributor: ambil dari profil publik.
            if (topLengkap) daftar else daftar.map { k -> lengkapiDariProfil(k.userId)?.let { u ->
                k.copy(
                    avatarFrame = u.avatarFrame,
                    userRole = u.role.wire,
                    tag = u.tag,
                    isDeveloper = u.isDeveloper,
                    devTagStyle = u.devTagStyle,
                    adminTagStyle = u.adminTagStyle,
                    levelRank = u.levelRank,
                    donorRank = u.donorRank,
                    giveawayRank = u.giveawayRank,
                    premium = u.premiumUntil > System.currentTimeMillis(),
                    premiumStyle = u.premiumTagStyle,
                )
            } ?: k }
        }
        ClanProfileData(
            clan = c.copy(memberCount = mc),
            memberCount = mc,
            progression = ClanProgression(
                xp = p.optLong("xp"),
                level = p.optInt("level", 1),
                currentLevelXp = p.optLong("current_level_xp"),
                nextLevelXp = p.optLong("next_level_xp"),
                xpToNextLevel = p.optLong("xp_to_next_level"),
                progress = p.optDouble("progress", 0.0).toFloat(),
            ),
            wallet = ClanWalletSummary(
                balance = w.optLong("balance"),
                totalIn = w.optLong("total_in"),
                totalOut = w.optLong("total_out"),
            ),
            topContributors = tops,
            badgeTier = data.optString("badge_tier", "bulat"),
            nextBadgeLevel = if (data.has("next_badge_level") && !data.isNull("next_badge_level")) data.optInt("next_badge_level") else null,
            weeklyXp = data.optLong("weekly_xp", 0),
            weeklyRank = if (data.has("weekly_rank") && !data.isNull("weekly_rank")) data.optInt("weekly_rank") else null,
        )
    }

    suspend fun getConfig(): Result<ClanConfig> = runCatching {
        val d = cloud.clanCall("GET", "/clan/config").getJSONObject("data")
        ClanConfig(
            createCostKyrstal = d.optLong("create_cost_kyrstal", 1000),
            createMinLevel = d.optInt("create_min_level", 20),
            gachaCostSingle = d.optLong("gacha_cost_single", 500),
            gachaCostTen = d.optLong("gacha_cost_ten", 5000),
            pityLegendary = d.optInt("pity_legendary", 50),
            pityMythic = d.optInt("pity_mythic", 100),
            memberSlotPrice = d.optLong("member_slot_price", 5000),
            memberSlotMaxExtra = d.optInt("member_slot_max_extra", 100),
            leaderSlots = d.optInt("leader_slots", 4),
        )
    }

    suspend fun getLevels(clanId: String): Result<ClanLevelData> = runCatching {
        val d = cloud.clanCall("GET", "/clan/$clanId/levels").getJSONObject("data")
        val gArr = d.optJSONArray("groups") ?: JSONArray()
        val groups = (0 until gArr.length()).map { gi ->
            val g = gArr.getJSONObject(gi)
            val lArr = g.optJSONArray("levels") ?: JSONArray()
            val levels = (0 until lArr.length()).map { li ->
                val o = lArr.getJSONObject(li)
                ClanLevelItem(
                    level = o.optInt("level", 1),
                    name = o.optString("name", "Bulat"),
                    badgeTier = o.optString("badge_tier", "bulat"),
                    badgeLabel = o.optString("badge_label", "Bulat"),
                    minXp = o.optLong("min_xp", 0),
                    nextXp = o.optLong("next_xp", 0),
                    maxMembers = o.optInt("max_members", 30),
                    maxVice = o.optInt("max_vice", 1),
                    achieved = o.optBoolean("achieved", false),
                    maxOfficer = o.optInt("max_officer", o.optInt("max_vice", 2)),
                    badgePeringkat = o.optInt("badge_peringkat", 1),
                    maxLeader = o.optInt("max_leader", 4),
                    maxAdmiral = o.optInt("max_admiral", 1),
                )
            }
            ClanLevelGroup(
                badgeTier = g.optString("badge_tier", "bulat"),
                label = g.optString("label", ""),
                from = g.optInt("from", 1),
                to = g.optInt("to", 1),
                levels = levels,
            )
        }
        ClanLevelData(
            currentLevel = d.optInt("current_level", 1),
            xp = d.optLong("xp", 0),
            maxMembers = d.optInt("max_members", 30),
            badgeTier = d.optString("badge_tier", "bulat"),
            badgeLabel = d.optString("badge_label", "Bulat"),
            nextBadgeLevel = if (d.has("next_badge_level") && !d.isNull("next_badge_level")) d.optInt("next_badge_level") else null,
            groups = groups,
        )
    }

    suspend fun joinClan(clanId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/join", JSONObject())
        Unit
    }

    suspend fun requestJoin(clanId: String, message: String = ""): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/request", JSONObject().put("message", message))
        Unit
    }

    suspend fun cancelJoinRequest(requestId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/requests/$requestId/cancel", JSONObject())
        Unit
    }

    suspend fun leaveClan(clanId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/leave", JSONObject())
        Unit
    }

    suspend fun disbandClan(clanId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/disband", JSONObject())
        Unit
    }

    suspend fun getMembers(clanId: String, cursor: String? = null): Result<PagedList<ClanMemberItem>> = runCatching {
        val qs = if (!cursor.isNullOrBlank()) "?limit=30&cursor=${enc(cursor)}" else "?limit=50"
        val data = cloud.clanCall("GET", "/clan/$clanId/members$qs").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        val serverLengkap = arr.length() == 0 || arr.getJSONObject(0).has("role_global")
        val awal = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            val uid = o.optString("user_id")
            if (o.has("avatar_frame") || o.has("dev_tag_style") || o.has("tag")) {
                catatLencana(
                    uid,
                    roleGlobal = o.optString("role_global", "member"),
                    tag = o.optString("tag", ""),
                    isDeveloper = o.optBoolean("is_developer", false),
                    devTagStyle = o.optString("dev_tag_style", ""),
                    adminTagStyle = o.optString("admin_tag_style", ""),
                    avatarFrame = o.optString("avatar_frame", ""),
                    levelRank = o.optInt("leader_level_rank", 0),
                    donorRank = o.optInt("leader_donor_rank", 0),
                    giveawayRank = o.optInt("leader_giveaway_rank", 0),
                    premium = if (o.has("premium_aktif")) o.optBoolean("premium_aktif") else null,
                    premiumStyle = if (o.has("premium_tag_style")) o.optString("premium_tag_style") else null,
                )
            }
            ClanMemberItem(
                userId = uid,
                role = o.optString("role", "member"),
                joinedAt = o.optString("joined_at"),
                name = o.optString("name", "Pengguna"),
                username = o.optStringOrNull("username"),
                avatarUrl = o.optString("avatar_url"),
                online = o.optBoolean("online", false),
                level = o.optInt("level", 1).coerceAtLeast(1),
                publicId = o.optString("public_id", "").takeIf { it != "null" }.orEmpty(),
                avatarFrame = o.optString("avatar_frame", ""),
                userRole = o.optString("role_global", "member"),
                tag = o.optString("tag", ""),
                isDeveloper = o.optBoolean("is_developer", false),
                devTagStyle = o.optString("dev_tag_style", ""),
                adminTagStyle = o.optString("admin_tag_style", ""),
                levelRank = o.optInt("leader_level_rank", 0),
                donorRank = o.optInt("leader_donor_rank", 0),
                giveawayRank = o.optInt("leader_giveaway_rank", 0),
                premium = if (o.has("premium_aktif")) o.optBoolean("premium_aktif") else null,
                premiumStyle = if (o.has("premium_tag_style")) o.optString("premium_tag_style") else null,
            )
        }
        val items = if (serverLengkap) awal else awal.map { m ->
            lengkapiDariProfil(m.userId)?.let { u ->
                m.copy(
                    avatarFrame = u.avatarFrame,
                    userRole = u.role.wire,
                    tag = u.tag,
                    isDeveloper = u.isDeveloper,
                    devTagStyle = u.devTagStyle,
                    adminTagStyle = u.adminTagStyle,
                    levelRank = u.levelRank,
                    donorRank = u.donorRank,
                    giveawayRank = u.giveawayRank,
                    premium = u.premiumUntil > System.currentTimeMillis(),
                    premiumStyle = u.premiumTagStyle,
                )
            } ?: m
        }
        PagedList(items, data.optStringOrNull("next_cursor"))
    }

    /** XP kontribusi per anggota (userId → total XP). */
    suspend fun getContributions(clanId: String): Result<Map<String, Long>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/contributions?limit=50").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).associate {
            val o = arr.getJSONObject(it)
            o.optString("user_id") to o.optLong("total_xp")
        }
    }

    /** XP kontribusi lengkap per anggota (total, minggu ini, hari ini, donasi). */
    suspend fun getContributionsInfo(clanId: String): Result<Map<String, ClanContributionInfo>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/contributions?limit=50").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).associate {
            val o = arr.getJSONObject(it)
            o.optString("user_id") to ClanContributionInfo(
                totalXp = o.optLong("total_xp"),
                weeklyXp = o.optLong("weekly_xp", 0),
                dailyXp = o.optLong("daily_xp", 0),
                totalDonated = o.optLong("total_donated"),
            )
        }
    }

    suspend fun kickMember(clanId: String, userId: String): Result<Boolean> = runCatching {
        val data = cloud.clanCall("POST", "/clan/$clanId/kick", JSONObject().put("user_id", userId)).optJSONObject("data")
        data?.optBoolean("pending", false) ?: false
    }

    suspend fun blacklistUser(clanId: String, userId: String, reason: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/blacklist", JSONObject().put("user_id", userId).put("reason", reason))
        Unit
    }

    suspend fun unblacklistUser(clanId: String, userId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/blacklist/remove", JSONObject().put("user_id", userId))
        Unit
    }

    suspend fun searchUsersForBlacklist(clanId: String, query: String): Result<List<ClanUserSearchItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/blacklist/search?q=${enc(query)}").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanUserSearchItem(
                userId = o.optString("user_id"),
                name = o.optString("name", "Pengguna"),
                username = o.optString("username").ifBlank { null },
                avatarUrl = o.optString("avatar_url"),
                role = o.optString("role").ifBlank { null },
                blacklisted = o.optBoolean("blacklisted", false),
                canBlacklist = o.optBoolean("can_blacklist", false),
            )
        }
    }

    suspend fun getBlacklist(clanId: String): Result<List<ClanBlacklistItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/blacklist").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanBlacklistItem(
                userId = o.optString("user_id"),
                name = o.optString("name", "Pengguna"),
                username = o.optString("username").ifBlank { null },
                avatarUrl = o.optString("avatar_url"),
                reason = o.optString("reason"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun getKickRequests(clanId: String): Result<List<ClanKickRequestItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/kick-requests").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanKickRequestItem(
                id = o.optString("id"),
                requesterId = o.optString("requester_id"),
                requesterName = o.optString("requester_name", "Pengguna"),
                targetId = o.optString("target_id"),
                targetName = o.optString("target_name", "Pengguna"),
                targetAvatar = o.optString("target_avatar"),
                reason = o.optString("reason"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun reviewKickRequest(clanId: String, requestId: String, approve: Boolean): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/kick-requests/$requestId", JSONObject().put("approve", approve))
        Unit
    }

    suspend fun changeRole(clanId: String, userId: String, role: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/members/${enc(userId)}/role", JSONObject().put("role", role))
        Unit
    }

    /** Beli [amount] slot anggota: 5.000 Kyrstal per slot, dipotong dari kas clan oleh server. */
    suspend fun buyMemberSlots(clanId: String, amount: Int): Result<ClanSlotResult> = runCatching {
        val d = cloud.clanCall("POST", "/clan/$clanId/member-slots", JSONObject().put("amount", amount)).getJSONObject("data")
        ClanSlotResult(
            qty = d.optInt("qty", amount),
            cost = d.optLong("cost", 0),
            balance = d.optLong("balance", 0),
            extraMemberSlots = d.optInt("extra_member_slots", 0),
            maxMembers = d.optInt("max_members", 0),
        )
    }

    suspend fun transferLeader(clanId: String, userId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/transfer", JSONObject().put("user_id", userId))
        Unit
    }

    suspend fun getRequests(clanId: String): Result<List<ClanJoinRequestItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/requests?status=pending&limit=30").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanJoinRequestItem(
                id = o.optString("id"),
                userId = o.optString("user_id"),
                name = o.optString("name", "Pengguna"),
                avatarUrl = o.optString("avatar_url"),
                message = o.optString("message"),
                status = o.optString("status"),
                createdAt = o.optString("created_at"),
                username = o.optString("username").ifBlank { null },
            )
        }
    }

    suspend fun decideRequest(clanId: String, requestId: String, approve: Boolean): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/requests/$requestId/decide", JSONObject().put("approve", approve))
        Unit
    }

    suspend fun inviteMember(clanId: String, userId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/invite", JSONObject().put("user_id", userId))
        Unit
    }

    suspend fun getMyInvites(): Result<List<ClanInviteItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/invites/me?limit=30").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            val c = o.optJSONObject("clan")
            val inv = o.optJSONObject("inviter")
            ClanInviteItem(
                id = o.optString("id"),
                clanId = o.optString("clan_id"),
                clanName = c?.optString("name", "Clan") ?: "Clan",
                clanTag = c?.optString("tag", "") ?: "",
                inviterName = inv?.optString("name", "Pengurus") ?: "Pengurus",
                status = o.optString("status"),
                createdAt = o.optString("created_at"),
                expiresAt = o.optString("expires_at"),
            )
        }
    }

    suspend fun respondInvite(inviteId: String, accept: Boolean): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/invites/$inviteId/respond", JSONObject().put("accept", accept))
        Unit
    }

    suspend fun donate(clanId: String, amount: Long, note: String, idemKey: String): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("amount", amount)
            .put("note", note)
            .put("idempotency_key", idemKey)
        cloud.clanCall("POST", "/clan/$clanId/donate", body)
        Unit
    }

    suspend fun getWallet(clanId: String): Result<Pair<ClanWalletSummary, List<ClanLedgerItem>>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/wallet?limit=30").getJSONObject("data")
        val w = data.getJSONObject("wallet")
        val arr = data.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanLedgerItem(
                id = o.optString("id"),
                txType = o.optString("tx_type"),
                amount = o.optLong("amount"),
                actorName = o.optStringOrNull("actor_name"),
                balanceBefore = o.optLong("balance_before"),
                balanceAfter = o.optLong("balance_after"),
                note = o.optString("note"),
                createdAt = o.optString("created_at"),
            )
        }
        ClanWalletSummary(w.optLong("balance"), w.optLong("total_in"), w.optLong("total_out")) to items
    }

    suspend fun spendWallet(clanId: String, amount: Long, note: String, idemKey: String): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("amount", amount)
            .put("note", note)
            .put("idempotency_key", idemKey)
        cloud.clanCall("POST", "/clan/$clanId/wallet/spend", body)
        Unit
    }

    suspend fun getDailyReward(clanId: String): Result<ClanDailyRewardStatus> = runCatching {
        val d = cloud.clanCall("GET", "/clan/$clanId/daily-reward").getJSONObject("data")
        ClanDailyRewardStatus(
            claimDate = d.optString("claim_date"),
            claimed = d.optBoolean("claimed", false),
            clanLevel = d.optInt("clan_level", 1),
            rewardKyrstal = d.optLong("reward_kyrstal", 10),
            rewardXp = d.optLong("reward_xp", 50),
            baseKyrstal = d.optLong("base_kyrstal", 10),
            grade = d.optInt("grade", 0),
            gradeBonusPct = d.optInt("grade_bonus_pct", 0),
            roleBonusPct = d.optInt("role_bonus_pct", 0),
            dailyLimit = d.optLong("daily_limit", 100),
            todayDonated = d.optLong("today_donated", 0),
            totalDonated = d.optLong("total_donated", 0),
            nextGradeThreshold = if (d.has("next_grade_threshold") && !d.isNull("next_grade_threshold")) d.optLong("next_grade_threshold") else null,
            dailyTargetPct = d.optInt("daily_target_pct", 0),
            targetKyrstal = d.optLong("target_kyrstal", 0),
            targetMet = d.optBoolean("target_met", true),
            claimWaitSeconds = d.optLong("claim_wait_seconds", 0),
        )
    }

    suspend fun setDailyTarget(clanId: String, pct: Int): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/daily-target", JSONObject().put("pct", pct))
        Unit
    }

    suspend fun getDonations(clanId: String, filter: String = ""): Result<ClanDonationReport> = runCatching {
        val qs = if (filter.isNotBlank()) "?filter=${enc(filter)}" else ""
        val data = cloud.clanCall("GET", "/clan/$clanId/donations$qs").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanDonationRow(
                userId = o.optString("user_id"),
                name = o.optString("name", "Pengguna"),
                username = o.optStringOrNull("username"),
                avatarUrl = o.optString("avatar_url"),
                role = o.optString("role", "member"),
                grade = o.optInt("grade", 0),
                todayDonated = o.optLong("today_donated"),
                weekDonated = o.optLong("week_donated"),
                totalDonated = o.optLong("total_donated"),
                targetKyrstal = o.optLong("target_kyrstal"),
                targetMet = o.optBoolean("target_met", true),
            )
        }
        ClanDonationReport(data.optInt("daily_target_pct", 0), items)
    }

    suspend fun claimDailyReward(clanId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/daily-reward/claim", JSONObject())
        Unit
    }

    suspend fun getLeaderboard(metric: String, period: String, offset: Int = 0): Result<List<ClanLeaderboardItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/leaderboard?metric=${enc(metric)}&period=${enc(period)}&limit=50&offset=$offset")
            .getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanLeaderboardItem(
                rank = o.optInt("rank"),
                clanId = o.optString("clan_id"),
                name = o.optString("name"),
                tag = o.optString("tag"),
                logoUrl = o.optString("logo_url"),
                bannerUrl = o.optString("banner_url", ""),
                equippedColorHex = o.optString("equipped_color_hex", ""),
                equippedEmblemIcon = o.optString("equipped_emblem_icon", ""),
                level = o.optInt("level", 1),
                totalXp = o.optLong("total_xp"),
                memberCount = o.optInt("member_count"),
                score = o.optLong("score"),
            )
        }
    }

    suspend fun getSeasons(): Result<ClanSeasonInfo?> = runCatching {
        val data = cloud.clanCall("GET", "/clan/seasons").getJSONObject("data")
        data.optJSONObject("active")?.let {
            ClanSeasonInfo(
                id = it.optString("id"),
                name = it.optString("name"),
                startsAt = it.optString("starts_at"),
                endsAt = it.optString("ends_at"),
                status = it.optString("status"),
            )
        }
    }

    suspend fun getCosmetics(clanId: String): Result<List<ClanCosmeticItem>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/cosmetics").getJSONObject("data")
        val arr = data.optJSONArray("catalog") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanCosmeticItem(
                id = o.optString("id"),
                kind = o.optString("kind"),
                name = o.optString("name"),
                description = o.optString("description"),
                assetUrl = o.optString("asset_url"),
                unlockType = o.optString("unlock_type"),
                requiredLevel = o.optInt("required_level", 1),
                priceKyrstal = o.optLong("price_kyrstal", 0),
                owned = o.optBoolean("owned", false),
                equipped = o.optBoolean("equipped", false),
            )
        }
    }

    suspend fun buyCosmetic(clanId: String, cosmeticId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/cosmetics/${enc(cosmeticId)}/buy", JSONObject())
        Unit
    }

    suspend fun equipCosmetic(clanId: String, cosmeticId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/cosmetics/${enc(cosmeticId)}/equip", JSONObject())
        Unit
    }

    suspend fun getChat(clanId: String): Result<Pair<Int, List<ClanChatMsg>>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/chat?limit=40").getJSONObject("data")
        val onlineCount = data.optInt("online_count", 0)
        val arr = data.optJSONArray("items") ?: JSONArray()
        val msgs = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanChatMsg(
                id = o.optString("id"),
                userId = o.optString("user_id"),
                role = o.optString("role", "member"),
                name = o.optString("name", "Pengguna"),
                avatarUrl = o.optString("avatar_url"),
                online = o.optBoolean("online", false),
                body = o.optString("body"),
                createdAt = o.optString("created_at"),
                publicId = o.optString("public_id"),
                userRole = o.optString("user_role", "member"),
                userTag = o.optString("user_tag"),
                isDeveloper = o.optBoolean("is_developer", false),
                devTagStyle = o.optString("dev_tag_style"),
                adminTagStyle = o.optString("admin_tag_style"),
                avatarFrame = o.optString("avatar_frame"),
                replyId = o.optString("reply_id").takeIf { it != "null" }.orEmpty(),
                replyName = o.optString("reply_name"),
                replyPreview = o.optString("reply_preview"),
                edited = o.optBoolean("edited", false),
                replyIsFoto = o.optBoolean("reply_is_foto", false),
            )
        }
        onlineCount to msgs
    }

    suspend fun sendChat(clanId: String, body: String, replyId: String? = null): Result<Unit> = runCatching {
        val j = JSONObject().put("body", body)
        if (!replyId.isNullOrBlank()) j.put("reply_id", replyId)
        cloud.clanCall("POST", "/clan/$clanId/chat", j)
        Unit
    }

    suspend fun editChat(clanId: String, msgId: String, body: String): Result<Unit> = runCatching {
        cloud.clanCall("PATCH", "/clan/$clanId/chat/$msgId", JSONObject().put("body", body))
        Unit
    }

    suspend fun deleteChat(clanId: String, msgId: String): Result<Unit> = runCatching {
        cloud.clanCall("DELETE", "/clan/$clanId/chat/$msgId")
        Unit
    }

    suspend fun muteMember(clanId: String, userId: String, minutes: Int): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/chat/mute", JSONObject().put("user_id", userId).put("minutes", minutes))
        Unit
    }

    suspend fun getInviteCandidates(): Result<List<ClanInviteCandidate>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/invite-candidates").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanInviteCandidate(
                userId = o.optString("user_id"),
                name = o.optString("name", "Pengguna"),
                username = o.optStringOrNull("username"),
                avatarUrl = o.optString("avatar_url"),
            )
        }
    }

    suspend fun getNotifications(): Result<Pair<List<ClanNotificationItem>, Int>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/notifications?limit=30").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanNotificationItem(
                id = o.optString("id"),
                type = o.optString("type"),
                title = o.optString("title"),
                body = o.optString("body"),
                readAt = o.optStringOrNull("read_at"),
                createdAt = o.optString("created_at"),
            )
        }
        items to data.optInt("unread", 0)
    }

    suspend fun markNotificationsRead(): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/notifications/read", JSONObject())
        Unit
    }

    suspend fun getGacha(clanId: String): Result<ClanGachaInfo> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/gacha").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanGachaItem(
                id = o.optString("id"),
                kind = o.optString("kind"),
                name = o.optString("name"),
                description = o.optString("description"),
                rarity = o.optString("rarity", "C"),
                colorHex = o.optString("color_hex", "#8B5CF6"),
                symbol = o.optString("symbol"),
                owned = o.optBoolean("owned", false),
                equipped = o.optBoolean("equipped", false),
                icon = o.optString("icon", ""),
                weight = o.optInt("weight", 1),
                chancePercent = o.optDouble("chance_percent", 0.0),
            )
        }
        val p = data.optJSONObject("pity") ?: JSONObject()
        val hArr = data.optJSONArray("history") ?: JSONArray()
        val history = (0 until hArr.length()).map {
            val o = hArr.getJSONObject(it)
            ClanGachaHistoryItem(
                id = o.optString("id"),
                itemId = o.optString("item_id"),
                itemName = o.optString("item_name", ""),
                kind = o.optString("kind", ""),
                icon = o.optString("icon", ""),
                colorHex = o.optString("color_hex", "#8B5CF6"),
                rarity = o.optString("rarity", "C"),
                isDuplicate = o.optBoolean("is_duplicate", false),
                refundKyrstal = o.optLong("refund_kyrstal", 0),
                createdAt = o.optString("created_at"),
                batchSize = o.optInt("batch_size", 1).coerceAtLeast(1),
                actorName = o.optString("actor_name", ""),
                actorAvatar = o.optString("actor_avatar", ""),
                actorPublicId = o.optString("actor_public_id", "").takeIf { it != "null" }.orEmpty(),
                actorRole = o.optString("actor_role", ""),
            )
        }
        val ratesObj = data.optJSONObject("rates") ?: JSONObject()
        val refundsObj = data.optJSONObject("refunds") ?: JSONObject()
        val costsObj = data.optJSONObject("costs") ?: JSONObject()
        val rates = listOf("C", "R", "E", "L", "M").associateWith { ratesObj.optInt(it, 0) }
        val refunds = listOf("C", "R", "E", "L", "M").associateWith { refundsObj.optLong(it, 0L) }
        ClanGachaInfo(
            items = items,
            pity = ClanGachaPity(
                pullsSinceLegendary = p.optInt("pulls_since_legendary", 0),
                pullsSinceMythic = p.optInt("pulls_since_mythic", 0),
                totalPulls = p.optLong("total_pulls", 0),
            ),
            history = history,
            rates = rates,
            refunds = refunds,
            costSingle = costsObj.optLong("single", 500),
            costTen = costsObj.optLong("ten", 5000),
        )
    }

    suspend fun pullGacha(clanId: String, count: Int): Result<ClanGachaPullResult> = runCatching {
        val data = cloud.clanCall("POST", "/clan/$clanId/gacha/pull", JSONObject().put("count", count)).getJSONObject("data")
        val arr = data.optJSONArray("results") ?: JSONArray()
        val results = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanGachaResultItem(
                itemId = o.optString("item_id"),
                name = o.optString("name"),
                kind = o.optString("kind"),
                rarity = o.optString("rarity", "C"),
                colorHex = o.optString("color_hex", "#8B5CF6"),
                isDuplicate = o.optBoolean("is_duplicate", false),
                refundKyrstal = o.optLong("refund_kyrstal", 0),
                icon = o.optString("icon", ""),
                weight = o.optInt("weight", 1),
            )
        }
        ClanGachaPullResult(
            cost = data.optLong("cost", 0),
            refundTotal = data.optLong("refund_total", 0),
            balanceAfter = data.optLong("balance_after", 0),
            results = results,
        )
    }

    suspend fun equipGachaItem(clanId: String, itemId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/gacha/equip", JSONObject().put("item_id", itemId))
        Unit
    }

    suspend fun getHall(clanId: String): Result<ClanHallData> = runCatching {
        val d = cloud.clanCall("GET", "/clan/$clanId/hall").getJSONObject("data")
        val r = d.optJSONObject("room") ?: JSONObject()
        val vArr = d.optJSONArray("viewers") ?: JSONArray()
        val mArr = d.optJSONArray("messages") ?: JSONArray()
        ClanHallData(
            room = ClanHallRoom(
                animeSlug = r.optString("anime_slug"),
                animeTitle = r.optString("anime_title"),
                episodeSlug = r.optString("episode_slug"),
                episodeTitle = r.optString("episode_title"),
                positionSeconds = r.optDouble("position_seconds", 0.0),
                isPlaying = r.optBoolean("is_playing", false),
                hostId = r.optStringOrNull("host_id"),
                updatedAt = r.optString("updated_at"),
            ),
            serverTime = d.optString("server_time"),
            viewers = (0 until vArr.length()).map {
                val o = vArr.getJSONObject(it)
                ClanHallViewer(o.optString("user_id"), o.optString("name", "Pengguna"), o.optString("avatar_url"))
            },
            messages = (0 until mArr.length()).map {
                val o = mArr.getJSONObject(it)
                ClanHallMessage(
                    id = o.optString("id"),
                    userId = o.optString("user_id"),
                    name = o.optString("name", "Pengguna"),
                    avatarUrl = o.optString("avatar_url"),
                    body = o.optString("body"),
                    createdAt = o.optString("created_at"),
                )
            },
        )
    }

    suspend fun updateHall(
        clanId: String,
        animeSlug: String,
        animeTitle: String,
        episodeSlug: String,
        episodeTitle: String,
        positionSeconds: Double,
        isPlaying: Boolean,
    ): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("anime_slug", animeSlug)
            .put("anime_title", animeTitle)
            .put("episode_slug", episodeSlug)
            .put("episode_title", episodeTitle)
            .put("position_seconds", positionSeconds)
            .put("is_playing", isPlaying)
        cloud.clanCall("POST", "/clan/$clanId/hall/update", body)
        Unit
    }

    suspend fun heartbeatHall(clanId: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/hall/heartbeat", JSONObject())
        Unit
    }

    suspend fun sendHallChat(clanId: String, body: String): Result<Unit> = runCatching {
        cloud.clanCall("POST", "/clan/$clanId/hall/chat", JSONObject().put("body", body))
        Unit
    }

    suspend fun getActivity(
        clanId: String,
        actionType: String = "",
        category: String = "",
        query: String = "",
    ): Result<List<ClanActivityItem>> = runCatching {
        val qs = buildString {
            append("?limit=30")
            if (actionType.isNotBlank()) append("&action_type=${enc(actionType)}")
            if (category.isNotBlank()) append("&category=${enc(category)}")
            if (query.isNotBlank()) append("&q=${enc(query)}")
        }
        val data = cloud.clanCall("GET", "/clan/$clanId/activity$qs").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanActivityItem(
                id = o.optString("id"),
                actionType = o.optString("action_type"),
                actorName = o.optStringOrNull("actor_name"),
                summary = o.optString("summary"),
                createdAt = o.optString("created_at"),
                category = o.optString("category", "umum"),
            )
        }
    }

    suspend fun checkIdentity(clanId: String?, name: String, tag: String): Result<ClanIdentityCheck> = runCatching {
        val qs = buildString {
            append("?name=${enc(name)}&tag=${enc(tag)}")
            if (!clanId.isNullOrBlank()) append("&clan_id=${enc(clanId)}")
        }
        val d = cloud.clanCall("GET", "/clan/identity/check$qs").getJSONObject("data")
        ClanIdentityCheck(
            nameAvailable = d.optBoolean("name_available", true),
            tagAvailable = d.optBoolean("tag_available", true),
            nameReason = d.optStringOrNull("name_reason"),
            tagReason = d.optStringOrNull("tag_reason"),
        )
    }

    suspend fun changeIdentity(clanId: String, name: String? = null, tag: String? = null): Result<ClanSummary> = runCatching {
        val body = JSONObject()
        if (name != null) body.put("name", name)
        if (tag != null) body.put("tag", tag)
        cloud.clanCall("POST", "/clan/$clanId/identity", body)
        val data = cloud.clanCall("GET", "/clan/$clanId").getJSONObject("data")
        parseClan(data.getJSONObject("clan"))
    }

    suspend fun getIdentityReviews(clanId: String): Result<List<ClanIdentityReview>> = runCatching {
        val data = cloud.clanCall("GET", "/clan/$clanId/identity/reviews").getJSONObject("data")
        val arr = data.optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ClanIdentityReview(
                id = o.optString("id"),
                kind = o.optString("kind"),
                oldValue = o.optString("old_value"),
                newValue = o.optString("new_value"),
                status = o.optString("status"),
                costKyrstal = o.optLong("cost_kyrstal"),
                createdAt = o.optString("created_at"),
            )
        }
    }
}

data class ClanKickRequestItem(
    val id: String,
    val requesterId: String,
    val requesterName: String,
    val targetId: String,
    val targetName: String,
    val targetAvatar: String,
    val reason: String,
    val createdAt: String,
)
