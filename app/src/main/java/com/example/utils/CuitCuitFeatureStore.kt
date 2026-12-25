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
    val bank: String = ""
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
    private const val KEY_SELECTED_BANK = "wallet_selected_bank"
    private const val KEY_TX_JSON = "wallet_transactions_json"

    private const val KEY_PLAN = "account_upgrade_plan"
    private const val KEY_ADS_JSON = "ads_campaigns_json"
    private const val KEY_VIDEO_ADS_ENABLED = "admin_video_ads_enabled"
    private const val KEY_ADMIN_QUEUE_JSON = "admin_queue_json"
    private const val KEY_LAST_ADMIN_EMAIL = "admin_last_test_email"

    val supportedBanks = listOf("BCA", "BRI", "BNI", "Mandiri", "BSI", "SeaBank")
    val upgradePlans = listOf(
        Triple("Gratis", "Rp0 / bulan", "Chat terenkripsi, status, panggilan 1-on-1"),
        Triple("CuitCuit Plus", "Rp29.000 / bulan", "Tema eksklusif, RBT kustom, backup Drive prioritas"),
        Triple("CuitCuit Pro", "Rp79.000 / bulan", "Badge bisnis, promosi FP/Grup, kuota iklan video")
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // --- Auth Session ---
    fun isLoggedIn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOGGED_IN, true) // Default true agar langsung masuk demo, bisa logout kapan saja

    fun setAuthSession(context: Context, loggedIn: Boolean, method: String = "", identifier: String = "") {
        prefs(context).edit()
            .putBoolean(KEY_LOGGED_IN, loggedIn)
            .putString(KEY_AUTH_METHOD, method)
            .putString(KEY_AUTH_IDENTIFIER, identifier)
            .apply()
    }

    // --- Wallet & Coins ---
    fun getCoinBalance(context: Context): Int =
        prefs(context).getInt(KEY_COIN_BALANCE, 12500)

    fun setCoinBalance(context: Context, balance: Int) {
        prefs(context).edit().putInt(KEY_COIN_BALANCE, balance.coerceAtLeast(0)).apply()
    }

    fun getSelectedBank(context: Context): String =
        prefs(context).getString(KEY_SELECTED_BANK, "BCA") ?: "BCA"

    fun setSelectedBank(context: Context, bank: String) {
        prefs(context).edit().putString(KEY_SELECTED_BANK, bank).apply()
    }

    fun loadTransactions(context: Context): List<CoinTransaction> {
        val raw = prefs(context).getString(KEY_TX_JSON, null) ?: return listOf(
            CoinTransaction(title = "Bonus Pendaftaran", amount = 10000, dateLabel = "24 Des 2026", bank = "Sistem"),
            CoinTransaction(title = "Top-Up Koin", amount = 5000, dateLabel = "25 Des 2026", bank = "BCA"),
            CoinTransaction(title = "Hadiah ke Komunitas", amount = -2500, dateLabel = "25 Des 2026", bank = "Dompet")
        ).also { saveTransactions(context, it) }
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
                            bank = o.optString("bank", "")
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
                }
            )
        }
        prefs(context).edit().putString(KEY_TX_JSON, arr.toString()).apply()
    }

    fun recordTransaction(context: Context, title: String, amount: Int, bank: String = "Dompet"): Int {
        val newBalance = (getCoinBalance(context) + amount).coerceAtLeast(0)
        setCoinBalance(context, newBalance)
        val current = loadTransactions(context)
        saveTransactions(
            context,
            listOf(
                CoinTransaction(
                    title = title,
                    amount = amount,
                    dateLabel = todayLabel(),
                    bank = bank
                )
            ) + current
        )
        return newBalance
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
