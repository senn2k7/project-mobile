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
}