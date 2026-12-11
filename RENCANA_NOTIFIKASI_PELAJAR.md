# RENCANA NOTIFIKASI PELAJAR INSTITUSI (Tahap A — Investasi & Rencana)

**Cakupan:** Hanya mode Pelajar Institusi. Mod Pengajar & file lain tidak disentuh.

---

## 1. Tanggal & Branch
- Tanggal: [12 Des 2026]  
- Branch: `style-institusi` (setelah cab0310)  
- Tujuan: Membangun halaman daftar notifikasi + detail notifikasi baru untuk Pelajar Institusi sesuai gambar 14 & 15.

---

## 2. File‑file yang akan dibuat / dimodifikasi

| # | File | Apa yang dilakukan | Catatan |
|---|------|-------------------|---------|
| 1 | `app/src/main/java/ui/pengajar/institui/PelajarNotifikasiRepository.kt` | Interface + 2 implementasi: `EmptyPelajarNotifikasiRepository` (flow kosong) & `FakePelajarNotifikasiRepository` (data statik). | Mirip pattern `PengajarNotifikasiRepository` namun hanya `Flow<List<Notification>>`. |
| 2 | `app/src/main/java/ui/pengajar/institusi/PelajarNotifikasiFake.kt` | `FakePelajarNotifikasiRepository` menyimpan `List<Notification>` fake (kecuali `useFakeData`). | Data statik mirip gambar 14 & 16; enum `NotificationType`. |
| 3 | `app/src/main/java/ui/pengajar/institusi/PengajarRepoConfig.kt` (baris 9) | Tambah `private val notifRepo by lazy { FakePelajarNotifikasiRepository() }` di dalam `PengajarRepositoryProvider` (hanya jika `useFakeData = true`). | `useFakeData` tetap `false` di release, hanya visual verifikasi. |
| 4 | `app/src/main/res/values/strings.xml` | Tambah string: `notifikasi`, `tandai_semua_dibaca`, `semua`, `belum_dibaca`, `dibaca`, `harian_ini`, `kemarin`, `notif_tipe_tugas`, `notif_tipe_deadline`, `notif_tipe_nilai`, `notif_tipe_kuis`, `notif_tipe_pengumuman`, `notif_tipe_materi`, plus label waktu `hh.mm`. | Gunakan token `inst_*` di layout, bukan hex. |
| 5 | `app/src/main/res/drawable/inst_bg_badge_neutral.xml` | Badge latar putih merah untuk chip “Sudah Dibaca”. | 6‑baris sesuai `inst_bg_badge_neutral.xml` sebelumnya. |
| 6 | `app/src/main/res/drawable/inst_bg_chip_status_muted.xml` | Chip non‑aktif abu‑abu. | Sama seperti K9. |
| 7 | `app/src/main/res/drawable/inst_bg_tile_icon_red.xml` | Ikon tile merah untuk “Nilai”. | Sama seperti K9. |
| 8 | `app/src/main/res/layout/activity_pelajar_notifikasi_institusi.xml` | Layout lengkap: header + back arrow + judul “Notifikasi” + pill counter “N belum dibaca” + 3 chip filter (Semua / Belum Dibaca / Dibaca) + RecyclerView daftar kartu + bottom‑nav tetap (5 tab, aktif Beranda). | Header menyatu body, tidak ada warna latar tambahan. |
| 9 | `app/src/main/res/layout/item_notifikasi_pelajar.xml` | Desain kartu notifikasi: ikon rounded‑square (warna per jenis), judul 1‑baris, waktu `HH.mm` di kanan atas, dot biru bila belum dibaca, body 2 baris maks, chevron kanan, padding 16dp. | Dua state: belum baca (background biru muda + dot) vs sudah baca (putih + border 1dp). |
| 10 | `app/src/main/java/ui/pengajar/institusi/PelajarNotifikasiAdapter.kt` | RecyclerView Adapter menyimpan `List<Notification>`, ViewHolder merender kartu sesuai state. | Gunakan DiffUtil, `tools:text` untuk preview. |
| 11 | `app/src/main/java/ui/pengajar/institusi/PelayarNotifikasiViewModel.kt` | `StateFlow<PengajarUiState<NotifUiModel>>` (Loading / Success / Empty / Error). `NotifUiModel` berisi `ringkasan (belumSelesai, menungguPenilaian, selesai)`, `activeFilter`, `groups (Hari Ini / Kemarin)`. `computeSummary` dihitung di ViewModel. | Mirip `AktivitasPelajarViewModel` pattern. |
| 12 | `app/src/main/java/ui/pengajar/institusi/NotifikasiInstitusiActivity.kt` | Entry point dari bell di `activity_beranda_pelajar_institusi.xml`. Menggunakan `UiKit.open(this, NotifikasiInstitusiActivity::class.java, role, mode)`. | `role`/`mode` dari intent sebelumnya. |
| 13 | `app/src/main/AndroidManifest.xml` | Pendaftaran `NotifikasiInstitusiActivity` (`android:exported="false"`). | Tambah di bawah aktivitas lain. |
| 14 | `app/src/main/java/ui/pengajar/institusi/PelajarBottomNavHelper.kt` | Tambah logika: saat tab **Aktivitas** aktif → garis `inst_bg_bottom_nav_line`, elevasi 8dp, padding 16/8/16/8dp; saat lain → `inst_bg_bottom_nav_line` (border 1dp) elevasi 0, padding 8/9/8/8dp. | Extend kondisi `isBeranda || activeTab.equals("Aktivitas")`. |
| 15 | `app/src/main/res/layout/activity_beranda_pelajar_institusi.xml` | Tambah `android:id="@+id/btnNotif"` pada ImageView bell, dan wiring `setOnClickListener` → `UiKit.open(this, NotifikasiInstitusiActivity::class.java, role, mode)`. | Tidak mengubah struktur layout, hanya menambahkan id + click. |
| 16 | `app/src/main/res/layout/activity_aktivitas_pelajar_institusi.xml` | **Tidak diubah** (sudah sesuai batch 3). | Untuk menghindari benturan konstrain. |

*Total file baru = 16, file dimodifikasi = 3 (RepoConfig + BottomNavHelper + strings + manifest).*

---

## 3. Desain UI (Ringkasan Visual)

| Elemen | Spesifikasi (dari image 14 & 15) |
|--------|---------------------------------|
| **Header** | Back arrow kiri (abu‑gelap), judul “Notifikasi” bold navy ~32‑34 sp, aksi kanan “Tandai semua dibaca” biru semi‑bold. Latar header transparan (mengesat ke body). |
| **Counter pill** | Biru muda `#EEF3FF` berisi angka `N` bold biru + teks “belum dibaca” abu‑gelap. Angka dinamis dari repository. |
| **Filter chips (3)** | Stadium/pill, tinggi 44‑48 dp, radius 12‑14 dp. <br>• **Semua** — aktif: bg solid biru `#2563EB`, teks putih. <br>• **Belum Dibaca** — non‑aktif: bg abu `#F1F3F7`, teks abu semi‑bold. <br>• **Dibaca** — non‑aktif: bg abu `#F1F3F7`, teks abu semi‑bold. |
| **Section header** | “Hari Ini” / “Kemarin” — bold navy, tidak sticky. |
| **Kartu notifikasi** | Ikon rounded‑square ~56×56 dp, radius 16‑18 dp, warna solid + glyph putih ~24‑28 dp. <br>• **Tugas Baru** → biru `#2563EB` ikon dokumen. <br>• **Pengingat Deadline** → oranye ikon kalender+jam. <br>• **Nilai Keluar** → hijau ikon centang lingkaran. <br>• **Kuis Baru** → ungu ikon clipboard. <br>• **Pengumuman Kelas** → navy ikon megafon. <br>• **Materi Baru** → biru cerah ikon buku terbuka. <br>Judul bold 16‑17 sp navy (1 baris, ellipsis). <br>Waktu kanan atas `HH.mm` dengan titik (mis. `09.30`) 12‑13 sp abu `#8A93A6`. <br>Dot biru ~8 dp jika belum dibaca. <br>Body 13‑14 sp abu, maks 2 baris + ellipsis. <br>Chevron `>` kanan. <br>Padding 16 dp, antar kartu 12‑14 dp. |
| **Two state kartu** | **Belum dibaca** → background tint biru sangat muda `#EEF3FF/#F3F7FF` + dot biru + judul lebih tegas. <br>**Sudah dibaca** → background putih `#FFFFFF`, border 1 dp `#E6EAF2`, tanpa dot, teks lebih pudar. |
| **Bottom Nav** | 5 tab Beranda/Kelas/AI/Aktivitas/Profil. Item non‑aktif ikon outline + label abu. Garis pemisah halus di atas navbar. Tab **Aktivitas** mendapat style solid `inst_bg_bottom_nav` + elevasi 8dp + padding 16/8/16/8dp (seperti K9). |
| **Navigasi detail** | Ketuk kartu → `NotifikasiInstitusiActivity` (detail seperti image 15): header back + judul notifikasi, satu kartu putih radius 16 px, border #E9EEF4, metadata “Kemarin · 16.15”, body teks, area bawah bisa dikosongkan atau ada tombol “Tandai Sudah Dibaca”. **Tidak ada bottom nav** di layar detail. |
| **Navigasi kembali** | Tombol back arrow → `finish()` kembali ke `BerandaPelajarInstitusiActivity` (bottom nav tetap Beranda aktif). |

---

## 4. Model Data (Notification)

```kotlin
data class Notification(
    val id: String,
    val title: String,
    val body: String,
    val `type`: NotificationType,   // ASSIGNMENT, DEADLINE, GRADE, QUIZ, ANNOUNCEMENT, MATERIAL
    val isRead: Boolean,
    val createdAt: Long,            // epoch millis
    val iconRes: Int                // drawable reference (ic_assignment, ic_calendar, …)
)

enum class NotificationType {
    ASSIGNMENT, DEADLINE, GRADE, QUIZ, ANNOUNCEMENT, MATERIAL
}
```

- `createdAt` disimpan sebagai timestamp (tidak hardcode string `“09.30”`).  
- `iconRes` dipetakan dari `NotificationType` ke drawable (`ic_assignment`, `ic_calendar`, `ic_check_circle`, `ic_clipboard`, `ic_megaphone`, `ic_book`).  
- **Larangan:** `if (title == "Tugas Baru") warna = biru` — harus pakai `type`.

---

## 5. Routing & Intent Extras (mirip pattern detail aktivitas)

| Extra | Deskripsi |
|-------|-----------|
| `EXTRA_NOTIF_ID` | ID notifikasi (String). |
| `EXTRA_ROLE` | `ROLE_PELAJAR` / `ROLE_PENGARJ` dari `PilihPeranActivity`. |
| `EXTRA_MODE_PEMBELAJARAN` | `MODE_INSTITUSI` / `MODE_MANDIRI` dari `ModePembelajaranActivity`. |

- Dari `BerandaPelajarInstitusiActivity` → klik bell → `UiKit.open(this, NotifikasiInstitusiActivity::class.java, role, mode)`.  
- Dari `NotifikasiInstitusiActivity` → back → kembali ke `BerandaPelajarInstitusiActivity`.  
- Setiap kartu notifikasi juga bisa dipasang `onClick` yang membawa ke `NotifikasiInstitusiActivity` dengan `EXTRA_NOTIF_ID`; detail activity menampilkan kartu sesuai `id`.

---

## 6. ViewModel & Flow (Notifikasi Institusi)

```kotlin
data class NotifUiModel(
    val ringkasan: NotifRingkasan,   // belumSelesai, menungguPenilaian, selesai
    val activeFilter: NotifFilter,   // SEMUA, BELUM_DIBACA, DIBACA
    val groups: List<NotifGroup>      // tiap grup: tipeGrup (HARI_INI / KEMARIN) + items
)

enum class NotifFilter { SEMUA, BELUM_DIBACA, DIBACA }
data class NotifRingkasan(val belumSelesai: Int, val menungguPenilaian: Int, val selesai: Int)
data class NotifGroup(val tipeGrup: NotifTipeGrup, val dateStartMillis: Long, val items: List<Notification>)
enum class NotifTipeGrup { HARI_INI, KEMARIN }
```

- `PelajarNotifikasiViewModel` mengambil `Flow<List<Notification>>` dari `providePelajarNotifikasiRepo()`.  
- `computeSummary` menghitung `belumSelesai`, `menungguPenilaian`, `selesai` berdasarkan `isRead` & `type`.  
- `groupItems` mengelompokkan berdasarkan `createdAt` ke `Hari Ini` / `Kemarin`.  
- UI mengobservasi `uiState.collectLatest` dan menampilkan: loading skeleton, empty state “Belum ada notifikasi”, error toast, atau RecyclerView daftar.

---

## 7. Data Buat `FakePelajarNotifikasiRepository`

Data statis minimal 6‑8 notifikasi sesuai image 14 (misal):

| id | type | title (pendek) | body | createdAt (ms) | isRead |
|----|------|----------------|------|----------------|--------|
| n1 | ASSIGNMENT | Tugas Baru | Dosen memberikan tugas baru … | `now - 2h` | false |
| n2 | DEADLINE | Pengingat Deadline | Tugas UI Login Android harus dikumpulkan hari ini | `now - 3h` | false |
| n3 | GRADE | Nilai Keluar | Nilai tugas Basis Data sudah diterbitkan | `now - 5h` | false |
| n4 | QUIZ | Kuis Baru | Terdapat kuis baru pada mata kuliah Sistem Cerdas | `now - 7h` | true |
| n5 | ANNOUNCEMENT | Pengumuman Kelas | Dosen memberikan pengumuman baru | `now - 1d` | false |
| n6 | MATERIAL | Materi Baru | Materi pembelajaran baru telah ditambahkan | `now - 1d + 1h` | true |

- `Fake` mengembalikan `flowOf(list)` di `getNotifications()`.  
- `Empty` mengembalikan `flowOf(emptyList())`.  

---

## 8. Build & Verifikasi

1. `./gradlew.bat :app:assembleDebug` → `BUILD SUCCESSFUL`.  
2. `adb install` ke HP, lalu `monkey -p com.example.projectmobile -c android.intent.category.LAUNCHER 1` → pilih mode Institusi → tap bell → pasti terbuka `NotifikasiInstitusiActivity`.  
3. Screenshot hasil dan `vision_analyze` vs image 14/15 perbaikan visual (header, counter pill, chip, kartu state, bottom nav).  
4. `./gradlew.bat :app:testDebugUnitTest` → semua test lolos, `useFakeData = false` tetap.

---

## 9. Checklist “SELESAI” (definisi dari ATURAN_AI.md)

- [ ] Build lancar (`./gradlew :app:assembleDebug`).  
- [ ] Jalur navigasi dari layar utama sampai tiap layar tahap ini tertera dengan nama class.  
- [ ] Bukti pencarian string dummy ada di file Fake (hanya).  
- [ ] Default repository = Empty (`useFakeData = false`).  
- [ ] `CATATAN_TAHAP.md` diperbarui dengan file‑file baru/modifikasi.  
- [ ] Teks data (`android:text`) hanya di `strings.xml`, bukan di layout/kode selain itu.  

**Setelah persetujuan, saya akan menjalankan Batch 1 (membuat file 1‑7) dan build‑test.**

--- 

*File ini hanya sebagai rencana (Tahap A). Silakan konfirm atau ajukan perubahannya sebelum kode dibuat.*