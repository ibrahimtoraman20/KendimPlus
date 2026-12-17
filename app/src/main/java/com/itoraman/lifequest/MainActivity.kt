package com.itoraman.lifequest

import android.os.Bundle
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LifeQuest() }
    }
}

val mor = Color(0xFFC89AFF)
val kart = Color(0xFF1D2040)
val soluk = Color(0xFFBBBBD5)

@Preview(showBackground = true, locale = "tr")
@Composable
fun LifeQuest() {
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
                if (secili == 0) AnaSayfa()
                else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(simgeler[secili], null, Modifier.size(44.dp), tint = mor)
                    Text(sekmeler[secili], style = MaterialTheme.typography.headlineSmall)
                    Text("Bu bölüm henüz hazır değil.", color = soluk)
                }
            }
        }
    }
}

@Composable
private fun AnaSayfa() {
    // Arayüzü denemek için örnek profil değerleri.
    val ozellikler = listOf("Güç" to 72, "Zekâ" to 81, "Disiplin" to 68,
        "Yaratıcılık" to 89, "Sosyallik" to 56, "Dayanıklılık" to 64)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo), null, Modifier.size(34.dp))
            Spacer(Modifier.width(8.dp))
            Text("LifeQuest", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        }
        ProfilKarti("İbrahim Toraman", "Mucit", "A", 24, 60, 400)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Özelliklerim", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("100 üzerinden", color = soluk, fontSize = 13.sp)
        }
        RadarGrafik(ozellikler)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Ozet("Bugün", "2 / 3 görev", Color(0xFF55DFCA), Modifier.weight(1f))
            Ozet("Günlük seri", "18 gün", Color(0xFFFFB36A), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfilKarti(ad: String, unvan: String, rutbe: String, seviye: Int, xp: Int, hedef: Int) {
    val renkler = listOf(Color(0xFF31285A), kart)
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(renkler),
        RoundedCornerShape(22.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(50.dp).background(mor, CircleShape), Alignment.Center) {
                Text(ad.split(" ").joinToString("") { it.take(1) }, color = kart,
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
            Text("$xp / $hedef XP", color = soluk, fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(9.dp).background(Color(0xFF464365), CircleShape)) {
            Box(Modifier.fillMaxWidth(xp.toFloat() / hedef).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color(0xFF9460FF), mor)), CircleShape))
        }
    }
}

@Composable
private fun Ozet(baslik: String, deger: String, renk: Color, modifier: Modifier) {
    Column(modifier.background(kart, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text(baslik, color = soluk, fontSize = 14.sp)
        Text(deger, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = renk)
    }
}
