package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class CommunityType {
    GROUP,
    PAGE
}

data class CommunityItem(
    val id: String = UUID.randomUUID().toString(),
    val type: CommunityType,
    val name: String,
    val username: String,
    val description: String,
    val category: String,
    val privacy: String,
    val avatarUri: String? = null,
    val bannerUri: String? = null,
    val avatarColorIndex: Int = 0,
    val metricLabel: String,
    val ageLabel: String,
    val isOwner: Boolean = true
)

object GroupPageStore {
    private const val PREF_NAME = "securechat_community_store"
    private const val KEY_ITEMS = "community_items_json"

    val groupCategories = listOf(
        "Umum", "Komunitas", "Gaming", "Teknologi", "Bisnis", "Pendidikan", "Hiburan"
    )

    val pageCategories = listOf(
        "Komunitas", "Bisnis", "Kreator", "Teknologi", "Gaming", "Pendidikan", "Hiburan"
    )

    val groupPrivacyOptions = listOf(
        "Publik (Semua orang dapat menemukan)",
        "Privat (Hanya lewat tautan undangan)"
    )

    val pagePrivacyOptions = listOf(
        "Publik (Muncul di daftar & pencarian komunitas)",
        "Privat (Hanya pengikut & tautan langsung)"
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun defaultItems(): List<CommunityItem> = listOf(
        CommunityItem(
            id = "sample-group-1",
            type = CommunityType.GROUP,
            name = "Komunitas CuitCuit",
            username = "ngopi",
            description = "Ngopi yuk sambil bahas privasi & keamanan digital",
            category = "Umum",
            privacy = groupPrivacyOptions.first(),
            avatarColorIndex = 0,
            metricLabel = "2 anggota aktif",
            ageLabel = "Umur 5 hari",
            isOwner = true
        ),
        CommunityItem(
            id = "sample-page-1",
            type = CommunityType.PAGE,
            name = "Info Keamanan Lokal",
            username = "info-keamanan-lokal",
            description = "Halaman resmi tips enkripsi dan pembaruan komunitas CuitCuit.",
            category = "Komunitas",
            privacy = pagePrivacyOptions.first(),
            avatarColorIndex = 5,
            metricLabel = "63 views",
            ageLabel = "Umur 5/60 hari",
            isOwner = true
        )
    )

    fun loadItems(context: Context): List<CommunityItem> {
        val raw = prefs(context).getString(KEY_ITEMS, null) ?: return defaultItems().also {
            saveItems(context, it)
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val type = runCatching { CommunityType.valueOf(o.getString("type")) }
                        .getOrDefault(CommunityType.GROUP)
                    add(
                        CommunityItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            type = type,
                            name = o.optString("name", ""),
                            username = o.optString("username", ""),
                            description = o.optString("description", ""),
                            category = o.optString("category", "Umum"),
                            privacy = o.optString(
                                "privacy",
                                if (type == CommunityType.GROUP) groupPrivacyOptions.first() else pagePrivacyOptions.first()
                            ),
                            avatarUri = o.optString("avatarUri").takeIf { it.isNotBlank() },
                            bannerUri = o.optString("bannerUri").takeIf { it.isNotBlank() },
                            avatarColorIndex = o.optInt("avatarColorIndex", 0),
                            metricLabel = o.optString(
                                "metricLabel",
                                if (type == CommunityType.GROUP) "1 anggota aktif" else "0 views"
                            ),
                            ageLabel = o.optString(
                                "ageLabel",
                                if (type == CommunityType.GROUP) "Baru dibuat" else "Umur 1/60 hari"
                            ),
                            isOwner = o.optBoolean("isOwner", true)
                        )
                    )
                }
            }
        }.getOrElse { defaultItems() }
    }

    fun saveItems(context: Context, items: List<CommunityItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.name)
                    put("name", item.name)
                    put("username", item.username)
                    put("description", item.description)
                    put("category", item.category)
                    put("privacy", item.privacy)
                    put("avatarUri", item.avatarUri ?: "")
                    put("bannerUri", item.bannerUri ?: "")
                    put("avatarColorIndex", item.avatarColorIndex)
                    put("metricLabel", item.metricLabel)
                    put("ageLabel", item.ageLabel)
                    put("isOwner", true)
                }
            )
        }
        prefs(context).edit().putString(KEY_ITEMS, arr.toString()).apply()
        runCatching {
            val uid = com.google.firebase.Firebase.auth.currentUser?.uid
            if (!uid.isNullOrBlank()) {
                val dbIdRes = context.resources.getIdentifier("firestore_database_id", "string", context.packageName)
                val dbId = if (dbIdRes != 0) context.getString(dbIdRes) else "cuitcuit-db"
                val db = FirebaseFirestore.getInstance(dbId)
                val colRef = db.collection("users").document(uid).collection("communities")
                val batch = db.batch()
                items.forEach { item ->
                    val ref = colRef.document(item.id)
                    val payload = mapOf(
                        "type" to item.type.name,
                        "name" to item.name,
                        "username" to item.username,
                        "description" to item.description,
                        "category" to item.category,
                        "privacy" to item.privacy,
                        "avatarUri" to (item.avatarUri ?: ""),
                        "bannerUri" to (item.bannerUri ?: ""),
                        "avatarColorIndex" to item.avatarColorIndex,
                        "metricLabel" to item.metricLabel,
                        "ageLabel" to item.ageLabel,
                        "isOwner" to true,
                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                    batch.set(ref, payload, com.google.firebase.firestore.SetOptions.merge())
                }
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    runCatching { batch.commit().await() }
                }
            }
        }
    }

    fun slugify(input: String): String =
        input.lowercase()
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .trim()
            .replace(Regex("\\s+"), "-")
            .ifEmpty { "komunitas" }
}
