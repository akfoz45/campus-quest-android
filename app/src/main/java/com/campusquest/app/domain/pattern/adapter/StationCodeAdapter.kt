package com.campusquest.app.domain.pattern.adapter

/**
 * Ortak istasyon kodu veri modeli.
 * QR kamera taraması ve elle giriş gibi farklı kaynaklar bu yapıya uyarlanır.
 */
data class StationCodePayload(
    val rawCode: String,
    val sourceLabel: String
)

/**
 * Adapter Deseni (Target): Farklı giriş kaynaklarını ortak bir istasyon kodu
 * arayüzüne dönüştürerek aynı etkinleştirme iş akışının kullanılmasını sağlar.
 */
interface StationCodeAdapter<in T> {
    fun adapt(input: T): StationCodePayload?
}

/**
 * Somut Adapter: Kullanıcı tarafından elle girilen metni ortak payload'a uyarlar.
 */
class ManualStationCodeAdapter : StationCodeAdapter<String> {
    override fun adapt(input: String): StationCodePayload? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return StationCodePayload(
            rawCode = trimmed,
            sourceLabel = "Elle Giriş"
        )
    }
}
