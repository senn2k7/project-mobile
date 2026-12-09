package com.example.projectmobile

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat

object PelajarBottomNavHelper {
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

        val role = activity.intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
        val mode = activity.intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI

        val tabs = listOf(
            Triple("Beranda", R.drawable.ic_nav_home, BerandaPelajarInstitusiActivity::class.java),
            Triple("Kelas", R.drawable.ic_nav_book, KelasPelajarInstitusiActivity::class.java),
            Triple("AI", R.drawable.ic_nav_robot, KelolaAiAsistenPelajarActivity::class.java),
            Triple("Aktivitas", R.drawable.ic_nav_clipboard, null),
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
                    if (title == "Aktivitas") {
                        Toast.makeText(activity, "Aktivitas Pelajar (TODO)", Toast.LENGTH_SHORT).show()
                    } else if (title == "AI") {
                        val intent = Intent(activity, KelolaAiAsistenPelajarActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        activity.startActivity(intent)
                    } else if (!isActive) {
                        if (targetClass == ProfilMenuActivity::class.java) {
                            UiKit.openProfile(activity, role, mode)
                        } else {
                            val intent = Intent(activity, targetClass!!).apply {
                                putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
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
