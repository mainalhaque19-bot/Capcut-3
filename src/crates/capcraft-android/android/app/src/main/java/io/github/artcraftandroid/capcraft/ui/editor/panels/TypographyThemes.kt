package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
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

/** One bundled Google Font from assets/typography_fonts/. */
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

val TYPOGRAPHY_ANIMATIONS = listOf("fade", "up", "pop", "slide", "zoom", "flip", "drop", "spin", "blur", "write")
val TYPOGRAPHY_HIGHLIGHTS = listOf("" to "None", "box" to "Box", "glow" to "Glow", "grad" to "Gradient")
val TYPOGRAPHY_DECORS = listOf("", "❤", "🌸", "✦", "🌼", "·", "╷", "💔", "•", "🪷", "🌺", "🎉", "🍬", "🪔", "🟡", "🌙", "🎊")

/** A single kinetic typography theme mirroring mr-haque-style-store-73ap9v.html. */
data class TypographyTheme(
    val name: String,
    val category: String,
    val bg1: String,
    val bg2: String,
    val textColor: String,
    val accentColor: String,
    val fontIndex: Int,
    val animation: String,
    val highlight: String, // "", "box", "glow", "grad"
    val decor: String,
    val line1: String,
    val bigWord: String,
    val line3: String,
) {
    val font: TypographyFont get() = TYPOGRAPHY_FONTS[fontIndex.coerceIn(0, TYPOGRAPHY_FONTS.lastIndex)]
    val fontFamily: String get() = font.family
}

/** Exact 30 themes from the user's mr-haque-style-store HTML. */
val TYPOGRAPHY_THEMES: List<TypographyTheme> = listOf(
    TypographyTheme("Dil Dhadkan", "Love", "#ff9bb8", "#ffd0dc", "#ffffff", "#7a0c35", 3, "pop", "", "❤", "मेरा", "दिल", "तुम्हारा है"),
    TypographyTheme("Gulabi Khat", "Love", "#fff0f3", "#ffd9e2", "#5a2035", "#c2185b", 2, "write", "box", "🌸", "प्यार भरा", "पैग़ाम", "तेरे नाम"),
    TypographyTheme("Sham e Ishq", "Love", "#4a0d2a", "#1b0311", "#ffd9e8", "#ff7aa8", 1, "blur", "glow", "❤", "तुमसे ही", "इश्क़", "शुरू हुआ"),
    TypographyTheme("Chandni", "Love", "#16285a", "#050b1f", "#dfe8ff", "#ffe9a3", 5, "fade", "glow", "✦", "चाँद सा", "चेहरा", "तेरा"),
    TypographyTheme("Mehendi", "Shaadi", "#6d0f22", "#3c0510", "#fbe6c2", "#f0c25a", 1, "zoom", "grad", "🌼", "शुभ", "विवाह", "आपको बधाई"),
    TypographyTheme("Baraat Night", "Shaadi", "#3d1466", "#14042b", "#ffffff", "#ffcf4d", 4, "drop", "grad", "✦", "आज मेरे", "यार की", "शादी है"),
    TypographyTheme("Haldi", "Shaadi", "#ffd54a", "#f6a609", "#5b2a00", "#b3360b", 5, "spin", "", "🌼", "रस्म", "हल्दी", "की"),
    TypographyTheme("Saat Vachan", "Shaadi", "#fff8ec", "#f7e6c8", "#5c1a1a", "#9b111e", 1, "up", "box", "", "जन्मों का", "बंधन", "हमारा"),
    TypographyTheme("Tanha", "Sad", "#27313f", "#0c1016", "#aebccc", "#e6eef7", 2, "fade", "", "·", "बहुत", "तन्हा", "हूँ मैं"),
    TypographyTheme("Baarish", "Sad", "#1d4260", "#07151f", "#d5ecff", "#7fd0ff", 3, "drop", "glow", "╷", "बारिश में", "तेरी", "याद"),
    TypographyTheme("Toota Dil", "Sad", "#171717", "#000000", "#dddddd", "#e5383b", 4, "zoom", "", "💔", "फिर से", "टूट", "गया"),
    TypographyTheme("Khamoshi", "Sad", "#d9d4cc", "#a9a299", "#33302c", "#5a4632", 2, "write", "", "", "कुछ बातें", "अनकही", "रह गईं"),
    TypographyTheme("Josh", "Motivation", "#3b1102", "#0d0300", "#ffe9d6", "#ff7a1a", 4, "zoom", "grad", "•", "अंदर की", "आग", "जगाओ"),
    TypographyTheme("Mehnat", "Motivation", "#12404f", "#04141a", "#e8f6f8", "#ffc933", 0, "slide", "", "", "सिर्फ़", "मेहनत", "बोलती है"),
    TypographyTheme("Udaan", "Motivation", "#bfe3ff", "#f2f9ff", "#0d2b52", "#0b5ed7", 3, "up", "", "✦", "ऊँची", "उड़ान", "भरो"),
    TypographyTheme("Jeet", "Motivation", "#111111", "#222222", "#ffffff", "#c6f135", 4, "slide", "box", "", "हार के आगे", "जीत", "है"),
    TypographyTheme("Shivay", "Bhakti", "#ffb347", "#c96a12", "#3d1500", "#7a0b00", 5, "blur", "", "✦", "ॐ नमः", "शिवाय", "हर हर महादेव"),
    TypographyTheme("Krishna", "Bhakti", "#fffaf0", "#e8f0ff", "#1f2a5c", "#1d4ed8", 1, "flip", "", "🪷", "जय श्री", "कृष्णा", "राधे राधे"),
    TypographyTheme("Mata Rani", "Bhakti", "#b3121f", "#5c050c", "#ffe9c4", "#ffd166", 5, "zoom", "grad", "🌺", "जय", "माता", "दी"),
    TypographyTheme("Ram Darbar", "Bhakti", "#ff8a1f", "#a83a00", "#ffffff", "#fff1a8", 1, "up", "glow", "🌼", "जय", "श्री राम", ""),
    TypographyTheme("Janamdin", "Birthday", "#ff8a3d", "#c2410c", "#ffffff", "#fff06a", 3, "pop", "", "🎉", "जन्मदिन", "मुबारक", "हो"),
    TypographyTheme("Candy Cake", "Birthday", "#ffe3f1", "#ffc4e1", "#4b1d5e", "#e0338a", 3, "drop", "box", "🍬", "आज है", "आपका", "दिन"),
    TypographyTheme("Neon Party", "Birthday", "#1a0b36", "#05010f", "#9ffcff", "#ff4fd8", 4, "flip", "glow", "✦", "HAPPY", "BIRTHDAY", "DOST"),
    TypographyTheme("Diwali", "Festival", "#2a0a4a", "#0c0118", "#ffe6b0", "#ffb627", 1, "blur", "glow", "🪔", "शुभ", "दीपावली", ""),
    TypographyTheme("Holi Rang", "Festival", "#ffffff", "#fdf0ff", "#3a1a5c", "#e6007e", 3, "spin", "grad", "🟡", "बुरा ना मानो", "होली", "है"),
    TypographyTheme("Eid Chand", "Festival", "#0b3b3a", "#021716", "#e8fff6", "#f3d27a", 1, "fade", "glow", "🌙", "ईद", "मुबारक", ""),
    TypographyTheme("Offer Blast", "Business", "#ffe44d", "#f2c200", "#111111", "#d60000", 4, "pop", "box", "", "आज", "50% OFF", "सिर्फ़ आज"),
    TypographyTheme("Corporate", "Business", "#0b2545", "#061426", "#ffffff", "#4cc9f0", 0, "slide", "box", "", "आपका", "भरोसा", "हमारी ताक़त"),
    TypographyTheme("Grand Opening", "Business", "#faf5ff", "#eadcff", "#2e1a47", "#6a1b9a", 1, "up", "", "🎊", "भव्य", "शुभारंभ", "आप आमंत्रित हैं"),
    TypographyTheme("Saada", "Simple", "#ffffff", "#f3f3f3", "#111111", "#d62828", 0, "fade", "", "", "बस", "इतना", "ही"),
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
    val align: String = "center", // left, center, right
    val animation: String = "fade",
    val highlight: String = "", // "", "box", "glow", "grad"
    val decor: String = "",
    val fontSize: Float = 0.068f,
    val lineHeight: Float = 1.25f,
    val tracking: Float = 0.0f,
    val strokeWidth: Float = 0.0f,
    val strokeColor: String = "#000000",
    val shadow: Boolean = false,
    val bgRadius: Float = 0.018f,
    val bgPaddingX: Float = 0.032f,
    val bgPaddingY: Float = 0.016f,
    val caseMode: Int = 0, // 0 original, 1 UPPER, 2 lower, 3 Title
    val applyThemeBg: Boolean = true,
    val fullBackdrop: Boolean = true,
    val bigWordLayout: Boolean = true,
    val wordReveal: Boolean = true,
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
        .put("decor", decor)
        .put("fontSize", fontSize.toDouble())
        .put("lineHeight", lineHeight.toDouble())
        .put("tracking", tracking.toDouble())
        .put("strokeWidth", strokeWidth.toDouble())
        .put("strokeColor", strokeColor)
        .put("shadow", shadow)
        .put("bgRadius", bgRadius.toDouble())
        .put("bgPaddingX", bgPaddingX.toDouble())
        .put("bgPaddingY", bgPaddingY.toDouble())
        .put("caseMode", caseMode)
        .put("applyThemeBg", applyThemeBg)
        .put("fullBackdrop", fullBackdrop)
        .put("bigWordLayout", bigWordLayout)
        .put("wordReveal", wordReveal)

    companion object {
        fun fromTheme(t: TypographyTheme): TypographyConfig = TypographyConfig(
            themeName = t.name,
            bg1 = t.bg1,
            bg2 = t.bg2,
            textColor = t.textColor,
            accentColor = t.accentColor,
            fontFamily = t.fontFamily,
            fontWeight = t.font.defaultWeight,
            animation = t.animation,
            highlight = t.highlight,
            decor = t.decor,
            shadow = t.highlight.isEmpty() && isDarkHex(t.bg2),
            wordReveal = t.animation == "write",
        )

        fun fromJson(json: JSONObject): TypographyConfig = TypographyConfig(
            themeName = json.optString("themeName", TYPOGRAPHY_THEMES.first().name),
            bg1 = json.optString("bg1", "#ff9bb8"),
            bg2 = json.optString("bg2", "#ffd0dc"),
            textColor = json.optString("textColor", "#ffffff"),
            accentColor = json.optString("accentColor", "#7a0c35"),
            fontFamily = json.optString("fontFamily", "Poppins"),
            fontWeight = json.optInt("fontWeight", 700),
            italic = json.optBoolean("italic", false),
            underline = json.optBoolean("underline", false),
            strikethrough = json.optBoolean("strikethrough", false),
            align = json.optString("align", "center"),
            animation = json.optString("animation", "fade"),
            highlight = json.optString("highlight", ""),
            decor = json.optString("decor", ""),
            fontSize = json.optDouble("fontSize", 0.068).toFloat(),
            lineHeight = json.optDouble("lineHeight", 1.25).toFloat(),
            tracking = json.optDouble("tracking", 0.0).toFloat(),
            strokeWidth = json.optDouble("strokeWidth", 0.0).toFloat(),
            strokeColor = json.optString("strokeColor", "#000000"),
            shadow = json.optBoolean("shadow", false),
            bgRadius = json.optDouble("bgRadius", 0.018).toFloat(),
            bgPaddingX = json.optDouble("bgPaddingX", 0.032).toFloat(),
            bgPaddingY = json.optDouble("bgPaddingY", 0.016).toFloat(),
            caseMode = json.optInt("caseMode", 0),
            applyThemeBg = json.optBoolean("applyThemeBg", true),
            fullBackdrop = json.optBoolean("fullBackdrop", true),
            bigWordLayout = json.optBoolean("bigWordLayout", true),
            wordReveal = json.optBoolean("wordReveal", true),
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

/** Copies a bundled typography font into the project and registers it with the Rust engine if needed. */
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

/** Splits a caption into (line1, bigWord, line3) for kinetic typography layout. */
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

/** Generates a 1080×1920 radial-gradient PNG with optional subtle decorative particles. */
private fun renderThemeBackdropPng(vm: EditorViewModel, config: TypographyConfig, width: Int = 1080, height: Int = 1920): File {
    val dir = File(vm.path, "media/typography_bg").apply { mkdirs() }
    val key = "${config.bg1}_${config.bg2}_${config.accentColor}_${config.decor.hashCode()}_${width}x${height}"
        .replace(Regex("[^a-zA-Z0-9_-]"), "")
    val out = File(dir, "bg_$key.png")
    if (out.exists() && out.length() > 0L) return out

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val c1 = runCatching { AndroidColor.parseColor(config.bg1) }.getOrDefault(AndroidColor.DKGRAY)
    val c2 = runCatching { AndroidColor.parseColor(config.bg2) }.getOrDefault(AndroidColor.BLACK)
    val accent = runCatching { AndroidColor.parseColor(config.accentColor) }.getOrDefault(AndroidColor.WHITE)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f,
            height * 0.42f,
            max(width, height) * 0.68f,
            c1,
            c2,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    if (config.decor.isNotBlank()) {
        val decorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textAlign = Paint.Align.CENTER
            alpha = 155
        }
        val count = 16
        for (i in 0 until count) {
            val x = ((i * 37 + 13) % 92 + 4) / 100f * width
            val y = ((i * 53 + 19) % 90 + 5) / 100f * height
            val size = (0.042f + (i % 4) * 0.014f) * width
            decorPaint.textSize = size
            decorPaint.alpha = 90 + (i % 4) * 32
            canvas.save()
            canvas.rotate(((i * 41) % 50 - 25).toFloat(), x, y)
            canvas.drawText(config.decor, x, y, decorPaint)
            canvas.restore()
        }
    }

    FileOutputStream(out).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
    }
    bmp.recycle()
    return out
}

/** Packed RGB+A number expected by CapCraft native effect packages. */
private fun packColorForEffect(hex: String): Double =
    runCatching { ((AndroidColor.parseColor(hex).toLong() and 0xFFFFFF) shl 8 or 0xFF).toDouble() }.getOrDefault(0xFFFFFFFF.toDouble())

/** Animation keyframes for a single caption clip matching the 10 HTML animations. */
private fun typographyAnimKeys(anim: String, baseScale: Double = 1.0, baseX: Double = 0.0, baseY: Double = 0.0, baseRot: Double = 0.0, baseOp: Double = 1.0): List<Triple<String, Double, Double>> =
    when (anim) {
        "fade" -> listOf(Triple("opacity", 0.0, 0.0), Triple("opacity", 0.35, baseOp))
        "up" -> listOf(
            Triple("offsetY", 0.0, baseY + 0.14), Triple("offsetY", 0.42, baseY),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.28, baseOp),
        )
        "pop" -> listOf(
            Triple("scale", 0.0, baseScale * 0.2), Triple("scale", 0.28, baseScale * 1.18), Triple("scale", 0.45, baseScale),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.18, baseOp),
        )
        "slide" -> listOf(
            Triple("offsetX", 0.0, baseX - 0.8), Triple("offsetX", 0.40, baseX),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.24, baseOp),
        )
        "zoom" -> listOf(
            Triple("scale", 0.0, baseScale * 1.9), Triple("scale", 0.42, baseScale),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.24, baseOp),
        )
        "flip" -> listOf(
            Triple("scale", 0.0, baseScale * 0.1), Triple("scale", 0.3, baseScale * 1.08), Triple("scale", 0.46, baseScale),
            Triple("rotation", 0.0, baseRot - 12.0), Triple("rotation", 0.42, baseRot),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.22, baseOp),
        )
        "drop" -> listOf(
            Triple("offsetY", 0.0, baseY - 0.75), Triple("offsetY", 0.32, baseY + 0.05), Triple("offsetY", 0.46, baseY),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.20, baseOp),
        )
        "spin" -> listOf(
            Triple("rotation", 0.0, baseRot - 180.0), Triple("rotation", 0.48, baseRot),
            Triple("scale", 0.0, baseScale * 0.25), Triple("scale", 0.48, baseScale),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.24, baseOp),
        )
        "blur" -> listOf(
            Triple("scale", 0.0, baseScale * 1.24), Triple("scale", 0.45, baseScale),
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.40, baseOp),
        )
        "write" -> listOf(
            Triple("opacity", 0.0, 0.0), Triple("opacity", 0.22, baseOp),
        )
        else -> listOf(Triple("opacity", 0.0, 0.0), Triple("opacity", 0.35, baseOp))
    }

/** All caption clip IDs on the timeline (or empty if none yet). */
fun timelineCaptionIds(vm: EditorViewModel): List<String> =
    runCatching { vm.session?.extra("capcraftCaptions")?.takeIf { it.isNotBlank() }?.let(::JSONArray) }.getOrNull()
        ?.let { ids -> (0 until ids.length()).map { ids.optString(it) } }
        ?.filter { vm.clipJson(it) != null }
        .orEmpty()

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

        // If user asked to create a typography video with no captions yet, seed the theme's 3-line sample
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

        // Canvas background + optional full-screen Overlay backdrop so typography shows over/instead of video
        if (config.applyThemeBg && onlyClipId == null) {
            val viewBefore = session.view()
            val totalUs = max(viewBefore.durationUs, 4_000_000L)
            val cw = viewBefore.width.toInt().takeIf { it > 0 } ?: 1080
            val ch = viewBefore.height.toInt().takeIf { it > 0 } ?: 1920
            val png = renderThemeBackdropPng(vm, config, width = cw.coerceAtMost(1080), height = ch.coerceAtMost(1920))
            session.setBackground(JSONObject().put("kind", "image").put("path", png.absolutePath).toString())

            // Manage full-screen Overlay backdrop clip so existing videos don't hide the radial gradient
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
                    val run = JSONObject()
                        .put("start", startCp)
                        .put("end", endCp)
                        .put("color", if (config.highlight == "box") config.bg1 else config.accentColor)
                        .put("fontWeight", 900)
                        .put("fontScale", 1.55)
                    runs.put(run)
                }
            } else {
                content = cased
            }

            val nextText = JSONObject(oldText.toString())
                .put("content", content)
                .put("fontFamily", resolvedFamily)
                .put("fontSize", config.fontSize.toDouble())
                .put("fontWeight", config.fontWeight)
                .put("italic", config.italic)
                .put("underline", config.underline)
                .put("strikethrough", config.strikethrough)
                .put("align", config.align)
                .put("lineHeight", config.lineHeight.toDouble())
                .put("tracking", config.tracking.toDouble())
                .put("shadow", config.shadow)
                .put("strokeWidth", config.strokeWidth.toDouble())
                .put("strokeColor", config.strokeColor)
                .put("runs", runs)

            when (config.highlight) {
                "box" -> {
                    nextText.put("color", if (config.bigWordLayout) config.textColor else config.bg1)
                    nextText.put("gradient", "")
                    nextText.put("background", config.accentColor)
                    nextText.put("backgroundRadius", config.bgRadius.toDouble())
                    nextText.put("backgroundPaddingX", config.bgPaddingX.toDouble())
                    nextText.put("backgroundPaddingY", config.bgPaddingY.toDouble())
                }
                "grad" -> {
                    nextText.put("color", "#fff2b0")
                    nextText.put("gradient", config.accentColor)
                    nextText.put("background", "")
                }
                "glow" -> {
                    nextText.put("color", config.textColor)
                    nextText.put("gradient", "")
                    nextText.put("background", "")
                }
                else -> {
                    nextText.put("color", config.textColor)
                    nextText.put("gradient", "")
                    nextText.put("background", "")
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
            if (config.wordReveal || config.animation == "write") {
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

/** Switches the project canvas to 9:16 (1080×1920) vertical video for Reels/Shorts typography videos. */
suspend fun ensureVerticalCanvas(vm: EditorViewModel): Unit = withContext(Threads.commands) {
    val s = vm.session ?: return@withContext
    val view = s.view()
    if (view.width >= view.height) {
        val next = s.setCanvas(1080u, 1920u)
        withContext(Dispatchers.Main) { vm.applyView(next) }
    }
}
