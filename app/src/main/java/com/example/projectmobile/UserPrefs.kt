package com.example.projectmobile

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

/**
 * SharedPreferences yang dipisah per akun (UID Firebase).
 *
 * Kelas, materi, tugas, kuis, dan sejenisnya masih tersimpan di perangkat. Tanpa pemisahan,
 * akun lain yang login di HP yang sama ikut melihat data akun sebelumnya. Dengan file per UID,
 * data tiap akun tetap utuh (tidak dihapus saat logout) tetapi tidak bocor ke akun lain.
 *
 * Data lama (sebelum pemisahan) diberikan SEKALI kepada pemilik aslinya: pemilik kelas terbaru
 * di data lama (ownerUid) atau, bila tidak ada, akun pertama yang membuka aplikasi sesudah update.
 */
object UserPrefs {

    private const val META = "user_prefs_meta"
    private const val KEY_LEGACY_OWNER = "legacy_owner_uid"
    private const val KEY_MIGRATED = "__migrated"
    private const val GUEST = "guest"

    fun uid(): String =
        FirebaseAuthManager.currentUser?.uid?.takeIf { it.isNotBlank() } ?: GUEST

    fun of(ctx: Context, name: String): SharedPreferences {
        val app = ctx.applicationContext
        val uid = uid()
        val scoped = app.getSharedPreferences("${name}__$uid", Context.MODE_PRIVATE)
        migrateLegacy(app, name, uid, scoped)
        return scoped
    }

    private fun migrateLegacy(app: Context, name: String, uid: String, scoped: SharedPreferences) {
        if (uid == GUEST || scoped.getBoolean(KEY_MIGRATED, false)) return

        val legacy = app.getSharedPreferences(name, Context.MODE_PRIVATE).all
        val edit = scoped.edit()
        if (legacy.isNotEmpty() && uid == legacyOwner(app, uid)) {
            for ((key, value) in legacy) {
                when (value) {
                    is String -> edit.putString(key, value)
                    is Boolean -> edit.putBoolean(key, value)
                    is Int -> edit.putInt(key, value)
                    is Long -> edit.putLong(key, value)
                    is Float -> edit.putFloat(key, value)
                    is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
        }
        edit.putBoolean(KEY_MIGRATED, true).apply()
    }

    /** Pemilik data lama, ditentukan satu kali lalu disimpan. */
    private fun legacyOwner(app: Context, currentUid: String): String {
        val meta = app.getSharedPreferences(META, Context.MODE_PRIVATE)
        meta.getString(KEY_LEGACY_OWNER, null)?.let { return it }

        var owner = ""
        var newest = Long.MIN_VALUE
        try {
            val raw = app.getSharedPreferences("teacher_class_prefs", Context.MODE_PRIVATE)
                .getString("classes", null)
            if (raw != null) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val ownerUid = o.optString("ownerUid")
                    val created = o.optLong("createdAt")
                    if (ownerUid.isNotBlank() && created >= newest) {
                        newest = created
                        owner = ownerUid
                    }
                }
            }
        } catch (_: Exception) {
            // data rusak: abaikan
        }
        if (owner.isBlank()) owner = currentUid
        meta.edit().putString(KEY_LEGACY_OWNER, owner).apply()
        return owner
    }
}
