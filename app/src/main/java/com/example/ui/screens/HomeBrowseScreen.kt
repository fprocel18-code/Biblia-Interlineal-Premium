package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.NtTextFilterMode
import com.example.data.OtTextEdition
import com.example.ui.components.FastSearchField
import com.example.ui.theme.GentiumPlusFamily

private val GridTileShape = RoundedCornerShape(4.dp)

@Composable
fun HomeBrowseScreen(
    catalog: List<BibleBookMeta>,
    selectedBookId: String,
    selectedChapterKey: String,
    selectedVerseKey: String,
    activeBook: BookCorpus?,
    otTextEdition: OtTextEdition,
    ntTextFilterMode: NtTextFilterMode,
    onOtEditionChange: (OtTextEdition) -> Unit,
    onLoadBookChapters: suspend (String) -> BookCorpus?,
    onSelectBookAndNavigate: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterQuery by remember { mutableStateOf("") }
    var chosenBook by remember { mutableStateOf<BibleBookMeta?>(null) }
    var chosenChapterKey by remember { mutableStateOf<String?>(null) }
    var loadedBrowseBook by remember { mutableStateOf<BookCorpus?>(null) }
    var loadingBrowseBook by remember { mutableStateOf(false) }

    LaunchedEffect(chosenBook?.id, otTextEdition, ntTextFilterMode, activeBook?.id, activeBook?.testament) {
        val target = chosenBook
        val expectedTestament = when {
            target == null -> null
            target.testament == "LXX" && otTextEdition == OtTextEdition.HEBREW -> "HEB"
            else -> target.testament
        }
        if (target == null) {
            loadedBrowseBook = null
            loadingBrowseBook = false
        } else if (activeBook != null && activeBook.id == target.id && activeBook.testament == expectedTestament) {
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
        val lxxRows = remember(lxxBooks, columns) { lxxBooks.chunked(columns) }
        val ntRows = remember(ntBooks, columns) { ntBooks.chunked(columns) }

        if (chosenBook == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "home_search_bar", contentType = "search_bar") {
                    FastSearchField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = "Buscar libro bíblico (ej. Génesis, Juan, Salmos)…",
                        inputTestTag = "home_book_search_input",
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                if (lxxRows.isNotEmpty()) {
                    item(key = "header_lxx", contentType = "section_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ESCRITURAS HEBREOARAMEAS",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OtTextEdition.entries.forEach { ed ->
                                    val isSel = otTextEdition == ed
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 38.dp)
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                GridTileShape
                                            )
                                            .border(
                                                if (isSel) 1.5.dp else 0.5.dp,
                                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                GridTileShape
                                            )
                                            .clickable { onOtEditionChange(ed) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("home_ot_edition_${ed.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (ed == OtTextEdition.LXX) "Septuaginta LXX (Griego)" else "Hebreo Masorético (Interlineal)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(lxxRows.size, key = { "lxx_row_$it" }, contentType = { "book_row" }) { rowIdx ->
                        BookTileRow(
                            rowBooks = lxxRows[rowIdx],
                            columns = columns,
                            selectedBookId = selectedBookId,
                            onBookClick = {
                                chosenChapterKey = null
                                chosenBook = it
                            }
                        )
                    }
                }

                if (ntRows.isNotEmpty()) {
                    item(key = "header_nt", contentType = "section_header") {
                        Text(
                            text = "ESCRITURAS GRIEGAS CRISTIANAS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                    }
                    items(ntRows.size, key = { "nt_row_$it" }, contentType = { "book_row" }) { rowIdx ->
                        BookTileRow(
                            rowBooks = ntRows[rowIdx],
                            columns = columns,
                            selectedBookId = selectedBookId,
                            onBookClick = {
                                chosenChapterKey = null
                                chosenBook = it
                            }
                        )
                    }
                }

                if (lxxRows.isEmpty() && ntRows.isEmpty()) {
                    item(key = "home_empty", contentType = "empty") {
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
            val expectedTestament = if (book.testament == "LXX" && otTextEdition == OtTextEdition.HEBREW) "HEB" else book.testament
            val loadedMatches = loadedBrowseBook?.id == book.id && loadedBrowseBook?.testament == expectedTestament
            val chapCount = book.chaptersCount.let { if (it <= 0) 1 else it }
            val chapterKeys = remember(loadedBrowseBook, book.id, expectedTestament, chapCount) {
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
                        .padding(vertical = 2.dp),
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
                Spacer(modifier = Modifier.height(8.dp))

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
            val expectedTestament = if (book.testament == "LXX" && otTextEdition == OtTextEdition.HEBREW) "HEB" else book.testament
            val loadedMatches = loadedBrowseBook?.id == book.id && loadedBrowseBook?.testament == expectedTestament
            val chapterObj = remember(loadedBrowseBook, book.id, expectedTestament, chapterKey) {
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
                        .padding(vertical = 2.dp),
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
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Cargando versículos de ${book.nameEs}…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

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
                                shape = GridTileShape,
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
private fun BookTileRow(
    rowBooks: List<BibleBookMeta>,
    columns: Int,
    selectedBookId: String,
    onBookClick: (BibleBookMeta) -> Unit
) {
    val selectedBg = MaterialTheme.colorScheme.primaryContainer
    val altBg = MaterialTheme.colorScheme.secondaryContainer
    val defaultBg = MaterialTheme.colorScheme.surfaceVariant
    val selectedFg = MaterialTheme.colorScheme.onPrimaryContainer
    val altFg = MaterialTheme.colorScheme.onSecondaryContainer
    val defaultFg = MaterialTheme.colorScheme.onSurface
    val selectedBorder = MaterialTheme.colorScheme.primary
    val defaultBorder = MaterialTheme.colorScheme.outline

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        rowBooks.forEach { book ->
            val abbr = getBookAbbreviation(book.id, book.nameEs)
            val isSelected = book.id == selectedBookId
            val isAlt = book.group == "Históricos" ||
                book.group == "Profetas" ||
                book.group == "Hechos" ||
                book.group == "Epístolas Generales"
            val bg = when {
                isSelected -> selectedBg
                isAlt -> altBg
                else -> defaultBg
            }
            val fg = when {
                isSelected -> selectedFg
                isAlt -> altFg
                else -> defaultFg
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(bg, GridTileShape)
                    .border(if (isSelected) 1.5.dp else 0.5.dp, if (isSelected) selectedBorder else defaultBorder, GridTileShape)
                    .clickable { onBookClick(book) }
                    .padding(2.dp)
                    .testTag("book_card_${book.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = abbr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = fg,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        repeat(columns - rowBooks.size) {
            Spacer(modifier = Modifier.weight(1f))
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
    val selectedBg = MaterialTheme.colorScheme.primaryContainer
    val defaultBg = MaterialTheme.colorScheme.surfaceVariant
    val selectedFg = MaterialTheme.colorScheme.onPrimaryContainer
    val defaultFg = MaterialTheme.colorScheme.onSurface
    val selectedBorder = MaterialTheme.colorScheme.primary
    val defaultBorder = MaterialTheme.colorScheme.outline

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(rows.size, key = { "${tagPrefix}_row_$it" }, contentType = { "number_row" }) { rowIdx ->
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
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(if (isSelected) selectedBg else defaultBg, GridTileShape)
                            .border(if (isSelected) 1.5.dp else 0.5.dp, if (isSelected) selectedBorder else defaultBorder, GridTileShape)
                            .clickable { onTileClick(key) }
                            .padding(2.dp)
                            .testTag("${tagPrefix}_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayLabel,
                            style = tileTextStyle,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) selectedFg else defaultFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(columns - rowItems.size) {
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
        "lxx_judg_b" -> "Jue"
        "lxx_ruth" -> "Rut"
        "lxx_1sam" -> "1Sa"
        "lxx_2sam" -> "2Sa"
        "lxx_1kgs" -> "1Re"
        "lxx_2kgs" -> "2Re"
        "lxx_1chr" -> "1Cr"
        "lxx_2chr" -> "2Cr"
        "lxx_ezra" -> "Esd"
        "lxx_neh" -> "Neh"
        "lxx_esth" -> "Est"
        "lxx_job" -> "Job"
        "lxx_ps" -> "Sl"
        "lxx_prov" -> "Pr"
        "lxx_qoh" -> "Ec"
        "lxx_cant" -> "Can"
        "lxx_isa" -> "Is"
        "lxx_jer" -> "Jer"
        "lxx_lam" -> "Lam"
        "lxx_ezek" -> "Eze"
        "lxx_dan_th" -> "Da"
        "lxx_hos" -> "Os"
        "lxx_joel" -> "Joe"
        "lxx_amos" -> "Am"
        "lxx_obad" -> "Abd"
        "lxx_jonah" -> "Jon"
        "lxx_mic" -> "Miq"
        "lxx_nah" -> "Na"
        "lxx_hab" -> "Hab"
        "lxx_zeph" -> "Sof"
        "lxx_hag" -> "Ag"
        "lxx_zech" -> "Zac"
        "lxx_mal" -> "Mal"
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
