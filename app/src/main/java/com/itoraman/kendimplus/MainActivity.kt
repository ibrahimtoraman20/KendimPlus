package com.itoraman.kendimplus

import android.os.Bundle
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.viewModels
import android.os.SystemClock
import java.time.LocalDate
import kotlinx.coroutines.delay
import android.widget.Toast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val model by viewModels<GorevModel>()
        setContent { KendimPlus(model) }
    }
}

val mor = Color(0xFFC89AFF)
val kart = Color(0xFF1D2040)
val soluk = Color(0xFFBBBBD5)

@Composable
fun KendimPlus(model: GorevModel) {
    val ekran by model.ekran.collectAsState()
    var simdi by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val tercihler = remember(context) { context.getSharedPreferences("profil", android.content.Context.MODE_PRIVATE) }
    var ad by remember { mutableStateOf(tercihler.getString("ad", "Yeni Kullanıcı") ?: "Yeni Kullanıcı") }
    var fotograf by remember(context) { mutableStateOf(profilFotografiOku(context)) }
    LaunchedEffect(model) {
        model.mesaj.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(ekran) {
        val e = ekran ?: return@LaunchedEffect
        while (true) {
            simdi = SystemClock.elapsedRealtime()
            if (LocalDate.now().toString() != e.gun) {
                model.yenile()
                break
            }
            delay(1000)
        }
    }
    val sekmeler = listOf("Ana Sayfa", "Görevler", "İstatistik", "Profil")
    val simgeler = listOf(Icons.Default.Home, Icons.Default.CheckCircle,
        Icons.Default.DateRange, Icons.Default.Person)
    var secili by rememberSaveable { mutableIntStateOf(0) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = mor, background = Color(0xFF0D0F23), onBackground = Color.White
    )) {
        Scaffold(bottomBar = {
            NavigationBar(containerColor = Color(0xFF161831)) {
                sekmeler.forEachIndexed { i, baslik ->
                    NavigationBarItem(
                        selected = secili == i,
                        onClick = { secili = i },
                        icon = { Icon(simgeler[i], contentDescription = null) },
                        label = { Text(baslik, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = mor, selectedTextColor = mor,
                            indicatorColor = Color(0xFF39305C),
                            unselectedIconColor = soluk, unselectedTextColor = soluk
                        )
                    )
                }
            }
        }) { bosluk ->
            Box(Modifier.padding(bosluk).fillMaxSize(), contentAlignment = Alignment.Center) {
                val e = ekran
                if (e == null) CircularProgressIndicator()
                else when (secili) {
                    0 -> AnaSayfa(e, ad, fotograf)
                    1 -> Gorevler(e, model, simdi)
                    2 -> IstatistikEkrani(e)
                    else -> ProfilEkrani(e, ad, fotograf, { fotograf = it }) {
                        ad = it
                        tercihler.edit().putString("ad", it).apply()
                    }
                }
            }
        }
    }
}

@Composable
private fun AnaSayfa(e: Ekran, ad: String, fotograf: Bitmap?) {
    val puanlar = e.gelisim.puanlar
    val ozellikler = Ozellik.entries.map { it.ad to puanlar.getValue(it) }
    val seviye = seviyeBul(e.gelisim.toplam)
    val tamamlanan = e.bugun.count { it.sira > 0 }
    val istatistik = remember(e) { istatistikHesapla(e) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo), null, Modifier.size(34.dp))
            Spacer(Modifier.width(8.dp))
            Text("Kendim+", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        }
        ProfilKarti(ad, "${unvanBul(puanlar)} · ${e.gelisim.toplam} XP",
            rutbe(puanlar.values.average()), seviye.no, seviye.xp, seviye.hedef, fotograf)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Özelliklerim", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("100 üzerinden", color = soluk, fontSize = 13.sp)
        }
        RadarGrafik(ozellikler)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Ozet("Bugün", "$tamamlanan / ${e.bugun.size} görev", Color(0xFF55DFCA), Modifier.weight(1f))
            Ozet("Bugünkü XP", "${e.gelisim.bugunXp} / 300", Color(0xFFFFB36A), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Ozet("Günlük seri", "${istatistik.seri.guncel} gün", Color(0xFFFFB36A), Modifier.weight(1f))
            Ozet("Toplam görev", istatistik.toplamGorev.toString(), mor, Modifier.weight(1f))
        }
    }
}

@Composable
fun ProfilKarti(ad: String, unvan: String, rutbe: String, seviye: Int, xp: Int, hedef: Int, fotograf: Bitmap? = null) {
    val renkler = listOf(Color(0xFF31285A), kart)
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(renkler),
        RoundedCornerShape(22.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(50.dp).background(mor, CircleShape), Alignment.Center) {
                if (fotograf != null) Image(fotograf.asImageBitmap(), "Profil fotoğrafı",
                    Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                else Text(ad.split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }, color = kart,
                    fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(ad, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(unvan, color = soluk)
            }
            Text(rutbe, Modifier.background(Color(0xFF493774), RoundedCornerShape(12.dp))
                .padding(horizontal = 13.dp, vertical = 6.dp),
                color = mor, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Seviye $seviye", fontWeight = FontWeight.SemiBold)
            Text(if (hedef == 0) "En üst seviye" else "$xp / $hedef XP", color = soluk, fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(9.dp).background(Color(0xFF464365), CircleShape)) {
            val oran by animateFloatAsState(if (hedef == 0) 1f else xp.toFloat() / hedef, label = "XP")
            Box(Modifier.fillMaxWidth(oran.coerceIn(0f, 1f)).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color(0xFF9460FF), mor)), CircleShape))
        }
    }
}

@Composable
fun Ozet(baslik: String, deger: String, renk: Color, modifier: Modifier) {
    Column(modifier.background(kart, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text(baslik, color = soluk, fontSize = 14.sp)
        Text(deger, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = renk)
    }
}
