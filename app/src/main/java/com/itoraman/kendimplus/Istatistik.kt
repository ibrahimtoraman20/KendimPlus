package com.itoraman.kendimplus

import java.time.LocalDate

data class GunOzet(val tarih: LocalDate, val tamamlanan: Int, val xp: Int)
data class Seri(val guncel: Int, val rekor: Int)

fun seriHesapla(tarihler: Set<LocalDate>, bugun: LocalDate): Seri {
    val gunler = tarihler.filter { !it.isAfter(bugun) }.sorted()
    var devam = 0
    var rekor = 0
    var once: LocalDate? = null
    for (gun in gunler) {
        devam = if (once?.plusDays(1) == gun) devam + 1 else 1
        rekor = maxOf(rekor, devam)
        once = gun
    }
    val guncel = if (once == bugun || once == bugun.minusDays(1)) devam else 0
    return Seri(guncel, rekor)
}

fun unvanBul(puanlar: Map<Ozellik, Double>): String {
    val enYuksek = puanlar.maxByOrNull { it.value } ?: return "Yeni Başlayan"
    if (enYuksek.value < 15.0) return "Yeni Başlayan"
    return when (enYuksek.key) {
        Ozellik.GUC -> "Sporcu"
        Ozellik.ZEKA -> "Bilgin"
        Ozellik.DISIPLIN -> "Planlayıcı"
        Ozellik.YARATICILIK -> "Mucit"
        Ozellik.SOSYALLIK -> "İletişimci"
        Ozellik.DAYANIKLILIK -> "Azimli"
    }
}

data class Istatistik(val gunler: List<GunOzet>, val seri: Seri, val toplamGorev: Int,
                      val sonYediXp: Int, val aktifGun: Int)

fun istatistikHesapla(e: Ekran): Istatistik {
    val bugun = LocalDate.parse(e.gun)
    val tamamlanan = e.liste.filter { it.sira > 0 && it.gun <= e.gun }
    val sayilar = tamamlanan.groupingBy { it.gun }.eachCount()
    val gunler = (6 downTo 0).map { fark ->
        val tarih = bugun.minusDays(fark.toLong())
        GunOzet(tarih, sayilar[tarih.toString()] ?: 0, e.gelisim.gunXp[tarih.toString()] ?: 0)
    }
    return Istatistik(gunler, seriHesapla(sayilar.keys.map { LocalDate.parse(it) }.toSet(), bugun),
        tamamlanan.size, gunler.sumOf { it.xp }, sayilar.size)
}
