package com.example.projectmobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiGuardrailTest {

    @Test
    fun nonAkademikDitolak() {
        assertFalse(AiGuardrail.isAllowed("apa cuaca hari ini?"))
        assertFalse(AiGuardrail.isAllowed("kapan filmnya tayang?"))
        assertFalse(AiGuardrail.isAllowed("rekomendasi lagu yang bagus"))
        assertFalse(AiGuardrail.isAllowed(""))
    }

    @Test
    fun akademikDiperbolehkan() {
        assertTrue(AiGuardrail.isAllowed("jelaskan materi pertemuan 3"))
        assertTrue(AiGuardrail.isAllowed("buatkan latihan soal kuis"))
        assertTrue(AiGuardrail.isAllowed("apa itu tugas akhir"))
    }

    @Test
    fun sapaanDiperbolehkan() {
        assertTrue(AiGuardrail.isAllowed("halo"))
        assertTrue(AiGuardrail.isAllowed("Selamat pagi"))
    }

    @Test
    fun pesanPenolakanMenunjukKebalikanAkademik() {
        val msg = AiGuardrail.rejectionMessage()
        assertEquals("Maaf, aku hanya asisten akademik, jadi pertanyaan di luar akademik tidak bisa dijawab. Coba tanyakan tentang materi kelas, tugas, kuis, nilai, atau presensi.", msg)
    }

    @Test
    fun topikTerlarangTanpaKataAkademikDitolak() {
        assertFalse(AiGuardrail.isAllowed("harga laptop bekas"))
        assertFalse(AiGuardrail.isAllowed("rekomendasi resep masakan"))
        assertFalse(AiGuardrail.isAllowed("taruhan bola malam ini"))
    }

    @Test
    fun topikTerlarangDenganKataAkademikKuatLolos() {
        // "inflasi" ekonomi: ada kata akademik kuat "jelaskan" -> tetap boleh
        assertTrue(AiGuardrail.isAllowed("jelaskan inflasi dan harga"))
        assertTrue(AiGuardrail.isAllowed("apa itu trading dalam pelajaran ekonomi"))
    }

    @Test
    fun pertanyaanAkademikUmumTanpaKontextLolos() {
        assertTrue(AiGuardrail.isAllowed("apa itu universitas"))
        assertTrue(AiGuardrail.isAllowed("apa perbedaan universitas dan politeknik"))
        assertTrue(AiGuardrail.isAllowed("apa itu ssk dan beasiswa"))
    }

    @Test
    fun identitasDiklasifikasikan() {
        assertEquals(AiIntent.IDENTITAS, AiIntentClassifier.classify("siapa kamu?", teacher = false))
        assertEquals(AiIntent.IDENTITAS, AiIntentClassifier.classify("kamu bisa apa saja", teacher = false))
        assertEquals(AiIntent.IDENTITAS, AiIntentClassifier.classify("perkenalkan dirimu", teacher = true))
    }

    @Test
    fun tipsBelajarDanPersiapanUjian() {
        assertEquals(AiIntent.TIPS_BELAJAR, AiIntentClassifier.classify("tips belajar biar nggak lupa", teacher = false))
        assertEquals(AiIntent.PERSIAPAN_UJIAN, AiIntentClassifier.classify("cara persiapan ujian uts besok", teacher = false))
        assertEquals(AiIntent.MOTIVASI, AiIntentClassifier.classify("aku capek dan mau menyerah", teacher = false))
    }

    @Test
    fun definisiDiklasifikasikan() {
        assertEquals(AiIntent.DEFINISI, AiIntentClassifier.classify("apa itu variabel dalam pemrograman", teacher = false))
        assertEquals(AiIntent.DEFINISI, AiIntentClassifier.classify("jelaskan fotosintesis dengan sederhana", teacher = false))
    }

    @Test
    fun pengajarHanyaMendapatIntentPengajar() {
        assertEquals(AiIntent.PROGRES_KELAS, AiIntentClassifier.classify("ringkas perkembangan kelas", teacher = true))
        assertEquals(AiIntent.IDE_SOAL, AiIntentClassifier.classify("berikan ide soal kuis", teacher = true))
        // pelajar tidak bisa minta ide soal -> jatuh ke intent umum
        assertEquals(AiIntent.LATIHAN, AiIntentClassifier.classify("berikan ide soal kuis", teacher = false))
    }
}