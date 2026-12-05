package com.example.projectmobile

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

object PelajarBottomNavHelper {
    fun create(activity: Activity, activeTab: String): View {
        val topBorderBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.WHITE)
            setStroke(activity.px(1), Color.parseColor("#E1EAF4"))
        }

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            background = topBorderBg
            gravity = Gravity.CENTER_VERTICAL
            setPadding(activity.px(14), activity.px(10), activity.px(14), activity.px(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                activity.px(70)
            )
        }

        val role = activity.intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
        val mode = activity.intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI

        val tabs = listOf(
            Triple("Beranda", R.drawable.ic_home, BerandaPelajarInstitusiActivity::class.java),
            Triple("Kelas", R.drawable.ic_book, KelasPelajarInstitusiActivity::class.java),
            Triple("AI", R.drawable.ic_bot, KelolaAiAsistenPelajarActivity::class.java),
            Triple("Aktivitas", R.drawable.ic_assignment_check, null),
            Triple("Profil", R.drawable.ic_person, ProfilMenuActivity::class.java)
        )

        val activeColor = Color.parseColor("#165DFF")
        val inactiveColor = Color.parseColor("#74869F")

        for ((title, iconRes, targetClass) in tabs) {
            val isActive = title.equals(activeTab, ignoreCase = true)
            val color = if (isActive) activeColor else inactiveColor

            val tabLayout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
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
                layoutParams = LinearLayout.LayoutParams(activity.px(22), activity.px(22))
            }
            tabLayout.addView(iconView)

            val textView = TextView(activity).apply {
                text = title
                textSize = 10f
                setTextColor(color)
                gravity = Gravity.CENTER
                setPadding(0, activity.px(5), 0, 0)
                if (isActive) setTypeface(null, Typeface.BOLD) else setTypeface(null, Typeface.NORMAL)
            }
            tabLayout.addView(textView)

            container.addView(tabLayout)
        }

        return container
    }
}
