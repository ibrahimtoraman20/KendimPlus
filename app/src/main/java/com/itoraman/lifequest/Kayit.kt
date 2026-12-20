package com.itoraman.lifequest

import android.app.Application
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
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

@Dao
interface GorevDao {
    @Query("SELECT * FROM Kayit ORDER BY gun, sira, rowid")
    suspend fun hepsi(): List<Kayit>

    @Upsert suspend fun kaydet(kayit: Kayit)
    @Delete suspend fun sil(kayit: Kayit)

    @Query("UPDATE Kayit SET tekrar = '' WHERE anahtar = :ad")
    suspend fun tekrariKapat(ad: String)
}

@Database(entities = [Kayit::class], version = 1, exportSchema = false)
abstract class GorevDb : RoomDatabase() {
    abstract fun dao(): GorevDao
}

data class Ekran(val gun: String, val liste: List<Kayit>) {
    val bugun = liste.filter { it.gun == gun }
    val gelisim = Gelisim(liste.filter { it.sira > 0 }.map { Sonuc(it.gun, it.gorev) }, gun)
}

class GorevModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, GorevDb::class.java, "kendim.db").build()
    private val dao = db.dao()
    private val oturum = Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private val kilit = Mutex()
    val ekran = MutableStateFlow<Ekran?>(null)
    val mesaj = MutableSharedFlow<String>(extraBufferCapacity = 4)

    init { yenile() }

    // Aynı anda gelen iki dokunuş da en son kaydı kontrol eder.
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
                            for (k in tumu.filter { it.gorev.tekrar.isNotEmpty() }.distinctBy { it.anahtar }) {
                                if (tarih.dayOfWeek.value.toString() in k.gorev.tekrar &&
                                    tumu.none { it.gun == gun && it.anahtar == k.anahtar })
                                    dao.kaydet(Kayit(gun, k.anahtar, k.gorev))
                            }
                        }
                        blok(gun, dao.hepsi().filter { it.gun == gun })
                    }
                    ekran.value = Ekran(gun, dao.hepsi())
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
            dao.tekrariKapat(k.anahtar)
            dao.sil(k)
        }
    }

    fun durumDegistir(k: Kayit) = islem { _, liste ->
        if (k !in liste || k.sira > 0) return@islem
        if (k.kalan(SystemClock.elapsedRealtime()) == 0L) {
            dao.kaydet(k.copy(baslangic = null, sira = liste.maxOf { it.sira } + 1))
        } else if (k.baslangic != null) {
            dao.kaydet(k.copy(baslangic = null))
        } else if (liste.any { it.baslangic != null }) {
            mesaj.tryEmit("Önce çalışan sayacı bitir veya sıfırla.")
        } else {
            dao.kaydet(k.copy(baslangic = SystemClock.elapsedRealtime(), oturum = oturum))
        }
    }
}
