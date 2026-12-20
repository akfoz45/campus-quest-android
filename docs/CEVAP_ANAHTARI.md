# Kampüs Avı — Gösterim Materyali, Cevap Anahtarı ve Kabul Kontrol Raporu

Bu doküman, **Tasarım Desenleri 2026 Vize Ödevi (Bireysel Proje)** kapsamında geliştirilen **Kampüs Avı (Campus Quest)** Android uygulamasının başlangıç senaryo verilerini, öğretim elemanı için kısa cevap anahtarını, QR istasyon kodlarını ve zorunlu kabul kontrollerinin doğrulama sonuçlarını içerir.

---

## 1. Senaryo Başlangıç Verileri

- **Senaryo ID:** `SC01`
- **Senaryo Başlığı:** Kayıp Araştırma Dosyası
- **Görev Grupları (Composite):**
  1. **`G_FIELD` — Saha Araştırması:** `T1`, `T2`, `T3`
  2. **`G_ARCHIVE` — Arşiv Operasyonu:** `T4`, `T5`
- **Grup & Önkoşul Ayrımı:** `T2` ve `T3` aynı grupta (`G_FIELD`) yer almasına rağmen birbirine bağlı değildir; `T1` tamamlandıktan sonra **her iki sırada da** çözülebilirler.
- **Azami Senaryo Puanı:** `500` (5 görev × 100 puan)

---

## 2. Öğretim Elemanı İçin Kısa Cevap Anahtarı

| Görev | İstasyon | Grup | QR İstasyon Kodu | Önkoşul | Cevap Türü | Doğru Cevap |
|---|---|---|---|---|---|---|
| **T1** | Araştırma Ofisi | `G_FIELD` | `CQ\|SC01\|T1` | Yok | Çoktan Seçmeli | `Kütüphane ve Laboratuvar` |
| **T2** | Kütüphane | `G_FIELD` | `CQ\|SC01\|T2` | `T1` | Kısa Metin | `ALFA` |
| **T3** | Laboratuvar | `G_FIELD` | `CQ\|SC01\|T3` | `T1` | Sayısal | `404` (`±0.01` tolerans) |
| **T4** | Öğrenci Merkezi | `G_ARCHIVE` | `CQ\|SC01\|T4` | `T2` ve `T3` | Kısa Metin | `ALFA-404` |
| **T5** | Güvenli Arşiv | `G_ARCHIVE` | `CQ\|SC01\|T5` | `T4` | Şifre Çözme (Kısa Metin) | `ARSIV` |

> **Önemli:** QR kodları yalnızca `CQ|<SENARYO_ID>|<GOREV_ID>` biçiminde istasyon tanımlayıcısı taşır; **hiçbir QR kodu doğru cevabı içermez.**
> Yazdırılabilir ve ekranda taranabilir 5 QR istasyon kartı için bkz.: [QR_Istasyon_Kartlari.pdf](qr_cards/QR_Istasyon_Kartlari.pdf) ve `docs/qr_cards/T1..T5_*.png`.

---

## 3. Görev Ayrıntıları, Sorular ve İpuçları

### T1 — Başlangıç Notu (Araştırma Ofisi)
- **QR Kodu:** `CQ|SC01|T1` | **Önkoşul:** Yok | **Tür:** Çoktan Seçmeli
- **Soru:** Başlangıç notuna göre erişim parçalarını bulmak için hangi iki istasyona gitmelisin?
- **Seçenekler:** `Kütüphane ve Laboratuvar` *(Doğru)* | `Öğrenci Merkezi ve Güvenli Arşiv` | `Kütüphane ve Öğrenci Merkezi` | `Yalnızca Güvenli Arşiv`
- **İpucu 1:** Notta geçen 'nadir kataloglar' ve 'sensör kalibrasyon defteri' ifadelerine odaklan.
- **İpucu 2:** Kataloglar Kütüphane'de, kalibrasyon defteri ise Laboratuvar'dadır.
- **Keşfedilen İpucu (Rota Planı):** Kütüphane (T2) ve Laboratuvar (T3) istasyonları birbirinden bağımsızdır; dilediğin sırayla araştırabilirsin.

### T2 — Katalog Bulmacası (Kütüphane)
- **QR Kodu:** `CQ|SC01|T2` | **Önkoşul:** `T1` | **Tür:** Kısa Metin
- **Soru:** İşaretli dört kitabın (*Algoritmalar, Lineer Cebir, Fizik İlkeleri, Ağ Mimarisi*) baş harflerinden oluşan ilk kod parçası nedir?
- **Doğru Cevap:** `ALFA` (büyük/küçük harf duyarsız, baş/son boşluk yok sayılır; örn. `  alfa ` geçerlidir)
- **İpucu 1:** Dört kitap adının yalnızca ilk harflerini yan yana yaz.
- **İpucu 2:** A - L - F - A harfleri 4 harfli bir Yunan alfabesi adı oluşturur.
- **Keşfedilen İpucu (Birinci Kod Parçası):** Kütüphaneden elde edilen ilk erişim parçası: `ALFA`

### T3 — Kalibrasyon Hesabı (Laboratuvar)
- **QR Kodu:** `CQ|SC01|T3` | **Önkoşul:** `T1` | **Tür:** Sayısal
- **Soru:** Deney notuna göre (`(35 + 42 + 28) × 4 - 16`) ikinci kod parçasını oluşturan sayısal değer kaçtır?
- **Doğru Cevap:** `404` (`404.0`, tolerans `±0.01`, virgül veya nokta ondalık ayırıcısı desteklenir)
- **İpucu 1:** Önce üç ölçümü topla: 35 + 42 + 28 = 105.
- **İpucu 2:** Toplamı 4 ile çarp (420) ve sonuçtan 16 çıkar.
- **Keşfedilen İpucu (İkinci Kod Parçası):** Laboratuvardan elde edilen ikinci erişim parçası: `404`

### T4 — Kilitli Kutu (Öğrenci Merkezi)
- **QR Kodu:** `CQ|SC01|T4` | **Önkoşul:** `T2` ve `T3` | **Tür:** Kısa Metin
- **Soru:** Kilitli kutuyu açmak için iki kod parçasını `PARCA1-PARCA2` biçiminde birleştirin.
- **Doğru Cevap:** `ALFA-404` (büyük/küçük harf duyarsız, baş/son boşluk yok sayılır)
- **İpucu 1:** İpucu Günlüğü'ndeki Birinci ve İkinci Kod Parçası kayıtlarına bak.
- **İpucu 2:** İlk parça ALFA, ikinci parça 404; aralarına '-' koyarak yaz.
- **Keşfedilen İpucu (Sezar Anahtarı):** Güvenli Arşiv şifresi 26 harfli İngiliz alfabesinde +3 Sezar kaydırmasıyla şifrelenmiştir (çözmek için her harfi 3 adım geri al).

### T5 — Son Arşiv Şifresi (Güvenli Arşiv)
- **QR Kodu:** `CQ|SC01|T5` | **Önkoşul:** `T4` | **Tür:** Kısa Metin (Şifre Çözme)
- **Soru:** Her harfi 26 harfli İngiliz alfabesinde 3 adım geri alarak `DUVLY` kelimesinin şifresini çözün.
- **Doğru Cevap:** `ARSIV` (D→A, U→R, V→S, L→I, Y→V; büyük/küçük harf duyarsız)
- **İpucu 1:** D'den 3 geri A, U'dan 3 geri R harfine karşılık gelir.
- **İpucu 2:** Sırayla D→A, U→R, V→S, L→I, Y→V olur; 5 harfli tek kelime.
- **Keşfedilen İpucu (Kayıp Araştırma Dosyası):** Tebrikler! Güvenli Arşiv açıldı ve Kayıp Araştırma Dosyası eksiksiz biçimde kurtarıldı.

---

## 4. Puanlama ve Doğrulama Kuralları

- **Bireysel Puanlama Politikası:** $\text{GörevPuanı} = \max(0,\ 100 - 10H - 5W)$
  - $H$: Görevde ilk kez açılan **farklı** ipucu sayısı
  - $W$: Görev tamamlanmadan önce gönderilen yanlış cevap sayısı
  - Örnek: 1 ipucu ve 2 yanlış cevap → $\max(0, 100 - 10 - 10) = 80$ puan.
- **Metin Doğrulama Politikası:** Girdinin başındaki ve sonundaki boşluklar `.trim()` ile silinir; Türkçe yerelleştirmeye uyumlu büyük/küçük harf duyarsız (`ignoreCase = true`) karşılaştırma yapılır.
- **Sayısal Doğrulama Politikası:** Baş/son boşluklar silinir, `,` karakteri `.` olarak normalize edilir ve `|girilen - beklenen| <= 0.01` toleransı uygulanır.

---

## 5. Zorunlu Kabul Kontrolleri (1–6) Test Sonuçları

Tüm kabul kontrolleri `./gradlew testDebugUnitTest` (22/22 test başarılı, 0 hata, 0 uyarı) ve `RoomPersistenceInstrumentedTest` ile otomatik olarak doğrulanmıştır:

| # | Zorunlu Kabul Kontrolü | Doğrulayan Otomatik Test(ler) | Sonuç |
|---|---|---|---|
| **1** | T2 ve T3 herhangi bir sırada tamamlanabilir; T4, ikisi de tamamlanana kadar kilitli kalır. | `CampusQuestAcceptanceTest.acceptance1_t2AndT3CanBeCompletedInAnyOrder_andT4RemainsLockedUntilBothCompleted` & `CampusQuestViewModelTest.fullPlaythrough_withHintWrongAnswerAndObserverEvents_completesScenario` | **GEÇTİ** |
| **2** | Yanlış cevaplar görevleri tamamlamaz ve geçersiz kodlar ilerlemeyi değiştirmez. | `CampusQuestAcceptanceTest.acceptance2_wrongAnswersDoNotComplete_andInvalidQrCodesDoNotChangeProgress` & `StationCodeAdapterTest` | **GEÇTİ** |
| **3** | Aynı ipucunun yeniden açılması, cezasının tekrar uygulanmasına neden olmaz. | `CampusQuestAcceptanceTest.acceptance3_reopeningSameHintDoesNotApplyDuplicatePenalty` & `CampusQuestViewModelTest.fullPlaythrough_...` | **GEÇTİ** |
| **4** | Tekrarlanan doğru cevaplar veya taramalar yeniden puan kazandırmaz. | `CampusQuestAcceptanceTest.acceptance4_repeatedCorrectAnswersOrScansDoNotAwardDuplicatePoints` | **GEÇTİ** |
| **5** | Uygulamanın yeniden başlatılması ilerlemeyi ve ipucu parçalarını geri yükler. | `CampusQuestAcceptanceTest.acceptance5_appRestartRestoresProgressAndClues_andNewSessionPreservesHistory`, `RoomGameRepositoryTest.repository_persistsSessionProgressCluesAndCompletion`, `CampusQuestViewModelTest.initialLoad_restoresResumableSessionAndHistory`, `RoomPersistenceInstrumentedTest` | **GEÇTİ** |
| **6** | Yinelenen görev tanımlayıcıları, eksik önkoşul referansları ve önkoşul döngüleri reddedilir. | `CampusQuestAcceptanceTest.acceptance6_builderRejectsDuplicateIds_unknownPrereqs_andCycles` | **GEÇTİ** |
| **Ek** | Atomik kayıt başarısız olursa Observer olay yayımlamaz; Composite grup ilerlemesi önkoşullardan bağımsız hesaplanır. | `CampusQuestAcceptanceTest.observerDoesNotPublishCompletionEventWhenPersistenceFails`, `CampusQuestAcceptanceTest.compositeGroupCalculatesProgressIndependentlyFromPrerequisites` | **GEÇTİ** |
