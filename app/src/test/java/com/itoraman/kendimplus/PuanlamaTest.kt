package com.itoraman.kendimplus

import org.junit.Test
import kotlin.math.abs

class PuanlamaTest {
    private fun oku(dk: Int, gun: String = "1") = Sonuc(gun, Gorev("Oku", Ozellik.ZEKA, dk))
    private fun zeka(l: List<Sonuc>) = Gelisim(l, "1").puanlar.getValue(Ozellik.ZEKA)

    @Test fun bolunenSure() {
        check(abs(zeka(List(3) { oku(10) }) - zeka(listOf(oku(30)))) < 0.00001)
    }

    @Test fun esikler() {
        check(ilerlet(29.0, 60.0) == 30.5)
        check(ilerlet(99.0, 360.0) == 100.0)
    }

    @Test fun sinirlar() {
        val l = listOf(oku(180), oku(180))
        check(zeka(l) == 13.0 && Gelisim(l, "1").bugunXp == 300)
        val yarin = Gelisim(l + oku(30, "2"), "2")
        check(yarin.bugunXp == 30 && yarin.toplam == 330)
        check(yarin.puanlar.getValue(Ozellik.ZEKA) == 14.0)
    }

    @Test fun ozel() {
        val g = Gorev("Plan", Ozellik.DISIPLIN, 0, 5, 3.0, true)
        val sonuc = Gelisim(List(9) { Sonuc("1", g) }, "1")
        check(sonuc.toplam == 30 && sonuc.hesapla(g).artis == 0.0)
    }

    @Test fun seviyeler() {
        check(seviyeBul(499) == Seviye(5, 99, 100))
        check(seviyeBul(500) == Seviye(6, 0, 200))
        check(rutbe(19.9) == "E" && rutbe(20.0) == "D" && rutbe(95.0) == "S+")
    }

    @Test fun silme() {
        val l = listOf(oku(30), oku(90)).dropLast(1)
        check(Gelisim(l, "1").toplam == 30 && zeka(l) == 11.0)
    }
}
