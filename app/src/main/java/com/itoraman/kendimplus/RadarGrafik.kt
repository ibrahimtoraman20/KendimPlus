package com.itoraman.kendimplus

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarGrafik(ozellikler: List<Pair<String, Double>>) {
    val oranlar = ozellikler.mapIndexed { i, o ->
        val oran by animateFloatAsState(o.second.toFloat() / 100f, label = "Özellik $i")
        oran
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Etiket(ozellikler[0])
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Etiket(ozellikler[5])
                Spacer(Modifier.height(44.dp))
                Etiket(ozellikler[4])
            }
            Canvas(Modifier.weight(2.2f).aspectRatio(0.9f)) {
                val yaricap = size.height * 0.46f
                fun nokta(i: Int, oran: Float): Offset {
                    val aci = i * Math.PI / 3
                    return center + Offset(sin(aci).toFloat(), -cos(aci).toFloat()) * yaricap * oran
                }

                fun altigen(koseler: List<Offset>) = Path().apply {
                    moveTo(koseler.first().x, koseler.first().y)
                    koseler.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }

                for (kat in 1..5) {
                    val koseler = List(6) { nokta(it, kat / 5f) }
                    drawPath(altigen(koseler), mor.copy(alpha = kat * 0.09f),
                        style = Stroke(1.dp.toPx()))
                }
                for (i in 0..5) {
                    drawLine(mor.copy(alpha = 0.35f), center, nokta(i, 1f), 1.dp.toPx())
                }

                val puanlar = oranlar.mapIndexed { i, oran -> nokta(i, oran.coerceIn(0f, 1f)) }
                val alan = altigen(puanlar)
                drawPath(alan, Brush.verticalGradient(listOf(Color(0xB8995BFF), Color(0x505C4BBE))))
                drawPath(alan, mor, style = Stroke(2.dp.toPx()))
                puanlar.forEach { drawCircle(Color(0xFFE4CBFF), 3.dp.toPx(), it) }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Etiket(ozellikler[1])
                Spacer(Modifier.height(44.dp))
                Etiket(ozellikler[2])
            }
        }
        Etiket(ozellikler[3])
    }
}

@Composable
private fun Etiket(ozellik: Pair<String, Double>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(ozellik.first, fontSize = 12.sp, lineHeight = 16.sp)
        Text(sayi(ozellik.second), color = mor, fontSize = 16.sp,
            fontWeight = FontWeight.Bold, lineHeight = 20.sp)
    }
}
