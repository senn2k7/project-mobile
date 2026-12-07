# STYLE_GUIDE_MANDIRI.md — Panduan Gaya UI Mode Mandiri Proyek TemanStudi

Dokumen ini adalah sumber kebenaran (*single source of truth*) untuk seluruh standar tampilan (*style guide*) **Mode Mandiri** (Pelajar dan Pengajar) pada aplikasi TemanStudi. Seluruh nilai diambil secara mutlak dari kode Kotlin terprogram (`UiKit.kt`, `ClassUi.kt`, `ClassCards.kt`, `ClassActionSheet.kt`, `SuccessScreen.kt`) dan layout XML resmi milik alur mandiri, serta diperbarui dengan **Keputusan Resmi Pemilik UI Mandiri**.

---

## 1. Ringkasan Satu Halaman (Core Mandiri Style Summary)

### Palet Inti Mandiri (Dikonfirmasi Teman)
- **Latar Layar (BG)**: `#F5FAFF` ([UiKit.kt:34](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L34))
- **Teks Utama (Navy)**: `#19365F` ([UiKit.kt:35](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L35))
- **Teks Sekunder (Muted)**: `#7186A5` ([UiKit.kt:36](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L36))
- **Warna Utama / Aksen (Primary Blue)**: `#1D5EFF` ([UiKit.kt:37](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L37))
- **Garis Tepi (Border / Stroke)**: `#DCE7F4` ([UiKit.kt:38](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L38))
- **Aksen Soft Blue (Background Chip)**: `#E8F0FF` ([UiKit.kt:39](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L39))
- **Status Sukses (Success Green)**: `#1FAF6E` ([UiKit.kt:42](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L42))
- **Status Soft Sukses**: `#E6F7EF` ([UiKit.kt:43](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L43))
- **Status Bahaya (Danger Red)**: `#FF4D6A` ([UiKit.kt:40](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L40))
- **Status Soft Bahaya**: `#FFE9EC` ([UiKit.kt:41](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L41))
- **Status Nonaktif / Disabled**: `#EEF2F8` ([UiKit.kt:44](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L44))

### Tipografi Inti
- **Sistem Font**: Default Android System Font (`sans-serif` / `sans-serif-medium`). Font kustom Inter bersifat opsional via aset ([UiKit.kt:80-95](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L80-L95)).
- **Judul Layar**: 20sp Bold (`UiKit.topBar` — [UiKit.kt:280](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L280)). *(Pilihan Layar Utama — Dikonfirmasi Teman)*
- **Subjudul / Section**: 14sp s.d. 16sp Bold (`UiKit.tv` — [UiKit.kt:100](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L100)).
- **Isi Teks / Body**: 13sp s.d. 14sp Regular.
- **Label / Caption**: 10sp s.d. 11.5sp Regular / Medium.
- **Teks Tombol**: 16sp Bold (`UiKit.primaryButton` — [UiKit.kt:315](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L315)).

### Bentuk & Dimensi Utama (Dikonfirmasi Teman)
- **Padding Horizontal Layar**: `20dp` ([UiKit.kt:290](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L290)).
- **Radius Wadah Besar (Large Container)**: `16dp` ([UiKit.kt:170](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L170)). *(Dikonfirmasi Teman)*
- **Radius Kartu Daftar (List Card)**: `12dp` ([ClassCards.kt:60](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassCards.kt#L60)). *(Dikonfirmasi Teman)*
- **Radius Tombol & Input**: `10dp` ([UiKit.kt:315](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L315)). *(Dikonfirmasi Teman)*
- **Radius Chip / Pill**: `100dp` (Pill Shape — [ClassUi.kt:15](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L15)). *(Dikonfirmasi Teman)*
- **Radius Bottom Sheet Atas**: `20dp` ([ClassActionSheet.kt:20](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassActionSheet.kt#L20)). *(Dikonfirmasi Teman)*
- **Tinggi Tombol Utama**: `52dp` ([UiKit.kt:315](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L315)). *(Pilihan Layar Utama — Dikonfirmasi Teman)*
- **Tinggi Kolom Input**: `48dp` ([UiKit.kt:340](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L340)).
- **Garis Tepi Kartu (Card Stroke)**: `1dp` solid `#DCE7F4`.

### 5 Aturan Gaya Terpenting Mandiri
1. **Konstruksi UI Terprogram**: Sebagian besar komponen Mandiri dibangun secara terprogram menggunakan helper `UiKit.kt`, `ClassUi.kt`, dan `ClassCards.kt`.
2. **Kartu Tanpa Bayangan**: Kartu menggunakan latar putih (`#FFFFFF`), garis tepi `1dp` solid `#DCE7F4`, dan sudut membulat `12dp` / `16dp` tanpa elevasi.
3. **Pemberian Interaksi Sentuh**: Komponen kartu wajib memiliki `isClickable = true`, `isFocusable = true`, dan `foreground` berupa `RippleDrawable` untuk feedback sentuhan.
4. **Bottom Navigation**: Mode Mandiri **TIDAK MENGGUNAKAN** Bottom Navigation global terpisah; navigasi menggunakan `UiKit.bottomBar` atau tombol aksi langsung.
5. **Zero Hardcoded Data di UI**: Seluruh teks dinamis diisi dari model atau repository. Teks tetap disimpan di `strings.xml`.

---

## 2. Tabel Token Dasar Mode Mandiri

| Token | Nilai | Resource / File:Baris | Digunakan Untuk |
| :--- | :--- | :--- | :--- |
| `UiKit.BG` | `#F5FAFF` | [UiKit.kt:34](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L34) | Latar belakang seluruh layar mandiri |
| `UiKit.NAVY` | `#19365F` | [UiKit.kt:35](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L35) | Teks judul, header, nama kelas, angka statistik |
| `UiKit.MUTED` | `#7186A5` | [UiKit.kt:36](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L36) | Teks sekunder, deskripsi, tanggal, subtitle |
| `UiKit.PRIMARY` | `#1D5EFF` | [UiKit.kt:37](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L37) | Aksen utama, tombol primer, tab aktif, ikon aktif |
| `UiKit.BORDER` | `#DCE7F4` | [UiKit.kt:38](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L38) | Garis tepi kartu, divider, garis batas top/bottom bar |
| `UiKit.SOFT` | `#E8F0FF` | [UiKit.kt:39](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L39) | Background chip soft blue, background info box |
| `UiKit.DANGER` | `#FF4D6A` | [UiKit.kt:40](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L40) | Badge terlambat, tombol hapus / keluar |
| `UiKit.DANGER_SOFT` | `#FFE9EC` | [UiKit.kt:41](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L41) | Background badge terlambat / button danger soft |
| `UiKit.SUCCESS` | `#1FAF6E` | [UiKit.kt:42](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L42) | Status selesai, lulus, tombol sukses |
| `UiKit.SUCCESS_SOFT` | `#E6F7EF` | [UiKit.kt:43](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L43) | Background badge lulus / selesai |
| `UiKit.DISABLED` | `#EEF2F8` | [UiKit.kt:44](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L44) | Background chip nonaktif, tombol disabled |

---

## 3. Langkah 1 — Daftar Layar & Komponen Bersama Mandiri

### A. Daftar Layar Mode Mandiri

#### 1. Pelajar Mode Mandiri
- `GabungKelasActivity.kt` (`activity_gabung_kelas.xml`) — Form input kode/QR gabung kelas mandiri.
- `DaftarKelasActivity.kt` (`activity_daftar_kelas.xml`) — Daftar kelas mandiri yang diikuti.
- `DetailKelasPelajarActivity.kt` (`activity_detail_kelas_pelajar.xml`) — Detail kelas & tab materi/tugas/kuis mandiri.
- `DetailMateriActivity.kt` (`activity_detail_materi.xml`) — Detail materi & lampiran file mandiri.
- `TugasPelajarActivity.kt` (`activity_tugas_pelajar.xml`) — Daftar tugas mandiri.
- `DetailTugasPelajarActivity.kt` (`activity_detail_tugas_pelajar.xml`) — Form pengumpulan tugas mandiri.
- `TugasBerhasilActivity.kt` (`activity_tugas_berhasil.xml`) — Tampilan sukses pengumpulan tugas.
- `PencarianPelajarActivity.kt` (`activity_pencarian_pelajar.xml`) — Pencarian kelas & materi mandiri.
- `AiAsistenMandiriActivity.kt` (`activity_ai_asisten_mandiri.xml`) — AI Asisten pelajar mandiri.
- `KuisPelajarMandiriActivity.kt` (`activity_kuis_pelajar_mandiri.xml`) — Daftar kuis mandiri.
- `DetailKuisMandiriActivity.kt` (`activity_detail_kuis_mandiri.xml`) — Detail kuis mandiri.
- `MulaiKuisMandiriActivity.kt` (`activity_mulai_kuis_mandiri.xml`) — Pengerjaan kuis mandiri.
- `HasilKuisMandiriActivity.kt` (`activity_hasil_kuis_mandiri.xml`) — Hasil skor kuis mandiri.
- `PresensiPelajarActivity.kt` (`activity_presensi_pelajar.xml`) — Form presensi pelajar.
- `PresensiBerhasilActivity.kt` (`activity_presensi_berhasil.xml`) — Tampilan sukses presensi.
- `DiskusiKelasActivity.kt` (`activity_diskusi_kelas.xml`) — Chat diskusi kelas mandiri.

#### 2. Pengajar Mode Mandiri
- `BuatKelasActivity.kt` (`activity_buat_kelas.xml`) — Form pembuat kelas baru.
- `KelasBerhasilActivity.kt` (`activity_kelas_berhasil.xml`) — Screen sukses buat kelas.
- `KelasMandiriPengajarActivity.kt` (`activity_kelas_mandiri_pengajar.xml`) — Beranda pengajar mandiri.
- `KelolaKelasActivity.kt` (`activity_kelola_kelas.xml`) — Kelola anggota, materi, & tugas kelas.
- `TambahKontenActivity.kt` (`activity_tambah_konten.xml`) — Form tambah materi & tugas.
- `TugasMandiriPengajarActivity.kt` (`activity_tugas_mandiri_pengajar.xml`) — Daftar tugas pengajar mandiri.
- `BuatKuisMandiriActivity.kt` (`activity_buat_kuis_mandiri.xml`) — Form pembuat kuis mandiri.
- `PresensiPengajarActivity.kt` (`activity_presensi_pengajar.xml`) — Kelola presensi pengajar mandiri.
- `PenilaianTugasActivity.kt` (`activity_penilaian_tugas.xml`) — Form penilaian tugas pelajar.
- `HasilKuisPengajarActivity.kt` (`activity_hasil_kuis_pengajar.xml`) — Hasil kuis pengajar mandiri.
- `NilaiPelajarActivity.kt` (`activity_nilai_pelajar.xml`) — Rekapitulasi nilai pelajar.

#### 3. Layar Bersama yang Terkait Mandiri
- `HomeActivity.kt` (`activity_home.xml`) — Home screen saat mode mandiri aktif (memuat `ClassUi.homeCard`).
- `ProfilMenuActivity.kt`, `ProfilSayaActivity.kt`, `EditProfilActivity.kt` — Menu dan edit profil user.

---

## 4. Gaya Per Komponen & Pasangan Kode Kotlin / XML

### A. Top Bar / App Bar
- **Kotlin Source**: `UiKit.topBar` ([UiKit.kt:280](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L280)) *(Pilihan Layar Utama — Dikonfirmasi Teman)*
```kotlin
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
```
- **Padanan XML**:
```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:gravity="center_vertical"
    android:orientation="horizontal"
    android:paddingHorizontal="20dp"
    android:paddingTop="16dp"
    android:paddingBottom="8dp">

    <ImageView
        android:id="@+id/btnBack"
        android:layout_width="32dp"
        android:layout_height="32dp"
        android:contentDescription="Kembali"
        android:src="@drawable/ic_back"
        app:tint="#19365F" />

    <TextView
        android:id="@+id/tvTitle"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="16dp"
        android:fontFamily="sans-serif-medium"
        android:textColor="#19365F"
        android:textSize="20sp"
        android:textStyle="bold"
        tools:text="Judul Layar" />
</LinearLayout>
```

---

### B. Bottom Navigation
- **Status Mode Mandiri**: **TIDAK ADA**. Mode Mandiri tidak menggunakan Bottom Navigation global lima tab. Navigasi bawah menggunakan `UiKit.bottomBar` (area tombol aksi bawah layar — [UiKit.kt:300](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L300)).

---

### C. Kartu Kelas (Class Card)
- **Kotlin Source**: `ClassUi.listCard` ([ClassUi.kt:40](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L40)) & `ClassCards.teacherClassCard` ([ClassCards.kt:60](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassCards.kt#L60)) *(Pilihan Layar Utama — Dikonfirmasi Teman)*
```kotlin
fun listCard(activity: Activity, info: ClassInfo, onClick: () -> Unit): View {
    val card = UiKit.card(activity).apply {
        setPadding(activity.px(16), activity.px(16), activity.px(16), activity.px(14))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }
    // Komponen internal...
    return card
}
```
- **Padanan XML + Drawable Shape**:
```xml
<!-- bg_mandiri_card.xml -->
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#FFFFFF" />
    <corners android:radius="12dp" />
    <stroke android:width="1dp" android:color="#DCE7F4" />
</shape>
```
```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="@drawable/bg_mandiri_card"
    android:clickable="true"
    android:focusable="true"
    android:orientation="vertical"
    android:padding="16dp">
    <!-- Isi kartu kelas -->
</LinearLayout>
```

---

### D. Kartu Tugas / Kuis / Materi
- **Kotlin Source**: `UiKit.card` ([UiKit.kt:170](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L170)) & `ClassUi.chip` ([ClassUi.kt:15](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L15))
```kotlin
fun card(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
    orientation = LinearLayout.VERTICAL
    background = rounded(ctx, Color.WHITE, 12, BORDER)
}
```
- **Padanan XML**: Penampung `LinearLayout` berlatar belakang `@drawable/bg_mandiri_card` dengan *padding* `16dp` dan sudut `12dp`. *(Dikonfirmasi Teman)*

---

### E. Tombol Primer, Sekunder & Danger
- **Kotlin Source**: `UiKit.primaryButton` ([UiKit.kt:315](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L315)), `UiKit.outlineButton` ([UiKit.kt:325](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L325)), `UiKit.dangerButton` ([UiKit.kt:335](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L335)) *(Pilihan Layar Utama — Dikonfirmasi Teman)*
```kotlin
fun primaryButton(ctx: Context, label: String, onClick: () -> Unit): TextView =
    tv(ctx, label, 16f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER
        background = rounded(ctx, PRIMARY, 10)
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(52))
    }
```
- **Padanan XML + Drawable Shape**:
```xml
<!-- bg_mandiri_btn_primary.xml -->
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#1D5EFF" />
    <corners android:radius="10dp" />
</shape>
```
```xml
<TextView
    android:layout_width="match_parent"
    android:layout_height="52dp"
    android:background="@drawable/bg_mandiri_btn_primary"
    android:gravity="center"
    android:text="Tombol Primer"
    android:textColor="#FFFFFF"
    android:textSize="16sp"
    android:textStyle="bold" />
```

---

### F. Chip Filter & Tab
- **Kotlin Source**: `ClassUi.chip` ([ClassUi.kt:15](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L15)) & `ClassUi.statusChip` ([ClassUi.kt:30](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L30)) *(Dikonfirmasi Teman)*
```kotlin
fun chip(activity: Activity, label: String, textColor: Int = UiKit.PRIMARY, bg: Int = UiKit.SOFT): TextView =
    UiKit.tv(activity, label, 11.5f, textColor, true).apply {
        background = UiKit.rounded(activity, bg, 100)
        setPadding(activity.px(10), activity.px(3), activity.px(10), activity.px(3))
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
```
- **Padanan XML**:
```xml
<TextView
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:background="@drawable/bg_mandiri_chip_soft"
    android:paddingHorizontal="10dp"
    android:paddingVertical="3dp"
    android:textColor="#1D5EFF"
    android:textSize="11.5sp"
    android:textStyle="bold" />
```

---

### G. Kolom Pencarian & Input Form
- **Kotlin Source**: `UiKit.input` ([UiKit.kt:340](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L340)) *(Dikonfirmasi Teman)*
```kotlin
fun input(ctx: Context, hint: String, isPassword: Boolean = false): EditText =
    EditText(ctx).apply {
        this.hint = hint
        setHintTextColor(MUTED)
        setTextColor(NAVY)
        textSize = 14f
        background = rounded(ctx, Color.WHITE, 10, BORDER)
        setPadding(ctx.px(14), ctx.px(12), ctx.px(14), ctx.px(12))
        layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(48))
    }
```
- **Padanan XML**:
```xml
<EditText
    android:layout_width="match_parent"
    android:layout_height="48dp"
    android:background="@drawable/bg_mandiri_input"
    android:hint="Cari kelas..."
    android:paddingHorizontal="14dp"
    android:paddingVertical="12dp"
    android:textColor="#19365F"
    android:textColorHint="#7186A5"
    android:textSize="14sp" />
```

---

### H. Kartu Statistik / Ringkasan Angka
- **Kotlin Source**: `ClassCards.statsRow` ([ClassCards.kt:20](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassCards.kt#L20))
```kotlin
fun statsRow(activity: Activity, peserta: Int, materi: Int, tugas: Int, kuis: Int): View {
    // Membangun 4 kolom ringkasan angka (Peserta, Materi, Tugas, Kuis)
    // dengan ikon 14dp #7186A5 + angka 14sp bold #19365F.
}
```

---

### I. Item Daftar & Divider
- **Kotlin Source**: `UiKit.divider` ([UiKit.kt:165](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L165)) & `UiKit.menuRow` ([UiKit.kt:355](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L355))
```kotlin
fun divider(ctx: Context): View = View(ctx).apply {
    setBackgroundColor(BORDER)
    layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(1))
}
```

---

### J. Empty State
- **Kotlin Source**: `UiKit.emptyState` ([UiKit.kt:250](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L250))
```kotlin
fun emptyState(ctx: Context, title: String, message: String, iconRes: Int = R.drawable.ic_inbox): LinearLayout {
    // Wadah terpusat dengan lingkaran badge 80dp (ikon 36dp #1D5EFF)
    // + Judul 18sp bold #19365F + Deskripsi 13sp #7186A5.
}
```

---

### K. Bottom Sheet & Dialog
- **Kotlin Source**: `ClassActionSheet.show` ([ClassActionSheet.kt:20](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassActionSheet.kt#L20)) *(Dikonfirmasi Teman)*
- **Spesifikasi**: Bottom sheet dengan sudut atas membulat `20dp` berlatar belakang `#FFFFFF`, pegangan horizontal `40dp x 4dp` warna `#CDD6E4`, judul `18sp` bold `#19365F`, dan baris aksi berukuran `44dp x 44dp` dengan ikon `20dp`.

---

### L. Layar Sukses Reusable
- **Kotlin Source**: `SuccessScreen.build` ([SuccessScreen.kt:15](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/SuccessScreen.kt#L15))
- **Spesifikasi**: Badge centang hijau `96dp` (`#1FAF6E`), Judul `22sp` bold `#19365F`, Subjudul `13.5sp` `#7186A5`, Kartu ringkasan informasi, dan baris bottom bar dua tombol.

---

### M. Status Bar & Navigation Bar
- **Kotlin Source**: `UiKit.root` ([UiKit.kt:270](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L270))
```kotlin
fun root(activity: Activity): LinearLayout {
    activity.window.statusBarColor = BG
    activity.window.navigationBarColor = BG
    // Mengatur warna latar belakang #F5FAFF dan windowLightStatusBar = true
}
```

---

## 5. Daftar Ikon Vektor Mode Mandiri

| Nama Drawable | Tempat Digunakan | Ukuran | Tint Default |
| :--- | :--- | :--- | :--- |
| `ic_back` | Top bar semua layar mandiri | 32dp / 22dp | `#19365F` |
| `ic_search` | Search input & halaman pencarian | 18dp / 20dp | `#7186A5` |
| `ic_filter` | Tombol filter | 20dp | `#1D5EFF` |
| `ic_book` | Kartu kelas, modul materi | 22dp / 24dp | `@color/white` / `#1D5EFF` |
| `ic_description` | Tugas & lampiran dokumen | 20dp / 24dp | `#7186A5` / `#1D5EFF` |
| `ic_clock` | Jadwal & tenggat waktu | 14dp / 20dp | `#7186A5` |
| `ic_people` / `ic_users` | Jumlah peserta kelas | 14dp / 20dp | `#7186A5` |
| `ic_more_vert` | Menu titik tiga | 14dp / 22dp | `#7186A5` |
| `ic_check` / `ic_check_circle` | Kuis, status selesai, layar sukses | 20dp / 48dp | `#1FAF6E` / `@color/white` |
| `ic_info` | Info box komponen | 20dp | `#1D5EFF` |
| `ic_logout` | Danger button / tombol keluar | 22dp | `#FF4D6A` |

---

## 6. Klasifikasi Resource

### A. Resource Bersama (Shared Resources)
- `colors.xml`: `@color/white` (`#FFFFFFFF`), `@color/black` (`#FF000000`). **JANGAN DIUBAH NILAINYA**.
- `themes.xml`: `@style/Base.Theme.TemanStudi` (`colorPrimary` = `#1D5EFF`, `statusBarColor` = `#F5FAFF`). **JANGAN DIUBAH NILAINYA**.
- Drawable Ikon: `ic_back`, `ic_more_vert`, `ic_search`, `ic_person`, `ic_check`. **JANGAN DIUBAH NILAINYA**.

### B. Resource Khusus Mandiri
- Token UI terprogram di `UiKit.kt` (`UiKit.BG`, `UiKit.NAVY`, `UiKit.MUTED`, `UiKit.PRIMARY`, `UiKit.BORDER`, `UiKit.SOFT`).
- Helper komponen `ClassCards.kt`, `ClassUi.kt`, `ClassActionSheet.kt`, `SuccessScreen.kt`.

---

## 7. Ketidakkonsistenan & Pilihan Layar Utama (Dikonfirmasi Teman)

1. **Sudut Kartu Daftar vs Container Utama**:
   - Nilai A: `16dp` di `UiKit.card` ([UiKit.kt:170](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L170)) -> **Didefinisikan sebagai Wadah Besar (16dp)**. *(Dikonfirmasi Teman)*
   - Nilai B: `12dp` di `ClassCards.teacherClassCard` ([ClassCards.kt:60](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassCards.kt#L60)) & `ClassUi.listCard` ([ClassUi.kt:40](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/ClassUi.kt#L40)) -> **Didefinisikan sebagai Kartu Daftar (12dp)**. *(Pilihan Layar Utama — Dikonfirmasi Teman)*

2. **Ukuran Judul Top Bar (Header Title Size)**:
   - Nilai A: `20sp` bold di `UiKit.topBar` ([UiKit.kt:280](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L280)). *(Pilihan Layar Utama — Dikonfirmasi Teman)*
   - Nilai B: `22sp` bold di `SuccessScreen.build` ([SuccessScreen.kt:25](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/SuccessScreen.kt#L25)).
   - Nilai C: `18sp` bold di layout XML mandiri (`activity_detail_kelas_pelajar.xml:25`).

3. **Tinggi Tombol Utama**:
   - Nilai A: `52dp` di `UiKit.primaryButton` ([UiKit.kt:315](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L315)). *(Pilihan Layar Utama — Dikonfirmasi Teman)*
   - Nilai B: `48dp` di layout XML mandiri (`activity_buat_kelas.xml:85`).

---

## 8. Perbedaan Nilai Figma vs Kode Mandiri

| Token Kode Mandiri | Nilai Kode Mandiri | Nilai Figma (Dev Mode) | Selisih & Catatan |
| :--- | :--- | :--- | :--- |
| **`UiKit.BG`** | `#F5FAFF` ([UiKit.kt:34](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L34)) | `#F7FBFF` | Selisih kecerahan latar (Figma 2% lebih terang) |
| **`UiKit.NAVY`** | `#19365F` ([UiKit.kt:35](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L35)) | `#19345D` | Perbedaan nilai heksadesimal 2 digit pada komponen Blue |
| **`UiKit.MUTED`** | `#7186A5` ([UiKit.kt:36](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L36)) | `#74869F` | Perbedaan nilai heksadesimal 2 digit pada komponen Red & Blue |
| **`UiKit.PRIMARY`** | `#1D5EFF` ([UiKit.kt:37](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L37)) | `#165DFF` | Perbedaan tingkat kejenuhan warna biru |
| **`UiKit.BORDER`** | `#DCE7F4` ([UiKit.kt:38](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L38)) | `#E1EAF4` / `#BAD4EA` | Perbedaan kecerahan garis tepi kartu |
| **`UiKit.SOFT`** | `#E8F0FF` ([UiKit.kt:39](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L39)) | `#EAF3FF` / `#F1F6FB` | Perbedaan warna latar chip lembut |
| **`UiKit.DANGER`** | `#FF4D6A` ([UiKit.kt:40](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L40)) | `#FF6171` | Perbedaan gradasi merah |
| **`UiKit.SUCCESS`** | `#1FAF6E` ([UiKit.kt:42](file:///C:/Users/Huseinnn/AndroidStudioProjects/projectMobile/app/src/main/java/com/example/projectmobile/UiKit.kt#L42)) | `#19B56C` | Perbedaan gradasi hijau |

---

## 9. Hal Yang TIDAK TERBUKTI / Perlu Konfirmasi Manual
- **Uji Perangkat Fisik (Screen Density)**: Pengukuran dp pada `UiKit.px()` bergantung pada `resources.displayMetrics.density` sistem, sehingga perlu diuji secara visual pada perangkat fisik dengan density bervariasi.
