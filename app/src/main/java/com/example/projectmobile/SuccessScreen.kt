package com.example.projectmobile

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

/** Halaman "berhasil diunggah" yang dipakai bersama oleh form materi, tugas, dan kuis pengajar. */
object SuccessScreen {

    data class Row(val iconRes: Int, val label: String, val value: String)

    fun build(
        activity: Activity,
        title: String,
        subtitle: String,
        rows: List<Row>,
        primaryLabel: String,
        onPrimary: () -> Unit,
        secondaryLabel: String,
        onSecondary: () -> Unit
    ): View {
        val root = UiKit.root(activity)
        val (scroll, content) = UiKit.scroll(activity, padTop = 32)
        content.gravity = Gravity.CENTER_HORIZONTAL

        content.addView(
            UiKit.badge(activity, R.drawable.ic_check, Color.WHITE, UiKit.SUCCESS, 96, 48, 48),
            UiKit.params(activity, activity.px(96), activity.px(96))
        )
        content.addView(
            UiKit.tv(activity, title, 22f, UiKit.NAVY, true).apply { gravity = Gravity.CENTER },
            UiKit.params(activity, UiKit.MATCH, UiKit.WRAP, top = 20)
        )
        content.addView(
            UiKit.tv(activity, subtitle, 13.5f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
            UiKit.params(activity, UiKit.MATCH, UiKit.WRAP, top = 8)
        )

        val card = UiKit.card(activity).apply {
            setPadding(activity.px(16), activity.px(6), activity.px(16), activity.px(16))
        }
        for (r in rows) {
            val line = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            line.addView(UiKit.icon(activity, r.iconRes, 20, UiKit.MUTED), LinearLayout.LayoutParams(activity.px(20), activity.px(20)))
            val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            col.addView(UiKit.tv(activity, r.label, 11.5f, UiKit.MUTED))
            col.addView(
                UiKit.tv(activity, r.value, 14f, UiKit.NAVY, true),
                UiKit.params(activity, UiKit.WRAP, UiKit.WRAP, top = 2)
            )
            line.addView(col, UiKit.params(activity, 0, UiKit.WRAP, start = 12, weight = 1f))
            card.addView(line, UiKit.params(activity, UiKit.MATCH, UiKit.WRAP, top = 14))
        }
        val status = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        status.addView(UiKit.icon(activity, R.drawable.ic_check_circle, 20, UiKit.SUCCESS), LinearLayout.LayoutParams(activity.px(20), activity.px(20)))
        val statusCol = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        statusCol.addView(UiKit.tv(activity, "Status", 11.5f, UiKit.MUTED))
        statusCol.addView(
            ClassUi.chip(activity, "Telah dipublikasikan", UiKit.SUCCESS, UiKit.SUCCESS_SOFT),
            UiKit.params(activity, UiKit.WRAP, UiKit.WRAP, top = 4)
        )
        status.addView(statusCol, UiKit.params(activity, 0, UiKit.WRAP, start = 12, weight = 1f))
        card.addView(status, UiKit.params(activity, UiKit.MATCH, UiKit.WRAP, top = 14))
        content.addView(card, UiKit.params(activity, UiKit.MATCH, UiKit.WRAP, top = 22))

        root.addView(scroll, UiKit.scrollParams())
        val secondary = UiKit.outlineButton(activity, secondaryLabel) { onSecondary() }.apply {
            layoutParams = UiKit.params(activity, UiKit.MATCH, activity.px(52), top = 10)
        }
        root.addView(UiKit.bottomBar(activity, UiKit.primaryButton(activity, primaryLabel) { onPrimary() }, secondary))
        return root
    }
}
