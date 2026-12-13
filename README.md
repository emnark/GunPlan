# GünPlan — Kişisel Program, Ders Çalışma & Geri Sayım Uygulaması

**GünPlan**, günlük saatlik programını (00:00–23:59), haftalık ders çalışma planını ve yaklaşan önemli günlerin geri sayımını tamamen **offline** olarak cihazında takip etmeni sağlayan modern bir Android (Kotlin + Jetpack Compose + Material 3) uygulamasıdır.

## Özellikler

- **Ana Sayfa (Hızlı Erişim & Özet)**:
  - Tek dokunuşla Saatlik Görev, Önemli Gün, Ders Bloğu ekleme ve Yedekleme
  - Günlük tamamlanma halkası ve sıradaki aktif görev kartı
  - **En yakından en uzağa sıralı** yaklaşan geri sayımlar
  - Bugünün ders çalışma oturumlarına hızlı bakış
- **Günlük Saatlik Zaman Çizelgesi (00:00–23:59)**:
  - 24 saatlik çizelge görünümü (boş saate dokunup hızlı görev ekleme) + kompakt "Planlı Bloklar" modu
  - Haftalık gün şeridi & takvimden tarih seçme
  - Renkli kategoriler (*İş, Ders, Spor, Kişisel, Sağlık, Proje, Diğer*) ve tamamlandı tiki
- **Ders Çalışma Programı Sekmesi**:
  - Pazartesi–Pazar günlerine göre saatlik ders ve konu planı
  - Birden fazla güne aynı anda ders ekleme ve gün kopyalama
  - Günlük ve haftalık toplam çalışma süresi + oturum tamamlanma takibi
- **Önemli Günler & Geri Sayım**:
  - En yakından en uzağa sıralı geri sayım kartları (`DK`, `SAAT`, `YARIN`, `GÜN`)
  - Önem derecesi (*Kritik, Yüksek, Orta, Düşük*) ve filtreleme
- **Yerel Bildirim Hatırlatıcıları**:
  - Saatlik görevler, önemli günler ve haftalık ders oturumları için cihaz bildirimleri
  - Telefon yeniden başlatıldığında alarmları otomatik yenileme
- **Koyu & Açık Tema + Tek Tuşla JSON Yedekleme**:
  - Varsayılan modern koyu tema, tek dokunuşla açık temaya geçiş
  - Hesap veya internet gerektirmez; tek tuşla JSON yedek al / geri yükle
  - Son 7 günlük tamamlanma grafiği ve kategori dağılımı

## PC & Telefon Bulut Eşitleme (v1.1.0)

- **PC Web Arayüzü**: [https://emnark.github.io/GunPlan/](https://emnark.github.io/GunPlan/)
- Bilgisayardan tarayıcıyla saatlik görevlerini, ders programını ve önemli günlerini rahatça düzenle; verilerin **sadece sana özel Gizli (Secret) GitHub Gist** içinde saklanır.
- Aynı `gist` yetkili GitHub Token'ını hem PC Web arayüzüne hem telefondaki **GünPlan > Ayarlar** ekranına girdiğinde iki cihaz otomatik olarak iki yönlü eşitlenir ve telefon bildirimlerin otomatik kurulur.

## APK İndirme

En güncel kurulum dosyasını (**`GunPlan-v1.1.0.apk`**) bu reponun **[Releases](../../releases/latest)** sayfasından doğrudan telefonuna indirip kurabilirsin.

## Derleme (Geliştiriciler İçin)

```bash
./gradlew assembleRelease
```

APK çıktısı `app/build/outputs/apk/release/` klasöründe oluşur.
