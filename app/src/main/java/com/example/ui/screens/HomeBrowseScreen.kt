package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.LaunchedEffect
import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.NtTextFilterMode
import com.example.ui.theme.GentiumPlusFamily

@Composable
fun HomeBrowseScreen(
    catalog: List<BibleBookMeta>,
    selectedBookId: String,
    selectedChapterKey: String,
    selectedVerseKey: String,
    activeBook: BookCorpus?,
    ntTextFilterMode: NtTextFilterMode,
    onLoadBookChapters: suspend (String) -> BookCorpus?,
    onSelectBookAndNavigate: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterQuery by remember { mutableStateOf("") }
    var chosenBook by remember { mutableStateOf<BibleBookMeta?>(null) }
    var chosenChapterKey by remember { mutableStateOf<String?>(null) }
    var loadedBrowseBook by remember { mutableStateOf<BookCorpus?>(null) }
    var loadingBrowseBook by remember { mutableStateOf(false) }

    LaunchedEffect(chosenBook?.id, ntTextFilterMode, activeBook?.id) {
        val target = chosenBook
        if (target == null) {
            loadedBrowseBook = null
            loadingBrowseBook = false
        } else if (activeBook != null && activeBook.id == target.id) {
            loadedBrowseBook = activeBook
            loadingBrowseBook = false
        } else {
            loadingBrowseBook = true
            loadedBrowseBook = onLoadBookChapters(target.id)
            loadingBrowseBook = false
        }
    }

    BackHandler(enabled = chosenChapterKey != null) {
        chosenChapterKey = null
    }
    BackHandler(enabled = chosenBook != null && chosenChapterKey == null) {
        chosenBook = null
    }

    val filteredBooks = remember(catalog, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) catalog
        else catalog.filter { b ->
            b.nameEs.lowercase().contains(q) ||
                b.nameGreek.lowercase().contains(q) ||
                b.group.lowercase().contains(q) ||
                getBookAbbreviation(b.id, b.nameEs).lowercase().contains(q)
        }
    }

    val lxxBooks = remember(filteredBooks) { filteredBooks.filter { it.testament == "LXX" } }
    val ntBooks = remember(filteredBooks) { filteredBooks.filter { it.testament == "NT" } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 8 else 6

        if (chosenBook == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "home_search_bar") {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_book_search_input"),
                        singleLine = true,
                        placeholder = { Text("Buscar libro bíblico (ej. Génesis, Juan, Salmos)…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(onClick = { filterQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (lxxBooks.isNotEmpty()) {
                    item(key = "header_lxx") {
                        Text(
                            text = "ESCRITURAS HEBREOARAMEAS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    item(key = "grid_lxx") {
                        BookTileGrid(
                            books = lxxBooks,
                            columns = columns,
                            selectedBookId = selectedBookId,
                            onBookClick = {
                                chosenChapterKey = null
                                chosenBook = it
                            }
                        )
                    }
                }

                if (ntBooks.isNotEmpty()) {
                    item(key = "header_nt") {
                        Text(
                            text = "ESCRITURAS GRIEGAS CRISTIANAS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    item(key = "grid_nt") {
                        BookTileGrid(
                            books = ntBooks,
                            columns = columns,
                            selectedBookId = selectedBookId,
                            onBookClick = {
                                chosenChapterKey = null
                                chosenBook = it
                            }
                        )
                    }
                }

                if (lxxBooks.isEmpty() && ntBooks.isEmpty()) {
                    item(key = "home_empty") {
                        Text(
                            text = "No se encontraron libros para «$filterQuery».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }
            }
        } else if (chosenChapterKey == null) {
            val book = chosenBook!!
            val loadedMatches = loadedBrowseBook?.id == book.id
            val chapCount = book.chaptersCount.let { if (it <= 0) 1 else it }
            val chapterKeys = remember(loadedBrowseBook, book.id, chapCount) {
                if (loadedMatches && loadedBrowseBook!!.chapters.isNotEmpty()) {
                    loadedBrowseBook!!.chapters.map { it.c }
                } else {
                    (1..chapCount).map { it.toString() }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { chosenBook = null },
                        modifier = Modifier.testTag("chapters_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver a libros",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.nameEs,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${book.nameGreek} · ${chapterKeys.size} capítulos",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (loadingBrowseBook && !loadedMatches) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Spacer(modifier = Modifier.height(10.dp))

                NumberTileGrid(
                    keys = chapterKeys,
                    columns = columns,
                    selectedKey = if (book.id == selectedBookId) selectedChapterKey else null,
                    tagPrefix = "chapter_btn",
                    labelFormatter = { if (it == "Prolog") "Pról." else it },
                    onTileClick = { chKey -> chosenChapterKey = chKey },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val book = chosenBook!!
            val chapterKey = chosenChapterKey!!
            val loadedMatches = loadedBrowseBook?.id == book.id
            val chapterObj = remember(loadedBrowseBook, book.id, chapterKey) {
                if (loadedMatches) loadedBrowseBook!!.chapters.firstOrNull { it.c == chapterKey }
                else null
            }
            val verseKeys = remember(chapterObj) {
                chapterObj?.vs?.map { it.v } ?: emptyList()
            }
            val chDisplay = if (chapterKey == "Prolog") "Prólogo" else "Capítulo $chapterKey"

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { chosenChapterKey = null },
                        modifier = Modifier.testTag("verses_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver a capítulos",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${book.nameEs} · $chDisplay",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                loadingBrowseBook && !loadedMatches -> "${book.nameGreek} · Cargando versículos…"
                                verseKeys.isNotEmpty() -> "${book.nameGreek} · ${verseKeys.size} versículos"
                                else -> book.nameGreek
                            },
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (loadingBrowseBook && !loadedMatches) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Cargando versículos de ${book.nameEs}…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (verseKeys.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No se pudieron cargar los versículos de este capítulo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onSelectBookAndNavigate(book.id, chapterKey, "1") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Abrir capítulo")
                            }
                        }
                    } else {
                        NumberTileGrid(
                            keys = verseKeys,
                            columns = columns,
                            selectedKey = if (book.id == selectedBookId && chapterKey == selectedChapterKey) {
                                selectedVerseKey
                            } else {
                                null
                            },
                            tagPrefix = "verse_btn",
                            labelFormatter = { it },
                            onTileClick = { vKey ->
                                onSelectBookAndNavigate(book.id, chapterKey, vKey)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberTileGrid(
    keys: List<String>,
    columns: Int,
    selectedKey: String?,
    tagPrefix: String,
    labelFormatter: (String) -> String,
    onTileClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(keys, columns) { keys.chunked(columns) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(rows.size, key = { "${tagPrefix}_row_$it" }) { rowIdx ->
            val rowItems = rows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowItems.forEach { key ->
                    val isSelected = key == selectedKey
                    val displayLabel = labelFormatter(key)
                    val tileTextStyle = when {
                        displayLabel.length >= 4 -> MaterialTheme.typography.labelMedium
                        displayLabel.length == 3 -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.titleMedium
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onTileClick(key) }
                            .testTag("${tagPrefix}_$key"),
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            }
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayLabel,
                                style = tileTextStyle,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BookTileGrid(
    books: List<BibleBookMeta>,
    columns: Int,
    selectedBookId: String,
    onBookClick: (BibleBookMeta) -> Unit
) {
    val rows = remember(books, columns) { books.chunked(columns) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        rows.forEach { rowBooks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowBooks.forEach { book ->
                    val abbr = getBookAbbreviation(book.id, book.nameEs)
                    val isSelected = book.id == selectedBookId
                    val isAlternateGroup = book.group in setOf(
                        "Históricos",
                        "Profetas",
                        "Hechos",
                        "Epístolas Generales"
                    )
                    val tileColor = when {
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        isAlternateGroup -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val textColor = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        isAlternateGroup -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val borderColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onBookClick(book) }
                            .testTag("book_card_${book.id}"),
                        shape = RoundedCornerShape(4.dp),
                        color = tileColor,
                        border = BorderStroke(if (isSelected) 1.5.dp else 0.5.dp, borderColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = abbr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = textColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(columns - rowBooks.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun getBookAbbreviation(id: String, nameEs: String): String {
    return when (id) {
        "lxx_gen" -> "Gé"
        "lxx_exod" -> "Éx"
        "lxx_lev" -> "Le"
        "lxx_num" -> "Nú"
        "lxx_deut" -> "Dt"
        "lxx_josh_b" -> "Jos"
        "lxx_josh_a" -> "JosA"
        "lxx_judg_b" -> "Jue"
        "lxx_judg_a" -> "JueA"
        "lxx_ruth" -> "Rut"
        "lxx_1sam" -> "1Sa"
        "lxx_2sam" -> "2Sa"
        "lxx_1kgs" -> "1Re"
        "lxx_2kgs" -> "2Re"
        "lxx_1chr" -> "1Cr"
        "lxx_2chr" -> "2Cr"
        "lxx_1esdr" -> "1Esd"
        "lxx_2esdr" -> "Esd"
        "lxx_esth" -> "Est"
        "lxx_jdt" -> "Jdt"
        "lxx_tob_ba" -> "Tob"
        "lxx_tob_s" -> "TobS"
        "lxx_1mac" -> "1Mac"
        "lxx_2mac" -> "2Mac"
        "lxx_3mac" -> "3Mac"
        "lxx_4mac" -> "4Mac"
        "lxx_ps" -> "Sl"
        "lxx_odes" -> "Odas"
        "lxx_prov" -> "Pr"
        "lxx_qoh" -> "Ec"
        "lxx_cant" -> "Can"
        "lxx_job" -> "Job"
        "lxx_wis" -> "Sab"
        "lxx_sir" -> "Sir"
        "lxx_pssol" -> "SalS"
        "lxx_hos" -> "Os"
        "lxx_mic" -> "Miq"
        "lxx_amos" -> "Am"
        "lxx_joel" -> "Joe"
        "lxx_jonah" -> "Jon"
        "lxx_obad" -> "Abd"
        "lxx_nah" -> "Na"
        "lxx_hab" -> "Hab"
        "lxx_zeph" -> "Sof"
        "lxx_hag" -> "Ag"
        "lxx_zech" -> "Zac"
        "lxx_mal" -> "Mal"
        "lxx_isa" -> "Is"
        "lxx_jer" -> "Jer"
        "lxx_bar" -> "Bar"
        "lxx_epjer" -> "CJer"
        "lxx_lam" -> "Lam"
        "lxx_ezek" -> "Eze"
        "lxx_sus_og" -> "Sus"
        "lxx_sus_th" -> "SusΘ"
        "lxx_dan_og" -> "Da"
        "lxx_dan_th" -> "DaΘ"
        "lxx_bel_og" -> "Bel"
        "lxx_bel_th" -> "BelΘ"
        "nt_mat" -> "Mt"
        "nt_mrk" -> "Mr"
        "nt_luk" -> "Lu"
        "nt_jhn" -> "Jn"
        "nt_act" -> "Hch"
        "nt_rom" -> "Ro"
        "nt_1co" -> "1Co"
        "nt_2co" -> "2Co"
        "nt_gal" -> "Gál"
        "nt_eph" -> "Ef"
        "nt_php" -> "Flp"
        "nt_col" -> "Col"
        "nt_1th" -> "1Te"
        "nt_2th" -> "2Te"
        "nt_1ti" -> "1Ti"
        "nt_2ti" -> "2Ti"
        "nt_tit" -> "Tit"
        "nt_phm" -> "Flm"
        "nt_heb" -> "Heb"
        "nt_jas" -> "Stg"
        "nt_1pe" -> "1Pe"
        "nt_2pe" -> "2Pe"
        "nt_1jn" -> "1Jn"
        "nt_2jn" -> "2Jn"
        "nt_3jn" -> "3Jn"
        "nt_jud" -> "Jud"
        "nt_rev" -> "Ap"
        else -> nameEs.take(3)
    }
}
