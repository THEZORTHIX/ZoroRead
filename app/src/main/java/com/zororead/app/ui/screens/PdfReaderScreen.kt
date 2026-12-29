package com.zororead.app.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.data.db.HighlightEntity
import com.zororead.app.data.prefs.PdfColorMode
import com.zororead.app.data.prefs.PdfLayoutMode
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import com.zororead.app.ui.util.QuoteCardGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    book: BookEntity,
    layoutMode: PdfLayoutMode,
    colorMode: PdfColorMode,
    keepScreenOn: Boolean,
    bookmarks: List<BookmarkEntity>,
    highlights: List<HighlightEntity> = emptyList(),
    dimmer: Float = 0f,
    warmth: Float = 0f,
    onBack: () -> Unit,
    onLayoutModeChange: (PdfLayoutMode) -> Unit,
    onColorModeChange: (PdfColorMode) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onDimmerChange: (Float) -> Unit = {},
    onWarmthChange: (Float) -> Unit = {},
    onProgressChanged: (chapter: Int, page: Int, totalPages: Int) -> Unit,
    onAddBookmark: (chapter: Int, page: Int, label: String, snippet: String?) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onAddHighlight: (chapter: Int, paragraphIndex: Int, chapterTitle: String, quote: String, note: String?, colorKey: String) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteHighlight: (Long) -> Unit = {},
    onShareQuoteToChat: (quote: String, note: String?) -> Unit = { _, _ -> },
    onRecordReadingSeconds: (Int) -> Unit = {},
    onOpenMusic: () -> Unit = {},
    isMusicPlaying: Boolean = false,
    onOpenChat: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var renderer by remember(book.id) { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember(book.id) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember(book.id) { mutableIntStateOf(1) }
    var currentPage by remember(book.id) { mutableIntStateOf(book.currentPage.coerceAtLeast(0)) }
    var errorMsg by remember(book.id) { mutableStateOf<String?>(null) }
    var showChrome by remember { mutableStateOf(true) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showPageNoteDialog by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }

    // Pinch-zoom & pan state (reset on page change / double-tap)
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    // Thread-safe mutex + LRU bitmap cache (up to 16 rendered pages in RAM)
    val renderMutex = remember(book.id) { Mutex() }
    val bitmapCache = remember(book.id) {
        object : LruCache<Int, Bitmap>(16) {}
    }

    // Track PDF reading time every 15s for streaks & daily goals
    LaunchedEffect(book.id) {
        while (true) {
            delay(15_000L)
            onRecordReadingSeconds(15)
        }
    }

    // Keep Screen On flag
    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Open & close PDF renderer safely
    DisposableEffect(book.id) {
        runCatching {
            val fd = ParcelFileDescriptor.open(File(book.filePath), ParcelFileDescriptor.MODE_READ_ONLY)
            val r = PdfRenderer(fd)
            pfd = fd
            renderer = r
            pageCount = r.pageCount.coerceAtLeast(1)
            currentPage = currentPage.coerceIn(0, pageCount - 1)
        }.onFailure { err ->
            errorMsg = err.message ?: "Could not open PDF"
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            bitmapCache.evictAll()
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    suspend fun getOrRenderPage(idx: Int, targetWidth: Int = 1180): Bitmap? {
        val r = renderer ?: return null
        if (idx !in 0 until r.pageCount) return null
        bitmapCache.get(idx)?.let { return it }
        return withContext(Dispatchers.IO) {
            renderMutex.withLock {
                bitmapCache.get(idx)?.let { return@withLock it }
                runCatching {
                    r.openPage(idx).use { page ->
                        val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val w = targetWidth
                        val h = (w * ratio).toInt().coerceIn(220, 2800)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmapCache.put(idx, bmp)
                        bmp
                    }
                }.getOrNull()
            }
        }
    }

    // Prefetch adjacent pages for snappy swiping
    LaunchedEffect(renderer, currentPage, pageCount) {
        if (renderer == null) return@LaunchedEffect
        onProgressChanged(0, currentPage.coerceIn(0, pageCount - 1), pageCount)
        scope.launch {
            getOrRenderPage(currentPage + 1)
            getOrRenderPage(currentPage + 2)
            getOrRenderPage(currentPage - 1)
        }
    }

    val activeFilter: ColorFilter? = remember(colorMode) {
        when (colorMode) {
            PdfColorMode.ORIGINAL -> null
            PdfColorMode.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            PdfColorMode.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.95f, 0.05f, 0f, 0f, 10f,
                        0.05f, 0.86f, 0.04f, 0f, 4f,
                        0f, 0.04f, 0.72f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val backdropColor = when (colorMode) {
        PdfColorMode.ORIGINAL -> Color(0xFF1A1E26)
        PdfColorMode.NIGHT -> Color(0xFF07090C)
        PdfColorMode.SEPIA -> Color(0xFF2B231A)
    }

    val spreadCount = if (layoutMode == PdfLayoutMode.TWO_PAGE) {
        ceil(pageCount / 2.0).toInt().coerceAtLeast(1)
    } else pageCount

    val singlePagerState = rememberPagerState(
        initialPage = currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
        pageCount = { pageCount }
    )
    val spreadPagerState = rememberPagerState(
        initialPage = (currentPage / 2).coerceIn(0, (spreadCount - 1).coerceAtLeast(0)),
        pageCount = { spreadCount }
    )
    val verticalListState = rememberLazyListState(
        initialFirstVisibleItemIndex = currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    )

    // Keep currentPage synced across all 3 modes
    LaunchedEffect(singlePagerState.currentPage, layoutMode) {
        if (layoutMode == PdfLayoutMode.SINGLE) {
            currentPage = singlePagerState.currentPage
            zoomScale = 1f; panX = 0f; panY = 0f
        }
    }
    LaunchedEffect(spreadPagerState.currentPage, layoutMode) {
        if (layoutMode == PdfLayoutMode.TWO_PAGE) {
            currentPage = (spreadPagerState.currentPage * 2).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            zoomScale = 1f; panX = 0f; panY = 0f
        }
    }
    val visibleVerticalPage by remember {
        derivedStateOf { verticalListState.firstVisibleItemIndex }
    }
    LaunchedEffect(visibleVerticalPage, layoutMode) {
        if (layoutMode == PdfLayoutMode.VERTICAL) {
            currentPage = visibleVerticalPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        }
    }

    fun jumpToPage(target: Int) {
        val safe = target.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        currentPage = safe
        scope.launch {
            when (layoutMode) {
                PdfLayoutMode.SINGLE -> singlePagerState.scrollToPage(safe)
                PdfLayoutMode.TWO_PAGE -> spreadPagerState.scrollToPage(safe / 2)
                PdfLayoutMode.VERTICAL -> verticalListState.scrollToItem(safe)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
            .pointerInput(layoutMode) {
                detectTapGestures(
                    onDoubleTap = {
                        if (zoomScale > 1.05f) {
                            zoomScale = 1f; panX = 0f; panY = 0f
                        } else {
                            zoomScale = 2f
                        }
                    },
                    onTap = { offset ->
                        val w = size.width.toFloat()
                        if (layoutMode != PdfLayoutMode.VERTICAL && zoomScale <= 1.05f) {
                            when {
                                offset.x < w * 0.22f -> {
                                    val step = if (layoutMode == PdfLayoutMode.TWO_PAGE) 2 else 1
                                    jumpToPage(currentPage - step)
                                }
                                offset.x > w * 0.78f -> {
                                    val step = if (layoutMode == PdfLayoutMode.TWO_PAGE) 2 else 1
                                    jumpToPage(currentPage + step)
                                }
                                else -> showChrome = !showChrome
                            }
                        } else {
                            showChrome = !showChrome
                        }
                    }
                )
            }
            .pointerInput(zoomScale) {
                if (zoomScale > 1.05f) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (zoomScale * zoom).coerceIn(1f, 3.5f)
                        zoomScale = next
                        if (next > 1.05f) {
                            panX += pan.x
                            panY += pan.y
                        } else {
                            panX = 0f; panY = 0f
                        }
                    }
                }
            }
    ) {
        when {
            errorMsg != null -> {
                Text(
                    errorMsg ?: "Error opening PDF",
                    color = ZoroReadColors.Danger,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }
            renderer == null -> {
                CircularProgressIndicator(color = ZoroReadColors.Accent, modifier = Modifier.align(Alignment.Center))
            }
            layoutMode == PdfLayoutMode.SINGLE -> {
                HorizontalPager(
                    state = singlePagerState,
                    userScrollEnabled = zoomScale <= 1.05f,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panX
                            translationY = panY
                        }
                ) { pageIdx ->
                    PdfPageImage(
                        pageIndex = pageIdx,
                        colorFilter = activeFilter,
                        render = { getOrRenderPage(pageIdx, targetWidth = 1280) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            layoutMode == PdfLayoutMode.TWO_PAGE -> {
                HorizontalPager(
                    state = spreadPagerState,
                    userScrollEnabled = zoomScale <= 1.05f,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panX
                            translationY = panY
                        }
                ) { spreadIdx ->
                    val leftIdx = spreadIdx * 2
                    val rightIdx = leftIdx + 1
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PdfPageImage(
                            pageIndex = leftIdx,
                            colorFilter = activeFilter,
                            render = { getOrRenderPage(leftIdx, targetWidth = 960) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        if (rightIdx < pageCount) {
                            PdfPageImage(
                                pageIndex = rightIdx,
                                colorFilter = activeFilter,
                                render = { getOrRenderPage(rightIdx, targetWidth = 960) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            else -> {
                // Continuous vertical scroll mode
                LazyColumn(
                    state = verticalListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panX
                            translationY = panY
                        },
                    contentPadding = PaddingValues(vertical = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((0 until pageCount).toList(), key = { it }) { pageIdx ->
                        PdfPageImage(
                            pageIndex = pageIdx,
                            colorFilter = activeFilter,
                            render = { getOrRenderPage(pageIdx, targetWidth = 1180) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                        )
                    }
                }
            }
        }

        // Bedtime screen dimmer & warm amber blue-light tint (sits under top/bottom chrome)
        if (warmth > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9838).copy(alpha = warmth))
            )
        }
        if (dimmer > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimmer))
            )
        }

        // Top Bar
        AnimatedVisibility(visible = showChrome, modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZoroReadColors.Card.copy(alpha = 0.95f))
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ZoroReadColors.TextPrimary)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showJumpDialog = true }
                ) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val label = if (layoutMode == PdfLayoutMode.TWO_PAGE && currentPage + 1 < pageCount) {
                        "Pages ${currentPage + 1}–${currentPage + 2} of $pageCount (tap to jump)"
                    } else {
                        "Page ${currentPage + 1} of $pageCount (tap to jump)"
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent)
                }
                IconButton(onClick = onOpenMusic) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        "Reading Music",
                        tint = if (isMusicPlaying) ZoroReadColors.Accent else ZoroReadColors.TextPrimary
                    )
                }
                IconButton(onClick = {
                    isLandscape = !isLandscape
                    activity?.requestedOrientation = if (isLandscape) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }) {
                    Icon(Icons.Rounded.ScreenRotation, "Rotate", tint = if (isLandscape) ZoroReadColors.Accent else ZoroReadColors.TextPrimary)
                }
                IconButton(onClick = { showPageNoteDialog = true }) {
                    Icon(Icons.Rounded.EditNote, "Add page note / quote", tint = ZoroReadColors.Accent)
                }
                IconButton(onClick = {
                    onAddBookmark(0, currentPage, "Page ${currentPage + 1}", book.title)
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, "Bookmark page", tint = ZoroReadColors.Accent)
                }
                IconButton(onClick = onOpenChat) {
                    Icon(Icons.Rounded.Forum, "Book Chat", tint = ZoroReadColors.Accent)
                }
            }
        }

        // Bottom Bar
        AnimatedVisibility(visible = showChrome, modifier = Modifier.align(Alignment.BottomCenter)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZoroReadColors.Card.copy(alpha = 0.95f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                if (pageCount > 1) {
                    Slider(
                        value = currentPage.toFloat(),
                        onValueChange = { jumpToPage(it.toInt()) },
                        valueRange = 0f..(pageCount - 1).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = ZoroReadColors.Accent,
                            activeTrackColor = ZoroReadColors.Accent
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val step = if (layoutMode == PdfLayoutMode.TWO_PAGE) 2 else 1
                        jumpToPage(currentPage - step)
                    }, enabled = currentPage > 0) {
                        Icon(Icons.Rounded.ChevronLeft, "Previous", tint = ZoroReadColors.TextPrimary)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InkSurface(
                            shape = RoundedCornerShape(50),
                            color = ZoroReadColors.CardAlt,
                            onClick = { showStyleSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Tune, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(layoutMode.label, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextPrimary)
                            }
                        }
                        InkSurface(
                            shape = RoundedCornerShape(50),
                            color = ZoroReadColors.CardAlt,
                            onClick = { showBookmarks = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.BookmarkBorder, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${bookmarks.size}", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextPrimary)
                            }
                        }
                    }

                    IconButton(onClick = {
                        val step = if (layoutMode == PdfLayoutMode.TWO_PAGE) 2 else 1
                        jumpToPage(currentPage + step)
                    }, enabled = currentPage < pageCount - 1) {
                        Icon(Icons.Rounded.ChevronRight, "Next", tint = ZoroReadColors.TextPrimary)
                    }
                }
            }
        }
    }

    // Style & Reading Mode Bottom Sheet
    if (showStyleSheet) {
        ModalBottomSheet(onDismissRequest = { showStyleSheet = false }, containerColor = ZoroReadColors.Card) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("PDF Reading Style", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PAGE LAYOUT", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfLayoutMode.entries.forEach { mode ->
                            val selected = layoutMode == mode
                            val icon = when (mode) {
                                PdfLayoutMode.SINGLE -> Icons.Rounded.ViewCarousel
                                PdfLayoutMode.TWO_PAGE -> Icons.AutoMirrored.Rounded.MenuBook
                                PdfLayoutMode.VERTICAL -> Icons.Rounded.ViewAgenda
                            }
                            InkSurface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                                borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                                onClick = { onLayoutModeChange(mode) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(icon, null, tint = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary, modifier = Modifier.size(20.dp))
                                    Text(
                                        mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("COLOR FILTER", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PdfColorMode.entries) { mode ->
                            val selected = colorMode == mode
                            InkSurface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                                borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                                onClick = { onColorModeChange(mode) }
                            ) {
                                Text(
                                    mode.label,
                                    color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Keep Screen On", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        Text("Prevent display from sleeping while reading", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                    Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange)
                }

                Column {
                    Text("Screen Dimmer: ${(dimmer * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    Slider(
                        value = dimmer,
                        onValueChange = onDimmerChange,
                        valueRange = 0f..0.7f,
                        colors = SliderDefaults.colors(thumbColor = ZoroReadColors.Accent, activeTrackColor = ZoroReadColors.Accent)
                    )
                }

                Column {
                    Text("Warm Tint: ${(warmth * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    Slider(
                        value = warmth,
                        onValueChange = onWarmthChange,
                        valueRange = 0f..0.45f,
                        colors = SliderDefaults.colors(thumbColor = ZoroReadColors.Accent, activeTrackColor = ZoroReadColors.Accent)
                    )
                }

                Text(
                    "Tips: Swipe left/right or tap the edges to turn pages. Double-tap to zoom in or reset. Rotate for side-by-side two-page spread!",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoroReadColors.TextMuted
                )
            }
        }
    }

    // Jump to Page Dialog
    if (showJumpDialog) {
        var pageText by remember { mutableStateOf("${currentPage + 1}") }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            containerColor = ZoroReadColors.Card,
            title = { Text("Jump to Page", color = ZoroReadColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { pageText = it.filter(Char::isDigit) },
                    label = { Text("Page (1 – $pageCount)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pageText.toIntOrNull()?.let { jumpToPage(it - 1) }
                        showJumpDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                ) { Text("Go") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Cancel", color = ZoroReadColors.TextSecondary) }
            }
        )
    }

    if (showPageNoteDialog) {
        var quoteDraft by remember { mutableStateOf("") }
        var noteDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPageNoteDialog = false },
            containerColor = ZoroReadColors.Card,
            title = { Text("Note / Quote — Page ${currentPage + 1}", color = ZoroReadColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quoteDraft,
                        onValueChange = { quoteDraft = it },
                        label = { Text("Quote or passage") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = { Text("Your note (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                if (quoteDraft.isNotBlank()) {
                                    QuoteCardGenerator.shareQuoteCard(
                                        context = context,
                                        quote = quoteDraft,
                                        bookTitle = book.title,
                                        author = book.author,
                                        note = noteDraft.takeIf { it.isNotBlank() }
                                    )
                                }
                            },
                            enabled = quoteDraft.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Quote Card", color = ZoroReadColors.Accent)
                        }
                        TextButton(
                            onClick = {
                                if (quoteDraft.isNotBlank()) {
                                    onShareQuoteToChat(quoteDraft, noteDraft.takeIf { it.isNotBlank() })
                                    showPageNoteDialog = false
                                }
                            },
                            enabled = quoteDraft.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.Share, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("To Chat", color = ZoroReadColors.Accent)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (quoteDraft.isNotBlank() || noteDraft.isNotBlank()) {
                            onAddHighlight(
                                currentPage,
                                0,
                                "Page ${currentPage + 1}",
                                quoteDraft.ifBlank { noteDraft },
                                noteDraft.takeIf { it.isNotBlank() && quoteDraft.isNotBlank() },
                                "AMBER"
                            )
                        }
                        showPageNoteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPageNoteDialog = false }) { Text("Cancel", color = ZoroReadColors.TextSecondary) }
            }
        )
    }

    if (showBookmarks) {
        ModalBottomSheet(onDismissRequest = { showBookmarks = false }, containerColor = ZoroReadColors.Card) {
            var tab by remember { mutableIntStateOf(0) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Bookmarks (${bookmarks.size})", "Notes (${highlights.size})").forEachIndexed { idx, label ->
                        val selected = tab == idx
                        InkSurface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                            borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                            onClick = { tab = idx }
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    if (tab == 0) {
                        if (bookmarks.isEmpty()) {
                            item { Text("No saved pages yet.", color = ZoroReadColors.TextSecondary, modifier = Modifier.padding(vertical = 18.dp)) }
                        } else {
                            items(bookmarks, key = { it.id }) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            jumpToPage(bm.pageIndex)
                                            showBookmarks = false
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.BookmarkBorder, null, tint = ZoroReadColors.Accent)
                                    Spacer(Modifier.width(10.dp))
                                    Text(bm.label, color = ZoroReadColors.TextPrimary, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ZoroReadColors.TextSecondary)
                                    }
                                }
                            }
                        }
                    } else {
                        if (highlights.isEmpty()) {
                            item { Text("Tap the note icon in the top bar to save page quotes & notes.", color = ZoroReadColors.TextSecondary, modifier = Modifier.padding(vertical = 18.dp)) }
                        } else {
                            items(highlights, key = { "pnote_${it.id}" }) { hl ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ZoroReadColors.CardAlt)
                                        .clickable {
                                            jumpToPage(hl.chapterIndex)
                                            showBookmarks = false
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(hl.chapterTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ZoroReadColors.Accent)
                                    Text("\"${hl.quoteText}\"", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary)
                                    if (!hl.note.isNullOrBlank()) {
                                        Text("Note: ${hl.note}", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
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
                                            Icon(Icons.Rounded.Image, "Quote Card", tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onDeleteHighlight(hl.id) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ZoroReadColors.TextMuted, modifier = Modifier.size(16.dp))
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
}

@Composable
private fun PdfPageImage(
    pageIndex: Int,
    colorFilter: ColorFilter?,
    render: suspend () -> Bitmap?,
    modifier: Modifier = Modifier
) {
    var bmp by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(pageIndex) {
        bmp = render()
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val current = bmp
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(
                color = ZoroReadColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
