package com.example.projectmobile

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.Window
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.net.URL
import java.util.concurrent.Executors

/** Konversi dp ke piksel. */
fun Context.px(v: Int): Int = (v * resources.displayMetrics.density).toInt()

/**
 * Kumpulan komponen tampilan yang dipakai bersama oleh halaman Profil & Pengaturan.
 * Warna dan bentuk mengikuti tema TemanStudi (biru #1D5EFF, latar #F5FAFF).
 */
object UiKit {

    private val avatarExecutor = Executors.newFixedThreadPool(2)
    private val avatarMainHandler = Handler(Looper.getMainLooper())

    val BG: Int = Color.parseColor("#F5FAFF")
    val NAVY: Int = Color.parseColor("#19365F")
    val MUTED: Int = Color.parseColor("#7186A5")
    val PRIMARY: Int = Color.parseColor("#1D5EFF")
    val BORDER: Int = Color.parseColor("#DCE7F4")
    val SOFT: Int = Color.parseColor("#E8F0FF")
    val DANGER: Int = Color.parseColor("#FF4D6A")
    val DANGER_SOFT: Int = Color.parseColor("#FFE9EC")
    val SUCCESS: Int = Color.parseColor("#1FAF6E")
    val SUCCESS_SOFT: Int = Color.parseColor("#E6F7EF")
    val DISABLED: Int = Color.parseColor("#EEF2F8")

    fun getBerandaIntent(context: Activity, role: String? = null, mode: String? = null): Intent {
        val uid = FirebaseAuthManager.currentUser?.uid.orEmpty()
        val currentRole = role
            ?: context.intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE)
            ?: SessionStore.getLastRole(context, uid, PilihPeranActivity.ROLE_PELAJAR)
        val currentMode = mode
            ?: context.intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN)
            ?: SessionStore.getLastMode(context, uid, ModePembelajaranActivity.MODE_MANDIRI)

        val tujuan = if (currentRole == PilihPeranActivity.ROLE_PELAJAR && currentMode == ModePembelajaranActivity.MODE_INSTITUSI) {
            BerandaPelajarInstitusiActivity::class.java
        } else {
            HomeActivity::class.java
        }

        return Intent(context, tujuan).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PilihPeranActivity.EXTRA_ROLE, currentRole)
            putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, currentMode)
        }
    }

    const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    // ------------------------------------------------------------------
    // Navigasi bersama
    // ------------------------------------------------------------------

    fun roleOf(intent: Intent): String =
        intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR

    fun modeOf(intent: Intent): String =
        intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN)
            ?: ModePembelajaranActivity.MODE_MANDIRI

    fun withProfile(intent: Intent, role: String, mode: String): Intent = intent.apply {
        putExtra(PilihPeranActivity.EXTRA_ROLE, role)
        putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
    }

    fun open(from: Activity, target: Class<*>, role: String, mode: String) {
        from.startActivity(withProfile(Intent(from, target), role, mode))
        if (mode == ModePembelajaranActivity.MODE_MANDIRI) {
            profileTransition(from, opening = true)
        }
    }

    /** Dipanggil dari tombol "Profil" di bottom navigation semua halaman. */
    fun openProfile(from: Activity, role: String, mode: String) {
        val intent = withProfile(Intent(from, ProfilMenuActivity::class.java), role, mode).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        from.startActivity(intent)
        if (mode == ModePembelajaranActivity.MODE_MANDIRI) {
            profileTransition(from, opening = true)
        }
    }
    // Bentuk dan teks dasar
    // ------------------------------------------------------------------

    fun rounded(
        ctx: Context,
        color: Int,
        radiusDp: Int,
        strokeColor: Int? = null,
        strokeDp: Int = 1
    ): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = ctx.px(radiusDp).toFloat()
        if (strokeColor != null) setStroke(ctx.px(strokeDp), strokeColor)
    }

    fun oval(color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    fun params(
        ctx: Context,
        w: Int,
        h: Int,
        top: Int = 0,
        bottom: Int = 0,
        start: Int = 0,
        end: Int = 0,
        weight: Float = 0f
    ): LinearLayout.LayoutParams = LinearLayout.LayoutParams(w, h, weight).apply {
        setMargins(ctx.px(start), ctx.px(top), ctx.px(end), ctx.px(bottom))
    }

    // Font Inter (opsional). Letakkan Inter-Regular.ttf dan Inter-Bold.ttf di app/src/main/assets/fonts/.
    // Bila file tidak ada, aplikasi memakai font bawaan Android.
    private var fontRegular: Typeface? = null
    private var fontBold: Typeface? = null
    private var fontsLoaded = false

    private fun loadFonts(ctx: Context) {
        if (fontsLoaded) return
        fontsLoaded = true
        try {
            fontRegular = Typeface.createFromAsset(ctx.assets, "fonts/Inter-Regular.ttf")
        } catch (e: Exception) {
            // file font tidak ada: pakai font bawaan
        }
        try {
            fontBold = Typeface.createFromAsset(ctx.assets, "fonts/Inter-Bold.ttf")
        } catch (e: Exception) {
            // file font tidak ada: pakai font bawaan
        }
    }

    fun tv(
        ctx: Context,
        value: String,
        sizeSp: Float = 14f,
        color: Int = NAVY,
        bold: Boolean = false
    ): TextView = TextView(ctx).apply {
        text = value
        textSize = sizeSp
        setTextColor(color)
        loadFonts(ctx)
        val face = if (bold) fontBold else fontRegular
        if (face != null) {
            typeface = face
        } else if (bold) {
            setTypeface(null, Typeface.BOLD)
        }
    }

    /** Lingkaran berlatar berisi satu ikon vektor di tengah (menggantikan emoji). */
    fun circleIcon(ctx: Context, res: Int, tint: Int, bg: Int, boxDp: Int, glyphDp: Int): FrameLayout =
        FrameLayout(ctx).apply {
            background = oval(bg)
            addView(
                icon(ctx, res, glyphDp, tint),
                FrameLayout.LayoutParams(ctx.px(glyphDp), ctx.px(glyphDp), Gravity.CENTER)
            )
            layoutParams = LinearLayout.LayoutParams(ctx.px(boxDp), ctx.px(boxDp))
        }

    /** Ikon menu bawah (menggantikan emoji), diwarnai biru bila aktif. */
    fun navIcon(ctx: Context, key: String, selected: Boolean): ImageView {
        val res = when (key) {
            "🏠" -> R.drawable.ic_nav_home
            "📚" -> R.drawable.ic_nav_book
            "📋" -> R.drawable.ic_nav_clipboard
            "🤖" -> R.drawable.ic_nav_robot
            else -> R.drawable.ic_nav_person
        }
        return icon(ctx, res, 24, if (selected) PRIMARY else MUTED)
    }

    fun icon(ctx: Context, res: Int, sizeDp: Int, tint: Int): ImageView = ImageView(ctx).apply {
        setImageResource(res)
        setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(ctx.px(sizeDp), ctx.px(sizeDp))
    }

    /** Kotak ikon dengan latar berwarna (dipakai di menu dan kartu). */
    fun badge(
        ctx: Context,
        iconRes: Int,
        iconTint: Int,
        bg: Int,
        boxDp: Int,
        radiusDp: Int,
        iconDp: Int = 22
    ): FrameLayout = FrameLayout(ctx).apply {
        background = rounded(ctx, bg, radiusDp)
        val ic = ImageView(ctx).apply {
            setImageResource(iconRes)
            setColorFilter(iconTint)
        }
        addView(ic, FrameLayout.LayoutParams(ctx.px(iconDp), ctx.px(iconDp), Gravity.CENTER))
        layoutParams = LinearLayout.LayoutParams(ctx.px(boxDp), ctx.px(boxDp))
    }

    fun divider(ctx: Context): View = View(ctx).apply {
        setBackgroundColor(BORDER)
        layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(1))
    }

    fun card(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(ctx, Color.WHITE, 16, BORDER)
    }

    fun sectionBand(ctx: Context, title: String): TextView =
        tv(ctx, title, 14f, NAVY, true).apply {
            setBackgroundColor(SOFT)
            setPadding(ctx.px(12), ctx.px(10), ctx.px(12), ctx.px(10))
        }

    fun infoBox(ctx: Context, message: String): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(ctx.px(14), ctx.px(12), ctx.px(14), ctx.px(12))
        background = rounded(ctx, SOFT, 12)
        addView(icon(ctx, R.drawable.ic_info, 20, PRIMARY), LinearLayout.LayoutParams(ctx.px(20), ctx.px(20)))
        addView(tv(ctx, message, 12.5f, MUTED), params(ctx, 0, WRAP, start = 12, weight = 1f))
    }

    fun toast(ctx: Context, message: String) {
        Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
    }

    // ------------------------------------------------------------------
    // Kerangka halaman
    // ------------------------------------------------------------------

    /** Wadah utama halaman: latar #F5FAFF dan menyesuaikan status bar / keyboard. */
    fun root(activity: Activity): LinearLayout {
        activity.window.statusBarColor = BG
        activity.window.navigationBarColor = BG
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            tag = InsetsFixer.HANDLED
        }
        return root
    }

    fun topBar(ctx: Context, title: String, onBack: () -> Unit): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ctx.px(20), ctx.px(16), ctx.px(20), ctx.px(8))
            val back = ImageView(ctx).apply {
                setImageResource(R.drawable.ic_back)
                contentDescription = "Kembali"
                isClickable = true
                isFocusable = true
                setOnClickListener { onBack() }
            }
            addView(back, LinearLayout.LayoutParams(ctx.px(32), ctx.px(32)))
            addView(tv(ctx, title, 20f, NAVY, true), params(ctx, WRAP, WRAP, start = 16))
        }

    /** ScrollView + isi vertikal. Kembalian: (scroll, isi). */
    fun scroll(ctx: Context, padH: Int = 20, padTop: Int = 8): Pair<ScrollView, LinearLayout> {
        val content = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.px(padH), ctx.px(padTop), ctx.px(padH), ctx.px(24))
        }
        val sv = ScrollView(ctx).apply {
            isFillViewport = true
            setBackgroundColor(BG)
            addView(content, FrameLayout.LayoutParams(MATCH, WRAP))
        }
        return Pair(sv, content)
    }

    fun scrollParams(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(MATCH, 0, 1f)

    /** Area tombol yang menempel di bawah layar. */
    fun bottomBar(ctx: Context, vararg children: View): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(BG)
        setPadding(ctx.px(20), ctx.px(8), ctx.px(20), ctx.px(16))
        for (c in children) addView(c)
    }

    // ------------------------------------------------------------------
    // Tombol
    // ------------------------------------------------------------------

    fun primaryButton(ctx: Context, label: String, onClick: () -> Unit): TextView =
        tv(ctx, label, 16f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(ctx, PRIMARY, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
        }

    fun outlineButton(ctx: Context, label: String, onClick: () -> Unit): TextView =
        tv(ctx, label, 16f, PRIMARY, true).apply {
            gravity = Gravity.CENTER
            background = rounded(ctx, Color.WHITE, 14, BORDER)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
        }

    fun dangerButton(ctx: Context, label: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(ctx, DANGER_SOFT, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            addView(icon(ctx, R.drawable.ic_logout, 22, DANGER), LinearLayout.LayoutParams(ctx.px(22), ctx.px(22)))
            addView(tv(ctx, label, 16f, DANGER, true), params(ctx, WRAP, WRAP, start = 10))
            layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
        }

    // ------------------------------------------------------------------
    // Baris menu, input, dropdown, toggle
    // ------------------------------------------------------------------

    fun menuRow(
        ctx: Context,
        iconRes: Int,
        title: String,
        subtitle: String? = null,
        iconTint: Int = MUTED,
        onClick: () -> Unit
    ): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(ctx.px(16), ctx.px(14), ctx.px(16), ctx.px(14))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
        addView(icon(ctx, iconRes, 24, iconTint), LinearLayout.LayoutParams(ctx.px(24), ctx.px(24)))
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(tv(ctx, title, 15f, NAVY, true))
            if (subtitle != null) {
                addView(tv(ctx, subtitle, 12f, MUTED), params(ctx, WRAP, WRAP, top = 2))
            }
        }
        addView(col, params(ctx, 0, WRAP, start = 16, weight = 1f))
        addView(icon(ctx, R.drawable.ic_chevron_right, 20, MUTED), LinearLayout.LayoutParams(ctx.px(20), ctx.px(20)))
    }

    fun fieldLabel(ctx: Context, label: String, required: Boolean = false): TextView =
        tv(ctx, if (required) "$label *" else label, 13f, NAVY, true).apply {
            layoutParams = params(ctx, MATCH, WRAP, top = 16, bottom = 6)
        }

    fun input(
        ctx: Context,
        hint: String,
        value: String,
        inputType: Int = InputType.TYPE_CLASS_TEXT,
        iconRes: Int? = null
    ): EditText = EditText(ctx).apply {
        setText(value)
        this.hint = hint
        this.inputType = inputType
        setSingleLine(true)
        textSize = 15f
        setTextColor(NAVY)
        setHintTextColor(Color.parseColor("#9AABC4"))
        background = rounded(ctx, Color.WHITE, 12, BORDER)
        setPadding(ctx.px(16), 0, ctx.px(16), 0)
        if (iconRes != null) {
            setCompoundDrawablesRelativeWithIntrinsicBounds(tintedIcon(ctx, iconRes), null, null, null)
            compoundDrawablePadding = ctx.px(12)
        }
        layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
    }

    private fun tintedIcon(ctx: Context, res: Int) =
        ctx.getDrawable(res)?.mutate()?.apply { setTint(MUTED) }

    /** Kotak baca-saja (abu-abu), opsional dengan ikon di sisi kanan. */
    fun readOnlyBox(ctx: Context, value: String, startIcon: Int? = null, endIcon: Int? = null, endTint: Int = MUTED): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(ctx, DISABLED, 12, BORDER)
            setPadding(ctx.px(16), 0, ctx.px(16), 0)
            if (startIcon != null) {
                addView(icon(ctx, startIcon, 22, MUTED), LinearLayout.LayoutParams(ctx.px(22), ctx.px(22)))
            }
            addView(
                tv(ctx, value, 15f, MUTED),
                params(ctx, 0, WRAP, start = if (startIcon != null) 12 else 0, weight = 1f)
            )
            if (endIcon != null) {
                addView(icon(ctx, endIcon, 20, endTint), LinearLayout.LayoutParams(ctx.px(20), ctx.px(20)))
            }
            layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
        }

    class DropdownHandle(val view: View, private val valueView: TextView, private val placeholder: String) {
        var selected: String = ""
            set(v) {
                field = v
                valueView.text = if (v.isBlank()) placeholder else v
                valueView.setTextColor(if (v.isBlank()) MUTED else NAVY)
            }
    }

    fun dropdown(
        ctx: Context,
        placeholder: String,
        current: String,
        options: List<String>,
        iconRes: Int? = null
    ): DropdownHandle {
        val valueView = tv(ctx, "", 15f, NAVY)
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(ctx, Color.WHITE, 12, BORDER)
            setPadding(ctx.px(16), 0, ctx.px(16), 0)
            isClickable = true
            isFocusable = true
            if (iconRes != null) {
                addView(icon(ctx, iconRes, 22, MUTED), LinearLayout.LayoutParams(ctx.px(22), ctx.px(22)))
            }
            addView(valueView, params(ctx, 0, WRAP, start = if (iconRes != null) 12 else 0, weight = 1f))
            addView(icon(ctx, R.drawable.ic_chevron_down, 22, MUTED), LinearLayout.LayoutParams(ctx.px(22), ctx.px(22)))
            layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
        }
        val handle = DropdownHandle(box, valueView, placeholder)
        handle.selected = current
        box.setOnClickListener {
            AlertDialog.Builder(ctx)
                .setTitle(placeholder)
                .setItems(options.toTypedArray()) { _, i -> handle.selected = options[i] }
                .show()
        }
        return handle
    }

    fun styledSwitch(ctx: Context, checked: Boolean): SwitchCompat = SwitchCompat(ctx).apply {
        isChecked = checked
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )
        trackTintList = ColorStateList(states, intArrayOf(PRIMARY, Color.parseColor("#C9D4E5")))
        thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, Color.WHITE))
    }

    /** Baris dengan ikon, judul, dan saklar. */
    fun toggleRow(
        ctx: Context,
        iconRes: Int,
        title: String,
        checked: Boolean,
        onChange: (Boolean) -> Unit
    ): Pair<LinearLayout, SwitchCompat> {
        val sw = styledSwitch(ctx, checked)
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ctx.px(4), ctx.px(10), ctx.px(4), ctx.px(10))
            addView(icon(ctx, iconRes, 22, PRIMARY), LinearLayout.LayoutParams(ctx.px(22), ctx.px(22)))
            addView(tv(ctx, title, 15f, NAVY), params(ctx, 0, WRAP, start = 14, weight = 1f))
            addView(sw, LinearLayout.LayoutParams(WRAP, WRAP))
        }
        sw.setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        return Pair(row, sw)
    }

    // ------------------------------------------------------------------
    // Avatar
    // ------------------------------------------------------------------

    class AvatarHandle(val view: FrameLayout, private val image: ImageView) {
        /** True kalau yang tampil adalah foto sungguhan, bukan ikon default. */
        var hasPhoto = false
            private set

        fun currentDrawable() = image.drawable

        fun setPhoto(uri: Uri) {
            hasPhoto = true
            image.tag = null
            image.setPadding(0, 0, 0, 0)
            image.clearColorFilter()
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            image.setImageURI(uri)
        }

        fun setPhotoBitmap(bitmap: Bitmap) {
            hasPhoto = true
            image.tag = null
            image.setPadding(0, 0, 0, 0)
            image.clearColorFilter()
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            image.setImageBitmap(bitmap)
        }

        fun setPhotoUrl(url: String) {
            val photoUrl = url.trim()
            if (photoUrl.isBlank()) return

            image.tag = photoUrl
            avatarExecutor.execute {
                try {
                    val bitmap = URL(photoUrl).openStream().use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }

                    if (bitmap != null) {
                        avatarMainHandler.post {
                            if (image.tag == photoUrl) {
                                hasPhoto = true
                                image.setPadding(0, 0, 0, 0)
                                image.clearColorFilter()
                                image.scaleType = ImageView.ScaleType.CENTER_CROP
                                image.setImageBitmap(bitmap)
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Avatar default tetap digunakan jika foto gagal dimuat.
                }
            }
        }
    }

    fun avatar(ctx: Context, sizeDp: Int, withCamera: Boolean, onCamera: (() -> Unit)? = null): AvatarHandle {
        val image = ImageView(ctx).apply {
            background = oval(SOFT)
            outlineProvider = ViewOutlineProvider.BACKGROUND
            clipToOutline = true
            val pad = ctx.px((sizeDp * 0.26f).toInt())
            setPadding(pad, pad, pad, pad)
            setImageResource(R.drawable.ic_person)
            setColorFilter(PRIMARY)
            contentDescription = "Foto profil"
        }
        val frame = FrameLayout(ctx)
        frame.addView(image, FrameLayout.LayoutParams(ctx.px(sizeDp), ctx.px(sizeDp)))
        if (withCamera) {
            val camSize = (sizeDp * 0.36f).toInt().coerceAtLeast(22)
            val cam = badge(ctx, R.drawable.ic_camera, Color.WHITE, PRIMARY, camSize, camSize / 2, camSize / 2)
            cam.background = oval(PRIMARY)
            if (onCamera != null) {
                cam.isClickable = true
                cam.isFocusable = true
                cam.setOnClickListener { onCamera() }
            }
            frame.addView(
                cam,
                FrameLayout.LayoutParams(ctx.px(camSize), ctx.px(camSize), Gravity.END or Gravity.BOTTOM)
            )
        }
        frame.layoutParams = LinearLayout.LayoutParams(WRAP, WRAP)
        return AvatarHandle(frame, image)
    }

    /** Menampilkan foto profil layar penuh. Ketuk di mana saja atau tombol X untuk menutup. */
    fun showPhotoViewer(activity: Activity, handle: AvatarHandle) {
        val drawable = handle.currentDrawable()
        if (!handle.hasPhoto || drawable == null) {
            toast(activity, "Belum ada foto profil")
            return
        }
        val dialog = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val frame = FrameLayout(activity).apply { setBackgroundColor(Color.BLACK) }
        val img = ImageView(activity).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageDrawable(drawable.constantState?.newDrawable()?.mutate() ?: drawable)
            contentDescription = "Foto profil ukuran besar"
            setOnClickListener { dialog.dismiss() }
        }
        frame.addView(img, FrameLayout.LayoutParams(MATCH, MATCH))
        val close = icon(activity, R.drawable.ic_close, 22, Color.WHITE).apply {
            val pad = activity.px(10)
            setPadding(pad, pad, pad, pad)
            background = oval(Color.parseColor("#66000000"))
            contentDescription = "Tutup"
            isClickable = true
            isFocusable = true
            setOnClickListener { dialog.dismiss() }
        }
        frame.addView(
            close,
            FrameLayout.LayoutParams(activity.px(44), activity.px(44), Gravity.TOP or Gravity.END).apply {
                topMargin = activity.px(40)
                marginEnd = activity.px(16)
            }
        )
        dialog.setContentView(frame)
        dialog.show()
    }

    // ------------------------------------------------------------------
    // Bottom navigation (gaya sama dengan halaman pengajar yang sudah ada)
    // ------------------------------------------------------------------

    fun bottomNav(activity: Activity, selected: String, role: String, mode: String): LinearLayout {
        val teacherOrMandiri = ProfileStore.isTeacher(role) || mode == ModePembelajaranActivity.MODE_MANDIRI
        val items = if (teacherOrMandiri) {
            listOf("🏠" to "Beranda", "📚" to "Kelas", "📋" to "Tugas", "🤖" to "AI", "👤" to "Profil")
        } else {
            listOf("🏠" to "Beranda", "📚" to "Kelas", "🤖" to "AI", "📋" to "Aktivitas", "👤" to "Profil")
        }
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(activity.px(8), activity.px(8), activity.px(8), activity.px(8))
            setBackgroundColor(Color.WHITE)
            for ((emoji, label) in items) {
                val isSel = label == selected
                val item = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(activity.px(4), activity.px(6), activity.px(4), activity.px(6))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { if (!isSel) navigate(activity, label, role, mode) }
                    addView(navIcon(activity, emoji, isSel))
                    addView(
                        tv(activity, label, 11f, if (isSel) PRIMARY else MUTED, isSel),
                        params(activity, WRAP, WRAP, top = 2)
                    )
                }
                addView(item, LinearLayout.LayoutParams(0, WRAP, 1f))
            }
        }
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            addView(View(activity).apply { setBackgroundColor(BORDER) }, LinearLayout.LayoutParams(MATCH, activity.px(1)))
            addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
        }
    }

    private fun navigate(activity: Activity, label: String, role: String, mode: String) {
        val teacher = ProfileStore.isTeacher(role)
        val mandiri = mode == ModePembelajaranActivity.MODE_MANDIRI
        if (label == "Profil") {
            openProfile(activity, role, mode)
            return
        }
        val target: Class<*> = when (label) {
            "Beranda" ->
                if (teacher && !mandiri) com.example.projectmobile.ui.pengajar.institusi.PengajarBerandaActivity::class.java
                else HomeActivity::class.java
            "Kelas" -> when {
                teacher && mandiri -> KelasMandiriPengajarActivity::class.java
                !teacher && mandiri -> DaftarKelasActivity::class.java
                teacher -> com.example.projectmobile.ui.pengajar.institusi.PengajarKelasSayaActivity::class.java
                else -> KelasSayaActivity::class.java
            }
            "Tugas", "Aktivitas" -> when {
                teacher && mandiri -> TugasMandiriPengajarActivity::class.java
                !teacher && mandiri -> TugasPelajarActivity::class.java
                else -> TugasActivity::class.java
            }
            "AI" -> if (mandiri) AiAsistenMandiriActivity::class.java else AiAssistantActivity::class.java
            else -> return
        }
        openTab(activity, target, role, mode)
    }

    /** Pindah tab: tidak menumpuk layar yang sama. Transisi antar-tab utama memakai tabTransition (fade). */
    fun openTab(from: Activity, target: Class<*>, role: String, mode: String) {
        val intent = withProfile(Intent(from, target), role, mode).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        from.startActivity(intent)
        if (mode == ModePembelajaranActivity.MODE_MANDIRI) {
            if (target == ProfilMenuActivity::class.java) {
                profileTransition(from, opening = true)
            } else {
                tabTransition(from, opening = true)
            }
        }
    }

    /** True jika layar ini dibuka untuk mode mandiri. Mode institusi tidak terpengaruh. */
    fun isMandiriScreen(activity: Activity): Boolean =
        modeOf(activity.intent) == ModePembelajaranActivity.MODE_MANDIRI

    fun isStudentMandiri(role: String, mode: String): Boolean =
        role == PilihPeranActivity.ROLE_PELAJAR &&
            mode == ModePembelajaranActivity.MODE_MANDIRI

    /** True jika layar ini dibuka untuk pelajar mode mandiri. */
    fun isStudentMandiriScreen(activity: Activity): Boolean =
        isStudentMandiri(roleOf(activity.intent), modeOf(activity.intent))

    /** Animasi geser halus khusus pelajar mode mandiri. */
    @Suppress("DEPRECATION")
    fun slideTransition(activity: Activity, opening: Boolean) {
        if (opening) {
            activity.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        } else {
            activity.overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        }
    }

    /** Animasi tab mandiri: fade singkat. [opening] = layar baru dibuka; false = layar ditutup. */
    @Suppress("DEPRECATION")
    fun tabTransition(activity: Activity, opening: Boolean) {
        if (opening) activity.overridePendingTransition(R.anim.tab_fade_in, R.anim.tab_hold)
        else activity.overridePendingTransition(R.anim.tab_hold, R.anim.tab_fade_out)
    }

    /** Animasi khusus halaman profil / sub-halaman profil: slide in/out dari kanan. */
    @Suppress("DEPRECATION")
    fun profileTransition(activity: Activity, opening: Boolean) {
        if (opening) {
            activity.overridePendingTransition(R.anim.profile_slide_in_right, R.anim.profile_hold)
        } else {
            activity.overridePendingTransition(R.anim.profile_hold, R.anim.profile_slide_out_right)
        }
    }

    /** Latar jendela sewarna layar agar tidak ada kilatan putih saat pindah tab (mandiri saja). */
    fun prepareTabScreen(activity: Activity) {
        if (isMandiriScreen(activity)) activity.window.setBackgroundDrawable(ColorDrawable(BG))
    }

    // ------------------------------------------------------------------
    // Dialog keluar akun
    // ------------------------------------------------------------------

    fun showLogoutDialog(activity: Activity, role: String, mode: String) {
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = rounded(activity, Color.WHITE, 16)
            setPadding(activity.px(24), activity.px(28), activity.px(24), activity.px(24))
        }
        box.addView(tv(activity, "Keluar dari Akun?", 20f, NAVY, true).apply { gravity = Gravity.CENTER })
        box.addView(
            tv(activity, "Apakah Anda yakin ingin keluar dari akun ini?", 14f, MUTED).apply {
                gravity = Gravity.CENTER
            },
            params(activity, WRAP, WRAP, top = 12)
        )

        val buttons = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val cancel = outlineButton(activity, "Batal") { dialog.dismiss() }.apply { textSize = 15f }
        val confirm = tv(activity, "Keluar", 15f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(activity, DANGER, 12)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                dialog.dismiss()
                open(activity, KeluarActivity::class.java, role, mode)
            }
        }
        buttons.addView(cancel, params(activity, 0, activity.px(48), end = 6, weight = 1f))
        buttons.addView(confirm, params(activity, 0, activity.px(48), start = 6, weight = 1f))
        box.addView(buttons, params(activity, MATCH, WRAP, top = 24))

        dialog.setContentView(box)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout((activity.resources.displayMetrics.widthPixels * 0.88f).toInt(), WRAP)
        }
        dialog.show()
    }
}
