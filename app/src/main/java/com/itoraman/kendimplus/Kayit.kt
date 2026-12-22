package com.itoraman.kendimplus

import android.app.Application
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

@Entity(primaryKeys = ["gun", "anahtar"])
data class Kayit(
    val gun: String,
    val anahtar: String,
    @Embedded val gorev: Gorev,
    val baslangic: Long? = null,
    val oturum: Int = 0,
    val sira: Long = 0
) {
    fun kalan(simdi: Long): Long {
        val gecen = baslangic?.let { (simdi - it).coerceAtLeast(0) / 1000 } ?: 0L
        return (gorev.dakika * 60L - gecen).coerceAtLeast(0)
    }
}

@Entity
data class HazirGorev(
    @PrimaryKey val anahtar: String,
    @Embedded val gorev: Gorev,
    val gunluk: Boolean = false
)

fun gunlukEksikler(hazirlar: List<HazirGorev>, kayitlar: List<Kayit>, gun: String): List<Kayit> {
    val varOlan = kayitlar.filter { it.gun == gun }.map { it.anahtar }.toSet()
    return hazirlar.filter { it.gunluk && it.anahtar !in varOlan }.map {
        Kayit(gun, it.anahtar, it.gorev.copy(tekrar = ""))
    }
}

private fun varsayilanHazir(db: SupportSQLiteDatabase) {
    for (g in hazir) {
        db.execSQL("INSERT INTO HazirGorev (anahtar, ad, tur, dakika, xp, emek, ozel, tekrar, gunluk) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any?>(g.anahtar, g.ad, g.tur.name, g.dakika, g.xp, g.emek, if (g.ozel) 1 else 0, "", 0))
    }
}

private val migration1to2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS HazirGorev (anahtar TEXT NOT NULL PRIMARY KEY, ad TEXT NOT NULL, tur TEXT NOT NULL, dakika INTEGER NOT NULL, xp INTEGER NOT NULL, emek REAL NOT NULL, ozel INTEGER NOT NULL, tekrar TEXT NOT NULL, gunluk INTEGER NOT NULL)")
        varsayilanHazir(db)
    }
}

@Dao
interface GorevDao {
    @Query("SELECT * FROM Kayit ORDER BY gun, sira, rowid")
    suspend fun hepsi(): List<Kayit>

    @Upsert suspend fun kaydet(kayit: Kayit)
    @Delete suspend fun sil(kayit: Kayit)

    @Query("UPDATE Kayit SET tekrar = '' WHERE anahtar = :ad")
    suspend fun tekrariKapat(ad: String)

    @Query("SELECT * FROM HazirGorev ORDER BY rowid")
    suspend fun hazirListe(): List<HazirGorev>

    @Upsert suspend fun hazirKaydet(gorev: HazirGorev)
    @Delete suspend fun hazirSil(gorev: HazirGorev)
}

@Database(entities = [Kayit::class, HazirGorev::class], version = 2, exportSchema = false)
abstract class GorevDb : RoomDatabase() {
    abstract fun dao(): GorevDao
}

data class Ekran(val gun: String, val liste: List<Kayit>, val hazirlar: List<HazirGorev> = emptyList()) {
    val bugun = liste.filter { it.gun == gun }
    val gelisim = Gelisim(liste.filter { it.sira > 0 }.map { Sonuc(it.gun, it.gorev) }, gun)
}

class GorevModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, GorevDb::class.java, "kendim.db")
        .addMigrations(migration1to2)
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) { varsayilanHazir(db) }
        }).build()
    private val dao = db.dao()
    private val oturum = Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private val kilit = Mutex()
    val ekran = MutableStateFlow<Ekran?>(null)
    val mesaj = MutableSharedFlow<String>(extraBufferCapacity = 4)

    init { yenile() }

    private fun islem(blok: suspend (String, List<Kayit>) -> Unit) {
        viewModelScope.launch {
            kilit.withLock {
                try {
                    val tarih = LocalDate.now()
                    val gun = tarih.toString()
                    db.withTransaction {
                        val tumu = dao.hepsi()
                        if (ekran.value?.gun != gun) {
                            for (k in tumu) {
                                if (k.baslangic != null && (k.gun != gun || k.oturum != oturum))
                                    dao.kaydet(k.copy(baslangic = null))
                            }
                            for (k in tumu.asReversed().distinctBy { it.anahtar }.filter { it.gorev.tekrar.isNotEmpty() }) {
                                if (tarih.dayOfWeek.value.toString() in k.gorev.tekrar &&
                                    tumu.none { it.gun == gun && it.anahtar == k.anahtar })
                                    dao.kaydet(Kayit(gun, k.anahtar, k.gorev))
                            }
                        }
                        for (k in gunlukEksikler(dao.hazirListe(), dao.hepsi(), gun)) dao.kaydet(k)
                        blok(gun, dao.hepsi().filter { it.gun == gun })
                    }
                    ekran.value = Ekran(gun, dao.hepsi(), dao.hazirListe())
                } catch (e: android.database.SQLException) {
                    mesaj.tryEmit("Görevler kaydedilemedi. Tekrar dene.")
                }
            }
        }
    }

    fun yenile() = islem { _, _ -> }

    fun ekle(g: Gorev) = islem { gun, liste ->
        if (liste.any { it.anahtar == g.anahtar }) {
            mesaj.tryEmit("Bu görev bugün zaten listende.")
        } else {
            dao.tekrariKapat(g.anahtar)
            dao.kaydet(Kayit(gun, g.anahtar, g))
        }
    }

    fun sil(k: Kayit) = islem { _, liste ->
        if (k in liste) {
            dao.hazirListe().find { it.anahtar == k.anahtar && it.gunluk }?.let {
                dao.hazirKaydet(it.copy(gunluk = false))
            }
            dao.tekrariKapat(k.anahtar)
            dao.sil(k)
        }
    }

    fun hazirEkle(g: Gorev) = islem { _, _ ->
        if (dao.hazirListe().any { it.anahtar == g.anahtar }) {
            mesaj.tryEmit("Bu görev Hazır listesinde var.")
            return@islem
        }
        val temiz = g.copy(tekrar = "")
        dao.hazirKaydet(HazirGorev(g.anahtar, temiz, false))
        mesaj.tryEmit("Hazır listeye eklendi.")
    }

    fun gunlukDegistir(h: HazirGorev) = islem { gun, liste ->
        val mevcut = dao.hazirListe().find { it.anahtar == h.anahtar } ?: return@islem
        if (mevcut.gunluk != h.gunluk) return@islem
        val aktif = !mevcut.gunluk
        dao.tekrariKapat(h.anahtar)
        dao.hazirKaydet(mevcut.copy(gunluk = aktif))
        val k = liste.find { it.anahtar == h.anahtar }
        if (aktif && k == null) dao.kaydet(Kayit(gun, h.anahtar, h.gorev.copy(tekrar = "")))
        if (!aktif && k != null && k.sira == 0L) dao.sil(k)
    }

    fun hazirSil(h: HazirGorev) = islem { _, liste ->
        val mevcut = dao.hazirListe().find { it.anahtar == h.anahtar } ?: return@islem
        dao.tekrariKapat(h.anahtar)
        dao.hazirSil(mevcut)
        liste.find { it.anahtar == h.anahtar && it.sira == 0L }?.let { dao.sil(it) }
        mesaj.tryEmit("Hazır görev silindi.")
    }

    fun durumDegistir(k: Kayit) = islem { _, liste ->
        if (k !in liste || k.sira > 0) return@islem
        if (k.kalan(SystemClock.elapsedRealtime()) == 0L) {
            val eski = Ekran(k.gun, dao.hepsi()).gelisim
            val odul = eski.hesapla(k.gorev)
            dao.kaydet(k.copy(baslangic = null, sira = liste.maxOf { it.sira } + 1))
            val oncekiSeviye = seviyeBul(eski.toplam).no
            val yeniSeviye = seviyeBul(eski.toplam + odul.xp).no
            val bilgi = if (yeniSeviye > oncekiSeviye) "Seviye $yeniSeviye! "
                else "Görev tamamlandı! "
            mesaj.tryEmit(bilgi + "+${odul.xp} XP, +${sayi(odul.artis)} ${k.gorev.tur.ad}")
        } else if (k.baslangic != null) {
            dao.kaydet(k.copy(baslangic = null))
        } else if (liste.any { it.baslangic != null }) {
            mesaj.tryEmit("Önce çalışan sayacı bitir veya sıfırla.")
        } else {
            dao.kaydet(k.copy(baslangic = SystemClock.elapsedRealtime(), oturum = oturum))
        }
    }
}
