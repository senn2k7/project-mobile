package com.example.projectmobile.ui.pengajar.institusi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface AktivitasPelajarRepository {
    fun aktivitasPelajar(pelajarId: String): Flow<List<AktivitasPelajar>>
}

class EmptyAktivitasPelajarRepository : AktivitasPelajarRepository {
    override fun aktivitasPelajar(pelajarId: String): Flow<List<AktivitasPelajar>> = flowOf(emptyList())
}
