package com.itoraman.kendimplus

import org.junit.Assert.*
import org.junit.Test

class HazirGorevTest {
    private val gorev = Gorev("Kitap oku", Ozellik.ZEKA, 30)
    private val hazir = HazirGorev(gorev.anahtar, gorev, true)

    @Test fun gunlukTekrarVeMukerrerKayit() {
        val gun = "2026-12-22"
        val ilk = gunlukEksikler(listOf(hazir), emptyList(), gun)
        assertEquals(1, ilk.size)
        assertTrue(gunlukEksikler(listOf(hazir), ilk, gun).isEmpty())
        val tamamlanan = ilk.single().copy(sira = 1)
        assertTrue(gunlukEksikler(listOf(hazir), listOf(tamamlanan), gun).isEmpty())
        val yarin = gunlukEksikler(listOf(hazir), listOf(tamamlanan), "2026-12-23")
        assertEquals(1, yarin.size)
        assertEquals(0L, yarin.single().sira)
        assertEquals(30, yarin.single().gorev.xp)
        assertTrue(gunlukEksikler(listOf(hazir.copy(gunluk = false)), ilk, "2026-12-23").isEmpty())
    }
}
