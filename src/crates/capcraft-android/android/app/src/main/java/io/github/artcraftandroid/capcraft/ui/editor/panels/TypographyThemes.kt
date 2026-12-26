package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Extra timeline keys storing the active typography theme config and backdrop clip id. */
const val TYPO_THEME_EXTRA = "capcraftTypographyTheme"
const val TYPO_BG_CLIP_EXTRA = "capcraftTypographyBgClip"

/** Native effect package IDs used by text styles in CapCraft. */
private const val PKG_WORDS = "capcraft.word-reveal"
private const val PKG_CURVE = "capcraft.text-curve"
private const val PKG_OUTLINE = "capcraft.text-outline"
private const val PKG_GLOW = "capcraft.text-glow"
private const val PKG_SHADOW = "capcraft.text-shadow"
private val TYPO_STYLE_ORDER = listOf(PKG_WORDS, PKG_CURVE, PKG_OUTLINE, PKG_GLOW, PKG_SHADOW)

/** One bundled Devanagari Google Font from assets/typography_fonts/. */
data class TypographyFont(
    val family: String,
    val assetFile: String,
    val defaultWeight: Int,
)

val TYPOGRAPHY_FONTS = listOf(
    TypographyFont("Poppins", "Poppins-Bold.ttf", 700),
    TypographyFont("Rozha One", "RozhaOne-Regular.ttf", 400),
    TypographyFont("Kalam", "Kalam-Bold.ttf", 700),
    TypographyFont("Baloo 2", "Baloo2-ExtraBold.ttf", 800),
    TypographyFont("Teko", "Teko-Bold.ttf", 700),
    TypographyFont("Yatra One", "YatraOne-Regular.ttf", 400),
)

val TYPOGRAPHY_ANIMATIONS = listOf(
    "typing", "heartbeat", "pop", "handwrite", "neon",
    "fade", "up", "slide", "zoom", "flip", "drop", "spin", "blur", "write",
    "bounce", "wave", "swing", "sweep",
)
val TYPOGRAPHY_HIGHLIGHTS = listOf(
    "" to "None",
    "box" to "Box",
    "glow" to "Glow",
    "grad" to "Gradient",
    "sticker" to "Sticker",
    "underline" to "Underline",
)
val TYPOGRAPHY_DECORS = listOf("", "❤", "🌸", "✦", "🌼", "·", "💔", "🪷", "🌺", "🎉", "🪔", "🌙", "🎊", "✨", "🔥", "💫")

/** A single kinetic typography theme mirroring all 10 attached Style Store & Editor screenshots. */
data class TypographyTheme(
    val name: String,
    val category: String,
    val description: String,
    val bg1: String,
    val bg2: String,
    val textColor: String,
    val accentColor: String,
    val fontFamily: String,
    val fontWeight: Int = 700,
    val italic: Boolean = false,
    val animation: String = "fade",
    val highlight: String = "", // "", "box", "glow", "grad", "sticker", "underline"
    val artStyle: String = "none",
    val decor: String = "",
    val strokeColor: String = "",
    val align: String = "center",
    val line1: String,
    val bigWord: String,
    val line3: String = "",
)

/** 46 visually diverse themes featuring unique fonts, italic/bold styles, procedural artwork, and animations. */
val TYPOGRAPHY_THEMES: List<TypographyTheme> = listOf(
    // Motivation & Bold
    TypographyTheme("Aag", "Motivation", "Fire letters · embers rising", "#3a1404", "#0d0401", "#ffe9d6", "#ff7a1a", "Anton", 400, false, "zoom", "grad", "embers", "", "", "center", "", "ANDAR", "KI AAG JAGAO"),
    TypographyTheme("Jeet", "Motivation", "Black and red box · bars · hard cuts", "#141414", "#080808", "#ffffff", "#e11d2a", "Bebas Neue", 400, false, "slide", "box", "none", "", "", "center", "", "HAAR", "MAT MAAN"),
    TypographyTheme("Josh", "Motivation", "Bright teal · sticker letters · energetic", "#00b4b6", "#008f91", "#ffffff", "#ffe033", "Archivo Black", 400, false, "bounce", "sticker", "none", "", "#111111", "center", "", "Rukna", "nahi hai"),
    TypographyTheme("Gehra", "Motivation", "Deep gradient · night blue to purple", "#312e81", "#1e1b4b", "#e0e7ff", "#60a5fa", "Inter", 800, false, "up", "", "none", "", "", "center", "", "Sapne", "bade hain"),
    TypographyTheme("Aasmaan", "Motivation", "Light sky gradient · calm", "#eef6ff", "#c7e0ff", "#1e293b", "#1d4ed8", "DM Serif Display", 400, true, "wave", "", "none", "", "", "center", "", "Naya", "din"),
    TypographyTheme("Halka Rang", "Simple", "Soft pastel · dark words", "#ffe9dc", "#ffd6c2", "#2b2118", "#e85d04", "Montserrat", 900, false, "fade", "", "none", "", "", "center", "", "Aaj", "ka din"),
    TypographyTheme("Ek Rang", "Simple", "One bold colour · white words", "#2563eb", "#1d4ed8", "#ffffff", "#fde047", "Space Grotesk", 700, false, "pop", "", "none", "", "", "center", "Ek", "baat", "suno"),
    TypographyTheme("Saada", "Simple", "Minimal ivory · crisp typography", "#ffffff", "#f1f5f9", "#111827", "#dc2626", "Poppins", 700, false, "fade", "", "none", "", "", "center", "बस", "इतना", "ही"),

    // Love & Romantic
    TypographyTheme("Mohabbat", "Love", "Old film · sepia · grain and black bars", "#4b3523", "#1c130b", "#f3e3c6", "#c69c53", "DM Serif Display", 400, true, "fade", "", "bars", "", "", "center", "", "Mohabbat", "HO GAYI"),
    TypographyTheme("Gulab Baarish", "Love", "Wine red · falling petals · romantic", "#590a21", "#1f020a", "#ffe4ec", "#fb7185", "Lobster", 400, false, "drop", "glow", "petals", "", "", "center", "", "Tumhare", "liye gulab"),
    TypographyTheme("Gulab Daali", "Love", "Rose branch on top · soft and romantic", "#fff5f7", "#fde2e8", "#4c1d2e", "#be123c", "DM Serif Display", 400, true, "up", "", "vine_rose", "", "", "center", "", "Tum", "Ho To"),
    TypographyTheme("Ishq Sitara", "Love", "Neon glow on black · words fly in", "#120c1f", "#05030a", "#ffffff", "#f472b6", "Archivo Black", 400, false, "zoom", "glow", "stars", "", "", "center", "Tum mere", "sitare", "ho"),
    TypographyTheme("Dil hi Dil", "Love", "Bubble pink · hearts round the key word", "#ffa3c2", "#ff7aa8", "#ffffff", "#881337", "Londrina Solid", 900, false, "pop", "", "none", "❤", "", "center", "", "Dil", "tumhara hai"),
    TypographyTheme("Dil Se", "Love", "Love letter · centered · marker", "#faf5ef", "#f0e7db", "#1f2937", "#9d174d", "DM Serif Display", 400, true, "write", "box", "none", "", "", "center", "", "Dil", "se tumhara"),
    TypographyTheme("Kalam aur Raat", "Love", "Pen at night · words written by hand", "#1e1e26", "#0b0b0f", "#f8fafc", "#d4af37", "DM Serif Display", 400, true, "write", "", "none", "", "", "center", "Kuch", "baatein", "ankahi"),
    TypographyTheme("Kandeel", "Love", "Plain night blue · handwritten · light", "#0f172a", "#020617", "#f8fafc", "#fbbf24", "Pacifico", 400, false, "wave", "glow", "stars", "", "", "center", "Har raat", "tumhari", ""),
    TypographyTheme("Lavender", "Love", "Lavender bunch in corners · soft & dreamy", "#f5f3ff", "#e9e3ff", "#3b0764", "#7c3aed", "DM Serif Display", 400, true, "blur", "", "corner_lavender", "", "", "center", "", "Khwaab", ""),
    TypographyTheme("Madhumalti", "Love", "Hanging pink & white clusters · old home", "#fff0f6", "#fde2ef", "#4a1942", "#c026d3", "DM Serif Display", 400, true, "swing", "", "vine_pink", "", "", "center", "", "Purana", "Aangan"),
    TypographyTheme("Gulmohar", "Love", "Gulmohar branch · fiery warm blossoms", "#fff2ea", "#fde1d1", "#431407", "#dc2626", "DM Serif Display", 400, true, "up", "", "vine_rose", "", "", "center", "Pehla", "Pyaar", ""),

    // Shaadi & Royal
    TypographyTheme("Mogra", "Shaadi", "Jasmine strings on top · royal and fresh", "#5c1125", "#350612", "#fef3c7", "#f5c451", "DM Serif Display", 400, true, "sweep", "grad", "garland_jasmine", "", "", "center", "", "Shubh", "Vivah"),
    TypographyTheme("Genda Toran", "Shaadi", "Marigold toran on top · festive serif", "#6f111c", "#3f060c", "#fff7e6", "#facc15", "DM Serif Display", 400, true, "drop", "grad", "toran_marigold", "", "", "center", "Shubh", "Aagman", ""),
    TypographyTheme("Baraat", "Shaadi", "Royal purple · gold rays · confetti", "#3b1363", "#150529", "#f8fafc", "#facc15", "Anton", 400, false, "pop", "grad", "rays", "", "", "center", "", "AAJ", "HAI BARAAT"),
    TypographyTheme("Amaltas", "Shaadi", "Golden chains hanging on top · bright", "#edf7ff", "#cbe7ff", "#1e3a5f", "#eab308", "DM Serif Display", 400, true, "swing", "", "garland_gold", "", "", "center", "", "Chamko", ""),
    TypographyTheme("Haldi", "Shaadi", "Vibrant turmeric gold · festive joy", "#ffd54a", "#f59e0b", "#5b2a00", "#b3360b", "Yatra One", 400, false, "spin", "", "toran_marigold", "", "", "center", "रस्म", "हल्दी", "की"),

    // Sad & Poetic
    TypographyTheme("Baarish ki Yaad", "Sad", "Rainy window · handwritten memory", "#1b3447", "#091520", "#e0f2fe", "#7dd3fc", "Shadows Into Light Two", 400, false, "drop", "glow", "rain", "", "", "center", "", "Baarish", "mein teri yaad"),
    TypographyTheme("Dandelion", "Sad", "Dandelion clocks · seeds flying away", "#415061", "#222b36", "#f1f5f9", "#cbd5e1", "DM Serif Display", 400, true, "blur", "", "corner_dandelion", "", "", "center", "Udd", "Gaye", ""),
    TypographyTheme("Champa", "Sad", "Frangipani in corners · calm and still", "#1b4332", "#0c2219", "#fefce8", "#fde047", "DM Serif Display", 400, true, "fade", "", "corner_frangipani", "", "", "center", "", "Sukoon", ""),
    TypographyTheme("Toota Dil", "Sad", "Dark contrast · sharp emotional impact", "#171717", "#050505", "#e5e7eb", "#e11d48", "Teko", 700, false, "zoom", "", "none", "💔", "", "center", "फिर से", "टूट", "गया"),
    TypographyTheme("Tanha", "Sad", "Muted slate · quiet handwritten lines", "#27313f", "#0c1016", "#cbd5e1", "#93c5fd", "Kalam", 700, false, "write", "", "rain", "", "", "center", "बहुत", "तन्हा", "हूँ मैं"),

    // Bhakti & Calm
    TypographyTheme("Kamal", "Bhakti", "Lotus and lily pads in corners · pure", "#1d5b5e", "#0e3133", "#fdf2f8", "#f9a8d4", "DM Serif Display", 400, true, "fade", "", "corner_lotus", "", "", "center", "Om Namah", "Shivaya", ""),
    TypographyTheme("Gudhal", "Bhakti", "Red hibiscus in corners · Devi bhakti", "#fff7ed", "#ffedd5", "#7f1d1d", "#dc2626", "DM Serif Display", 400, true, "up", "", "corner_hibiscus", "", "", "center", "Jai", "Mata", "Di"),
    TypographyTheme("Aparajita", "Bhakti", "Blue butterfly-pea vine · Krishna & calm", "#fefce8", "#f5f5dc", "#1e3a8a", "#2563eb", "DM Serif Display", 400, true, "wave", "", "corner_blue", "", "", "center", "Jai Shri", "Krishna", ""),
    TypographyTheme("Ram Darbar", "Bhakti", "Saffron glow · warm sacred warmth", "#ff8a1f", "#a83a00", "#ffffff", "#fef08a", "Rozha One", 400, false, "up", "glow", "rays", "🌼", "", "center", "जय", "श्री राम", ""),
    TypographyTheme("Shivay", "Bhakti", "Sacred amber · devotional display", "#ffb347", "#b45309", "#3d1500", "#7c2d12", "Yatra One", 400, false, "blur", "", "embers", "✦", "", "center", "ॐ नमः", "शिवाय", "हर हर महादेव"),

    // Birthday & Party
    TypographyTheme("Confetti Blast", "Birthday", "Hot orange · confetti burst · loud", "#f97316", "#c2410c", "#ffffff", "#fde047", "Bangers", 400, false, "bounce", "sticker", "confetti", "", "#111111", "center", "HAPPY", "BIRTHDAY", ""),
    TypographyTheme("Bougainvillea", "Birthday", "Bright paper flowers on top · party", "#fffbeb", "#fef3c7", "#831843", "#db2777", "DM Serif Display", 400, true, "swing", "", "vine_pink", "", "", "center", "Happy", "Birthday", ""),
    TypographyTheme("Cake Candy", "Birthday", "Frosting pink · key word in a box", "#fdf2f8", "#fce7f3", "#1e1b4b", "#ec4899", "Baloo 2", 800, false, "pop", "box", "confetti", "", "", "center", "", "Aaj", "tumhara din hai"),
    TypographyTheme("Neon Party", "Birthday", "Cyber purple · bright neon glow", "#1e093d", "#070212", "#a5f3fc", "#f472b6", "Black Ops One", 400, false, "flip", "glow", "stars", "✦", "", "center", "HAPPY", "BIRTHDAY", "DOST"),

    // Festival
    TypographyTheme("Naya Saal", "Festival", "Big gold type · light sweeps across", "#172038", "#070a14", "#f8fafc", "#facc15", "Staatliches", 400, false, "sweep", "grad", "rays", "", "", "center", "HAPPY", "NEW", "YEAR"),
    TypographyTheme("Gulaal", "Festival", "White with colour powder · playful", "#ffffff", "#fdf2f8", "#1e1b4b", "#e11d8a", "Archivo Black", 400, false, "pop", "", "bokeh", "", "", "center", "", "Bura", "na mano Holi hai"),
    TypographyTheme("Holi Rang", "Festival", "Bright colours · sticker outline", "#ffffff", "#fff0f6", "#3a1a5c", "#ec4899", "Baloo 2", 800, false, "bounce", "sticker", "bokeh", "", "#111111", "center", "बुरा ना मानो", "होली", "है"),
    TypographyTheme("Chand Raat", "Festival", "Moon and stars · night blue", "#142e47", "#07131e", "#e2e8f0", "#fde68a", "DM Serif Display", 400, true, "fade", "glow", "moon", "", "", "center", "Chand", "Mubarak", ""),
    TypographyTheme("Eid ka Chand", "Festival", "Ivory and teal · elegant serif", "#fcfdf9", "#eff4ee", "#0f766e", "#0f766e", "DM Serif Display", 400, true, "fade", "underline", "none", "", "", "center", "Eid", "Mubarak", ""),
    TypographyTheme("Basant", "Festival", "Blossom branch · petals falling · dreamy", "#341e4d", "#180c26", "#fce7f3", "#f9a8d4", "DM Serif Display", 400, true, "drop", "", "vine_pink", "", "", "center", "", "Basant", "Aaya"),
    TypographyTheme("Daisy", "Festival", "White daisies in corners · fresh & airy", "#ecfdf5", "#d1fae5", "#166534", "#15803d", "DM Serif Display", 400, true, "up", "", "corner_daisy", "", "", "center", "", "Aaj", "Ka Din"),
    TypographyTheme("Hari Bel", "Festival", "Thin leafy vine on top · light and clean", "#f0fdf4", "#dcfce7", "#14532d", "#16a34a", "Caveat Brush", 400, false, "wave", "", "vine_leaf", "", "", "center", "", "Prakriti", "ka rang"),

    // Business & Promo
    TypographyTheme("Offer Blast", "Business", "Sale yellow · red price box", "#fde047", "#eab308", "#111827", "#dc2626", "Anton", 400, false, "pop", "box", "none", "", "", "center", "AAJ", "50%", "OFF"),
    TypographyTheme("Brand Poster", "Business", "Clean white · bold blue word · poster", "#ffffff", "#f1f5f9", "#111827", "#2563eb", "Teko", 700, false, "slide", "", "none", "", "", "center", "", "आज", "से नया ऑफ़र"),
    TypographyTheme("Corporate Blue", "Business", "Clean deck · centered · key word box", "#0b2545", "#040d1a", "#ffffff", "#0ea5e9", "Inter", 800, false, "slide", "box", "none", "", "", "center", "Aapka", "bharosa", "hamari taakat"),
    TypographyTheme("Dukaan Desi", "Business", "Desi shop board · warm cream", "#f7edd7", "#e8d5b0", "#431407", "#c2410c", "Abril Fatface", 400, false, "pop", "", "none", "", "", "center", "", "Shuddh", "DESI GHEE"),
    TypographyTheme("Filmi Poster", "Business", "Old film poster · thick outline · bold", "#164e63", "#082f49", "#f8fafc", "#ef4444", "Bangers", 400, false, "zoom", "sticker", "none", "", "#000000", "center", "", "Mohabbat", "Zindabad"),
)

val TYPOGRAPHY_CATEGORIES: List<String> = listOf("All") + TYPOGRAPHY_THEMES.map { it.category }.distinct()

/** Customizable typography configuration seeded from a [TypographyTheme]. */
data class TypographyConfig(
    val themeName: String,
    val bg1: String,
    val bg2: String,
    val textColor: String,
    val accentColor: String,
    val fontFamily: String,
    val fontWeight: Int = 700,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val align: String = "center",
    val animation: String = "fade",
    val highlight: String = "", // "", "box", "glow", "grad", "sticker", "underline"
    val artStyle: String = "none",
    val decor: String = "",
    val fontSize: Float = 0.068f,
    val lineHeight: Float = 1.25f,
    val tracking: Float = 0.0f,
    val strokeWidth: Float = 0.0f,
    val strokeColor: String = "#000000",
    val shadow: Boolean = false,
    val plateColor: String = "", // custom text plate/box color (empty = none or accentColor when highlight=="box")
    val bgRadius: Float = 0.018f,
    val bgPaddingX: Float = 0.032f,
    val bgPaddingY: Float = 0.016f,
    val caseMode: Int = 0, // 0 original, 1 UPPER, 2 lower, 3 Title
    val applyThemeBg: Boolean = true,
    val fullBackdrop: Boolean = true,
    val bigWordLayout: Boolean = true,
    val wordReveal: Boolean = false,
    val wordsPerScreen: Int = 4, // 0 = full line, 3 = 3 words max, 4 = 4 words max
) {
    fun toJson(): JSONObject = JSONObject()
        .put("themeName", themeName)
        .put("bg1", bg1)
        .put("bg2", bg2)
        .put("textColor", textColor)
        .put("accentColor", accentColor)
        .put("fontFamily", fontFamily)
        .put("fontWeight", fontWeight)
        .put("italic", italic)
        .put("underline", underline)
        .put("strikethrough", strikethrough)
        .put("align", align)
        .put("animation", animation)
        .put("highlight", highlight)
        .put("artStyle", artStyle)
        .put("decor", decor)
        .put("fontSize", fontSize.toDouble())
        .put("lineHeight", lineHeight.toDouble())
        .put("tracking", tracking.toDouble())
        .put("strokeWidth", strokeWidth.toDouble())
        .put("strokeColor", strokeColor)
        .put("shadow", shadow)
        .put("plateColor", plateColor)
        .put("bgRadius", bgRadius.toDouble())
        .put("bgPaddingX", bgPaddingX.toDouble())
        .put("bgPaddingY", bgPaddingY.toDouble())
        .put("caseMode", caseMode)
        .put("applyThemeBg", applyThemeBg)
        .put("fullBackdrop", fullBackdrop)
        .put("bigWordLayout", bigWordLayout)
        .put("wordReveal", wordReveal)
        .put("wordsPerScreen", wordsPerScreen)

    companion object {
        fun fromTheme(t: TypographyTheme): TypographyConfig = TypographyConfig(
            themeName = t.name,
            bg1 = t.bg1,
            bg2 = t.bg2,
            textColor = t.textColor,
            accentColor = t.accentColor,
            fontFamily = t.fontFamily,
            fontWeight = t.fontWeight,
            italic = t.italic,
            align = "center",
            animation = t.animation,
            highlight = t.highlight,
            artStyle = t.artStyle,
            decor = t.decor,
            strokeWidth = if (t.strokeColor.isNotBlank() || t.highlight == "sticker") 0.008f else 0f,
            strokeColor = t.strokeColor.ifBlank { "#000000" },
            shadow = t.highlight.isEmpty() && isDarkHex(t.bg2),
            plateColor = if (t.highlight == "box") t.accentColor else "",
            wordReveal = false,
            wordsPerScreen = 4,
        )

        fun fromJson(json: JSONObject): TypographyConfig = TypographyConfig(
            themeName = json.optString("themeName", TYPOGRAPHY_THEMES.first().name),
            bg1 = json.optString("bg1", "#3a1404"),
            bg2 = json.optString("bg2", "#0d0401"),
            textColor = json.optString("textColor", "#ffe9d6"),
            accentColor = json.optString("accentColor", "#ff7a1a"),
            fontFamily = json.optString("fontFamily", "Anton"),
            fontWeight = json.optInt("fontWeight", 400),
            italic = json.optBoolean("italic", false),
            underline = json.optBoolean("underline", false),
            strikethrough = json.optBoolean("strikethrough", false),
            align = json.optString("align", "center"),
            animation = json.optString("animation", "fade"),
            highlight = json.optString("highlight", ""),
            artStyle = json.optString("artStyle", "none"),
            decor = json.optString("decor", ""),
            fontSize = json.optDouble("fontSize", 0.068).toFloat(),
            lineHeight = json.optDouble("lineHeight", 1.25).toFloat(),
            tracking = json.optDouble("tracking", 0.0).toFloat(),
            strokeWidth = json.optDouble("strokeWidth", 0.0).toFloat(),
            strokeColor = json.optString("strokeColor", "#000000"),
            shadow = json.optBoolean("shadow", false),
            plateColor = json.optString("plateColor", ""),
            bgRadius = json.optDouble("bgRadius", 0.018).toFloat(),
            bgPaddingX = json.optDouble("bgPaddingX", 0.032).toFloat(),
            bgPaddingY = json.optDouble("bgPaddingY", 0.016).toFloat(),
            caseMode = json.optInt("caseMode", 0),
            applyThemeBg = json.optBoolean("applyThemeBg", true),
            fullBackdrop = json.optBoolean("fullBackdrop", true),
            bigWordLayout = json.optBoolean("bigWordLayout", true),
            wordReveal = json.optBoolean("wordReveal", false),
            wordsPerScreen = json.optInt("wordsPerScreen", 4),
        )
    }
}

/** Loads the saved [TypographyConfig] from the timeline, or falls back to the first theme. */
fun savedTypographyConfig(vm: EditorViewModel): TypographyConfig =
    runCatching {
        vm.session?.extra(TYPO_THEME_EXTRA)?.takeIf { it.isNotBlank() }?.let { TypographyConfig.fromJson(JSONObject(it)) }
    }.getOrNull() ?: TypographyConfig.fromTheme(TYPOGRAPHY_THEMES.first())

/** True when [hex] is visually dark (luminance < 0.48). */
private fun isDarkHex(hex: String): Boolean {
    val c = runCatching { AndroidColor.parseColor(hex) }.getOrDefault(AndroidColor.BLACK)
    val lum = (0.299 * AndroidColor.red(c) + 0.587 * AndroidColor.green(c) + 0.114 * AndroidColor.blue(c)) / 255.0
    return lum < 0.48
}

/** Compose FontFamily cache for bundled assets/typography_fonts/. */
private object TypographyFontCache {
    @Volatile var map: Map<String, FontFamily> = emptyMap()
}

@Composable
fun rememberTypographyFonts(context: Context): Map<String, FontFamily> {
    val loaded by produceState(TypographyFontCache.map) {
        if (TypographyFontCache.map.isNotEmpty()) return@produceState
        value = withContext(Dispatchers.IO) {
            buildMap {
                TYPOGRAPHY_FONTS.forEach { font ->
                    runCatching {
                        val tf = android.graphics.Typeface.createFromAsset(context.assets, "typography_fonts/${font.assetFile}")
                        put(font.family, FontFamily(ComposeTypeface(tf)))
                    }
                }
            }
        }.also { TypographyFontCache.map = it }
    }
    return loaded
}

/** Copies a bundled Devanagari typography font into the project and registers it with the Rust engine if needed. */
private fun ensureTypographyFontInProject(context: Context, vm: EditorViewModel, family: String): String {
    val bundled = TYPOGRAPHY_FONTS.firstOrNull { it.family.equals(family, ignoreCase = true) } ?: return family
    val session = vm.session ?: return family
    val existing = runCatching { session.projectFonts() }.getOrNull().orEmpty()
    if (existing.any { it.family.equals(bundled.family, ignoreCase = true) }) {
        return existing.first { it.family.equals(bundled.family, ignoreCase = true) }.family
    }
    return runCatching {
        val dir = File(vm.path, "media/typography_fonts").apply { mkdirs() }
        val target = File(dir, bundled.assetFile)
        if (!target.exists() || target.length() == 0L) {
            context.assets.open("typography_fonts/${bundled.assetFile}").use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            }
        }
        val faces = session.addFont(target.absolutePath)
        faces.firstOrNull()?.family ?: bundled.family
    }.getOrDefault(family)
}

/**
 * Splits [raw] into balanced chunks of at most [maxWords] words (typically 3–4 words per screen).
 * Keeps explicit newlines as separate groups, and balances remainders (e.g., 6 words with max 4 -> 3 + 3, not 4 + 2).
 */
fun splitIntoWordChunks(raw: String, maxWords: Int = 4): List<String> {
    val lines = raw.replace("\r", "").lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (maxWords <= 0) return lines
    val max = maxWords.coerceIn(1, 12)
    val result = mutableListOf<String>()
    for (line in lines) {
        val words = line.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) continue
        if (words.size <= max) {
            result += words.joinToString(" ")
        } else {
            val chunks = kotlin.math.ceil(words.size.toDouble() / max).toInt()
            val base = words.size / chunks
            val extra = words.size % chunks
            var idx = 0
            for (c in 0 until chunks) {
                val take = base + if (c < extra) 1 else 0
                result += words.subList(idx, idx + take).joinToString(" ")
                idx += take
            }
        }
    }
    return result
}

/** Splits a caption into (line1, bigWord, line3) for centered kinetic typography layout. */
fun splitThreeLines(raw: String): Triple<String, String, String> {
    val existingLines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (existingLines.size >= 3) {
        return Triple(existingLines.first(), existingLines[1], existingLines.drop(2).joinToString(" "))
    }
    if (existingLines.size == 2) {
        return Triple(existingLines[0], existingLines[1], "")
    }
    val words = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> Triple("", "", "")
        1 -> Triple("", words[0], "")
        2 -> Triple(words[0], words[1], "")
        3 -> Triple(words[0], words[1], words[2])
        4 -> Triple(words[0] + " " + words[1], words[2], words[3])
        else -> {
            val mid = words.size / 2
            Triple(words.take(mid).joinToString(" "), words[mid], words.drop(mid + 1).joinToString(" "))
        }
    }
}

private fun applyCase(text: String, mode: Int): String = when (mode) {
    1 -> text.uppercase()
    2 -> text.lowercase()
    3 -> Regex("(^|\\s)(\\p{L})").replace(text.lowercase()) { it.groupValues[1] + it.groupValues[2].uppercase() }
    else -> text
}

/** Generates a crisp PNG matching the canvas aspect ratio using the shared procedural artwork renderer. */
private fun renderThemeBackdropPng(vm: EditorViewModel, config: TypographyConfig, width: Int = 1080, height: Int = 1920): File {
    val dir = File(vm.path, "media/typography_bg").apply { mkdirs() }
    val key = "${config.bg1}_${config.bg2}_${config.accentColor}_${config.artStyle}_${config.decor.hashCode()}_${width}x${height}"
        .replace(Regex("[^a-zA-Z0-9_-]"), "")
    val out = File(dir, "bg_$key.png")
    if (out.exists() && out.length() > 0L) return out

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawTypographyArtwork(
        canvas = canvas,
        w = width.toFloat(),
        h = height.toFloat(),
        bg1Hex = config.bg1,
        bg2Hex = config.bg2,
        accentHex = config.accentColor,
        artStyle = config.artStyle,
        decor = config.decor,
        phase = 0f,
    )
    FileOutputStream(out).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
    }
    bmp.recycle()
    return out
}

/** Packed RGB+A number expected by CapCraft native effect packages. */
private fun packColorForEffect(hex: String): Double =
    runCatching { ((AndroidColor.parseColor(hex).toLong() and 0xFFFFFF) shl 8 or 0xFF).toDouble() }.getOrDefault(0xFFFFFFFF.toDouble())

/** Animation keyframes for a single caption clip matching all 18 typography animations. Opacity is immediately high so text syncs cleanly with audio. */
private fun typographyAnimKeys(anim: String, baseScale: Double = 1.0, baseX: Double = 0.0, baseY: Double = 0.0, baseRot: Double = 0.0, baseOp: Double = 1.0): List<Triple<String, Double, Double>> =
    when (anim) {
        "fade" -> listOf(Triple("opacity", 0.0, baseOp * 0.72), Triple("opacity", 0.12, baseOp))
        "up" -> listOf(
            Triple("offsetY", 0.0, baseY + 0.10), Triple("offsetY", 0.28, baseY),
            Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.08, baseOp),
        )
        "pop" -> listOf(
            Triple("scale", 0.0, baseScale * 0.78), Triple("scale", 0.18, baseScale * 1.14), Triple("scale", 0.34, baseScale),
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.10, baseOp),
        )
        "bounce" -> listOf(
            Triple("scale", 0.0, baseScale * 0.75), Triple("scale", 0.20, baseScale * 1.18),
            Triple("scale", 0.34, baseScale * 0.92), Triple("scale", 0.48, baseScale * 1.05), Triple("scale", 0.62, baseScale),
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.10, baseOp),
        )
        "slide" -> listOf(
            Triple("offsetX", 0.0, baseX - 0.32), Triple("offsetX", 0.28, baseX),
            Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.08, baseOp),
        )
        "sweep" -> listOf(
            Triple("offsetX", 0.0, baseX - 0.24), Triple("offsetX", 0.30, baseX),
            Triple("scale", 0.0, baseScale * 0.90), Triple("scale", 0.30, baseScale),
            Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.08, baseOp),
        )
        "zoom" -> listOf(
            Triple("scale", 0.0, baseScale * 1.38), Triple("scale", 0.28, baseScale),
            Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.08, baseOp),
        )
        "flip" -> listOf(
            Triple("scale", 0.0, baseScale * 0.70), Triple("scale", 0.22, baseScale * 1.08), Triple("scale", 0.38, baseScale),
            Triple("rotation", 0.0, baseRot - 8.0), Triple("rotation", 0.32, baseRot),
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.08, baseOp),
        )
        "drop" -> listOf(
            Triple("offsetY", 0.0, baseY - 0.35), Triple("offsetY", 0.24, baseY + 0.04), Triple("offsetY", 0.38, baseY),
            Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.08, baseOp),
        )
        "spin" -> listOf(
            Triple("rotation", 0.0, baseRot - 90.0), Triple("rotation", 0.34, baseRot),
            Triple("scale", 0.0, baseScale * 0.68), Triple("scale", 0.34, baseScale),
            Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.08, baseOp),
        )
        "swing" -> listOf(
            Triple("rotation", 0.0, baseRot - 10.0), Triple("rotation", 0.24, baseRot + 7.0),
            Triple("rotation", 0.42, baseRot - 3.0), Triple("rotation", 0.60, baseRot),
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.08, baseOp),
        )
        "wave" -> listOf(
            Triple("offsetY", 0.0, baseY + 0.06), Triple("offsetY", 0.24, baseY - 0.03),
            Triple("offsetY", 0.46, baseY + 0.015), Triple("offsetY", 0.64, baseY),
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.08, baseOp),
        )
        "blur" -> listOf(
            Triple("scale", 0.0, baseScale * 1.16), Triple("scale", 0.32, baseScale),
            Triple("opacity", 0.0, baseOp * 0.78), Triple("opacity", 0.12, baseOp),
        )
        "write", "typing", "handwrite" -> listOf(
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.08, baseOp),
        )
        "heartbeat" -> listOf(
            Triple("scale", 0.0, baseScale * 0.94),
            Triple("scale", 0.16, baseScale * 1.15),
            Triple("scale", 0.32, baseScale * 0.97),
            Triple("scale", 0.48, baseScale * 1.12),
            Triple("scale", 0.68, baseScale),
            Triple("opacity", 0.0, baseOp), Triple("opacity", 0.08, baseOp),
        )
        "neon" -> listOf(
            Triple("opacity", 0.0, baseOp * 0.80),
            Triple("opacity", 0.10, baseOp),
            Triple("opacity", 0.18, baseOp * 0.55),
            Triple("opacity", 0.28, baseOp),
            Triple("opacity", 0.36, baseOp * 0.75),
            Triple("opacity", 0.46, baseOp),
        )
        else -> listOf(Triple("opacity", 0.0, baseOp * 0.85), Triple("opacity", 0.10, baseOp))
    }

/** All caption clip IDs on the timeline (or empty if none yet). */
fun timelineCaptionIds(vm: EditorViewModel): List<String> =
    runCatching { vm.session?.extra("capcraftCaptions")?.takeIf { it.isNotBlank() }?.let(::JSONArray) }.getOrNull()
        ?.let { ids -> (0 until ids.length()).map { ids.optString(it) } }
        ?.filter { vm.clipJson(it) != null }
        .orEmpty()

/** Removes ALL typography background (both canvas background & overlay backdrop clip). */
suspend fun removeTypographyBackground(vm: EditorViewModel): Result<String> = withContext(Threads.commands) {
    runCatching {
        val session = vm.session ?: error("No open project")
        val oldBgId = runCatching { session.extra(TYPO_BG_CLIP_EXTRA) }.getOrNull()?.takeIf { it.isNotBlank() }
        if (!oldBgId.isNullOrEmpty() && session.view().rows.any { r -> r.clips.any { it.id == oldBgId } }) {
            runCatching { session.delete(listOf(oldBgId)) }
        }
        session.setBackground("")
        val cfg = savedTypographyConfig(vm).copy(applyThemeBg = false, fullBackdrop = false)
        val view = session.applyBatch(
            JSONArray()
                .put(JSONObject().put("op", "setTimelineExtra").put("key", TYPO_BG_CLIP_EXTRA).put("value", JSONObject.NULL))
                .put(JSONObject().put("op", "setTimelineExtra").put("key", TYPO_THEME_EXTRA).put("value", cfg.toJson()))
                .toString(),
        )
        withContext(Dispatchers.Main) { vm.applyView(view) }
        "Background removed — text now shows over main video"
    }
}

/**
 * Splits any caption clip on the timeline with more than [maxWords] words into short balanced
 * 3–4 word chunks, dividing its original [startUs, startUs + durationUs] span proportionally
 * by character length so captions remain tightly synced with spoken audio.
 */
suspend fun splitCaptionsIntoShortChunks(
    vm: EditorViewModel,
    maxWords: Int = 4,
): Result<Int> = withContext(Threads.commands) {
    runCatching {
        val session = vm.session ?: return@runCatching 0
        if (maxWords <= 0) return@runCatching 0
        val currentIds = runCatching {
            session.extra("capcraftCaptions")?.takeIf { it.isNotBlank() }?.let(::JSONArray)
        }.getOrNull()?.let { arr -> (0 until arr.length()).map { arr.optString(it) } }.orEmpty()
        if (currentIds.isEmpty()) return@runCatching 0

        val allClips = session.view().rows.flatMap { it.clips }.associateBy { it.id }
        val newCaptionIds = mutableListOf<String>()
        val toDelete = mutableListOf<String>()
        var splitCount = 0

        for (clipId in currentIds) {
            val clip = allClips[clipId] ?: continue
            val clipJson = runCatching { JSONObject(clip.json) }.getOrNull() ?: continue
            val oldText = clipJson.optJSONObject("text") ?: continue
            val rawContent = oldText.optString("content").replace("\r", " ").replace("\n", " ").trim()
            val words = rawContent.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.size <= maxWords) {
                newCaptionIds += clipId
                continue
            }

            val chunks = splitIntoWordChunks(rawContent, maxWords)
            if (chunks.size <= 1) {
                newCaptionIds += clipId
                continue
            }

            val totalChars = chunks.sumOf { it.replace(Regex("\\s+"), "").length.coerceAtLeast(1) }.toDouble()
            val totalDurUs = clip.durationUs.coerceAtLeast(chunks.size * 200_000L)
            var cursorUs = clip.startUs
            val endLimitUs = clip.startUs + totalDurUs

            val createdForThis = mutableListOf<String>()
            chunks.forEachIndexed { idx, chunk ->
                val chunkChars = chunk.replace(Regex("\\s+"), "").length.coerceAtLeast(1).toDouble()
                val chunkDurUs = if (idx == chunks.lastIndex) {
                    (endLimitUs - cursorUs).coerceAtLeast(200_000L)
                } else {
                    (totalDurUs * (chunkChars / totalChars)).toLong().coerceAtLeast(200_000L)
                }
                val chunkText = JSONObject(oldText.toString())
                    .put("content", chunk)
                    .put("runs", JSONArray())
                    .put("align", "center")
                val added = session.addText(cursorUs, chunkDurUs, chunkText.toString())
                if (added.createdId.isNotEmpty()) {
                    createdForThis += added.createdId
                }
                cursorUs += chunkDurUs
            }

            if (createdForThis.isNotEmpty()) {
                newCaptionIds.addAll(createdForThis)
                toDelete += clipId
                splitCount++
            } else {
                newCaptionIds += clipId
            }
        }

        if (toDelete.isNotEmpty()) {
            runCatching { session.delete(toDelete) }
            val idsJson = JSONArray()
            newCaptionIds.forEach(idsJson::put)
            val updated = session.applyBatch(
                JSONArray()
                    .put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", idsJson))
                    .toString(),
            )
            withContext(Dispatchers.Main) { vm.applyView(updated) }
        }
        splitCount
    }
}

/**
 * Generates a full multi-clip kinetic typography video from a multi-line [script],
 * chunked into [wordsPerScreen] (default 3–4 words per screen), centered, and showing all words simultaneously.
 */
suspend fun createTypographyVideoFromScript(
    context: Context,
    vm: EditorViewModel,
    script: String,
    secondsPerLine: Float,
    config: TypographyConfig,
    vertical: Boolean,
    replaceExisting: Boolean,
    wordsPerScreen: Int = config.wordsPerScreen,
): Result<String> = withContext(Threads.commands) {
    runCatching {
        val lines = splitIntoWordChunks(script, wordsPerScreen)
        require(lines.isNotEmpty()) { "Enter at least one line of text" }
        val session = vm.session ?: error("No open project")
        val resolvedFamily = ensureTypographyFontInProject(context, vm, config.fontFamily)

        // Set chosen aspect ratio (9:16 Reels/Shorts or 16:9 YouTube)
        if (vertical) session.setCanvas(1080u, 1920u) else session.setCanvas(1920u, 1080u)

        val oldIds = timelineCaptionIds(vm)
        val keptIds = if (replaceExisting && oldIds.isNotEmpty()) {
            runCatching { session.delete(oldIds) }
            emptyList()
        } else {
            oldIds
        }

        val durUs = (secondsPerLine.coerceIn(1.0f, 10.0f) * 1_000_000f).toLong()
        var cursorUs = if (!replaceExisting && keptIds.isNotEmpty()) {
            session.view().rows.flatMap { it.clips }.filter { it.id in keptIds }.maxOfOrNull { it.startUs + it.durationUs } ?: 0L
        } else {
            0L
        }

        val createdIds = mutableListOf<String>()
        lines.forEach { line ->
            val style = JSONObject()
                .put("content", line)
                .put("fontFamily", resolvedFamily)
                .put("fontSize", config.fontSize.toDouble())
                .put("fontWeight", config.fontWeight)
                .put("color", config.textColor)
                .put("align", "center")
            val v = session.addText(cursorUs, durUs, style.toString())
            if (v.createdId.isNotEmpty()) {
                createdIds += v.createdId
            }
            cursorUs += durUs
        }

        val allIds = keptIds + createdIds
        val idsJson = JSONArray()
        allIds.forEach(idsJson::put)
        val updated = session.applyBatch(
            JSONArray()
                .put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", idsJson))
                .toString(),
        )
        withContext(Dispatchers.Main) { vm.applyView(updated) }

        applyTypographyTheme(
            context,
            vm,
            config.copy(
                fontFamily = resolvedFamily,
                align = "center",
                wordReveal = false,
                wordsPerScreen = wordsPerScreen,
            ),
            createSampleIfEmpty = false,
        ).getOrThrow()
        "Created ${createdIds.size}-screen typography video (${config.themeName})"
    }
}

/** Applies a single word's style override (or clears it when [clear] is true) using native TextRun Unicode indices. */
fun applyWordStyleRun(
    vm: EditorViewModel,
    clipId: String,
    wordIndex: Int,
    colorHex: String? = null,
    fontScale: Double? = null,
    fontWeight: Int? = null,
    italic: Boolean? = null,
    underline: Boolean? = null,
    strikethrough: Boolean? = null,
    strokeColor: String? = null,
    clear: Boolean = false,
) {
    val clipJson = vm.clipJson(clipId) ?: return
    val text = clipJson.optJSONObject("text") ?: return
    val content = text.optString("content")
    val matches = Regex("\\S+").findAll(content).toList()
    val token = matches.getOrNull(wordIndex) ?: return
    val startCp = content.codePointCount(0, token.range.first)
    val endCp = content.codePointCount(0, token.range.last + 1)

    val oldRuns = text.optJSONArray("runs") ?: JSONArray()
    val nextRuns = JSONArray()
    var existing: JSONObject? = null
    for (i in 0 until oldRuns.length()) {
        val r = oldRuns.optJSONObject(i) ?: continue
        val rs = r.optInt("start", -1)
        val re = r.optInt("end", -1)
        if (rs < endCp && re > startCp) {
            if (rs == startCp && re == endCp) existing = r
        } else {
            nextRuns.put(r)
        }
    }
    if (!clear) {
        val run = existing?.let { JSONObject(it.toString()) } ?: JSONObject().put("start", startCp).put("end", endCp)
        run.put("start", startCp).put("end", endCp)
        colorHex?.let { run.put("color", it) }
        fontScale?.let { run.put("fontScale", it.coerceIn(0.4, 3.0)) }
        fontWeight?.let { run.put("fontWeight", it.coerceIn(100, 900)) }
        italic?.let { run.put("italic", it) }
        underline?.let { run.put("underline", it) }
        strikethrough?.let { run.put("strikethrough", it) }
        strokeColor?.let { run.put("strokeColor", it) }
        nextRuns.put(run)
    }

    // Sort runs by start index as required by concat-project
    val sorted = (0 until nextRuns.length()).map { nextRuns.getJSONObject(it) }.sortedBy { it.optInt("start") }
    val outRuns = JSONArray()
    sorted.forEach(outRuns::put)
    val nextText = JSONObject(text.toString()).put("runs", outRuns)
    vm.patch(clipId, JSONObject().put("text", nextText), gesture = "word-style")
}

/** Replaces a single word's characters inside a caption while keeping surrounding words intact. */
fun replaceWordInCaption(vm: EditorViewModel, clipId: String, wordIndex: Int, replacement: String) {
    val clipJson = vm.clipJson(clipId) ?: return
    val text = clipJson.optJSONObject("text") ?: return
    val content = text.optString("content")
    val matches = Regex("\\S+").findAll(content).toList()
    val token = matches.getOrNull(wordIndex) ?: return
    val updated = content.substring(0, token.range.first) + replacement + content.substring(token.range.last + 1)
    val nextText = JSONObject(text.toString()).put("content", updated)
    vm.patch(clipId, JSONObject().put("text", nextText), gesture = "word-edit")
}

/** Sets project canvas to 9:16 (1080×1920), 1:1 (1080×1080), or 16:9 (1920×1080). */
suspend fun setCanvasPreset(vm: EditorViewModel, width: Int, height: Int): Unit = withContext(Threads.commands) {
    val s = vm.session ?: return@withContext
    val next = s.setCanvas(width.toUInt(), height.toUInt())
    withContext(Dispatchers.Main) { vm.applyView(next) }
}

/** Sets project canvas to 9:16 (1080×1920) or 16:9 (1920×1080). */
suspend fun setCanvasRatio(vm: EditorViewModel, vertical: Boolean): Unit =
    setCanvasPreset(vm, if (vertical) 1080 else 1920, if (vertical) 1920 else 1080)

/** Switches the project canvas to 9:16 (1080×1920) vertical video if currently landscape. */
suspend fun ensureVerticalCanvas(vm: EditorViewModel): Unit = withContext(Threads.commands) {
    val s = vm.session ?: return@withContext
    val view = s.view()
    if (view.width >= view.height) {
        val next = s.setCanvas(1080u, 1920u)
        withContext(Dispatchers.Main) { vm.applyView(next) }
    }
}

/** Applies [config] to all captions (or [onlyClipId]), imports its font, adds optional backdrop, all on a background thread. */
suspend fun applyTypographyTheme(
    context: Context,
    vm: EditorViewModel,
    config: TypographyConfig,
    onlyClipId: String? = null,
    createSampleIfEmpty: Boolean = false,
): Result<String> = withContext(Threads.commands) {
    runCatching {
        val session = vm.session ?: error("No open project")
        val resolvedFamily = ensureTypographyFontInProject(context, vm, config.fontFamily)

        // If user asked to create a typography video with no captions yet, seed the theme's sample lines
        var ids = if (onlyClipId != null) listOf(onlyClipId) else timelineCaptionIds(vm)
        if (ids.isEmpty() && createSampleIfEmpty) {
            val theme = TYPOGRAPHY_THEMES.firstOrNull { it.name == config.themeName } ?: TYPOGRAPHY_THEMES.first()
            val sample = listOf(theme.line1, theme.bigWord, theme.line3).filter { it.isNotBlank() }.joinToString("\n")
            val view = session.addText(
                0L,
                4_000_000L,
                JSONObject()
                    .put("content", sample)
                    .put("fontFamily", resolvedFamily)
                    .put("fontSize", config.fontSize.toDouble())
                    .put("fontWeight", config.fontWeight)
                    .put("color", config.textColor)
                    .toString(),
            )
            val createdId = view.createdId
            if (createdId.isNotEmpty()) {
                val capIds = JSONArray().put(createdId)
                session.applyBatch(
                    JSONArray().put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", capIds)).toString(),
                )
                ids = listOf(createdId)
            }
        }

        // Canvas background + optional full-screen Overlay backdrop so procedural art shows over/instead of video
        if (config.applyThemeBg && onlyClipId == null) {
            val viewBefore = session.view()
            val totalUs = max(viewBefore.durationUs, 4_000_000L)
            val cw = viewBefore.width.toInt().takeIf { it > 0 } ?: 1080
            val ch = viewBefore.height.toInt().takeIf { it > 0 } ?: 1920
            val png = renderThemeBackdropPng(vm, config, width = cw.coerceAtMost(1920), height = ch.coerceAtMost(1920))
            session.setBackground(JSONObject().put("kind", "image").put("path", png.absolutePath).toString())

            val oldBgId = runCatching { session.extra(TYPO_BG_CLIP_EXTRA) }.getOrNull()?.takeIf { it.isNotBlank() }
            if (!oldBgId.isNullOrEmpty() && session.view().rows.any { r -> r.clips.any { it.id == oldBgId } }) {
                runCatching { session.delete(listOf(oldBgId)) }
            }
            if (config.fullBackdrop) {
                val media = session.import(png.absolutePath)
                val added = session.addOverlay(media.id, 0L)
                val bgClipId = added.createdId
                if (bgClipId.isNotEmpty()) {
                    val placedUs = added.rows.flatMap { it.clips }.firstOrNull { it.id == bgClipId }?.durationUs ?: 3_000_000L
                    val deltaUs = totalUs - placedUs
                    if (abs(deltaUs) > 50_000L) {
                        runCatching { session.trim(bgClipId, false, deltaUs) }
                    }
                    session.applyBatch(
                        JSONArray()
                            .put(JSONObject().put("op", "setTimelineExtra").put("key", TYPO_BG_CLIP_EXTRA).put("value", bgClipId))
                            .toString(),
                    )
                }
            } else {
                session.applyBatch(
                    JSONArray()
                        .put(JSONObject().put("op", "setTimelineExtra").put("key", TYPO_BG_CLIP_EXTRA).put("value", JSONObject.NULL))
                        .toString(),
                )
            }
        } else if (!config.applyThemeBg && onlyClipId == null) {
            val oldBgId = runCatching { session.extra(TYPO_BG_CLIP_EXTRA) }.getOrNull()?.takeIf { it.isNotBlank() }
            if (!oldBgId.isNullOrEmpty() && session.view().rows.any { r -> r.clips.any { it.id == oldBgId } }) {
                runCatching { session.delete(listOf(oldBgId)) }
            }
            session.setBackground("")
            session.applyBatch(
                JSONArray()
                    .put(JSONObject().put("op", "setTimelineExtra").put("key", TYPO_BG_CLIP_EXTRA).put("value", JSONObject.NULL))
                    .toString(),
            )
        }

        // Batch-update every target caption clip with exact typography, big-word TextRun, effects, and keyframes
        val freshClips = session.view().rows.flatMap { it.clips }.associateBy { it.id }
        val batch = JSONArray()
        ids.forEach { clipId ->
            val clipJson = vm.clipJson(clipId) ?: freshClips[clipId]?.json?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return@forEach
            val oldText = clipJson.optJSONObject("text") ?: JSONObject()
            val rawContent = oldText.optString("content").replace("\r", "")
            val cased = applyCase(rawContent, config.caseMode)
            val content: String
            val runs = JSONArray()

            if (config.bigWordLayout && cased.isNotBlank()) {
                val (l1, big, l3) = splitThreeLines(cased)
                val built = buildString {
                    if (l1.isNotEmpty()) append(l1).append('\n')
                    append(big)
                    if (l3.isNotEmpty()) append('\n').append(l3)
                }
                content = built
                if (big.isNotEmpty()) {
                    val startChar = if (l1.isNotEmpty()) l1.length + 1 else 0
                    val endChar = startChar + big.length
                    val startCp = built.codePointCount(0, startChar)
                    val endCp = built.codePointCount(0, endChar)
                    val bigScale = when {
                        big.length > 14 -> 1.15
                        big.length > 9 -> 1.30
                        else -> 1.48
                    }
                    val run = JSONObject()
                        .put("start", startCp)
                        .put("end", endCp)
                        .put("color", if (config.highlight == "box") config.bg1 else config.accentColor)
                        .put("fontWeight", 900)
                        .put("fontScale", bigScale)
                    if (config.highlight == "underline") run.put("underline", true)
                    if (config.highlight == "sticker") run.put("strokeColor", config.strokeColor)
                    runs.put(run)
                }
            } else {
                content = cased
            }

            // Clamp fontSize slightly for long lines so exported video text always fits comfortably inside the frame
            val maxLineLen = content.lines().maxOfOrNull { it.length } ?: 0
            val fitFactor = when {
                maxLineLen > 24 -> 0.70
                maxLineLen > 16 -> 0.82
                maxLineLen > 11 -> 0.92
                else -> 1.0
            }
            val fittedSize = (config.fontSize * fitFactor).coerceIn(0.032, 0.13)

            val nextText = JSONObject(oldText.toString())
                .put("content", content)
                .put("fontFamily", resolvedFamily)
                .put("fontSize", fittedSize)
                .put("maxWidth", 0.86)
                .put("fontWeight", config.fontWeight)
                .put("italic", config.italic)
                .put("underline", config.underline)
                .put("strikethrough", config.strikethrough)
                .put("align", config.align)
                .put("lineHeight", config.lineHeight.toDouble())
                .put("tracking", config.tracking.toDouble())
                .put("shadow", config.shadow)
                .put("strokeWidth", if (config.highlight == "sticker" && config.strokeWidth <= 0f) 0.009 else config.strokeWidth.toDouble())
                .put("strokeColor", config.strokeColor)
                .put("runs", runs)

            // Apply text box/plate background independently so user can remove or change text bg color!
            val plateHex = when {
                config.plateColor.isNotBlank() -> config.plateColor
                config.highlight == "box" -> config.accentColor
                else -> ""
            }
            if (plateHex.isNotBlank()) {
                nextText.put("background", plateHex)
                nextText.put("backgroundRadius", config.bgRadius.toDouble())
                nextText.put("backgroundPaddingX", config.bgPaddingX.toDouble())
                nextText.put("backgroundPaddingY", config.bgPaddingY.toDouble())
            } else {
                nextText.put("background", "")
            }

            when (config.highlight) {
                "box" -> {
                    nextText.put("color", if (config.bigWordLayout) config.textColor else config.bg1)
                    nextText.put("gradient", "")
                }
                "grad" -> {
                    nextText.put("color", "#fff2b0")
                    nextText.put("gradient", config.accentColor)
                }
                "sticker" -> {
                    nextText.put("color", config.accentColor)
                    nextText.put("gradient", "")
                }
                else -> {
                    nextText.put("color", config.textColor)
                    nextText.put("gradient", "")
                }
            }

            // Update videoEffects chain: word reveal & glow while preserving user's other effects
            val oldEffects = clipJson.optJSONArray("videoEffects") ?: JSONArray()
            val styleMap = LinkedHashMap<String, JSONObject>()
            val restEffects = JSONArray()
            for (i in 0 until oldEffects.length()) {
                val link = oldEffects.optJSONObject(i) ?: continue
                val pid = link.optString("id")
                if (pid in TYPO_STYLE_ORDER) styleMap[pid] = link else restEffects.put(link)
            }
            // Only reveal words sequentially if user explicitly turns ON Word Reveal.
            // Default is OFF so full text and all words show at the exact same time with the audio.
            if (config.wordReveal) {
                styleMap[PKG_WORDS] = JSONObject().put("id", PKG_WORDS).put(
                    "params",
                    JSONObject().put("span", 0.55).put("karaoke", 0),
                )
            } else {
                styleMap.remove(PKG_WORDS)
            }
            if (config.highlight == "glow") {
                styleMap[PKG_GLOW] = JSONObject().put("id", PKG_GLOW).put(
                    "params",
                    JSONObject()
                        .put("color", packColorForEffect(config.accentColor))
                        .put("strength", 80)
                        .put("range", 48),
                )
            } else {
                styleMap.remove(PKG_GLOW)
            }
            val nextEffects = JSONArray()
            TYPO_STYLE_ORDER.forEach { pid -> styleMap[pid]?.let(nextEffects::put) }
            for (i in 0 until restEffects.length()) nextEffects.put(restEffects.get(i))

            batch.put(
                JSONObject()
                    .put("op", "updateClip")
                    .put("clipId", clipId)
                    .put(
                        "patch",
                        JSONObject()
                            .put("text", nextText)
                            .put("videoEffects", nextEffects),
                    ),
            )

            // Apply motion keyframes matching the selected animation
            for (prop in listOf("opacity", "scale", "offsetX", "offsetY", "rotation")) {
                batch.put(JSONObject().put("op", "clearClipKeys").put("clipId", clipId).put("property", prop))
            }
            val baseScale = clipJson.optDouble("scale", 1.0)
            val baseX = clipJson.optDouble("offsetX", 0.0)
            val baseY = clipJson.optDouble("offsetY", 0.0)
            val baseRot = clipJson.optDouble("rotation", 0.0)
            val baseOp = clipJson.optDouble("opacity", 1.0)
            typographyAnimKeys(config.animation, baseScale, baseX, baseY, baseRot, baseOp).forEach { (prop, at, value) ->
                batch.put(
                    JSONObject()
                        .put("op", "setClipKey")
                        .put("clipId", clipId)
                        .put("property", prop)
                        .put("at", at.coerceIn(0.0, 1.0))
                        .put("value", value)
                        .put("ease", JSONArray(listOf(0.22, 1.0, 0.36, 1.0))),
                )
            }
        }

        // Persist active typography theme config on timeline
        batch.put(
            JSONObject()
                .put("op", "setTimelineExtra")
                .put("key", TYPO_THEME_EXTRA)
                .put("value", config.toJson()),
        )

        val finalView = session.applyBatch(batch.toString())
        withContext(Dispatchers.Main) {
            vm.applyView(finalView)
        }
        if (ids.isEmpty()) "Theme saved — generate or enter captions to apply" else "Applied ${config.themeName} to ${ids.size} caption${if (ids.size == 1) "" else "s"}"
    }
}
