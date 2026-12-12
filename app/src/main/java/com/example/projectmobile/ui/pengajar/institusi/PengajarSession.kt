package com.example.projectmobile.ui.pengajar.institusi

import android.content.Context
import com.example.projectmobile.FirebaseAuthManager
import com.example.projectmobile.ProfileStore

object PengajarSession {

    fun uid(): String {
        return if (PengajarRepoConfig.useFakeData) {
            "teacher_me"
        } else {
            FirebaseAuthManager.currentUser?.uid.orEmpty()
        }
    }

    fun nama(context: Context, role: String, mode: String): String {
        return ProfileStore.get(context, role, mode, ProfileStore.NAMA)
    }
}
