package com.example.utils

import android.content.Context
import android.content.SharedPreferences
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
        prefs(context).edit().putInt(KEY_COIN_BALANCE, balance.coerceAtLeast(0)).apply()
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
        prefs(context).edit().putLong(KEY_RUPIAH_BALANCE, balance.coerceAtLeast(0L)).apply()
    }

    // --- Commission ---
    fun getCommissionBalance(context: Context): Long =
        prefs(context).getLong(KEY_COMMISSION_BALANCE, 0L)

    fun setCommissionBalance(context: Context, balance: Long) {
        prefs(context).edit().putLong(KEY_COMMISSION_BALANCE, balance.coerceAtLeast(0L)).apply()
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

    // --- Two-Way Conversion: Coin <-> Rupiah ---
    fun convertCoinsToRupiah(context: Context, coins: Int): String? {
        if (coins < MIN_CONVERT_COINS) return "Minimum konversi $MIN_CONVERT_COINS Koin"
        val curCoins = getCoinBalance(context)
        if (coins > curCoins) return "Saldo koin tidak mencukupi"
        val rupiahGained = coins * COIN_TO_RUPIAH_RATE
        setCoinBalance(context, curCoins - coins)
        setRupiahBalance(context, getRupiahBalance(context) + rupiahGained)
        recordTransaction(
            context = context,
            title = "Konversi $coins Koin -> Rp$rupiahGained",
            amount = -coins,
            bank = "Kurs 1:$COIN_TO_RUPIAH_RATE",
            category = "Konversi",
            currency = "KOIN",
            status = "Berhasil"
        )
        recordTransaction(
            context = context,
            title = "Hasil Konversi dari $coins Koin",
            amount = rupiahGained.toInt(),
            bank = "Kurs 1:$COIN_TO_RUPIAH_RATE",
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
        val coinsGained = (rupiah / COIN_TO_RUPIAH_RATE).toInt()
        if (coinsGained <= 0) return "Nominal terlalu kecil untuk ditukar"
        val usedRp = coinsGained * COIN_TO_RUPIAH_RATE
        setRupiahBalance(context, curRp - usedRp)
        setCoinBalance(context, getCoinBalance(context) + coinsGained)
        recordTransaction(
            context = context,
            title = "Konversi Rp$usedRp -> $coinsGained Koin",
            amount = -usedRp.toInt(),
            bank = "Kurs 1:$COIN_TO_RUPIAH_RATE",
            category = "Konversi",
            currency = "RP",
            status = "Berhasil"
        )
        recordTransaction(
            context = context,
            title = "Hasil Konversi dari Rp$usedRp",
            amount = coinsGained,
            bank = "Kurs 1:$COIN_TO_RUPIAH_RATE",
            category = "Konversi",
            currency = "KOIN",
            status = "Berhasil"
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

    fun todayLabel(): String =
        SimpleDateFormat("dd MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID")).format(Date())
}
