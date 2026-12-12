Laporan analisis dan rencana Implementasi Halaman AI (Multimode)
==============================================================

Tujuan saat ini
- Terapkan layout/gaya/ikon/pop-up lampiran halaman AI Asisten yang sama dengan referensi WhatsApp (`WhatsApp Image 2026-12-12 at 02.52.25.jpeg`) ke semua mode yang disebutkan pengguna:
  1. Pengajar Institusi
  2. Pengajar Mandiri
  3. Pelajar Mandiri
- Pelajar Institusi tetap difokuskan pada halaman yang sudah dianggap benar; verifikasi ulang bahwa cocok referensi.
- Tanpa mengubah fitur/database/mode lain, dan tanpa mengubah `PengajarRepoConfig.useFakeData`.

Eksekusi: bertahap per mode. Setiap stage disertai `./gradlew :app:assembleDebug` dan, jika memungkinkan, coba build APK sebelum tes di perangkat.

State saat ini / temuan potensi masalah
1. `AiAssistantActivity.kt` (Pengajar Institusi): kode program, hardcode `Color.rgb`, emoji (`🤖`, `📄`, `🖼️`, `📷`, `📎`), dan salam harusnya pelajar (`Materi apa...`) meski target pengajar. Layout belum mirip referensi (judul 20sp, ikon kartu 52dp, chips vertikal, tombol kirim 22dp). Masalah: perlu ganti dengan `ContextCompat` + `inst_*` dan ikon drawable.
2. `AiAsistenMandiriActivity.kt` (Pengajar Mandiri + Pelajar Mandiri): UI dibangun kode program, menggunakan `UiKit.PRIMARY`, `UiKit.NAVY`, `UiKit.MUTED`, `Color.WHITE`, `Color.parseColor("#9AABC4")`, ikon `ic_bot`, `ic_arrow_up_right`, dan chip saran vertikal di dalam ScrollView. Konteks dan memori memisahkan `ROLE_PENGAJAR` (`TeacherClassStore`) dan pelajar (`ClassStore`), sehingga satu activity aman untuk kedua mode. Masalah: restyle harus menyesuaikan `inst_*` tanpa menghapus fitur konteks, lampiran, dan memori percakapan.
3. `KelolaAiAsistenPelajarActivity.kt` + `activity_kelola_ai_asisten_pelajar.xml` (Pelajar Institusi): sudah pakai token `inst_*`, taptampilan masih perlu disesuaikan referensi: ikon plus `ic_add`, kirim `ic_send`, ikon lampiran (`Foto` sebaiknya `ic_image`, bukan `ic_camera`; `Dokumen` `ic_description`; `Ambil Foto` `ic_camera`; `Pilih` `ic_folder`), latar `#F5FAFF`, ukuran judul, bottom nav `ic_nav_robot`, chips horizontal, dan input field. Tombol lampiran saat ini masih `Toast TODO`; tidak ada backend kirim lampiran di `ChatAiRepository.kirimPesanAi`.
4. `PengajarBottomNavHelper.kt` AI: sudah mengarahkan `AiAssistantActivity`, tidak melempar extras role/mode. Untuk institusi pengajar extras tidak wajib di `AiAssistantActivity`, tapi konsistensi membaiknya lempar `UiKit.withProfile(...)`.
5. `PelajarBottomNavHelper.kt` AI: membuka `KelolaAiAsistenPelajarActivity` tanpa melempar extras. Karena halaman itu tidak memakai extras, aman. Tidak akan diubah.
6. `UiKit.bottomNav()` (mandiri): ikon emoji, tidak sesuai referensi. Karena digunakan banyak layar mandiri, hanya disesuaikan layar AI saja lewat layout baru atau `UiKit.bottomNav` spesifik mode AI; jangan ubah nav layar lain.

Risiko
- Layout XML yang dibagikan untuk 3 mode bisa menimpa fitur backend mandiri. Solusi: tiap mode tetap pakai Activity-nya sendiri; hanya tampilan yang disesuaikan, jangan mengganti `AiAsistenMandiriActivity` dengan `KelolaAiAsistenPelajarActivity`.
- `useFakeData=false` berarti data institusi kosong; verifikasi visual AI tidak bergantung data, jadi aman.
- Pemakaian `inst_*` di aktivitas mandiri bertolak belakang pada konvensi "hanya institusi" di ATURAN, tapi instruksi terbaru pengguna membuka semua mode AI, jadi prioritas instruksi terbaru.

Rencana implementasi (bertahap)
Stage A: Analisis dan laporan (sekarang) — selesai.
Stage B: Pengajar Institusi `AiAssistantActivity` — restyle tanpa ubah backbone; ganti emoji jadi drawable; warna via `ContextCompat.inst_*`; greeting pengajar; attachment popup ikon `ic_image`/`ic_video`/`ic_description`/`ic_camera`/`ic_folder`; greeting role-aware.
Stage C: Pengajar Mandiri dan Pelajar Mandiri `AiAsistenMandiriActivity` — restyle kode program ke gaya referensi, simpan `buildContexts()`, `ClassActionSheet`, `AiLampiranMandiri`, memori percakapan, dan `AiConfig.engine.reply`.
Stage D: Pelajar Institusi `KelolaAiAsistenPelajarActivity` + XML — sinkronkan ikon dan token referensi; tidak menambahkan fitur lampiran yang belum ada di repo.
Stage E: Verifikasi build dan kondisi `git status`; lapor hasil.

Keputusan awal: tidak ada pemblokir. Lanjut Stage B.
