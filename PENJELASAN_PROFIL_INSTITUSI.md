# Penjelasan Teknis & Arsitektur Halaman Profil Mode Institusi
## Dokumentasi Presentasi untuk Dosen Pengampu

Dokumen ini menyajikan penjelasan komprehensif mengenai arsitektur, komponen, alur navigasi, dan implementasi teknis dari halaman **Profil pada Mode Institusi** untuk kedua peran utama dalam aplikasi TemanStudi: **Pengajar (Dosen)** dan **Pelajar (Mahasiswa)**.

---

## 1. Daftar Komponen Activity Utama
Sistem profil dibangun menggunakan pendekatan modular dengan *reusable UI toolkit* (`UiKit`) dan penyimpanan lokal berbasis `SharedPreferences` (`ProfileStore`). Berikut adalah daftar *Activity* yang terlibat:

1. **`ProfilMenuActivity`** (`ProfilMenuActivity.kt`):
   - **Fungsi**: Sebagai *hub* utama menu profil.
   - **Tampilan**: Memiliki dua varian (percabangan) — versi pelajar (berupa kartu menu dengan *header* ringkas dan tombol tutup) dan versi pengajar (dengan bilah *top bar*, salam pengajar, kartu ringkasan profil, dan integrasi penuh *bottom navigation* pengajar).
   - **Pemanggilan**: Diakses melalui tab *"Profil"* pada *Bottom Navigation* masing-masing peran.

2. **`ProfilSayaActivity`** (`ProfilSayaActivity.kt`):
   - **Fungsi**: Halaman rincian data diri pengguna.
   - **Tampilan**: Menampilkan avatar ukuran besar, nama lengkap, email, label peran, serta daftar informasi pribadi yang dinamis sesuai peran & mode.
   - **Fitur Tambahan**: Tombol *"Edit Profil"* di bagian bawah untuk membuka halaman penyuntingan.

3. **`EditProfilActivity`** (`EditProfilActivity.kt`):
   - **Fungsi**: Halaman formulir penyuntingan profil.
   - **Tampilan**: Dinamis menyesuaikan field berdasarkan peran (Pengajar vs Pelajar) dan mode pembelajaran (Institusi vs Mandiri). Dilengkapi validasi input wajib (*required*), *dropdown* pilihan, dan penyimpanan otomatis ke `ProfileStore`.

4. **`InformasiInstitusiActivity`** (`InformasiInstitusiActivity.kt`):
   - **Fungsi**: Menampilkan rincian institusi tempat pengguna bernaung (misal: jenis institusi, alamat, email admin, telepon, website, fakultas, program studi).
   - **Tampilan**: Versi pelajar menyajikan ringkasan institusi dan program studi; versi pengajar menyajikan informasi institusi lengkap serta data akademik institusional.

5. **Sub-Halaman Pengaturan & Pendukung Lainnya**:
   - `TampilanActivity`: Pengaturan tema aplikasi (terang/gelap/sistem).
   - `KeamananActivity`: Pengaturan sandi dan keamanan akun.
   - `NotifikasiActivity`: Pengaturan preferensi pemberitahuan.
   - `BantuanActivity`: Pusat bantuan dan dukungan pengguna.
   - `KebijakanPrivasiActivity`: Informasi kebijakan privasi aplikasi.
   - `TentangActivity`: Informasi versi dan profil aplikasi TemanStudi.
   - `KeluarActivity`: Layar pemrosesan saat keluar akun.

---

## 2. Alur Navigasi Lengkap (Navigation Flow)
Pengguna dapat menjelajahi sistem profil melalui alur berikut:

```text
[Bottom Navigation: Tab "Profil"]
       │
       ▼
[ProfilMenuActivity] ──(Menu Utama)
       ├──> ProfilSayaActivity ──(Tombol "Edit Profil")──> EditProfilActivity
       ├──> InformasiInstitusiActivity (Khusus Pengajar/Pelajar Institusi)
       ├──> TampilanActivity
       ├──> KeamananActivity
       ├──> NotifikasiActivity
       ├──> ModePembelajaranActivity (Tersedia bagi Pelajar untuk ganti mode)
       ├──> BantuanActivity
       ├──> KebijakanPrivasiActivity
       ├──> TentangActivity
       └──> Tombol "Keluar" ──(Dialog Konfirmasi UiKit.showLogoutDialog)──> KeluarActivity ──> LoginActivity
```

---

## 3. Temuan Arsitektur: Modul Profil Tanpa Data Class
Berbeda dari modul lain seperti `Tugas`, `Kuis`, `Materi`, atau `Kelas` yang semuanya memiliki *data class* terstruktur (`data class Tugas(...)`, `data class Kuis(...)`), **Modul Profil TIDAK MEMILIKI *data class* sama sekali**. 
- **Implementasi**: Seluruh data profil dikelola sebagai pasangan kunci-nilai (*key-value pairs*) string lepas di dalam `SharedPreferences` menggunakan konstanta statis (seperti `ProfileStore.NAMA`, `ProfileStore.EMAIL`, `ProfileStore.NIM`, dll.).
- **Konsekuensi**: 
  - *Kelebihan*: Sangat fleksibel untuk menambah atau mengurangi atribut profil tanpa harus melakukan *migration* database atau merombak struktur objek.
  - *Kekurangan / Risiko*: Rentan terhadap *typo* (kesalahan pengetikan nama *key* string secara manual) dan kehilangan *type-safety* (semua dibaca sebagai `String`).

---

## 4. Perbedaan Profil Pengajar vs. Profil Pelajar (Mode Institusi)
Meskipun beberapa *Activity* menggunakan nama kelas yang sama, antarmuka dan data dirender secara dinamis menggunakan fungsi percabangan `ProfileStore.isTeacher(role)` dan `ProfileStore.fieldsFor(role, mode)`:

| Fitur / Atribut | Profil Pengajar (Institusi) | Profil Pelajar (Institusi) |
| :--- | :--- | :--- |
| **Label Peran** | "Pengajar" (Badge hijau lembut) | "Mahasiswa" / "Pelajar" |
| **Field Informasi Pribadi** | Nama Lengkap, Email, Nomor Telepon, **Jabatan**, **Fakultas**, Program Studi, Institusi. | Nama Lengkap, Email, **NIM**, Program Studi, Institusi. |
| **Menu Khusus** | Informasi Institusi | Mode Pembelajaran (untuk beralih mode) |
| **Tata Letak Menu Utama** | Terintegrasi dengan *Bottom Navigation* Pengajar & *Header* sapaan khusus. | Berupa *Card Menu* bersih dengan tombol tutup (`X`). |

---

## 5. Implementasi Teknis & Studi Kasus

### A. Pola Form Generik (`getters` / `editors` / `labels` / `required`) di `EditProfilActivity.kt`
Modul `EditProfilActivity` menerapkan pola **Form Generik berbasis Map**:
* **`getters`: `Map<String, () -> String>`**: Menyimpan fungsi lambda untuk mengambil nilai input saat tombol simpan ditekan (*deferred execution*).
* **`editors`: `Map<String, EditText?>`**: Menyimpan referensi komponen `EditText` fisik untuk penanganan validasi error (`et.error = ...`).

**Kutipan Kode Lengkap Fungsi `save()` di `EditProfilActivity.kt`**:
```kotlin
private fun save() {
    // 1. Validasi kolom wajib
    for (field in required) {
        val v = getters[field]?.invoke().orEmpty()
        if (v.isBlank()) {
            val name = labels[field] ?: field
            val et = editors[field]
            if (et != null) {
                et.error = "$name harus diisi"
                et.requestFocus()
            } else {
                UiKit.toast(this, "$name harus dipilih")
            }
            return
        }
    }
    // 2. Menyimpan data ke ProfileStore
    for ((field, getter) in getters) {
        ProfileStore.put(this, role, field, getter())
    }
    UiKit.toast(this, "Profil berhasil diperbarui")
    finish()
}
```

### B. Keamanan: Ubah Kata Sandi (`KeamananActivity.kt`)
Pengguna dapat mengubah kata sandi akun melalui `KeamananActivity`. Berikut adalah kutipan logika validasi formulir sandi:
```kotlin
private fun changePassword() {
    val current = etCurrent.text.toString()
    val newPass = etNew.text.toString()
    val confirm = etConfirm.text.toString()

    etCurrent.error = null
    etNew.error = null
    etConfirm.error = null

    if (current.isEmpty()) {
        etCurrent.error = "Masukkan kata sandi saat ini"
        return
    }
    if (newPass.length < 6) {
        etNew.error = "Kata sandi baru minimal 6 karakter"
        return
    }
    if (newPass == current) {
        etNew.error = "Kata sandi baru harus berbeda"
        return
    }
    if (confirm != newPass) {
        etConfirm.error = "Konfirmasi kata sandi tidak sama"
        return
    }

    val user = FirebaseAuthManager.currentUser
    val email = user?.email
    if (user == null || email.isNullOrBlank()) {
        UiKit.toast(this, "Sesi tidak ditemukan. Silakan masuk kembali.")
        return
    }

    val credential = EmailAuthProvider.getCredential(email, current)
    user.reauthenticate(credential)
        .addOnSuccessListener {
            user.updatePassword(newPass)
                .addOnSuccessListener {
                    UiKit.toast(this, "Kata sandi berhasil diubah")
                    etCurrent.text.clear()
                    etNew.text.clear()
                    etConfirm.text.clear()
                }
                .addOnFailureListener { e ->
                    UiKit.toast(this, "Gagal mengubah kata sandi: ${e.message}")
                }
        }
        .addOnFailureListener {
            etCurrent.error = "Kata sandi saat ini salah (atau akun masuk lewat Google)"
        }
}
```

### C. Logout (Keluar dari Akun)
Ketika pengguna menekan tombol *"Keluar"* pada menu profil:
1. Dialog konfirmasi ditampilkan melalui fungsi helper **`UiKit.showLogoutDialog(...)`** (didefinisikan di `UiKit.kt`).
2. Jika pengguna menekan tombol konfirmasi *"Keluar"*, dialog ditutup dan aplikasi membuka **`KeluarActivity`**:
   ```kotlin
   setOnClickListener {
       dialog.dismiss()
       open(activity, KeluarActivity::class.java, role, mode)
   }
   ```
3. Di dalam `KeluarActivity.kt`, sesi Firebase Auth ditutup (`FirebaseAuthManager.signOut()`) dan data profil lokal dibersihkan (`ProfileStore.clear(this)`).
4. Setelah jeda animasi singkat (*loading*), aplikasi membersihkan seluruh *back stack* dan mengarahkan pengguna kembali ke `LoginActivity`:
   ```kotlin
   private fun goToLogin() {
       val intent = Intent(this, LoginActivity::class.java).apply {
           flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
       }
       startActivity(intent)
       finish()
   }
   ```

### D. Percabangan Menu Pelajar (`ProfilMenuActivity.kt`)
Pernyataan percabangan untuk menampilkan menu *"Mode Pembelajaran"* pada profil pelajar terdefinisi di baris 34 file `ProfilMenuActivity.kt`:
```kotlin
if (!ProfileStore.isTeacher(role)) {
    items.add(MenuItem(R.drawable.ic_book, "Mode Pembelajaran") {
        startActivity(android.content.Intent(this, ModePembelajaranActivity::class.java))
    })
}
```

---

## 6. Temuan Arsitektur: Keterbatasan `ProfileStore`
Berbeda dengan modul lain yang menggunakan *Repository* dengan sinkronisasi *cloud*, **`ProfileStore` murni berbasis penyimpanan lokal (`SharedPreferences`)**. 
- **Implikasi**: Data profil yang disunting pengguna **tidak akan tersimpan ke server/cloud**. Data hanya ada di memori perangkat lokal dan akan terhapus jika aplikasi dihapus (*uninstall*) atau perangkat diganti.
- **Rekomendasi Masa Depan**: Modul Profil perlu dimigrasikan ke pola `ProfilRepository` yang terhubung dengan *backend* jarak jauh.

---

## 9. Tanya Jawab Pengujian & Presentasi (10 Pertanyaan Dosen)
1. **T: Mengapa modul Profil tidak menggunakan pola Repository dan Fake seperti modul Tugas atau Kuis?**
   - **J**: Modul Profil dirancang menggunakan *pola form generik berbasis Map* (`getters`/`editors`) yang langsung berinteraksi dengan `ProfileStore` (`SharedPreferences`) karena sifat data profil yang sederhana dan lokal.
2. **T: Bagaimana cara aplikasi membedakan data profil antara Pengajar dan Pelajar agar tidak tertukar?**
   - **J**: Melalui fungsi kunci komposit `key(role, field) = "${role}_$field"` di dalam `ProfileStore`.
3. **T: Apakah data profil yang diedit oleh pengguna akan tersimpan secara permanen di server?**
   - **J**: Pada tahap implementasi saat ini, data profil disimpan secara lokal di perangkat menggunakan `SharedPreferences` (tidak tersinkronisasi ke server).
4. **T: Apa fungsi dari `getters` yang menggunakan lambda (`Map<String, () -> String>`) di `EditProfilActivity`?**
   - **J**: Lambda digunakan agar pengambilan nilai dari `EditText` atau *Dropdown* bersifat *deferred* (tertunda) dan baru dieksekusi tepat saat tombol *"Simpan Perubahan"* ditekan.
5. **T: Bagaimana cara tombol Edit Profil mendeteksi kolom mana saja yang wajib diisi (*required*)?**
   - **J**: Saat komponen ditambahkan melalui fungsi `addText()` atau `addDropdown()`, jika parameter `isRequired` bernilai `true`, *key* tersebut dimasukkan ke `required: HashSet<String>`.
6. **T: Mengapa menu "Informasi Institusi" hanya muncul pada profil pengajar institusi dan tidak untuk pelajar?**
   - **J**: Berdasarkan percabangan logika di `ProfilMenuActivity.kt`, rincian institusi mendalam dikhususkan untuk manajemen pengajar, sementara pelajar mengakses rincian institusi melalui kartu ringkasan di halaman detail kelas.
7. **T: Bagaimana mekanisme *onResume()* memperbarui tampilan pada `ProfilSayaActivity`?**
   - **J**: `onResume()` dipanggil setiap kali *Activity* kembali mendapatkan fokus (misalnya setelah pengguna menekan tombol simpan di `EditProfilActivity`), memastikan tampilan langsung memuat data terbaru dari `ProfileStore`.
8. **T: Bagaimana cara aplikasi memvalidasi sandi saat pengguna ingin mengubah kata sandi di KeamananActivity?**
   - **J**: Aplikasi melakukan re-autentikasi kredensial pengguna via Firebase Auth (`EmailAuthProvider.getCredential`) sebelum mengeksekusi `user.updatePassword(newPass)`.
9. **T: Apa yang terjadi pada data lokal saat pengguna menekan tombol "Keluar" (Logout)?**
   - **J**: `KeluarActivity` menjalankan `FirebaseAuthManager.signOut()` dan `ProfileStore.clear(this)` untuk menghapus seluruh data profil lokal, lalu membuka `LoginActivity` dengan *clear task*.
10. **T: Apakah halaman profil mendukung orientasi lanskap (*landscape*)?**
    - **J**: Tidak. Seluruh *Activity* pelajar institusi dikunci pada orientasi potret (`android:screenOrientation="portrait"`) di `AndroidManifest.xml`.

---

## 10. Daftar Istilah Teknis (Glossary)
1. **ViewModel**: Komponen arsitektur Android yang mengelola data UI yang tahan terhadap perubahan konfigurasi.
2. **Repository**: Lapisan abstraksi data yang menyembunyikan sumber data asli dari UI.
3. **Lambda**: Fungsi anonim yang dapat diteruskan sebagai parameter untuk dieksekusi nanti.
4. **SharedPreferences**: Penyimpanan lokal berbasis *key-value* di Android.
5. **Singleton**: Pola desain untuk memastikan kelas hanya memiliki satu instansiasi tunggal.
6. **Flow**: Aliran data asinkron reaktif di Kotlin Coroutines.
7. **Activity**: Komponen dasar aplikasi Android yang merepresentasikan satu layar tunggal.
8. **Intent**: Objek pesan asinkron untuk berpindah antar komponen Android.
9. **DiffUtil**: Utilitas RecyclerView untuk pembaruan daftar data secara efisien.
10. **CardView**: Komponen tampilan berbentuk kartu dengan sudut melengkung.

---
*Dokumentasi ini disusun untuk merepresentasikan kesiapan teknis, arsitektur form generik, serta catatan perbandingan arsitektur pada fitur profil institusional.*
