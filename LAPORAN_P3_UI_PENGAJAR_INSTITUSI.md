# LAPORAN P3 — Ruang Lingkup Token inst_*, Font, dan Strings Pengajar Institusi

Tanggal: 2026-12-13
Branch: main (HEAD 298a65a sesudah P2)

## Ringkasan
Rapikan warna/font/teks hardcoded modul Pengajar Institusi ke token `inst_*` dan `strings.xml`. Total 28 file berubah (449 insertions, 395 deletions). Build hijau: `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL.

## Batch 1 — Layout XML (11 file)
- Hex `#19365F/#1D5EFF/#1E293B/#7186A5/#94A3B8/#DCE7F4/#E2E8F0/#F5FAFF` → `@color/inst_*` (`inst_navy, inst_primary, inst_muted, inst_hint, inst_border, inst_bg`).
- `@color/white` → `@color/inst_white`.
- `sans-serif-medium` → `sans-serif`.
- 40 label UI statis dipindah ke `strings.xml` (`inst_pengajar_*`): judul tab, hint cari, label stat seperti "Tugas Aktif", "Detail Kelas", dll.
- Sisa teks hardcoded di layout hanya contoh/data (nama kelas, tanggal sampel, `Semua (25)`) — sengaja, terikat data dinamis.
- 4 layout tanpa perubahan: `activity_pengajar_diskusi.xml`, `activity_pengajar_notifikasi_institusi.xml`, `activity_pengajar_penilaian_tugas.xml`, `item_notifikasi_pengajar.xml` (sudah bersih).

## Batch 2 — Kotlin Activity (10 file + 1 adapter)
- `Color.rgb(...)` / `Color.parseColor("#...")` / `Color.WHITE` → `ContextCompat.getColor(this@ClassName, R.color.inst_*)`.
- Mapping warna tidak persis token disamakan ke token terdekat: `rgb(117,139,169)→inst_muted`, `#F8FAFC→inst_bg`, `#E53935→inst_status_red`, `#FB8C00→inst_orange`, `#8A5CF5→inst_purple`, `rgb(33,96,245)→inst_primary`, `rgb(244,67,54)→inst_status_red`, `rgb(0,150,136)→inst_success`, `rgb(103,58,183)→inst_purple`.
- `PengajarTugasAdapter`: pakai `itemView.context` (konteks ViewHolder valid).
- File: PengajarTambahKontenActivity, PengajarNilaiHasilKuisActivity, PengajarDetailHasilKuisActivity, PengajarSuksesActivity, PengajarPresensiManualInstitusiActivity, PengajarKelasSayaActivity, PengajarDetailTugasActivity, PengajarDetailKelasActivity, PengajarBerandaActivity, PengajarPengumpulanTugasActivity, PengajarTugasAdapter.

## Batch 3 — Utils + call site lintas modul
- `PengajarUtils.kt`: `FileIconMapper.getInfo(context, ...)` dan `NameUtils.getWarnaAvatar(context, ...)` sekarang terima Context, warna via `ContextCompat.getColor`.
- Call site diperbarui (9 titik): PengajarDetailHasilKuisActivity, PengajarNilaiHasilKuisActivity, PengajarPengumpulanAdapters (adapter, `itemView.context`), PengajarPenilaianTugasActivity, DetailKelasPelajarInstitusiActivity (Pelajar), PelajarFileMateriAdapter (Pelajar).

## Sisa disengaja
- `PengajarKelasAdapter.kt:59` `Color.parseColor(kelas.warna)` — warna dari data model, bukan hardcoded; tidak bisa dipetakan ke token tanpa mengubah model data.
- `Color.TRANSPARENT` di PengajarTambahKontenActivity — bukan pelanggaran token.
- Warning deprecation lama (`statusBarColor` dll) tidak disentuh.

## Verifikasi
- BUILD SUCCESSFUL (assembleDebug + testDebugUnitTest).
- Sisa `Color.rgb/parseColor/WHITE` di modul pengajar: 1 baris data-driven di atas.
- Install perangkat HUYTXKGQVKTSQ4VC sukses, user cek manual dan konfirmasi benar semua (tidak ada crash, warna/font/teks normal termasuk sisi Pelajar).
