# Kampüs Avı (Campus Quest) — Android Mobil Keşif Oyunu

**İzmir Kâtip Çelebi Üniversitesi — Tasarım Desenleri (2026) Vize Ödevi (Bireysel Proje)**  
**Öğrenci:** Akif Özdemir (`230401073`)

Kampüs Avı; oyuncuların QR istasyon kodlarını taradığı, farklı türlerde bulmacaları çözdüğü, ipuçlarını günlüğünde topladığı ve önkoşul kurallarına göre sonraki istasyonların kilidini açtığı **çevrimdışı (offline-first)** bir Android keşif oyunudur. Proje; nesne yönelimli tasarım, katmanlı mimari ve GoF + kurumsal tasarım desenlerinin gerçek bir mobil uygulamada eksiksiz uygulanmasını gösterir.

---

## Özellikler

- **Çevrimdışı Oynanabilirlik:** İnternet bağlantısı veya çevrimiçi hesap gerektirmez; tüm ilerleme ve geçmiş oturumlar yerel SQLite (Room) veritabanında saklanır.
- **DAG Tabanlı Görev İlerlemesi:** `T1` tamamlandıktan sonra `T2` ve `T3` herhangi bir sırada çözülebilir; `T4` her ikisinin de tamamlanmasını, `T5` ise `T4`'ün tamamlanmasını gerektirir.
- **3 Farklı Cevap Türü:** Çoktan seçmeli (`MULTIPLE_CHOICE`), sayısal (`NUMERIC`) ve kısa metin / şifre çözme (`SHORT_TEXT`).
- **QR Tarama + Elle Giriş Fallback:** CameraX + ML Kit Barcode Scanning ile canlı QR okuma; kamera izni reddedildiğinde veya emülatörde kamera bulunamadığında aynı `StationCodeAdapter` iş akışını kullanan elle istasyon kodu girişi.
- **Atomik Kalıcılık & Yeniden Başlatma Desteği:** Görev tamamlama, puan, keşfedilen ipucu ve yeni açılan görevler tek `@Transaction` ile kaydedilir; uygulama kapatılıp açıldığında oturuma kalınan yerden devam edilebilir.
- **6 Zorunlu Görünüm (Material 3):**
  1. Senaryo seçimi, yeni oyun ve oyuna devam etme (`HomeScreen`)
  2. Şematik DAG akışı, Composite grup ilerlemeleri ve görev listesi (`QuestMapScreen`)
  3. Canlı QR tarama ve elle giriş (`QrScannerScreen`)
  4. Görev detayları, cevap girişi ve 2 aşamalı ipucu sistemi (`TaskDetailScreen`)
  5. İpucu günlüğü ve canlı Observer olay günlüğü (`ClueJournalScreen`)
  6. Nihai sonuçlar, görev bazlı puan tablosu ve oturum geçmişi (`ResultsHistoryScreen`)

---

## Uygulanan Tasarım Desenleri

Bireysel proje gereksinimi olan en az 4 GoF desenine ek olarak toplam **6 GoF tasarım deseni**, **Repository Deseni** ve **MVVM Mimari Deseni** uygulanmıştır:

| Kategori | Desen | Temel Sınıflar / Arayüzler | Sorumluluk |
|---|---|---|---|
| **Oluşturucu (GoF)** | **Builder** | `ScenarioBuilder`, `ScenarioValidationException` | Senaryo ve grupları adım adım oluşturur; yinelenen ID, bilinmeyen önkoşul ve döngüleri (DFS) reddeder. |
| **Yapısal (GoF)** | **Composite** | `QuestComponent`, `TaskLeaf`, `TaskGroup` | Tekil görevleri ve adlandırılmış grupları ortak arayüzle yönetir; grup tamamlama ve puanını hesaplar. |
| **Yapısal (GoF — Ek)** | **Adapter** | `StationCodeAdapter<T>`, `MlKitBarcodeAdapter`, `ManualStationCodeAdapter` | ML Kit QR tarama sonuçları ile elle girişi ortak `StationCodePayload` akışına uyarlar. |
| **Davranışsal (GoF)** | **State** | `TaskState`, `LockedState`, `ReadyState`, `InProgressState`, `CompletedState`, `TaskContext` | Her görev durumunda izin verilen ve reddedilen eylemleri alan mantığında kapsüller. |
| **Davranışsal (GoF)** | **Observer** | `GameEvent`, `GameEventObserver`, `GameEventManager`, `GameActivityLogObserver` | Başarılı kalıcı kayıt sonrasında olayları ViewModel/UI ve dinleyicilere (ek puan vermeden) yayımlar. |
| **Davranışsal (GoF)** | **Strategy** | `AnswerValidationStrategy`, `MultipleChoiceValidationStrategy`, `NumericValidationStrategy`, `ShortTextValidationStrategy` | Cevap doğrulama kurallarını görev türünden ve oyun motorundan bağımsız değiştirilebilir kılar. |
| **Veri Erişim** | **Repository** | `GameRepository`, `RoomGameRepository`, `GameDao`, `CampusQuestDatabase` | Domain katmanını Room/SQLite detaylarından yalıtır; atomik tamamlama işlemi sunar. |
| **Mimari** | **MVVM** | `CampusQuestViewModel`, `CampusQuestUiState`, `CampusQuestApp` | Jetpack Compose sunum katmanını iş kurallarından tek yönlü veri akışı (`StateFlow`) ile ayırır. |

---

## Teknoloji Yığını ve Sürümler

| Bileşen | Seçim / Sürüm |
|---|---|
| **Programlama Dili** | Kotlin `2.2.10` (JVM Target `11`) |
| **Platform** | Android (Jetpack Compose + Material 3, Compose BOM `2026.02.01`) |
| **Android Gradle Plugin** | AGP `9.2.1`, KSP `2.2.10-2.0.2` |
| **SDK Sürümleri** | `minSdk = 26` (Android 8.0), `targetSdk = 36`, `compileSdk = 37` |
| **Veritabanı** | AndroidX Room (SQLite) `2.7.1` (`room-runtime`, `room-ktx`, `room-compiler`) |
| **Navigasyon & Lifecycle** | Navigation Compose `2.8.4`, Lifecycle / ViewModel Compose `2.11.1` |
| **QR Tarama** | CameraX `1.4.0` (`core`, `camera2`, `lifecycle`, `view`) + Google ML Kit Barcode Scanning `17.3.0` |
| **Test & CI** | JUnit `4.13.2`, Kotlinx Coroutines Test `1.9.0`, AndroidX Test JUnit `1.3.0`, GitHub Actions CI |

### QR Tarama Kütüphanesi ve Entegrasyonu
- **Kütüphaneler:** `androidx.camera:*:1.4.0` ve `com.google.mlkit:barcode-scanning:17.3.0` (`Barcode.FORMAT_QR_CODE` ile yalnızca QR kodlarına odaklanır).
- **Entegrasyon Akışı:** `QrCameraPreview` bileşeni CameraX `ImageAnalysis` karelerini ML Kit'e aktarır. Algılanan `Barcode` nesnesi `MlKitBarcodeAdapter` ile `StationCodePayload`'a dönüştürülür, 2 saniyelik duplicate debounce uygulanır ve `CampusQuestViewModel.handleStationPayload` → `GameEngine.handleStationCode` → `QrCodeParser` akışına iletilir.
- **Kamera Yok / İzin Reddi:** `AndroidManifest.xml` içinde `android.hardware.camera` özelliği `required="false"` olarak tanımlıdır; kamera kullanılamadığında ekran kullanıcı dostu bir uyarı ve aynı Adapter akışını kullanan elle giriş alanı sunar.

---

## Doğrulama ve Puanlama Politikaları

- **Metin Politikası (`SHORT_TEXT`, `MULTIPLE_CHOICE`):** Baş/son boşluklar yok sayılır (`.trim()`), büyük/küçük harf duyarsız karşılaştırma uygulanır.
- **Sayısal Politika (`NUMERIC`):** Baş/son boşluklar yok sayılır, `,` ondalık ayırıcısı `.` olarak kabul edilir ve `±0.01` tolerans uygulanır.
- **Puanlama Formülü (Bireysel):** `GörevPuanı = max(0, 100 - 10H - 5W)`
  - `H`: Görevde açılan farklı ipucu sayısı (aynı ipucunu tekrar açmak ek ceza vermez)
  - `W`: Yanlış cevap deneme sayısı (geçersiz QR kodları yanlış cevap sayılmaz)
  - Oturum toplam puanı her zaman kaydedilmiş görev puanlarından hesaplanır; azami puan `500`'dür.

---

## Kurulum, Derleme ve Çalıştırma

### Gereksinimler
- **Android Studio** (Ladybug / Meerkat veya üzeri) ve **JDK 17+**
- **Desteklenen Cihaz / Emülatör:** Android 8.0+ (API 26 ve üzeri) fiziksel Android cihaz veya Android Emulator (API 26–36)

### Komut Satırından Derleme ve Test
```powershell
# 1. Birim ve kabul testlerini çalıştır (22 test: Domain, Hardening, Room Repository, Adapter, ViewModel)
.\gradlew.bat testDebugUnitTest

# 2. Çalıştırılabilir Debug APK üret
.\gradlew.bat assembleDebug
# Çıktı: app/build/outputs/apk/debug/app-debug.apk

# 3. Bağlı cihaz veya emülatörde Room kalıcılık enstrümantasyon testini çalıştır (isteğe bağlı)
.\gradlew.bat connectedDebugAndroidTest
```

### Sınıf İçi Gösterim Adımları
1. Uygulamayı Android cihazda veya emülatörde açın ve **Yeni Oyun Başlat** butonuna dokunun.
2. [docs/qr_cards/QR_Istasyon_Kartlari.pdf](docs/qr_cards/QR_Istasyon_Kartlari.pdf) dosyasındaki (veya `docs/qr_cards/T1..T5_*.png` görsellerindeki) QR kartlarını ekrandan ya da çıktı üzerinden tarayın.
3. Kamerasız emülatörde test ederken **QR Tara** ekranındaki **Elle İstasyon Kodu Girişi** alanına `CQ|SC01|T1` .. `CQ|SC01|T5` kodlarını yazın.
4. Sorular, doğru cevaplar ve kabul kontrolü senaryoları için [docs/CEVAP_ANAHTARI.md](docs/CEVAP_ANAHTARI.md) dosyasına bakın.

---

## Teslim Materyalleri

- **Tasarım Dokümanı (PDF — Mimari, Desenler ve UML Diyagramları):** [docs/Tasarim_Dokumani.pdf](docs/Tasarim_Dokumani.pdf)
- **QR İstasyon Kartları (Yazdırılabilir PDF + 5 PNG):** [docs/qr_cards/QR_Istasyon_Kartlari.pdf](docs/qr_cards/QR_Istasyon_Kartlari.pdf)
- **Cevap Anahtarı, Başlangıç Verileri ve Kabul Kontrol Raporu:** [docs/CEVAP_ANAHTARI.md](docs/CEVAP_ANAHTARI.md)

---

## Yapay Zekâ Kullanımı Beyanı

Bu projenin geliştirme sürecinde mimari değerlendirme, Jetpack Compose ekran iskeletlerinin hızlandırılması, birim test senaryolarının genişletilmesi ve dokümantasyon/UML şemalarının düzenlenmesi aşamalarında yapay zekâ kodlama asistanından destek alınmıştır. Tüm tasarım desenleri, iş kuralları, veritabanı şeması ve testler öğrenci tarafından incelenmiş, doğrulanmış ve derlenip çalıştırılmıştır.

## Kaynaklar ve Kütüphane Atıfları

1. Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1995). *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley.
2. Freeman, E., Robson, E., Bates, B., & Sierra, K. (2004). *Head First Design Patterns*. O'Reilly Media.
3. Nystrom, R. (2014). *Game Programming Patterns*. https://gameprogrammingpatterns.com/
4. Refactoring.Guru — Design Patterns. https://refactoring.guru/design-patterns
5. Android Developers — Jetpack Compose, Room, CameraX & Architecture Guide. https://developer.android.com/
6. Google ML Kit — Barcode Scanning API. https://developers.google.com/ml-kit/vision/barcode-scanning
7. Segno — Pure Python ISO/IEC 18004 QR Code Generator (sınıf içi QR kartlarını üretmek için kullanılmıştır).
