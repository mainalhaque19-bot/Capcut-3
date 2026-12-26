package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** All supported procedural background art patterns rendered identically in preview and exported PNG. */
val TYPOGRAPHY_ART_STYLES: List<Pair<String, String>> = listOf(
    "none" to "Clean",
    "rays" to "Sun Rays",
    "bars" to "Cinema Bars",
    "bokeh" to "Holi Bokeh",
    "rain" to "Rain",
    "embers" to "Embers",
    "moon" to "Crescent Moon",
    "petals" to "Rose Petals",
    "stars" to "Night Stars",
    "confetti" to "Confetti",
    "toran_marigold" to "Marigold Toran",
    "garland_jasmine" to "Jasmine Mogra",
    "garland_gold" to "Gold Amaltas",
    "vine_pink" to "Pink Blossom",
    "vine_rose" to "Rose Vine",
    "vine_leaf" to "Green Vine",
    "corner_lotus" to "Lotus Kamal",
    "corner_hibiscus" to "Hibiscus",
    "corner_frangipani" to "Champa",
    "corner_lavender" to "Lavender",
    "corner_daisy" to "Daisy",
    "corner_dandelion" to "Dandelion",
    "corner_blue" to "Aparajita",
)

private fun safeParseColor(hex: String, fallback: Int): Int =
    runCatching { AndroidColor.parseColor(hex) }.getOrDefault(fallback)

private fun withAlpha(color: Int, alpha: Int): Int =
    AndroidColor.argb(alpha.coerceIn(0, 255), AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))

/** Draws a procedural background (radial gradient + [artStyle] + optional emoji [decor]) onto [canvas]. */
fun drawTypographyArtwork(
    canvas: Canvas,
    w: Float,
    h: Float,
    bg1Hex: String,
    bg2Hex: String,
    accentHex: String,
    artStyle: String,
    decor: String = "",
    phase: Float = 0f,
    transparentBg: Boolean = false,
) {
    if (w <= 1f || h <= 1f) return
    val c1 = safeParseColor(bg1Hex, AndroidColor.DKGRAY)
    val c2 = safeParseColor(bg2Hex, AndroidColor.BLACK)
    val accent = safeParseColor(accentHex, AndroidColor.WHITE)

    if (!transparentBg) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = if (c1 == c2) null else RadialGradient(
                w * 0.5f,
                h * 0.44f,
                max(w, h) * 0.72f,
                c1,
                c2,
                Shader.TileMode.CLAMP,
            )
            color = c1
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)
    }

    when (artStyle) {
        "rays" -> drawRays(canvas, w, h, accent, phase)
        "bars" -> drawCinemaBars(canvas, w, h, accent)
        "bokeh" -> drawBokeh(canvas, w, h, phase)
        "rain" -> drawRain(canvas, w, h, accent, phase)
        "embers" -> drawEmbers(canvas, w, h, accent, phase)
        "moon" -> drawMoonAndStars(canvas, w, h, c2, accent, phase)
        "petals" -> drawPetals(canvas, w, h, accent, phase)
        "stars" -> drawStars(canvas, w, h, accent, phase)
        "confetti" -> drawConfetti(canvas, w, h, phase)
        "toran_marigold" -> drawMarigoldToran(canvas, w, h)
        "garland_jasmine" -> drawJasmineGarland(canvas, w, h)
        "garland_gold" -> drawGoldGarland(canvas, w, h)
        "vine_pink" -> drawPinkVine(canvas, w, h, accent)
        "vine_rose" -> drawRoseVine(canvas, w, h)
        "vine_leaf" -> drawGreenVine(canvas, w, h)
        "corner_lotus" -> drawCornerLotus(canvas, w, h)
        "corner_hibiscus" -> drawCornerHibiscus(canvas, w, h)
        "corner_frangipani" -> drawCornerFrangipani(canvas, w, h)
        "corner_lavender" -> drawCornerLavender(canvas, w, h)
        "corner_daisy" -> drawCornerDaisy(canvas, w, h)
        "corner_dandelion" -> drawCornerDandelion(canvas, w, h, phase)
        "corner_blue" -> drawCornerBlueVine(canvas, w, h)
    }

    if (decor.isNotBlank()) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textAlign = Paint.Align.CENTER
            alpha = 180
        }
        val count = 10
        for (i in 0 until count) {
            val x = ((i * 37 + 11) % 90 + 5) / 100f * w
            val yFrac = (((i * 23) % 100) / 100f + phase) % 1.1f - 0.05f
            val y = yFrac * h
            p.textSize = w * (0.045f + (i % 3) * 0.014f)
            canvas.save()
            canvas.rotate(((i * 43) % 40 - 20) + phase * 90f, x, y)
            canvas.drawText(decor, x, y, p)
            canvas.restore()
        }
    }
}

private fun drawRays(canvas: Canvas, w: Float, h: Float, accent: Int, phase: Float) {
    val cx = w * 0.5f
    val cy = h * 0.48f
    val r = max(w, h) * 0.9f
    val count = 16
    val step = (2.0 * PI / count).toFloat()
    val rot = phase * 0.25f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(accent, 28)
    }
    val path = Path()
    for (i in 0 until count) {
        val a0 = i * step + rot
        val a1 = a0 + step * 0.46f
        path.reset()
        path.moveTo(cx, cy)
        path.lineTo(cx + cos(a0) * r, cy + sin(a0) * r)
        path.lineTo(cx + cos(a1) * r, cy + sin(a1) * r)
        path.close()
        canvas.drawPath(path, paint)
    }
    drawConfetti(canvas, w, h, phase, count = 22)
}

private fun drawCinemaBars(canvas: Canvas, w: Float, h: Float, accent: Int) {
    val barH = h * 0.085f
    val barPaint = Paint().apply { color = 0xEE080605.toInt() }
    canvas.drawRect(0f, 0f, w, barH, barPaint)
    canvas.drawRect(0f, h - barH, w, h, barPaint)
    // Subtle vintage grain specks
    val grain = Paint().apply { color = withAlpha(accent, 26) }
    for (i in 0 until 80) {
        val gx = ((i * 73 + 17) % 100) / 100f * w
        val gy = barH + ((i * 41 + 29) % 100) / 100f * (h - barH * 2f)
        canvas.drawCircle(gx, gy, w * 0.004f, grain)
    }
}

private fun drawBokeh(canvas: Canvas, w: Float, h: Float, phase: Float) {
    val colors = intArrayOf(0xFFEC4899.toInt(), 0xFFFACC15.toInt(), 0xFF38BDF8.toInt(), 0xFFA855F7.toInt(), 0xFFFB923C.toInt(), 0xFF4ADE80.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until 14) {
        val cx = ((i * 31 + 9) % 94 + 3) / 100f * w
        val cy = (((i * 47 + 13) % 96 + 2) / 100f + sin((phase * 2 * PI + i).toDouble()).toFloat() * 0.02f) * h
        val r = w * (0.08f + (i % 4) * 0.032f)
        val col = colors[i % colors.size]
        paint.shader = RadialGradient(cx, cy, r, withAlpha(col, 95), withAlpha(col, 0), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, paint)
    }
}

private fun drawRain(canvas: Canvas, w: Float, h: Float, accent: Int, phase: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(accent, 65)
        strokeWidth = max(1.2f, w * 0.004f)
        strokeCap = Paint.Cap.ROUND
    }
    for (i in 0 until 26) {
        val x = ((i * 29 + 5) % 98) / 100f * w
        val yStart = (((i * 19) % 100) / 100f + phase * 1.4f) % 1.15f - 0.1f
        val len = h * (0.05f + (i % 3) * 0.022f)
        val sy = yStart * h
        canvas.drawLine(x, sy, x - w * 0.03f, sy + len, paint)
    }
}

private fun drawEmbers(canvas: Canvas, w: Float, h: Float, accent: Int, phase: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until 28) {
        val x = ((i * 43 + 7) % 96 + 2) / 100f * w
        val yFrac = 1.05f - ((((i * 31) % 100) / 100f + phase) % 1.1f)
        val y = yFrac * h
        val r = w * (0.007f + (i % 3) * 0.004f)
        val col = if (i % 2 == 0) accent else 0xFFFFD166.toInt()
        paint.shader = RadialGradient(x, y, r * 3.5f, withAlpha(col, 190), withAlpha(col, 0), Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, r * 3.5f, paint)
    }
}

private fun drawStars(canvas: Canvas, w: Float, h: Float, accent: Int, phase: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until 45) {
        val x = ((i * 53 + 11) % 96 + 2) / 100f * w
        val y = ((i * 37 + 7) % 94 + 3) / 100f * h
        val pulse = 0.55f + 0.45f * sin((phase * 2 * PI + i * 1.3).toDouble()).toFloat()
        paint.color = withAlpha(if (i % 3 == 0) accent else AndroidColor.WHITE, (pulse * 185).toInt())
        val r = w * (0.003f + (i % 3) * 0.002f)
        canvas.drawCircle(x, y, r, paint)
    }
}

private fun drawMoonAndStars(canvas: Canvas, w: Float, h: Float, bg2: Int, accent: Int, phase: Float) {
    drawStars(canvas, w, h, accent, phase)
    val mx = w * 0.76f
    val my = h * 0.14f
    val mr = min(w, h) * 0.105f
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(mx, my, mr * 2.6f, withAlpha(accent, 110), withAlpha(accent, 0), Shader.TileMode.CLAMP)
    }
    canvas.drawCircle(mx, my, mr * 2.6f, glow)
    val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    canvas.drawCircle(mx, my, mr, moonPaint)
    val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg2 }
    canvas.drawCircle(mx - mr * 0.34f, my - mr * 0.1f, mr * 0.88f, cutPaint)
}

private fun drawPetals(canvas: Canvas, w: Float, h: Float, accent: Int, phase: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val oval = RectF()
    for (i in 0 until 20) {
        val x = ((i * 41 + 9) % 92 + 4) / 100f * w
        val y = (((i * 23) % 100) / 100f + phase * 0.9f) % 1.12f * h - h * 0.06f
        val rw = w * (0.022f + (i % 3) * 0.009f)
        val rh = rw * 0.55f
        paint.color = withAlpha(if (i % 3 == 0) accent else 0xFFE11D48.toInt(), 185)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(i * 37f + phase * 180f)
        oval.set(-rw, -rh, rw, rh)
        canvas.drawOval(oval, paint)
        canvas.restore()
    }
}

private fun drawConfetti(canvas: Canvas, w: Float, h: Float, phase: Float, count: Int = 30) {
    val palette = intArrayOf(0xFFFFD166.toInt(), 0xFFFF4FD8.toInt(), 0xFF4CC9F0.toInt(), 0xFFEF476F.toInt(), 0xFF06D6A0.toInt(), AndroidColor.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until count) {
        val x = ((i * 47 + 13) % 96 + 2) / 100f * w
        val y = (((i * 29) % 100) / 100f + phase * 0.7f) % 1.1f * h - h * 0.05f
        paint.color = withAlpha(palette[i % palette.size], 200)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(i * 53f + phase * 200f)
        if (i % 3 == 0) {
            canvas.drawCircle(0f, 0f, w * 0.011f, paint)
        } else {
            val cw = w * 0.022f
            val ch = w * 0.009f
            canvas.drawRect(-cw / 2, -ch / 2, cw / 2, ch / 2, paint)
        }
        canvas.restore()
    }
}

/** Marigold toran garland hanging across the top edge (Genda Toran). */
private fun drawMarigoldToran(canvas: Canvas, w: Float, h: Float) {
    val leaf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F6E2E.toInt() }
    val orange = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF8C00.toInt() }
    val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD21F.toInt() }
    val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9480F.toInt() }
    val r = w * 0.044f
    val steps = 9
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = t * w
        val sag = sin(t * PI).toFloat() * h * 0.06f
        val y = r * 0.75f + sag
        drawLeaf(canvas, x, y + r * 0.7f, r * 0.55f, r * 1.1f, 0f, leaf)
        canvas.drawCircle(x, y, r, if (i % 2 == 0) orange else yellow)
        canvas.drawCircle(x, y, r * 0.46f, if (i % 2 == 0) yellow else orange)
        canvas.drawCircle(x, y, r * 0.18f, core)
    }
    // Side hanging strings
    for (side in listOf(0.06f, 0.94f)) {
        val x = w * side
        for (j in 1..4) {
            val y = r * 0.8f + j * r * 1.65f
            canvas.drawCircle(x, y, r * 0.68f, if (j % 2 == 0) yellow else orange)
            canvas.drawCircle(x, y, r * 0.25f, core)
        }
    }
}

/** White hanging jasmine (Mogra) strings with deep red accents at the top. */
private fun drawJasmineGarland(canvas: Canvas, w: Float, h: Float) {
    val stringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAFFFFFF.toInt(); strokeWidth = max(1f, w * 0.005f) }
    val bud = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFDFBF7.toInt() }
    val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB91C1C.toInt() }
    val cols = intArrayOf(6, 16, 26, 74, 84, 94)
    val lens = floatArrayOf(0.18f, 0.26f, 0.14f, 0.14f, 0.26f, 0.18f)
    cols.forEachIndexed { idx, pct ->
        val x = w * pct / 100f
        val endY = h * lens[idx]
        canvas.drawLine(x, 0f, x, endY, stringPaint)
        var y = h * 0.015f
        var step = 0
        while (y < endY) {
            val r = w * 0.014f
            canvas.drawCircle(x - r * 0.55f, y, r * 0.6f, bud)
            canvas.drawCircle(x + r * 0.55f, y, r * 0.6f, bud)
            canvas.drawCircle(x, y + r * 0.3f, r * 0.5f, if (step % 4 == 3) red else bud)
            y += r * 1.4f
            step++
        }
        canvas.drawCircle(x, endY + w * 0.018f, w * 0.022f, red)
    }
}

/** Hanging golden floral chains (Amaltas). */
private fun drawGoldGarland(canvas: Canvas, w: Float, h: Float) {
    val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB45309.toInt(); strokeWidth = max(1.2f, w * 0.006f) }
    val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFACC15.toInt() }
    val warm = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF59E0B.toInt() }
    for (i in 0..8) {
        val x = w * (0.06f + i * 0.11f)
        val len = h * (0.11f + (i % 3) * 0.055f)
        canvas.drawLine(x, 0f, x, len, stem)
        var y = h * 0.015f
        var n = 0
        while (y < len) {
            val r = w * 0.018f
            canvas.drawCircle(x + (if (n % 2 == 0) -r * 0.6f else r * 0.6f), y, r, if (n % 2 == 0) gold else warm)
            y += r * 1.45f
            n++
        }
    }
}

/** Pink/magenta cluster vine along the top edge (Madhumalti / Bougainvillea / Basant). */
private fun drawPinkVine(canvas: Canvas, w: Float, h: Float, accent: Int) {
    val branch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4A2511.toInt(); strokeWidth = max(1.5f, w * 0.008f); style = Paint.Style.STROKE }
    val p = Path().apply {
        moveTo(0f, h * 0.05f)
        quadTo(w * 0.25f, h * 0.09f, w * 0.5f, h * 0.03f)
        quadTo(w * 0.78f, h * 0.09f, w, h * 0.04f)
    }
    canvas.drawPath(p, branch)
    val leaf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2F855A.toInt() }
    for (i in 0 until 16) {
        val fx = w * (0.03f + i * 0.063f)
        val fy = h * (0.025f + (i % 3) * 0.024f + sin(i * 0.7).toFloat() * 0.015f)
        drawLeaf(canvas, fx, fy + w * 0.02f, w * 0.016f, w * 0.032f, (i * 37 % 80 - 40).toFloat(), leaf)
        drawFlower(canvas, fx, fy, w * (0.024f + (i % 2) * 0.008f), accent, 0xFFFFE4F0.toInt())
    }
}

/** Red rose branch along the top edge (Gulab Daali / Gulmohar). */
private fun drawRoseVine(canvas: Canvas, w: Float, h: Float) {
    val branch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F5132.toInt(); strokeWidth = max(1.6f, w * 0.009f); style = Paint.Style.STROKE }
    val p = Path().apply {
        moveTo(0f, h * 0.06f)
        quadTo(w * 0.35f, h * 0.11f, w * 0.65f, h * 0.04f)
        quadTo(w * 0.85f, h * 0.09f, w, h * 0.05f)
    }
    canvas.drawPath(p, branch)
    val leaf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2E7D32.toInt() }
    for (i in 0 until 10) {
        val fx = w * (0.06f + i * 0.1f)
        val fy = h * (0.035f + (i % 2) * 0.035f)
        drawLeaf(canvas, fx - w * 0.02f, fy + w * 0.03f, w * 0.02f, w * 0.04f, -35f, leaf)
        drawLeaf(canvas, fx + w * 0.025f, fy + w * 0.025f, w * 0.02f, w * 0.04f, 35f, leaf)
        drawFlower(canvas, fx, fy, w * 0.038f, 0xFFDC2626.toInt(), 0xFF7F1D1D.toInt())
    }
}

/** Delicate green leafy vine across the top (Hari Bel). */
private fun drawGreenVine(canvas: Canvas, w: Float, h: Float) {
    val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF15803D.toInt(); strokeWidth = max(1.5f, w * 0.007f); style = Paint.Style.STROKE }
    val p = Path().apply {
        moveTo(0f, h * 0.04f)
        quadTo(w * 0.25f, h * 0.09f, w * 0.5f, h * 0.045f)
        quadTo(w * 0.75f, h * 0.01f, w, h * 0.06f)
    }
    canvas.drawPath(p, stem)
    val leaf1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF22C55E.toInt() }
    val leaf2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF15803D.toInt() }
    for (i in 0 until 14) {
        val x = w * (0.04f + i * 0.072f)
        val y = h * (0.035f + sin(i * 0.85).toFloat() * 0.02f)
        drawLeaf(canvas, x, y + w * 0.022f, w * 0.018f, w * 0.036f, if (i % 2 == 0) -30f else 30f, if (i % 2 == 0) leaf1 else leaf2)
    }
}

/** Lotus and lily pads in top-left & bottom-right corners (Kamal). */
private fun drawCornerLotus(canvas: Canvas, w: Float, h: Float) {
    val pad = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B5E42.toInt() }
    canvas.drawCircle(w * 0.08f, h * 0.08f, w * 0.14f, pad)
    canvas.drawCircle(w * 0.92f, h * 0.92f, w * 0.15f, pad)
    drawFlower(canvas, w * 0.14f, h * 0.07f, w * 0.08f, 0xFFF472B6.toInt(), 0xFFFACC15.toInt(), petals = 8)
    drawFlower(canvas, w * 0.84f, h * 0.90f, w * 0.085f, 0xFFF472B6.toInt(), 0xFFFACC15.toInt(), petals = 8)
}

/** Red hibiscus flowers in two opposite corners (Gudhal). */
private fun drawCornerHibiscus(canvas: Canvas, w: Float, h: Float) {
    val leaf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF166534.toInt() }
    drawLeaf(canvas, w * 0.18f, h * 0.04f, w * 0.04f, w * 0.09f, 65f, leaf)
    drawLeaf(canvas, w * 0.05f, h * 0.15f, w * 0.04f, w * 0.09f, -15f, leaf)
    drawFlower(canvas, w * 0.11f, h * 0.07f, w * 0.09f, 0xFFDC2626.toInt(), 0xFFFACC15.toInt(), petals = 5)
    drawLeaf(canvas, w * 0.80f, h * 0.95f, w * 0.04f, w * 0.09f, -65f, leaf)
    drawLeaf(canvas, w * 0.94f, h * 0.86f, w * 0.04f, w * 0.09f, 20f, leaf)
    drawFlower(canvas, w * 0.86f, h * 0.91f, w * 0.09f, 0xFFDC2626.toInt(), 0xFFFACC15.toInt(), petals = 5)
}

/** White/yellow frangipani blossoms in corners (Champa). */
private fun drawCornerFrangipani(canvas: Canvas, w: Float, h: Float) {
    val leaf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E5631.toInt() }
    drawLeaf(canvas, w * 0.12f, h * 0.09f, w * 0.045f, w * 0.11f, 35f, leaf)
    drawLeaf(canvas, w * 0.88f, h * 0.90f, w * 0.045f, w * 0.11f, -35f, leaf)
    drawFlower(canvas, w * 0.10f, h * 0.06f, w * 0.065f, 0xFFFFFFFF.toInt(), 0xFFFACC15.toInt(), petals = 5)
    drawFlower(canvas, w * 0.22f, h * 0.04f, w * 0.048f, 0xFFFFFFFF.toInt(), 0xFFFACC15.toInt(), petals = 5)
    drawFlower(canvas, w * 0.86f, h * 0.91f, w * 0.065f, 0xFFFFFFFF.toInt(), 0xFFFACC15.toInt(), petals = 5)
    drawFlower(canvas, w * 0.74f, h * 0.93f, w * 0.048f, 0xFFFFFFFF.toInt(), 0xFFFACC15.toInt(), petals = 5)
}

/** Purple lavender sprigs hanging in both top corners (Lavender). */
private fun drawCornerLavender(canvas: Canvas, w: Float, h: Float) {
    val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4D7C0F.toInt(); strokeWidth = max(1.5f, w * 0.008f) }
    val lav = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7C3AED.toInt() }
    for (side in listOf(-1f, 1f)) {
        val originX = if (side < 0) w * 0.02f else w * 0.98f
        for (j in 0..4) {
            val angle = (22 + j * 14) * side
            val endX = originX - side * sin(angle * PI / 180.0).toFloat() * w * 0.28f
            val endY = h * 0.01f + cos(angle * PI / 180.0).toFloat() * w * 0.30f
            canvas.drawLine(originX, 0f, endX, endY, stem)
            for (k in 3..8) {
                val t = k / 8f
                val bx = originX + (endX - originX) * t
                val by = endY * t
                canvas.drawCircle(bx, by, w * 0.015f, lav)
            }
        }
    }
}

/** White daisies framing both top corners (Daisy). */
private fun drawCornerDaisy(canvas: Canvas, w: Float, h: Float) {
    val coords = listOf(
        Triple(0.08f, 0.05f, 0.05f), Triple(0.18f, 0.04f, 0.04f), Triple(0.06f, 0.13f, 0.036f),
        Triple(0.92f, 0.05f, 0.05f), Triple(0.82f, 0.04f, 0.04f), Triple(0.94f, 0.13f, 0.036f),
    )
    coords.forEach { (fx, fy, fr) ->
        drawFlower(canvas, w * fx, h * fy, w * fr, AndroidColor.WHITE, 0xFFFACC15.toInt(), petals = 8)
    }
}

/** Delicate dandelion clocks with floating seeds (Dandelion). */
private fun drawCornerDandelion(canvas: Canvas, w: Float, h: Float, phase: Float) {
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAFFFFFF.toInt(); strokeWidth = max(1f, w * 0.004f) }
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt() }
    val centers = listOf(Triple(0.14f, 0.08f, 0.09f), Triple(0.84f, 0.09f, 0.08f), Triple(0.45f, 0.04f, 0.05f))
    centers.forEach { (fx, fy, fr) ->
        val cx = w * fx; val cy = h * fy; val r = w * fr
        for (i in 0 until 14) {
            val a = i * (2 * PI / 14.0).toFloat()
            val ex = cx + cos(a) * r
            val ey = cy + sin(a) * r
            canvas.drawLine(cx, cy, ex, ey, line)
            canvas.drawCircle(ex, ey, w * 0.006f, dot)
        }
        canvas.drawCircle(cx, cy, w * 0.014f, dot)
    }
    // Floating seeds
    for (i in 0 until 8) {
        val sx = ((i * 29 + 15) % 85 + 8) / 100f * w + phase * w * 0.08f
        val sy = (((i * 19 + 10) % 70 + 10) / 100f) * h
        canvas.drawLine(sx, sy, sx + w * 0.014f, sy - w * 0.014f, line)
        canvas.drawCircle(sx + w * 0.014f, sy - w * 0.014f, w * 0.005f, dot)
    }
}

/** Blue butterfly-pea corner vine (Aparajita). */
private fun drawCornerBlueVine(canvas: Canvas, w: Float, h: Float) {
    val leaf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E6B3B.toInt() }
    val pts = listOf(
        0.05f to 0.06f, 0.14f to 0.04f, 0.24f to 0.03f, 0.04f to 0.16f,
        0.95f to 0.06f, 0.86f to 0.04f, 0.76f to 0.03f, 0.96f to 0.16f,
    )
    pts.forEachIndexed { idx, (fx, fy) ->
        drawLeaf(canvas, w * fx, h * fy + w * 0.02f, w * 0.018f, w * 0.036f, if (idx % 2 == 0) -30f else 30f, leaf)
        drawFlower(canvas, w * fx, h * fy, w * 0.032f, 0xFF2563EB.toInt(), 0xFFFFFFFF.toInt(), petals = 5)
    }
}

private fun drawLeaf(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, deg: Float, paint: Paint) {
    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(deg)
    canvas.drawOval(RectF(-rx, -ry, rx, ry), paint)
    canvas.restore()
}

private fun drawFlower(canvas: Canvas, cx: Float, cy: Float, r: Float, petalColor: Int, centerColor: Int, petals: Int = 6) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = petalColor }
    val oval = RectF(-r * 0.36f, -r, r * 0.36f, -r * 0.08f)
    for (i in 0 until petals) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(i * (360f / petals))
        canvas.drawOval(oval, p)
        canvas.restore()
    }
    val c = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = centerColor }
    canvas.drawCircle(cx, cy, r * 0.28f, c)
}
