# LAPORAN: Penyesuaian halaman Notifikasi (mode Pelajar Mandiri) dengan referensi Pelajar Institusi

Tujuan laporan: memetakan halaman Notifikasi di mode Pelajar Institusi sebagai acuan visual (warna, icon, card, tata letak, string) untuk halaman Notifikasi pada mode Pelajar Mandiri. Laporan ini adalah laporan Tahap A (investigasi) — belum ada perubahan kode.

---

## 1. Ringkasan eksekutif

- **Target (mode Pelajar Mandiri):** halaman pusat notifikasi yang dipakai pelajar mandiri, dibuka dari tombol lonceng (bell) di `HomeActivity` → `UiKit.open(this, PusatNotifikasiActivity::class.java, role, mode)` (HomeActivity.kt:579 dan HomeActivity.kt:1431). Activity dipakai untuk **kedua peran mandiri** (role dibaca dari intent, lihat `UiKit.roleOf` / `UiKit.modeOf`; `PusatNotifikasiActivity` membuka rute sesuai role).
- **Referensi (mode Pelajar Institusi):** halaman daftar notifikasi pelajar, dibuka dari `BerandaPelajarInstitusiActivity.kt:120` (`Intent(this, NotifikasiInstitusiActivity::class.java)`) → `NotifikasiInstitusiActivity` (AndroidManifest.xml:78-81). Ada juga halaman detailnya: `NotifikasiDetailInstitusiActivity` (AndroidManifest.xml:83-87), yang dibuka dari adapter item (NotifikasiInstitusiActivity.kt:73-90) dengan extras `EXTRA_NOTIF_ID/TITLE/BODY/TYPE/TIME/READ`.
- **Catatan:** `NotifikasiActivity` (AndroidManifest.xml:293-295) adalah **halaman Preferensi Notifikasi** (programmatic, toggle saklar via UiKit), bukan halaman daftar — bukan target. `PusatNotifikasiActivity` juga berfungsi sebagai pusat notifikasi untuk **pengajar mandiri** (shared screen, dibaca `role` dari intent). Perubahan pada shared screen berdampak ke kedua peran mandiri — ini menjadi opsi keputusan D.

## 2. Files yang dibandingkan (reference vs target)

| Area | Reference (Pelajar Institusi) | Target (Pelajar Mandiri) |
|---|---|---|
| List Activity | `NotifikasiInstitusiActivity.kt` (paket `com.example.projectmobile`) | `PusatNotifikasiActivity.kt` (paket `com.example.projectmobile`) |
| List layout | `res/layout/activity_pelajar_notifikasi_institusi.xml` | `res/layout/activity_pusat_notifikasi.xml` |
| List item | `res/layout/item_notifikasi_pelajar.xml`, `res/layout/item_notifikasi_group_header.xml` | `res/layout/item_pusat_notifikasi.xml` |
| List adapter | `PelajarNotifikasiAdapter.kt` (root package; rows `NotifikasiRow` Header/Item; inflate `item_notifikasi_group_header`, `item_notifikasi_pelajar`) | `PusatNotifikasiAdapter.kt` (root package; inflate `item_pusat_notifikasi`) |
| Detail | `NotifikasiDetailInstitusiActivity.kt` + `res/layout/activity_notifikasi_detail_institusi.xml` | tidak ada (target membuka rute kategori langsung) |
| ViewModel/logic/model (reference) | `ui/pengajar/institusi/`: `PelajarNotifikasiViewModel.kt`, `PelajarNotifikasiLogic.kt`, `PelajarNotifikasiRepository.kt` (enum `TipeNotifikasiPelajar`, `NotifikasiPelajar`), `PelajarNotifikasiFake.kt`, `NotifFilter.kt`, `TipeGrupNotif.kt`, `NotifUiModel` | tidak ada (target pakai `NotificationStore` + `NotifikasiItem` di `NotificationStore.kt`) |
| Data (reference) | `PengajarRepositoryProvider.provideNotifikasiPelajarRepo()` → fake/empty repo | `NotificationStore.build(ctx, role, mode)` (local stores: `ClassStore`, `TaskStore`, `QuizStore`, `AgendaStore`, `TeacherClassStore`) |
| Drawables referensi (semua sudah ada) | `inst_bg_pill_counter`, `inst_bg_chip_filter_active`, `inst_bg_chip_filter_inactive`, `inst_bg_notif_card_read`, `inst_bg_notif_card_unread`, `inst_bg_icon_r14`, `inst_bg_notif_dot`, `inst_bg_card_large`, `ic_back`, `ic_description`, `ic_calendar_clock`, `ic_check_circle`, `ic_nav_clipboard`, `ic_megaphone`, `ic_book`, `ic_chevron_right` | `bg_notif_chip_selected`, `bg_notif_chip_unselected`, `bg_notif_card`, `bg_notif_icon_info`, `bg_notif_icon_tugas`, `bg_notif_icon_kuis`, `bg_notif_icon_materi`, `bg_notif_dot`, `bg_notif_empty_circle` |

## 3. Bagian yang IDENTIK (sudah cocok, tidak perlu diubah)

- Kedua sisi memakai bg layar `@color/inst_bg` (reference) vs `#F5FAFF` hardcoded (target) — warna tersebut sama nilai (#F5FAFF), jadi target perlu diganti ke `@color/inst_bg`.
- Kedua sisi punya tombol kembali (`ic_back`) dan judul "Notifikasi".
- Kedua sisi ada pemetaan ikon per kategori (lihat bagian 5).
- Kedua sisi punya indikator "belum dibaca" (dot) dan perubahan teks saat sudah dibaca.
- Kedua sisi memiliki empty state.
- Kedua sisi punya entry "Tandai semua dibaca" (referensi: header kanan `btnTandaiSemuaDibaca` + counter pill; target: `tvTandaiSemua` di topBar + chip "Belum Dibaca" yang mengunci filter unread).
- Kedua sisi sudah memakai `ic_back`, dan target adapter sudah mengatur ikon per kategori (lihat tabel 5).

## 4. Bagian VISUAL — nilai acuan (diukur dari layout XML, adapter, dan drawable)

### 4.1 Halaman daftar (reference: activity_pelajar_notifikasi_institusi.xml)

| Elemen | Nilai acuan (reference) | Nilai saat ini (target) |
|---|---|---|
| Root | LinearLayout vertikal, `android:background="@color/inst_bg"` | `#F5FAFF` hardcoded |
| Header | padding 20/20/8; btnBack ImageView 24dp `ic_back` tint `@color/inst_navy`; judul 26sp bold `inst_navy`; kanan: `btnTandaiSemuaDibaca` "Tandai semua dibaca" 13sp, warna `@color/inst_primary` | topBar 56dp paddingHorizontal 16dp; btnBack 40dp tint `#19365F`; judul 20sp bold `#19365F`; `tvTandaiSemua` "Tandai semua dibaca" 12sp bold `#1D5EFF` |
| Counter pill | root wrap, marginStart 20dp, bg `@drawable/inst_bg_pill_counter` (solid `inst_soft`, radius `@dimen/inst_radius_chip_pill`=100dp), padding 20/8; angka `tvBelumDibacaCount` 14sp bold `inst_primary`; label "belum dibaca" 12sp `inst_muted` | tidak ada (target tidak punya angka jumlah belum dibaca) |
| Filter chips | 3 chip (Semua / Belum Dibaca / Dibaca), tiap 0dp width, weight=1, height 44dp, marginStart antar=8dp; chipSemua bg `@drawable/inst_bg_chip_filter_active` (solid `inst_primary`, radius `@dimen/inst_radius_input`=12dp), chip lain bg `@drawable/inst_bg_chip_filter_inactive` (solid `inst_disabled`, radius 12dp); text 13sp bold; chipSemua warna `inst_white`, yang lain `inst_muted` | 2 chip ("Semua", "Belum Dibaca") wrap 36dp, bg `bg_notif_chip_selected` (solid `#E8F0FF`, r=8dp) / `bg_notif_chip_unselected` (solid `#EEF2F8`, r=8dp); text 12sp; warna hardcoded `#1D5EFF`/`#7186A5` di code `styleChip` |
| Konten | FrameLayout match/0dp, marginTop 14dp, weight=1, padding 20/20/8; RV match; layoutLoading = LinearLayout berisi 2 View 104dp (marginBottom 12dp) bg `@drawable/inst_bg_card_large` + bgTint `inst_disabled`; tvEmpty 14sp `inst_muted`; tvError 14sp `inst_danger` | RV paddingHorizontal 20dp, paddingTop 8dp; empty view 64dp ikon + 2 teks (lihat 4.5) |
| Bottom nav | container `bottomNavContainer`, Activity menambahkan `PelajarBottomNavHelper.create(this, "Beranda")` | tidak ada di target |
| Tombol "Tandai semua dibaca" (bulk) | ada di header kanan + dipanggil `viewModel.tandaiSemuaDibaca()` | ada di topBar (`tvTandaiSemua`) + `NotificationStore.markAllRead` |

### 4.2 Item notifikasi (reference: item_notifikasi_pelajar.xml)

| Elemen | Nilai acuan | Nilai saat ini (target) |
|---|---|---|
| Root card | FrameLayout, padding 16dp; background `inst_bg_notif_card_read` (solid `inst_white`, stroke 1dp `inst_border`, radius `@dimen/inst_radius_card`=16dp) saat sudah dibaca; `inst_bg_notif_card_unread` (solid `inst_soft`, radius 16dp) saat belum dibaca; clickable/focusable, foreground `selectableItemBackground` | LinearLayout, padding 14dp, marginBottom 12dp, bg `bg_notif_card` (solid `#FFFFFF`, stroke 1dp `#DCE7F4`, radius 16dp); tanpa foreground ripple |
| Icon box | FrameLayout 56dp, bg dasar `@drawable/inst_bg_icon_r14` (solid `inst_primary`, radius `@dimen/inst_radius_button`=14dp) tetapi adapter men-tint ke warna per tipe; ivIcon 24dp, tint `inst_white` | FrameLayout 44dp, bg per kategori `bg_notif_icon_*` (hex); ivKategori 22dp, warna dari `setColorFilter` dengan int hardcoded |
| Judul | tvJudul: weight=1, maxLines 1, ellipsize end, 16sp bold; warna `inst_navy` (sudah dibaca: `inst_muted`) | tvJudul 15sp, warna `#19365F`; adapter toggle bold (BELUM → BOLD) |
| Waktu | tvWaktu 12sp `inst_muted`; isi "HH.mm" (SimpleDateFormat "HH.mm") | tvWaktu 11sp `#7186A5`; isi `NotificationStore.relativeTime()` ("Baru saja", "3 menit lalu", "Aktivitas kelas") |
| Dot | viewDot 8dp, marginStart 8dp, marginTop 4dp, bg `@drawable/inst_bg_notif_dot` (oval, `inst_primary`), visibilitas mengikuti sudahDibaca | viewDotBelumDibaca 10dp, bg `bg_notif_dot` (hex `#1D5EFF`), selalu terlihat |
| Body | tvBody: marginTop 4dp, maxLines 2, 13sp; `inst_muted` (sudah dibaca: `inst_hint`) | tvDeskripsi: marginTop 3dp, maxLines 2, 13sp `#7186A5` |
| Chevron | ivChevron 20dp, `ic_chevron_right`, tint `inst_muted` | tidak ada di item target |

### 4.3 Mapping ikon + warna per tipe (reference)

| Tipe (`TipeNotifikasiPelajar`) | Icon | Warna (iconBox tint / ivIcon tint) | Nilai target saat ini (`kategori` string) |
|---|---|---|---|
| TUGAS_BARU | `ic_description` | `inst_primary` | "tugas" → `ic_description`, warna int `0xFFF57C00` (orange) |
| PENGINGAT_DEADLINE | `ic_calendar_clock` | `inst_orange` | "deadline" → `ic_assignment_check`, warna int `0xFF7C4DE6` (purple) |
| NILAI_KELUAR | `ic_check_circle` | `inst_success` | "nilai" → `ic_assignment_check`, warna int `0xFF16A34A` (green) |
| KUIS_BARU | `ic_nav_clipboard` | `inst_purple` | "deadline" (kuis) — tidak ada tipe kuis di target |
| PENGUMUMAN_KELAS | `ic_megaphone` | `inst_navy` | "info" → `ic_bell`, warna int `0xFF1D5EFF` (blue) |
| MATERI_BARU | `ic_book` | `inst_primary` | "materi" → `ic_book`, warna int `0xFF16A34A` (green) |

Nilai terbaik untuk petaan baru (sesuai acuan): tugas→`ic_description`/`inst_primary`, deadline→`ic_calendar_clock`/`inst_orange`, nilai→`ic_check_circle`/`inst_success`, materi→`ic_book`/`inst_primary`, info/jadwal/presensi→ `ic_megaphone`/`inst_navy` (acuan PENGUMUMAN_KELAS) atau `ic_nav_clipboard`/`inst_purple` (acuan KUIS_BARU).

### 4.4 Header grup notifikasi (reference: item_notifikasi_group_header.xml)

TextView, match_parent, paddingStart/End 20dp, paddingTop 8dp, paddingBottom 4dp, text @string/notifikasi_group_hari_ini, textColor `inst_navy`, textSize 16sp, bold.

### 4.5 Halaman detail (reference: activity_notifikasi_detail_institusi.xml)

Root bg `@color/inst_bg`; header: btnBack 24dp `ic_back` tint `inst_navy`, judul "Detail Notifikasi" 28sp bold `inst_navy`; kartu detail: FrameLayout margin 16/16, bg `@drawable/inst_bg_card_large` (solid `inst_white`, stroke 1dp `inst_border`, radius `@dimen/inst_radius_card_large`=16dp) berisi LinearLayout padding 20/20/20; iconBox 56dp bg `inst_bg_icon_r14` (tint per tipe), ivIcon 24dp tint `inst_white`; tvJudul 20sp bold `inst_navy`; tvWaktu marginTop 4dp 14sp `inst_muted`; tvBody marginTop 16dp 15sp `inst_muted`. Waktu: grup ("Hari Ini"/"Kemarin"/tanggal) + "HH.mm" lewat `notifikasi_meta_format` ("%1$s · %2$s").

### 4.6 Empty state (target saat ini)

ivEmptyIcon 64dp `ic_bell` tint `#1D5EFF`, bg `bg_notif_empty_circle`; tvEmptyTitle "Belum ada notifikasi" 17sp bold `#19365F`; tvEmptySubtitle "Informasi tugas, materi, dan aktivitas kelas akan muncul di sini" 13sp `#7186A5`. Belum ada analog acuan (referensi memakai tvEmpty 14sp `inst_muted` dengan @string/notifikasi_empty).

## 5. Perilaku & kapasitas model (bucket perbedaan)

**Bucket 1 — visual-value only** (nilai/acuan yang bisa diselarakan tanpa mengubah perilaku):
- semua hardcoded warna di target (`#F5FAFF`, `#19365F`, `#1D5EFF`, `#7186A5`, `#FFFFFF`, `#DCE7F4`, `#E8F0FF`, `#EEF2F8`) diganti ke token `inst_*` / drawables `inst_*`.
- `styleChip` (PusatNotifikasiActivity.kt:62-66) pakai `Color.parseColor` → diganti `ContextCompat.getColor(..., R.color.inst_*)`; `window.statusBarColor`/`navigationBarColor` `Color.rgb(245,250,255)` → `ContextCompat.getColor(this, R.color.inst_bg)`; hapus `SYSTEM_UI_FLAG_LIGHT_*` (deprecated) bila tidak dibutuhkan.
- layout memakai hardcoded label → pindah ke `strings.xml` (existing: `notifikasi_title`, `notifikasi_tandai_semua`, `notifikasi_filter_semua`, `notifikasi_filter_belum`, `notifikasi_filter_dibaca`, `notifikasi_empty`; perlu string baru untuk "Informasi tugas, materi, dan aktivitas kelas akan muncul di sini").
- item target perlu menambah chevron (`ic_chevron_right`, tint `inst_muted`) dan perubahan teks/color sesuai sudahDibaca (judul `inst_navy` vs `inst_muted`, body `inst_muted` vs `inst_hint`).
- adapter target perlu memetakan kategori → (icon, warna) sesuai tabel 4.3, mengganti int hardcoded.

**Bucket 2 — perilaku yang berubah (perlu keputusan, lihat opsi)**
- filter chips: target hanya 2 ("Semua"/"Belum Dibaca"); acuan punya 3 ("Semua"/"Belum Dibaca"/"Dibaca").
- counter pill (angka belum dibaca) tidak ada di target.
- "Tandai semua dibaca" ada di kedua sisi (berbeda posisi: target di topBar, acuan di header kanan + ada di item?).
- grouping per hari ("Hari Ini"/"Kemarin") + header grup tidak ada di target.
- waktu: acuan "HH.mm"; target relative time + banyak item `waktuMillis=0L` ("Aktivitas kelas").
- detail screen: acuan ada (NotifikasiDetailInstitusiActivity); target membuka rute kategori langsung (tugas→DetailTugasPelajarActivity, deadline→DetailKuisMandiriActivity, presensi→PresensiPelajarActivity, materi→DetailMateriActivity, else→DetailKelasPelajarActivity; untuk pengajar: KelolaKelasActivity). Tidak ada mark-read-before-detail di acuan? (acuan: item click → tandaiDibaca (jika belum dibaca) lalu buka detail).
- bottom nav pada halaman daftar acuan (container + `PelajarBottomNavHelper.create(this, "Beranda")`); target belum punya.
- read/unread state: acuan pakai repo (fake) + `tandaiDibaca`; target pakai UserPrefs (`NotificationStore` + `UserPrefs` "notif_inbox", kunci `read_{role}_{mode}`).

**Bucket 3 — kapasitas model yang tidak bisa diberikan visual saja**
- target model `NotifikasiItem` (kategori string: info, jadwal, materi, tugas, deadline, nilai, presensi) vs acuan enum `TipeNotifikasiPelajar` (TUGAS_BARU, PENGINGAT_DEADLINE, NILAI_KELUAR, KUIS_BARU, PENGUMUMAN_KELAS, MATERI_BARU) — perlu pemetaan kategori→tipe (termasuk presensi yang tidak ada di acuan).
- jam/tanggal: target `relativeTime` + `0L` untuk kelas/jadwal/presensi; acuan "HH.mm" + grouping Hari Ini/Kemarin.
- data source berbeda (acuan memakai ViewModel/profil `PelajarNotifikasiViewModel` yang memerlukan profil; target memakai `NotificationStore` dari local stores).

## 6. Data-wiring reality (fakta saat ini)

- `PengajarRepoConfig.useFakeData = true` (baris 9, belum diubah; git status bersih untuk file ini).
- Provider `provideNotifikasiPelajarRepo()` (PengajarRepositories.kt:272-273) → saat flag true: `fakeNotifikasiPelajarRepo` (singleton via `by lazy`, `FakePelajarNotifikasiRepository` berisi 6 seeded item) ; saat flag false: `EmptyPelajarNotifikasiRepository()`.
- Sehingga saat ini halaman acuan (Pelajar Institusi) memuat 6 item dari fake (TUGAS_BARU, PENGINGAT_DEADLINE, NILAI_KELUAR, KUIS_BARU, PENGUMUMAN_KELAS, MATERI_BARU). Kalau flag di-switch false, daftar acuan akan kosong (state Empty) dan tandaiDibaca/semua-dibaca tidak punya efek data (state in-memory).
- Target (Pelajar Mandiri) tidak terpengaruh flag; datanya dari `NotificationStore.build()` berdasarkan kelas/tugas/kuis/anggota agenda yang tersimpan di store lokal, plus baca/tanda-dibaca di UserPrefs. Ada item dengan `waktuMillis = 0L` (kelas, jadwalkan, presensi) → label "Aktivitas kelas" lewat fallback `relativeTime`.
- Target sudah menandai item sebagai dibaca saat item diklik (`NotificationStore.markRead` di `openItem`).

## 7. Perubahan yang direncan (dasar: visual-value only / Bucket 1)

File yang akan disentuh (masih belum dikerjakan):
1. `app/src/main/res/layout/activity_pusat_notifikasi.xml` — ganti hardcoded hex ke token/drawables; pindah label ke strings.xml; (tabel 4.1: pilih apakah struktur topBar tetap atau disamakan dengan header acuan).
2. `app/src/main/res/layout/item_pusat_notifikasi.xml` — pakai `inst_bg_notif_card_read`/`inst_bg_notif_card_unread` sebagai background root (pilihan: ganti `bg_notif_card`), 56dp iconBox dengan tint per tipe (mengikuti acuan item_notifikasi_pelajar.xml), tambah chevron `ic_chevron_right`, pindah warna teks ke token `inst_*`, pindah label hardcoded.
3. `app/src/main/java/com/example/projectmobile/PusatNotifikasiAdapter.kt` — petaan kategori→(icon, warna) per tabel 4.3; text color/title style mengikuti sudahDibaca (judul `inst_navy` vs `inst_muted`, body `inst_muted` vs `inst_hint`); dot 8dp `inst_bg_notif_dot`; hapus int hardcoded.
4. `app/src/main/java/com/example/projectmobile/PusatNotifikasiActivity.kt` — `styleChip` pakai token; window color pakai `inst_bg`; hapus deprecation `SYSTEM_UI_FLAG_LIGHT_*` bila tidak dibutuhkan; (tabel 4.1: pilihan struktur header/counter/chips).
5. `app/src/main/res/values/strings.xml` — tambah string yang hilang (mis. subtitle empty state; "Belum ada notifikasi" boleh memakai `@string/notifikasi_empty`).
6. Belum disentuh: adapter reference (`PelajarNotifikasiAdapter`), layout reference, Activity acuan, detail acuan, ViewModel/logic/model acuan (tidak disentuh agar tidak mengganggu).

## 8. Langkah verifikasi (setelah implementasi)

1. `./gradlew.bat :app:assembleDebug` (build harus BUILD SUCCESSFUL).
2. `:app:testDebugUnitTest` jika logika berubah.
3. Cek manual di perangkat (sesuai preferensi pengguna): jalankan build, install (`adb install -r` dengan path adb `C:/Users/Huseinnn/AppData/Local/Android/Sdk/platform-tools/adb.exe`), buka mode → pelajar mandiri → home → lonceng, screenshot halaman notifikasi, item, empty, filter Belum Dibaca, sudah-dibaca, dan halaman detail (jika opsi A1 dipilih).
4. `git status --short` sebelum commit (pre-existing untracked: `LAPORAN_STYLE_OPSI_KUIS_INSTITUSI.md`, `patch_script.py` — tidak termasuk change set).

## 9. Opsi keputusan (independen, jawab ringkas seperti "A1 B1 C1 D2")

- **A. Detail screen (tambahkan halaman detail notifikasi untuk mandiri):** A1 = tambahkan `NotifikasiDetailMandiriActivity` + layout `activity_notifikasi_detail_institusi.xml` (mirror) dengan extras yang sama; A2 = tetap buka rute kategori langsung (tanpa halaman detail).
- **B. Kedalaman penyamalan:** B1 = visual-value only (Bucket 1 saja: warna, icon, card, chevron, string, token; tanpa counter pill, chip "Dibaca", grouping Hari Ini/Kemarin, bottom nav, perubahan waktu). B2 = B1 + tambahkan fitur acuan: counter pill, chip "Dibaca", mark-all action (selalu), grouping per hari dengan header grup, bottom nav (UiKit.bottomNav selected "Beranda" untuk mandiri), dan penyesuaian item (waktu "HH.mm", judul/body warna sesuai sudahDibaca). B3 = B2 + adopt model acuan (ViewModel `PelajarNotifikasiViewModel` + repo + `NotifikasiPelajar`/`NotifUiModel` untuk mandiri, dengan pemetaan kategori→tipe dan penanganan timestamp 0L).
- **C. Tombol Pengaturan (btnPengaturan):** C1 = pertahankan (buka `NotifikasiActivity`); C2 = hapus dari header ini agar cocok dengan header acuan (entry lain tetap ada via ProfilMenu "Pengaturan Notifikasi").
- **D. Scope shared screen:** D1 = `PusatNotifikasiActivity` dipakai bersama pengajar mandiri; D1 = restyling berlaku untuk kedua peran (satu activity, satu layout); D2 = batasi visual change hanya untuk pelajar mandiri (branch per role / layout baru untuk pelajar).

Catatan: pre-existing untracked `LAPORAN_STYLE_OPSI_KUIS_INSTITUSI.md` dan `patch_script.py` sudah ada sebelumnya; tidak saya sentuh.
