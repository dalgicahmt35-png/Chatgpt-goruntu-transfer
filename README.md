# Görsel Köprü 2.0 – ChatGPT Görsel Transfer ve İşaretleme

Android uygulaması: çoklu görsel seçme, kamera ile çekim, görsel üzerinde işaretleme, bölgeye özel talimat yazma ve işaretli görselleri ChatGPT'ye aktarma.

## Özellikler
- Galeriden en fazla 200 görsel seçme (cihaz/Android Photo Picker sınırları uygulanabilir)
- Kamera ile fotoğraf çekme
- Görsel üzerinde daire çizme
- Ok çizme
- Serbest çizim
- Belirli bir noktaya yazılı talimat ekleme (ör. "Bu butonu daire yap")
- Son işareti geri alma ve tüm işaretleri temizleme
- İşaretlemeleri orijinal görsele işleyerek JPG olarak dışa aktarma
- Proje adı ve genel açıklama
- Türkçe ChatGPT inceleme raporu
- Raporu panoya kopyalama
- İşaretli görselleri ve raporu Android paylaşım menüsüyle paylaşma

## Kullanım
1. Galeriden görsel veya görseller seç.
2. Düzenlemek istediğin görselin küçük resmine dokun.
3. Daire, Ok, Serbest çizim veya Açıklama aracını seç.
4. Görsel üzerinde çizim yap; Açıklama aracıyla ilgili bölgeye özel talimat yaz.
5. İşaretlemeleri kaydet.
6. Genel notunu yazıp raporu oluştur.
7. İşaretli görselleri ve raporu ChatGPT'ye paylaş.

## APK
GitHub Actions, main dalına her gönderimde Debug APK derler. APK, başarılı Actions çalışmasının Artifacts bölümünden indirilebilir.

## Gereksinimler
JDK 17, Android SDK 35, Gradle 8.9.

## Sınırlar
Bu uygulama görsel üzerinde yerel işaretleme ve dışa aktarma yapar. Görselleri kendi başına yapay zekâ ile yorumlamaz ve ChatGPT yükleme limitlerini artırmaz. ChatGPT'ye aktarım Android paylaşım menüsünden yapılır; çok sayıda görselde uygulama veya sohbet yükleme limitleri nedeniyle partiler hâlinde göndermek gerekebilir.
