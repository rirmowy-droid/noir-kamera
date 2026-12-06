package pl.noir.kamera

/**
 * Historyczne procesy barwne – każdy to inna "maszyna" do rozpoznawania i wytwarzania koloru.
 * Macierze podawane są wierszami:
 *   sens  – wiersze = warstwy (R, G, B), kolumny = ile światła czerwonego/zielonego/niebieskiego widzą
 *   dyeA  – wiersze = światło R, G, B, kolumny = barwnik C, M, Y (główne i niechciane pochłanianie)
 * Krzywe: gamma, Dmin, Dmax, czułość (log10 naświetlenia w środku krzywej).
 */
class ColorProcess(
    val name: String,
    val short: String,
    val note: String,
    val type: Int,                 // 1 autochrom, 2 trójtaśmowy, 3 odwracalny, 4 negatyw–pozytyw, 5 dyfuzyjny
    val sens: FloatArray,
    val dyeA: FloatArray,
    val printA: FloatArray,
    val negCurve: FloatArray,
    val posCurve: FloatArray,
    val mask: Float,
    val dir: Float,
    val keyBlack: Float,
    val grain: Float,
    val grainSize: Float,
    val glow: Float,
    val halation: FloatArray,
    val fadeProfile: FloatArray,   // jak szybko blakną barwniki C, M, Y tego procesu
    val iso: Int,
    val tungsten: Boolean,
    val cellCount: Float = 0f
) {
    /** Udaje kliszę dla reszty aplikacji (balans bieli, światłomierz, ISO). */
    val asStock: FilmStock = FilmStock(
        name, floatArrayOf(0.2126f, 0.7152f, 0.0722f), 1f, 0f, grain, grainSize, glow, 0.35f,
        floatArrayOf(1f, 1f, 1f), iso, color = true, tungsten = tungsten
    )
}

object ColorProcesses {

    // barwniki przeniesione (druk barwnikowy): dobierane pod czystość barwy – małe niechciane pochłanianie
    private val IMBIBITION = floatArrayOf(
        1.00f, 0.05f, 0.00f,
        0.12f, 1.00f, 0.05f,
        0.05f, 0.15f, 1.00f
    )

    // barwniki tworzone w wywołaniu przezrocza wielowarstwowego
    private val REVERSAL_DYES = floatArrayOf(
        1.00f, 0.06f, 0.00f,
        0.22f, 1.00f, 0.06f,
        0.10f, 0.25f, 1.00f
    )

    // barwniki chromogeniczne lat 50.–70.: cyjan pochłania też zieleń i błękit, magenta – błękit
    private val CHROMO_NEG = floatArrayOf(
        1.00f, 0.08f, 0.01f,
        0.30f, 1.00f, 0.10f,
        0.12f, 0.38f, 1.00f
    )
    private val CHROMO_PRINT = floatArrayOf(
        1.00f, 0.10f, 0.02f,
        0.25f, 1.00f, 0.08f,
        0.10f, 0.30f, 1.00f
    )
    // wczesne barwniki bez maskowania – brudniejsze
    private val EARLY_NEG = floatArrayOf(
        1.00f, 0.12f, 0.02f,
        0.35f, 1.00f, 0.12f,
        0.18f, 0.42f, 1.00f
    )

    // barwniki chromogenicznego papieru fotograficznego lat 60.
    private val PAPER_60S = floatArrayOf(
        1.00f, 0.12f, 0.03f,
        0.28f, 1.00f, 0.10f,
        0.12f, 0.32f, 1.00f
    )

    // barwniki-wywoływacze odbitki błyskawicznej: słabsza magenta, więc błękity uciekają w zieleń
    private val DYE_DEVELOPERS = floatArrayOf(
        1.00f, 0.10f, 0.03f,
        0.30f, 0.85f, 0.10f,
        0.15f, 0.40f, 0.95f
    )

    // barwniki przezrocza II generacji – czystsze
    private val REVERSAL_DYES_II = floatArrayOf(
        1.00f, 0.05f, 0.00f,
        0.18f, 1.00f, 0.05f,
        0.08f, 0.22f, 1.00f
    )

    private fun diag(r: Float, g: Float, b: Float) = floatArrayOf(r, 0f, 0f, 0f, g, 0f, 0f, 0f, b)

    val all = listOf(
        ColorProcess(
            "Autochrom 1907 · płyta rastrowa",
            "Autochrom 1907",
            "Mozaika ziaren skrobi barwionych na pomarańczowo, zielono i fioletowo + czarno-biała emulsja wywołana odwracalnie. Kolor addytywny, miękki, pastelowy, z widocznym rastrem.",
            1,
            diag(0.80f, 1.00f, 0.90f),
            diag(1f, 1f, 1f), diag(1f, 1f, 1f),
            floatArrayOf(1f, 0.1f, 2f, -0.7f),
            floatArrayOf(1.3f, 0.25f, 2.8f, 0f),
            0f, 0f, 0f, 0.15f, 600f, 0.45f,
            floatArrayOf(1f, 0.9f, 0.8f), floatArrayOf(0f, 0f, 0f), 25, false,
            cellCount = 650f
        ),
        ColorProcess(
            "Trójtaśmowy 1939 · pryzmat + druk barwnikowy",
            "Trójtaśmowy 1939",
            "Pryzmat dzieli światło na trzy czarno-białe taśmy (zieloną osobno, czerwoną i niebieską w bipaku). Z negatywów powstają matryce, które przenoszą barwniki C, M, Y na taśmę z czarnym obrazem kluczowym.",
            2,
            floatArrayOf(
                0.97f, 0.03f, 0.00f,
                0.02f, 0.96f, 0.02f,
                0.00f, 0.04f, 0.96f
            ),
            IMBIBITION, IMBIBITION,
            floatArrayOf(0.65f, 0.1f, 2.0f, -0.7f),
            floatArrayOf(1.6f, 0.05f, 3.2f, 0f),
            0f, 0f, 0.25f, 0.025f, 750f, 0.35f,
            floatArrayOf(1f, 0.55f, 0.35f), floatArrayOf(0.05f, 0.05f, 0.05f), 25, false
        ),
        ColorProcess(
            "Odwracalny wielowarstwowy 1938 · barwniki dodawane w wywołaniu",
            "Odwracalny 1938",
            "Trzy cienkie czarno-białe warstwy (niebieska, zielona, czerwona) bez sprzęgaczy; każdy barwnik dodawany osobno w wywołaniu. Przezrocze: wysoki kontrast, głęboka czerń, bardzo drobne ziarno.",
            3,
            floatArrayOf(
                0.93f, 0.07f, 0.00f,
                0.05f, 0.90f, 0.05f,
                0.00f, 0.06f, 0.94f
            ),
            REVERSAL_DYES, REVERSAL_DYES,
            floatArrayOf(1f, 0.1f, 2f, -0.7f),
            floatArrayOf(1.8f, 0.12f, 3.6f, 0f),
            0f, 0f, 0f, 0.02f, 900f, 0.25f,
            floatArrayOf(1f, 0.6f, 0.45f), floatArrayOf(0.10f, 0.05f, 0.15f), 10, false
        ),
        ColorProcess(
            "Negatyw–pozytyw 1942 · sprzęgacze w emulsji, bez maski",
            "Negatyw bez maski 1942",
            "Pierwsze negatywy ze sprzęgaczami w warstwach: barwniki mają niechciane pochłanianie i nic go nie koryguje – kolory brudniejsze, przygaszone. Kopiowane na taśmę pozytywową.",
            4,
            floatArrayOf(
                0.85f, 0.15f, 0.00f,
                0.10f, 0.80f, 0.10f,
                0.02f, 0.15f, 0.83f
            ),
            EARLY_NEG, CHROMO_PRINT,
            floatArrayOf(0.65f, 0.15f, 2.0f, -0.8f),
            floatArrayOf(2.4f, 0.06f, 3.0f, 0f),
            0f, 0f, 0f, 0.08f, 460f, 0.40f,
            floatArrayOf(1f, 0.5f, 0.3f), floatArrayOf(0.6f, 0.1f, 0.4f), 16, false
        ),
        ColorProcess(
            "Negatyw z pomarańczową maską 1955 · do żarówki",
            "Negatyw z maską 1955",
            "Barwne sprzęgacze (cyjanowy pomarańczowo-czerwony, magentowy żółty) tworzą pomarańczową maskę, która kasuje niechciane pochłanianie barwników. Czystsze kolory po kopiowaniu.",
            4,
            floatArrayOf(
                0.92f, 0.08f, 0.00f,
                0.06f, 0.88f, 0.06f,
                0.00f, 0.10f, 0.90f
            ),
            CHROMO_NEG, CHROMO_PRINT,
            floatArrayOf(0.60f, 0.15f, 2.4f, -0.8f),
            floatArrayOf(2.6f, 0.06f, 3.4f, 0f),
            1f, 0f, 0f, 0.07f, 480f, 0.40f,
            floatArrayOf(1f, 0.5f, 0.3f), floatArrayOf(0.6f, 0.1f, 0.4f), 25, true
        ),

        // ------------------------------------------------------------ LATA 60.
        ColorProcess(
            "Odwracalny wielowarstwowy II 1961 · ISO 25",
            "Odwracalny II 1961",
            "Druga generacja przezrocza z barwnikami dodawanymi w wywołaniu: cieńsza emulsja – ostrzej i mniej rozproszenia, łagodniejsza gradacja bez utraty nasycenia, lepsze barwy jasne i pastelowe, prawie zero ziarna, barwniki niemal nie blakną.",
            3,
            floatArrayOf(
                0.93f, 0.07f, 0.00f,
                0.05f, 0.90f, 0.05f,
                0.00f, 0.06f, 0.94f
            ),
            REVERSAL_DYES_II, REVERSAL_DYES_II,
            floatArrayOf(1f, 0.1f, 2f, -0.7f),
            floatArrayOf(1.55f, 0.12f, 3.5f, 0f),
            0f, 0f, 0f, 0.015f, 1000f, 0.22f,
            floatArrayOf(1f, 0.6f, 0.45f), floatArrayOf(0.08f, 0.04f, 0.12f), 25, false
        ),
        ColorProcess(
            "Negatyw kinowy 1962 · maska · do żarówki",
            "Negatyw kinowy 1962",
            "Nowa generacja negatywu kinowego i taśmy kopiowej: lepsze odwzorowanie barw i mniejsze ziarno. Pomarańczowa maska, lekki efekt międzywarstwowy, kopiowanie na taśmę o wysokiej gammie.",
            4,
            floatArrayOf(
                0.93f, 0.07f, 0.00f,
                0.05f, 0.90f, 0.05f,
                0.00f, 0.08f, 0.92f
            ),
            CHROMO_NEG, CHROMO_PRINT,
            floatArrayOf(0.60f, 0.18f, 2.5f, -0.8f),
            floatArrayOf(2.7f, 0.06f, 3.5f, 0f),
            1f, 0.10f, 0f, 0.06f, 500f, 0.45f,
            floatArrayOf(1f, 0.5f, 0.3f), floatArrayOf(0.6f, 0.1f, 0.4f), 50, true
        ),
        ColorProcess(
            "Negatyw amatorski 1963 + odbitka na papierze",
            "Negatyw + papier 1963",
            "Rodzinne zdjęcia z lat 60.: maskowany negatyw z małego formatu (więcej ziarna) kopiowany w zakładzie na kolorowy papier. Odbitka odbiciowa ma niższą głębię czerni niż taśma do projekcji, a jej barwniki z czasem blakną w czerwień.",
            4,
            floatArrayOf(
                0.92f, 0.08f, 0.00f,
                0.06f, 0.88f, 0.06f,
                0.00f, 0.10f, 0.90f
            ),
            CHROMO_NEG, PAPER_60S,
            floatArrayOf(0.62f, 0.20f, 2.4f, -0.8f),
            floatArrayOf(1.9f, 0.08f, 2.1f, 0f),
            1f, 0f, 0f, 0.08f, 420f, 0.40f,
            floatArrayOf(1f, 0.5f, 0.3f), floatArrayOf(0.5f, 0.3f, 0.15f), 64, false
        ),
        ColorProcess(
            "Błyskawiczny dyfuzyjny 1963 · odbitka odrywana",
            "Błyskawiczny 1963",
            "Trzy warstwy światłoczułe, każda z warstwą barwnika-wywoływacza. Po wyciągnięciu z aparatu odczynnik rozlewa się między negatyw a arkusz, a barwniki tam, gdzie nie zatrzymało ich srebro, wędrują na odbitkę. Miękko, niski kontrast, błękity wpadające w zieleń, biały margines.",
            5,
            floatArrayOf(
                0.88f, 0.12f, 0.00f,
                0.08f, 0.84f, 0.08f,
                0.02f, 0.12f, 0.86f
            ),
            DYE_DEVELOPERS, DYE_DEVELOPERS,
            floatArrayOf(1f, 0.1f, 2f, -0.7f),
            floatArrayOf(1.2f, 0.08f, 1.9f, 0f),
            0f, 0f, 0f, 0.01f, 600f, 0.30f,
            floatArrayOf(1f, 0.8f, 0.7f), floatArrayOf(0.05f, 0.4f, 0.5f), 75, false
        ),
        ColorProcess(
            "Odwracalny ze sprzęgaczami 1966 · ISO 64",
            "Odwracalny E-4 1966",
            "Przezrocze ze sprzęgaczami w emulsji, wywoływane szybciej i w wyższej temperaturze. Barwniki mniej czyste niż w przezroczu z barwnikami dodawanymi w wywołaniu, chłodny, niebieskawy odcień w cieniu i pod pochmurnym niebem, wyraźniejsze ziarno i skłonność do blaknięcia w czerwień.",
            3,
            floatArrayOf(
                0.92f, 0.08f, 0.00f,
                0.05f, 0.90f, 0.05f,
                0.00f, 0.06f, 1.02f
            ),
            CHROMO_PRINT, CHROMO_PRINT,
            floatArrayOf(1f, 0.1f, 2f, -0.7f),
            floatArrayOf(1.6f, 0.15f, 3.2f, 0f),
            0f, 0f, 0f, 0.045f, 600f, 0.30f,
            floatArrayOf(1f, 0.55f, 0.4f), floatArrayOf(0.7f, 0.1f, 0.35f), 64, false
        ),
        ColorProcess(
            "Negatyw z maską i DIR 1974 · 100T",
            "Negatyw z DIR 1974",
            "Maska plus sprzęgacze DIR: warstwa, która się wywołuje, hamuje sąsiednie – kolory nasycone, ostre krawędzie. Do żarówki, kopiowany na taśmę o wysokiej gammie.",
            4,
            floatArrayOf(
                0.95f, 0.05f, 0.00f,
                0.04f, 0.92f, 0.04f,
                0.00f, 0.07f, 0.93f
            ),
            CHROMO_NEG, CHROMO_PRINT,
            floatArrayOf(0.62f, 0.20f, 2.6f, -0.8f),
            floatArrayOf(2.8f, 0.06f, 3.6f, 0f),
            1f, 0.35f, 0f, 0.08f, 460f, 0.55f,
            floatArrayOf(1f, 0.35f, 0.2f), floatArrayOf(0.6f, 0.1f, 0.4f), 100, true
        )
    )
}
