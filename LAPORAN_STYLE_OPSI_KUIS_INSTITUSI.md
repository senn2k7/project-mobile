# Laporan: Style Card Jawaban Pilihan Ganda — Kuis Pelajar Institusi

## Scope
Menyelaraskan tampilan card jawaban pilihan ganda di **Kuis Pelajar Institusi** (`MulaiKuisPelajarActivity` + `item_opsi_jawaban_pelajar.xml`) dengan style yang sudah ada di **Kuis Pelajar Mandiri** (`PelajarOpsiAdapter.kt`).

## Perbandingan Saat Ini

### Kuis Pelajar Mandiri (reference — `PelajarOpsiAdapter.kt`)
- **Card background**: GradientDrawable dengan cornerRadius 12dp, stroke 1dp
  - **Selected**: fill `#E8F2FF` (inst_soft), stroke `#1D5EFF` (inst_primary), 2dp
  - **Unselected**: fill `#FFFFFF` (white), stroke `#DCE7F4` (inst_border), 1dp
- **Badge kode (A/B/C/D)**: Rounded 8dp
  - **Selected**: fill `#1D5EFF` (inst_primary), text `#FFFFFF` (white)
  - **Unselected**: fill `#E8F2FF` (inst_soft), text `#1D5EFF` (inst_primary)
- **Teks jawaban**: 15sp, warna NAVY
- **Padding card**: 14dp semua sisi
- **Gap antar card**: 12dp (top margin di `content.addView`)

### Kuis Pelajar Institusi (target — `item_opsi_jawaban_pelajar.xml` + `MulaiKuisPelajarActivity.kt`)
- **Card (XML)**: CardView dengan `cardCornerRadius="12dp"`, `cardElevation="1dp"`, `strokeColor="#DCE7F4"`, `strokeWidth="1dp"`
  - **Tidak ada state selected/unselected** di XML — semua card identik
- **Badge kode (XML)**: `bg_chip_soft_blue` (fill `#E8F2FF`, radius 8dp), text `#1D5EFF`, 13sp bold
  - **Tidak berubah saat selected**
- **Teks jawaban (XML)**: 14sp, `#19365F` (navy), sans-serif
- **Adapter Kotlin** (`OpsiAdapter` di `MulaiKuisPelajarActivity.kt`):
  - Badge: `inst_bg_chip_soft` (selected) vs `inst_bg_chip_info` (unselected) — keduanya fill `inst_soft`, radius berbeda (100dp vs 8dp)
  - Card background: `inst_soft` (selected) vs `inst_white` (unselected) — **tidak ada stroke**
  - Badge text: `Color.WHITE` (selected) vs `inst_primary` (unselected)
  - Padding: 14dp (sama)

## Perbedaan Utama

| Aspek | Mandiri (reference) | Institusi (saat ini) | Status |
|---|---|---|---|
| Card stroke selected | `#1D5EFF` 2dp | Tidak ada | ❌ |
| Card stroke unselected | `#DCE7F4` 1dp | `#DCE7F4` 1dp (via XML) | ✅ |
| Card fill selected | `#E8F2FF` | `#E8F0FF` (inst_soft) | ⚠️ Hampir sama |
| Badge selected fill | `#1D5EFF` (solid primary) | `inst_soft` (soft blue) | ❌ |
| Badge unselected fill | `#E8F2FF` (soft) | `inst_soft` (soft blue) | ✅ Sama |
| Badge radius | 8dp | 8dp (unselected) / 100dp (selected) | ❌ |
| Badge text selected | White | White | ✅ |
| Badge text unselected | `#1D5EFF` | `#1D5EFF` | ✅ |
| Teks jawaban size | 15sp | 14sp | ⚠️ |
| Teks jawaban font | sans-serif | sans-serif-medium | ⚠️ |

## Perubahan yang Direncanakan

### 1. `item_opsi_jawaban_pelajar.xml`
- **Hapus** `app:strokeColor` dan `app:strokeWidth` dari CardView (karena stroke akan dihandle programmatic)
- **Ganti** `android:fontFamily="sans-serif-medium"` pada `tvKodeOpsi` → `sans-serif` (atau hapus fontFamily agar pakai default)
- **Ganti** `android:fontFamily="sans-serif"` pada `tvTeksOpsi` → `sans-serif-medium` (sesuai reference)
- **Ganti** `android:textSize="14sp"` pada `tvTeksOpsi` → `15sp`
- **Ganti** `android:textColor="#19365F"` pada `tvTeksOpsi` → `@color/inst_navy`
- **Ganti** `android:textColor="#1D5EFF"` pada `tvKodeOpsi` → `@color/inst_primary`
- **Ganti** `@drawable/bg_chip_soft_blue` pada `tvKodeOpsi` → `@drawable/inst_bg_chip_soft` (unselected state)
- **Hapus** `android:textStyle="bold"` dari `tvKodeOpsi` (reference tidak bold)

### 2. `MulaiKuisPelajarActivity.kt` — `OpsiAdapter.onBindViewHolder`
- **Card background**: Gunakan `GradientDrawable` programmatic (mirip `PelajarOpsiAdapter`):
  - Selected: fill `inst_soft` (`#E8F0FF`), stroke `inst_primary` (`#1D5EFF`) 2dp, radius 12dp
  - Unselected: fill `inst_white` (`#FFFFFF`), stroke `inst_border` (`#DCE7F4`) 1dp, radius 12dp
- **Badge kode selected**: Ganti dari `inst_bg_chip_soft` → `GradientDrawable` solid `inst_primary` dengan radius 8dp
- **Badge kode unselected**: Tetap `inst_bg_chip_info` (atau `inst_bg_chip_soft` — keduanya `inst_soft`)
- **Badge text selected**: Tetap `Color.WHITE`
- **Badge text unselected**: Tetap `inst_primary`

### 3. `activity_mulai_kuis_pelajar.xml`
- **Ganti** `android:background="#F5FAFF"` → `@color/inst_bg`
- **Ganti** `android:fontFamily="sans-serif-medium"` pada `tvProgressSoal` → `sans-serif`
- **Ganti** `android:textColor="#19365F"` pada `tvProgressSoal` → `@color/inst_navy`
- **Ganti** `android:textColor="#1D5EFF"` pada `tvTimer` → `@color/inst_primary`
- **Ganti** `android:fontFamily="sans-serif-medium"` pada `tvPertanyaan` → `sans-serif-medium` (tetap)
- **Ganti** `android:textColor="#19365F"` pada `tvPertanyaan` → `@color/inst_navy`
- **Ganti** `android:progressTint="#1D5EFF"` pada `progressBar` → `@color/inst_primary`
- **Ganti** `android:fontFamily="sans-serif-medium"` pada `btnSebelumnya`/`btnSelanjutnya` → `sans-serif-medium` (tetap)
- **Ganti** `android:textColor` pada tombol → `@color/inst_primary` / `@color/inst_white`

## File yang Akan Disentuh
1. `app/src/main/res/layout/item_opsi_jawaban_pelajar.xml`
2. `app/src/main/java/com/example/projectmobile/MulaiKuisPelajarActivity.kt`
3. `app/src/main/res/layout/activity_mulai_kuis_pelajar.xml`

## Langkah Verifikasi
1. Build `:app:assembleDebug`
2. `adb install -r` APK
3. Buka aplikasi → Pelajar Institusi → Detail Kelas → Tab Kuis → Tap "Mulai Kuis"
4. Periksa card jawaban: selected state harus ada stroke biru, badge solid biru
5. Unselected state harus stroke abu-abu tipis, badge biru lembut

## Keputusan
- **A**: Apakah hanya style card jawaban yang perlu disamakan, atau juga layout activity (background, timer, progress bar)? → **Semua** (A+B)
- **B**: Apakah badge kode selected harus solid primary (`#1D5EFF`) seperti reference mandiri? → **Ya**

Menunggu konfirmasi sebelum implementasi.
