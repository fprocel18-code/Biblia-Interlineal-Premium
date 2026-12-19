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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.HebrewConcordanceEntry
import com.example.data.LemmaConcordanceEntry
import com.example.data.NtGlossMap
import com.example.data.OpenStrongsStatus
import com.example.data.OtTextEdition
import com.example.data.StrongDictionaryEntry
import com.example.data.TbesgAll
import com.example.ui.components.BookPickerDialog
import com.example.ui.components.FastSearchField
import com.example.ui.components.ScholarCard
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSerifHebrewFamily
import com.example.utils.CcatParser
import com.example.utils.HebrewMorphParser
import java.text.NumberFormat
import java.util.Locale

private val TRAILING_ALPHA_REGEX = Regex("[A-Za-z]+$")
private enum class SearchScope { GLOBAL, BOOK, STRONG }
private enum class GlobalCorpusLang { GREEK, HEBREW }
private enum class BookSearchMode { LEMMA, FORM, MORPH }

private data class GlobalHit(
    val entry: LemmaConcordanceEntry,
    val glossEn: String,
    val total: Int
)

private data class HebrewGlobalHit(
    val entry: HebrewConcordanceEntry
)

private data class BookHit(
    val chapterKey: String,
    val verseKey: String,
    val gr: String,
    val sp: String,
    val matchedForm: String,
    val matchedLemma: String,
    val matchedMorph: String,
    val verseText: String,
    val glossDisplay: String,
    val glossNeedsTranslation: Boolean = false,
    val isHebrew: Boolean = false,
    val isHgibNt: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    catalog: List<BibleBookMeta>,
    activeBook: BookCorpus?,
    activeBookId: String,
    tbesgAll: TbesgAll?,
    ntGlossMap: NtGlossMap?,
    lemmaIndex: List<LemmaConcordanceEntry>?,
    hebrewLemmaIndex: List<HebrewConcordanceEntry>?,
    otTextEdition: OtTextEdition,
    openStrongsStatus: OpenStrongsStatus,
    translatedStrongSearchMap: Map<String, String>,
    onSearchOpenStrongs: suspend (String) -> List<StrongDictionaryEntry>,
    onTranslateOpenStrongsResults: (List<StrongDictionaryEntry>) -> Unit,
    onRetryOpenStrongs: () -> Unit,
    translatedGlossMap: Map<String, String>,
    autoTranslateStepBible: Boolean,
    onToggleAutoTranslate: () -> Unit,
    onTranslateGlosses: (List<String>) -> Unit,
    onSelectOtEdition: (OtTextEdition) -> Unit,
    onSelectBook: (String) -> Unit,
    onJumpToBookVerse: (String, String, String) -> Unit,
    pendingBookSearchQuery: String? = null,
    onConsumePendingBookSearchQuery: () -> Unit = {},
    greekStrongGlosses: Map<String, String> = emptyMap(),
    greekLemmaToStrongs: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier
) {
    var scope by remember { mutableStateOf(SearchScope.GLOBAL) }
    var globalCorpusLang by remember { mutableStateOf(GlobalCorpusLang.GREEK) }
    var query by remember { mutableStateOf("") }
    var bookSearchMode by remember { mutableStateOf(BookSearchMode.LEMMA) }
    var showBookDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pendingBookSearchQuery) {
        if (!pendingBookSearchQuery.isNullOrBlank()) {
            scope = SearchScope.BOOK
            bookSearchMode = BookSearchMode.LEMMA
            query = pendingBookSearchQuery
            onConsumePendingBookSearchQuery()
        }
    }

    val bookMetaMap = remember(catalog) { catalog.associateBy { it.id } }

    var globalResults by remember { mutableStateOf<List<GlobalHit>>(emptyList()) }
    var hebrewGlobalResults by remember { mutableStateOf<List<HebrewGlobalHit>>(emptyList()) }
    var bookResults by remember { mutableStateOf<List<BookHit>>(emptyList()) }
    var openStrongsResults by remember { mutableStateOf<List<StrongDictionaryEntry>>(emptyList()) }

    LaunchedEffect(scope, globalCorpusLang, lemmaIndex, hebrewLemmaIndex, tbesgAll, query) {
        val q = query.trim()
        if (scope != SearchScope.GLOBAL || q.length < 2) {
            globalResults = emptyList()
            hebrewGlobalResults = emptyList()
            return@LaunchedEffect
        }
        if (globalCorpusLang == GlobalCorpusLang.GREEK) {
            hebrewGlobalResults = emptyList()
            if (lemmaIndex == null) {
                globalResults = emptyList()
                return@LaunchedEffect
            }
            delay(120)
            globalResults = withContext(Dispatchers.Default) {
                val qNorm = CcatParser.stripGreekDiacritics(q)
                val qUpper = q.uppercase()
                val hits = mutableListOf<GlobalHit>()
                for (entry in lemmaIndex) {
                    val matchLemma = CcatParser.stripGreekDiacritics(entry.l).contains(qNorm)
                    val matchStrongs = entry.s.isNotEmpty() && entry.s.uppercase().contains(qUpper)
                    if (matchLemma || matchStrongs) {
                        val normS = com.example.data.OpenStrongsRepository.normalizeCode(entry.s)
                        val cleanS = entry.s.replace(TRAILING_ALPHA_REGEX, "")
                        val strongEs = greekStrongGlosses[entry.s]
                            ?: normS?.let { greekStrongGlosses[it] }
                        val tEntry = tbesgAll?.byStrongs?.get(entry.s) ?: tbesgAll?.byStrongs?.get(cleanS)
                        val cleanGloss = strongEs
                            ?: tEntry?.gl?.let { CcatParser.cleanPrimaryTbesgGloss(it) }
                            ?: "sin dato"
                        hits.add(
                            GlobalHit(
                                entry = entry,
                                glossEn = cleanGloss,
                                total = entry.lxx + entry.nt
                            )
                        )
                        if (hits.size >= 50) break
                    }
                }
                hits
            }
        } else {
            globalResults = emptyList()
            if (hebrewLemmaIndex == null) {
                hebrewGlobalResults = emptyList()
                return@LaunchedEffect
            }
            delay(120)
            hebrewGlobalResults = withContext(Dispatchers.Default) {
                val qHebNorm = HebrewMorphParser.stripHebrewMarks(q)
                val qUpper = q.uppercase()
                val qLower = q.lowercase()
                val hits = mutableListOf<HebrewGlobalHit>()
                for (entry in hebrewLemmaIndex) {
                    val matchHeb = (qHebNorm.isNotEmpty() && HebrewMorphParser.stripHebrewMarks(entry.c).contains(qHebNorm)) ||
                        entry.f.contains(q)
                    val matchTranslit = entry.t.lowercase().contains(qLower)
                    val matchStrongs = entry.s.isNotEmpty() && entry.s.uppercase().contains(qUpper)
                    val matchGloss = entry.g.lowercase().contains(qLower)
                    if (matchHeb || matchTranslit || matchStrongs || matchGloss) {
                        hits.add(HebrewGlobalHit(entry))
                        if (hits.size >= 50) break
                    }
                }
                hits
            }
        }
    }

    LaunchedEffect(scope, activeBook, tbesgAll, ntGlossMap, query, bookSearchMode) {
        val q = query.trim()
        if (scope != SearchScope.BOOK || activeBook == null || q.length < 2) {
            bookResults = emptyList()
            return@LaunchedEffect
        }
        delay(120)
        bookResults = withContext(Dispatchers.Default) {
            val isHebrewBook = activeBook.testament == "HEB"
            val isHgibNt = activeBook.testament == "NT" && activeBook.source.contains("hgib", ignoreCase = true)
            val qNorm = CcatParser.stripGreekDiacritics(q)
            val qHebNorm = HebrewMorphParser.stripHebrewMarks(q)
            val qUpper = q.uppercase()
            val qLower = q.lowercase()
            val matches = mutableListOf<BookHit>()

            outer@ for (ch in activeBook.chapters) {
                for (vs in ch.vs) {
                    for (w in vs.w) {
                        val isHit = if (isHebrewBook) {
                            when (bookSearchMode) {
                                BookSearchMode.LEMMA ->
                                    (qHebNorm.isNotEmpty() && HebrewMorphParser.stripHebrewMarks(w.l).contains(qHebNorm)) ||
                                        w.t.lowercase().contains(qLower) ||
                                        (w.s?.uppercase()?.contains(qUpper) == true) ||
                                        (w.g?.lowercase()?.contains(qLower) == true)
                                BookSearchMode.FORM ->
                                    (qHebNorm.isNotEmpty() && HebrewMorphParser.stripHebrewMarks(w.f).contains(qHebNorm)) ||
                                        w.f.contains(q) ||
                                        w.t.lowercase().contains(qLower)
                                BookSearchMode.MORPH ->
                                    w.m.uppercase().contains(qUpper)
                            }
                        } else {
                            when (bookSearchMode) {
                                BookSearchMode.LEMMA ->
                                    CcatParser.stripGreekDiacritics(w.l).contains(qNorm) ||
                                        w.t.lowercase().contains(qLower) ||
                                        (w.s?.uppercase()?.contains(qUpper) == true) ||
                                        (isHgibNt && w.g?.lowercase()?.contains(qLower) == true)
                                BookSearchMode.FORM ->
                                    CcatParser.stripGreekDiacritics(w.f).contains(qNorm) ||
                                        (w.b?.uppercase()?.contains(qUpper) == true) ||
                                        w.t.lowercase().contains(qLower)
                                BookSearchMode.MORPH ->
                                    w.m.uppercase().contains(qUpper)
                            }
                        }
                        if (isHit) {
                            val strongs = w.s?.takeIf { it.isNotEmpty() }
                                ?: if (!isHebrewBook) {
                                    tbesgAll?.lemmaToStrongs?.get(w.l)
                                        ?: tbesgAll?.looseToStrongs?.get(CcatParser.stripGreekDiacritics(w.l))
                                        ?: greekLemmaToStrongs[w.l]
                                        ?: ""
                                } else ""
                            val cleanS = strongs.replace(TRAILING_ALPHA_REGEX, "")
                            val tb = if (!isHebrewBook && strongs.isNotEmpty()) {
                                tbesgAll?.byStrongs?.get(strongs) ?: tbesgAll?.byStrongs?.get(cleanS)
                            } else null
                            val (resolvedGloss, needsTrans) = if (isHebrewBook || isHgibNt) {
                                (w.g?.takeIf { it.isNotBlank() } ?: "sin dato") to false
                            } else {
                                CcatParser.resolveWordGloss(
                                    w = w,
                                    tbesgEntry = tb,
                                    ntGlossMap = ntGlossMap,
                                    strongsId = strongs,
                                    greekStrongGlosses = greekStrongGlosses
                                )
                            }
                            matches.add(
                                BookHit(
                                    chapterKey = ch.c,
                                    verseKey = vs.v,
                                    gr = vs.gr,
                                    sp = vs.sp,
                                    matchedForm = w.f,
                                    matchedLemma = w.l,
                                    matchedMorph = w.m,
                                    verseText = vs.w.joinToString(" ") { it.f },
                                    glossDisplay = resolvedGloss,
                                    glossNeedsTranslation = needsTrans,
                                    isHebrew = isHebrewBook,
                                    isHgibNt = isHgibNt
                                )
                            )
                            break
                        }
                    }
                    if (matches.size >= 60) break@outer
                }
            }
            matches
        }
    }

    LaunchedEffect(scope, openStrongsStatus.isReady, query) {
        val q = query.trim()
        if (scope != SearchScope.STRONG || !openStrongsStatus.isReady || q.length < 2) {
            openStrongsResults = emptyList()
            return@LaunchedEffect
        }
        delay(120)
        openStrongsResults = runCatching { onSearchOpenStrongs(q) }.getOrDefault(emptyList())
    }

    LaunchedEffect(openStrongsResults, autoTranslateStepBible) {
        if (autoTranslateStepBible && openStrongsResults.isNotEmpty()) {
            onTranslateOpenStrongsResults(openStrongsResults)
        }
    }

    LaunchedEffect(globalResults, autoTranslateStepBible) {
        if (autoTranslateStepBible && globalResults.isNotEmpty()) {
            val toTranslate = globalResults.map { it.glossEn }.filter { it != "sin dato" }
            if (toTranslate.isNotEmpty()) onTranslateGlosses(toTranslate)
        }
    }

    LaunchedEffect(bookResults, autoTranslateStepBible) {
        if (autoTranslateStepBible && bookResults.isNotEmpty()) {
            val rawGlosses = bookResults
                .filter { it.glossNeedsTranslation }
                .map { it.glossDisplay }
            if (rawGlosses.isNotEmpty()) onTranslateGlosses(rawGlosses)
        }
    }

    val isActiveBookHebrew = activeBook?.testament == "HEB"
    val quickExamples = remember(scope, globalCorpusLang, bookSearchMode, isActiveBookHebrew) {
        when {
            scope == SearchScope.GLOBAL && globalCorpusLang == GlobalCorpusLang.HEBREW ->
                listOf("אֱלֹהִים", "בְּרֵאשִׁית", "elohim", "H430", "dios")
            scope == SearchScope.GLOBAL ->
                listOf("πνεῦμα", "δικαιοσύνη", "διαθήκη", "χριστός", "G3056")
            scope == SearchScope.STRONG ->
                listOf("G2316", "G3056", "G26", "H430", "dios")
            isActiveBookHebrew && bookSearchMode == BookSearchMode.LEMMA ->
                listOf("אֱלֹהִים", "בָּרָא", "H430", "tierra")
            isActiveBookHebrew && bookSearchMode == BookSearchMode.FORM ->
                listOf("בְּרֵאשִׁית", "וַיֹּאמֶר", "bereshit")
            isActiveBookHebrew ->
                listOf("V-Qal-CsI-3ms", "DirObjM", "N-msc")
            bookSearchMode == BookSearchMode.LEMMA ->
                listOf("πνεῦμα", "γίγνομαι", "λόγος", "κύριος")
            bookSearchMode == BookSearchMode.FORM ->
                listOf("ἐποίησεν", "ἐγένετο", "E)POI/HSEN", "λόγος")
            else ->
                listOf("AMI3S", "V-AAI-3S", "N3", "A1B")
        }
    }

    if (showBookDialog) {
        BookPickerDialog(
            books = catalog,
            selectedBookId = activeBookId,
            onSelectBook = { bId, chNum ->
                onSelectBook(bId)
                onJumpToBookVerse(bId, chNum, "1")
            },
            onDismiss = { showBookDialog = false }
        )
    }

    val nf = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES")) }
    val pillShape = remember { RoundedCornerShape(6.dp) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search Header Card
        item(key = "search_header") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Búsqueda y concordancia bíblica completa",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (globalCorpusLang == GlobalCorpusLang.HEBREW) {
                            "Consulta ${hebrewLemmaIndex?.let { nf.format(it.size) } ?: "8.417"} entradas Strong del Hebreo Masorético (39 libros AT) o busca versículo a versículo."
                        } else {
                            "Consulta ${lemmaIndex?.let { nf.format(it.size) } ?: "13.042"} lemas griegos (39 libros AT LXX + 27 NT) o busca versículo a versículo en cualquier libro."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    SegmentedTabs(
                        items = listOf(
                            SearchScope.GLOBAL to "Biblia (${catalog.size.takeIf { it > 0 } ?: 66})",
                            SearchScope.BOOK to "En libro",
                            SearchScope.STRONG to "Strong"
                        ),
                        selected = scope,
                        onSelect = { scope = it },
                        tagPrefix = "search_scope"
                    )

                    if (scope == SearchScope.GLOBAL) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SegmentedTabs(
                            items = listOf(
                                GlobalCorpusLang.GREEK to "Griego (LXX + NT · 66)",
                                GlobalCorpusLang.HEBREW to "Hebreo AT (39)"
                            ),
                            selected = globalCorpusLang,
                            onSelect = { globalCorpusLang = it },
                            tagPrefix = "global_corpus_lang"
                        )
                    }

                    if (scope == SearchScope.BOOK) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showBookDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(painter = painterResource(R.drawable.ic_book), contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(bookMetaMap[activeBookId]?.nameEs ?: activeBookId)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Cambiar libro")
                            }

                            if (bookMetaMap[activeBookId]?.testament == "LXX") {
                                SegmentedTabs(
                                    items = listOf(
                                        OtTextEdition.LXX to "LXX (Griego)",
                                        OtTextEdition.HEBREW to "Hebreo (AT)"
                                    ),
                                    selected = otTextEdition,
                                    onSelect = onSelectOtEdition,
                                    tagPrefix = "search_ot_edition"
                                )
                            }

                            SegmentedTabs(
                                items = listOf(
                                    BookSearchMode.LEMMA to "Por lema",
                                    BookSearchMode.FORM to "Por forma",
                                    BookSearchMode.MORPH to "Morfología"
                                ),
                                selected = bookSearchMode,
                                onSelect = { bookSearchMode = it },
                                tagPrefix = "book_search_mode"
                            )
                        }
                    }

                    FastSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = when {
                            scope == SearchScope.GLOBAL && globalCorpusLang == GlobalCorpusLang.HEBREW ->
                                "Hebreo, transliteración, glosa ES o Strong (ej. H430, dios)…"
                            scope == SearchScope.GLOBAL ->
                                "Lema griego o Strong (ej. πνεῦμα, G3056)…"
                            scope == SearchScope.STRONG ->
                                "Código Strong o término (ej. G2316, H430, logos)…"
                            isActiveBookHebrew && bookSearchMode == BookSearchMode.LEMMA ->
                                "Hebreo, transliteración, glosa ES o Strong (ej. H430, tierra)…"
                            isActiveBookHebrew && bookSearchMode == BookSearchMode.FORM ->
                                "Forma hebrea o transliteración (ej. בְּרֵאשִׁית, bereshit)…"
                            isActiveBookHebrew ->
                                "Código morfológico hebreo (ej. V-Qal-CsI-3ms, DirObjM)…"
                            bookSearchMode == BookSearchMode.LEMMA ->
                                "Ej.: πνεῦμα, pneuma, λόγος, Strong o glosa…"
                            bookSearchMode == BookSearchMode.FORM ->
                                "Ej.: ἐπεφέρετο, γενηθήτω, E)POI/HSEN…"
                            else -> "Ej.: AMI3S, V-AAI-3S, V-AIA-3S, N3M…"
                        },
                        inputTestTag = "search_query_input"
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Ejemplos:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        quickExamples.forEach { ex ->
                            val isHebExample = ex.any { it in '\u0590'..'\u05FF' }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .background(MaterialTheme.colorScheme.surface, pillShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, pillShape)
                                    .clickable { query = ex }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("search_example_$ex"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ex,
                                    fontFamily = if (isHebExample) NotoSerifHebrewFamily else GentiumPlusFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Results: Global Concordance (Greek LXX+NT or Hebrew AT)
        if (scope == SearchScope.GLOBAL && globalCorpusLang == GlobalCorpusLang.HEBREW) {
            when {
                hebrewLemmaIndex == null -> {
                    item(key = "heb_global_loading") {
                        ScholarCard {
                            Text(
                                text = "Cargando concordancia hebrea de 39 libros AT…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                query.trim().length < 2 -> {
                    item(key = "heb_global_prompt") {
                        ScholarCard {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_public),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Introduce al menos 2 caracteres (hebreo, transliteración, código H… o palabra en español) para buscar en los ${nf.format(hebrewLemmaIndex.size)} términos del Antiguo Testamento hebreo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                hebrewGlobalResults.isEmpty() -> {
                    item(key = "heb_global_empty") {
                        ScholarCard {
                            Text(
                                text = "Sin coincidencias en el corpus hebreo para «$query».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    item(key = "heb_global_count") {
                        Text(
                            text = "Mostrando ${hebrewGlobalResults.size} términos hebreos${if (hebrewGlobalResults.size == 50) " (límite 50)" else ""} ordenados por frecuencia en el AT",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(hebrewGlobalResults, key = { "heb_${it.entry.s}_${it.entry.c}" }, contentType = { "heb_global_hit" }) { hit ->
                        val entry = hit.entry
                        ScholarCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = entry.f.ifBlank { entry.c },
                                                fontFamily = NotoSerifHebrewFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 21.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (entry.t.isNotBlank()) {
                                            Text(
                                                text = entry.t,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (entry.s.isNotEmpty()) {
                                            Text(
                                                text = entry.s,
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (entry.g.isNotBlank()) {
                                            Text(
                                                text = "Glosa: ${entry.g}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Text(
                                        text = "AT: ${nf.format(entry.cnt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (entry.books.isNotEmpty()) {
                                    var showAllBooks by remember(entry.s, entry.c) { mutableStateOf(false) }
                                    val visibleBooks = if (showAllBooks || entry.books.size <= 12) entry.books else entry.books.take(12)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Ver en hebreo (${entry.books.size} libros):",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                        visibleBooks.forEach { bId ->
                                            val meta = bookMetaMap[bId]
                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .background(MaterialTheme.colorScheme.surface, pillShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, pillShape)
                                                    .clickable {
                                                        if (otTextEdition != OtTextEdition.HEBREW) {
                                                            onSelectOtEdition(OtTextEdition.HEBREW)
                                                        }
                                                        onSelectBook(bId)
                                                        query = entry.s.ifBlank { HebrewMorphParser.stripHebrewMarks(entry.c) }
                                                        bookSearchMode = BookSearchMode.LEMMA
                                                        scope = SearchScope.BOOK
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = meta?.nameEs ?: bId,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_call_made),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (entry.books.size > 12) {
                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, pillShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.primary, pillShape)
                                                    .clickable { showAllBooks = !showAllBooks }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (showAllBooks) "Contraer" else "+ ${entry.books.size - 12} más",
                                                    style = MaterialTheme.typography.labelMedium,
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
                }
            }
        }

        if (scope == SearchScope.GLOBAL && globalCorpusLang == GlobalCorpusLang.GREEK) {
            when {
                lemmaIndex == null -> {
                    item(key = "global_loading") {
                        ScholarCard {
                            Text(
                                text = "Cargando concordancia global griega de 66 libros…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                query.trim().length < 2 -> {
                    item(key = "global_prompt") {
                        ScholarCard {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_public),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Introduce al menos 2 caracteres para buscar en los ${nf.format(lemmaIndex.size)} lemas del Antiguo y Nuevo Testamento.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                globalResults.isEmpty() -> {
                    item(key = "global_empty") {
                        ScholarCard {
                            Text(
                                text = "Sin coincidencias globales para «$query».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    item(key = "global_count") {
                        Text(
                            text = "Mostrando ${globalResults.size} lemas${if (globalResults.size == 50) " (límite 50)" else ""} ordenados por frecuencia bíblica total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(globalResults, key = { "${it.entry.l}-${it.entry.s}" }, contentType = { "grk_global_hit" }) { hit ->
                        ScholarCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = hit.entry.l,
                                            fontFamily = GentiumPlusFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (hit.entry.s.isNotEmpty()) {
                                            Text(
                                                text = hit.entry.s,
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        val displayGlobalGloss = if (autoTranslateStepBible && hit.glossEn != "sin dato") {
                                            (translatedGlossMap[hit.glossEn.trim()] ?: hit.glossEn)
                                                .substringBefore('/').trim()
                                                .ifEmpty { hit.glossEn }
                                        } else hit.glossEn
                                        Text(
                                            text = "Glosa: $displayGlobalGloss",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Total: ${nf.format(hit.total)} (LXX ${hit.entry.lxx} · NT ${hit.entry.nt})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (hit.entry.books.isNotEmpty()) {
                                    var showAllBooks by remember(hit.entry.l, hit.entry.s) { mutableStateOf(false) }
                                    val visibleBooks = if (showAllBooks || hit.entry.books.size <= 12) hit.entry.books else hit.entry.books.take(12)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Ver versículos en (${hit.entry.books.size} libros):",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                        visibleBooks.forEach { bId ->
                                            val meta = bookMetaMap[bId]
                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .background(MaterialTheme.colorScheme.surface, pillShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, pillShape)
                                                    .clickable {
                                                        onSelectBook(bId)
                                                        query = hit.entry.l
                                                        bookSearchMode = BookSearchMode.LEMMA
                                                        scope = SearchScope.BOOK
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = meta?.nameEs ?: bId,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_call_made),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (hit.entry.books.size > 12) {
                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, pillShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.primary, pillShape)
                                                    .clickable { showAllBooks = !showAllBooks }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (showAllBooks) "Contraer" else "+ ${hit.entry.books.size - 12} más",
                                                    style = MaterialTheme.typography.labelMedium,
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
                }
            }
        }

        // Results: Inside Active Book
        if (scope == SearchScope.BOOK) {
            when {
                activeBook == null -> {
                    item(key = "book_loading") {
                        ScholarCard {
                            Text(
                                text = "Cargando texto de ${bookMetaMap[activeBookId]?.nameEs ?: activeBookId}…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                query.trim().length < 2 -> {
                    item(key = "book_prompt") {
                        ScholarCard {
                            Text(
                                text = "Introduce al menos 2 caracteres para buscar dentro de ${activeBook.nameEs}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                bookResults.isEmpty() -> {
                    item(key = "book_empty") {
                        ScholarCard {
                            Text(
                                text = "Sin coincidencias en ${activeBook.nameEs} para «$query».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    item(key = "book_count") {
                        Text(
                            text = "Mostrando ${bookResults.size} versículos${if (bookResults.size == 60) " (límite 60)" else ""} en ${activeBook.nameEs}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(bookResults, key = { "${it.chapterKey}:${it.verseKey}" }, contentType = { "book_hit" }) { hit ->
                        ScholarCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        val primaryRef = hit.sp.ifEmpty { "${hit.chapterKey}:${hit.verseKey}" }
                                        val refLabel = "${activeBook.nameEs} $primaryRef${if (hit.gr.isNotEmpty() && hit.gr != primaryRef) " (LXX ${hit.gr})" else ""}"
                                        Text(
                                            text = refLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        Text(
                                            text = hit.matchedForm,
                                            fontFamily = if (hit.isHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        Text(
                                            text = "lema ${hit.matchedLemma}",
                                            fontFamily = if (hit.isHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        Text(
                                            text = hit.matchedMorph,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onJumpToBookVerse(activeBook.id, hit.chapterKey, hit.verseKey)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 40.dp)
                                    ) {
                                        Text("Abrir", style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Icon(painter = painterResource(R.drawable.ic_call_made), contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }
                                CompositionLocalProvider(
                                    LocalLayoutDirection provides if (hit.isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
                                ) {
                                    Text(
                                        text = hit.verseText,
                                        fontFamily = if (hit.isHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                        fontSize = if (hit.isHebrew) 19.sp else 17.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                val bookGlossDisplay = if (autoTranslateStepBible && hit.glossNeedsTranslation) {
                                    val es = translatedGlossMap[hit.glossDisplay.trim()]
                                    if (!es.isNullOrBlank()) {
                                        es.substringBefore('/').trim().ifEmpty { es }
                                    } else {
                                        hit.glossDisplay
                                    }
                                } else hit.glossDisplay
                                Text(
                                    text = "${CcatParser.decodeCcatMorphToSpanish(hit.matchedMorph, preferHgibOrder = hit.isHgibNt)} · $bookGlossDisplay",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Results: Embedded Spanish Strong's Dictionary (Greek & Hebrew)
        if (scope == SearchScope.STRONG) {
            when {
                !openStrongsStatus.isReady && openStrongsStatus.isDownloading -> {
                    item(key = "strong_downloading") {
                        ScholarCard {
                            Text(
                                text = "Indexando diccionario Strong integrado (griego y hebreo)… Podrás buscar en unos segundos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                !openStrongsStatus.isReady -> {
                    item(key = "strong_missing") {
                        ScholarCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Diccionario Strong pendiente de indexar",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = openStrongsStatus.error
                                        ?: "Pulsa el botón para indexar los diccionarios Strong en español (griego y hebreo) sin conexión.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onRetryOpenStrongs,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("search_retry_open_strongs_button")
                                ) {
                                    Text("Indexar diccionario Strong")
                                }
                            }
                        }
                    }
                }
                query.trim().length < 2 -> {
                    item(key = "strong_prompt") {
                        ScholarCard {
                            val totalCount = nf.format(openStrongsStatus.greekCount + openStrongsStatus.hebrewCount)
                            Text(
                                text = "Introduce al menos 2 caracteres (ej. G2316, H430, logos, dios, amor) para buscar en las $totalCount entradas Strong en español integradas sin conexión.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                openStrongsResults.isEmpty() -> {
                    item(key = "strong_empty") {
                        ScholarCard {
                            Text(
                                text = "Sin coincidencias en Strong para «$query».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    item(key = "open_strongs_count") {
                        Text(
                            text = "Diccionario Strong (Español · Sin conexión) · ${openStrongsResults.size} entradas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    itemsIndexed(openStrongsResults, key = { idx, entry -> "open_${idx}_${entry.code}" }, contentType = { _, _ -> "strong_hit" }) { _, entry ->
                        val isHebEntry = entry.code.startsWith("H", ignoreCase = true)
                        val displayText = entry.toFormattedSpanishText()
                        ScholarCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = entry.code,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (entry.lemma.isNotBlank()) {
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides if (isHebEntry) LayoutDirection.Rtl else LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = entry.lemma,
                                                fontFamily = if (isHebEntry) NotoSerifHebrewFamily else GentiumPlusFamily,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (entry.translit.isNotBlank()) {
                                        Text(
                                            text = entry.translit,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = displayText.ifBlank { "(Entrada sin texto)" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
