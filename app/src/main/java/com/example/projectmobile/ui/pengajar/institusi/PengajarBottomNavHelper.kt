package com.example.projectmobile.ui.pengajar.institusi

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.projectmobile.AiAssistantActivity
import com.example.projectmobile.ProfilMenuActivity
import com.example.projectmobile.R
import com.example.projectmobile.TugasActivity
import com.example.projectmobile.UiKit
import com.example.projectmobile.px

object PengajarBottomNavHelper {
    fun create(activity: Activity, activeTab: String): View {
        val isBeranda = activeTab.equals("Beranda", ignoreCase = true)
        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            if (isBeranda) {
                background = ContextCompat.getDrawable(activity, R.drawable.inst_bg_bottom_nav)
                elevation = activity.resources.getDimension(R.dimen.inst_elev_bottom_nav)
                setPadding(activity.px(16), activity.px(8), activity.px(16), activity.px(8))
            } else {
                background = ContextCompat.getDrawable(activity, R.drawable.inst_bg_bottom_nav_line)
                elevation = 0f
                setPadding(activity.px(8), activity.px(9), activity.px(8), activity.px(8))
            }
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val tabs = listOf(
            Triple("Beranda", R.drawable.ic_nav_home, PengajarBerandaActivity::class.java),
            Triple("Kelas", R.drawable.ic_nav_book, PengajarKelasSayaActivity::class.java),
            Triple("Tugas", R.drawable.ic_nav_clipboard, TugasActivity::class.java),
            Triple("AI", R.drawable.ic_nav_robot, AiAssistantActivity::class.java),
            Triple("Profil", R.drawable.ic_nav_person, ProfilMenuActivity::class.java)
        )

        val activeColor = ContextCompat.getColor(activity, R.color.inst_primary)
        val inactiveColor = ContextCompat.getColor(activity, R.color.inst_muted)

        for ((title, iconRes, targetClass) in tabs) {
            val isActive = title.equals(activeTab, ignoreCase = true)
            val color = if (isActive) activeColor else inactiveColor

            val tabLayout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(activity.px(4), activity.px(6), activity.px(4), activity.px(6))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (!isActive) {
                        if (targetClass == ProfilMenuActivity::class.java) {
                            UiKit.openProfile(activity, "pengajar", "institusi")
                        } else {
                            val intent = Intent(activity, targetClass).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            activity.startActivity(intent)
                        }
                    }
                }
            }

            val iconView = ImageView(activity).apply {
                setImageResource(iconRes)
                setColorFilter(color)
                layoutParams = LinearLayout.LayoutParams(activity.px(24), activity.px(24))
            }
            tabLayout.addView(iconView)

            val textView = TextView(activity).apply {
                text = title
                textSize = 11f
                setTextColor(color)
                gravity = Gravity.CENTER
                setPadding(0, activity.px(2), 0, 0)
                if (isActive) setTypeface(null, Typeface.BOLD) else setTypeface(null, Typeface.NORMAL)
            }
            tabLayout.addView(textView)

            container.addView(tabLayout)
        }

        return container
    }
}
