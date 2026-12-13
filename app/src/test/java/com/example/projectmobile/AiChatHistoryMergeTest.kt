package com.example.projectmobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiChatHistoryMergeTest {

    private fun history(id: String, timestamp: Long, count: Int) = AiChatHistory(
        id = id,
        title = id,
        messages = (0 until count).map { AiChatMessage("user", "pesan $it", timestamp) },
        timestamp = timestamp,
        role = "pelajar",
        mode = "mandiri"
    )

    @Test
    fun localLebihBaruMenang() {
        val local = history("a", 200L, 2)
        val cloud = history("a", 100L, 5)
        assertEquals(local, AiChatHistoryStore.latestSession(local, cloud))
    }

    @Test
    fun cloudLebihBaruMenang() {
        val local = history("a", 100L, 5)
        val cloud = history("a", 200L, 2)
        assertEquals(cloud, AiChatHistoryStore.latestSession(local, cloud))
    }

    @Test
    fun timestampSamaPoinCetakKebalikan() {
        // tie-break hanya bergantung ke jalur penyimpanan (selalu poin kesamaan = yang pertama)
        val cloud = history("a", 300L, 6)
        val local = history("a", 300L, 3)
        assertEquals(cloud, AiChatHistoryStore.latestSession(cloud, local))
        assertEquals(cloud, AiChatHistoryStore.latestSession(local, cloud))
    }

    @Test
    fun nullSalahSatuTetapDipakai() {
        val local = history("a", 1L, 1)
        assertEquals(local, AiChatHistoryStore.latestSession(local, null))
        val cloud = history("b", 2L, 1)
        assertEquals(cloud, AiChatHistoryStore.latestSession(null, cloud))
        assertNull(AiChatHistoryStore.latestSession(null, null))
    }

    @Test
    fun inferScopeMemisahkanInstitusiDanMandiri() {
        val inst = AiChatHistory(
            id = "s1",
            title = "t",
            messages = emptyList(),
            role = "pelajar",
            mode = ModePembelajaranActivity.MODE_INSTITUSI,
            contextKey = "institusi|pelajar|KLS1"
        )
        val mand = AiChatHistory(
            id = "s2",
            title = "t",
            messages = emptyList(),
            role = "pengajar",
            mode = ModePembelajaranActivity.MODE_MANDIRI
        )
        assertEquals("institusi|pelajar|KLS1", AiChatHistoryStore.inferScope(inst))
        assertEquals("pengajar|mandiri", AiChatHistoryStore.inferScope(mand))
    }
}
