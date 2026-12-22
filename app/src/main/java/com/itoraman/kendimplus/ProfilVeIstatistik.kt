package com.itoraman.kendimplus

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale

private val yesil = Color(0xFF55DFCA)
private val turuncu = Color(0xFFFFB36A)

@Composable
fun IstatistikEkrani(e: Ekran) {
    val i = remember(e) { istatistikHesapla(e) }
    val etiket = remember { DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("tr")) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("İstatistikler", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Ozet("Toplam görev", i.toplamGorev.toString(), yesil, Modifier.weight(1f))
            Ozet("Toplam XP", e.gelisim.toplam.toString(), mor, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Ozet("Günlük seri", "${i.seri.guncel} gün", turuncu, Modifier.weight(1f))
            Ozet("En uzun seri", "${i.seri.rekor} gün", turuncu, Modifier.weight(1f))
        }
        Column(Modifier.fillMaxWidth().background(kart, RoundedCornerShape(18.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Son 7 gün", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${i.sonYediXp} XP", color = mor)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                i.gunler.forEach { gun ->
                    val oran by animateFloatAsState(gun.xp / 300f, label = "Günlük XP")
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(gun.xp.toString(), fontSize = 10.sp, color = mor)
                        Box(Modifier.fillMaxWidth().height(92.dp)
                            .background(Color(0xFF343654), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.BottomCenter) {
                            if (oran > 0f) Box(Modifier.fillMaxWidth().fillMaxHeight(oran.coerceIn(0f, 1f))
                                .background(mor, RoundedCornerShape(6.dp)))
                        }
                        Text(gun.tarih.format(etiket), color = soluk, fontSize = 10.sp)
                        Text("${gun.tamamlanan} ✓", color = yesil, fontSize = 10.sp)
                    }
                }
            }
            Text("Günlük sınır: 300 XP", color = soluk, fontSize = 12.sp)
        }
        val tamamlanan = e.liste.filter { it.sira > 0 }.takeLast(12).reversed()
        Text("Son tamamlanan görevler", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (tamamlanan.isEmpty()) Text("İlk görevini tamamladığında burada görünecek.", color = soluk)
        tamamlanan.forEach { k ->
            Row(Modifier.fillMaxWidth().background(kart, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("✓", color = yesil, fontWeight = FontWeight.Bold)
                Column(Modifier.weight(1f)) {
                    Text(k.gorev.ad, fontWeight = FontWeight.SemiBold)
                    Text(k.gorev.tur.ad, color = soluk, fontSize = 12.sp)
                }
                Text(LocalDateYazi(k.gun), color = soluk, fontSize = 12.sp)
            }
        }
    }
}

private fun LocalDateYazi(gun: String) =
    java.time.LocalDate.parse(gun).format(DateTimeFormatter.ofPattern("dd.MM"))

@Composable
fun ProfilEkrani(e: Ekran, ad: String, fotograf: Bitmap?, fotografDegistir: (Bitmap?) -> Unit,
                 adKaydet: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kartOnizleme by remember { mutableStateOf<Bitmap?>(null) }
    var yukleniyor by remember { mutableStateOf(false) }
    val secici = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            yukleniyor = true
            try {
                fotografDegistir(withContext(Dispatchers.IO) { profilFotografiKaydet(context, uri) })
                Toast.makeText(context, "Profil fotoğrafı kaydedildi.", Toast.LENGTH_SHORT).show()
            } catch (ex: Exception) {
                Toast.makeText(context, "Fotoğraf açılamadı.", Toast.LENGTH_SHORT).show()
            } finally { yukleniyor = false }
        }
    }
    var duzenle by rememberSaveable { mutableStateOf(false) }
    var yeniAd by rememberSaveable(ad) { mutableStateOf(ad) }
    val puanlar = e.gelisim.puanlar
    val unvan = unvanBul(puanlar)
    val seviye = seviyeBul(e.gelisim.toplam)
    val derece = rutbe(puanlar.values.average())
    val istatistik = remember(e) { istatistikHesapla(e) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Profil", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        ProfilKarti(ad, unvan, derece, seviye.no, seviye.xp, seviye.hedef, fotograf)
        OutlinedButton(onClick = { yeniAd = ad; duzenle = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Adı düzenle")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { secici.launch("image/*") }, enabled = !yukleniyor,
                modifier = Modifier.weight(1f)) {
                Text(if (fotograf == null) "Fotoğraf ekle" else "Fotoğrafı değiştir")
            }
            if (fotograf != null) OutlinedButton(onClick = {
                try { profilFotografiSil(context); fotografDegistir(null) }
                catch (ex: Exception) { Toast.makeText(context, "Fotoğraf kaldırılamadı.", Toast.LENGTH_SHORT).show() }
            }, enabled = !yukleniyor, modifier = Modifier.weight(1f)) { Text("Fotoğrafı kaldır") }
        }
        Column(Modifier.fillMaxWidth().background(kart, RoundedCornerShape(18.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Karakter özellikleri", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Ozellik.entries.forEach { o ->
                val deger = puanlar.getValue(o)
                val oran by animateFloatAsState((deger / 100).toFloat(), label = o.ad)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(o.ad)
                    Text(sayi(deger), color = mor, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(progress = { oran.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp), color = mor,
                    trackColor = Color(0xFF343654))
            }
        }
        Text("Unvan, en çok geliştirdiğin özelliğe göre belirlenir. İlk unvan için bir özelliğini 15 puana çıkar.",
            color = soluk, fontSize = 13.sp)
        Button(onClick = {
            kartOnizleme = karakterKarti(e, ad, fotograf)
        }, modifier = Modifier.fillMaxWidth()) { Text("Karakterimi paylaş") }
        Text("Profil ve görev geçmişi bu cihazda saklanır. Paylaşım isteğe bağlıdır.",
            color = soluk, fontSize = 12.sp)
    }
    kartOnizleme?.let { gorsel ->
        AlertDialog(onDismissRequest = { kartOnizleme = null },
            title = { Text("Karakterimi paylaş") },
            text = { Image(gorsel.asImageBitmap(), "Karakter kartı", Modifier.fillMaxWidth().heightIn(max = 400.dp)) },
            confirmButton = { TextButton(onClick = {
                val metin = buildString {
                    appendLine("Kendim+ | $ad")
                    appendLine("$unvan · Seviye ${seviye.no} · Rütbe $derece")
                    appendLine("${e.gelisim.toplam} XP · ${istatistik.seri.guncel} günlük seri")
                    Ozellik.entries.forEach { appendLine("${it.ad}: ${sayi(puanlar.getValue(it))}/100") }
                    append("Tamamlanan görev: ${istatistik.toplamGorev}")
                }
                try { kartPaylas(context, gorsel, metin) }
                catch (ex: Exception) { Toast.makeText(context, "Kart paylaşılamadı.", Toast.LENGTH_SHORT).show() }
            }) { Text("Paylaş") } },
            dismissButton = { TextButton(onClick = { kartOnizleme = null }) { Text("Kapat") } })
    }
    if (duzenle) AlertDialog(onDismissRequest = { duzenle = false },
        title = { Text("Adını düzenle") },
        text = { OutlinedTextField(yeniAd, { yeniAd = it.take(35) },
            label = { Text("Ad") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { adKaydet(yeniAd.trim()); duzenle = false },
            enabled = yeniAd.isNotBlank()) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = { duzenle = false }) { Text("Vazgeç") } })
}
