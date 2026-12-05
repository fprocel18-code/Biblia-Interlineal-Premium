package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.NtTextFilterMode
import com.example.data.VerseData
import com.example.data.WordData
import com.example.ui.InterlinearMode
import com.example.ui.components.BookPickerDialog
import com.example.ui.components.FilterToggleChip
import com.example.ui.components.ScholarCard
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.utils.CcatParser
import com.example.utils.PosCategory
import java.text.NumberFormat
import java.util.Locale

private enum class TestamentFilter(val label: String) {
    ALL("Todo"),
    LXX("AT Septuaginta (59)"),
    NT("NT Griego (27)")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterlinearScreen(
    batchVerses: List<VerseData>,
    catalog: List<BibleBookMeta>,
    activeBook: BookCorpus?,
    activeBookId: String,
    corpusWords: List<WordData>,
    loadingBook: Boolean,
    selectedWordId: String?,
    mode: InterlinearMode,
    activeChapterKey: String,
    activeVerseKey: String,
    ntTextFilterMode: NtTextFilterMode,
    translatedGlossMap: Map<String, String>,
    autoTranslateStepBible: Boolean,
    onSelectBook: (String) -> Unit,
    onSelectWord: (WordData, String) -> Unit,
    onModeChange: (InterlinearMode) -> Unit,
    onNtFilterModeChange: (NtTextFilterMode) -> Unit,
    onNavigate: (String, String) -> Unit,
    onOpenLearnModule: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTranslit by remember { mutableStateOf(true) }
    var showGloss by remember { mutableStateOf(true) }
    var showMorph by remember { mutableStateOf(true) }
    var showBeginnerTags by remember { mutableStateOf(false) }
    var testamentFilter by remember { mutableStateOf(TestamentFilter.ALL) }
    val expandedNotes = remember { mutableStateMapOf(1 to true) }
    var showVerseSyntaxHelper by remember { mutableStateOf(true) }
    var showBookDialog by remember { mutableStateOf(false) }
    var showChapterMenu by remember { mutableStateOf(false) }
    var showVerseMenu by remember { mutableStateOf(false) }

    val filteredCatalog = remember(catalog, testamentFilter) {
        when (testamentFilter) {
            TestamentFilter.ALL -> catalog
            TestamentFilter.LXX -> catalog.filter { it.testament == "LXX" }
            TestamentFilter.NT -> catalog.filter { it.testament == "NT" }
        }
    }

    val activeBookMeta = remember(catalog, activeBookId) {
        catalog.find { it.id == activeBookId }
    }

    val chapters = activeBook?.chapters ?: emptyList()
    val safeChapterIdx = chapters.indexOfFirst { it.c == activeChapterKey }.let { if (it >= 0) it else 0 }
    val currentChapterObj = chapters.getOrNull(safeChapterIdx)
    val versesInChapter = currentChapterObj?.vs ?: emptyList()
    val safeVerseIdx = versesInChapter.indexOfFirst { it.v == activeVerseKey }.let { if (it >= 0) it else 0 }
    val currentVerseRaw = versesInChapter.getOrNull(safeVerseIdx)

    val verseBeginnerStats = remember(corpusWords) {
        if (corpusWords.isEmpty()) null
        else {
            val verbs = mutableListOf<WordData>()
            var nounsOrArts = 0
            var connectors = 0
            for (w in corpusWords) {
                when (CcatParser.buildPedagogicalGuide(w).posCategory) {
                    PosCategory.VERB -> verbs.add(w)
                    PosCategory.NOUN_OR_ARTICLE -> nounsOrArts += 1
                    PosCategory.CONNECTOR -> connectors += 1
                    PosCategory.ADJ_OR_PRON -> {}
                }
            }
            Triple(verbs, nounsOrArts, connectors)
        }
    }

    val isAtFirstVerse = safeChapterIdx == 0 && safeVerseIdx == 0
    val isAtLastVerse = safeChapterIdx == chapters.lastIndex && safeVerseIdx == versesInChapter.lastIndex

    val verseDisplayRef = if (currentVerseRaw != null && activeBook != null) {
        val spSuffix = if (currentVerseRaw.sp.isNotEmpty() && currentVerseRaw.sp != currentVerseRaw.gr) {
            " (${currentVerseRaw.sp})"
        } else {
            " (${currentVerseRaw.gr})"
        }
        "${activeBook.nameEs} ${currentVerseRaw.gr}$spSuffix"
    } else ""

    val isBatch1EligibleVerse = activeBookId == "lxx_gen" &&
        activeChapterKey == "1" &&
        activeVerseKey in listOf("1", "2", "3", "4", "5")

    if (showBookDialog) {
        BookPickerDialog(
            books = filteredCatalog,
            selectedBookId = activeBookId,
            onSelectBook = { bookId, chapterKey ->
                onSelectBook(bookId)
                onNavigate(chapterKey, "1")
                onModeChange(InterlinearMode.CORPUS)
            },
            onDismiss = { showBookDialog = false }
        )
    }

    val listState = rememberLazyListState()

    LaunchedEffect(mode, activeBookId, activeChapterKey, activeVerseKey, batchVerses.size) {
        if (mode == InterlinearMode.BATCH1 && activeBookId == "lxx_gen" && activeChapterKey == "1") {
            val idx = batchVerses.indexOfFirst { it.verseGreek.toString() == activeVerseKey }
            if (idx > 0) {
                listState.scrollToItem(idx + 1)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toolbar Card
        item(key = "toolbar") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SegmentedTabs(
                        items = listOf(
                            InterlinearMode.BATCH1 to "Tanda 1: Gn 1:1–5",
                            InterlinearMode.CORPUS to "Corpus (${catalog.size.takeIf { it > 0 } ?: 86} libros)"
                        ),
                        selected = mode,
                        onSelect = onModeChange,
                        tagPrefix = "mode"
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterToggleChip(
                            label = "Transliteración",
                            selected = showTranslit,
                            onClick = { showTranslit = !showTranslit },
                            modifier = Modifier.testTag("toggle_translit")
                        )
                        FilterToggleChip(
                            label = "Glosa",
                            selected = showGloss,
                            onClick = { showGloss = !showGloss },
                            modifier = Modifier.testTag("toggle_gloss")
                        )
                        FilterToggleChip(
                            label = "Morfología",
                            selected = showMorph,
                            onClick = { showMorph = !showMorph },
                            modifier = Modifier.testTag("toggle_morph")
                        )
                        FilterToggleChip(
                            label = "Guía visual",
                            selected = showBeginnerTags,
                            onClick = { showBeginnerTags = !showBeginnerTags },
                            useSecondaryAccent = true,
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_school),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (showBeginnerTags) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            },
                            modifier = Modifier.testTag("toggle_beginner_tags")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Testament filter & book stats
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TestamentFilter.entries.forEach { tf ->
                            val tfLabel = if (tf == TestamentFilter.ALL) {
                                "Todo (${catalog.size.takeIf { it > 0 } ?: 86})"
                            } else tf.label
                            val active = testamentFilter == tf
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        testamentFilter = tf
                                        if (tf != TestamentFilter.ALL &&
                                            activeBookMeta != null &&
                                            activeBookMeta.testament != tf.name
                                        ) {
                                            catalog.firstOrNull { it.testament == tf.name }?.let { first ->
                                                onSelectBook(first.id)
                                                onModeChange(InterlinearMode.CORPUS)
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tfLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (activeBookMeta != null) {
                        val nf = NumberFormat.getIntegerInstance(Locale("es", "ES"))
                        Text(
                            text = "${activeBookMeta.chaptersCount} caps. · ${activeBookMeta.versesCount} vers. · ${nf.format(activeBookMeta.wordsCount)} palabras",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (activeBookMeta?.testament == "NT") {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Filtro de textos NT (omisión de espurios TR):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NtTextFilterMode.entries.forEach { ntMode ->
                                    val active = ntTextFilterMode == ntMode
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onNtFilterModeChange(ntMode) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ntMode.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = when (ntTextFilterMode) {
                                    NtTextFilterMode.NA28 ->
                                        "Activo: lectura crítica NA28 (omite añadidos exclusivos de TR/Biz., como Hch 8:37, Ap 1:11 «Alfa y Omega» o 1 Jn 5:7-8)."
                                    NtTextFilterMode.TR ->
                                        "Activo: Textus Receptus (incluye añadidos tradicionales del TR y omite variantes exclusivas de NA28)."
                                    NtTextFilterMode.TAGNT ->
                                        "Activo: texto combinado TAGNT completo (NA28 + TR + Bizantino juntos)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Book / Chapter / Verse Selectors
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showBookDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("book_selector_button")
                        ) {
                            Text(
                                text = activeBookMeta?.let { "${it.nameEs} · ${it.nameGreek}" } ?: "Génesis",
                                fontFamily = GentiumPlusFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Cambiar libro",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (mode == InterlinearMode.CORPUS && activeBook != null && chapters.isNotEmpty()) {
                            Box {
                                OutlinedButton(
                                    onClick = { showChapterMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("chapter_selector_button")
                                ) {
                                    val chLabel = if (currentChapterObj?.c == "Prolog") "Prólogo" else "Cap. ${currentChapterObj?.c ?: activeChapterKey}"
                                    Text(chLabel, color = MaterialTheme.colorScheme.onSurface)
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Cambiar capítulo")
                                }
                                DropdownMenu(
                                    expanded = showChapterMenu,
                                    onDismissRequest = { showChapterMenu = false }
                                ) {
                                    chapters.forEach { ch ->
                                        DropdownMenuItem(
                                            text = { Text(if (ch.c == "Prolog") "Prólogo" else "Capítulo ${ch.c}") },
                                            onClick = {
                                                showChapterMenu = false
                                                val firstV = ch.vs.firstOrNull()?.v ?: "1"
                                                onNavigate(ch.c, firstV)
                                            }
                                        )
                                    }
                                }
                            }

                            Box {
                                OutlinedButton(
                                    onClick = { showVerseMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("verse_selector_button")
                                ) {
                                    val vLabel = if (currentVerseRaw != null && currentVerseRaw.sp.isNotEmpty() && currentVerseRaw.sp != currentVerseRaw.gr) {
                                        "Vers. ${currentVerseRaw.gr} (${currentVerseRaw.sp})"
                                    } else {
                                        "Vers. ${currentVerseRaw?.v ?: activeVerseKey}"
                                    }
                                    Text(vLabel, color = MaterialTheme.colorScheme.onSurface)
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Cambiar versículo")
                                }
                                DropdownMenu(
                                    expanded = showVerseMenu,
                                    onDismissRequest = { showVerseMenu = false }
                                ) {
                                    versesInChapter.forEach { v ->
                                        val label = if (v.sp.isNotEmpty() && v.sp != v.gr) "${v.gr} (${v.sp})" else v.v
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                showVerseMenu = false
                                                onNavigate(currentChapterObj?.c ?: activeChapterKey, v.v)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (mode == InterlinearMode.CORPUS) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (safeVerseIdx > 0) {
                                        onNavigate(currentChapterObj!!.c, versesInChapter[safeVerseIdx - 1].v)
                                    } else if (safeChapterIdx > 0) {
                                        val prevCh = chapters[safeChapterIdx - 1]
                                        prevCh.vs.lastOrNull()?.let { onNavigate(prevCh.c, it.v) }
                                    }
                                },
                                enabled = !isAtFirstVerse && activeBook != null,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prev_verse_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                Text("Anterior")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (safeVerseIdx < versesInChapter.lastIndex) {
                                        onNavigate(currentChapterObj!!.c, versesInChapter[safeVerseIdx + 1].v)
                                    } else if (safeChapterIdx < chapters.lastIndex) {
                                        val nextCh = chapters[safeChapterIdx + 1]
                                        nextCh.vs.firstOrNull()?.let { onNavigate(nextCh.c, it.v) }
                                    }
                                },
                                enabled = !isAtLastVerse && activeBook != null,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("next_verse_button")
                            ) {
                                Text("Siguiente")
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Textual marks legend
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Marcas textuales:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LegendMark("*", "variante registrada", MaterialTheme.colorScheme.primary)
                        LegendMark("+", "prefijo reconstruido", MaterialTheme.colorScheme.onSurface)
                        LegendMark("†", "término cargado", MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }

        // Mode 1: Batch 1 (Gn 1:1-5)
        if (mode == InterlinearMode.BATCH1) {
            items(batchVerses, key = { it.verseGreek }) { verse ->
                val notesOpen = expandedNotes[verse.verseGreek] == true
                ScholarCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Verse header
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = verse.refDisplay,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = verse.bookGreek,
                                    fontFamily = GentiumPlusFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = verse.tvtmsNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Interlinear Flow
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            verse.words.forEach { w ->
                                WordInterlinearTile(
                                    word = w,
                                    isSelected = selectedWordId == w.id,
                                    showTranslit = showTranslit,
                                    showGloss = showGloss,
                                    showMorph = showMorph,
                                    showBeginnerTag = showBeginnerTags,
                                    translatedGlossMap = translatedGlossMap,
                                    autoTranslateStepBible = autoTranslateStepBible,
                                    onClick = { onSelectWord(w, verse.refDisplay) }
                                )
                            }
                        }

                        // Continuous Literal Translation
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Traducción continua literal (desde el griego)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = verse.continuousTranslationEs,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Expandable Philology & Apparatus
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expandedNotes[verse.verseGreek] = !notesOpen }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sintaxis, rasgos de la LXX, paralelo hebreo (TM) y síntesis textual",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                painter = painterResource(if (notesOpen) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
                                contentDescription = if (notesOpen) "Ocultar notas" else "Mostrar notas"
                            )
                        }

                        AnimatedVisibility(visible = notesOpen) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PhilologyBulletSection("Sintaxis griega", verse.syntaxNotes)
                                PhilologyBulletSection("Rasgos propios de la Septuaginta", verse.lxxFeatures)

                                // Hebrew comparison
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Comparación con el Texto Masorético (información aparte, sin juicio)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = verse.hebrewComparison.parallelSource,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = verse.hebrewComparison.hebrewSegment,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Text(
                                            text = verse.hebrewComparison.hebrewTranslit,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = verse.hebrewComparison.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Crítica textual (testigos principales)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = verse.textualCriticismSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mode 2: Full 86-Book Biblical Corpus Navigator
        if (mode == InterlinearMode.CORPUS) {
            item(key = "corpus_verse") {
                if (loadingBook || activeBook == null || currentVerseRaw == null) {
                    ScholarCard {
                        Text(
                            text = "Cargando texto morfológico y léxico de ${activeBookMeta?.nameEs ?: activeBookId}…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    ScholarCard {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = verseDisplayRef,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = activeBook.nameGreek,
                                        fontFamily = GentiumPlusFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = activeBook.source,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = currentVerseRaw.tv,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isBatch1EligibleVerse) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Este versículo pertenece a la Tanda 1 verificada con aparato Wevers y análisis filológico completo.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { onModeChange(InterlinearMode.BATCH1) }) {
                                            Text("Ver en Tanda 1", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                corpusWords.forEach { w ->
                                    WordInterlinearTile(
                                        word = w,
                                        isSelected = selectedWordId == w.id,
                                        showTranslit = showTranslit,
                                        showGloss = showGloss,
                                        showMorph = showMorph,
                                        showBeginnerTag = showBeginnerTags,
                                        translatedGlossMap = translatedGlossMap,
                                        autoTranslateStepBible = autoTranslateStepBible,
                                        onClick = { onSelectWord(w, verseDisplayRef) }
                                    )
                                }
                            }

                            if (verseBeginnerStats != null) {
                                val (verbs, nounsOrArts, connectors) = verseBeginnerStats
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                                    .clickable { showVerseSyntaxHelper = !showVerseSyntaxHelper },
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_school),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Desglose estructural (principiantes)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Icon(
                                                    painter = painterResource(if (showVerseSyntaxHelper) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            TextButton(onClick = { onOpenLearnModule(5) }) {
                                                Text("Sintaxis")
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_call_made),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = showVerseSyntaxHelper) {
                                            Column(
                                                modifier = Modifier.padding(top = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "Composición (${corpusWords.size} palabras): ${verbs.size} verbo(s) · $nounsOrArts sustantivo(s)/artículo(s) · $connectors conector(es) o partícula(s).",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (verbs.isNotEmpty()) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Verbo(s) eje:",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        verbs.forEach { v ->
                                                            val verbGloss = resolveWordTileGloss(v, translatedGlossMap, autoTranslateStepBible)
                                                            Text(
                                                                text = "${v.greekForm} ($verbGloss)",
                                                                fontFamily = GentiumPlusFamily,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .clickable { onSelectWord(v, verseDisplayRef) }
                                                                    .padding(horizontal = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "Consejo: localiza primero el verbo principal y después busca los sustantivos en nominativo (sujeto) y acusativo (objeto directo) sin importar el orden en que aparezcan.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (activeBook.testament == "LXX") {
                                    "Fuente directa: CCAT/CATSS lxxmorph (Rahlfs) + STEPBible TBESG/TFLSJ + TVTMS. Las variantes detalladas de Wevers están integradas en Tanda 1 (Gn 1:1–5)."
                                } else {
                                    "Fuente directa: STEPBible TAGNT (NA28/TR/Byz) + glosas literales neutras en español + STEPBible TBESG/TFLSJ + TVTMS."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveWordTileGloss(
    word: WordData,
    translatedGlossMap: Map<String, String>,
    autoTranslateStepBible: Boolean
): String {
    if (!autoTranslateStepBible || !word.glossNeedsTranslation) return word.glossEs
    val en = word.glossEs.trim()
    val es = translatedGlossMap[en]
    return if (!es.isNullOrBlank()) {
        es.substringBefore('/').trim().ifEmpty { es }
    } else {
        word.glossEs
    }
}

@Composable
private fun WordInterlinearTile(
    word: WordData,
    isSelected: Boolean,
    showTranslit: Boolean,
    showGloss: Boolean,
    showMorph: Boolean,
    showBeginnerTag: Boolean,
    translatedGlossMap: Map<String, String>,
    autoTranslateStepBible: Boolean,
    onClick: () -> Unit
) {
    val hasVariant = !word.variants.isNullOrEmpty()
    val guide = remember(word.id, showBeginnerTag) {
        if (showBeginnerTag) CcatParser.buildPedagogicalGuide(word) else null
    }
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("word_tile_${word.id}"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (guide != null) {
                val catColor = when (guide.posCategory) {
                    PosCategory.VERB -> MaterialTheme.colorScheme.primary
                    PosCategory.NOUN_OR_ARTICLE -> MaterialTheme.colorScheme.secondary
                    PosCategory.ADJ_OR_PRON -> MaterialTheme.colorScheme.tertiary
                    PosCategory.CONNECTOR -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = guide.posCategory.shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = catColor
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = word.greekForm,
                    fontFamily = GentiumPlusFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (hasVariant) {
                    Text(
                        text = "*",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (word.prefixReconstructed) {
                    Text(
                        text = "+",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (word.isLoadedTerm) {
                    Text(
                        text = "†",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (showTranslit) {
                Text(
                    text = word.transliteration,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (showGloss) {
                Text(
                    text = resolveWordTileGloss(word, translatedGlossMap, autoTranslateStepBible),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (showMorph) {
                Text(
                    text = word.morphCode,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendMark(
    symbol: String,
    label: String,
    symbolColor: androidx.compose.ui.graphics.Color
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = symbolColor)) {
                append(symbol)
            }
            append(" ")
            append(label)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PhilologyBulletSection(title: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("•", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
