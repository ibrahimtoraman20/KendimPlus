package com.itoraman.kendimplus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

fun sayi(deger: Double) = String.format(Locale.US, "%.3f", deger)
    .trimEnd('0').trimEnd('.').replace('.', ',')

@Composable
fun Gorevler(e: Ekran, model: GorevModel, simdi: Long) {
    var katalog by remember { mutableStateOf(false) }
    var yeni by remember { mutableStateOf(false) }
    var silinecek by remember { mutableStateOf<Kayit?>(null) }
    var hazirSilinecek by remember { mutableStateOf<HazirGorev?>(null) }
    val liste = if (katalog) e.hazirlar.map { it.gorev } else e.bugun.map { it.gorev }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text("Görevler", fontWeight = FontWeight.Bold, fontSize = 26.sp)
            Text("${e.gelisim.bugunXp} / 300 XP", color = mor)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Bugün", "Hazır").forEachIndexed { i, ad ->
                FilterChip(selected = katalog == (i == 1), onClick = { katalog = i == 1 },
                    label = { Text(ad) })
            }
        }
        if (katalog) Text("Her gün ekle seçeneği açık olan görevler her yeni günde Bugün listene gelir.",
            color = soluk, fontSize = 13.sp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (liste.isEmpty()) item {
                Text(if (katalog) "Hazır görev ekle" else "Bugün için görev seç", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(if (katalog) "Kendi günlük görevlerini oluştur." else "Hazır listesinden bir görev seçebilir veya kendi hedefini ekleyebilirsin.",
                    color = soluk, modifier = Modifier.padding(top = 8.dp))
            }
            items(liste, key = { it.anahtar }) { g ->
                val kayit = e.bugun.find { it.anahtar == g.anahtar }
                val h = e.hazirlar.find { it.anahtar == g.anahtar }
                val kalan = kayit?.kalan(simdi) ?: 0L
                val bitti = kayit != null && kayit.sira > 0
                val odul = e.gelisim.hesapla(g)
                val sure = if (g.dakika > 0) "${g.dakika} dk" else "Onaylı"
                Card(shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = kart, contentColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(g.ad, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text("$sure · ${g.tur.ad}" + if (h?.gunluk == true) " · Her gün" else "",
                                    color = soluk, fontSize = 14.sp)
                            }
                            if (katalog && h != null) IconButton(onClick = { hazirSilinecek = h }) {
                                Icon(Icons.Default.Delete, "Hazır görev sil", tint = soluk)
                            }
                            if (!katalog && kayit != null) IconButton(onClick = { silinecek = kayit }) {
                                Icon(Icons.Default.Delete, "Görevi sil", tint = soluk)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            if (katalog && h != null) {
                                Text("+${odul.xp} XP · +${sayi(odul.artis)} puan", color = mor, fontSize = 13.sp)
                            } else if (bitti) {
                                Text("✓ Tamamlandı", color = Color(0xFF55DFCA))
                            } else {
                                Column(Modifier.weight(1f)) {
                                    Text("+${odul.xp} XP · +${sayi(odul.artis)} puan", color = mor, fontSize = 13.sp)
                                    if (!katalog && kayit?.baslangic != null)
                                        Text("%02d:%02d".format(kalan / 60, kalan % 60), fontSize = 21.sp)
                                }
                                if (kayit != null) {
                                    Button(onClick = { model.durumDegistir(kayit) }) {
                                        Text(when {
                                            kalan == 0L -> "Tamamla"
                                            kayit.baslangic != null -> "Sıfırla"
                                            else -> "Başlat"
                                        })
                                    }
                                }
                            }
                        }
                        if (katalog && h != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(h.gunluk, { model.gunlukDegistir(h) },
                                    { Text(if (h.gunluk) "✓ Her gün" else "Her gün ekle", fontSize = 12.sp) })
                                OutlinedButton(enabled = kayit == null, onClick = { model.ekle(g) }) {
                                    Text(if (kayit == null) "Bugüne ekle" else "Bugünde var", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        Button(onClick = { yeni = true }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text(if (katalog) "+ Hazır görev ekle" else "+ Görev ekle", modifier = Modifier.padding(5.dp))
        }
    }

    if (yeni) YeniGorev(e, katalog, { yeni = false }) {
        if (katalog) model.hazirEkle(it) else model.ekle(it)
        yeni = false
    }
    hazirSilinecek?.let { h ->
        AlertDialog(onDismissRequest = { hazirSilinecek = null },
            title = { Text("Hazır görev silinsin mi?") },
            text = { Text("Hazır listeden ve bugünkü tamamlanmamış görevlerden kaldırılır. Geçmiş ödüllerin kalır.") },
            confirmButton = { TextButton(onClick = { model.hazirSil(h); hazirSilinecek = null }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { hazirSilinecek = null }) { Text("Vazgeç") } })
    }
    silinecek?.let { k ->
        AlertDialog(onDismissRequest = { silinecek = null },
            title = { Text("Görevi sil?") },
            text = { Text("“${k.gorev.ad}” bugünden kaldırılır. Bugünkü ödülü ve varsa tekrarı iptal edilir.") },
            confirmButton = { TextButton(onClick = { model.sil(k); silinecek = null }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { silinecek = null }) { Text("Vazgeç") } })
    }
}

@Composable
private fun YeniGorev(e: Ekran, katalog: Boolean, kapat: () -> Unit, ekle: (Gorev) -> Unit) {
    var ad by remember { mutableStateOf("") }
    var tur by remember { mutableStateOf(Ozellik.ZEKA) }
    var sure by remember { mutableStateOf("30") }
    var zamanli by remember { mutableStateOf(true) }
    var tekrar by remember { mutableStateOf("") }
    val dk = if (zamanli) sure.toIntOrNull() ?: 0 else 0
    val g = if (zamanli) Gorev(ad.trim(), tur, dk, ozel = true, tekrar = tekrar)
        else Gorev(ad.trim(), tur, 0, 5, 3.0, true, tekrar)
    val hata = when {
        ad.isBlank() -> "Bir görev adı yaz."
        !katalog && e.bugun.any { it.anahtar == g.anahtar } -> "Bu görev zaten listende."
        e.hazirlar.any { it.anahtar == g.anahtar } -> "Bu görev Hazır listesinde var."
        zamanli && dk !in 1..180 -> "1 ile 180 dakika arasında bir süre gir."
        else -> null
    }
    AlertDialog(onDismissRequest = kapat, title = { Text(if (katalog) "Yeni hazır görev" else "Yeni görev") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(ad, { ad = it.take(55) }, singleLine = true, label = { Text("Görev adı") })
                Ozellik.entries.chunked(2).forEach { satir ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        satir.forEach { o ->
                            FilterChip(tur == o, { tur = o }, { Text(o.ad, fontSize = 12.sp) })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sayaç kullan", Modifier.weight(1f))
                    Switch(zamanli, { zamanli = it })
                }
                if (zamanli) OutlinedTextField(sure, { sure = it.filter(Char::isDigit).take(3) },
                    singleLine = true, label = { Text("Dakika") })
                if (!katalog) {
                Text("Bugün ekle ve seçilen günlerde tekrarla", Modifier.padding(top = 10.dp))
                listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").withIndex()
                    .toList().chunked(4).forEach { satir ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for ((i, gun) in satir) {
                                val kod = (i + 1).toString()
                                FilterChip(kod in tekrar, {
                                    tekrar = if (kod in tekrar) tekrar.replace(kod, "") else tekrar + kod
                                }, { Text(gun, fontSize = 12.sp) })
                            }
                        }
                    }
                } else Text("Yalnızca hazır listeye eklenecek.", color = soluk)
                Text(hata ?: "Şu anki ödül +${e.gelisim.hesapla(g).xp} XP", color = mor)
            }
        },
        confirmButton = { TextButton(enabled = hata == null, onClick = { ekle(g) }) { Text("Ekle") } },
        dismissButton = { TextButton(onClick = kapat) { Text("Vazgeç") } })
}
