package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.BibleBookMeta
import com.example.data.BibleVerseTranslation
import com.example.data.BookCorpus
import com.example.data.GrammarRuleEntry
import com.example.data.NtTextFilterMode
import com.example.data.OtTextEdition
import com.example.data.VerseData
import com.example.data.WordData
import com.example.ui.InterlinearMode
import com.example.ui.components.BookPickerDialog
import com.example.ui.components.FilterToggleChip
import com.example.ui.components.ScholarCard
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSerifHebrewFamily
import com.example.utils.CcatParser
import com.example.utils.GreekSyntaxAnalyzer
import com.example.utils.PosCategory
import com.example.utils.VerseSyntaxReport
import java.text.NumberFormat
import java.util.Locale

private val WordTileShape = RoundedCornerShape(6.dp)
private val ControlShape = RoundedCornerShape(6.dp)
private val PickerDialogShape = RoundedCornerShape(12.dp)

private enum class TestamentFilter(val label: String) {
    ALL("Todo"),
    LXX("AT Septuaginta (39)"),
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
    otTextEdition: OtTextEdition,
    ntTextFilterMode: NtTextFilterMode,
    translatedGlossMap: Map<String, String>,
    autoTranslateStepBible: Boolean,
    verseSyntaxReport: VerseSyntaxReport?,
    grammarRules: List<GrammarRuleEntry> = emptyList(),
    activeVerseTranslations: List<BibleVerseTranslation> = emptyList(),
    loadingTranslations: Boolean = false,
    batch1TranslationsLoading: Boolean = false,
    batch1VerseTranslations: Map<String, List<BibleVerseTranslation>> = emptyMap(),
    onSelectBook: (String) -> Unit,
    onSelectWord: (WordData, String) -> Unit,
    onModeChange: (InterlinearMode) -> Unit,
    onOtEditionChange: (OtTextEdition) -> Unit,
    onNtFilterModeChange: (NtTextFilterMode) -> Unit,
    onNavigate: (String, String) -> Unit,
    onOpenGrammarLibrary: () -> Unit,
    onOpenGrammarRule: (String) -> Unit,
    onCreateNoteForVerse: (String, String) -> Unit,
    onJumpToPassage: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTranslit by remember { mutableStateOf(true) }
    var showGloss by remember { mutableStateOf(true) }
    var showMorph by remember { mutableStateOf(true) }
    var showBeginnerTags by remember { mutableStateOf(false) }
    var showOptionsPanel by remember { mutableStateOf(false) }
    var testamentFilter by remember { mutableStateOf(TestamentFilter.ALL) }
    val expandedNotes = remember { mutableStateMapOf(1 to true) }
    var showVerseSyntaxHelper by remember { mutableStateOf(true) }
    var showBibleTranslations by remember { mutableStateOf(true) }
    var showBookDialog by remember { mutableStateOf(false) }
    var showChapterDialog by remember { mutableStateOf(false) }
    var showVerseDialog by remember { mutableStateOf(false) }

    val grammarRuleMap = remember(grammarRules) { grammarRules.associateBy { it.id } }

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
        val primaryRef = currentVerseRaw.sp.ifEmpty {
            "${currentChapterObj?.c ?: activeChapterKey}:${currentVerseRaw.v}"
        }
        val lxxSuffix = if (currentVerseRaw.gr.isNotEmpty() && currentVerseRaw.gr != primaryRef) {
            " (LXX ${currentVerseRaw.gr})"
        } else {
            ""
        }
        "${activeBook.nameEs} $primaryRef$lxxSuffix"
    } else ""

    val isBatch1EligibleVerse = activeBookId == "lxx_gen" &&
        otTextEdition != OtTextEdition.HEBREW &&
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

    if (showChapterDialog && chapters.isNotEmpty()) {
        val chapterOptions = remember(chapters) {
            chapters.map { ch -> ch.c to if (ch.c == "Prolog") "Pról." else ch.c }
        }
        FastNumberPickerDialog(
            title = "${activeBook?.nameEs ?: ""} · Capítulos",
            items = chapterOptions,
            selectedKey = currentChapterObj?.c ?: activeChapterKey,
            onSelect = { chKey ->
                showChapterDialog = false
                val targetCh = chapters.firstOrNull { it.c == chKey }
                val firstV = targetCh?.vs?.firstOrNull()?.v ?: "1"
                onNavigate(chKey, firstV)
            },
            onDismiss = { showChapterDialog = false }
        )
    }

    if (showVerseDialog) {
        val verseOptions = remember(versesInChapter) {
            val real = versesInChapter.map { v ->
                val lbl = if (v.v == "Título") "Tít." else v.v
                v.v to lbl
            }
            if (real.isNotEmpty()) real else (1..40).map { it.toString() to "v.$it" }
        }
        val chDisplay = if (currentChapterObj?.c == "Prolog") "Prólogo" else "Cap. ${currentChapterObj?.c ?: activeChapterKey}"
        FastNumberPickerDialog(
            title = "${activeBook?.nameEs ?: ""} $chDisplay · Versículos",
            items = verseOptions,
            selectedKey = currentVerseRaw?.v ?: activeVerseKey,
            onSelect = { vKey ->
                showVerseDialog = false
                onNavigate(currentChapterObj?.c ?: activeChapterKey, vKey)
            },
            onDismiss = { showVerseDialog = false }
        )
    }

    val listState = rememberLazyListState()

    LaunchedEffect(otTextEdition, mode) {
        if (otTextEdition == OtTextEdition.HEBREW && mode == InterlinearMode.BATCH1) {
            onModeChange(InterlinearMode.CORPUS)
        }
    }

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
        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Toolbar Card
        item(key = "toolbar") {
            ScholarCard(contentPadding = PaddingValues(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Row 1: Direct Book / Chapter / Verse + Prev/Next navigation
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactSelectorButton(
                            text = activeBookMeta?.nameEs ?: "Génesis",
                            hasDropdown = true,
                            onClick = { showBookDialog = true },
                            modifier = Modifier.testTag("book_selector_button")
                        )

                        if (mode == InterlinearMode.CORPUS && activeBook != null && chapters.isNotEmpty()) {
                            val chLabel = if (currentChapterObj?.c == "Prolog") "Pról." else "Cap. ${currentChapterObj?.c ?: activeChapterKey}"
                            CompactSelectorButton(
                                text = chLabel,
                                hasDropdown = true,
                                onClick = { showChapterDialog = true },
                                modifier = Modifier.testTag("chapter_selector_button")
                            )

                            val vLabel = if (currentVerseRaw != null && currentVerseRaw.gr.isNotEmpty() && currentVerseRaw.gr != currentVerseRaw.sp) {
                                "v.${currentVerseRaw.v} (LXX ${currentVerseRaw.gr})"
                            } else {
                                "v.${currentVerseRaw?.v ?: activeVerseKey}"
                            }
                            CompactSelectorButton(
                                text = vLabel,
                                hasDropdown = true,
                                onClick = { showVerseDialog = true },
                                modifier = Modifier.testTag("verse_selector_button")
                            )

                            CompactNavArrowButton(
                                isPrev = true,
                                enabled = !isAtFirstVerse,
                                onClick = {
                                    if (safeVerseIdx > 0) {
                                        onNavigate(currentChapterObj!!.c, versesInChapter[safeVerseIdx - 1].v)
                                    } else if (safeChapterIdx > 0) {
                                        val prevCh = chapters[safeChapterIdx - 1]
                                        prevCh.vs.lastOrNull()?.let { onNavigate(prevCh.c, it.v) }
                                    }
                                },
                                modifier = Modifier.testTag("prev_verse_button")
                            )

                            CompactNavArrowButton(
                                isPrev = false,
                                enabled = !isAtLastVerse,
                                onClick = {
                                    if (safeVerseIdx < versesInChapter.lastIndex) {
                                        onNavigate(currentChapterObj!!.c, versesInChapter[safeVerseIdx + 1].v)
                                    } else if (safeChapterIdx < chapters.lastIndex) {
                                        val nextCh = chapters[safeChapterIdx + 1]
                                        nextCh.vs.firstOrNull()?.let { onNavigate(nextCh.c, it.v) }
                                    }
                                },
                                modifier = Modifier.testTag("next_verse_button")
                            )
                        } else if (mode == InterlinearMode.BATCH1) {
                            CompactSelectorButton(
                                text = "Tanda 1: Gn 1:1–5",
                                hasDropdown = false,
                                onClick = { onModeChange(InterlinearMode.CORPUS) }
                            )
                        }
                    }

                    // Row 2: Quick display toggles + collapsible Options button
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterToggleChip(
                            label = "Translit.",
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
                            label = "Morf.",
                            selected = showMorph,
                            onClick = { showMorph = !showMorph },
                            modifier = Modifier.testTag("toggle_morph")
                        )
                        FilterToggleChip(
                            label = "Guía",
                            selected = showBeginnerTags,
                            onClick = { showBeginnerTags = !showBeginnerTags },
                            useSecondaryAccent = true,
                            modifier = Modifier.testTag("toggle_beginner_tags")
                        )
                        FilterToggleChip(
                            label = "Gramática",
                            selected = false,
                            onClick = onOpenGrammarLibrary,
                            modifier = Modifier.testTag("open_grammar_library_button"),
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_school),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
                        FilterToggleChip(
                            label = if (showOptionsPanel) "Opciones ▲" else "Opciones ▾",
                            selected = showOptionsPanel,
                            onClick = { showOptionsPanel = !showOptionsPanel },
                            modifier = Modifier.testTag("toggle_interlinear_options")
                        )
                    }

                    // Direct quick switcher for Old Testament (LXX Greek vs Hebrew Masoretic)
                    if (activeBookMeta?.testament == "LXX" || mode == InterlinearMode.BATCH1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OtTextEdition.entries.forEach { ed ->
                                val selected = otTextEdition == ed
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            ControlShape
                                        )
                                        .border(
                                            if (selected) 1.5.dp else 0.5.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            ControlShape
                                        )
                                        .clickable { onOtEditionChange(ed) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("ot_edition_${ed.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (ed == OtTextEdition.LXX) "AT: Septuaginta LXX" else "AT: Hebreo (Interlineal)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Direct quick switcher for New Testament (Spanish HGIB Interlineal vs NA28 Critical)
                    if (activeBookMeta?.testament == "NT" && !showOptionsPanel) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                NtTextFilterMode.HGIB to "NT: Interlineal ES (HGIB)",
                                NtTextFilterMode.NA28 to "NT: Crítico NA28"
                            ).forEach { (ntMode, label) ->
                                val selected = ntTextFilterMode == ntMode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            ControlShape
                                        )
                                        .border(
                                            if (selected) 1.5.dp else 0.5.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            ControlShape
                                        )
                                        .clickable { onNtFilterModeChange(ntMode) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("nt_edition_${ntMode.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible Secondary Options (Mode, Testament Filter, NT Edition Filter, Stats, Legend)
                    if (showOptionsPanel) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SegmentedTabs(
                            items = listOf(
                                InterlinearMode.BATCH1 to "Tanda 1: Gn 1:1–5",
                                InterlinearMode.CORPUS to "Corpus (${catalog.size.takeIf { it > 0 } ?: 66} libros)"
                            ),
                            selected = mode,
                            onSelect = onModeChange,
                            tagPrefix = "mode"
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TestamentFilter.entries.forEach { tf ->
                                val tfLabel = if (tf == TestamentFilter.ALL) {
                                    "Todo (${catalog.size.takeIf { it > 0 } ?: 66})"
                                } else tf.label
                                val active = testamentFilter == tf
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                                            ControlShape
                                        )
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
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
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

                        if (activeBookMeta != null) {
                            val nf = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES")) }
                            Text(
                                text = "${activeBookMeta.nameEs} (${activeBookMeta.nameGreek}): ${activeBookMeta.chaptersCount} caps. · ${activeBookMeta.versesCount} vers. · ${nf.format(activeBookMeta.wordsCount)} palabras",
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
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                    ControlShape
                                                )
                                                .clickable { onNtFilterModeChange(ntMode) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                Text(
                                    text = when (ntTextFilterMode) {
                                        NtTextFilterMode.NA28 ->
                                            "Activo: lectura crítica NA28 (omite añadidos exclusivos de TR/Biz., como Hch 8:37, Ap 1:11 «Alfa y Omega» o 1 Jn 5:7-8)."
                                        NtTextFilterMode.TR ->
                                            "Activo: Textus Receptus (incluye añadidos tradicionales del TR y omite variantes exclusivas de NA28)."
                                        NtTextFilterMode.TAGNT ->
                                            "Activo: texto combinado TAGNT completo (NA28 + TR + Bizantino juntos)."
                                        NtTextFilterMode.HGIB ->
                                            "Activo: Interlineal Griego NT en español nativo (hgib) con glosa, transliteración fonética y código Strong en cada palabra."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Marcas:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LegendMark("*", "variante", MaterialTheme.colorScheme.primary)
                            LegendMark("+", "prefijo", MaterialTheme.colorScheme.onSurface)
                            LegendMark("†", "término cargado", MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }

        // Mode 1: Batch 1 (Gn 1:1-5)
        if (mode == InterlinearMode.BATCH1) {
            if (batchVerses.isEmpty()) {
                item(key = "batch1_loading", contentType = "loading") {
                    ScholarCard {
                        Text(
                            text = "Cargando Tanda 1 (Gn 1:1–5)…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(batchVerses, key = { it.verseGreek }, contentType = { "batch_verse" }) { verse ->
                    val notesOpen = expandedNotes[verse.verseGreek] == true
                    ScholarCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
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
                                    TextButton(
                                        onClick = { onCreateNoteForVerse("lxx_gen", "Génesis 1:${verse.verseSpanish}") },
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("batch_note_button_${verse.verseGreek}")
                                    ) {
                                        Text("+ Nota", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    text = verse.tvtmsNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, ControlShape)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Traducción continua literal (desde el griego)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = verse.continuousTranslationEs,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            val batchTranslations = batch1VerseTranslations[verse.verseSpanish.toString()].orEmpty()
                            BibleTranslationsComparisonSection(
                                verseRefLabel = "Génesis 1:${verse.verseSpanish}",
                                translations = batchTranslations,
                                loading = batch1TranslationsLoading && batchTranslations.isEmpty(),
                                expanded = showBibleTranslations,
                                onToggleExpanded = { showBibleTranslations = !showBibleTranslations }
                            )

                            val batchSyntaxReport = remember(verse.words) {
                                GreekSyntaxAnalyzer.analyzeVerseSyntax(verse.words)
                            }
                            val batchWordsById = remember(verse.words) {
                                verse.words.associateBy { it.id }
                            }
                            VerseConstructionAnalyzerPanel(
                                report = batchSyntaxReport,
                                wordsById = batchWordsById,
                                grammarRuleMap = grammarRuleMap,
                                axisVerbs = emptyList(),
                                expanded = showVerseSyntaxHelper,
                                onToggleExpanded = { showVerseSyntaxHelper = !showVerseSyntaxHelper },
                                verseDisplayRef = verse.refDisplay,
                                translatedGlossMap = translatedGlossMap,
                                autoTranslateStepBible = autoTranslateStepBible,
                                onSelectWord = onSelectWord,
                                onOpenGrammarRule = onOpenGrammarRule,
                                onJumpToPassage = onJumpToPassage
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clickable { expandedNotes[verse.verseGreek] = !notesOpen }
                                    .padding(vertical = 2.dp),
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

                            if (notesOpen) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PhilologyBulletSection("Sintaxis griega", verse.syntaxNotes)
                                    PhilologyBulletSection("Rasgos propios de la Septuaginta", verse.lxxFeatures)

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surface, ControlShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, ControlShape)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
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

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        }

        // Mode 2: Full 66-Book Biblical Corpus Navigator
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
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = verseDisplayRef,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (activeBook.nameGreek.isNotBlank()) {
                                            Text(
                                                text = activeBook.nameGreek,
                                                fontFamily = GentiumPlusFamily,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        Text(
                                            text = activeBook.source,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = { onCreateNoteForVerse(activeBook.id, verseDisplayRef) },
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("create_note_for_verse_button")
                                    ) {
                                        Text("+ Nota", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    text = currentVerseRaw.tv,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isBatch1EligibleVerse) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer, ControlShape)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Este versículo pertenece a la Tanda 1 verificada con aparato Wevers y análisis completo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onModeChange(InterlinearMode.BATCH1) }) {
                                        Text("Ver Tanda 1", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            val isHebrewBook = activeBook.testament == "HEB"
                            if (isHebrewBook) {
                                Text(
                                    text = "Lectura de derecha a izquierda (← Hebreo Masorético)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isHebrewBook) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            }

                            BibleTranslationsComparisonSection(
                                verseRefLabel = verseDisplayRef,
                                translations = activeVerseTranslations,
                                loading = loadingTranslations,
                                expanded = showBibleTranslations,
                                onToggleExpanded = { showBibleTranslations = !showBibleTranslations }
                            )

                            val corpusWordsById = remember(corpusWords) { corpusWords.associateBy { it.id } }
                            if (verseSyntaxReport != null) {
                                VerseConstructionAnalyzerPanel(
                                    report = verseSyntaxReport,
                                    wordsById = corpusWordsById,
                                    grammarRuleMap = grammarRuleMap,
                                    axisVerbs = verseBeginnerStats?.first ?: emptyList(),
                                    expanded = showVerseSyntaxHelper,
                                    onToggleExpanded = { showVerseSyntaxHelper = !showVerseSyntaxHelper },
                                    verseDisplayRef = verseDisplayRef,
                                    translatedGlossMap = translatedGlossMap,
                                    autoTranslateStepBible = autoTranslateStepBible,
                                    onSelectWord = onSelectWord,
                                    onOpenGrammarRule = onOpenGrammarRule,
                                    onJumpToPassage = onJumpToPassage
                                )
                            }

                            Text(
                                text = when {
                                    activeBook.testament == "HEB" ->
                                        "Fuente directa: Texto Hebreo Masorético (Interlineal Español) + Morfología hebrea y Diccionario Strong integrado."
                                    activeBook.testament == "LXX" ->
                                        "Fuente directa: CCAT/CATSS lxxmorph (Rahlfs) + Diccionario Strong integrado (ES) + TVTMS."
                                    ntTextFilterMode == NtTextFilterMode.HGIB ->
                                        "Fuente directa: Interlineal Griego NT en español (hgib) + Diccionario Strong integrado y MACULA."
                                    else ->
                                        "Fuente directa: STEPBible TAGNT (NA28/TR/Byz) + glosas literales en español + Diccionario Strong integrado."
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

@Composable
private fun BibleTranslationsComparisonSection(
    verseRefLabel: String,
    translations: List<BibleVerseTranslation>,
    loading: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, ControlShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, ControlShape)
            .padding(10.dp)
            .testTag("bible_translations_section")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable(onClick = onToggleExpanded)
                .testTag("toggle_bible_translations"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_menu_book),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Comparación en versiones bíblicas (${translations.size.takeIf { it > 0 } ?: 7})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (verseRefLabel.isNotBlank()) {
                        Text(
                            text = verseRefLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Icon(
                painter = painterResource(if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
                contentDescription = if (expanded) "Ocultar traducciones bíblicas" else "Mostrar traducciones bíblicas",
                modifier = Modifier.size(18.dp)
            )
        }

        if (expanded) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (loading && translations.isEmpty()) {
                    Text(
                        text = "Cargando traducciones de las versiones bíblicas…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else if (translations.isEmpty()) {
                    Text(
                        text = "No hay versiones bíblicas disponibles para este pasaje.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    translations.forEach { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, ControlShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, ControlShape)
                                .padding(10.dp)
                                .testTag("bible_translation_${item.version.id}"),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primaryContainer, ControlShape)
                                            .border(0.8.dp, MaterialTheme.colorScheme.primary, ControlShape)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = item.version.abbreviation,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = item.version.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!item.verseRangeNote.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.secondaryContainer, ControlShape)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = item.verseRangeNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            if (!item.text.isNullOrBlank()) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Text(
                                    text = "Sin texto equivalente para este versículo en esta versión.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseConstructionAnalyzerPanel(
    report: VerseSyntaxReport,
    wordsById: Map<String, WordData>,
    grammarRuleMap: Map<String, GrammarRuleEntry>,
    axisVerbs: List<WordData>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    verseDisplayRef: String,
    translatedGlossMap: Map<String, String>,
    autoTranslateStepBible: Boolean,
    onSelectWord: (WordData, String) -> Unit,
    onOpenGrammarRule: (String) -> Unit,
    onJumpToPassage: (String, String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, ControlShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, ControlShape)
            .padding(10.dp)
            .testTag("verse_construction_analyzer_panel")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable(onClick = onToggleExpanded)
                .testTag("toggle_verse_syntax_helper"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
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
                    text = "Análisis de construcción gramatical del versículo",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                painter = painterResource(if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
                contentDescription = if (expanded) "Ocultar análisis del versículo" else "Mostrar análisis del versículo",
                modifier = Modifier.size(18.dp)
            )
        }

        if (expanded) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (report.clauseSummary.isNotBlank()) {
                    Text(
                        text = report.clauseSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // a) Esqueleto de la oración
                if (report.sentenceSkeleton.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer, ControlShape)
                            .border(1.dp, MaterialTheme.colorScheme.primary, ControlShape)
                            .padding(9.dp)
                            .testTag("verse_sentence_skeleton"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "a) Esqueleto de la oración",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = report.sentenceSkeleton,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // b) Explicación general «con peras y manzanas»
                if (report.plainOverview.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer, ControlShape)
                            .border(1.dp, MaterialTheme.colorScheme.secondary, ControlShape)
                            .padding(9.dp)
                            .testTag("verse_plain_overview"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "b) Explicación general — con peras y manzanas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = report.plainOverview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // c) Desglose de construcciones detectadas
                if (report.items.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "c) Construcciones gramaticales detectadas (${report.items.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        report.items.forEach { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, ControlShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, ControlShape)
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (item.categoryTag.isNotBlank()) "${item.categoryTag} · ${item.title}" else item.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (item.isConfirmedSource) "Fuente confirmada" else "Análisis local",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (item.greekSnippet.isNotBlank()) {
                                    CompositionLocalProvider(
                                        LocalLayoutDirection provides if (report.isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    ) {
                                        Text(
                                            text = item.greekSnippet,
                                            fontFamily = if (report.isHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (report.isHebrew) 18.sp else 16.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.plainTip.isNotBlank()) {
                                    Text(
                                        text = "Con peras y manzanas: ${item.plainTip}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.secondaryContainer, ControlShape)
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    item.ruleId?.let { rId ->
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer, ControlShape)
                                                .clickable { onOpenGrammarRule(rId) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Ver regla →",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    item.parallelRefs.forEach { pRef ->
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .background(MaterialTheme.colorScheme.surfaceVariant, ControlShape)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, ControlShape)
                                                .clickable { onJumpToPassage(pRef.bookId, pRef.chapterKey, pRef.verseKey) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Paralelo: ${pRef.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // d) Mapa palabra por palabra interactivo
                if (report.wordMap.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (report.isHebrew) {
                                "d) Mapa palabra por palabra (← derecha a izquierda · toca una palabra)"
                            } else {
                                "d) Mapa palabra por palabra (toca cualquier palabra)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (report.isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
                        ) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verse_word_role_map"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                report.wordMap.forEach { wItem ->
                                    val targetWord = wordsById[wItem.wordId]
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Column(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .background(MaterialTheme.colorScheme.surface, ControlShape)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, ControlShape)
                                                .clickable(enabled = targetWord != null) {
                                                    if (targetWord != null) {
                                                        onSelectWord(targetWord, verseDisplayRef)
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides if (report.isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
                                            ) {
                                                Text(
                                                    text = wItem.form,
                                                    fontFamily = if (report.isHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = if (report.isHebrew) 16.sp else 14.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (wItem.gloss.isNotBlank()) {
                                                Text(
                                                    text = wItem.gloss,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = wItem.roleTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // e) Reglas de la biblioteca detectadas en este versículo
                if (report.detectedRuleIds.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "e) Reglas de la biblioteca detectadas en este versículo",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            modifier = Modifier.testTag("verse_detected_rules_row"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            report.detectedRuleIds.forEach { ruleId ->
                                val ruleTitle = grammarRuleMap[ruleId]?.title ?: ruleId.replace('_', ' ')
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, ControlShape)
                                        .border(1.dp, MaterialTheme.colorScheme.primary, ControlShape)
                                        .clickable { onOpenGrammarRule(ruleId) }
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$ruleTitle →",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                if (axisVerbs.isNotEmpty()) {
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
                        axisVerbs.forEach { v ->
                            val verbGloss = resolveWordTileGloss(v, translatedGlossMap, autoTranslateStepBible)
                            Row(
                                modifier = Modifier
                                    .clickable { onSelectWord(v, verseDisplayRef) }
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompositionLocalProvider(
                                    LocalLayoutDirection provides if (v.corpusSource == "HEB") LayoutDirection.Rtl else LayoutDirection.Ltr
                                ) {
                                    Text(
                                        text = v.greekForm,
                                        fontFamily = if (v.corpusSource == "HEB") NotoSerifHebrewFamily else GentiumPlusFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "($verbGloss)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSelectorButton(
    text: String,
    hasDropdown: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .background(MaterialTheme.colorScheme.surface, ControlShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, ControlShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (hasDropdown) {
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactNavArrowButton(
    isPrev: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .size(width = 44.dp, height = 42.dp)
            .background(MaterialTheme.colorScheme.surface, ControlShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, ControlShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPrev) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isPrev) "Versículo anterior" else "Versículo siguiente",
            tint = tint
        )
    }
}

@Composable
private fun FastNumberPickerDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val rows = remember(items) { items.chunked(5) }
    val selectedBg = MaterialTheme.colorScheme.primaryContainer
    val defaultBg = MaterialTheme.colorScheme.surfaceVariant
    val selectedFg = MaterialTheme.colorScheme.onPrimaryContainer
    val defaultFg = MaterialTheme.colorScheme.onSurface
    val selectedBorder = MaterialTheme.colorScheme.primary
    val defaultBorder = MaterialTheme.colorScheme.outline

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 520.dp)
                .background(MaterialTheme.colorScheme.surface, PickerDialogShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, PickerDialogShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(rows.size, key = { "picker_row_$it" }, contentType = { "picker_row" }) { rowIdx ->
                    val rowItems = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowItems.forEach { (key, label) ->
                            val isSel = key == selectedKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .background(if (isSel) selectedBg else defaultBg, ControlShape)
                                    .border(if (isSel) 1.5.dp else 0.5.dp, if (isSel) selectedBorder else defaultBorder, ControlShape)
                                    .clickable { onSelect(key) }
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = if (label.length >= 4) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) selectedFg else defaultFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(5 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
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
        MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    val isHebrewWord = word.corpusSource == "HEB"
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .background(containerColor, WordTileShape)
                .border(if (isSelected) 1.5.dp else 1.dp, borderColor, WordTileShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("word_tile_${word.id}"),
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
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (isHebrewWord) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = word.greekForm,
                            fontFamily = NotoSerifHebrewFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Text(
                        text = word.greekForm,
                        fontFamily = GentiumPlusFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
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
                val glossKey = if (word.glossNeedsTranslation && autoTranslateStepBible) {
                    translatedGlossMap[word.glossEs.trim()]
                } else null
                val glossText = remember(word.id, word.glossEs, word.glossNeedsTranslation, autoTranslateStepBible, glossKey) {
                    if (!autoTranslateStepBible || !word.glossNeedsTranslation || glossKey.isNullOrBlank()) {
                        word.glossEs
                    } else {
                        glossKey.substringBefore('/').trim().ifEmpty { glossKey }
                    }
                }
                Text(
                    text = glossText,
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
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
