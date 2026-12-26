package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.artcraftandroid.capcraft.core.SpeechListener
import io.github.artcraftandroid.capcraft.core.SpeechModel
import io.github.artcraftandroid.capcraft.core.TimelineView
import io.github.artcraftandroid.capcraft.core.captionModels
import io.github.artcraftandroid.capcraft.core.cancelSpeech
import io.github.artcraftandroid.capcraft.core.downloadSpeechModel
import io.github.artcraftandroid.capcraft.engine.Media
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import io.github.artcraftandroid.capcraft.ui.editor.Panel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen Audio to Typography Video flow (accessible from BOTH Home screen and Edit page):
 * 1. Choose audio source: pick an audio/video file, record voiceover, or use existing timeline audio.
 * 2. Pick spoken language / on-device Whisper model (auto-downloads once).
 * 3. Pick ratio (9:16 | 1:1 | 16:9), typography theme (51 themes), and Theme BG vs No BG (Main Video).
 * 4. Generate → imports audio, creates synced captions, applies full typography theme, and drops right
 *    into the full Cutting Master editor so ALL editing features work seamlessly.
 */
@Composable
fun AudioToVideoSheet(vm: EditorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val typoFonts = rememberTypographyFonts(context)
    val bundledFaces = rememberFontFaces().toMap()
    val allFonts = remember(typoFonts, bundledFaces) { bundledFaces + typoFonts }

    var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var pickedAudioLabel by remember { mutableStateOf<String?>(null) }
    var audioAddedToTimeline by remember { mutableStateOf(false) }

    var models by remember { mutableStateOf<List<SpeechModel>>(emptyList()) }
    var modelIdx by remember { mutableIntStateOf(0) }
    var refreshModels by remember { mutableIntStateOf(0) }
    var afterDownload by remember { mutableStateOf(false) }

    var ratioMode by remember {
        mutableIntStateOf(
            when {
                (vm.timeline?.width ?: 1080u) == (vm.timeline?.height ?: 1920u) -> 1
                (vm.timeline?.width ?: 1080u) > (vm.timeline?.height ?: 1920u) -> 2
                else -> 0
            },
        )
    }
    var config by remember { mutableStateOf(savedTypographyConfig(vm).copy(align = "center", wordReveal = false)) }
    var wordsPerScreen by remember { mutableIntStateOf(4) } // 3, 4, or 0 (all)
    var replaceCaptions by remember { mutableStateOf(true) }
    var job by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var replayKey by remember { mutableIntStateOf(0) }

    val hasTimelineMedia = remember(vm.timeline?.revision) {
        vm.timeline?.rows.orEmpty().any { r -> r.clips.any { it.kind == "video" || it.kind == "audio" } }
    }
    val existingCaptions = remember(vm.timeline?.revision) {
        runCatching { vm.session?.captionCount()?.toInt() }.getOrNull() ?: 0
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedAudioUri = uri
            pickedAudioLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected audio"
            audioAddedToTimeline = false
        }
    }

    LaunchedEffect(refreshModels) {
        models = withContext(Threads.thumbnails) {
            runCatching { captionModels().filter { it.id == "tiny" || it.id == "base" || it.id == "base.en" } }
                .getOrDefault(emptyList())
        }
    }
    DisposableEffect(Unit) { onDispose { if (job != null) runCatching { cancelSpeech() } } }

    fun ratioSize(): Pair<Int, Int> = when (ratioMode) {
        1 -> 1080 to 1080
        2 -> 1920 to 1080
        else -> 1080 to 1920
    }

    val listener = remember {
        object : SpeechListener {
            override fun onProgress(fraction: Float, stage: String) {
                scope.launch(Dispatchers.Main) {
                    val label = when (stage) {
                        "download" -> "Downloading speech model"
                        "unpack" -> "Unpacking"
                        "read" -> "Reading audio"
                        "load" -> "Loading model"
                        "work" -> "Separating voice"
                        else -> "Creating typography captions"
                    }
                    job = label to fraction
                }
            }

            override fun onDone(result: TimelineView?) {
                scope.launch(Dispatchers.Main) {
                    if (result != null) {
                        vm.applyView(result)
                        val (w, h) = ratioSize()
                        setCanvasPreset(vm, w, h)
                        if (wordsPerScreen > 0) {
                            splitCaptionsIntoShortChunks(vm, wordsPerScreen)
                        }
                        val styledCfg = config.copy(
                            align = "center",
                            wordReveal = false,
                            wordsPerScreen = wordsPerScreen,
                        )
                        applyTypographyTheme(context, vm, styledCfg, createSampleIfEmpty = false)
                        job = null
                        vm.panel = null
                        val chunkTag = if (wordsPerScreen > 0) "$wordsPerScreen words" else "full lines"
                        vm.message = "Audio to Video ready (${config.themeName} · $chunkTag · centered)"
                    } else {
                        afterDownload = true
                        refreshModels++
                    }
                }
            }

            override fun onFailed(message: String) {
                scope.launch(Dispatchers.Main) {
                    job = null
                    vm.message = message
                }
            }
        }
    }

    fun generate() {
        val m = models.getOrNull(modelIdx) ?: run {
            vm.message = "Speech model list is still loading"
            return
        }
        if (pickedAudioUri == null && !hasTimelineMedia) {
            vm.message = "Pick an audio file or record voiceover first"
            return
        }
        val s = vm.session ?: return
        if (!m.downloaded) {
            job = "Downloading speech model" to 0f
            runCatching { downloadSpeechModel(m.id, m.family, listener) }
                .onFailure { job = null; vm.message = it.userMessage }
            return
        }

        job = "Preparing audio" to 0f
        scope.launch(Threads.commands) {
            runCatching {
                val (w, h) = ratioSize()
                s.setCanvas(w.toUInt(), h.toUInt())

                val uri = pickedAudioUri
                if (uri != null && !audioAddedToTimeline) {
                    val file = Media.importUri(context, vm.path, uri)
                    val imported = s.import(file.absolutePath)
                    val view = s.addAudio(imported.id, 0L)
                    audioAddedToTimeline = true
                    withContext(Dispatchers.Main) { vm.applyView(view) }
                }
                s.autoCaptions(m.id, replaceCaptions && existingCaptions > 0, listener)
            }.onFailure { e ->
                launch(Dispatchers.Main) {
                    job = null
                    vm.message = e.userMessage
                }
            }
        }
    }

    LaunchedEffect(models) {
        if (afterDownload && models.getOrNull(modelIdx)?.downloaded == true) {
            afterDownload = false
            generate()
        }
    }

    val selectedTheme = remember(config.themeName) {
        TYPOGRAPHY_THEMES.firstOrNull { it.name == config.themeName } ?: TYPOGRAPHY_THEMES.first()
    }

    Dialog(
        onDismissRequest = { if (job == null) vm.panel = null },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xFFFAF6F0))
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Header
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE6DDD2), CircleShape)
                        .clickable {
                            if (job != null) runCatching { cancelSpeech() }
                            vm.panel = null
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.ChevronLeft, Color(0xFF1B1620), size = 20.dp, description = "Back")
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Audio to Typography Video", style = Type.BodyStrong.copy(fontSize = 17.sp, color = Color(0xFF1B1620)))
                    Text("Speak or pick audio — your words dance automatically", style = Type.Tiny.copy(color = Color(0xFF6B5E5E)))
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE6DDD2), RoundedCornerShape(16.dp))
                        .clickable(enabled = job == null) { vm.panel = Panel.Typography(3) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("Text→Vid", style = Type.Tiny.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold))
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Card preview showing active style theme
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFD61334))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Audio → Kinetic Video",
                            style = Type.BodyStrong.copy(color = Color.White, fontSize = 18.sp),
                        )
                        Text(
                            "Theme: ${config.themeName} · ${config.fontFamily} · ${config.animation}",
                            style = Type.Tiny.copy(color = Color(0xFFFFE5E8)),
                            maxLines = 2,
                        )
                        Text(
                            "Full editor unlocks after generation (Split, Speed, Filters, Effects, Overlay, Export 4K).",
                            style = Type.Tiny.copy(color = Color(0xDDFFFFFF), fontSize = 10.sp),
                        )
                    }
                    TypographyPreviewCard(
                        config = config,
                        line1 = selectedTheme.line1,
                        bigWord = selectedTheme.bigWord,
                        line3 = selectedTheme.line3,
                        fontFamily = allFonts[config.fontFamily],
                        replayKey = replayKey,
                        animated = true,
                        backdropBitmap = vm.lastFrame,
                        modifier = Modifier
                            .size(width = 72.dp, height = 118.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, Color(0x88FFFFFF), RoundedCornerShape(10.dp))
                            .clickable { replayKey++ },
                    )
                }

                // Step 1: Audio Source
                Text("1. Choose Audio Source", style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceCard(
                        icon = LucideIcons.FolderOpen,
                        title = "Pick Audio",
                        subtitle = pickedAudioLabel ?: "MP3 / M4A / WAV",
                        selected = pickedAudioUri != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        audioPicker.launch(arrayOf("audio/*", "video/*"))
                    }
                    SourceCard(
                        icon = LucideIcons.Mic,
                        title = "Record Voice",
                        subtitle = "Speak live",
                        selected = false,
                        modifier = Modifier.weight(1f),
                    ) {
                        vm.panel = Panel.Voiceover
                    }
                }
                if (hasTimelineMedia) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (pickedAudioUri == null) Color(0xFFFDE8EB) else Color.White)
                            .border(1.dp, if (pickedAudioUri == null) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(12.dp))
                            .clickable { pickedAudioUri = null; pickedAudioLabel = null }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.AudioLines, Color(0xFFD61334), size = 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Use existing video/audio on timeline",
                            style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f),
                        )
                        if (pickedAudioUri == null) {
                            Glyph(LucideIcons.Check, Color(0xFFD61334), size = 16.dp)
                        }
                    }
                }

                // Step 2: Language / Model
                Text("2. Spoken Language (On-Device AI)", style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    models.forEachIndexed { idx, m ->
                        val on = modelIdx == idx
                        val name = when (m.id) {
                            "tiny" -> "Auto Detect (Fast)"
                            "base" -> "Auto Detect (Best)"
                            "base.en" -> "English"
                            else -> m.label
                        }
                        val sizeMb = "%.0f MB".format(m.sizeBytes.toLong() / 1_048_576.0)
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) Color(0xFFD61334) else Color.White)
                                .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(12.dp))
                                .clickable(enabled = job == null) { modelIdx = idx }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Column {
                                Text(name, style = Type.Small.copy(color = if (on) Color.White else Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                                Text(
                                    if (m.downloaded) "Ready offline" else "Download · $sizeMb",
                                    style = Type.Tiny.copy(color = if (on) Color(0xFFFFE5E8) else Color(0xFF7B6F71)),
                                )
                            }
                        }
                    }
                }

                // Step 3: Video Size
                Text("3. Video Size", style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Reels\n9:16", "Square\n1:1", "YouTube\n16:9").forEachIndexed { idx, label ->
                        val on = ratioMode == idx
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) Color(0xFFFDE8EB) else Color.White)
                                .border(if (on) 1.5.dp else 1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(12.dp))
                                .clickable { ratioMode = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = Type.Small.copy(color = if (on) Color(0xFFD61334) else Color(0xFF1B1620), fontWeight = FontWeight.Bold),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }

                // Words per screen (3–4 centered words synced with audio!)
                Text("Words per Screen (Centered + Synced)", style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3 to "3 Words", 4 to "4 Words", 0 to "Full Line").forEach { (count, label) ->
                        val on = wordsPerScreen == count
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) Color(0xFFD61334) else Color.White)
                                .border(1.dp, if (on) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                                .clickable { wordsPerScreen = count },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = Type.Tiny.copy(
                                    color = if (on) Color.White else Color(0xFF1B1620),
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }

                // Step 4: Theme & Background Mode
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("4. Typography Theme", style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                    Text(
                        "All ${TYPOGRAPHY_THEMES.size} →",
                        style = Type.Tiny.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold),
                        modifier = Modifier.clickable { vm.panel = Panel.Typography(0) }.padding(4.dp),
                    )
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TYPOGRAPHY_THEMES.take(20).forEach { theme ->
                        val on = config.themeName == theme.name
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TypographyPreviewCard(
                                config = TypographyConfig.fromTheme(theme),
                                line1 = theme.line1,
                                bigWord = theme.bigWord,
                                line3 = theme.line3,
                                fontFamily = allFonts[theme.fontFamily],
                                replayKey = 0,
                                animated = false,
                                modifier = Modifier
                                    .size(width = 58.dp, height = 96.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (on) Modifier.border(2.5.dp, Color(0xFFD61334), RoundedCornerShape(8.dp))
                                        else Modifier.border(1.dp, Color(0x22000000), RoundedCornerShape(8.dp)),
                                    )
                                    .clickable {
                                        config = TypographyConfig.fromTheme(theme).copy(
                                            applyThemeBg = config.applyThemeBg,
                                            fullBackdrop = config.fullBackdrop,
                                        )
                                        replayKey++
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

                // Background mode toggle
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (config.applyThemeBg) Color(0xFFD61334) else Color.White)
                            .border(1.dp, if (config.applyThemeBg) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                            .clickable { config = config.copy(applyThemeBg = true, fullBackdrop = true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Theme BG", style = Type.Small.copy(color = if (config.applyThemeBg) Color.White else Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!config.applyThemeBg) Color(0xFF1B1620) else Color.White)
                            .border(1.dp, if (!config.applyThemeBg) Color(0xFF1B1620) else Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                            .clickable { config = config.copy(applyThemeBg = false, fullBackdrop = false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No BG (Main Video)", style = Type.Small.copy(color = if (!config.applyThemeBg) Color.White else Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                    }
                }

                if (existingCaptions > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (replaceCaptions) Color(0xFF1B1620) else Color.White)
                                .border(1.dp, Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                                .clickable { replaceCaptions = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Replace Captions", style = Type.Tiny.copy(color = if (replaceCaptions) Color.White else Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                        }
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (!replaceCaptions) Color(0xFF1B1620) else Color.White)
                                .border(1.dp, Color(0xFFE5DCD1), RoundedCornerShape(10.dp))
                                .clickable { replaceCaptions = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Keep Existing", style = Type.Tiny.copy(color = if (!replaceCaptions) Color.White else Color(0xFF1B1620), fontWeight = FontWeight.Bold))
                        }
                    }
                }

                job?.let { (label, fraction) ->
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$label · ${(fraction * 100).toInt()}%", style = Type.Small.copy(color = Color(0xFFD61334), fontWeight = FontWeight.Bold))
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFFD61334),
                            trackColor = Color(0xFFE5DCD1),
                        )
                    }
                }
            }

            // Bottom Generate CTA
            val ready = job == null && (pickedAudioUri != null || hasTimelineMedia) && models.isNotEmpty()
            val selectedModel = models.getOrNull(modelIdx)
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(1.dp, Color(0xFFEDE4DA))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (ready) Color(0xFFD61334) else Color(0xFFE5DCD1))
                        .clickable(enabled = ready) { generate() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when {
                            job != null -> "Working..."
                            pickedAudioUri == null && !hasTimelineMedia -> "Pick Audio or Record Voice First"
                            selectedModel != null && !selectedModel.downloaded -> "Download Model & Make Video →"
                            else -> "Generate Typography Video →"
                        },
                        style = Type.BodyStrong.copy(color = if (ready) Color.White else Color(0xFF7B6F71), fontSize = 15.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFFFDE8EB) else Color.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Color(0xFFD61334) else Color(0xFFE5DCD1), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFD61334)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, Color.White, size = 18.dp)
        }
        Spacer(Modifier.height(2.dp))
        Text(title, style = Type.Small.copy(color = Color(0xFF1B1620), fontWeight = FontWeight.Bold))
        Text(subtitle, style = Type.Tiny.copy(color = Color(0xFF7B6F71)), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
