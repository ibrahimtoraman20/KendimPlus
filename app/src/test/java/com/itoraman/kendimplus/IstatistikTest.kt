package com.itoraman.kendimplus

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class IstatistikTest {
    private val bugun = LocalDate.of(2026, 12, 22)

    @Test fun seriBugunBitmemisOlsaDaDunDevamEder() {
        assertEquals(Seri(3, 3), seriHesapla((1L..3L).map { bugun.minusDays(it) }.toSet(), bugun))
        assertEquals(Seri(0, 2), seriHesapla(setOf(bugun.minusDays(4), bugun.minusDays(3)), bugun))
        assertEquals(Seri(0, 0), seriHesapla(emptySet(), bugun))
    }

    @Test fun rekorSeriVeGuncelSeriAyriHesaplanir() {
        val tarihler = (4L..7L).map { bugun.minusDays(it) }.toSet() + bugun
        assertEquals(Seri(1, 4), seriHesapla(tarihler, bugun))
    }

    @Test fun unvanEnYuksekOzelligeGoreBelirlenir() {
        val puanlar = Ozellik.entries.associateWith { 10.0 }.toMutableMap()
        assertEquals("Yeni Başlayan", unvanBul(puanlar))
        puanlar[Ozellik.YARATICILIK] = 18.0
        assertEquals("Mucit", unvanBul(puanlar))
    }

    @Test fun gunlukXpSinirliVeGecmisteSaklanir() {
        val g = Gorev("Çalış", Ozellik.ZEKA, 180)
        val gelisim = Gelisim(listOf(Sonuc("2026-12-21", g), Sonuc("2026-12-21", g),
            Sonuc("2026-12-22", g)), "2026-12-22")
        assertEquals(300, gelisim.gunXp["2026-12-21"])
        assertEquals(180, gelisim.bugunXp)
        assertEquals(480, gelisim.toplam)
        assertEquals(Odul(0, 0.0), gelisim.hesapla(Gorev("", Ozellik.ZEKA, 0)))
    }
}
