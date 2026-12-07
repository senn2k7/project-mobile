# Rancangan Backend: Integrasi Tugas Mode Mandiri (Final)

**Tujuan**: Menyimpan tugas ke Firestore sehingga terlepas dari perangkat, teridentifikasi dengan UID pengajar, dan dapat diakses pelajar berdasarkan keanggotaan kelas mandiri yang diikuti.

**Status**: Rancangan final untuk tinjauan. Belum ada implementasi kode, belum ada perubahan Firestore Rules.

---

## 1. Struktur Koleksi dan Dokumen Firestore

Tugas disimpan sebagai subkoleksi di bawah dokumen kelas mandiri, mengikuti pola materi yang sudah dipakai proyek:

```
kelas_mandiri/{classCode}/tugas/{taskId}
```

- `{classCode}` = kode kelas (document ID dokumen induk `kelas_mandiri`).
- `{taskId}` = ID tugas yang sudah ada di model `TeacherTask` (juga dipakai sebagai field `id`).

Field dokumen tugas:

| Field | Tipe | Deskripsi |
|-------|------|-----------|
| `id` | `string` | ID tugas; sama dengan Document ID. |
| `classCode` | `string` | Kode kelas pengait. |
| `title` | `string` | Judul tugas. |
| `instructions` | `string` | Instruksi pengerjaan. |
| `deadlineMillis` | `number` | Tenggat dalam epoch millis. |
| `createdAt` | `timestamp` | **Waktu pembuatan asli**. Tugas baru: server timestamp. Tugas lama: konversi dari millis SharedPreferences. Bukan waktu migrasi. |
| `meeting` | `number` | Nomor pertemuan (0 untuk tugas umum). |
| `attachmentName` | `string` | Nama lampiran (opsional). |
| `ownerUid` | `string` | UID Firebase pengajar yang terverifikasi sebagai pemilik kelas. |
| `migratedAt` | `timestamp` (opsional) | Hanya untuk tugas hasil migrasi. Server timestamp saat migrasi, bukan pengganti `createdAt`. |

Model Android `TeacherTask` tetap mempertahankan field yang sudah ada: `id`, `classCode`, `title`, `instructions`, `deadlineMillis`, `createdAt` (Long millis), `meeting`, `attachmentName`. Field tambahan yang diperlukan: `ownerUid`. Tidak ada field `status`, progres, penilaian, komentar, atau pengumpulan jawaban.

Konversi `createdAt` Firestore ke model Android:
1. Baca `document.getTimestamp("createdAt")` → `toDate().time` (millis).
2. Jika null, gunakan fallback numerik `document.getLong("createdAt")` untuk data yang tersimpan sebagai angka.
3. Jika keduanya null, tugas dicatat sebagai data tidak valid untuk diperiksa; **jangan** mengisi dengan waktu migrasi atau nilaiacak.

---

## 2. Validasi Akses

### 2.1 Pengajar (Operasi Tugas)
- UID diambil dari `FirebaseAuthManager.currentUser?.uid` (akun yang sedang login).
- Sebelum membuat/mengedit tugas: baca dokumen `kelas_mandiri/{classCode}` dan pastikan `ownerUid` kelas sama dengan UID tersebut. Jika tidak sama, operasi ditolak.
- `ownerUid` pada dokumen tugas **harus** sama dengan `request.auth.uid` pada Firestore Rules. Firebase security rule harus memverifikasi kedua kondisi:
  - Kepemilikan kelas (`ownerUid == uid pengajar`).
  - Konsistensi `classCode` pada dokumen tugas harus sama dengan `{classCode}` pada path Firestore.
- `ownerUid` pada dokumen tugas diisi dari UID terverifikasi yang sama.
- Kebutuhan validasi Firestore Rules (referensi dokumentasi saja, **tidak diubah/dipublikasikan**):

- **Create**:
  - `request.auth != null`.
  - UID pengguna harus sama dengan `ownerUid` kelas induk (pembeda melalui dokumen induk `kelas_mandiri/{classCode}` dengan `ownerUid == request.auth.uid`).
  - `ownerUid` pada dokumen tugas harus sama dengan UID pengguna yang login (`request.resource.data.ownerUid == request.auth.uid`).
  - `classCode` pada dokumen tugas harus sama dengan `{classCode}` pada path (`request.resource.data.classCode == classCode`).

- **Update**:
  - Keadaan serupa dengan create, **serta** memvalidasi data lama dan data baru:
  - `request.auth != null`.
  - UID pengguna harus sama dengan `ownerUid` kelas induk.
  - **Pemilik tugas lama**: `resource.data.ownerUid == request.auth.uid` (hanya pemilik tugas yang dapat memperbarui dokumen).
  - **Pemilik tugas baru**: `request.resource.data.ownerUid == request.auth.uid`.
  - **Kelas lama**: `resource.data.classCode == classCode` (tugas lama memang berada pada kelas sesuai path).
  - **Kelas baru**: `request.resource.data.classCode == classCode`.
  - **Identitas tugas**: `request.resource.data.id == taskId`.
  - (Pemilik dokumen kelas induk tetap harus sama dengan `request.auth.uid`.)

- **Delete**:
  - `request.auth != null`.
  - UID pengguna harus sama dengan `ownerUid` kelas induk.
  - Tidak menggunakan `request.resource.data` untuk operasi delete karena dokumen baru tidak tersedia pada operasi tersebut.

Contoh bentuk aturan (referensi saja):
```javascript
match /kelas_mandiri/{classCode}/tugas/{taskId} {
  allow create: if request.auth != null
    && get(/databases/$(database)/documents/kelas_mandiri/$(classCode)).data.ownerUid == request.auth.uid
    && request.resource.data.ownerUid == request.auth.uid
    && request.resource.data.classCode == classCode
    && request.resource.data.id == taskId;

  allow update: if request.auth != null
    && get(/databases/$(database)/documents/kelas_mandiri/$(classCode)).data.ownerUid == request.auth.uid
    && resource.data.ownerUid == request.auth.uid
    && resource.data.classCode == classCode
    && request.resource.data.ownerUid == request.auth.uid
    && request.resource.data.classCode == classCode
    && request.resource.data.id == taskId;

  allow delete: if request.auth != null
    && get(/databases/$(database)/documents/kelas_mandiri/$(classCode)).data.ownerUid == request.auth.uid;
}
```

### 2.2 Pelajar
- Akses baca tugas divalidasi dari keanggotaan di `pelajar_mandiri/{uid}/kelas_diikuti/{classCode}`.
- Pelajar melihat seluruh tugas pada kelas yang diikuti. **Tidak** memfilter tugas berdasarkan kecocokan `ownerUid` dengan UID pelajar.
- Kebutuhan Rules sebagai referensi (tidak diubah, tidak dipublikasikan):
  ```javascript
  match /kelas_mandiri/{classCode}/tugas/{taskId} {
    allow read: if request.auth != null &&
      (get(/databases/$(database)/documents/kelas_mandiri/$(classCode)).data.ownerUid == request.auth.uid ||
       exists(/databases/$(database)/documents/pelajar_mandiri/$(request.auth.uid)/kelas_diikuti/$(classCode)));
  }
  ```

---

## 3. Alur Pembuatan Tugas Baru (Pengajar)

1. Dapatkan `uid` dari akun Firebase yang sedang login.
2. Baca `kelas_mandiri/{classCode}`; pastikan `ownerUid == uid`. Jika tidak, gagalkan.
3. Buat `taskId` baru yang konsisten (ID unik), lalu tulis ke `kelas_mandiri/{classCode}/tugas/{taskId}`.
4. Isi seluruh field dengan `createdAt = FieldValue.serverTimestamp()` dan `ownerUid = uid`.
5. Operasi dianggap berhasil hanya jika Firestore mengonfirmasi keberhasilan. SharedPreferences diperbarui hanya setelah konfirmasi tersebut dan berperan sebagai cache.
6. Jika Firestore gagal, tugas tidak dianggap dibuat; laporkan error.

**Catatan `createdAt`**: Untuk tugas baru, waktu pembuatan berasal dari server Firestore, bukan dari perangkat. Saat dokumen dibaca kembali segera setelah penulisan, gunakan snapshot hasil server (`get()` ulang / `serverTimestampBehavior`) agar `createdAt` tidak terbaca null.

---

## 4. Alur Pembacaan Tugas

### 4.1 Pengajar
1. Ambil daftar kelas milik pengajar dari Firestore: `kelas_mandiri` where `ownerUid == uid`.
2. Untuk setiap `classCode`, baca subkoleksi `kelas_mandiri/{classCode}/tugas`.
3. Gabungkan hasil dan urutkan berdasarkan `createdAt` atau `deadlineMillis`.

### 4.2 Pelajar
1. Baca daftar kelas yang **benar-benar diikuti** dari Firestore: `pelajar_mandiri/{uid}/kelas_diikuti`. Ini adalah sumber utama keanggotaan (BAGIAN YANG WAJIB DIPERIKSA DULU).
2. Untuk setiap `classCode` yang diikuti, baca `kelas_mandiri/{classCode}/tugas`.
3. Gabungkan seluruh tugas dari kelas-kelas tersebut untuk ditampilkan di UI. Tidak ada filter `ownerUid`.
4. Gunakan `ClassStore.joined(ctx)` sebagai **cache/fallback lokal** bila koneksi jaringan tidak tersedia; tidak pernah sebagai sumber kebenaran utama keanggotaan kelas. SharedPreferences tidak boleh menjadi sumber kebenaran keanggotaan kelas pelajar.
5. Jika perangkat berganti atau aplikasi dihapus, selama login dengan akun Firebase yang sama, daftar tugas kembali tersedia dari Firestore.

---

## 5. Migrasi Tugas Lama ke Firestore

Tugas yang dibuat sebelum integrasi masih berada di SharedPreferences. Migrasi harus aman, dapat diulang, dan tidak menimpa data yang sudah ada.

### 5.1 Mekanisme akses data lama (tidak melanggar enkapsulasi)
- Fungsi pembaca mentah `readTasks(ctx: Context): MutableList<TeacherTask>` di `TeacherClassStore.kt` bersifat `private` (terverifikasi dari kode aktual). `FirebaseManager` **tidak boleh** memanggilnya langsung.
- Alur migrasi dirancang melalui fungsi publik `TeacherClassStore` (perubahan seminimal mungkin): tambahkan fungsi publik seperti `tasksForMigration(ctx: Context): List<TeacherTask>` yang mengembalikan salinan semua tugas lokal dari `readTasks(ctx)` tanpa mengubah data. Alternatif setara: `tasks(ctx, classCode)` yang sudah publik dipakai per-kelas, tetapi itu membutuhkan iterasi per kelas; fungsi publik khusus migrasi lebih jelas dan tidak mengubah perilaku fungsi yang ada.
- `FirebaseManager` memanggil fungsi publik tersebut, lalu memproses migrasi per tugas. Tidak ada akses langsung ke SharedPreferences dari `FirebaseManager`.

### 5.2 Urutan proses (per tugas lama)
1. **Baca** tugas lama melalui fungsi publik `TeacherClassStore` yang ditujukan untuk migrasi (bukan `readTasks()` private).
2. **Verifikasi kepemilikan**: baca `kelas_mandiri/{classCode}` di Firestore dan cocokkan `ownerUid` dengan UID pengajar yang sedang login. Jika tidak dapat diverifikasi (dokumen tidak ada, field kosong, atau tidak sama), **jangan migrasikan** tugas tersebut; catat sebagai tidak terverifikasi.
3. **Tentukan lokasi**: gunakan `classCode` dan ID tugas lama sebagai Document ID: `kelas_mandiri/{classCode}/tugas/{taskId}`.
4. **Gunakan transaksi Firestore** (atau mekanisme create-if-absent yang setara) untuk pemeriksaan dan penulisan secara atomik:
   - Jika dokumen **belum ada** → buat dokumen baru dengan seluruh field dari tugas lama, `ownerUid` dari UID terverifikasi, `createdAt` dari waktu asli SharedPreferences, dan `migratedAt = FieldValue.serverTimestamp()`.
   - Jika dokumen **sudah ada dan isinya sesuai** → lewati migrasi, tidak ada penulisan.
   - Jika dokumen **sudah ada tetapi isinya berbeda** → **jangan menimpa**. Catat sebagai konflik untuk pemeriksaan.
5. **Idempotensi**: karena Document ID memakai ID lama dan penulisan hanya terjadi saat dokumen belum ada, menjalankan proses berulang kali tidak membuat duplikasi dan tidak merusak data.
6. **Data lokal**: tugas lama di SharedPreferences **tidak dihapus dan tidak diubah**, baik migrasi berhasil, dilewati, maupun konflik.
7. **Pelaporan**: hasil migrasi dikelompokkan menjadi `berhasil`, `dilewati (sudah sesuai)`, `konflik`, dan `tidak terverifikasi`.

### 5.3 Penanganan konflik
- Konflik terjadi jika dokumen Firestore sudah ada dengan ID sama tetapi field berbeda (misalnya judul/instruksi/deadline tidak sama).
- data Firestore dianggap sumber kebenaran; isi lokal tidak dipakai untuk menimpa.
- Konflik hanya dicatat (log/laporan internal) agar dapat ditinjau manual. Tidak ada penghapusan atau penimpaan otomatis.

### 5.4 Kegagalan migrasi
- Jika transaksi gagal (misalnya jaringan putus), tugas lama tetap utuh di SharedPreferences.
- Proses dapat dijalankan ulang; tugas yang sudah berhasil tidak akan ditulis ulang karena dokumen sudah ada dan sesuai.

---

## 6. Perbedaan Penanganan `createdAt`

| Kondisi | Sumber `createdAt` | Perlakuan di Firestore |
|--------|--------------------|------------------------|
| Tugas baru (setelah integrasi) | Waktu server | `FieldValue.serverTimestamp()` |
| Tugas lama (dimigrasikan) | Waktu asli di SharedPreferences (Long millis) | Dikonversi ke Firestore `Timestamp` dari millis tersebut, dipertahankan apa adanya |
| Penanda migrasi | Waktu server | Field opsional `migratedAt` dengan `FieldValue.serverTimestamp()` |

Dengan demikian, waktu pembuatan tugas lama **tidak berubah menjadi waktu migrasi**. `migratedAt` hanya mencatat kapan tugas disalin ke Firestore.

---

## 7. SharedPreferences sebagai Cache

- SharedPreferences bukan sumber kebenaran. Sumber data utama adalah Firestore.
- Penulisan tugas baru harus sukses di Firestore sebelum cache lokal diperbarui.
- Tugas lama tetap disimpan apa adanya sebagai cache lokal; migrasi tidak menghapus atau mengubahnya.
- Validasi kepemilikan dan keanggotaan tidak pernah bergantung pada SharedPreferences.

---

## 8. Indeks Firestore

- Untuk pembacaan seluruh dokumen pada subkoleksi `kelas_mandiri/{classCode}/tugas`, **tidak diperlukan indeks komposit manual**; document ID induk sudah cukup.
- Indeks baru tidak dibuat dalam rancangan ini. Jika di masa depan ditambahkan filter/order lain, Firebase Console akan memberikan rekomendasi indeks tersendiri.

---

## 9. Firestore Rules

- Rancangan ini **tidak mengubah dan tidak memublikasikan** Firestore Rules.
- Aturan di bagian 2 hanya sebagai referensi kebutuhan akses yang harus dibahas terpisah dengan pemilik proyek sebelum diterapkan.

---

## 10. Batasan Ruang Lingkup

Rancangan ini hanya mencakup pembuatan tugas Mandiri Pengajar, migrasi tugas lama, dan pembacaan tugas oleh Pelajar berdasarkan kelas yang diikuti.

Tidak termasuk: pengumpulan jawaban, unggah jawaban, penilaian, komentar/umpan balik, notifikasi, kuis, presensi, diskusi, fitur AI, status pengerjaan, maupun perubahan UI/UX.

---

## 11. File yang Benar-Benar Perlu Diubah (Tahap Implementasi, Belum Dilakukan)

Berdasarkan pemeriksaan kode aktual:

### Perlu diubah
1. **`FirebaseManager.kt`** — menambahkan operasi Firestore untuk tugas mandiri: simpan tugas baru (setelah verifikasi owner kelas), baca tugas per kelas, baca tugas untuk kelas yang diikuti pelajar, dan migrasi tugas lama secara transaksional/create-if-absent. Ini titik integrasi Firestore sesuai pola proyek.
2. **`TeacherClassStore.kt`** — menambah fungsi publik kecil untuk kebutuhan migrasi (mis. `tasksForMigration(ctx)` / akses publik yang setara) agar `FirebaseManager` tidak memanggil `readTasks()` yang private; serta menyesuaikan alur simpan tugas agar memanggil Firestore terlebih dahulu dan memperbarui cache lokal hanya setelah sukses. Perubahan seminimal mungkin, tanpa mengubah makna field `TeacherTask`.
3. **`TaskStore.kt`** — saat ini sumber tugas pelajar mandiri adalah gabungan `TeacherClassStore.tasks(...)` (lokal) + data contoh kelas server. Untuk pemulihan lintas perangkat, `TaskStore` perlu mengambil tugas mandiri dari Firestore (melalui `FirebaseManager`) untuk kelas yang diikuti, lalu tetap memakai cache lokal sebagai fallback sementara. Ini file data utama yang dipakai layar pelajar.
4. **`TugasPelajarActivity.kt`** — Activity daftar tugas Pelajar mandiri (terverifikasi: memanggil `TaskStore.tasks(this, classCode)` di `renderList()`, menampilkan filter Semua/Belum/Selesai). Perlu disesuaikan agar pemuatan data mendukung sumber Firestore (mis. pemanggilan async/callback) tanpa mengubah tampilan/UX.
5. **`TugasMandiriPengajarActivity.kt`** — Activity pengajar yang saat ini menyimpan tugas via `TeacherClassStore.addTask(...)` lokal saja. Perlu dihubungkan ke alur simpan Firestore yang memvalidasi kepemilikan kelas.

### Digunakan sebagai dependensi (tidak perlu diubah)
- **`FirebaseAuthManager.kt`** — sudah menyediakan `currentUser?.uid`; dipakai apa adanya.
- **`ClassStore.kt`** — sudah menyimpan/menyediakan kelas yang diikuti pelajar (`joined(ctx)`); dipakai apa adanya.
- **`JoinedClassStore.kt`** — cache kelas yang diikuti; tidak terkait penyimpanan tugas.

### Tidak perlu diubah (di luar scope)
- `DetailTugasPelajarActivity.kt` — layar detail/pengumpulan tugas pelajar (di luar scope "daftar tugas").
- `TambahKontenActivity.kt`, `KelolaKelasActivity.kt`, `NilaiPelajarActivity.kt`, `HomeActivity.kt`, `AgendaStore.kt`, `AiEngine.kt`, `PencarianPelajarActivity.kt` — memakai `TaskStore`/data tugas untuk fitur lain; tidak termasuk scope integrasi daftar tugas mandiri ini.
- Seluruh file UI/UX, layout XML, adapter, Activity institusi, dan fitur pengumpulan/penilaian/komentar.
- Firestore Rules (tidak diubah/dipublikasikan).

---

*Rancangan final selesai direvisi. Menunggu persetujuan eksplisit sebelum implementasi dimulai.*
