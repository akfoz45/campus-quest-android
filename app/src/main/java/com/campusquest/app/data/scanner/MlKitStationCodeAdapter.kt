package com.campusquest.app.data.scanner

import com.campusquest.app.domain.pattern.adapter.StationCodeAdapter
import com.campusquest.app.domain.pattern.adapter.StationCodePayload
import com.google.mlkit.vision.barcode.common.Barcode

/**
 * Somut Adapter: ML Kit Barcode nesnesini domain katmanının beklediği
 * ortak StationCodePayload arayüzüne uyarlar.
 */
class MlKitBarcodeAdapter : StationCodeAdapter<Barcode> {
    override fun adapt(input: Barcode): StationCodePayload? {
        val value = input.rawValue?.trim()
        if (value.isNullOrEmpty()) return null
        return StationCodePayload(
            rawCode = value,
            sourceLabel = "QR Kamera"
        )
    }
}
