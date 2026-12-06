package pl.noir.kamera

import kotlin.math.ln

/**
 * Filtry korekcyjne nakładane na obiektyw. Każdy zmienia barwę światła ORAZ zabiera jego część –
 * w trybie KLISZA trzeba to nadrobić dłuższym czasem, tak jak dawniej.
 * Strata światła wg tabel z epoki: 80A ≈ 2 EV, 80B ≈ 1⅔ EV, 85B ≈ ⅔ EV, 81A ≈ ⅓ EV.
 * transmit = przepuszczalność R, G, B (liniowo), już z tą stratą.
 */
class LensFilter(val name: String, val note: String, val evLoss: Float, val transmit: FloatArray) {
    /** Średnia przepuszczalność (jasność) – do kompensacji w trybie automatycznym. */
    val luma: Float get() = 0.2126f * transmit[0] + 0.7152f * transmit[1] + 0.0722f * transmit[2]
    val ev: Float get() = (ln(luma.toDouble()) / ln(2.0)).toFloat()
}

object LensFilters {
    private fun make(name: String, note: String, evLoss: Float, r: Float, g: Float, b: Float): LensFilter {
        val l = 0.2126f * r + 0.7152f * g + 0.0722f * b
        val k = Math.pow(2.0, -evLoss.toDouble()).toFloat() / l
        return LensFilter(name, note, evLoss, floatArrayOf(r * k, g * k, b * k))
    }

    val all = listOf(
        LensFilter("bez filtra", "", 0f, floatArrayOf(1f, 1f, 1f)),
        make("80A niebieski", "film dzienny przy żarówce 3200 K", 2f, 0.48f, 0.63f, 1.0f),
        make("80B niebieski", "film dzienny przy lampie 3400 K", 1.667f, 0.53f, 0.67f, 1.0f),
        make("85B pomarańczowy", "film do żarówki w świetle dziennym", 0.667f, 1.0f, 0.76f, 0.48f),
        make("81A ocieplający", "delikatne ocieplenie, np. w cieniu lub przy zachmurzeniu", 0.333f, 1.0f, 0.93f, 0.82f)
    )
}
