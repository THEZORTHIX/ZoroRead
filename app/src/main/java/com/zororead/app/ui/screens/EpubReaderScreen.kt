package com.zororead.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.List
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zororead.app.data.books.EpubParser
import com.zororead.app.data.books.ParsedBook
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.prefs.ReaderTheme
import com.zororead.app.ui.theme.palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpubReaderScreen(
    book: BookEntity,
    prefs: ReaderPrefsState,
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onProgressChanged: (chapter: Int, page: Int, totalPages: Int) -> Unit,
    onAddBookmark: (chapter: Int, page: Int, label: String, snippet: String?) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onOpenChat: () -> Unit,
    onThemeChange: (ReaderTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onSerifToggle: (Boolean) -> Unit
) {
    val pal = prefs.readerTheme.palette()
    var parsed by remember(book.id) { mutableStateOf<ParsedBook?>(null) }
    var currentChapter by remember(book.id) { mutableIntStateOf(book.currentChapter) }
    var showChrome by remember { mutableStateOf(true) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(book.id) {
        parsed = withContext(Dispatchers.IO) {
            EpubParser.parseBook(File(book.filePath), book.format, book.title, book.author)
        }
    }

    val chapterCount = parsed?.chapters?.size ?: 1
    val safeChapter = currentChapter.coerceIn(0, (chapterCount - 1).coerceAtLeast(0))
    val activeChapter = parsed?.chapters?.getOrNull(safeChapter)

    LaunchedEffect(safeChapter, parsed) {
        if (parsed != null) {
            listState.scrollToItem(0)
            onProgressChanged(safeChapter, safeChapter, chapterCount)
        }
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
                    start = 22.dp,
                    end = 22.dp,
                    top = 92.dp,
                    bottom = 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Spacer(Modifier.height(10.dp))
                }

                itemsIndexed(activeChapter?.paragraphs.orEmpty()) { _, para ->
                    Text(
                        text = para,
                        fontFamily = fontFamily,
                        fontSize = prefs.fontSizeSp.sp,
                        lineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp,
                        color = pal.text
                    )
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
                                    .clickable { currentChapter = safeChapter - 1 }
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
                                    .clickable { currentChapter = safeChapter + 1 }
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

        // Top Bar
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.surface.copy(alpha = 0.96f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = pal.text)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        book.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = pal.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Chapter ${safeChapter + 1} of $chapterCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textMuted
                    )
                }
                IconButton(onClick = {
                    val snippet = activeChapter?.paragraphs?.firstOrNull()?.take(80)
                    onAddBookmark(safeChapter, safeChapter, activeChapter?.title ?: "Ch ${safeChapter + 1}", snippet)
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, "Bookmark", tint = pal.accent)
                }
                IconButton(onClick = onOpenChat) {
                    Icon(Icons.Rounded.Forum, "Book Chat", tint = pal.accent)
                }
            }
        }

        // Bottom Bar
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = pal.accent,
                    trackColor = pal.textMuted.copy(alpha = 0.25f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showTocSheet = true }) {
                        Icon(Icons.Rounded.List, "Chapters & Bookmarks", tint = pal.text)
                    }
                    Text(
                        "${(progress * 100).toInt()}% read",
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

    if (showTocSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false },
            containerColor = pal.surface
        ) {
            var tab by remember { mutableIntStateOf(0) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Chapters (${chapterCount})", "Bookmarks (${bookmarks.size})").forEachIndexed { idx, label ->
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
                    if (tab == 0) {
                        items(parsed?.chapters.orEmpty()) { ch ->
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
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    null,
                                    tint = if (isCurrent) pal.accent else pal.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    ch.title,
                                    color = if (isCurrent) pal.accent else pal.text,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (bookmarks.isEmpty()) {
                        item {
                            Text(
                                "No bookmarks yet. Tap the bookmark icon in the top bar while reading.",
                                color = pal.textMuted,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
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
                                    bm.snippet?.let {
                                        Text(it, color = pal.textMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = pal.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStyleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStyleSheet = false },
            containerColor = pal.surface
        ) {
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
                            Text(
                                rt.label,
                                color = if (selected) rtPal.accent else rtPal.text,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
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
            }
        }
    }
}
