package com.example.projectmobile

import android.content.Context

/**
 * Menyimpan status peran dan mode aktif terakhir per UID.
 * Memastikan setelah masuk kembali atau restart tanpa intent eksplisit,
 * aplikasi mengetahui peran dan mode terakhir user.
 */
object SessionStore {
    private const val PREFS = "session_store_prefs"
    private const val KEY_LAST_UID = "last_uid"
    private const val KEY_LAST_ROLE = "last_role"
    private const val KEY_LAST_MODE = "last_mode"

    fun save(context: Context, uid: String, role: String, mode: String) {
        if (uid.isBlank()) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_LAST_UID, uid)
            .putString(KEY_LAST_ROLE, role)
            .putString(KEY_LAST_MODE, mode)
            .apply()
    }

    fun getLastRole(context: Context, uid: String, defaultRole: String): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedUid = prefs.getString(KEY_LAST_UID, "")
        if (savedUid != uid) return defaultRole
        return prefs.getString(KEY_LAST_ROLE, defaultRole) ?: defaultRole
    }

    fun getLastMode(context: Context, uid: String, defaultMode: String): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedUid = prefs.getString(KEY_LAST_UID, "")
        if (savedUid != uid) return defaultMode
        return prefs.getString(KEY_LAST_MODE, defaultMode) ?: defaultMode
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
