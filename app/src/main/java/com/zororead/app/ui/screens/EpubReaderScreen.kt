package com.zororead.app.ui.screens

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zororead.app.data.books.EpubParser
import com.zororead.app.data.books.ParsedBook
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.data.db.HighlightEntity
import com.zororead.app.data.dictionary.DictionaryEntry
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.prefs.ReaderTheme
import com.zororead.app.ui.theme.palette
import com.zororead.app.ui.util.QuoteCardGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val HighlightColors = mapOf(
    "AMBER" to Color(0x55F2B66D),
    "MINT" to Color(0x553ED598),
    "ROSE" to Color(0x55FF6B9D),
    "BLUE" to Color(0x556EC1E4)
)

private val HighlightSwatches = listOf(
    "AMBER" to Color(0xFFF2B66D),
    "MINT" to Color(0xFF3ED598),
    "ROSE" to Color(0xFFFF6B9D),
    "BLUE" to Color(0xFF6EC1E4)
)

private data class InBookHit(
    val chapterIndex: Int,
    val chapterTitle: String,
    val paragraphIndex: Int,
    val snippet: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EpubReaderScreen(
    book: BookEntity,
    prefs: ReaderPrefsState,
    bookmarks: List<BookmarkEntity>,
    highlights: List<HighlightEntity> = emptyList(),
    onBack: () -> Unit,
    onProgressChanged: (chapter: Int, page: Int, totalPages: Int) -> Unit,
    onAddBookmark: (chapter: Int, page: Int, label: String, snippet: String?) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onAddHighlight: (chapter: Int, paragraphIndex: Int, chapterTitle: String, quote: String, note: String?, colorKey: String) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteHighlight: (Long) -> Unit = {},
    onShareQuoteToChat: (quote: String, note: String?) -> Unit = { _, _ -> },
    onRecordReadingSeconds: (Int) -> Unit = {},
    onDefineWord: (word: String, onResult: (Result<DictionaryEntry>) -> Unit) -> Unit = { _, _ -> },
    onOpenMusic: () -> Unit = {},
    isMusicPlaying: Boolean = false,
    onOpenChat: () -> Unit,
    onThemeChange: (ReaderTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onSerifToggle: (Boolean) -> Unit,
    onDimmerChange: (Float) -> Unit = {},
    onWarmthChange: (Float) -> Unit = {},
    onMarginChange: (Float) -> Unit = {},
    onJustifyToggle: (Boolean) -> Unit = {},
    onTtsSpeakingChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pal = prefs.readerTheme.palette()
    var parsed by remember(book.id) { mutableStateOf<ParsedBook?>(null) }
    var currentChapter by remember(book.id) { mutableIntStateOf(book.currentChapter) }
    var pendingScrollPara by remember { mutableStateOf<Int?>(null) }
    var showChrome by remember { mutableStateOf(true) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var highlightCandidate by remember { mutableStateOf<Pair<Int, String>?>(null) }

    // Read Aloud (TTS) state
    var showTtsBar by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsParaIndex by remember { mutableIntStateOf(0) }
    var ttsSpeed by remember { mutableFloatStateOf(1.0f) }
    var ttsSleepMinsLeft by remember { mutableStateOf<Int?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    val listState = rememberLazyListState()

    // Parse book
    LaunchedEffect(book.id) {
        parsed = withContext(Dispatchers.IO) {
            EpubParser.parseBook(File(book.filePath), book.format, book.title, book.author)
        }
    }

    // Track active reading time every 15s for streak & stats
    LaunchedEffect(book.id) {
        while (true) {
            delay(15_000L)
            onRecordReadingSeconds(15)
        }
    }

    // TTS sleep countdown
    LaunchedEffect(ttsSleepMinsLeft) {
        val left = ttsSleepMinsLeft ?: return@LaunchedEffect
        if (left <= 0) {
            ttsEngine?.stop()
            isSpeaking = false
            ttsSleepMinsLeft = null
            return@LaunchedEffect
        }
        delay(60_000L)
        ttsSleepMinsLeft = (left - 1).takeIf { it > 0 }
        if (ttsSleepMinsLeft == null) {
            ttsEngine?.stop()
            isSpeaking = false
        }
    }

    val chapterCount = parsed?.chapters?.size ?: 1
    val safeChapter = currentChapter.coerceIn(0, (chapterCount - 1).coerceAtLeast(0))
    val activeChapter = parsed?.chapters?.getOrNull(safeChapter)

    // Notify parent when TTS is speaking so ambient/MP3 music ducks automatically
    LaunchedEffect(isSpeaking) {
        onTtsSpeakingChanged(isSpeaking)
    }

    // Initialize & dispose TextToSpeech
    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        ttsEngine = engine
        onDispose {
            onTtsSpeakingChanged(false)
            runCatching { engine?.stop() }
            runCatching { engine?.shutdown() }
            ttsEngine = null
        }
    }

    fun speakParagraph(paraIdx: Int, chapterIdx: Int = safeChapter) {
        val tts = ttsEngine ?: return
        val ch = parsed?.chapters?.getOrNull(chapterIdx) ?: return
        if (paraIdx !in ch.paragraphs.indices) {
            if (chapterIdx + 1 < chapterCount) {
                currentChapter = chapterIdx + 1
                ttsParaIndex = 0
                scope.launch {
                    delay(180L)
                    speakParagraph(0, chapterIdx + 1)
                }
            } else {
                isSpeaking = false
            }
            return
        }
        ttsParaIndex = paraIdx
        tts.setSpeechRate(ttsSpeed)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                scope.launch(Dispatchers.Main) {
                    if (isSpeaking) speakParagraph(paraIdx + 1, chapterIdx)
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                scope.launch(Dispatchers.Main) { isSpeaking = false }
            }
        })
        isSpeaking = true
        scope.launch { listState.animateScrollToItem((paraIdx + 1).coerceAtLeast(0)) }
        tts.speak(ch.paragraphs[paraIdx], TextToSpeech.QUEUE_FLUSH, null, "zoro_$chapterIdx-$paraIdx")
    }

    LaunchedEffect(safeChapter, parsed) {
        if (parsed != null) {
            val jump = pendingScrollPara
            if (jump != null) {
                listState.scrollToItem((jump + 1).coerceAtLeast(0))
                pendingScrollPara = null
            } else {
                listState.scrollToItem(0)
            }
            onProgressChanged(safeChapter, safeChapter, chapterCount)
        }
    }

    val chapterHighlights = remember(highlights, safeChapter) {
        highlights.filter { it.chapterIndex == safeChapter }.associateBy { it.paragraphIndex }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .clickable { showChrome = !showChrome }
    ) {
        if (parsed == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = pal.accent)
                Text("Opening book...", color = pal.textMuted)
            }
        } else {
            val fontFamily = if (prefs.useSerifFont) FontFamily.Serif else FontFamily.SansSerif
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = prefs.epubMarginDp.dp,
                    end = prefs.epubMarginDp.dp,
                    top = 92.dp,
                    bottom = if (showTtsBar) 190.dp else 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = activeChapter?.title ?: "Chapter ${safeChapter + 1}",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (prefs.fontSizeSp + 5f).sp,
                        lineHeight = ((prefs.fontSizeSp + 5f) * 1.25f).sp,
                        color = pal.text
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .width(48.dp)
                            .height(2.dp)
                            .background(pal.accent.copy(alpha = 0.7f))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Long-press any paragraph to highlight or share a quote",
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textMuted.copy(alpha = 0.75f)
                    )
                    Spacer(Modifier.height(8.dp))
                }

                itemsIndexed(activeChapter?.paragraphs.orEmpty()) { idx, para ->
                    val hl = chapterHighlights[idx]
                    val isTtsActive = isSpeaking && ttsParaIndex == idx
                    val bgColor = when {
                        isTtsActive -> pal.accent.copy(alpha = 0.24f)
                        hl != null -> HighlightColors[hl.colorKey] ?: pal.accent.copy(alpha = 0.25f)
                        else -> Color.Transparent
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(bgColor)
                            .combinedClickable(
                                onClick = {
                                    if (showTtsBar) {
                                        speakParagraph(idx)
                                    } else {
                                        showChrome = !showChrome
                                    }
                                },
                                onLongClick = {
                                    highlightCandidate = idx to para
                                }
                            )
                            .padding(horizontal = if (hl != null || isTtsActive) 8.dp else 0.dp, vertical = if (hl != null || isTtsActive) 4.dp else 0.dp)
                    ) {
                        Text(
                            text = para,
                            fontFamily = fontFamily,
                            fontSize = prefs.fontSizeSp.sp,
                            lineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp,
                            textAlign = if (prefs.epubJustifyText) TextAlign.Justify else TextAlign.Start,
                            color = pal.text
                        )
                        if (!hl?.note.isNullOrBlank()) {
                            Text(
                                text = "Note: ${hl?.note}",
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = pal.accent,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (safeChapter > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.surface)
                                    .clickable {
                                        ttsEngine?.stop(); isSpeaking = false
                                        currentChapter = safeChapter - 1
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, null, tint = pal.accent)
                                Text("Previous", color = pal.text, fontWeight = FontWeight.Medium)
                            }
                        } else Spacer(Modifier.width(8.dp))

                        if (safeChapter < chapterCount - 1) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.accent)
                                    .clickable {
                                        ttsEngine?.stop(); isSpeaking = false
                                        currentChapter = safeChapter + 1
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Next Chapter", color = pal.background, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Rounded.ChevronRight, null, tint = pal.background)
                            }
                        }
                    }
                }
            }
        }

        // Bedtime screen dimmer & warm amber blue-light tint (sits under top/bottom chrome)
        if (prefs.readerWarmth > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9838).copy(alpha = prefs.readerWarmth))
            )
        }
        if (prefs.readerDimmer > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = prefs.readerDimmer))
            )
        }

        // Top Bar
        AnimatedVisibility(visible = showChrome, modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.surface.copy(alpha = 0.96f))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = pal.text)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Chapter ${safeChapter + 1} of $chapterCount", style = MaterialTheme.typography.labelSmall, color = pal.textMuted)
                }
                IconButton(onClick = onOpenMusic) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        "Reading Music",
                        tint = if (isMusicPlaying) pal.accent else pal.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = { showSearchSheet = true }) {
                    Icon(Icons.Rounded.Search, "Search in book", tint = pal.accent, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { showTtsBar = !showTtsBar }) {
                    Icon(
                        Icons.Rounded.Headphones,
                        "Read aloud",
                        tint = if (showTtsBar || isSpeaking) pal.accent else pal.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = {
                    val snippet = activeChapter?.paragraphs?.firstOrNull()?.take(80)
                    onAddBookmark(safeChapter, safeChapter, activeChapter?.title ?: "Ch ${safeChapter + 1}", snippet)
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, "Bookmark", tint = pal.accent, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenChat) {
                    Icon(Icons.Rounded.Forum, "Book Chat", tint = pal.accent, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Bottom Stack (optional Read Aloud TTS Bar + Navigation Bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            AnimatedVisibility(visible = showTtsBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(pal.surface.copy(alpha = 0.98f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (ttsReady) "Read Aloud • Para ${ttsParaIndex + 1}" else "Starting voice...",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pal.accent
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { speakParagraph((ttsParaIndex - 1).coerceAtLeast(0)) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous line", tint = pal.text)
                            }
                            IconButton(
                                onClick = {
                                    if (isSpeaking) {
                                        ttsEngine?.stop()
                                        isSpeaking = false
                                    } else {
                                        speakParagraph(ttsParaIndex)
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(pal.accent)
                            ) {
                                Icon(
                                    if (isSpeaking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    "Play/Pause TTS",
                                    tint = pal.background
                                )
                            }
                            IconButton(onClick = { speakParagraph(ttsParaIndex + 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.SkipNext, "Next line", tint = pal.text)
                            }
                            IconButton(onClick = {
                                ttsEngine?.stop()
                                isSpeaking = false
                                showTtsBar = false
                            }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, "Close TTS", tint = pal.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                val selected = ttsSpeed == spd
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) pal.accent else pal.background)
                                        .clickable {
                                            ttsSpeed = spd
                                            ttsEngine?.setSpeechRate(spd)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text("${spd}x", style = MaterialTheme.typography.labelSmall, color = if (selected) pal.background else pal.textMuted)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (ttsSleepMinsLeft != null) pal.accent.copy(alpha = 0.25f) else pal.background)
                                .clickable {
                                    ttsSleepMinsLeft = when (ttsSleepMinsLeft) {
                                        null -> 15
                                        15 -> 30
                                        30 -> 60
                                        else -> null
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Bedtime, null, tint = pal.accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(ttsSleepMinsLeft?.let { "${it}m" } ?: "Timer", style = MaterialTheme.typography.labelSmall, color = pal.accent)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showChrome) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.surface.copy(alpha = 0.96f))
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val progress = if (chapterCount > 0) (safeChapter + 1).toFloat() / chapterCount.toFloat() else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = pal.accent,
                        trackColor = pal.textMuted.copy(alpha = 0.25f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showTocSheet = true }) {
                            Icon(Icons.AutoMirrored.Rounded.List, "Chapters, Bookmarks & Highlights", tint = pal.text)
                        }
                        val chapterWords = remember(activeChapter) {
                            activeChapter?.paragraphs?.sumOf { it.split(Regex("\\s+")).count { w -> w.isNotBlank() } } ?: 0
                        }
                        val chapterEtaMins = ((chapterWords / 220f).let { if (it < 1f && chapterWords > 0) 1 else it.toInt() })
                        val etaText = if (chapterWords > 0) " • ~${chapterEtaMins}m ch" else ""
                        Text(
                            "${(progress * 100).toInt()}%$etaText • ${highlights.size} quote(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.textMuted
                        )
                        IconButton(onClick = { showStyleSheet = true }) {
                            Icon(Icons.Rounded.FormatSize, "Appearance", tint = pal.text)
                        }
                    }
                }
            }
        }
    }

    // Highlight / Quote Note / Dictionary / Quote Card Dialog
    highlightCandidate?.let { (paraIdx, quote) ->
        var noteText by remember { mutableStateOf("") }
        var selectedColor by remember { mutableStateOf("AMBER") }
        var wordToDefine by remember {
            mutableStateOf(quote.split(Regex("\\s+")).firstOrNull { it.length >= 5 }?.replace(Regex("[^A-Za-z]"), "").orEmpty())
        }
        var definitionText by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { highlightCandidate = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(pal.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Highlight, Note & Define", style = MaterialTheme.typography.headlineSmall, color = pal.text)
                Text(
                    "\"${quote.take(180)}${if (quote.length > 180) "..." else ""}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = pal.textMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HighlightSwatches.forEach { (key, swatch) ->
                        val picked = selectedColor == key
                        Box(
                            modifier = Modifier
                                .size(if (picked) 34.dp else 28.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .clickable { selectedColor = key }
                        )
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Add a note (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = wordToDefine,
                        onValueChange = { wordToDefine = it },
                        label = { Text("Define word") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        definitionText = "Looking up..."
                        onDefineWord(wordToDefine) { res ->
                            definitionText = res.fold(
                                onSuccess = { e ->
                                    buildString {
                                        append(e.word)
                                        e.phonetic?.let { append(" ($it)") }
                                        e.partOfSpeech?.let { append(" • $it") }
                                        append("\n${e.definition}")
                                    }
                                },
                                onFailure = { it.message ?: "Not found" }
                            )
                        }
                    }) {
                        Text("Define", color = pal.accent, fontWeight = FontWeight.Bold)
                    }
                }
                definitionText?.let { def ->
                    Text(
                        def,
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.background)
                            .padding(8.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        IconButton(onClick = {
                            QuoteCardGenerator.shareQuoteCard(
                                context = context,
                                quote = quote,
                                bookTitle = book.title,
                                author = book.author,
                                note = noteText.takeIf { it.isNotBlank() }
                            )
                        }) {
                            Icon(Icons.Rounded.Image, "Share Quote Card", tint = pal.accent)
                        }
                        IconButton(onClick = {
                            onShareQuoteToChat(quote.take(300), noteText.takeIf { it.isNotBlank() })
                            highlightCandidate = null
                        }) {
                            Icon(Icons.Rounded.Forum, "Share to Book Chat", tint = pal.accent)
                        }
                    }
                    Row {
                        TextButton(onClick = { highlightCandidate = null }) { Text("Cancel", color = pal.textMuted) }
                        Button(
                            onClick = {
                                onAddHighlight(
                                    safeChapter,
                                    paraIdx,
                                    activeChapter?.title ?: "Chapter ${safeChapter + 1}",
                                    quote,
                                    noteText.takeIf { it.isNotBlank() },
                                    selectedColor
                                )
                                highlightCandidate = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.background)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    // In-Book Search Sheet
    if (showSearchSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val results = remember(searchQuery, parsed) {
            val q = searchQuery.trim()
            if (q.length < 2) emptyList()
            else {
                val hits = mutableListOf<InBookHit>()
                for (ch in parsed?.chapters.orEmpty()) {
                    ch.paragraphs.forEachIndexed { pIdx, p ->
                        if (p.contains(q, ignoreCase = true) && hits.size < 40) {
                            hits.add(InBookHit(ch.index, ch.title, pIdx, p.take(160)))
                        }
                    }
                }
                hits
            }
        }
        ModalBottomSheet(onDismissRequest = { showSearchSheet = false }, containerColor = pal.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Search in Book", style = MaterialTheme.typography.headlineSmall, color = pal.text)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Word, quote, or character name...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = pal.accent) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (searchQuery.length >= 2 && results.isEmpty()) {
                        item {
                            Text("No matches for \"$searchQuery\".", color = pal.textMuted, modifier = Modifier.padding(12.dp))
                        }
                    }
                    items(results) { hit ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.background)
                                .clickable {
                                    pendingScrollPara = hit.paragraphIndex
                                    currentChapter = hit.chapterIndex
                                    showSearchSheet = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(hit.chapterTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = pal.accent)
                            Text(hit.snippet, style = MaterialTheme.typography.bodyMedium, color = pal.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    // Chapters / Bookmarks / Highlights Sheet
    if (showTocSheet) {
        ModalBottomSheet(onDismissRequest = { showTocSheet = false }, containerColor = pal.surface) {
            var tab by remember { mutableIntStateOf(0) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val labels = listOf("Chapters ($chapterCount)", "Bookmarks (${bookmarks.size})", "Highlights (${highlights.size})")
                    itemsIndexed(labels) { idx, label ->
                        val selected = tab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) pal.accent else pal.background)
                                .clickable { tab = idx }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                label,
                                color = if (selected) pal.background else pal.textMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    when (tab) {
                        0 -> items(parsed?.chapters.orEmpty()) { ch ->
                            val isCurrent = ch.index == safeChapter
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        currentChapter = ch.index
                                        showTocSheet = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = if (isCurrent) pal.accent else pal.textMuted, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(ch.title, color = if (isCurrent) pal.accent else pal.text, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        1 -> if (bookmarks.isEmpty()) {
                            item { Text("No bookmarks yet.", color = pal.textMuted, modifier = Modifier.padding(vertical = 20.dp)) }
                        } else {
                            items(bookmarks, key = { it.id }) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            currentChapter = bm.chapterIndex
                                            showTocSheet = false
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.BookmarkBorder, null, tint = pal.accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.label, color = pal.text, style = MaterialTheme.typography.titleMedium)
                                        bm.snippet?.let { Text(it, color = pal.textMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = pal.textMuted)
                                    }
                                }
                            }
                        }
                        else -> if (highlights.isEmpty()) {
                            item { Text("Long-press any paragraph while reading to highlight quotes and add notes.", color = pal.textMuted, modifier = Modifier.padding(vertical = 20.dp)) }
                        } else {
                            items(highlights, key = { "hl_${it.id}" }) { hl ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(HighlightColors[hl.colorKey] ?: pal.background)
                                        .clickable {
                                            pendingScrollPara = hl.paragraphIndex
                                            currentChapter = hl.chapterIndex
                                            showTocSheet = false
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(hl.chapterTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = pal.accent)
                                    Text("\"${hl.quoteText.take(180)}\"", color = pal.text, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                                    if (!hl.note.isNullOrBlank()) {
                                        Text("Note: ${hl.note}", color = pal.textMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        IconButton(onClick = {
                                            QuoteCardGenerator.shareQuoteCard(
                                                context = context,
                                                quote = hl.quoteText,
                                                bookTitle = book.title,
                                                author = book.author,
                                                note = hl.note
                                            )
                                        }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.Image, "Share Quote Card", tint = pal.accent, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onShareQuoteToChat(hl.quoteText.take(300), hl.note) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.Share, "Share to Chat", tint = pal.accent, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onDeleteHighlight(hl.id) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = pal.textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStyleSheet) {
        ModalBottomSheet(onDismissRequest = { showStyleSheet = false }, containerColor = pal.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Reading Style", style = MaterialTheme.typography.headlineSmall, color = pal.text)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReaderTheme.entries) { rt ->
                        val rtPal = rt.palette()
                        val selected = prefs.readerTheme == rt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(rtPal.background)
                                .clickable { onThemeChange(rt) }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(rt.label, color = if (selected) rtPal.accent else rtPal.text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }

                Column {
                    Text("Font Size: ${prefs.fontSizeSp.toInt()}sp", color = pal.text, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = prefs.fontSizeSp,
                        onValueChange = onFontSizeChange,
                        valueRange = 14f..28f,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
                    )
                }

                Column {
                    Text("Line Spacing: ${String.format("%.2f", prefs.lineHeightMultiplier)}x", color = pal.text, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = prefs.lineHeightMultiplier,
                        onValueChange = onLineHeightChange,
                        valueRange = 1.25f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Classic Serif Font", color = pal.text, style = MaterialTheme.typography.titleMedium)
                    Switch(checked = prefs.useSerifFont, onCheckedChange = onSerifToggle)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Justified Text", color = pal.text, style = MaterialTheme.typography.titleMedium)
                    Switch(checked = prefs.epubJustifyText, onCheckedChange = onJustifyToggle)
                }

                Column {
                    Text("Side Margins: ${prefs.epubMarginDp.toInt()}dp", color = pal.text, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = prefs.epubMarginDp,
                        onValueChange = onMarginChange,
                        valueRange = 12f..40f,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
                    )
                }

                Column {
                    Text("Screen Dimmer: ${(prefs.readerDimmer * 100).toInt()}%", color = pal.text, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = prefs.readerDimmer,
                        onValueChange = onDimmerChange,
                        valueRange = 0f..0.7f,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
                    )
                }

                Column {
                    Text("Warm Tint: ${(prefs.readerWarmth * 100).toInt()}%", color = pal.text, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = prefs.readerWarmth,
                        onValueChange = onWarmthChange,
                        valueRange = 0f..0.45f,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
                    )
                }
            }
        }
    }
}
