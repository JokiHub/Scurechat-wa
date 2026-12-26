package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.data.FirestoreChatRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CoinTransaction(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Int,
    val dateLabel: String,
    val bank: String = "",
    val category: String = "Transfer / Gift",
    val currency: String = "KOIN",
    val status: String = "Berhasil"
)

data class SavedBankAccount(
    val id: String = UUID.randomUUID().toString(),
    val bankName: String,
    val accountNumber: String,
    val holderName: String
)

data class CommissionRecord(
    val id: String = UUID.randomUUID().toString(),
    val source: String,
    val amountRupiah: Long,
    val dateLabel: String,
    val claimed: Boolean = false
)

data class AdCampaign(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: String, // "Banner" atau "Video"
    val target: String,
    val isActive: Boolean = true
)

data class AdminQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String,
    val status: String = "Menunggu"
)

data class ConversionBonusTier(
    val id: String = UUID.randomUUID().toString(),
    val minRupiah: Long,
    val bonusPercent: Int
)

fun defaultConversionBonusTiers(): List<ConversionBonusTier> = listOf(
    ConversionBonusTier(minRupiah = 25000L, bonusPercent = 5),
    ConversionBonusTier(minRupiah = 50000L, bonusPercent = 10),
    ConversionBonusTier(minRupiah = 100000L, bonusPercent = 15),
    ConversionBonusTier(minRupiah = 250000L, bonusPercent = 25)
)

data class AdminConfig(
    // Komisi & Syarat
    val loginBonusCoins: Int = 10,
    val groupCommissionPerActiveMember: Int = 500,
    val minGroupAgeDays: Int = 60,
    val minGroupTotalMembers: Int = 5000,
    val minGroupActiveMembers: Int = 3000,
    val minGroupActiveDaysPerMonth: Int = 20,
    val pageCommissionPer1000Views: Int = 100,
    val minPageAgeDays: Int = 60,
    val minPageFollowers: Int = 5000,
    // Kontak Support
    val supportEmail: String = "",
    val supportPhone: String = "",
    val supportHours: String = "",
    val supportNotes: String = "",
    // Pengaturan Deposit
    val depositEnabled: Boolean = false,
    val depositBankName: String = "Sinarmas",
    val depositAccountNumber: String = "0018324865",
    val depositAccountHolder: String = "AHMAD MUJIB",
    val depositSupportContact: String = "08137736907 ( WA )",
    // Konversi & Koin
    val rupiahToCoinRate: Long = 12L,
    val coinToRupiahRate: Long = 10L,
    val minSendGiftCoins: Int = 2,
    val conversionBonusTiers: List<ConversionBonusTier> = defaultConversionBonusTiers(),
    // Iklan Teks
    val textAdPricePerDay: Long = 15000L,
    val textAdDailyImpressions: Int = 2000,
    val textAdDiscount1Day: Int = 0,
    val textAdDiscount3Days: Int = 0,
    val textAdDiscount7Days: Int = 5,
    val textAdDiscount14Days: Int = 10,
    val textAdDiscount30Days: Int = 25,
    // Iklan Video
    val videoAdsEnabled: Boolean = true,
    val videoAdPricePerDay: Long = 35000L,
    // Promosi Grup / Halaman
    val groupPromoEnabled: Boolean = true,
    val groupPromoRequireApproval: Boolean = true,
    val groupPromoPricePerDay: Long = 15000L,
    val groupPromoMaxSlots: Int = 4,
    val groupPromoDiscount1Day: Int = 0,
    val groupPromoDiscount3Days: Int = 0,
    val groupPromoDiscount7Days: Int = 5,
    val groupPromoDiscount14Days: Int = 10,
    val groupPromoDiscount30Days: Int = 25
)

data class AdminFinanceQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val type: String, // "Deposit" | "Penarikan"
    val amountRupiah: Long,
    val status: String = "Menunggu", // "Menunggu" | "Disetujui" | "Ditolak"
    val dateLabel: String = ""
)

data class AdminAdQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val adType: String, // "Teks" | "Video" | "Promosi Grup/FP"
    val target: String,
    val dailyBudget: Long = 0L,
    val status: String = "Menunggu", // "Menunggu" | "Disetujui" | "Ditolak"
    val isActive: Boolean = true,
    val dateLabel: String = ""
)

data class MemberItem(
    val name: String,
    val role: String = "Anggota" // "Pemilik", "Moderator", "Anggota"
)

object CuitCuitFeatureStore {
    private const val PREF_NAME = "cuitcuit_features_store"

    private const val KEY_LOGGED_IN = "auth_logged_in"
    private const val KEY_AUTH_METHOD = "auth_method"
    private const val KEY_AUTH_IDENTIFIER = "auth_identifier"

    private const val KEY_COIN_BALANCE = "wallet_coin_balance"
    private const val KEY_RUPIAH_BALANCE = "wallet_rupiah_balance"
    private const val KEY_COMMISSION_BALANCE = "wallet_commission_balance"
    private const val KEY_SAVED_ACCOUNTS_JSON = "wallet_saved_accounts_json"
    private const val KEY_COMMISSIONS_JSON = "wallet_commissions_json"
    private const val KEY_SELECTED_BANK = "wallet_selected_bank"
    private const val KEY_TX_JSON = "wallet_transactions_json"

    private const val KEY_PLAN = "account_upgrade_plan"
    private const val KEY_ADS_JSON = "ads_campaigns_json"
    private const val KEY_VIDEO_ADS_ENABLED = "admin_video_ads_enabled"
    private const val KEY_ADMIN_QUEUE_JSON = "admin_queue_json"
    private const val KEY_ADMIN_CONFIG_JSON = "admin_config_json"
    private const val KEY_ADMIN_FINANCE_QUEUE_JSON = "admin_finance_queue_json"
    private const val KEY_ADMIN_AD_QUEUE_JSON = "admin_ad_queue_json"
    private const val KEY_LAST_ADMIN_EMAIL = "admin_last_test_email"

    val supportedBanks = listOf("BCA", "BRI", "BNI", "Mandiri", "BSI", "SeaBank", "DANA", "GoPay", "OVO")
    const val MAX_SAVED_ACCOUNTS = 5
    const val COIN_TO_RUPIAH_RATE = 10L // 1 Koin = Rp10
    const val MIN_CONVERT_COINS = 100
    const val MIN_CONVERT_RUPIAH = 1000L
    const val MIN_WITHDRAW_RUPIAH = 50000L
    const val WITHDRAW_ADMIN_FEE = 2500L
    const val DEPOSIT_TEMPORARILY_DISABLED = true
    val upgradePlans = listOf(
        Triple("Gratis", "Rp0 / bulan", "Chat terenkripsi, status, panggilan 1-on-1"),
        Triple("CuitCuit Plus", "Rp29.000 / bulan", "Tema eksklusif, RBT kustom, backup Drive prioritas"),
        Triple("CuitCuit Pro", "Rp79.000 / bulan", "Badge bisnis, promosi FP/Grup, kuota iklan video")
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun getRepository(context: Context): FirestoreChatRepository? {
        return runCatching {
            val dbIdRes = context.resources.getIdentifier("firestore_database_id", "string", context.packageName)
            val dbId = if (dbIdRes != 0) context.getString(dbIdRes) else "cuitcuit-db"
            val db = FirebaseFirestore.getInstance(dbId)
            FirestoreChatRepository(db)
        }.getOrNull()
    }

    private fun syncToDb(context: Context, block: suspend (FirestoreChatRepository) -> Unit) {
        val repo = getRepository(context) ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { block(repo) }
        }
    }

    // --- Auth Session ---
    fun isLoggedIn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOGGED_IN, false) // Default false agar selalu mulai dari layar login akun riil

    fun setAuthSession(context: Context, loggedIn: Boolean, method: String = "", identifier: String = "") {
        prefs(context).edit()
            .putBoolean(KEY_LOGGED_IN, loggedIn)
            .putString(KEY_AUTH_METHOD, method)
            .putString(KEY_AUTH_IDENTIFIER, identifier)
            .apply()
    }

    // --- Wallet & Coins ---
    fun getCoinBalance(context: Context): Int =
        prefs(context).getInt(KEY_COIN_BALANCE, 0)

    fun setCoinBalance(context: Context, balance: Int) {
        val coerced = balance.coerceAtLeast(0)
        prefs(context).edit().putInt(KEY_COIN_BALANCE, coerced).apply()
        syncToDb(context) { repo ->
            repo.saveWalletDataToDb(coerced, getRupiahBalance(context), getCommissionBalance(context))
        }
    }

    fun getSelectedBank(context: Context): String =
        prefs(context).getString(KEY_SELECTED_BANK, "BCA") ?: "BCA"

    fun setSelectedBank(context: Context, bank: String) {
        prefs(context).edit().putString(KEY_SELECTED_BANK, bank).apply()
    }

    fun loadTransactions(context: Context): List<CoinTransaction> {
        val raw = prefs(context).getString(KEY_TX_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CoinTransaction(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Transaksi"),
                            amount = o.optInt("amount", 0),
                            dateLabel = o.optString("dateLabel", todayLabel()),
                            bank = o.optString("bank", ""),
                            category = o.optString("category", "Transfer / Gift"),
                            currency = o.optString("currency", "KOIN"),
                            status = o.optString("status", "Berhasil")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveTransactions(context: Context, list: List<CoinTransaction>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("amount", t.amount)
                    put("dateLabel", t.dateLabel)
                    put("bank", t.bank)
                    put("category", t.category)
                    put("currency", t.currency)
                    put("status", t.status)
                }
            )
        }
        prefs(context).edit().putString(KEY_TX_JSON, arr.toString()).apply()
        syncToDb(context) { repo ->
            repo.saveTransactionsToDb(list)
        }
    }

    fun recordTransaction(
        context: Context,
        title: String,
        amount: Int,
        bank: String = "Dompet",
        category: String = "Transfer / Gift",
        currency: String = "KOIN",
        status: String = "Berhasil"
    ): Int {
        val newBalance = if (currency == "KOIN") {
            (getCoinBalance(context) + amount).coerceAtLeast(0).also { setCoinBalance(context, it) }
        } else {
            getCoinBalance(context)
        }
        val current = loadTransactions(context)
        saveTransactions(
            context,
            listOf(
                CoinTransaction(
                    title = title,
                    amount = amount,
                    dateLabel = todayLabel(),
                    bank = bank,
                    category = category,
                    currency = currency,
                    status = status
                )
            ) + current
        )
        return newBalance
    }

    // --- Rupiah Balance ---
    fun getRupiahBalance(context: Context): Long =
        prefs(context).getLong(KEY_RUPIAH_BALANCE, 0L)

    fun setRupiahBalance(context: Context, balance: Long) {
        val coerced = balance.coerceAtLeast(0L)
        prefs(context).edit().putLong(KEY_RUPIAH_BALANCE, coerced).apply()
        syncToDb(context) { repo ->
            repo.saveWalletDataToDb(getCoinBalance(context), coerced, getCommissionBalance(context))
        }
    }

    // --- Commission ---
    fun getCommissionBalance(context: Context): Long =
        prefs(context).getLong(KEY_COMMISSION_BALANCE, 0L)

    fun setCommissionBalance(context: Context, balance: Long) {
        val coerced = balance.coerceAtLeast(0L)
        prefs(context).edit().putLong(KEY_COMMISSION_BALANCE, coerced).apply()
        syncToDb(context) { repo ->
            repo.saveWalletDataToDb(getCoinBalance(context), getRupiahBalance(context), coerced)
        }
    }

    fun loadCommissions(context: Context): List<CommissionRecord> {
        val raw = prefs(context).getString(KEY_COMMISSIONS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CommissionRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            source = o.optString("source", "Referral"),
                            amountRupiah = o.optLong("amountRupiah", 0L),
                            dateLabel = o.optString("dateLabel", todayLabel()),
                            claimed = o.optBoolean("claimed", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCommissions(context: Context, list: List<CommissionRecord>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("source", c.source)
                    put("amountRupiah", c.amountRupiah)
                    put("dateLabel", c.dateLabel)
                    put("claimed", c.claimed)
                }
            )
        }
        prefs(context).edit().putString(KEY_COMMISSIONS_JSON, arr.toString()).apply()
        syncToDb(context) { repo ->
            repo.saveCommissionsToDb(list)
        }
    }

    fun claimCommissionToRupiah(context: Context): Long {
        val comm = getCommissionBalance(context)
        if (comm <= 0L) return 0L
        val newRp = getRupiahBalance(context) + comm
        setRupiahBalance(context, newRp)
        setCommissionBalance(context, 0L)
        val updatedList = loadCommissions(context).map { it.copy(claimed = true) }
        saveCommissions(context, updatedList)
        recordTransaction(
            context = context,
            title = "Klaim Komisi ke Saldo Utama",
            amount = comm.toInt(),
            bank = "Komisi",
            category = "Komisi",
            currency = "RP",
            status = "Berhasil"
        )
        return comm
    }

    // --- Saved Bank Accounts (Max 5) ---
    fun loadSavedAccounts(context: Context): List<SavedBankAccount> {
        val raw = prefs(context).getString(KEY_SAVED_ACCOUNTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SavedBankAccount(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            bankName = o.optString("bankName", "BCA"),
                            accountNumber = o.optString("accountNumber", ""),
                            holderName = o.optString("holderName", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSavedAccounts(context: Context, list: List<SavedBankAccount>) {
        val arr = JSONArray()
        list.take(MAX_SAVED_ACCOUNTS).forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("bankName", a.bankName)
                    put("accountNumber", a.accountNumber)
                    put("holderName", a.holderName)
                }
            )
        }
        prefs(context).edit().putString(KEY_SAVED_ACCOUNTS_JSON, arr.toString()).apply()
        syncToDb(context) { repo ->
            repo.saveSavedAccountsToDb(list)
        }
    }

    fun addSavedAccount(context: Context, bankName: String, number: String, holder: String): Boolean {
        val list = loadSavedAccounts(context)
        if (list.size >= MAX_SAVED_ACCOUNTS) return false
        val newItem = SavedBankAccount(
            bankName = bankName.trim(),
            accountNumber = number.trim(),
            holderName = holder.trim()
        )
        saveSavedAccounts(context, list + newItem)
        setSelectedBank(context, bankName.trim())
        return true
    }

    fun deleteSavedAccount(context: Context, id: String) {
        saveSavedAccounts(context, loadSavedAccounts(context).filterNot { it.id == id })
    }

    // --- Two-Way Conversion: Coin <-> Rupiah (uses live AdminConfig rates & bonus tiers) ---
    fun getConversionBonusPercent(config: AdminConfig, rupiah: Long): Int {
        return config.conversionBonusTiers
            .filter { it.minRupiah > 0L && rupiah >= it.minRupiah }
            .maxByOrNull { it.minRupiah }
            ?.bonusPercent
            ?.coerceIn(0, 100)
            ?: 0
    }

    fun convertCoinsToRupiah(context: Context, coins: Int): String? {
        if (coins < MIN_CONVERT_COINS) return "Minimum konversi $MIN_CONVERT_COINS Koin"
        val curCoins = getCoinBalance(context)
        if (coins > curCoins) return "Saldo koin tidak mencukupi"
        val rate = loadAdminConfig(context).coinToRupiahRate.coerceAtLeast(1L)
        val rupiahGained = coins * rate
        setCoinBalance(context, curCoins - coins)
        setRupiahBalance(context, getRupiahBalance(context) + rupiahGained)
        recordTransaction(
            context = context,
            title = "Konversi $coins Koin -> Rp$rupiahGained",
            amount = -coins,
            bank = "Kurs 1:$rate",
            category = "Konversi",
            currency = "KOIN",
            status = "Berhasil"
        )
        recordTransaction(
            context = context,
            title = "Hasil Konversi dari $coins Koin",
            amount = rupiahGained.toInt(),
            bank = "Kurs 1:$rate",
            category = "Konversi",
            currency = "RP",
            status = "Berhasil"
        )
        return null
    }

    fun convertRupiahToCoins(context: Context, rupiah: Long): String? {
        if (rupiah < MIN_CONVERT_RUPIAH) return "Minimum konversi Rp$MIN_CONVERT_RUPIAH"
        val curRp = getRupiahBalance(context)
        if (rupiah > curRp) return "Saldo Rupiah tidak mencukupi"
        val config = loadAdminConfig(context)
        val rate = config.rupiahToCoinRate.coerceAtLeast(1L)
        val baseCoins = (rupiah / rate).toInt()
        if (baseCoins <= 0) return "Nominal terlalu kecil untuk ditukar"
        val usedRp = baseCoins * rate
        val bonusPct = getConversionBonusPercent(config, usedRp)
        val bonusCoins = (baseCoins * bonusPct) / 100
        val totalCoins = baseCoins + bonusCoins
        setRupiahBalance(context, curRp - usedRp)
        setCoinBalance(context, getCoinBalance(context) + totalCoins)
        val bonusSuffix = if (bonusCoins > 0) " (+$bonusCoins bonus $bonusPct%)" else ""
        recordTransaction(
            context = context,
            title = "Konversi Rp$usedRp -> $totalCoins Koin$bonusSuffix",
            amount = -usedRp.toInt(),
            bank = "Kurs Rp$rate/Koin",
            category = "Konversi",
            currency = "RP",
            status = "Berhasil"
        )
        recordTransaction(
            context = context,
            title = "Hasil Konversi dari Rp$usedRp$bonusSuffix",
            amount = totalCoins,
            bank = "Kurs Rp$rate/Koin",
            category = "Konversi",
            currency = "KOIN",
            status = "Berhasil"
        )
        return null
    }

    // --- Deposit Rupiah Request (queued for Admin approval) ---
    fun requestDeposit(context: Context, amountRp: Long, senderNote: String = ""): String? {
        val config = loadAdminConfig(context)
        if (!config.depositEnabled) return "Layanan deposit sedang dinonaktifkan admin"
        if (amountRp < 10000L) return "Minimum deposit Rp10.000"
        val financeQueue = loadAdminFinanceQueue(context)
        saveAdminFinanceQueue(
            context,
            listOf(
                AdminFinanceQueueItem(
                    title = "Deposit ke ${config.depositBankName} (${config.depositAccountNumber})",
                    subtitle = senderNote.ifBlank { "Menunggu konfirmasi transfer" },
                    type = "Deposit",
                    amountRupiah = amountRp,
                    status = "Menunggu",
                    dateLabel = todayLabel()
                )
            ) + financeQueue
        )
        recordTransaction(
            context = context,
            title = "Pengajuan Deposit ${formatRupiah(amountRp)}",
            amount = amountRp.toInt(),
            bank = config.depositBankName,
            category = "Deposit",
            currency = "RP",
            status = "Menunggu"
        )
        return null
    }

    // --- Withdraw Rupiah ---
    fun requestWithdraw(context: Context, amountRp: Long, account: SavedBankAccount): String? {
        if (amountRp < MIN_WITHDRAW_RUPIAH) return "Minimum penarikan Rp$MIN_WITHDRAW_RUPIAH"
        val totalDeduct = amountRp + WITHDRAW_ADMIN_FEE
        val curRp = getRupiahBalance(context)
        if (totalDeduct > curRp) {
            return "Saldo tidak mencukupi (termasuk biaya admin Rp$WITHDRAW_ADMIN_FEE)"
        }
        setRupiahBalance(context, curRp - totalDeduct)
        recordTransaction(
            context = context,
            title = "Penarikan ke ${account.bankName} (${account.accountNumber})",
            amount = -amountRp.toInt(),
            bank = "${account.bankName} • Admin Rp$WITHDRAW_ADMIN_FEE",
            category = "Penarikan",
            currency = "RP",
            status = "Menunggu"
        )
        val queue = loadAdminQueue(context)
        saveAdminQueue(
            context,
            listOf(
                AdminQueueItem(
                    title = "Penarikan Rp$amountRp - ${account.bankName} (${account.holderName})",
                    category = "Keuangan",
                    status = "Menunggu"
                )
            ) + queue
        )
        val financeQueue = loadAdminFinanceQueue(context)
        saveAdminFinanceQueue(
            context,
            listOf(
                AdminFinanceQueueItem(
                    title = "Penarikan ke ${account.bankName} (${account.accountNumber})",
                    subtitle = account.holderName,
                    type = "Penarikan",
                    amountRupiah = amountRp,
                    status = "Menunggu",
                    dateLabel = todayLabel()
                )
            ) + financeQueue
        )
        return null
    }

    fun formatRupiah(amount: Long): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = "%,d".format(absVal).replace(",", ".")
        return if (amount < 0) "-Rp$formatted" else "Rp$formatted"
    }

    // --- Upgrade Plan & Ads ---
    fun getAccountPlan(context: Context): String =
        prefs(context).getString(KEY_PLAN, "Gratis") ?: "Gratis"

    fun setAccountPlan(context: Context, plan: String) {
        prefs(context).edit().putString(KEY_PLAN, plan).apply()
    }

    fun loadAds(context: Context): List<AdCampaign> {
        val raw = prefs(context).getString(KEY_ADS_JSON, null) ?: return listOf(
            AdCampaign(title = "Promo Komunitas CuitCuit", type = "Banner", target = "Beranda & Direktori", isActive = true),
            AdCampaign(title = "Video Highlight Keamanan E2EE", type = "Video", target = "Tab Status & FP", isActive = false)
        ).also { saveAds(context, it) }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AdCampaign(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Kampanye"),
                            type = o.optString("type", "Banner"),
                            target = o.optString("target", "Semua Pengguna"),
                            isActive = o.optBoolean("isActive", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAds(context: Context, list: List<AdCampaign>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("type", a.type)
                    put("target", a.target)
                    put("isActive", a.isActive)
                }
            )
        }
        prefs(context).edit().putString(KEY_ADS_JSON, arr.toString()).apply()
        syncToDb(context) { repo ->
            repo.saveAdsToDb(list)
        }
    }

    // --- Admin & Operational ---
    fun isVideoAdsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VIDEO_ADS_ENABLED, true)

    fun setVideoAdsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIDEO_ADS_ENABLED, enabled).apply()
    }

    fun loadAdminQueue(context: Context): List<AdminQueueItem> {
        val raw = prefs(context).getString(KEY_ADMIN_QUEUE_JSON, null) ?: return listOf(
            AdminQueueItem(title = "Verifikasi FP Info Keamanan", category = "Fanpage", status = "Menunggu"),
            AdminQueueItem(title = "Review Iklan Banner Komunitas", category = "Iklan", status = "Menunggu"),
            AdminQueueItem(title = "Penarikan Koin BCA #CC-104", category = "Keuangan", status = "Menunggu")
        ).also { saveAdminQueue(context, it) }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AdminQueueItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Tugas"),
                            category = o.optString("category", "Sistem"),
                            status = o.optString("status", "Menunggu")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAdminQueue(context: Context, list: List<AdminQueueItem>) {
        val arr = JSONArray()
        list.forEach { q ->
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("title", q.title)
                    put("category", q.category)
                    put("status", q.status)
                }
            )
        }
        prefs(context).edit().putString(KEY_ADMIN_QUEUE_JSON, arr.toString()).apply()
    }

    fun getLastAdminEmailLog(context: Context): String =
        prefs(context).getString(KEY_LAST_ADMIN_EMAIL, "Belum ada pengujian email") ?: "Belum ada pengujian email"

    fun setLastAdminEmailLog(context: Context, log: String) {
        prefs(context).edit().putString(KEY_LAST_ADMIN_EMAIL, log).apply()
    }

    fun loadAdminConfig(context: Context): AdminConfig {
        val raw = prefs(context).getString(KEY_ADMIN_CONFIG_JSON, null) ?: return AdminConfig()
        return runCatching {
            val o = JSONObject(raw)
            val tiers = o.optJSONArray("conversionBonusTiers")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val t = arr.optJSONObject(i) ?: continue
                        add(
                            ConversionBonusTier(
                                id = t.optString("id", UUID.randomUUID().toString()),
                                minRupiah = t.optLong("minRupiah", 0L),
                                bonusPercent = t.optInt("bonusPercent", 0)
                            )
                        )
                    }
                }
            } ?: defaultConversionBonusTiers()

            AdminConfig(
                loginBonusCoins = o.optInt("loginBonusCoins", 10),
                groupCommissionPerActiveMember = o.optInt("groupCommissionPerActiveMember", 500),
                minGroupAgeDays = o.optInt("minGroupAgeDays", 60),
                minGroupTotalMembers = o.optInt("minGroupTotalMembers", 5000),
                minGroupActiveMembers = o.optInt("minGroupActiveMembers", 3000),
                minGroupActiveDaysPerMonth = o.optInt("minGroupActiveDaysPerMonth", 20),
                pageCommissionPer1000Views = o.optInt("pageCommissionPer1000Views", 100),
                minPageAgeDays = o.optInt("minPageAgeDays", 60),
                minPageFollowers = o.optInt("minPageFollowers", 5000),
                supportEmail = o.optString("supportEmail", ""),
                supportPhone = o.optString("supportPhone", ""),
                supportHours = o.optString("supportHours", ""),
                supportNotes = o.optString("supportNotes", ""),
                depositEnabled = o.optBoolean("depositEnabled", false),
                depositBankName = o.optString("depositBankName", "Sinarmas"),
                depositAccountNumber = o.optString("depositAccountNumber", "0018324865"),
                depositAccountHolder = o.optString("depositAccountHolder", "AHMAD MUJIB"),
                depositSupportContact = o.optString("depositSupportContact", "08137736907 ( WA )"),
                rupiahToCoinRate = o.optLong("rupiahToCoinRate", 12L),
                coinToRupiahRate = o.optLong("coinToRupiahRate", 10L),
                minSendGiftCoins = o.optInt("minSendGiftCoins", 2),
                conversionBonusTiers = tiers,
                textAdPricePerDay = o.optLong("textAdPricePerDay", 15000L),
                textAdDailyImpressions = o.optInt("textAdDailyImpressions", 2000),
                textAdDiscount1Day = o.optInt("textAdDiscount1Day", 0),
                textAdDiscount3Days = o.optInt("textAdDiscount3Days", 0),
                textAdDiscount7Days = o.optInt("textAdDiscount7Days", 5),
                textAdDiscount14Days = o.optInt("textAdDiscount14Days", 10),
                textAdDiscount30Days = o.optInt("textAdDiscount30Days", 25),
                videoAdsEnabled = o.optBoolean("videoAdsEnabled", isVideoAdsEnabled(context)),
                videoAdPricePerDay = o.optLong("videoAdPricePerDay", 35000L),
                groupPromoEnabled = o.optBoolean("groupPromoEnabled", true),
                groupPromoRequireApproval = o.optBoolean("groupPromoRequireApproval", true),
                groupPromoPricePerDay = o.optLong("groupPromoPricePerDay", 15000L),
                groupPromoMaxSlots = o.optInt("groupPromoMaxSlots", 4).coerceIn(1, 20),
                groupPromoDiscount1Day = o.optInt("groupPromoDiscount1Day", 0),
                groupPromoDiscount3Days = o.optInt("groupPromoDiscount3Days", 0),
                groupPromoDiscount7Days = o.optInt("groupPromoDiscount7Days", 5),
                groupPromoDiscount14Days = o.optInt("groupPromoDiscount14Days", 10),
                groupPromoDiscount30Days = o.optInt("groupPromoDiscount30Days", 25)
            )
        }.getOrDefault(AdminConfig())
    }

    fun saveAdminConfig(context: Context, config: AdminConfig) {
        val tiersArr = JSONArray()
        config.conversionBonusTiers.forEach { tier ->
            tiersArr.put(
                JSONObject().apply {
                    put("id", tier.id)
                    put("minRupiah", tier.minRupiah)
                    put("bonusPercent", tier.bonusPercent)
                }
            )
        }
        val obj = JSONObject().apply {
            put("loginBonusCoins", config.loginBonusCoins)
            put("groupCommissionPerActiveMember", config.groupCommissionPerActiveMember)
            put("minGroupAgeDays", config.minGroupAgeDays)
            put("minGroupTotalMembers", config.minGroupTotalMembers)
            put("minGroupActiveMembers", config.minGroupActiveMembers)
            put("minGroupActiveDaysPerMonth", config.minGroupActiveDaysPerMonth.coerceIn(1, 30))
            put("pageCommissionPer1000Views", config.pageCommissionPer1000Views)
            put("minPageAgeDays", config.minPageAgeDays)
            put("minPageFollowers", config.minPageFollowers)
            put("supportEmail", config.supportEmail.trim())
            put("supportPhone", config.supportPhone.trim())
            put("supportHours", config.supportHours.trim())
            put("supportNotes", config.supportNotes.trim())
            put("depositEnabled", config.depositEnabled)
            put("depositBankName", config.depositBankName.trim())
            put("depositAccountNumber", config.depositAccountNumber.trim())
            put("depositAccountHolder", config.depositAccountHolder.trim())
            put("depositSupportContact", config.depositSupportContact.trim())
            put("rupiahToCoinRate", config.rupiahToCoinRate)
            put("coinToRupiahRate", config.coinToRupiahRate)
            put("minSendGiftCoins", config.minSendGiftCoins)
            put("conversionBonusTiers", tiersArr)
            put("textAdPricePerDay", config.textAdPricePerDay)
            put("textAdDailyImpressions", config.textAdDailyImpressions)
            put("textAdDiscount1Day", config.textAdDiscount1Day.coerceIn(0, 100))
            put("textAdDiscount3Days", config.textAdDiscount3Days.coerceIn(0, 100))
            put("textAdDiscount7Days", config.textAdDiscount7Days.coerceIn(0, 100))
            put("textAdDiscount14Days", config.textAdDiscount14Days.coerceIn(0, 100))
            put("textAdDiscount30Days", config.textAdDiscount30Days.coerceIn(0, 100))
            put("videoAdsEnabled", config.videoAdsEnabled)
            put("videoAdPricePerDay", config.videoAdPricePerDay)
            put("groupPromoEnabled", config.groupPromoEnabled)
            put("groupPromoRequireApproval", config.groupPromoRequireApproval)
            put("groupPromoPricePerDay", config.groupPromoPricePerDay)
            put("groupPromoMaxSlots", config.groupPromoMaxSlots.coerceIn(1, 20))
            put("groupPromoDiscount1Day", config.groupPromoDiscount1Day.coerceIn(0, 100))
            put("groupPromoDiscount3Days", config.groupPromoDiscount3Days.coerceIn(0, 100))
            put("groupPromoDiscount7Days", config.groupPromoDiscount7Days.coerceIn(0, 100))
            put("groupPromoDiscount14Days", config.groupPromoDiscount14Days.coerceIn(0, 100))
            put("groupPromoDiscount30Days", config.groupPromoDiscount30Days.coerceIn(0, 100))
        }
        prefs(context).edit()
            .putString(KEY_ADMIN_CONFIG_JSON, obj.toString())
            .putBoolean(KEY_VIDEO_ADS_ENABLED, config.videoAdsEnabled)
            .apply()
    }

    fun loadAdminFinanceQueue(context: Context): List<AdminFinanceQueueItem> {
        val raw = prefs(context).getString(KEY_ADMIN_FINANCE_QUEUE_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AdminFinanceQueueItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Permintaan"),
                            subtitle = o.optString("subtitle", ""),
                            type = o.optString("type", "Penarikan"),
                            amountRupiah = o.optLong("amountRupiah", 0L),
                            status = o.optString("status", "Menunggu"),
                            dateLabel = o.optString("dateLabel", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAdminFinanceQueue(context: Context, list: List<AdminFinanceQueueItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("type", item.type)
                    put("amountRupiah", item.amountRupiah)
                    put("status", item.status)
                    put("dateLabel", item.dateLabel)
                }
            )
        }
        prefs(context).edit().putString(KEY_ADMIN_FINANCE_QUEUE_JSON, arr.toString()).apply()
    }

    fun loadAdminAdQueue(context: Context): List<AdminAdQueueItem> {
        val raw = prefs(context).getString(KEY_ADMIN_AD_QUEUE_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AdminAdQueueItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Kampanye"),
                            adType = o.optString("adType", "Teks"),
                            target = o.optString("target", "Beranda"),
                            dailyBudget = o.optLong("dailyBudget", 0L),
                            status = o.optString("status", "Menunggu"),
                            isActive = o.optBoolean("isActive", true),
                            dateLabel = o.optString("dateLabel", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAdminAdQueue(context: Context, list: List<AdminAdQueueItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("adType", item.adType)
                    put("target", item.target)
                    put("dailyBudget", item.dailyBudget)
                    put("status", item.status)
                    put("isActive", item.isActive)
                    put("dateLabel", item.dateLabel)
                }
            )
        }
        prefs(context).edit().putString(KEY_ADMIN_AD_QUEUE_JSON, arr.toString()).apply()
    }

    fun formatDots(value: Int): String = "%,d".format(value).replace(",", ".")

    fun formatRupiahSpaced(amount: Long): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = "%,d".format(absVal).replace(",", ".")
        return if (amount < 0) "-Rp $formatted" else "Rp $formatted"
    }

    fun todayLabel(): String =
        SimpleDateFormat("dd MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID")).format(Date())
}
