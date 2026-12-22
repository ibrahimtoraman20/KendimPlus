package com.itoraman.kendimplus

import java.util.Locale
import kotlin.math.min

enum class Ozellik(val ad: String) {
    GUC("Güç"), ZEKA("Zekâ"), DISIPLIN("Disiplin"),
    YARATICILIK("Yaratıcılık"), SOSYALLIK("Sosyallik"), DAYANIKLILIK("Dayanıklılık")
}

data class Gorev(
    val ad: String,
    val tur: Ozellik,
    val dakika: Int,
    val xp: Int = dakika,
    val emek: Double = dakika.toDouble(),
    val ozel: Boolean = false,
    val tekrar: String = ""
) {
    val anahtar get() = ad.trim().replace(Regex("\\s+"), " ").lowercase(Locale.forLanguageTag("tr"))
}

val hazir = listOf(
    Gorev("Ders çalış", Ozellik.ZEKA, 30),
    Gorev("Kitap oku", Ozellik.ZEKA, 30),
    Gorev("Spor yap", Ozellik.GUC, 30),
    Gorev("Koşu yap", Ozellik.DAYANIKLILIK, 30),
    Gorev("Yürüyüş yap", Ozellik.DAYANIKLILIK, 45),
    Gorev("Kod yaz", Ozellik.YARATICILIK, 60),
    Gorev("Resim çiz", Ozellik.YARATICILIK, 30),
    Gorev("Sosyal etkinliğe katıl", Ozellik.SOSYALLIK, 60),
    Gorev("Yatağını topla", Ozellik.DISIPLIN, 0, 5, 3.0),
    Gorev("Odanı temizle", Ozellik.DISIPLIN, 0, 15, 15.0),
    Gorev("Planladığın saatte uyan", Ozellik.DISIPLIN, 0, 10, 9.0),
    Gorev("Bir arkadaşını ara", Ozellik.SOSYALLIK, 0, 10, 9.0),
    Gorev("Günlük plan hazırla", Ozellik.DISIPLIN, 0, 5, 3.0)
)

data class Sonuc(val gun: String, val gorev: Gorev)
data class Odul(val xp: Int, val artis: Double)
data class Seviye(val no: Int, val xp: Int, val hedef: Int)

fun seviyeBul(toplam: Int): Seviye {
    var kalan = toplam
    for (no in 1..50) {
        val hedef = when (no) {
            in 1..5 -> 100
            in 6..10 -> 200
            in 11..20 -> 300
            in 21..30 -> 400
            in 31..40 -> 500
            else -> 600
        }
        if (kalan < hedef) return Seviye(no, kalan, hedef)
        kalan -= hedef
    }
    return Seviye(51, 0, 0)
}

fun rutbe(ortalama: Double) = when {
    ortalama >= 95 -> "S+"
    ortalama >= 80 -> "S"
    ortalama >= 65 -> "A"
    ortalama >= 50 -> "B"
    ortalama >= 35 -> "C"
    ortalama >= 20 -> "D"
    else -> "E"
}

fun ilerlet(puan: Double, dakika: Double): Double {
    var deger = puan
    var kalan = dakika
    for ((sinir, maliyet) in listOf(30 to 30, 50 to 60, 70 to 90, 90 to 120, 100 to 180)) {
        if (deger >= sinir) continue
        val gereken = (sinir - deger) * maliyet
        if (kalan < gereken) return deger + kalan / maliyet
        kalan -= gereken
        deger = sinir.toDouble()
    }
    return deger
}

class Gelisim(sonuclar: List<Sonuc>, bugun: String) {
    val puanlar = Ozellik.entries.associateWith { 10.0 }.toMutableMap()
    val gunXp = mutableMapOf<String, Int>()
    private var gun = ""
    private var gunBasi = puanlar.toMap()
    var bugunXp = 0
        private set
    private var ozelXp = 0
    var toplam = 0
        private set

    init {
        for ((tarih, gorev) in sonuclar) {
            gunSec(tarih)
            val odul = hesapla(gorev)
            toplam += odul.xp
            bugunXp += odul.xp
            gunXp[tarih] = bugunXp
            if (gorev.ozel && gorev.dakika == 0) ozelXp += odul.xp
            puanlar[gorev.tur] = puanlar.getValue(gorev.tur) + odul.artis
        }
        gunSec(bugun)
    }

    private fun gunSec(tarih: String) {
        if (gun == tarih) return
        gun = tarih
        gunBasi = puanlar.toMap()
        bugunXp = 0
        ozelXp = 0
    }

    fun hesapla(g: Gorev): Odul {
        if (g.xp <= 0) return Odul(0, 0.0)
        var xp = min(g.xp, 300 - bugunXp)
        if (g.ozel && g.dakika == 0) xp = min(xp, 30 - ozelXp)
        val once = puanlar.getValue(g.tur)
        val sonra = ilerlet(once, g.emek * xp / g.xp)
        return Odul(xp, min(sonra, gunBasi.getValue(g.tur) + 3) - once)
    }
}
