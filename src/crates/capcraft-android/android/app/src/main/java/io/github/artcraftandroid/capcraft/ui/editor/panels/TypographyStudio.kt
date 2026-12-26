package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.artcraftandroid.capcraft.core.SpeechListener
import io.github.artcraftandroid.capcraft.core.SpeechModel
import io.github.artcraftandroid.capcraft.core.TimelineView
import io.github.artcraftandroid.capcraft.core.Voice
import io.github.artcraftandroid.capcraft.core.cancelSpeech
import io.github.artcraftandroid.capcraft.core.downloadSpeechModel
import io.github.artcraftandroid.capcraft.core.voiceModels
import io.github.artcraftandroid.capcraft.core.voices
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.clock
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import io.github.artcraftandroid.capcraft.ui.editor.Panel
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val TYPO_BG_SWATCHES = listOf(
    "#ffffff", "#f5f5f5", "#fdf2f8", "#fff7ed", "#fefce8", "#ecfdf5", "#eef6ff", "#f5f3ff",
    "#ffa3c2", "#fde047", "#f97316", "#00b4b6", "#2563eb", "#7c3aed", "#ec4899", "#dc2626",
    "#6f111c", "#5c1125", "#3b1363", "#1d5b5e", "#1b4332", "#1b3447", "#312e81", "#0b2545",
    "#4b3523", "#3a1404", "#172038", "#120c1f", "#141414", "#000000", "#d1d5db", "#415061",
)

private val TYPO_ACCENT_SWATCHES = listOf(
    "#ffffff", "#000000", "#fde047", "#facc15", "#f97316", "#ff7a1a", "#ef4444", "#dc2626",
    "#ec4899", "#f472b6", "#be123c", "#881337", "#7c3aed", "#2563eb", "#0ea5e9", "#7dd3fc",
    "#16a34a", "#0f766e", "#c69c53", "#d4af37", "#fbbf24", "#c2410c", "#7f1d1d", "#9d174d",
    "#1e3a8a", "#3b0764", "#1e1b4b", "#c6f135", "#00f5d4", "#ff4fd8", "#e11d2a", "#431407",
)

private fun parseColor(hex: String, fallback: Color = Color.White): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(fallback)

/**
 * Full-screen Typography Studio & Alfaaz-style Editor:
 * - Tab 0: Style Store (51 distinct themes with unique fonts, italic/bold styles, procedural botanical/atmospheric art, animations)
 * - Tab 1: Font & BG (36 fonts + custom TTF import, video BG remove/color/artwork, text box BG remove/color, highlight, 14 animations)
 * - Tab 2: Edit Words (Alfaaz-style "Tap a word to change just that word" editor + per-word color/scale/bold/italic/underline + global edit all)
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

    var tab by remember { mutableIntStateOf(startTab.coerceIn(0, 3)) }
    var category by remember { mutableStateOf("All") }
    var config by remember { mutableStateOf(savedTypographyConfig(vm)) }
    var replayKey by remember { mutableIntStateOf(0) }
    var applying by remember { mutableStateOf(false) }
    val mainFrame = remember(vm.lastFrame, vm.timeline?.revision) { vm.lastFrame }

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
    val isVertical = remember(vm.timeline?.revision) {
        val w = vm.timeline?.width?.toInt() ?: 1080
        val h = vm.timeline?.height?.toInt() ?: 1920
        h >= w
    }
    var activeClipId by remember(captionIds) {
        mutableStateOf(captionIds.firstOrNull { it == vm.selected } ?: captionIds.firstOrNull())
    }
    val previewSample = remember(activeClipId, captionIds, config.themeName, config.wordsPerScreen, vm.timeline?.revision) {
        val id = activeClipId ?: captionIds.firstOrNull()
        val text = id?.let { vm.clipJson(it)?.optJSONObject("text")?.optString("content") }?.takeIf { it.isNotBlank() }
        if (text != null) {
            val shortText = if (config.wordsPerScreen > 0) {
                splitIntoWordChunks(text, config.wordsPerScreen).firstOrNull() ?: text
            } else {
                text
            }
            splitThreeLines(shortText)
        } else {
            val t = TYPOGRAPHY_THEMES.firstOrNull { it.name == config.themeName } ?: TYPOGRAPHY_THEMES.first()
            Triple(t.line1, t.bigWord, t.line3)
        }
    }

    fun applyNow(createSampleIfEmpty: Boolean, closeAfter: Boolean = false) {
        if (applying) return
        applying = true
        scope.launch {
            if (!createSampleIfEmpty && config.wordsPerScreen > 0 && captionIds.isNotEmpty()) {
                splitCaptionsIntoShortChunks(vm, config.wordsPerScreen)
            }
            val result = applyTypographyTheme(
                context,
                vm,
                config.copy(align = config.align.ifBlank { "center" }),
                createSampleIfEmpty = createSampleIfEmpty,
            )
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
                .background(Color(0xFFFAF6F0))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Header (matches Style Store + 9:16 | 16:9 ratio switcher from screenshots)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(Color(0xFFFAF6F0))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE6DDD2), CircleShape)
                        .clickable(enabled = !applying) { vm.panel = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.ChevronLeft, Color(0xFF1B1620), size = 20.dp, description = "Back")
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when (tab) {
                            0 -> "Style Store"
                            1 -> "Font & Background"
                            2 -> "Edit Words"
                            else -> "Text to Video"
                        },
                        style = Type.BodyStrong.copy(fontSize = 17.sp, color = Color(0xFF1B1620)),
                    )
                    Text(
                        "${config.themeName} · ${config.fontFamily} · ${config.animation}",
                        style = Type.Tiny.copy(color = Color(0xFF6B5E5E)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val cw = vm.timeline?.width?.toInt() ?: 1080
                val ch = vm.timeline?.height?.toInt() ?: 1920
                val ratioIdx = when { cw == ch -> 1; cw > ch -> 2; else -> 0 }
                // 9:16 | 1:1 | 16:9 toggle pill (matching screenshot 2!)
                Row(
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE6DDD2), RoundedCornerShape(24.dp))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(Triple(0, "9:16", 1080 to 1920), Triple(1, "1:1", 1080 to 1080), Triple(2, "16:9", 1920 to 1080)).forEach { (idx, label, dims) ->
                        val on = ratioIdx == idx
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (on) Color(0xFFFDE8EB) else Color.Transparent)
                                .border(if (on) 1.dp else 0.dp, if (on) Color(0xFFD61334) else Color.Transparent, RoundedCornerShape(20.dp))
                                .clickable(enabled = !applying) {
                                    scope.launch {
                                        setCanvasPreset(vm, dims.first, dims.second)
                                        vm.message = "Canvas set to $label"
                                    }
                                }
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                        ) {
                            Text(label, style = Type.Tiny.copy(color = if (on) Color(0xFFD61334) else Color(0xFF4A4040), fontWeight = FontWeight.Bold, fontSize = 10.sp))
                        }
                    }
                }
            }

            // Live Animated Preview Stage
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (tab == 0) 166.dp else if (tab == 1) 174.dp else 156.dp)
                    .background(Color(0xFF191519))
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val cw = vm.timeline?.width?.toFloat() ?: 1080f
                val ch = vm.timeline?.height?.toFloat() ?: 1920f
                val stageAspect = (cw / ch.coerceAtLeast(1f)).coerceIn(9f / 16f, 16f / 9f)
                TypographyPreviewCard(
                    config = config,
                    line1 = previewSample.first,
                    bigWord = previewSample.second,
                    line3 = previewSample.third,
                    fontFamily = allFonts[config.fontFamily],
                    replayKey = replayKey,
                    animated = true,
                    backdropBitmap = mainFrame,
                    modifier = Modifier
                        .aspectRatio(stageAspect)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, Color(0x55FFFFFF), RoundedCornerShape(10.dp))
                        .clickable { replayKey++ },
                )
                // Side quick actions (Replay, Remove BG to show Main Video)
                Column(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallStageButton(LucideIcons.RotateCw, "Replay") { replayKey++ }
                    SmallStageButton(
                        if (config.applyThemeBg) LucideIcons.EyeOff else LucideIcons.Image,
                        if (config.applyThemeBg) "No BG" else "Show BG",
                    ) {
                        val next = config.copy(applyThemeBg = !config.applyThemeBg, fullBackdrop = !config.applyThemeBg)
                        config = next
                        if (!next.applyThemeBg) {
                            scope.launch {
                                removeTypographyBackground(vm).onSuccess { vm.message = it }
                            }
                        }
                    }
                }
            }

            // All Edit Features Quick Dock Strip (1-tap access to ALL Cutting Master tools!)
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(0.5.dp, Color(0xFFEDE4DA))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickToolPill(LucideIcons.AudioLines, "Audio→Vid", accent = true) { vm.panel = Panel.AudioToVideo }
                QuickToolPill(LucideIcons.Music2, "Music") { vm.panel = Panel.Sounds }
                QuickToolPill(LucideIcons.Mic, "Record") { vm.panel = Panel.Voiceover }
                QuickToolPill(LucideIcons.Star, "Effects") { vm.panel = Panel.Packages("effect", Panel.Target.Layer) }
                QuickToolPill(LucideIcons.Blend, "Filters") { vm.panel = Panel.Packages("filter", Panel.Target.Layer) }
                QuickToolPill(LucideIcons.Settings2, "Adjust") { vm.panel = Panel.Adjust }
                QuickToolPill(LucideIcons.Sticker, "Stickers") { vm.panel = Panel.Stickers }
                QuickToolPill(LucideIcons.Paintbrush, "Draw") { vm.panel = Panel.Draw }
                QuickToolPill(LucideIcons.Sparkles, "SFX") { vm.panel = Panel.SoundFx }
                QuickToolPill(LucideIcons.Captions, "Auto Cap") { vm.panel = Panel.Captions }
                QuickToolPill(LucideIcons.Music, "Lyrics") { vm.panel = Panel.Lyrics }
                QuickToolPill(LucideIcons.Type, "Full Text") {
                    activeClipId?.let { vm.selected = it }
                    vm.panel = Panel.Text(activeClipId)
                }
                QuickToolPill(LucideIcons.SquarePlay, "Motion") {
                    activeClipId?.let { vm.selected = it; vm.panel = Panel.Animation } ?: run { vm.message = "Create captions first" }
                }
                QuickToolPill(LucideIcons.LayoutTemplate, "Batch") {
                    activeClipId?.let { vm.selected = it; vm.panel = Panel.BatchEdit } ?: run { vm.message = "Create captions first" }
                }
            }

            // 4-Tab Switcher
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFAF6F0))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Themes", "Font & BG", "Edit (${captionIds.size})", "Text→Video").forEachIndexed { idx, label ->
                    val on = tab == idx
                    Box(
                        Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (on) Color(0xFFD61334) else Color.White)
                            .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(20.dp))
                            .clickable { tab = idx },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = Type.Tiny.copy(
                                color = if (on) Color.White else Color(0xFF33292C),
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Main Content
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> StyleStoreThemesTab(
                        category = category,
                        onCategory = { category = it },
                        selectedName = config.themeName,
                        fonts = allFonts,
                        config = config,
                        onConfig = { config = it; replayKey++ },
                        onUseTheme = { theme ->
                            val next = TypographyConfig.fromTheme(theme).copy(
                                align = "center",
                                wordReveal = false,
                                wordsPerScreen = config.wordsPerScreen,
                                applyThemeBg = config.applyThemeBg,
                                fullBackdrop = config.fullBackdrop,
                                bigWordLayout = config.bigWordLayout,
                            )
                            config = next
                            replayKey++
                            scope.launch {
                                applying = true
                                if (captionIds.isNotEmpty() && next.wordsPerScreen > 0) {
                                    splitCaptionsIntoShortChunks(vm, next.wordsPerScreen)
                                }
                                val res = applyTypographyTheme(context, vm, next, createSampleIfEmpty = captionIds.isEmpty())
                                applying = false
                                res.onSuccess { vm.message = it }.onFailure { vm.message = it.message ?: "Error" }
                            }
                        },
                        onSelectPreview = { theme ->
                            config = TypographyConfig.fromTheme(theme).copy(
                                align = "center",
                                wordReveal = false,
                                wordsPerScreen = config.wordsPerScreen,
                                applyThemeBg = config.applyThemeBg,
                                fullBackdrop = config.fullBackdrop,
                                bigWordLayout = config.bigWordLayout,
                            )
                            replayKey++
                        },
                    )
                    1 -> FontAndBackgroundTab(
                        config = config,
                        onConfig = { config = it; replayKey++ },
                        fonts = allFonts,
                        onImportFont = {
                            fontPicker.launch(arrayOf("font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                        },
                        onRemoveVideoBg = {
                            config = config.copy(applyThemeBg = false, fullBackdrop = false)
                            scope.launch {
                                removeTypographyBackground(vm).onSuccess { vm.message = it }.onFailure { vm.message = it.message ?: "Failed" }
                            }
                        },
                        onRemoveTextPlate = {
                            config = config.copy(plateColor = "", highlight = if (config.highlight == "box") "" else config.highlight)
                            replayKey++
                        },
                        bgPhotoCallback = { uri ->
                            vm.setBackgroundImage(uri, null)
                            vm.message = "Gallery photo set as background"
                        },
                    )
                    2 -> PerWordEditTab(
                        vm = vm,
                        captionIds = captionIds,
                        activeClipId = activeClipId,
                        onActiveClip = { activeClipId = it },
                        config = config,
                        onConfig = { config = it; replayKey++ },
                        onOpenFullStyle = { id -> vm.panel = Panel.Text(id) },
                    )
                    else -> TextToVideoTab(
                        vm = vm,
                        config = config,
                        onConfig = { config = it; replayKey++ },
                        fonts = allFonts,
                        isVertical = isVertical,
                        hasExistingCaptions = captionIds.isNotEmpty(),
                        applying = applying,
                        onSetApplying = { applying = it },
                        onCreate = { script, secondsPerLine, width, height, replaceExisting, wordsPerScreen ->
                            if (applying) return@TextToVideoTab
                            applying = true
                            scope.launch {
                                val res = createTypographyVideoFromScript(
                                    context = context,
                                    vm = vm,
                                    script = script,
                                    secondsPerLine = secondsPerLine,
                                    config = config.copy(align = "center", wordReveal = false, wordsPerScreen = wordsPerScreen),
                                    vertical = height >= width,
                                    replaceExisting = replaceExisting,
                                    wordsPerScreen = wordsPerScreen,
                                ).onSuccess {
                                    if (width == height) setCanvasPreset(vm, 1080, 1080)
                                }
                                applying = false
                                res.onSuccess { msg ->
                                    vm.message = msg
                                    vm.panel = null
                                }.onFailure { err ->
                                    vm.message = err.message ?: "Failed to create typography video"
                                }
                            }
                        },
                    )
                }
            }

            // Bottom Action Bar (hidden on Text→Video tab which has its own generate button)
            if (tab != 3) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(1.dp, Color(0xFFEDE4DA))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (captionIds.isEmpty()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFF3ECE4))
                            .clickable(enabled = !applying) { vm.panel = Panel.Captions },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Auto Captions", style = Type.BodyStrong.copy(color = Color(0xFF1B1620), fontSize = 14.sp))
                    }
                    Box(
                        Modifier
                            .weight(1.4f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFD61334))
                            .clickable(enabled = !applying) { applyNow(createSampleIfEmpty = true, closeAfter = true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (applying) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Create Typography Video", style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp))
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFD61334))
                            .clickable(enabled = !applying) { applyNow(createSampleIfEmpty = false, closeAfter = false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (applying) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Apply to All (${captionIds.size})", style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp))
                        }
                    }
                    Box(
                        Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF1B1620))
                            .clickable(enabled = !applying) { applyNow(createSampleIfEmpty = false, closeAfter = true) }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Done", style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp))
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SmallStageButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF2B252B)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, Color.White, size = 15.dp, description = label)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = Type.Tiny.copy(color = Color(0xFFD7CFD4), fontSize = 9.sp))
    }
}

@Composable
private fun QuickToolPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (accent) Color(0xFFD61334) else Color(0xFFF6F0E8))
            .border(1.dp, if (accent) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Glyph(icon, if (accent) Color.White else Color(0xFF1B1620), size = 14.dp)
        Text(
            label,
            style = Type.Tiny.copy(
                color = if (accent) Color.White else Color(0xFF1B1620),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            ),
            maxLines = 1,
        )
    }
}

/** Tab 0: Style Store matching screenshots 1–7 (unique fonts, procedural artwork, descriptions, Use buttons). */
@Composable
private fun StyleStoreThemesTab(
    category: String,
    onCategory: (String) -> Unit,
    selectedName: String,
    fonts: Map<String, FontFamily?>,
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    onUseTheme: (TypographyTheme) -> Unit,
    onSelectPreview: (TypographyTheme) -> Unit,
) {
    val shown = remember(category) {
        if (category == "All") TYPOGRAPHY_THEMES else TYPOGRAPHY_THEMES.filter { it.category == category }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Category chips matching screenshots
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TYPOGRAPHY_CATEGORIES.forEach { cat ->
                val on = cat == category
                val emoji = when (cat) {
                    "All" -> "✨ "
                    "Love" -> "❤️ "
                    "Shaadi" -> "💍 "
                    "Sad" -> "💔 "
                    "Motivation" -> "🔥 "
                    "Bhakti" -> "🙏 "
                    "Birthday" -> "🎉 "
                    "Festival" -> "🪔 "
                    "Business" -> "💼 "
                    else -> ""
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(30.dp))
                        .clickable { onCategory(cat) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        "$emoji$cat",
                        style = Type.Small.copy(color = if (on) Color.White else Color(0xFF2B2225), fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        // Video background & layout switches
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val wordsLabel = if (config.wordsPerScreen == 0) "Words: All" else "Words: ${config.wordsPerScreen}"
            LightTogglePill(wordsLabel, config.wordsPerScreen > 0) {
                val nextW = when (config.wordsPerScreen) {
                    3 -> 4
                    4 -> 0
                    else -> 3
                }
                onConfig(config.copy(wordsPerScreen = nextW))
            }
            LightTogglePill("Theme BG", config.applyThemeBg) { onConfig(config.copy(applyThemeBg = it)) }
            LightTogglePill("Cover Video", config.fullBackdrop) { onConfig(config.copy(fullBackdrop = it, applyThemeBg = if (it) true else config.applyThemeBg)) }
            LightTogglePill("Big Word 3-Line", config.bigWordLayout) { onConfig(config.copy(bigWordLayout = it)) }
            LightTogglePill("Word Reveal", config.wordReveal) { onConfig(config.copy(wordReveal = it)) }
        }

        Spacer(Modifier.height(6.dp))

        // 3-column Style Store grid (exact look of attached screenshots!)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            shown.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    .then(
                                        if (on) Modifier.border(2.5.dp, Color(0xFFD61334), RoundedCornerShape(12.dp))
                                        else Modifier.border(1.dp, Color(0x22000000), RoundedCornerShape(12.dp)),
                                    )
                                    .clickable { onSelectPreview(theme) },
                            )
                            Text(
                                theme.name,
                                style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 5.dp),
                            )
                            Text(
                                theme.description,
                                style = Type.Tiny.copy(color = Color(0xFF7B6F71), fontSize = 10.sp, lineHeight = 12.sp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${theme.fontFamily.substringBefore(" ")} · ${theme.animation}",
                                style = Type.Tiny.copy(color = Color(0xFF9C1B38), fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp, bottom = 5.dp),
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (on) Color(0xFFD61334) else Color.White)
                                    .border(1.dp, Color(0xFFD61334), RoundedCornerShape(16.dp))
                                    .clickable { onUseTheme(theme) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (on) "Using" else "Use",
                                    style = Type.Tiny.copy(color = if (on) Color.White else Color(0xFFD61334), fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Tab 1: Complete Font picker (36 fonts + custom TTF), Background Remove / Color / Artwork, Text Box Remove / Color, 14 Animations. */
@Composable
private fun FontAndBackgroundTab(
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    fonts: Map<String, FontFamily?>,
    onImportFont: () -> Unit,
    onRemoveVideoBg: () -> Unit,
    onRemoveTextPlate: () -> Unit,
    bgPhotoCallback: (android.net.Uri) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Video Background Remove, Gallery Photo & Color Change section
        val bgGalleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                onRemoveVideoBg()
                onConfig(config.copy(applyThemeBg = false, fullBackdrop = false))
                // Set user's chosen photo as the canvas background in Cutting Master!
                bgPhotoCallback(uri)
            }
        }
        SectionTitle("Video Background")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (!config.applyThemeBg) Color(0xFF1B1620) else Color.White)
                    .border(1.dp, Color(0xFFD61334), RoundedCornerShape(12.dp))
                    .clickable(onClick = onRemoveVideoBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (!config.applyThemeBg) "✓ Main Video" else "Remove BG",
                    style = Type.Tiny.copy(color = if (!config.applyThemeBg) Color.White else Color(0xFFD61334), fontWeight = FontWeight.Bold),
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (config.applyThemeBg) Color(0xFFD61334) else Color.White)
                    .border(1.dp, Color(0xFFD61334), RoundedCornerShape(12.dp))
                    .clickable { onConfig(config.copy(applyThemeBg = true, fullBackdrop = true)) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Theme BG",
                    style = Type.Tiny.copy(color = if (config.applyThemeBg) Color.White else Color(0xFFD61334), fontWeight = FontWeight.Bold),
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFF1B1620), RoundedCornerShape(12.dp))
                    .clickable { bgGalleryPicker.launch(arrayOf("image/*")) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+ Photo BG", style = Type.Tiny.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
            }
        }
        Text("Background Color 1 (Center)", style = Type.Tiny.copy(color = Color(0xFF6B5E5E)))
        LightColorRow(TYPO_BG_SWATCHES, config.bg1, showRemove = false, onRemove = {}) {
            onConfig(config.copy(bg1 = it, applyThemeBg = true, fullBackdrop = true))
        }
        Text("Background Color 2 (Outer)", style = Type.Tiny.copy(color = Color(0xFF6B5E5E)))
        LightColorRow(TYPO_BG_SWATCHES, config.bg2, showRemove = false, onRemove = {}) {
            onConfig(config.copy(bg2 = it, applyThemeBg = true, fullBackdrop = true))
        }

        SectionTitle("Background Design Artwork")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPOGRAPHY_ART_STYLES.forEach { (key, label) ->
                val on = config.artStyle == key
                Box(
                    Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(18.dp))
                        .clickable { onConfig(config.copy(artStyle = key, applyThemeBg = true, fullBackdrop = true)) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = Type.Tiny.copy(color = if (on) Color.White else Color(0xFF2B2225), fontWeight = FontWeight.SemiBold))
                }
            }
        }

        // Text Box / Plate Background Remove & Color Change
        SectionTitle("Text Box Background (Remove / Color)")
        LightColorRow(TYPO_ACCENT_SWATCHES, config.plateColor, showRemove = true, onRemove = onRemoveTextPlate) {
            onConfig(config.copy(plateColor = it, highlight = "box"))
        }
        if (config.plateColor.isNotBlank() || config.highlight == "box") {
            LightSlider("Box Radius", config.bgRadius, 0f..0.06f, "%.3f".format(config.bgRadius)) {
                onConfig(config.copy(bgRadius = it))
            }
            LightSlider("Box Padding X", config.bgPaddingX, 0f..0.08f, "%.3f".format(config.bgPaddingX)) {
                onConfig(config.copy(bgPaddingX = it))
            }
        }

        // Fonts (Hindi + English Display/Serif/Script/Bold)
        SectionTitle("Hindi / Devanagari Fonts")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(1.5.dp, Color(0xFFD61334), RoundedCornerShape(10.dp))
                    .clickable(onClick = onImportFont)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("+ Import TTF", style = Type.Small.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold))
            }
            TYPOGRAPHY_FONTS.forEach { font ->
                val on = config.fontFamily.equals(font.family, ignoreCase = true)
                Box(
                    Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                        .clickable { onConfig(config.copy(fontFamily = font.family, fontWeight = font.defaultWeight)) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(font.family, fontFamily = fonts[font.family], fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else Color(0xFF1B1620))
                }
            }
        }

        SectionTitle("Display, Serif, Script & Poster Fonts")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FONTS.forEach { fam ->
                val on = config.fontFamily.equals(fam, ignoreCase = true)
                Box(
                    Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                        .clickable { onConfig(config.copy(fontFamily = fam)) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(fam, fontFamily = fonts[fam], fontSize = 13.sp, color = if (on) Color.White else Color(0xFF1B1620), maxLines = 1)
                }
            }
        }

        SectionTitle("Highlight Style")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPOGRAPHY_HIGHLIGHTS.forEach { (key, label) ->
                val on = config.highlight == key
                Box(
                    Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                        .clickable {
                            onConfig(
                                config.copy(
                                    highlight = key,
                                    plateColor = if (key == "box") config.plateColor.ifBlank { config.accentColor } else "",
                                ),
                            )
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = Type.Small.copy(color = if (on) Color.White else Color(0xFF2B2225), fontWeight = if (on) FontWeight.Bold else FontWeight.Medium))
                }
            }
        }

        SectionTitle("Animation Style (${TYPOGRAPHY_ANIMATIONS.size})")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPOGRAPHY_ANIMATIONS.forEach { anim ->
                val on = config.animation == anim
                Box(
                    Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(18.dp))
                        .clickable { onConfig(config.copy(animation = anim)) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(anim.replaceFirstChar { it.uppercase() }, style = Type.Tiny.copy(color = if (on) Color.White else Color(0xFF2B2225), fontWeight = FontWeight.SemiBold))
                }
            }
        }

        SectionTitle("Text Color")
        LightColorRow(TYPO_ACCENT_SWATCHES, config.textColor, showRemove = false, onRemove = {}) { onConfig(config.copy(textColor = it)) }

        SectionTitle("Accent / Big Word Color")
        LightColorRow(TYPO_ACCENT_SWATCHES, config.accentColor, showRemove = false, onRemove = {}) { onConfig(config.copy(accentColor = it)) }

        SectionTitle("Extra Decor Emoji Particles")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPOGRAPHY_DECORS.forEach { d ->
                val on = config.decor == d
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (on) Color(0xFFD61334) else Color.White)
                        .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), CircleShape)
                        .clickable { onConfig(config.copy(decor = d, applyThemeBg = true)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (d.isEmpty()) "Off" else d, fontSize = if (d.isEmpty()) 10.sp else 17.sp, color = if (on) Color.White else Color(0xFF2B2225))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

/** Tab 2: Alfaaz-style "Tap a word to change just that word" editor + full global text controls (matching screenshot 8!). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerWordEditTab(
    vm: EditorViewModel,
    captionIds: List<String>,
    activeClipId: String?,
    onActiveClip: (String) -> Unit,
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    onOpenFullStyle: (String) -> Unit,
) {
    val activeId = activeClipId ?: captionIds.firstOrNull()
    val clipJson = remember(activeId, vm.timeline?.revision) { activeId?.let { vm.clipJson(it) } }
    val textObj = remember(clipJson) { clipJson?.optJSONObject("text") ?: JSONObject() }
    val content = textObj.optString("content")
    val words = remember(content) { Regex("\\S+").findAll(content).map { it.value }.toList() }

    // -1 = All words in caption; >=0 = specific word index
    var selectedWordIdx by remember(activeId, words.size) { mutableIntStateOf(-1) }
    var draft by remember(activeId, selectedWordIdx, content) {
        mutableStateOf(if (selectedWordIdx in words.indices) words[selectedWordIdx] else content)
    }
    var wordScale by remember(activeId, selectedWordIdx) { mutableFloatStateOf(1.3f) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Quick action icons (matching screenshot 8 toolbar: Add Line, Remove, Full Style)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightActionButton(LucideIcons.Plus, "Add Line", Modifier.weight(1f)) {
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
                        onActiveClip(created)
                        applyBatch(JSONArray().put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", nextIds)).toString())
                    } else {
                        v
                    }
                }
            }
            if (activeId != null) {
                LightActionButton(LucideIcons.Sparkles, "Full Style", Modifier.weight(1f)) {
                    vm.selected = activeId
                    onOpenFullStyle(activeId)
                }
                LightActionButton(LucideIcons.Trash, "Remove", Modifier.weight(1f)) {
                    val rest = JSONArray(captionIds.filter { it != activeId })
                    vm.edit {
                        delete(listOf(activeId))
                        applyBatch(JSONArray().put(JSONObject().put("op", "setTimelineExtra").put("key", "capcraftCaptions").put("value", rest)).toString())
                    }
                }
            }
        }

        if (activeId != null) {
            // Caption selector strip
            if (captionIds.size > 1) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    captionIds.forEachIndexed { idx, id ->
                        val c = vm.clip(id)
                        val on = id == activeId
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) Color(0xFF1B1620) else Color.White)
                                .border(1.dp, if (on) Color(0xFF1B1620) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                                .clickable { onActiveClip(id); vm.selected = id; c?.let { vm.scrub(it.startUs) } }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                "#${idx + 1} ${c?.let { clock(it.startUs) } ?: ""}",
                                style = Type.Tiny.copy(color = if (on) Color.White else Color(0xFF33292C), fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            // Inline edit box + Save button (exact layout of screenshot 8!)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = Type.Body.copy(color = Color(0xFF1B1620), fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(Color(0xFFD61334)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE5DCD1), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
                Box(
                    Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFFD61334))
                        .clickable {
                            if (selectedWordIdx in words.indices) {
                                replaceWordInCaption(vm, activeId, selectedWordIdx, draft.trim().ifEmpty { words[selectedWordIdx] })
                            } else {
                                vm.patch(activeId, JSONObject().put("text", JSONObject(textObj.toString()).put("content", draft)), gesture = "edit-caption")
                            }
                            vm.message = "Saved"
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Save", style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp))
                }
            }

            // "Tap a word to change just that word" chips (matching screenshot 8!)
            Text("Tap a word to change just that word", style = Type.Small.copy(color = Color(0xFF6B5E5E)))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val allOn = selectedWordIdx == -1
                WordChip("All", allOn) { selectedWordIdx = -1 }
                words.forEachIndexed { idx, w ->
                    WordChip(w, selectedWordIdx == idx) { selectedWordIdx = idx }
                }
            }

            // Per-word or All text color
            val scopeLabel = if (selectedWordIdx in words.indices) "\"${words[selectedWordIdx]}\"" else "All words"
            SectionTitle("Text colour · $scopeLabel")
            LightColorRow(
                swatches = TYPO_ACCENT_SWATCHES,
                selectedHex = if (selectedWordIdx == -1) config.textColor else "",
                showRemove = true,
                onRemove = {
                    if (selectedWordIdx in words.indices) {
                        applyWordStyleRun(vm, activeId, selectedWordIdx, clear = true)
                    } else {
                        onConfig(config.copy(textColor = "#ffffff"))
                    }
                },
            ) { hex ->
                if (selectedWordIdx in words.indices) {
                    applyWordStyleRun(vm, activeId, selectedWordIdx, colorHex = hex)
                } else {
                    onConfig(config.copy(textColor = hex))
                    vm.patch(activeId, JSONObject().put("text", JSONObject(textObj.toString()).put("color", hex)), gesture = "all-color")
                }
            }

            // Per-word style toggles & scale slider
            if (selectedWordIdx in words.indices) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LightToggleChip("B", false, Modifier.weight(1f)) {
                        applyWordStyleRun(vm, activeId, selectedWordIdx, fontWeight = 900)
                    }
                    LightToggleChip("I", false, Modifier.weight(1f)) {
                        applyWordStyleRun(vm, activeId, selectedWordIdx, italic = true)
                    }
                    LightToggleChip("U", false, Modifier.weight(1f)) {
                        applyWordStyleRun(vm, activeId, selectedWordIdx, underline = true)
                    }
                    LightToggleChip("S", false, Modifier.weight(1f)) {
                        applyWordStyleRun(vm, activeId, selectedWordIdx, strikethrough = true)
                    }
                    LightToggleChip("Reset", false, Modifier.weight(1.3f)) {
                        applyWordStyleRun(vm, activeId, selectedWordIdx, clear = true)
                    }
                }
                LightSlider("Word Size ($scopeLabel)", wordScale, 0.6f..2.4f, "%.2fx".format(wordScale)) { v ->
                    wordScale = v
                    applyWordStyleRun(vm, activeId, selectedWordIdx, fontScale = v.toDouble())
                }
            }
        } else {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.dp, Color(0xFFE5DCD1), RoundedCornerShape(14.dp)).padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("No captions yet. Tap \"+ Add Line\" above or \"Create Typography Video\" below.", style = Type.Small.copy(color = Color(0xFF6B5E5E)), textAlign = TextAlign.Center)
            }
        }

        // Global Formatting (All Captions)
        SectionTitle("All Captions Formatting")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightToggleChip("B", config.fontWeight >= 700, Modifier.weight(1f)) {
                onConfig(config.copy(fontWeight = if (config.fontWeight >= 700) 400 else 800))
            }
            LightToggleChip("I", config.italic, Modifier.weight(1f)) { onConfig(config.copy(italic = !config.italic)) }
            LightToggleChip("U", config.underline, Modifier.weight(1f)) { onConfig(config.copy(underline = !config.underline)) }
            LightToggleChip("S", config.strikethrough, Modifier.weight(1f)) { onConfig(config.copy(strikethrough = !config.strikethrough)) }
            LightToggleChip("Shadow", config.shadow, Modifier.weight(1.4f)) { onConfig(config.copy(shadow = !config.shadow)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("left" to "Left", "center" to "Center", "right" to "Right").forEach { (a, label) ->
                LightToggleChip(label, config.align == a, Modifier.weight(1f)) { onConfig(config.copy(align = a)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Aa", 1 to "AA", 2 to "aa", 3 to "Title").forEach { (m, label) ->
                LightToggleChip(label, config.caseMode == m, Modifier.weight(1f)) { onConfig(config.copy(caseMode = m)) }
            }
        }

        LightSlider("Font Size", config.fontSize, 0.03f..0.14f, "${(config.fontSize * 1000).roundToInt()}") {
            onConfig(config.copy(fontSize = it))
        }
        LightSlider("Line Height", config.lineHeight, 0.85f..2.2f, "%.2fx".format(config.lineHeight)) {
            onConfig(config.copy(lineHeight = it))
        }
        LightSlider("Letter Spacing", config.tracking, -0.005f..0.03f, "%.3f".format(config.tracking)) {
            onConfig(config.copy(tracking = it))
        }
        LightSlider("Outline Width", config.strokeWidth, 0f..0.015f, "%.3f".format(config.strokeWidth)) {
            onConfig(config.copy(strokeWidth = it))
        }
        if (config.strokeWidth > 0.0005f) {
            LightColorRow(TYPO_ACCENT_SWATCHES, config.strokeColor, showRemove = true, onRemove = { onConfig(config.copy(strokeWidth = 0f)) }) {
                onConfig(config.copy(strokeColor = it))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Tab 3: Text to Typography Video — chunks script into 3–4 centered words with real synced Voiceover Audio or silent timer. */
@Composable
private fun TextToVideoTab(
    vm: EditorViewModel,
    config: TypographyConfig,
    onConfig: (TypographyConfig) -> Unit,
    fonts: Map<String, FontFamily?>,
    isVertical: Boolean,
    hasExistingCaptions: Boolean,
    applying: Boolean,
    onSetApplying: (Boolean) -> Unit,
    onCreate: (script: String, secondsPerLine: Float, width: Int, height: Int, replaceExisting: Boolean, wordsPerScreen: Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var script by remember { mutableStateOf("") }
    var secondsPerLine by remember { mutableFloatStateOf(2.5f) }
    var wordsPerScreen by remember { mutableIntStateOf(if (config.wordsPerScreen in listOf(0, 3, 4)) config.wordsPerScreen else 4) }
    var sizeMode by remember(isVertical) { mutableIntStateOf(if (isVertical) 0 else 2) } // 0=9:16, 1=1:1, 2=16:9
    var replaceExisting by remember { mutableStateOf(true) }

    // Real Voiceover Audio (Kokoro TTS) so text AND its spoken audio appear together on the timeline!
    var voiceoverOn by remember { mutableStateOf(true) }
    var model by remember { mutableStateOf<SpeechModel?>(null) }
    var voiceList by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selectedVoiceId by remember { mutableStateOf<Int?>(null) }
    var refreshModels by remember { mutableIntStateOf(0) }
    var afterDownload by remember { mutableStateOf(false) }
    var ttsJob by remember { mutableStateOf<Pair<String, Float>?>(null) }

    LaunchedEffect(refreshModels) {
        withContext(Threads.thumbnails) {
            runCatching {
                voiceModels().sortedBy { m -> if (m.id.contains("kokoro-int8")) 0 else if (m.id.contains("kokoro")) 1 else 2 }.firstOrNull()
            }.getOrNull() to runCatching { voices().filter { !it.name.contains("clone", ignoreCase = true) } }.getOrDefault(emptyList())
        }.let { (m, v) ->
            model = m
            voiceList = v.filter { m == null || it.family == m.family }.take(24)
            if (selectedVoiceId == null) selectedVoiceId = voiceList.firstOrNull()?.id
        }
    }
    DisposableEffect(Unit) { onDispose { if (ttsJob != null) runCatching { cancelSpeech() } } }

    val chunks = remember(script, wordsPerScreen) { splitIntoWordChunks(script, wordsPerScreen) }
    val wordCount = remember(script) { Regex("\\S+").findAll(script).count() }

    val hindiExample = "अंदर की आग जगाओ\nमेहनत कभी हारती नहीं\nसपने बड़े रखो\nजीत तुम्हारी होगी"
    val englishExample = "Keep moving forward today\nDream big every day\nHard work always pays\nYour time is now"

    val dims = when (sizeMode) {
        1 -> 1080 to 1080
        2 -> 1920 to 1080
        else -> 1080 to 1920
    }

    fun makeSpeechListener(onFetched: () -> Unit): SpeechListener = object : SpeechListener {
        override fun onProgress(fraction: Float, stage: String) {
            scope.launch(Dispatchers.Main) {
                ttsJob = when (stage) {
                    "download" -> "Downloading voice"
                    "unpack" -> "Unpacking voice"
                    "load" -> "Loading voice"
                    else -> "Generating audio + text"
                } to fraction
            }
        }

        override fun onDone(result: TimelineView?) {
            scope.launch(Dispatchers.Main) {
                if (result != null) {
                    vm.applyView(result)
                    setCanvasPreset(vm, dims.first, dims.second)
                    val styled = config.copy(
                        align = "center",
                        wordReveal = false,
                        wordsPerScreen = wordsPerScreen,
                    )
                    applyTypographyTheme(context, vm, styled, createSampleIfEmpty = false)
                        .onSuccess {
                            ttsJob = null
                            onSetApplying(false)
                            vm.message = "Created ${chunks.size}-screen video with synced audio!"
                            vm.panel = null
                        }
                        .onFailure { err ->
                            ttsJob = null
                            onSetApplying(false)
                            vm.message = err.message ?: "Style apply failed"
                        }
                } else {
                    onFetched()
                }
            }
        }

        override fun onFailed(message: String) {
            scope.launch(Dispatchers.Main) {
                ttsJob = null
                onSetApplying(false)
                vm.message = message
            }
        }
    }

    fun generateWithVoice() {
        val s = vm.session ?: return
        val m = model
        val v = selectedVoiceId
        if (!voiceoverOn || m == null || v == null || chunks.isEmpty()) {
            onCreate(script, secondsPerLine, dims.first, dims.second, replaceExisting, wordsPerScreen)
            return
        }
        val chunkedScript = chunks.joinToString("\n")
        if (!m.downloaded) {
            afterDownload = true
            onSetApplying(true)
            ttsJob = "Downloading voice" to 0f
            runCatching {
                downloadSpeechModel(m.id, m.family, makeSpeechListener {
                    refreshModels++
                })
            }.onFailure {
                ttsJob = null
                afterDownload = false
                onSetApplying(false)
                vm.message = it.userMessage
            }
            return
        }
        onSetApplying(true)
        ttsJob = "Generating audio + text" to 0f
        scope.launch(Threads.commands) {
            runCatching {
                val startAt = if (replaceExisting) {
                    val oldIds = timelineCaptionIds(vm)
                    if (oldIds.isNotEmpty()) {
                        runCatching { s.delete(oldIds) }
                    }
                    0L
                } else {
                    s.view().durationUs.coerceAtLeast(0L)
                }
                s.enterCaptionsSpoken(chunkedScript, startAt, m.id, v, makeSpeechListener { refreshModels++ })
            }.onFailure { e ->
                launch(Dispatchers.Main) {
                    ttsJob = null
                    onSetApplying(false)
                    vm.message = e.userMessage
                }
            }
        }
    }

    LaunchedEffect(model, selectedVoiceId) {
        if (afterDownload && model?.downloaded == true && selectedVoiceId != null) {
            afterDownload = false
            generateWithVoice()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Your script")
            Spacer(Modifier.weight(1f))
            Text(
                if (voiceoverOn) "$wordCount words · ${chunks.size} screens · Audio ON"
                else "$wordCount words · ${chunks.size} screens · ~%.0fs".format(chunks.size * secondsPerLine),
                style = Type.Tiny.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold),
            )
        }

        // Script input box with Paste, Clear & char count
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(1.5.dp, Color(0xFF1B1620), RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(106.dp)) {
                if (script.isEmpty()) {
                    Text(
                        "Type or paste your script here.\nHar 3–4 words center me show honge — audio ke saath exact same time!",
                        style = Type.Small.copy(color = Color(0xFF9C8E8E), lineHeight = 20.sp),
                    )
                }
                BasicTextField(
                    value = script,
                    onValueChange = { script = it.take(4000) },
                    textStyle = Type.Body.copy(color = Color(0xFF1B1620), fontSize = 14.sp, lineHeight = 20.sp),
                    cursorBrush = SolidColor(Color(0xFFD61334)),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFF6EFE6))
                        .clickable {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (pasted.isNotBlank()) {
                                script = (if (script.isBlank()) pasted else "$script\n$pasted").take(4000)
                                vm.message = "Pasted from clipboard"
                            } else {
                                vm.message = "Clipboard is empty"
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Glyph(LucideIcons.FileText, Color(0xFFD61334), size = 13.dp)
                    Text("Paste", style = Type.Tiny.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                }
                if (script.isNotEmpty()) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFF6EFE6))
                            .clickable { script = "" }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("× Clear", style = Type.Tiny.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("${script.length} / 4000", style = Type.Tiny.copy(color = Color(0xFF8C7E7E)))
            }
        }

        // Quick example chips + switch to Audio→Video
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightTogglePill("Hindi Example", false) { script = hindiExample }
            LightTogglePill("English Example", false) { script = englishExample }
            LightTogglePill("🎤 Audio→Video", false) { vm.panel = Panel.AudioToVideo }
        }

        // Words per screen (3 or 4 words centered!)
        SectionTitle("Words per Screen (Centered)")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3 to "3 Words", 4 to "4 Words", 0 to "Full Line").forEach { (count, label) ->
                val on = wordsPerScreen == count
                LightToggleChip(label, on, Modifier.weight(1f)) {
                    wordsPerScreen = count
                    onConfig(config.copy(wordsPerScreen = count))
                }
            }
        }
        if (chunks.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chunks.take(6).forEachIndexed { idx, c ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFDE8EB))
                            .border(1.dp, Color(0xFFFFC2CA), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text("${idx + 1}. $c", style = Type.Tiny.copy(color = Color(0xFF8C1125), fontWeight = FontWeight.SemiBold, fontSize = 10.sp))
                    }
                }
            }
        }

        // Audio / Voiceover toggle (Text + Synced Audio!)
        SectionTitle("Text + Audio Sync")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightToggleChip("🔊 Voiceover Audio", voiceoverOn, Modifier.weight(1.2f)) { voiceoverOn = true }
            LightToggleChip("Silent Timer", !voiceoverOn, Modifier.weight(1f)) { voiceoverOn = false }
        }
        if (voiceoverOn) {
            val modelInfo = model?.let {
                if (it.downloaded) "Voice ready offline"
                else "One-time download · %.0f MB".format(it.sizeBytes.toLong() / 1_048_576.0)
            } ?: "Loading voices..."
            Text(
                "$modelInfo · Kokoro works best for English/Roman text (for Hindi voice, use Audio→Video).",
                style = Type.Tiny.copy(color = Color(0xFF6B5E5E), fontSize = 10.sp, lineHeight = 14.sp),
            )
            if (voiceList.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    voiceList.forEach { v ->
                        val on = selectedVoiceId == v.id
                        val niceName = v.name.split('_').last().replaceFirstChar { it.uppercase() }
                        Box(
                            Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) Color(0xFF1B1620) else Color.White)
                                .border(1.dp, if (on) Color(0xFF1B1620) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                                .clickable(enabled = ttsJob == null) { selectedVoiceId = v.id }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(niceName, style = Type.Tiny.copy(color = if (on) Color.White else Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        } else {
            LightSlider("Duration per Screen", secondsPerLine, 1.2f..6.0f, "%.1fs".format(secondsPerLine)) {
                secondsPerLine = it
            }
        }

        // Video size: Reels 9:16 | Square 1:1 | YouTube 16:9
        SectionTitle("Video size")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Reels\n9:16", "Square\n1:1", "YouTube\n16:9").forEachIndexed { idx, label ->
                val on = sizeMode == idx
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (on) Color(0xFFFDE8EB) else Color.White)
                        .border(if (on) 1.5.dp else 1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(12.dp))
                        .clickable { sizeMode = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = Type.Small.copy(color = if (on) Color(0xFFD61334) else Color(0xFF1B1620), fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Quick Theme Strip
        SectionTitle("Pick Style Theme")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPOGRAPHY_THEMES.take(20).forEach { theme ->
                val on = config.themeName == theme.name
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TypographyPreviewCard(
                        config = TypographyConfig.fromTheme(theme),
                        line1 = theme.line1,
                        bigWord = theme.bigWord,
                        line3 = theme.line3,
                        fontFamily = fonts[theme.fontFamily],
                        replayKey = 0,
                        animated = false,
                        modifier = Modifier
                            .size(width = 56.dp, height = 92.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (on) Modifier.border(2.5.dp, Color(0xFFD61334), RoundedCornerShape(8.dp))
                                else Modifier.border(1.dp, Color(0x22000000), RoundedCornerShape(8.dp)),
                            )
                            .clickable {
                                onConfig(
                                    TypographyConfig.fromTheme(theme).copy(
                                        align = "center",
                                        wordReveal = false,
                                        wordsPerScreen = wordsPerScreen,
                                        applyThemeBg = config.applyThemeBg,
                                        fullBackdrop = config.fullBackdrop,
                                        bigWordLayout = config.bigWordLayout,
                                    ),
                                )
                            },
                    )
                    Text(
                        theme.name.substringBefore(" "),
                        style = Type.Tiny.copy(color = if (on) Color(0xFFD61334) else Color(0xFF4A4040), fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, fontSize = 9.sp),
                        maxLines = 1,
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightToggleChip("Theme BG", config.applyThemeBg, Modifier.weight(1f)) {
                onConfig(config.copy(applyThemeBg = true, fullBackdrop = true))
            }
            LightToggleChip("No BG (Main Video)", !config.applyThemeBg, Modifier.weight(1f)) {
                onConfig(config.copy(applyThemeBg = false, fullBackdrop = false))
            }
        }
        if (hasExistingCaptions) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LightToggleChip("Replace Captions", replaceExisting, Modifier.weight(1f)) { replaceExisting = true }
                LightToggleChip("Append After", !replaceExisting, Modifier.weight(1f)) { replaceExisting = false }
            }
        }

        // TTS progress bar if active
        ttsJob?.let { (label, fraction) ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$label · ${(fraction * 100).toInt()}%", style = Type.Small.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                    Text(
                        "Cancel",
                        style = Type.Tiny.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold),
                        modifier = Modifier.clickable {
                            runCatching { cancelSpeech() }
                            ttsJob = null
                            afterDownload = false
                            onSetApplying(false)
                        }.padding(4.dp),
                    )
                }
                LinearProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = Color(0xFFD61334),
                    trackColor = Color(0xFFE5DCD1),
                )
            }
        }

        // Generate button
        val busy = applying || ttsJob != null
        val ready = chunks.isNotEmpty() && !busy
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (ready) Color(0xFFD61334) else Color(0xFFE5DCD1))
                .clickable(enabled = ready) { generateWithVoice() },
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text(
                    when {
                        chunks.isEmpty() -> "Type text above to create video"
                        voiceoverOn && model != null && !model!!.downloaded -> "Download Voice & Make ${chunks.size}-Screen Video →"
                        voiceoverOn -> "Make ${chunks.size}-Screen Video + Audio →"
                        else -> "Make ${chunks.size}-Screen Video →"
                    },
                    style = Type.BodyStrong.copy(color = if (ready) Color.White else Color(0xFF8C7E7E), fontSize = 14.sp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Live kinetic card rendering exact procedural artwork OR the main video frame, with smart auto-fit text sizing. */
@Composable
fun TypographyPreviewCard(
    config: TypographyConfig,
    line1: String,
    bigWord: String,
    line3: String,
    fontFamily: FontFamily?,
    replayKey: Int,
    animated: Boolean,
    backdropBitmap: Bitmap? = null,
    modifier: Modifier = Modifier,
) {
    val bg1 = parseColor(config.bg1, Color(0xFF3A1404))
    val textColor = parseColor(config.textColor, Color.White)
    val accentColor = parseColor(config.accentColor, Color(0xFFFF7A1A))
    val strokeColor = parseColor(config.strokeColor, Color.Black)

    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(replayKey, config.animation, animated) {
        if (!animated) {
            progress.snapTo(1f)
        } else {
            while (true) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 1250, easing = LinearEasing))
                delay(3000)
            }
        }
    }

    val phaseTransition = rememberInfiniteTransition(label = "art-phase")
    val artPhase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    BoxWithConstraints(modifier.clipToBounds()) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val cardW = maxWidth.value
        val cardH = maxHeight.value
        val isWide = wPx > hPx
        val baseUnit = if (isWide) cardH * 0.58f else cardW

        // Smart responsive font fitting so long lines NEVER overflow or clip outside the preview card!
        val l1Len = line1.length.coerceAtLeast(1)
        val bigLen = bigWord.length.coerceAtLeast(1)
        val l3Len = line3.length.coerceAtLeast(1)
        val sideMaxLen = maxOf(l1Len, l3Len)
        val sideScale = when {
            sideMaxLen > 24 -> 0.58f
            sideMaxLen > 16 -> 0.72f
            sideMaxLen > 11 -> 0.86f
            else -> 1.0f
        }
        val bigScale = when {
            bigLen > 16 -> 0.48f
            bigLen > 11 -> 0.62f
            bigLen > 7 -> 0.78f
            else -> 1.0f
        }
        val smallSp = (baseUnit * 0.088f * sideScale).coerceIn(6f, 15f).sp
        val bigSp = (baseUnit * 0.165f * bigScale).coerceIn(9f, 26f).sp

        // Background layer: Main Video frame when BG removed, else procedural theme artwork
        if (!config.applyThemeBg && backdropBitmap != null) {
            Image(
                bitmap = backdropBitmap.asImageBitmap(),
                contentDescription = "Main video",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle dim scrim so typography text pops sharply over any main video frame
            Box(Modifier.fillMaxSize().background(Color(0x33000000)))
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas { c ->
                    if (!config.applyThemeBg) {
                        // Subtle dark checkerboard when no main video frame exists yet
                        val cell = 14f
                        val light = android.graphics.Paint().apply { color = 0xFF3A3A3E.toInt() }
                        val dark = android.graphics.Paint().apply { color = 0xFF2B2B2E.toInt() }
                        var y = 0f; var row = 0
                        while (y < size.height) {
                            var x = 0f; var col = 0
                            while (x < size.width) {
                                c.nativeCanvas.drawRect(x, y, x + cell, y + cell, if ((row + col) % 2 == 0) light else dark)
                                x += cell; col++
                            }
                            y += cell; row++
                        }
                    } else {
                        drawTypographyArtwork(
                            canvas = c.nativeCanvas,
                            w = size.width,
                            h = size.height,
                            bg1Hex = config.bg1,
                            bg2Hex = config.bg2,
                            accentHex = config.accentColor,
                            artStyle = config.artStyle,
                            decor = config.decor,
                            phase = if (animated) artPhase else 0f,
                        )
                    }
                }
            }
        }

        val p = progress.value
        val animMod = Modifier.graphicsLayer {
            when (config.animation) {
                "fade" -> alpha = (0.75f + 0.25f * p).coerceIn(0f, 1f)
                "up" -> { alpha = (0.85f + 0.15f * p).coerceIn(0f, 1f); translationY = (1f - p) * hPx * 0.10f }
                "pop" -> {
                    alpha = 1f
                    val s = if (p < 0.6f) 0.78f + (p / 0.6f) * 0.34f else 1.12f - ((p - 0.6f) / 0.4f) * 0.12f
                    scaleX = s; scaleY = s
                }
                "bounce" -> {
                    alpha = 1f
                    val s = when {
                        p < 0.35f -> 0.76f + (p / 0.35f) * 0.40f
                        p < 0.60f -> 1.16f - ((p - 0.35f) / 0.25f) * 0.22f
                        p < 0.82f -> 0.94f + ((p - 0.60f) / 0.22f) * 0.09f
                        else -> 1.03f - ((p - 0.82f) / 0.18f) * 0.03f
                    }
                    scaleX = s; scaleY = s
                }
                "slide" -> { alpha = (0.85f + 0.15f * p).coerceIn(0f, 1f); translationX = -(1f - p) * wPx * 0.28f }
                "sweep" -> { alpha = (0.85f + 0.15f * p).coerceIn(0f, 1f); translationX = -(1f - p) * wPx * 0.20f; val s = 0.90f + 0.10f * p; scaleX = s; scaleY = s }
                "zoom" -> { alpha = (0.85f + 0.15f * p).coerceIn(0f, 1f); val s = 1.38f - 0.38f * p; scaleX = s; scaleY = s }
                "flip" -> { alpha = 1f; rotationX = (1f - p) * 60f }
                "drop" -> {
                    alpha = (0.85f + 0.15f * p).coerceIn(0f, 1f)
                    translationY = if (p < 0.7f) -(1f - p / 0.7f) * hPx * 0.28f else ((p - 0.7f) / 0.3f) * (1f - p) * hPx * 0.14f
                }
                "spin" -> { alpha = (0.85f + 0.15f * p).coerceIn(0f, 1f); rotationZ = -(1f - p) * 90f; val s = 0.68f + 0.32f * p; scaleX = s; scaleY = s }
                "swing" -> {
                    alpha = 1f
                    rotationZ = sin(p * Math.PI * 3.0).toFloat() * (1f - p) * 10f
                }
                "wave" -> {
                    alpha = 1f
                    translationY = sin(p * Math.PI * 2.5).toFloat() * (1f - p) * hPx * 0.06f
                }
                "blur" -> { alpha = (0.80f + 0.20f * p).coerceIn(0f, 1f); val s = 1.15f - 0.15f * p; scaleX = s; scaleY = s }
                "write", "typing", "handwrite" -> { alpha = 1f }
                "heartbeat" -> {
                    alpha = 1f
                    val s = when {
                        p < 0.25f -> 0.94f + (p / 0.25f) * 0.20f
                        p < 0.45f -> 1.14f - ((p - 0.25f) / 0.2f) * 0.16f
                        p < 0.65f -> 0.98f + ((p - 0.45f) / 0.2f) * 0.14f
                        else -> 1.12f - ((p - 0.65f) / 0.35f) * 0.12f
                    }
                    scaleX = s; scaleY = s
                }
                "neon" -> {
                    alpha = when {
                        p < 0.18f -> 0.80f + (p / 0.18f) * 0.20f
                        p < 0.28f -> 0.55f
                        p < 0.42f -> 1f
                        p < 0.52f -> 0.75f
                        else -> 1f
                    }
                }
            }
        }

        val deco = when {
            config.underline && config.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
            config.underline -> TextDecoration.Underline
            config.strikethrough -> TextDecoration.LineThrough
            else -> TextDecoration.None
        }
        val align = when (config.align) {
            "left" -> TextAlign.Start
            "right" -> TextAlign.End
            else -> TextAlign.Center
        }
        val baseStyle = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight(config.fontWeight.coerceIn(100, 900)),
            fontStyle = if (config.italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = deco,
            textAlign = align,
            color = textColor,
            lineHeight = smallSp * 1.24f,
            shadow = if (config.shadow || (!config.applyThemeBg && backdropBitmap != null)) Shadow(Color(0xCC000000), Offset(1f, 2f), 5f) else null,
        )

        val plateBg = if (config.plateColor.isNotBlank()) parseColor(config.plateColor) else Color.Transparent

        Column(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = if (cardW > 110f) 10.dp else 5.dp, vertical = 6.dp)
                .then(animMod),
            horizontalAlignment = when (config.align) {
                "left" -> Alignment.Start
                "right" -> Alignment.End
                else -> Alignment.CenterHorizontally
            },
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            if (line1.isNotBlank()) {
                Text(
                    line1,
                    modifier = Modifier.fillMaxWidth(),
                    style = baseStyle.copy(fontSize = smallSp, lineHeight = smallSp * 1.22f),
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (bigWord.isNotBlank()) {
                val bigMod = when {
                    config.highlight == "box" || config.plateColor.isNotBlank() ->
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (config.plateColor.isNotBlank()) plateBg else accentColor)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    else -> Modifier
                }
                val bigStyle = when (config.highlight) {
                    "box" -> baseStyle.copy(fontSize = bigSp, lineHeight = bigSp * 1.15f, color = if (config.plateColor.isNotBlank()) textColor else bg1, fontWeight = FontWeight.ExtraBold)
                    "glow" -> baseStyle.copy(fontSize = bigSp, lineHeight = bigSp * 1.15f, color = accentColor, fontWeight = FontWeight.ExtraBold, shadow = Shadow(accentColor, Offset.Zero, if (animated) 14f else 6f))
                    "grad" -> baseStyle.copy(fontSize = bigSp, lineHeight = bigSp * 1.15f, fontWeight = FontWeight.ExtraBold, brush = Brush.verticalGradient(listOf(Color(0xFFFFF2B0), accentColor)))
                    "underline" -> baseStyle.copy(fontSize = bigSp, lineHeight = bigSp * 1.15f, color = accentColor, textDecoration = TextDecoration.Underline)
                    "sticker" -> baseStyle.copy(fontSize = bigSp, lineHeight = bigSp * 1.15f, color = accentColor, fontWeight = FontWeight.Black)
                    else -> baseStyle.copy(fontSize = bigSp, lineHeight = bigSp * 1.15f, color = accentColor, fontWeight = FontWeight.ExtraBold)
                }
                Box(bigMod, contentAlignment = Alignment.Center) {
                    if (config.highlight == "sticker" || config.strokeWidth > 0.002f) {
                        Text(bigWord, style = bigStyle.copy(color = strokeColor, drawStyle = Stroke(width = 4f), shadow = null), maxLines = 2, softWrap = true, overflow = TextOverflow.Ellipsis)
                    }
                    Text(bigWord, style = bigStyle, maxLines = 2, softWrap = true, overflow = TextOverflow.Ellipsis)
                }
            }
            if (line3.isNotBlank()) {
                Text(
                    line3,
                    modifier = Modifier.fillMaxWidth(),
                    style = baseStyle.copy(fontSize = smallSp, lineHeight = smallSp * 1.22f),
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
}

@Composable
private fun LightTogglePill(label: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) Color(0xFF1B1620) else Color.White)
            .border(1.dp, if (on) Color(0xFF1B1620) else Color(0xFFE5DCD1), RoundedCornerShape(16.dp))
            .clickable { onToggle(!on) }
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            (if (on) "✓ " else "") + label,
            style = Type.Tiny.copy(color = if (on) Color.White else Color(0xFF4A4040), fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun LightToggleChip(label: String, on: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    Box(
        modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (on) Color(0xFFD61334) else Color.White)
            .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Type.Small.copy(color = if (on) Color.White else Color(0xFF1B1620), fontWeight = if (on) FontWeight.Bold else FontWeight.Medium))
    }
}

@Composable
private fun WordChip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) Color(0xFFD61334) else Color(0xFFEEE5DA))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = Type.Small.copy(color = if (on) Color.White else Color(0xFF2B2225), fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
private fun LightActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE5DCD1), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(icon, Color(0xFF1B1620), size = 15.dp)
        Spacer(Modifier.width(5.dp))
        Text(label, style = Type.Tiny.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun LightColorRow(
    swatches: List<String>,
    selectedHex: String,
    showRemove: Boolean,
    onRemove: () -> Unit,
    onPick: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showRemove) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, if (selectedHex.isBlank()) Color(0xFFD61334) else Color(0xFFD9D0C7), CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Text("/", color = Color(0xFFD61334), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
        swatches.forEach { hex ->
            val on = selectedHex.equals(hex, ignoreCase = true)
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(parseColor(hex))
                    .border(if (on) 3.dp else 1.dp, if (on) Color(0xFFD61334) else Color(0x33000000), CircleShape)
                    .clickable { onPick(hex) },
            )
        }
    }
}

@Composable
private fun LightSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Type.Small.copy(color = Color(0xFF1B1620)), modifier = Modifier.weight(1f))
            Text(display, style = Type.Small.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold))
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFD61334),
                activeTrackColor = Color(0xFFD61334),
                inactiveTrackColor = Color(0xFFE5DCD1),
            ),
        )
    }
}
