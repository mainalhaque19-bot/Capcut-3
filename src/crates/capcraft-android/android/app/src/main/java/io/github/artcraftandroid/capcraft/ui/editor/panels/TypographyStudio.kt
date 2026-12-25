package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.artcraftandroid.capcraft.engine.clock
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import io.github.artcraftandroid.capcraft.ui.editor.Panel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val TYPO_BG_SWATCHES = listOf(
    "#ff9bb8", "#fff0f3", "#4a0d2a", "#16285a", "#6d0f22", "#3d1466", "#ffd54a", "#fff8ec",
    "#27313f", "#1d4260", "#171717", "#d9d4cc", "#3b1102", "#12404f", "#bfe3ff", "#111111",
    "#ffb347", "#fffaf0", "#b3121f", "#ff8a1f", "#ff8a3d", "#ffe3f1", "#1a0b36", "#2a0a4a",
    "#0b3b3a", "#ffe44d", "#0b2545", "#faf5ff", "#ffffff", "#000000", "#14042b", "#050b1f",
)

private val TYPO_ACCENT_SWATCHES = listOf(
    "#ffffff", "#000000", "#7a0c35", "#c2185b", "#ff7aa8", "#ffe9a3", "#f0c25a", "#ffcf4d",
    "#b3360b", "#9b111e", "#7fd0ff", "#e5383b", "#ff7a1a", "#ffc933", "#0b5ed7", "#c6f135",
    "#ffd166", "#fff06a", "#e0338a", "#ff4fd8", "#ffb627", "#e6007e", "#f3d27a", "#d60000",
    "#4cc9f0", "#6a1b9a", "#d62828", "#9ffcff", "#1d4ed8", "#5a4632", "#ff2d55", "#00f5d4",
)

private fun parseColor(hex: String, fallback: Color = Color.White): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(fallback)

/**
 * Full-screen Typography Studio modeled on mr-haque-style-store:
 * - Tab 0: Themes (30 animated 9:16 themes across 9 categories)
 * - Tab 1: Font & Style (6 Google Fonts + 30 CapCraft fonts + custom font import, highlight, animation, colors, decor)
 * - Tab 2: Edit All (all caption text editor + global typography sliders + add/delete/full per-clip style)
 */
@Composable
fun TypographyStudioSheet(vm: EditorViewModel, startTab: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val typoFonts = rememberTypographyFonts(context)
    val bundledFaces = rememberFontFaces().toMap()
    val projectFontMap = remember(vm.timeline?.revision) {
        runCatching {
            vm.session?.projectFonts()?.associate { f ->
                f.family to runCatching {
                    FontFamily(androidx.compose.ui.text.font.Typeface(android.graphics.Typeface.createFromFile(f.path)))
                }.getOrNull()
            }.orEmpty()
        }.getOrDefault(emptyMap())
    }
    val allFonts = remember(typoFonts, bundledFaces, projectFontMap) {
        buildMap<String, FontFamily?> {
            putAll(bundledFaces)
            putAll(projectFontMap)
            putAll(typoFonts)
        }
    }

    var tab by remember { mutableIntStateOf(startTab.coerceIn(0, 2)) }
    var category by remember { mutableStateOf("All") }
    var config by remember { mutableStateOf(savedTypographyConfig(vm)) }
    var replayKey by remember { mutableIntStateOf(0) }
    var applying by remember { mutableStateOf(false) }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.importFont(uri) { family ->
                config = config.copy(fontFamily = family)
                vm.message = "Imported font: $family"
                replayKey++
            }
        }
    }

    val captionIds = remember(vm.timeline?.revision) { timelineCaptionIds(vm) }
    val previewSample = remember(captionIds, config.themeName, vm.timeline?.revision) {
        val active = captionIds.firstOrNull { it == vm.selected } ?: captionIds.firstOrNull()
        val text = active?.let { vm.clipJson(it)?.optJSONObject("text")?.optString("content") }?.takeIf { it.isNotBlank() }
        if (text != null) {
            splitThreeLines(text)
        } else {
            val t = TYPOGRAPHY_THEMES.firstOrNull { it.name == config.themeName } ?: TYPOGRAPHY_THEMES.first()
            Triple(t.line1, t.bigWord, t.line3)
        }
    }

    fun applyNow(createSampleIfEmpty: Boolean, closeAfter: Boolean = false) {
        if (applying) return
        applying = true
        scope.launch {
            if (createSampleIfEmpty) ensureVerticalCanvas(vm)
            val result = applyTypographyTheme(context, vm, config, createSampleIfEmpty = createSampleIfEmpty)
            applying = false
            result.onSuccess { msg ->
                vm.message = msg
                if (closeAfter) vm.panel = null
            }.onFailure { err ->
                vm.message = err.message ?: "Failed to apply theme"
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!applying) vm.panel = null },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF101014))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(Color(0xFF16161C))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !applying) { vm.panel = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.X, Palette.Text, size = 22.dp, description = "Close")
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Typography Studio", style = Type.BodyStrong.copy(fontSize = 16.sp, color = Color.White))
                    Text(
                        "${config.themeName} · ${config.fontFamily} · ${captionIds.size} caption${if (captionIds.size == 1) "" else "s"}",
                        style = Type.Tiny.copy(color = Palette.TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Quick 9:16 Reels aspect switch
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF282834))
                        .clickable(enabled = !applying) {
                            scope.launch {
                                ensureVerticalCanvas(vm)
                                vm.message = "Canvas set to 9:16 (1080×1920)"
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("9:16", style = Type.Tiny.copy(color = Palette.Accent, fontWeight = FontWeight.Bold))
                }
            }

            // Live Animated Preview Stage
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (tab == 2) 150.dp else 210.dp)
                    .background(Color(0xFF0A0A0D))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                TypographyPreviewCard(
                    config = config,
                    line1 = previewSample.first,
                    bigWord = previewSample.second,
                    line3 = previewSample.third,
                    fontFamily = allFonts[config.fontFamily],
                    replayKey = replayKey,
                    animated = true,
                    modifier = Modifier
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
                        .clickable { replayKey++ },
                )
                // Replay hint on right
                Column(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF252530))
                            .clickable { replayKey++ },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(LucideIcons.RotateCw, Color.White, size = 16.dp, description = "Replay animation")
                    }
                    Text("Replay", style = Type.Tiny.copy(color = Palette.TextSecondary))
                    if (captionIds.isEmpty()) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF252530))
                                .clickable { vm.panel = Panel.Captions }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text("Auto Cap", style = Type.Tiny.copy(color = Palette.Accent, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }

            // 3-Tab Switcher
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF16161C))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Themes (30)", "Font & Style", "Edit All (${captionIds.size})").forEachIndexed { idx, label ->
                    val on = tab == idx
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) Color(0xFFC8102E) else Color(0xFF252530))
                            .clickable { tab = idx },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = Type.Small.copy(
                                color = if (on) Color.White else Palette.TextSecondary,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Main Body Content
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> ThemesGridTab(
                        category = category,
                        onCategory = { category = it },
                        selectedName = config.themeName,
                        fonts = allFonts,
                        config = config,
                        onConfig = { config = it },
                        onSelectTheme = { theme ->
                            config = TypographyConfig.fromTheme(theme).copy(
                                applyThemeBg = config.applyThemeBg,
                                fullBackdrop = config.fullBackdrop,
                                bigWordLayout = config.bigWordLayout,
                            )
                            replayKey++
                        },
                    )
                    1 -> FontAndStyleTab(
                        config = config,
                        onConfig = { config = it; replayKey++ },
                        fonts = allFonts,
                        onImportFont = {
                            fontPicker.launch(arrayOf("font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                        },
                    )
                    else -> EditAllTextTab(
                        vm = vm,
                        captionIds = captionIds,
                        config = config,
                        onConfig = { config = it; replayKey++ },
                        onOpenFullStyle = { id -> vm.panel = Panel.Text(id) },
                    )
                }
            }

            // Bottom Action Bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF16161C))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (captionIds.isEmpty()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF282834))
                            .clickable(enabled = !applying) { vm.panel = Panel.Captions },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Auto Captions", style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp))
                    }
                    Box(
                        Modifier
                            .weight(1.4f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFC8102E))
                            .clickable(enabled = !applying) { applyNow(createSampleIfEmpty = true, closeAfter = true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (applying) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Create Typography Video", style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp))
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFC8102E))
                            .clickable(enabled = !applying) { applyNow(createSampleIfEmpty = false, closeAfter = false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (applying) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                "Apply Theme to All (${captionIds.size})",
                                style = Type.BodyStrong.copy(color = Color.White, fontSize = 15.sp),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Palette.Accent)
                            .clickable(enabled = !applying) { applyNow(createSampleIfEmpty = false, closeAfter = true) }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Done", style = Type.BodyStrong.copy(color = Palette.OnAccent, fontSize = 15.sp))
                    }
                }
            }
        }
    }
}

/** Tab 0: Category bar + 3-column grid of all 30 live-styled 9:16 theme cards + layout toggles. */
@Composable
private fun ThemesGridTab(
    category: String,
    onCategory: (String) -> Unit,
    selectedName: String,
    fonts: Map<String, FontFamily?>,
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    onSelectTheme: (TypographyTheme) -> Unit,
) {
    val shown = remember(category) {
        if (category == "All") TYPOGRAPHY_THEMES else TYPOGRAPHY_THEMES.filter { it.category == category }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Category pills (matching mr-haque-style-store nav)
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TYPOGRAPHY_CATEGORIES.forEach { cat ->
                val on = cat == category
                Box(
                    Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(if (on) Color(0xFFC8102E) else Color.Transparent)
                        .border(1.dp, Color(0xFFC8102E), RoundedCornerShape(30.dp))
                        .clickable { onCategory(cat) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        cat,
                        style = Type.Small.copy(
                            color = if (on) Color.White else Color(0xFFFF7A90),
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }

        // Quick video options
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TogglePill("Theme BG", config.applyThemeBg) { onConfig(config.copy(applyThemeBg = it)) }
            TogglePill("Full Backdrop", config.fullBackdrop) { onConfig(config.copy(fullBackdrop = it, applyThemeBg = if (it) true else config.applyThemeBg)) }
            TogglePill("Big Word 3-Line", config.bigWordLayout) { onConfig(config.copy(bigWordLayout = it)) }
            TogglePill("Word Reveal", config.wordReveal) { onConfig(config.copy(wordReveal = it)) }
        }

        // 3-column grid of theme cards
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            shown.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { theme ->
                        val on = theme.name == selectedName
                        Column(Modifier.weight(1f)) {
                            TypographyPreviewCard(
                                config = TypographyConfig.fromTheme(theme),
                                line1 = theme.line1,
                                bigWord = theme.bigWord,
                                line3 = theme.line3,
                                fontFamily = fonts[theme.fontFamily],
                                replayKey = 0,
                                animated = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(if (on) Modifier.border(2.5.dp, Color.White, RoundedCornerShape(12.dp)) else Modifier)
                                    .clickable { onSelectTheme(theme) },
                            )
                            Text(
                                theme.name,
                                style = Type.Tiny.copy(
                                    color = if (on) Color.White else Palette.TextSecondary,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Tab 1: Font picker (6 Google Fonts + 30 CapCraft fonts + Import), highlight, animation, colors, decor. */
@Composable
private fun FontAndStyleTab(
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    fonts: Map<String, FontFamily?>,
    onImportFont: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionLabel("Hindi / Typography Fonts")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Import custom TTF/OTF
            Box(
                Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF282834))
                    .border(1.dp, Palette.Accent, RoundedCornerShape(10.dp))
                    .clickable(onClick = onImportFont)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("+ Import TTF", style = Type.Small.copy(color = Palette.Accent, fontWeight = FontWeight.Bold))
            }
            TYPOGRAPHY_FONTS.forEach { font ->
                val on = config.fontFamily.equals(font.family, ignoreCase = true)
                Box(
                    Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Color(0xFFC8102E) else Color(0xFF23232D))
                        .border(1.dp, if (on) Color.White else Color(0xFF3A3A4A), RoundedCornerShape(10.dp))
                        .clickable { onConfig(config.copy(fontFamily = font.family, fontWeight = font.defaultWeight)) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        font.family,
                        fontFamily = fonts[font.family],
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }

        SectionLabel("More CapCraft Fonts")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FONTS.forEach { fam ->
                val on = config.fontFamily.equals(fam, ignoreCase = true)
                Box(
                    Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (on) Color(0xFFC8102E) else Color(0xFF23232D))
                        .clickable { onConfig(config.copy(fontFamily = fam)) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(fam, fontFamily = fonts[fam], fontSize = 13.sp, color = Color.White, maxLines = 1)
                }
            }
        }

        SectionLabel("Highlight Style")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPOGRAPHY_HIGHLIGHTS.forEach { (key, label) ->
                val on = config.highlight == key
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Color(0xFFC8102E) else Color(0xFF23232D))
                        .clickable { onConfig(config.copy(highlight = key)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = Type.Small.copy(color = Color.White, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium))
                }
            }
        }

        SectionLabel("Animation Style")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TYPOGRAPHY_ANIMATIONS.forEach { anim ->
                val on = config.animation == anim
                Box(
                    Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (on) Color(0xFFC8102E) else Color(0xFF23232D))
                        .clickable { onConfig(config.copy(animation = anim, wordReveal = anim == "write")) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(anim.replaceFirstChar { it.uppercase() }, style = Type.Small.copy(color = Color.White))
                }
            }
        }

        SectionLabel("Decor Particles")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TYPOGRAPHY_DECORS.forEach { d ->
                val on = config.decor == d
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (on) Color(0xFFC8102E) else Color(0xFF23232D))
                        .border(1.dp, if (on) Color.White else Color.Transparent, CircleShape)
                        .clickable { onConfig(config.copy(decor = d)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (d.isEmpty()) "Off" else d, fontSize = if (d.isEmpty()) 11.sp else 18.sp, color = Color.White)
                }
            }
        }

        SectionLabel("Text Color")
        ColorSwatchRow(TYPO_ACCENT_SWATCHES, config.textColor) { onConfig(config.copy(textColor = it)) }

        SectionLabel("Accent / Highlight Color")
        ColorSwatchRow(TYPO_ACCENT_SWATCHES, config.accentColor) { onConfig(config.copy(accentColor = it)) }

        SectionLabel("Theme Background Center Color (BG 1)")
        ColorSwatchRow(TYPO_BG_SWATCHES, config.bg1) { onConfig(config.copy(bg1 = it, applyThemeBg = true)) }

        SectionLabel("Theme Background Outer Color (BG 2)")
        ColorSwatchRow(TYPO_BG_SWATCHES, config.bg2) { onConfig(config.copy(bg2 = it, applyThemeBg = true)) }

        Spacer(Modifier.height(10.dp))
    }
}

/** Tab 2: Global text formatting controls + inline editing for ALL captions + add/delete/full style per line. */
@Composable
private fun EditAllTextTab(
    vm: EditorViewModel,
    captionIds: List<String>,
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    onOpenFullStyle: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Global text controls
        SectionLabel("Text Formatting (All Captions)")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleChip("B", config.fontWeight >= 700, Modifier.weight(1f)) {
                onConfig(config.copy(fontWeight = if (it) 800 else 400))
            }
            ToggleChip("I", config.italic, Modifier.weight(1f)) { onConfig(config.copy(italic = it)) }
            ToggleChip("U", config.underline, Modifier.weight(1f)) { onConfig(config.copy(underline = it)) }
            ToggleChip("S", config.strikethrough, Modifier.weight(1f)) { onConfig(config.copy(strikethrough = it)) }
            ToggleChip("Shadow", config.shadow, Modifier.weight(1.4f)) { onConfig(config.copy(shadow = it)) }
        }

        // Alignment & Case
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("left" to "Left", "center" to "Center", "right" to "Right").forEach { (a, label) ->
                ToggleChip(label, config.align == a, Modifier.weight(1f)) { onConfig(config.copy(align = a)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Aa", 1 to "AA", 2 to "aa", 3 to "Title").forEach { (m, label) ->
                ToggleChip(label, config.caseMode == m, Modifier.weight(1f)) { onConfig(config.copy(caseMode = m)) }
            }
        }

        LabeledSlider("Font Size", config.fontSize, 0.03f..0.14f, "${(config.fontSize * 1000).roundToInt()}") {
            onConfig(config.copy(fontSize = it))
        }
        LabeledSlider("Line Height", config.lineHeight, 0.85f..2.2f, "%.2fx".format(config.lineHeight)) {
            onConfig(config.copy(lineHeight = it))
        }
        LabeledSlider("Letter Spacing", config.tracking, -0.005f..0.03f, "%.3f".format(config.tracking)) {
            onConfig(config.copy(tracking = it))
        }
        LabeledSlider("Outline Width", config.strokeWidth, 0f..0.015f, "%.3f".format(config.strokeWidth)) {
            onConfig(config.copy(strokeWidth = it))
        }
        if (config.strokeWidth > 0.0005f) {
            ColorSwatchRow(TYPO_ACCENT_SWATCHES, config.strokeColor) { onConfig(config.copy(strokeColor = it)) }
        }
        if (config.highlight == "box") {
            LabeledSlider("Box Radius", config.bgRadius, 0f..0.06f, "%.3f".format(config.bgRadius)) {
                onConfig(config.copy(bgRadius = it))
            }
            LabeledSlider("Box Padding X", config.bgPaddingX, 0f..0.08f, "%.3f".format(config.bgPaddingX)) {
                onConfig(config.copy(bgPaddingX = it))
            }
        }

        // Caption Lines List
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Edit All Caption Lines (${captionIds.size})", Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Palette.Accent)
                    .clickable {
                        val endUs = captionIds.mapNotNull { vm.clip(it)?.let { c -> c.startUs + c.durationUs } }.maxOrNull() ?: vm.playhead
                        val newText = JSONObject()
                            .put("content", "New caption line")
                            .put("fontFamily", config.fontFamily)
                            .put("fontSize", config.fontSize.toDouble())
                            .put("fontWeight", config.fontWeight)
                            .put("color", config.textColor)
                        vm.edit {
                            val v = addText(endUs, 2_500_000L, newText.toString())
                            val created = v.createdId
                            if (created.isNotEmpty()) {
                                val nextIds = JSONArray(captionIds).put(created)
                                applyBatch(JSONArray().put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", nextIds)).toString())
                            } else {
                                v
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("+ Add Line", style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold))
            }
        }

        if (captionIds.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1D1D26))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No captions yet. Tap \"Auto Captions\" or \"Create Typography Video\" below.",
                    style = Type.Small.copy(color = Palette.TextSecondary),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            captionIds.forEachIndexed { idx, id ->
                val clip = vm.clip(id) ?: return@forEachIndexed
                val style = remember(id, vm.timeline?.revision) { vm.clipJson(id)?.optJSONObject("text") ?: JSONObject() }
                var words by remember(id) { mutableStateOf(style.optString("content")) }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1D1D26))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "#${idx + 1} · ${clock(clip.startUs)}",
                            style = Type.Tiny.copy(color = Palette.Accent, fontWeight = FontWeight.Bold),
                            modifier = Modifier.clickable { vm.selected = id; vm.scrub(clip.startUs) },
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Full Style",
                            style = Type.Tiny.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF333342))
                                .clickable { vm.selected = id; onOpenFullStyle(id) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val rest = JSONArray(captionIds.filter { it != id })
                                    vm.edit {
                                        delete(listOf(id))
                                        applyBatch(JSONArray().put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", rest)).toString())
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(LucideIcons.Trash, Color(0xFFFF6B6B), size = 16.dp, description = "Delete line")
                        }
                    }
                    BasicTextField(
                        value = words,
                        onValueChange = {
                            words = it
                            vm.patch(id, JSONObject().put("text", JSONObject(style.toString()).put("content", it)), gesture = "typo-edit-all")
                        },
                        textStyle = Type.Body.copy(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(Palette.Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF282834))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Live kinetic 9:16 card preview matching mr-haque-style-store-73ap9v.html. */
@Composable
fun TypographyPreviewCard(
    config: TypographyConfig,
    line1: String,
    bigWord: String,
    line3: String,
    fontFamily: FontFamily?,
    replayKey: Int,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg1 = parseColor(config.bg1, Color(0xFFFF9BB8))
    val bg2 = parseColor(config.bg2, Color(0xFFFFD0DC))
    val textColor = parseColor(config.textColor, Color.White)
    val accentColor = parseColor(config.accentColor, Color(0xFF7A0C35))

    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(replayKey, config.animation, animated) {
        if (!animated) {
            progress.snapTo(1f)
        } else {
            while (true) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 1200, easing = LinearEasing))
                delay(3200)
            }
        }
    }

    val fallTransition = rememberInfiniteTransition(label = "decor-fall")
    val fallPhase by fallTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart),
        label = "fall",
    )

    BoxWithConstraints(
        modifier
            .clipToBounds()
            .background(Brush.radialGradient(listOf(bg1, bg2))),
        contentAlignment = Alignment.Center,
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val smallSp = (maxWidth.value * 0.105f).coerceIn(7f, 24f).sp
        val bigSp = (maxWidth.value * 0.21f).coerceIn(13f, 44f).sp

        // Falling decor particles (matching HTML .fx)
        if (config.decor.isNotBlank()) {
            val count = if (animated) 9 else 6
            for (i in 0 until count) {
                val xFrac = ((i * 37) % 92) / 100f
                val yFrac = if (animated) (fallPhase + i * 0.14f) % 1.15f - 0.10f else ((i * 29 + 7) % 90) / 100f
                Text(
                    config.decor,
                    fontSize = (maxWidth.value * 0.08f).coerceIn(6f, 16f).sp,
                    color = accentColor.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset((xFrac * wPx).roundToInt(), (yFrac * hPx).roundToInt()) }
                        .graphicsLayer { rotationZ = if (animated) fallPhase * 360f else (i * 35f) },
                )
            }
        }

        val p = progress.value
        val animMod = Modifier.graphicsLayer {
            when (config.animation) {
                "fade" -> alpha = p
                "up" -> { alpha = p; translationY = (1f - p) * hPx * 0.16f }
                "pop" -> {
                    alpha = (p * 2f).coerceIn(0f, 1f)
                    val s = if (p < 0.7f) (p / 0.7f) * 1.18f else 1.18f - ((p - 0.7f) / 0.3f) * 0.18f
                    scaleX = s; scaleY = s
                }
                "slide" -> { alpha = p; translationX = -(1f - p) * wPx * 0.6f }
                "zoom" -> { alpha = p; val s = 2.1f - 1.1f * p; scaleX = s; scaleY = s }
                "flip" -> { alpha = p; rotationX = (1f - p) * 90f }
                "drop" -> {
                    alpha = p
                    translationY = if (p < 0.7f) -(1f - p / 0.7f) * hPx * 0.45f else ((p - 0.7f) / 0.3f) * (1f - p) * hPx * 0.25f
                }
                "spin" -> { alpha = p; rotationZ = -(1f - p) * 180f; val s = 0.25f + 0.75f * p; scaleX = s; scaleY = s }
                "blur" -> { alpha = p; val s = 1.2f - 0.2f * p; scaleX = s; scaleY = s }
                "write" -> { alpha = p }
            }
        }

        val deco = when {
            config.underline && config.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
            config.underline -> TextDecoration.Underline
            config.strikethrough -> TextDecoration.LineThrough
            else -> TextDecoration.None
        }
        val textAlign = when (config.align) {
            "left" -> TextAlign.Start
            "right" -> TextAlign.End
            else -> TextAlign.Center
        }
        val baseStyle = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight(config.fontWeight.coerceIn(100, 900)),
            fontStyle = if (config.italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = deco,
            textAlign = textAlign,
            color = textColor,
            shadow = if (config.shadow) Shadow(Color(0x99000000), Offset(1f, 2f), 4f) else null,
        )

        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp).then(animMod),
            horizontalAlignment = when (config.align) {
                "left" -> Alignment.Start
                "right" -> Alignment.End
                else -> Alignment.CenterHorizontally
            },
            verticalArrangement = Arrangement.Center,
        ) {
            if (line1.isNotBlank()) {
                Text(line1, style = baseStyle.copy(fontSize = smallSp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (bigWord.isNotBlank()) {
                val bigMod = when (config.highlight) {
                    "box" -> Modifier.clip(RoundedCornerShape(4.dp)).background(accentColor).padding(horizontal = 5.dp, vertical = 1.dp)
                    else -> Modifier
                }
                val bigStyle = when (config.highlight) {
                    "box" -> baseStyle.copy(fontSize = bigSp, color = bg1, fontWeight = FontWeight.ExtraBold)
                    "glow" -> baseStyle.copy(
                        fontSize = bigSp,
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(accentColor, Offset.Zero, if (animated) 18f else 8f),
                    )
                    "grad" -> baseStyle.copy(
                        fontSize = bigSp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFF2B0), accentColor)),
                    )
                    else -> baseStyle.copy(fontSize = bigSp, color = accentColor, fontWeight = FontWeight.ExtraBold)
                }
                Box(bigMod) {
                    Text(bigWord, style = bigStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (line3.isNotBlank()) {
                Text(line3, style = baseStyle.copy(fontSize = smallSp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Type.Small.copy(color = Palette.TextSecondary, fontWeight = FontWeight.SemiBold), modifier = modifier)
}

@Composable
private fun TogglePill(label: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) Color(0xFF2D4B3A) else Color(0xFF23232D))
            .border(1.dp, if (on) Palette.Accent else Color(0xFF3A3A4A), RoundedCornerShape(8.dp))
            .clickable { onToggle(!on) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            (if (on) "✓ " else "") + label,
            style = Type.Tiny.copy(color = if (on) Color.White else Palette.TextSecondary, fontWeight = FontWeight.Medium),
        )
    }
}

@Composable
private fun ToggleChip(label: String, on: Boolean, modifier: Modifier = Modifier, onToggle: (Boolean) -> Unit) {
    Box(
        modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) Color(0xFFC8102E) else Color(0xFF23232D))
            .clickable { onToggle(!on) },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Type.Small.copy(color = Color.White, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium))
    }
}

@Composable
private fun ColorSwatchRow(swatches: List<String>, selectedHex: String, onPick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        swatches.forEach { hex ->
            val on = selectedHex.equals(hex, ignoreCase = true)
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(parseColor(hex))
                    .border(if (on) 3.dp else 1.dp, if (on) Color.White else Color(0x44FFFFFF), CircleShape)
                    .clickable { onPick(hex) },
            )
        }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Type.Small.copy(color = Color.White), modifier = Modifier.weight(1f))
            Text(display, style = Type.Small.copy(color = Palette.Accent, fontWeight = FontWeight.SemiBold))
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color(0xFFC8102E),
                inactiveTrackColor = Color(0xFF3A3A4A),
            ),
        )
    }
}
