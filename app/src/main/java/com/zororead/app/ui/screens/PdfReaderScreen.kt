package com.zororead.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.List
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.ui.theme.ZoroReadColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    book: BookEntity,
    nightFilter: Boolean,
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onToggleNightFilter: (Boolean) -> Unit,
    onProgressChanged: (chapter: Int, page: Int, totalPages: Int) -> Unit,
    onAddBookmark: (chapter: Int, page: Int, label: String, snippet: String?) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onOpenChat: () -> Unit
) {
    var renderer by remember(book.id) { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember(book.id) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember(book.id) { mutableIntStateOf(1) }
    var pageIndex by remember(book.id) { mutableIntStateOf(book.currentPage) }
    var bitmap by remember(book.id) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(book.id) { mutableStateOf<String?>(null) }
    var showChrome by remember { mutableStateOf(true) }
    var showBookmarks by remember { mutableStateOf(false) }

    var scale by remember(pageIndex) { mutableFloatStateOf(1f) }
    var offsetX by remember(pageIndex) { mutableFloatStateOf(0f) }
    var offsetY by remember(pageIndex) { mutableFloatStateOf(0f) }

    DisposableEffect(book.id) {
        runCatching {
            val fd = ParcelFileDescriptor.open(File(book.filePath), ParcelFileDescriptor.MODE_READ_ONLY)
            val r = PdfRenderer(fd)
            pfd = fd
            renderer = r
            pageCount = r.pageCount.coerceAtLeast(1)
            pageIndex = pageIndex.coerceIn(0, pageCount - 1)
        }.onFailure { err ->
            errorMsg = err.message ?: "Could not open PDF"
        }
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    LaunchedEffect(renderer, pageIndex) {
        val r = renderer ?: return@LaunchedEffect
        val safeIdx = pageIndex.coerceIn(0, r.pageCount - 1)
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                r.openPage(safeIdx).use { page ->
                    val targetW = 1440
                    val targetH = (page.height.toFloat() * (targetW.toFloat() / page.width.toFloat())).toInt()
                        .coerceIn(200, 3200)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }.getOrNull()
        }
        bitmap = rendered
        onProgressChanged(0, safeIdx, r.pageCount)
    }

    val invertMatrix = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightFilter) Color(0xFF0A0C10) else Color(0xFF1F232C))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                    scale = newScale
                    if (newScale > 1f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
            .clickable { showChrome = !showChrome }
    ) {
        when {
            errorMsg != null -> {
                Text(errorMsg ?: "Error", color = ZoroReadColors.Danger, modifier = Modifier.align(Alignment.Center).padding(24.dp))
            }
            bitmap == null -> {
                CircularProgressIndicator(color = ZoroReadColors.Accent, modifier = Modifier.align(Alignment.Center))
            }
            else -> {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    colorFilter = if (nightFilter) invertMatrix else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            }
        }

        AnimatedVisibility(visible = showChrome, modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZoroReadColors.Card.copy(alpha = 0.95f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ZoroReadColors.TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Page ${pageIndex + 1} of $pageCount", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                }
                IconButton(onClick = { onToggleNightFilter(!nightFilter) }) {
                    Icon(
                        if (nightFilter) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        "Invert PDF colors",
                        tint = ZoroReadColors.Accent
                    )
                }
                IconButton(onClick = {
                    onAddBookmark(0, pageIndex, "Page ${pageIndex + 1}", book.title)
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, "Bookmark page", tint = ZoroReadColors.Accent)
                }
                IconButton(onClick = onOpenChat) {
                    Icon(Icons.Rounded.Forum, "Book Chat", tint = ZoroReadColors.Accent)
                }
            }
        }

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
                        value = pageIndex.toFloat(),
                        onValueChange = { pageIndex = it.toInt().coerceIn(0, pageCount - 1) },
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
                    IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                        Icon(Icons.Rounded.ChevronLeft, "Previous page", tint = ZoroReadColors.TextPrimary)
                    }
                    Row(
                        modifier = Modifier
                            .background(ZoroReadColors.CardAlt, RoundedCornerShape(50))
                            .clickable { showBookmarks = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.List, null, tint = ZoroReadColors.Accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Bookmarks (${bookmarks.size})", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextPrimary)
                    }
                    IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                        Icon(Icons.Rounded.ChevronRight, "Next page", tint = ZoroReadColors.TextPrimary)
                    }
                }
            }
        }
    }

    if (showBookmarks) {
        ModalBottomSheet(onDismissRequest = { showBookmarks = false }, containerColor = ZoroReadColors.Card) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Bookmarks", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                if (bookmarks.isEmpty()) {
                    Text("No saved pages yet.", color = ZoroReadColors.TextSecondary, modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(bookmarks, key = { it.id }) { bm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pageIndex = bm.pageIndex.coerceIn(0, pageCount - 1)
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
                }
            }
        }
    }
}
