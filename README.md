# Kendim+

Kotlin ve Jetpack Compose ile geliştirilen, günlük görevleri tamamlayarak kişisel gelişimi takip etmeyi amaçlayan Android uygulaması.

## Özellikler

- Altı karakter özelliği ve radar grafiği
- Hazır ve kişisel görevler, sayaç ve günlük tekrar
- XP, seviye, rütbe ve unvan
- Görev geçmişi, son yedi günün istatistikleri ve günlük seri
- Profil fotoğrafı ve görsel karakter kartı paylaşımı
- Room ile çevrimdışı veri kaydı

## Puanlama

Süreli görevler dakika başına 1 XP verir. Basit hazır görevler tahmini emeğe göre 5–15 XP kazandırır. Süresiz kişisel görevler 5 XP verir; günlük toplamları 30 XP ile sınırlıdır. Günlük toplam XP sınırı 300, her özellik için günlük artış sınırı 3 puandır. Özellikler 100 puana ulaştığında gelişim durur.

Hazır görev oluşturmak günlük listeye otomatik eklemez. Kullanıcı görevini Bugüne ekle veya Her gün ekle seçenekleriyle planlar. Görevler kişisel beyana dayanır.

## Çalıştırma

Android Studio ile KendimPlus klasörünü aç. Gradle eşitlemesinden sonra bir emülatör veya Android 8.0 ve üzeri bir cihaz seçip Run tuşuna bas.

APK: app/build/outputs/apk/debug/app-debug.apk

Web sürümü ayrı KendimPlusWeb klasöründedir. Her sürüm kendi cihazında veri saklar; Android ve web arasında otomatik eşitleme yoktur.
