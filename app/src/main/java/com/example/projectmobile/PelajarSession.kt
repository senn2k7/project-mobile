package com.example.projectmobile

import android.content.Context
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepoConfig

object PelajarSession {

    fun uid(): String {
        return if (PengajarRepoConfig.useFakeData) {
            "pelajar_me"
        } else {
            FirebaseAuthManager.currentUser?.uid.orEmpty()
        }
    }

    fun nama(context: Context, role: String, mode: String): String {
        return ProfileStore.get(context, role, mode, ProfileStore.NAMA)
    }
}
