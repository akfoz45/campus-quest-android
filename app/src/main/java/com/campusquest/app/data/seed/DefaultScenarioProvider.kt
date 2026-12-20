package com.campusquest.app.data.seed

import com.campusquest.app.domain.model.AnswerType
import com.campusquest.app.domain.model.Hint
import com.campusquest.app.domain.model.Scenario
import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.pattern.builder.ScenarioBuilder
import com.campusquest.app.domain.pattern.strategy.MultipleChoiceValidationStrategy
import com.campusquest.app.domain.pattern.strategy.NumericValidationStrategy
import com.campusquest.app.domain.pattern.strategy.ShortTextValidationStrategy

object DefaultScenarioProvider {
    const val DEFAULT_SCENARIO_ID = "SC01"

    fun buildMissingResearchFileScenario(): Scenario {
        return ScenarioBuilder()
            .setMetadata(
                id = DEFAULT_SCENARIO_ID,
                title = "Kayıp Araştırma Dosyası",
                description = "Güvenli arşive taşınan kritik araştırma dosyasının erişim parçaları kampüsün beş istasyonuna dağıtıldı. İpuçlarını topla, kutuyu aç ve dosyayı kurtar."
            )
            .addGroup(
                id = "G_FIELD",
                title = "Saha Araştırması",
                description = "İlk izleri sür ve iki bağımsız erişim parçasını topla."
            )
            .addGroup(
                id = "G_ARCHIVE",
                title = "Arşiv Operasyonu",
                description = "Parçaları birleştirerek kilitli kutuyu aç ve son arşiv şifresini çöz."
            )
            .addTask(
                TaskDefinition(
                    id = "T1",
                    scenarioId = DEFAULT_SCENARIO_ID,
                    groupId = "G_FIELD",
                    title = "Başlangıç Notu",
                    stationName = "Araştırma Ofisi",
                    storyPrompt = "Araştırma Ofisi masasında aceleyle bırakılmış bir transfer notu buldun: 'Dosya Güvenli Arşiv'e alındı. İlk kod parçası nadir katalogların arasında, ikinci parça ise sensör kalibrasyon defterinde saklı.'",
                    question = "Başlangıç notuna göre erişim parçalarını bulmak için hangi iki istasyona gitmelisin?",
                    answerType = AnswerType.MULTIPLE_CHOICE,
                    options = listOf(
                        "Kütüphane ve Laboratuvar",
                        "Öğrenci Merkezi ve Güvenli Arşiv",
                        "Kütüphane ve Öğrenci Merkezi",
                        "Yalnızca Güvenli Arşiv"
                    ),
                    validationStrategy = MultipleChoiceValidationStrategy(
                        correctOption = "Kütüphane ve Laboratuvar",
                        ignoreCase = true
                    ),
                    hints = listOf(
                        Hint(1, "Notta geçen 'nadir kataloglar' ve 'sensör kalibrasyon defteri' ifadelerine odaklan."),
                        Hint(2, "Kataloglar Kütüphane'de, kalibrasyon defteri ise Laboratuvar'dadır.")
                    ),
                    clueTitle = "Rota Planı",
                    clueContent = "Kütüphane (T2) ve Laboratuvar (T3) istasyonları birbirinden bağımsızdır; dilediğin sırayla araştırabilirsin.",
                    prerequisiteIds = emptySet(),
                    stationCode = "CQ|SC01|T1"
                )
            )
            .addTask(
                TaskDefinition(
                    id = "T2",
                    scenarioId = DEFAULT_SCENARIO_ID,
                    groupId = "G_FIELD",
                    title = "Katalog Bulmacası",
                    stationName = "Kütüphane",
                    storyPrompt = "Kütüphane katalog fişlerinde dört kitap özellikle işaretlenmiş: 'Algoritmalar', 'Lineer Cebir', 'Fizik İlkeleri', 'Ağ Mimarisi'. Fişin altında şu not yazılı: 'Baş harfleri sırayla oku.'",
                    question = "İşaretli dört kitabın baş harflerinden oluşan ilk kod parçası nedir?",
                    answerType = AnswerType.SHORT_TEXT,
                    validationStrategy = ShortTextValidationStrategy(
                        expectedAnswer = "ALFA",
                        ignoreCase = true
                    ),
                    hints = listOf(
                        Hint(1, "Dört kitap adının yalnızca ilk harflerini yan yana yaz."),
                        Hint(2, "A - L - F - A harfleri 4 harfli bir Yunan alfabesi adı oluşturur.")
                    ),
                    clueTitle = "Birinci Kod Parçası",
                    clueContent = "Kütüphaneden elde edilen ilk erişim parçası: ALFA",
                    prerequisiteIds = setOf("T1"),
                    stationCode = "CQ|SC01|T2"
                )
            )
            .addTask(
                TaskDefinition(
                    id = "T3",
                    scenarioId = DEFAULT_SCENARIO_ID,
                    groupId = "G_FIELD",
                    title = "Kalibrasyon Hesabı",
                    stationName = "Laboratuvar",
                    storyPrompt = "Laboratuvar defterinde şu deney notu yer alıyor: 'İkinci kod parçası, üç sensörün ölçüm toplamının 4 katından 16 çıkarılarak elde edilir. Ölçümler: 35, 42 ve 28.'",
                    question = "Deney notuna göre ikinci kod parçasını oluşturan sayısal değer kaçtır?",
                    answerType = AnswerType.NUMERIC,
                    validationStrategy = NumericValidationStrategy(
                        expectedValue = 404.0,
                        tolerance = 0.01
                    ),
                    hints = listOf(
                        Hint(1, "Önce üç ölçümü topla: 35 + 42 + 28 = 105."),
                        Hint(2, "Toplamı 4 ile çarp (420) ve sonuçtan 16 çıkar.")
                    ),
                    clueTitle = "İkinci Kod Parçası",
                    clueContent = "Laboratuvardan elde edilen ikinci erişim parçası: 404",
                    prerequisiteIds = setOf("T1"),
                    stationCode = "CQ|SC01|T3"
                )
            )
            .addTask(
                TaskDefinition(
                    id = "T4",
                    scenarioId = DEFAULT_SCENARIO_ID,
                    groupId = "G_ARCHIVE",
                    title = "Kilitli Kutu",
                    stationName = "Öğrenci Merkezi",
                    storyPrompt = "Öğrenci Merkezi emanet dolabındaki kilitli kutunun üzerinde 'PARCA1-PARCA2' etiketi bulunuyor. Kütüphane ve Laboratuvar'dan bulduğun iki parçayı aralarına tire (-) koyarak girmelisin.",
                    question = "Kilitli kutuyu açmak için iki kod parçasını 'PARCA1-PARCA2' biçiminde birleştirin:",
                    answerType = AnswerType.SHORT_TEXT,
                    validationStrategy = ShortTextValidationStrategy(
                        expectedAnswer = "ALFA-404",
                        ignoreCase = true
                    ),
                    hints = listOf(
                        Hint(1, "İpucu Günlüğü'ndeki Birinci ve İkinci Kod Parçası kayıtlarına bak."),
                        Hint(2, "İlk parça ALFA, ikinci parça 404; aralarına '-' koyarak yaz.")
                    ),
                    clueTitle = "Sezar Anahtarı",
                    clueContent = "Kutu açıldı! İçinden çıkan kâğıtta şu bilgi var: Güvenli Arşiv şifresi 26 harfli İngiliz alfabesinde +3 Sezar kaydırmasıyla şifrelenmiştir (çözmek için her harfi 3 adım geri al).",
                    prerequisiteIds = setOf("T2", "T3"),
                    stationCode = "CQ|SC01|T4"
                )
            )
            .addTask(
                TaskDefinition(
                    id = "T5",
                    scenarioId = DEFAULT_SCENARIO_ID,
                    groupId = "G_ARCHIVE",
                    title = "Son Arşiv Şifresi",
                    stationName = "Güvenli Arşiv",
                    storyPrompt = "Güvenli Arşiv kapısındaki terminalde şifreli tek bir kelime yanıp sönüyor: 'DUVLY'. Kilitli kutudan bulduğun Sezar anahtarını kullanarak şifreyi çöz.",
                    question = "Her harfi 26 harfli İngiliz alfabesinde 3 adım geri alarak 'DUVLY' kelimesinin şifresini çözün:",
                    answerType = AnswerType.SHORT_TEXT,
                    validationStrategy = ShortTextValidationStrategy(
                        expectedAnswer = "ARSIV",
                        ignoreCase = true
                    ),
                    hints = listOf(
                        Hint(1, "D'den 3 geri A, U'dan 3 geri R harfine karşılık gelir."),
                        Hint(2, "Sırayla D→A, U→R, V→S, L→I, Y→V olur; 5 harfli tek kelime.")
                    ),
                    clueTitle = "Kayıp Araştırma Dosyası",
                    clueContent = "Tebrikler! Güvenli Arşiv açıldı ve Kayıp Araştırma Dosyası eksiksiz biçimde kurtarıldı.",
                    prerequisiteIds = setOf("T4"),
                    stationCode = "CQ|SC01|T5"
                )
            )
            .build()
    }
}