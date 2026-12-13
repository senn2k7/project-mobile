# LAPORAN P2 — Grouping Pusat Notifikasi Pengajar Institusi

Tanggal: 14 Desember 2026  
Status: **Disetujui pengguna. Laporan difinalkan sebelum implementasi; kode belum diubah pada tahap ini.**  
Dasar: `LAPORAN_P1_UPGRADE_NOTIFIKASI_PENGAJAR.md` baris 21 menyatakan grouping `HARI_INI/KEMARIN/TANGGAL` belum termasuk P1 dan menjadi pekerjaan P2 terpisah.

## 1. Kondisi saat ini

P1 (`ed61bfd`) sudah menerapkan pada halaman pengajar:

- filter `SEMUA`, `BELUM_DIBACA`, `DIBACA` melalui `NotifFilter`
- pill counter belum dibaca
- tombol "Tandai semua dibaca"
- empty state `tvEmpty`
- perubahan chip aktif/nonaktif

Yang belum ada pada pengajar adalah pengelompokan berdasarkan tanggal. Saat ini `PengajarNotifUiModel` di `PengajarNotifikasiViewModel.kt` hanya berisi:

- `items: List<NotifikasiPengajar>`
- `unreadCount: Int`
- `activeFilter: NotifFilter`

`PengajarNotifikasiAdapter` masih satu view type, satu item list, dan memanggil `notifyDataSetChanged()`. Waktu pada tiap item juga masih hardcoded `"1 jam yang lalu"` dengan komentar `ponytail: use FormatTanggal`.

## 2. Pola pelajar yang menjadi acuan

Halaman pelajar memakai rantai berikut:

1. `PelajarNotifikasiLogic.groupItems(list, now)` mengelompokkan item berdasarkan `createdAt`.
2. Hari yang sama dengan hari ini memakai `TipeGrupNotif.HARI_INI`.
3. Hari sebelumnya memakai `TipeGrupNotif.KEMARIN`.
4. Hari lebih lama memakai `TipeGrupNotif.TANGGAL`, dengan kunci `dateStartMillis` per hari.
5. `PelajarNotifikasiViewModel` menghitung `groups` setelah filter diterapkan, lalu memasukkannya ke `NotifUiModel`.
6. `NotifikasiInstitusiActivity` mengubah tiap grup menjadi satu row header dan beberapa row item.
7. `PelajarNotifikasiAdapter` memakai `NotifikasiRow.Header` dan `NotifikasiRow.Item`, dua view type, `ListAdapter`, dan `DiffUtil`.
8. Header memakai layout existing `item_notifikasi_group_header.xml` dengan ID `tvHeaderTitle`, warna token `inst_navy`, ukuran 16sp bold.
9. Judul header memakai string existing:
   - `notifikasi_group_hari_ini`
   - `notifikasi_group_kemarin`
   - `FormatTanggal.formatTanggalOnly(dateStartMillis)` untuk grup tanggal lama

P2 pengajar cukup meniru pola ini dengan tipe data pengajar `NotifikasiPengajar`, tanpa membuat sistem grouping baru yang berbeda perilakunya.

## 3. Data yang sudah mendukung grouping

Model `NotifikasiPengajar` sudah mempunyai `createdAt: Long`, sehingga tidak perlu mengubah interface repository, provider, atau skema data.

Repository fake pengajar saat ini mempunyai dua item:

- ID `1`, dibuat 1 jam yang lalu
- ID `2`, dibuat 2 jam yang lalu

Konsekuensi pengujian:

- Kedua item akan masuk grup `HARI_INI` pada penggunaan normal.
- Header `KEMARIN` dan header tanggal lama tidak akan terlihat hanya dari seed saat ini.
- Agar ketiga grup terlihat saat cek manual, batch data fake perlu menambah contoh kemarin dan tanggal lama, atau pengajar menyetujui cek hanya membuktikan satu header `HARI_INI`.

Rekomendasi: tambah contoh fake kemarin dan tanggal lama pada batch data. Perubahan hanya pada seed `FakePengajarNotifikasiRepository`; urutan item akan diurutkan menurun berdasarkan `createdAt` oleh grouping.

## 4. Rencana perubahan per batch

### Batch 1 — Model grouping dan ViewModel

File yang diubah:

- `PengajarNotifikasiViewModel.kt`

Perubahan:

1. Tambah model grup pengajar, misalnya `PengajarNotifGroup`:
   - `tipeGrup: TipeGrupNotif`
   - `dateStartMillis: Long`
   - `items: List<NotifikasiPengajar>`
2. Tambah field `groups` pada `PengajarNotifUiModel`.
3. Pertahankan `items` sebagai daftar hasil filter agar Activity dan adapter lama tetap dapat dipakai selama transisi, atau ganti menjadi hanya `groups` bila adapter langsung dimigrasikan pada batch UI.
4. Di dalam `combine`, setelah filter diterapkan, kelompokkan item hasil filter:
   - hitung awal hari ini dan kemarin dari `System.currentTimeMillis()`
   - urutkan item dari `createdAt` terbaru
   - kelompokkan berdasarkan awal hari `createdAt`
   - tentukan `HARI_INI`, `KEMARIN`, atau `TANGGAL`
5. Urutan grup dibuat menurun berdasarkan tanggal; urutan item di dalam grup menurun berdasarkan `createdAt`.
6. `unreadCount` tetap dihitung dari daftar penuh sebelum filter, sama seperti P1.
7. Tambah seed fake kemarin dan tanggal lama di `PengajarFakeRepositories.kt` bila disetujui. Tidak ada perubahan interface, Empty repository, provider, atau method repository.

Catatan desain: fungsi grouping dapat dibuat sebagai fungsi privat kecil di ViewModel atau object logic pengajar terpisah. Rekomendasi lazy: fungsi privat di ViewModel dulu karena hanya dipakai satu tempat. Jangan membuat file logic baru bila ViewModel cukup dan diff tetap kecil. Pemisahan file hanya diperlukan bila ingin unit test grouping secara langsung.

### Batch 2 — Adapter dua view type dan Activity

File yang kemungkinan diubah:

- `PengajarNotifikasiAdapter.kt`
- `PengajarNotifikasiInstitusiActivity.kt`
- `item_notifikasi_group_header.xml` hanya bila style padding header perlu diselaraskan dengan layout pengajar; layout ini sudah ada dan sudah memakai token institusi

Perubahan adapter:

1. Tambah sealed row pengajar terpisah, misalnya `PengajarNotifikasiRow`:
   - `Header(title, key)` untuk header grup
   - `Item(notification)` untuk `NotifikasiPengajar`
2. Ubah adapter menjadi dua view type:
   - header memakai `item_notifikasi_group_header.xml`
   - item tetap memakai `item_notifikasi_pengajar.xml`
3. Pertahankan perilaku item:
   - judul dan isi item
   - dot unread mengikuti `sudahDibaca`
   - klik item tetap meneruskan `NotifikasiPengajar`
4. Judul header dibuat di Activity seperti pelajar:
   - `HARI_INI` → `@string/notifikasi_group_hari_ini`
   - `KEMARIN` → `@string/notifikasi_group_kemarin`
   - `TANGGAL` → `FormatTanggal.formatTanggalOnly(dateStartMillis)`
5. Activity menyusun row secara berurutan: header grup, lalu item-item grup tersebut.
6. Empty state tetap memakai kondisi grup kosong:
   - hasil filter kosong → `adapter` kosong dan `tvEmpty` tampil
   - hasil filter tidak kosong → `tvEmpty` hilang dan daftar tampil

Perubahan yang dipertahankan:

- klik item tetap menandai dibaca bila belum dibaca
- intent ke `PengajarNotifikasiDetailActivity` tetap membawa extra yang sama
- chip filter, counter, tombol tandai semua, dan jarak baris filter dari P1 tidak diubah

### Batch 3 — Waktu item dan verifikasi visual lokal

Di luar grouping murni, adapter pengajar masih memakai teks waktu hardcoded. Batch ini hanya dilakukan bila disetujui sebagai bagian P2:

- ganti `"1 jam yang lalu"` dengan format tanggal/waktu existing yang tersedia, misalnya `FormatTanggal.formatTanpaTahun(createdAt)` atau format jam seperti adapter pelajar
- keputusan format perlu persetujuan karena mengubah tampilan item, bukan hanya menambah header grup

Bila format waktu tidak disetujui sekarang, pekerjaan ini ditunda dan tidak dicampur ke commit grouping.

Verifikasi wajib:

1. `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest`
2. Install ulang APK ke perangkat fisik bila terhubung.
3. Cek manual pengguna:
   - header `Hari Ini` tampil di atas item hari ini
   - header `Kemarin` tampil di atas item kemarin, bila seed tambahan disetujui
   - header tanggal lama tampil dengan format tanggal, bila seed tambahan disetujui
   - urutan item terbaru berada di atas
   - filter Semua/Belum Dibaca/Dibaca tetap mengelompokkan hanya item hasil filter
   - counter belum dibaca tidak berubah perilakunya
   - klik item tetap membuka detail dan menandai item terbaca
   - tandai semua tetap bekerja
   - tidak ada crash atau RecyclerView kosong yang salah
4. Sebelum commit, jalankan gate `useFakeData=false` → build hijau → kembali `true` → build hijau, lalu pastikan diff `PengajarRepoConfig.kt` kosong.

## 5. File yang tidak perlu diubah

- `PengajarNotifikasiRepository.kt` — interface, model, Empty repository sudah cukup.
- `PengajarRepositoryProvider` — provider sudah mengembalikan repository yang benar.
- `AndroidManifest.xml` — tidak ada Activity baru.
- `strings.xml` — string grup header sudah ada.
- `item_notifikasi_group_header.xml` — sudah ada dan memakai `inst_navy`.
- Database/backend — pengguna memegang client repository saja; tidak ada perubahan jaringan pada P2 ini.

## 6. Keputusan yang disetujui

Pengguna menyetujui rekomendasi pada Bagian 7:

1. Grouping dihitung di `PengajarNotifikasiViewModel`, meniru rantai pelajar.
2. Seed fake kemarin dan tanggal lama ditambah agar ketiga grup dapat dicek manual.
3. Adapter memakai `ListAdapter` + `DiffUtil` seperti pelajar.
4. Perbaikan format waktu item yang masih hardcoded ditunda, kecuali disetujui pada batch terpisah.
5. Header memakai layout existing `item_notifikasi_group_header.xml` apa adanya pada Batch 2; penyelarasan padding hanya dilakukan bila pemeriksaan visual menunjukkan kebutuhan.

## 7. Rekomendasi yang diterapkan sebagai dasar implementasi

Setujui rantai pelajar secara utuh untuk Batch 1 dan Batch 2. Tambah seed kemarin/tanggal lama pada fake data agar pengujian visual lengkap. Gunakan `ListAdapter` + `DiffUtil` pada adapter pengajar supaya perubahan filter, tandai dibaca, dan tandai semua tetap efisien serta konsisten dengan adapter pelajar. Tunda perbaikan format waktu item kecuali memang ingin satu batch UI notifikasi yang lengkap.

Setelah persetujuan diberikan, implementasi dimulai dari Batch 1, lalu build, baru Batch 2 dan build lagi sebelum install ulang.
