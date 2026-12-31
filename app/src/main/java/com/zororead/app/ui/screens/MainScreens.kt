package com.zororead.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.zororead.app.data.db.BlockedUserEntity
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.ChatRoomEntity
import com.zororead.app.data.db.SavedChatArchiveEntity
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.prefs.ReaderTheme
import com.zororead.app.data.stats.ReadingStatsState
import com.zororead.app.ui.BookFormatFilter
import com.zororead.app.ui.BookSortMode
import com.zororead.app.ui.DiscoverUiState
import com.zororead.app.ui.MainViewModel
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import com.zororead.app.ui.theme.ZoroReadThemePresets
import com.zororead.catalog.CatalogBook
import com.zororead.catalog.CatalogSource
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Topics = listOf("All", "Fiction", "Fantasy", "Sci-Fi", "Mystery", "Romance", "History", "Philosophy", "Horror")
private val LibraryFilters = listOf("All", "Reading", "Favorites", "EPUB", "PDF")

private val StarterClassics = listOf(
    CatalogBook(
        id = "gutenberg_1342",
        title = "Pride and Prejudice",
        author = "Jane Austen",
        coverUrl = "https://www.gutenberg.org/cache/epub/1342/pg1342.cover.medium.jpg",
        epubUrl = "https://www.gutenberg.org/ebooks/1342.epub3.images",
        txtUrl = "https://www.gutenberg.org/ebooks/1342.txt.utf-8",
        source = CatalogSource.GUTENDEX,
        publishYear = 1813
    ),
    CatalogBook(
        id = "gutenberg_84",
        title = "Frankenstein",
        author = "Mary Shelley",
        coverUrl = "https://www.gutenberg.org/cache/epub/84/pg84.cover.medium.jpg",
        epubUrl = "https://www.gutenberg.org/ebooks/84.epub3.images",
        txtUrl = "https://www.gutenberg.org/ebooks/84.txt.utf-8",
        source = CatalogSource.GUTENDEX,
        publishYear = 1818
    ),
    CatalogBook(
        id = "gutenberg_1661",
        title = "Sherlock Holmes",
        author = "Arthur Conan Doyle",
        coverUrl = "https://www.gutenberg.org/cache/epub/1661/pg1661.cover.medium.jpg",
        epubUrl = "https://www.gutenberg.org/ebooks/1661.epub3.images",
        txtUrl = "https://www.gutenberg.org/ebooks/1661.txt.utf-8",
        source = CatalogSource.GUTENDEX,
        publishYear = 1892
    ),
    CatalogBook(
        id = "gutenberg_345",
        title = "Dracula",
        author = "Bram Stoker",
        coverUrl = "https://www.gutenberg.org/cache/epub/345/pg345.cover.medium.jpg",
        epubUrl = "https://www.gutenberg.org/ebooks/345.epub3.images",
        txtUrl = "https://www.gutenberg.org/ebooks/345.txt.utf-8",
        source = CatalogSource.GUTENDEX,
        publishYear = 1897
    )
)

@Composable
fun LibraryScreen(
    books: List<BookEntity>,
    readingStats: ReadingStatsState = ReadingStatsState(),
    dailyGoalMinutes: Int = 15,
    isMusicPlaying: Boolean = false,
    onImportClick: () -> Unit,
    onOpenMusic: () -> Unit = {},
    onShareWrapped: () -> Unit = {},
    onOpenBook: (BookEntity) -> Unit,
    onOpenBookChat: (BookEntity) -> Unit,
    onSendBookDrop: (BookEntity) -> Unit = {},
    onToggleFavorite: (BookEntity) -> Unit,
    onDeleteBook: (BookEntity) -> Unit,
    onDownloadStarter: (CatalogBook) -> Unit = {},
    onExploreFree: () -> Unit
) {
    var activeFilter by remember { mutableStateOf("All") }
    val continueBook = remember(books) { books.firstOrNull { it.lastOpenedAt > 0L && it.progressPercent < 100 } }
    val filteredBooks = remember(books, activeFilter) {
        when (activeFilter) {
            "Reading" -> books.filter { it.progressPercent in 1..99 }
            "Favorites" -> books.filter { it.isFavorite }
            "EPUB" -> books.filter { it.format.equals("EPUB", true) || it.format.equals("TXT", true) }
            "PDF" -> books.filter { it.format.equals("PDF", true) }
            else -> books
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ZoroRead", style = MaterialTheme.typography.displaySmall, color = ZoroReadColors.TextPrimary)
                    Text("By @I914900HX", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InkSurface(
                        shape = CircleShape,
                        color = if (isMusicPlaying) ZoroReadColors.AccentSoft else ZoroReadColors.Card,
                        borderColor = if (isMusicPlaying) ZoroReadColors.Accent else ZoroReadColors.Border,
                        onClick = onOpenMusic
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            "Reading Music",
                            tint = ZoroReadColors.Accent,
                            modifier = Modifier.padding(9.dp).size(18.dp)
                        )
                    }
                    InkSurface(
                        shape = RoundedCornerShape(50),
                        color = ZoroReadColors.AccentSoft,
                        borderColor = ZoroReadColors.Accent.copy(alpha = 0.5f),
                        onClick = onImportClick
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.UploadFile, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Upload", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (readingStats.streakDays > 0 || readingStats.totalMinutes > 0 || readingStats.totalPagesRead > 0) {
                Spacer(Modifier.height(10.dp))
                InkSurface(shape = RoundedCornerShape(16.dp), color = ZoroReadColors.Card) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${readingStats.streakDays}d", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                            Text("Streak", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${readingStats.todayMinutes}m", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Today", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${readingStats.totalMinutes}m", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Total Read", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${readingStats.totalPagesRead}", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Pages", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val goalPct = (readingStats.todayMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (goalPct >= 1f) "Daily goal complete! (${readingStats.todayMinutes}/${dailyGoalMinutes}m)"
                        else "Daily goal: ${readingStats.todayMinutes}/${dailyGoalMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (goalPct >= 1f) ZoroReadColors.Success else ZoroReadColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onShareWrapped)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(13.dp))
                        Text("Wrapped", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { goalPct },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = if (goalPct >= 1f) ZoroReadColors.Success else ZoroReadColors.Accent,
                    trackColor = ZoroReadColors.CardAlt
                )
            }
            if (continueBook != null) {
                Spacer(Modifier.height(10.dp))
                InkSurface(
                    shape = RoundedCornerShape(22.dp),
                    color = ZoroReadColors.AccentSoft,
                    borderColor = ZoroReadColors.Accent.copy(alpha = 0.45f),
                    onClick = { onOpenBook(continueBook) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("CONTINUE READING", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                            Text(continueBook.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${continueBook.author} • ${continueBook.progressPercent}% done", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { (continueBook.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = ZoroReadColors.Accent,
                                trackColor = ZoroReadColors.CardAlt
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = { onOpenBook(continueBook) },
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) { Text("Read", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
            if (books.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilters) { flt ->
                        val selected = activeFilter == flt
                        InkSurface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.Card,
                            borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                            onClick = { activeFilter = flt }
                        ) {
                            Text(
                                flt,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (books.isEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                InkSurface(shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(48.dp))
                        Text("Your shelf is empty", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                        Text(
                            "Upload your own PDF, EPUB, or TXT files — or browse 79,000+ free books.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZoroReadColors.TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onImportClick,
                                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                            ) { Text("Upload File") }
                            TextButton(onClick = onExploreFree) {
                                Text("Browse Free Books", color = ZoroReadColors.Accent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("STARTER CLASSICS (TAP TO READ)", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(StarterClassics, key = { it.id }) { starter ->
                        InkSurface(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onDownloadStarter(starter) },
                            modifier = Modifier.width(126.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(146.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ZoroReadColors.CardAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = starter.coverUrl,
                                        contentDescription = starter.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(starter.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(starter.author, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredBooks, key = { it.id }) { book ->
                InkSurface(shape = RoundedCornerShape(20.dp), onClick = { onOpenBook(book) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 80.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZoroReadColors.CardAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            val coverModel = book.coverPathOrUrl?.let { path ->
                                if (path.startsWith("http")) path else File(path)
                            }
                            if (coverModel != null) {
                                AsyncImage(
                                    model = coverModel,
                                    contentDescription = book.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(book.format, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(book.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(book.author, style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(book.format, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent)
                                Text("${book.progressPercent}% read", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                            }
                            LinearProgressIndicator(
                                progress = { (book.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = ZoroReadColors.Accent,
                                trackColor = ZoroReadColors.CardAlt
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { onOpenBookChat(book) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Forum, "Discuss book", tint = ZoroReadColors.Accent, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { onSendBookDrop(book) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.Send, "Send to friend", tint = ZoroReadColors.Success, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onToggleFavorite(book) }, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    if (book.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    "Favorite",
                                    tint = if (book.isFavorite) Color(0xFFFF6B9D) else ZoroReadColors.TextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteBook(book) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove", tint = ZoroReadColors.TextMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiscoverScreen(
    state: DiscoverUiState,
    onQueryChange: (String) -> Unit,
    onTopicChange: (String) -> Unit,
    onFormatFilterChange: (BookFormatFilter) -> Unit,
    onSortModeChange: (BookSortMode) -> Unit,
    onSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectBook: (CatalogBook?) -> Unit,
    onDownloadBook: (CatalogBook, String?) -> Unit,
    onDiscussBook: (CatalogBook) -> Unit
) {
    val shownBooks = remember(state.books, state.formatFilter, state.sortMode) {
        state.visibleBooks
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Free Library", style = MaterialTheme.typography.displaySmall, color = ZoroReadColors.TextPrimary)
            Text("Instant search • Open Library + Project Gutenberg", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Type title or author...", color = ZoroReadColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ZoroReadColors.Accent) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, "Clear", tint = ZoroReadColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZoroReadColors.Accent,
                    unfocusedBorderColor = ZoroReadColors.Border,
                    focusedTextColor = ZoroReadColors.TextPrimary,
                    unfocusedTextColor = ZoroReadColors.TextPrimary
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Topics) { topic ->
                    val selected = state.topic == topic
                    InkSurface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.Card,
                        borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                        onClick = { onTopicChange(topic) }
                    ) {
                        Text(
                            topic,
                            color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Format filters (All / Free Only / EPUB / PDF)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BookFormatFilter.entries) { fmt ->
                    val selected = state.formatFilter == fmt
                    InkSurface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ZoroReadColors.Success.copy(alpha = 0.18f) else ZoroReadColors.CardAlt,
                        borderColor = if (selected) ZoroReadColors.Success else ZoroReadColors.Border,
                        onClick = { onFormatFilterChange(fmt) }
                    ) {
                        Text(
                            fmt.label,
                            color = if (selected) ZoroReadColors.Success else ZoroReadColors.TextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            // Sort methods (Relevance / Popular / A–Z / Newest / Oldest)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BookSortMode.entries) { mode ->
                    val selected = state.sortMode == mode
                    InkSurface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                        borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                        onClick = { onSortModeChange(mode) }
                    ) {
                        Text(
                            "Sort: ${mode.label}",
                            color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (state.isLoading && shownBooks.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZoroReadColors.Accent)
                }
            }
        }

        if (state.error != null && shownBooks.isEmpty()) {
            item {
                InkSurface(shape = RoundedCornerShape(16.dp)) {
                    Text(state.error, color = ZoroReadColors.Danger, modifier = Modifier.padding(14.dp))
                }
            }
        } else if (!state.isLoading && state.books.isNotEmpty() && shownBooks.isEmpty()) {
            item {
                InkSurface(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        "No books match \"${state.formatFilter.label}\" here. Try \"All Formats\" or another search.",
                        color = ZoroReadColors.TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        items(shownBooks, key = { it.id }) { book ->
            val isDownloading = state.downloadingBookId == book.id
            val canDownload = book.bestDownloadUrl != null
            InkSurface(shape = RoundedCornerShape(18.dp), onClick = { onSelectBook(book) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 54.dp, height = 78.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ZoroReadColors.CardAlt),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!book.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = book.coverUrl,
                                contentDescription = book.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ZoroReadColors.Accent)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(book.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(book.author, style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val formatsLabel = buildList {
                            if (book.hasEpub) add("EPUB")
                            if (book.hasPdf) add("PDF")
                            if (!book.hasEpub && !book.hasPdf && book.txtUrl != null) add("TXT")
                        }.joinToString(" / ")
                        Text(
                            if (canDownload) {
                                "FREE $formatsLabel${book.publishYear?.let { " • $it" }.orEmpty()}"
                            } else {
                                "Catalog only (chat or upload PDF)${book.publishYear?.let { " • $it" }.orEmpty()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (canDownload) ZoroReadColors.Success else ZoroReadColors.TextMuted
                        )
                        if (isDownloading) {
                            LinearProgressIndicator(
                                progress = { state.downloadProgress },
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = ZoroReadColors.Accent
                            )
                        }
                    }
                    if (canDownload) {
                        IconButton(onClick = { onDownloadBook(book, null) }, enabled = !isDownloading) {
                            if (isDownloading) {
                                CircularProgressIndicator(color = ZoroReadColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Rounded.CloudDownload, "Download & Read", tint = ZoroReadColors.Accent)
                            }
                        }
                    } else {
                        IconButton(onClick = { onDiscussBook(book) }) {
                            Icon(Icons.Rounded.Forum, "Discuss book", tint = ZoroReadColors.TextSecondary)
                        }
                    }
                }
            }
        }

        if (state.isLoading && state.books.isNotEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZoroReadColors.Accent, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        } else if (state.nextPage != null) {
            item {
                Button(
                    onClick = onLoadMore,
                    colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.CardAlt, contentColor = ZoroReadColors.Accent),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Load more books") }
            }
        }
    }

    state.selectedBook?.let { book ->
        Dialog(onDismissRequest = { onSelectBook(null) }) {
            InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(book.title, style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                    Text(book.author, style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.Accent)
                    val bookSummary = book.summary
                    if (!bookSummary.isNullOrBlank()) {
                        Text(bookSummary.take(360), style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextSecondary, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                    if (book.subjects.isNotEmpty()) {
                        Text(book.subjects.take(3).joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (book.hasEpub) {
                            Button(
                                onClick = { onDownloadBook(book, "EPUB") },
                                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B)),
                                modifier = Modifier.weight(1f)
                            ) { Text("Read EPUB") }
                        }
                        if (book.hasPdf) {
                            Button(
                                onClick = { onDownloadBook(book, "PDF") },
                                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.CardAlt, contentColor = ZoroReadColors.Accent),
                                modifier = Modifier.weight(1f)
                            ) { Text("Read PDF") }
                        }
                        if (!book.hasEpub && !book.hasPdf && book.txtUrl != null) {
                            Button(
                                onClick = { onDownloadBook(book, "TXT") },
                                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B)),
                                modifier = Modifier.weight(1f)
                            ) { Text("Read Free") }
                        }
                        TextButton(onClick = {
                            onSelectBook(null)
                            onDiscussBook(book)
                        }) {
                            Icon(Icons.Rounded.Forum, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Room", color = ZoroReadColors.Accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoomsScreen(
    localRooms: List<ChatRoomEntity>,
    publicRemoteRooms: List<ChatRoomEntity>,
    savedArchives: List<SavedChatArchiveEntity>,
    books: List<BookEntity>,
    unreadCounts: Map<String, Int> = emptyMap(),
    isSupabaseReady: Boolean,
    onOpenRoom: (roomId: String, title: String) -> Unit,
    onOpenRoomEntity: (ChatRoomEntity) -> Unit,
    onCreateRoom: (title: String, isPrivate: Boolean, isEphemeral: Boolean, linkedBookId: String?) -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenArchive: (SavedChatArchiveEntity) -> Unit,
    onDeleteArchive: (Long) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var inviteCodeInput by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Book Rooms", style = MaterialTheme.typography.displaySmall, color = ZoroReadColors.TextPrimary)
                    Text(
                        if (isSupabaseReady) "Live via Supabase (monitored)" else "Local mode — add Supabase keys in Settings",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSupabaseReady) ZoroReadColors.Success else ZoroReadColors.TextSecondary
                    )
                }
                InkSurface(
                    shape = RoundedCornerShape(50),
                    color = ZoroReadColors.AccentSoft,
                    borderColor = ZoroReadColors.Accent.copy(alpha = 0.5f),
                    onClick = { showCreateDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Room", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // Join Private Room by invite code
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inviteCodeInput,
                    onValueChange = { inviteCodeInput = it.uppercase().take(8) },
                    placeholder = { Text("Enter private invite code", color = ZoroReadColors.TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Key, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZoroReadColors.Accent,
                        unfocusedBorderColor = ZoroReadColors.Border,
                        focusedTextColor = ZoroReadColors.TextPrimary,
                        unfocusedTextColor = ZoroReadColors.TextPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (inviteCodeInput.isNotBlank()) {
                            onJoinByCode(inviteCodeInput)
                            inviteCodeInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                ) { Text("Join") }
            }
        }

        // General lounge
        item {
            InkSurface(
                shape = RoundedCornerShape(18.dp),
                onClick = { onOpenRoom(MainViewModel.GENERAL_ROOM_ID, "General Book Lounge") }
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Forum, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("General Book Lounge", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        Text("Public discussion for any book or hot take", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                    UnreadPill(unreadCounts[MainViewModel.GENERAL_ROOM_ID] ?: 0)
                }
            }
        }

        // Private & active hosted rooms
        val myPrivateOrEph = localRooms.filter { (it.isPrivate || it.isEphemeral) && it.roomId != MainViewModel.GENERAL_ROOM_ID }
        if (myPrivateOrEph.isNotEmpty()) {
            item { Text("PRIVATE / EPHEMERAL ROOMS", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted) }
            items(myPrivateOrEph, key = { "priv_${it.roomId}" }) { r ->
                InkSurface(shape = RoundedCornerShape(16.dp), onClick = { onOpenRoomEntity(r) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (r.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Forum,
                            null,
                            tint = ZoroReadColors.Accent
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                            Text(
                                buildString {
                                    if (r.isPrivate) append("Private")
                                    if (r.inviteCode != null) append(" • Code: ${r.inviteCode}")
                                    if (r.isEphemeral) append(" • Auto-deletes")
                                }.trimStart(' ', '•'),
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoroReadColors.Accent
                            )
                        }
                        UnreadPill(unreadCounts[r.roomId] ?: 0)
                    }
                }
            }
        }

        // Saved Timelines & Chat Archives
        if (savedArchives.isNotEmpty()) {
            item { Text("SAVED CHATS & TIMELINES (${savedArchives.size})", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted) }
            items(savedArchives, key = { "arc_${it.id}" }) { arc ->
                InkSurface(shape = RoundedCornerShape(16.dp), onClick = { onOpenArchive(arc) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, null, tint = ZoroReadColors.Accent)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(arc.roomTitle, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                            Text(
                                "${arc.messageCount} msgs • Saved ${dateFmt.format(Date(arc.savedAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoroReadColors.TextSecondary
                            )
                        }
                        IconButton(onClick = { onDeleteArchive(arc.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ZoroReadColors.TextMuted)
                        }
                    }
                }
            }
        }

        // Public rooms from Supabase
        val remotePublic = publicRemoteRooms.filterNot { it.roomId == MainViewModel.GENERAL_ROOM_ID }
        if (remotePublic.isNotEmpty()) {
            item { Text("LIVE PUBLIC ROOMS", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted) }
            items(remotePublic, key = { "pub_${it.roomId}" }) { r ->
                InkSurface(shape = RoundedCornerShape(16.dp), onClick = { onOpenRoomEntity(r) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Forum, null, tint = ZoroReadColors.Success)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                            Text("Host: ${r.hostName}", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                        UnreadPill(unreadCounts[r.roomId] ?: 0)
                    }
                }
            }
        }

        if (books.isNotEmpty()) {
            item { Text("YOUR BOOKS' ROOMS", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted) }
            items(books.take(6), key = { "brm_${it.id}" }) { book ->
                InkSurface(shape = RoundedCornerShape(16.dp), onClick = { onOpenRoom(book.chatRoomId, book.title) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ZoroReadColors.Accent)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(book.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Tap to open discussion", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                        UnreadPill(unreadCounts[book.chatRoomId] ?: 0)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var isPrivate by remember { mutableStateOf(true) }
        var isEphemeral by remember { mutableStateOf(true) }
        var linkFirstBook by remember { mutableStateOf(books.firstOrNull()?.id) }

        Dialog(onDismissRequest = { showCreateDialog = false }) {
            InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Create Discussion Room", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Room name") },
                        placeholder = { Text("e.g., Late Night Dune Talk") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private (invite code only)", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary)
                            Text("Hidden from public room list", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-destroy after reading", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary)
                            Text("Asks to save chat & timeline locally first", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                        Switch(checked = isEphemeral, onCheckedChange = { isEphemeral = it })
                    }
                    if (isEphemeral && books.isNotEmpty()) {
                        Text("Link to book (optional)", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(books.take(6)) { b ->
                                val selected = linkFirstBook == b.id
                                InkSurface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                                    borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                                    onClick = { linkFirstBook = if (selected) null else b.id }
                                ) {
                                    Text(
                                        b.title.take(18),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = ZoroReadColors.TextSecondary) }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onCreateRoom(
                                    title.ifBlank { "Private Book Chat" },
                                    isPrivate,
                                    isEphemeral,
                                    if (isEphemeral) linkFirstBook else null
                                )
                                showCreateDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) { Text("Create Room") }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: ReaderPrefsState,
    blockedUsers: List<BlockedUserEntity>,
    isSignedIn: Boolean,
    signedInEmail: String?,
    updateStatusText: String,
    isCheckingUpdate: Boolean,
    booksSizeText: String = "—",
    cacheSizeText: String = "—",
    onClearCache: () -> Unit = {},
    onNameChange: (String) -> Unit,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportDriveBackup: () -> Unit,
    onRestoreDriveBackup: () -> Unit,
    onPushCloudBackup: (password: String) -> Unit,
    onPullCloudBackup: (handle: String, password: String) -> Unit,
    onReaderThemeChange: (ReaderTheme) -> Unit,
    onAppThemeChange: (String) -> Unit = {},
    onDailyGoalChange: (Int) -> Unit = {},
    onToggleWelcomeScreen: (Boolean) -> Unit = {},
    onShareApp: () -> Unit = {},
    onUnblock: (String) -> Unit
) {
    var nameDraft by remember(prefs.chatDisplayName) { mutableStateOf(prefs.chatDisplayName) }
    var restoreHandle by remember(prefs.userHandle) { mutableStateOf(prefs.userHandle) }
    var restorePassword by remember { mutableStateOf("") }
    var showSyncPasswordDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.displaySmall, color = ZoroReadColors.TextPrimary)
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Theme", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ZoroReadThemePresets, key = { it.id }) { preset ->
                            val selected = prefs.appThemeId == preset.id
                            InkSurface(
                                shape = RoundedCornerShape(16.dp),
                                color = preset.card,
                                borderColor = if (selected) preset.accent else preset.border,
                                onClick = { onAppThemeChange(preset.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(preset.accent)
                                    )
                                    Text(
                                        preset.label,
                                        color = if (selected) preset.accent else preset.textPrimary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default Reading Theme", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReaderTheme.entries) { rt ->
                            val selected = prefs.readerTheme == rt
                            InkSurface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                                borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                                onClick = { onReaderThemeChange(rt) }
                            ) {
                                Text(
                                    rt.label,
                                    color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup & Cloud Restore", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                    Text(
                        if (prefs.lastBackupAt > 0L) "Last backup: ${dateFmt.format(Date(prefs.lastBackupAt))}"
                        else "Save reading progress, bookmarks, timelines & profile to Google Drive or Supabase Cloud.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroReadColors.TextSecondary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportDriveBackup,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B)),
                            modifier = Modifier.weight(1f)
                        ) { Text("Save to Drive", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = onRestoreDriveBackup,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.CardAlt, contentColor = ZoroReadColors.Accent),
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore File", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                    }
                    if (prefs.isSupabaseReady) {
                        Button(
                            onClick = { showSyncPasswordDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.CardAlt, contentColor = ZoroReadColors.Success),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Encrypt & Sync to Cloud", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                        OutlinedTextField(
                            value = restoreHandle,
                            onValueChange = { restoreHandle = it },
                            label = { Text("Restore @handle") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = restorePassword,
                                onValueChange = { restorePassword = it },
                                label = { Text("Backup password") },
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    onPullCloudBackup(restoreHandle, restorePassword)
                                    restorePassword = ""
                                },
                                enabled = restoreHandle.isNotBlank() && restorePassword.isNotBlank()
                            ) {
                                Text("Pull", color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Account & Sync", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                    Text(
                        if (isSignedIn) "Signed in as ${signedInEmail ?: "Reader"} • ZoroRead Cloud active"
                        else "Optional — sign in to protect your profile, follow requests & private cloud backups.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSignedIn) ZoroReadColors.Success else ZoroReadColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = {
                            nameDraft = it
                            onNameChange(it)
                        },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isSignedIn) {
                        TextButton(onClick = onSignOut) {
                            Text("Sign Out", color = ZoroReadColors.Danger, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = onOpenAuth,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) { Text("Sign In / Create Account") }
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp), onClick = onCheckUpdates) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CloudDownload, null, tint = ZoroReadColors.Accent)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Check for Updates", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        Text(updateStatusText, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(color = ZoroReadColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Privacy Note", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                    Text(
                        "Books you upload stay offline on your device. Chat room messages, profiles, follow requests, and optional cloud backups are stored in Supabase so rooms sync across users and spam can be moderated.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroReadColors.TextSecondary
                    )
                }
            }
        }

        if (blockedUsers.isNotEmpty()) {
            item {
                InkSurface(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Blocked Users (${blockedUsers.size})", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        blockedUsers.forEach { u ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(u.displayName, color = ZoroReadColors.TextSecondary)
                                Text(
                                    "Unblock",
                                    color = ZoroReadColors.Accent,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.clickable { onUnblock(u.usernameLower) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Daily Reading Goal", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(10, 15, 30, 60)) { mins ->
                            val selected = prefs.dailyGoalMinutes == mins
                            InkSurface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                                borderColor = if (selected) ZoroReadColors.Accent else ZoroReadColors.Border,
                                onClick = { onDailyGoalChange(mins) }
                            ) {
                                Text(
                                    "${mins} min/day",
                                    color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Welcome Screen on Launch", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        Text("Show Ayush's welcome note & quick setup on app open", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                    Switch(checked = prefs.showWelcomeScreen, onCheckedChange = onToggleWelcomeScreen)
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Storage & Cache", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        Text(
                            "Books: $booksSizeText • Cache: $cacheSizeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZoroReadColors.TextSecondary
                        )
                    }
                    TextButton(onClick = onClearCache) {
                        Text("Clear Cache", color = ZoroReadColors.Accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            InkSurface(shape = RoundedCornerShape(20.dp), onClick = onShareApp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = ZoroReadColors.Accent)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("ZoroRead v1.2.0", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                        Text("Made with love by Ayush (@I914900HX) • Tap to share app", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                }
            }
        }
    }

    if (showSyncPasswordDialog) {
        var pass1 by remember { mutableStateOf("") }
        var pass2 by remember { mutableStateOf("") }
        val matches = pass1.length >= 6 && pass1 == pass2
        Dialog(onDismissRequest = { showSyncPasswordDialog = false }) {
            InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Set Backup Password", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                    Text(
                        "Your backup for @${prefs.userHandle} is encrypted with AES-256 on your phone before uploading. Nobody can pull or read it without this password.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoroReadColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = pass1,
                        onValueChange = { pass1 = it },
                        label = { Text("Password (6+ chars)") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pass2,
                        onValueChange = { pass2 = it },
                        label = { Text("Confirm password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pass2.isNotEmpty() && pass1 != pass2) {
                        Text("Passwords don't match", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Danger)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showSyncPasswordDialog = false }) {
                            Text("Cancel", color = ZoroReadColors.TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onPushCloudBackup(pass1)
                                showSyncPasswordDialog = false
                            },
                            enabled = matches,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) { Text("Encrypt & Sync") }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnreadPill(count: Int) {
    if (count <= 0) return
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ZoroReadColors.Accent)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (count > 99) "99+" else "$count",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF161310),
            fontWeight = FontWeight.Bold
        )
    }
}
