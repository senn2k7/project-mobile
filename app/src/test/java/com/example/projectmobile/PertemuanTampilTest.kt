package com.example.projectmobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PertemuanTampilTest {
    private val mulai = 1797472800000L
    private val selesai = 1797476400000L

    @Test fun cloudLengkap_dipakai() {
        val cloud = generatePertemuan(mulai, selesai, 18)
        val hasil = susunPertemuanTampil(18, cloud, emptyList(), mulai, selesai)
        assertEquals(18, hasil.size)
        assertEquals(1, hasil.first().ke)
        assertEquals(18, hasil.last().ke)
    }

    @Test fun cloudKurang_pakaiCacheLokal() {
        val lokal = generatePertemuan(mulai, selesai, 18)
        val hasil = susunPertemuanTampil(18, lokal.take(3), lokal, mulai, selesai)
        assertEquals(18, hasil.size)
    }

    @Test fun keduanyaKosong_regenerateDariJadwal() {
        val hasil = susunPertemuanTampil(16, emptyList(), emptyList(), mulai, selesai)
        assertEquals(16, hasil.size)
        assertTrue(hasil.all { it.selesai > it.mulai })
    }

    @Test fun jumlahNol_kosong() {
        assertTrue(susunPertemuanTampil(0, emptyList(), emptyList(), mulai, selesai).isEmpty())
    }
}
