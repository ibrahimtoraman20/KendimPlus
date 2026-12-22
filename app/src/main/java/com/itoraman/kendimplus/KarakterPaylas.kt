package com.itoraman.kendimplus

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File

private fun fotografDosyasi(context: Context) = File(context.filesDir, "profil.jpg")

fun profilFotografiOku(context: Context): Bitmap? =
    BitmapFactory.decodeFile(fotografDosyasi(context).absolutePath)

fun profilFotografiKaydet(context: Context, uri: Uri): Bitmap {
    val kaynak = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val kenar = maxOf(info.size.width, info.size.height)
            val oran = minOf(1f, 960f / kenar)
            decoder.setTargetSize((info.size.width * oran).toInt().coerceAtLeast(1),
                (info.size.height * oran).toInt().coerceAtLeast(1))
        }
    } else {
        val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, sinir) }
        var ornek = 1
        while (maxOf(sinir.outWidth, sinir.outHeight) / ornek > 960) ornek *= 2
        context.contentResolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = ornek })
        } ?: error("Fotoğraf okunamadı")
    }
    val boyut = minOf(kaynak.width, kaynak.height)
    val kare = Bitmap.createBitmap(kaynak, (kaynak.width-boyut)/2, (kaynak.height-boyut)/2, boyut, boyut)
    val sonuc = Bitmap.createScaledBitmap(kare, 320, 320, true)
    val gecici = File(context.filesDir, "profil.tmp")
    gecici.outputStream().use { check(sonuc.compress(Bitmap.CompressFormat.JPEG, 85, it)) }
    check(gecici.renameTo(fotografDosyasi(context)))
    return sonuc
}

fun profilFotografiSil(context: Context) {
    val dosya = fotografDosyasi(context)
    if (dosya.exists()) check(dosya.delete())
}

fun karakterKarti(e: Ekran, ad: String, fotograf: Bitmap?): Bitmap {
    val bitmap = Bitmap.createBitmap(840, 1000, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val beyaz = Color.rgb(249, 247, 255)
    val mor = Color.rgb(200, 154, 255)
    val soluk = Color.rgb(187, 187, 213)
    fun kutu(x: Float, y: Float, w: Float, h: Float, r: Float, renk: Int) {
        p.color = renk; p.shader = null
        canvas.drawRoundRect(x, y, x+w, y+h, r, r, p)
    }
    fun yazi(metin: String, x: Float, y: Float, boyut: Float, renk: Int = beyaz,
             sag: Boolean = false, sinir: Float = 720f) {
        p.shader = null; p.color = renk; p.textSize = boyut
        p.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        p.textAlign = if (sag) Paint.Align.RIGHT else Paint.Align.LEFT
        val genislik = p.measureText(metin)
        if (genislik > sinir) p.textSize *= sinir/genislik
        canvas.drawText(metin, x, y, p)
    }
    p.shader = LinearGradient(0f, 0f, 840f, 1000f, Color.rgb(48,37,84),
        Color.rgb(13,15,35), Shader.TileMode.CLAMP)
    canvas.drawRect(0f,0f,840f,1000f,p)
    kutu(36f,36f,768f,928f,34f,Color.rgb(27,28,55))
    yazi("Kendim+",72f,105f,44f,mor)
    yazi("KARAKTER KARTI",768f,101f,22f,soluk,true)
    p.color = mor
    canvas.drawCircle(134f,208f,60f,p)
    if (fotograf != null) {
        canvas.save()
        val yol = Path().apply { addCircle(134f,208f,60f,Path.Direction.CW) }
        canvas.clipPath(yol)
        canvas.drawBitmap(fotograf,null,RectF(74f,148f,194f,268f),p)
        canvas.restore()
    } else {
        yazi(ad.take(2).uppercase(),95f,226f,46f,Color.rgb(48,37,84))
    }
    val puanlar = e.gelisim.puanlar
    val seviye = seviyeBul(e.gelisim.toplam)
    val istatistik = istatistikHesapla(e)
    yazi(ad,218f,195f,39f,beyaz,sinir=520f)
    yazi(unvanBul(puanlar),218f,238f,27f,mor)
    kutu(72f,302f,696f,100f,22f,Color.rgb(53,42,89))
    yazi("SEVİYE ${seviye.no}",96f,343f,29f)
    yazi(rutbe(puanlar.values.average()),744f,348f,44f,mor,true)
    yazi("${e.gelisim.toplam} XP",96f,380f,27f,mor)
    yazi("ÖZELLİKLER",72f,465f,27f,soluk)
    Ozellik.entries.forEachIndexed { j, o ->
        val y = 510f+j*61f
        val puan = puanlar.getValue(o)
        yazi(o.ad,72f,y,27f)
        yazi("${sayi(puan)}/100",768f,y,27f,mor,true)
        kutu(72f,y+14f,696f,9f,5f,Color.rgb(65,64,93))
        kutu(72f,y+14f,(696*puan/100).toFloat().coerceIn(0f,696f),9f,5f,mor)
    }
    yazi("${istatistik.toplamGorev} görev tamamlandı",72f,914f,26f,Color.rgb(85,223,202))
    yazi("${istatistik.seri.guncel} gün seri",768f,914f,26f,Color.rgb(255,179,106),true)
    return bitmap
}

fun kartPaylas(context: Context, bitmap: Bitmap, metin: String) {
    val klasor = File(context.cacheDir, "paylasim").apply { mkdirs() }
    val dosya = File(klasor, "KendimPlus-Karakter.png")
    dosya.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".paylasim", dosya)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, metin)
        clipData = ClipData.newRawUri("Kendim+ karakter kartı", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Karakterini paylaş"))
}
