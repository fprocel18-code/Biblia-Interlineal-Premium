package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BibleBookMeta
import com.example.data.ConcordanceVerseRef
import com.example.data.DataProvenance
import com.example.data.GrammarRuleEntry
import com.example.data.LemmaConcordanceEntry
import com.example.data.OpenStrongsStatus
import com.example.data.StrongDictionaryEntry
import com.example.data.WordConcordanceReport
import com.example.data.WordData
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSerifHebrewFamily
import com.example.utils.CcatParser
import com.example.utils.WordMorphDetail
import com.example.utils.WordSyntaxDetail

private val FlatBoxShape = RoundedCornerShape(6.dp)
private val SheetTopShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

@Composable
fun WordDetailBottomSheet(
    word: WordData,
    verseRefDisplay: String,
    activeBookName: String,
    catalogMap: Map<String, BibleBookMeta>,
    wordMorphDetail: WordMorphDetail?,
    wordSyntaxDetail: WordSyntaxDetail?,
    recommendedRules: List<GrammarRuleEntry>,
    lemmaConcordance: LemmaConcordanceEntry?,
    wordConcordance: WordConcordanceReport? = null,
    loadingConcordance: Boolean = false,
    resolvedTflsjKey: String?,
    resolvedTflsjText: String?,
    autoTranslateStepBible: Boolean,
    translatedTbesgKey: String?,
    translatedTbesgGloss: String?,
    translatedTbesgEntry: String?,
    translatedTbesgProvenance: DataProvenance,
    translatedTbesgFailed: Boolean,
    translatedTflsjKey: String?,
    translatedTflsjText: String?,
    translatedTflsjProvenance: DataProvenance,
    translatedTflsjFailed: Boolean,
    onToggleAutoTranslate: () -> Unit,
    openStrongsStatus: OpenStrongsStatus,
    resolvedOpenStrongsKey: String?,
    resolvedOpenStrongsEntry: StrongDictionaryEntry?,
    translatedOpenStrongsText: String?,
    translatedOpenStrongsProvenance: DataProvenance,
    translatedOpenStrongsDoneKey: String?,
    onRetryOpenStrongs: () -> Unit,
    onClose: () -> Unit,
    onJumpToRef: (String) -> Unit,
    onJumpToPassage: (String, String, String) -> Unit = { _, _, _ -> },
    onOpenGrammarRule: (String) -> Unit,
    onOpenCourseModule: (Int) -> Unit,
    onOpenLemmaInBook: (String, String) -> Unit,
    onSaveManualTranslation: (sourceId: String, entryId: String, sourceVersion: String, originalText: String, correctedText: String) -> Unit
) {
    BackHandler(onBack = onClose)

    val scrimInteraction = remember { MutableInteractionSource() }
    val sheetInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = scrimInteraction, indication = null, onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .background(MaterialTheme.colorScheme.surface, SheetTopShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, SheetTopShape)
                .clickable(interactionSource = sheetInteraction, indication = null, onClick = {})
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                WordDetailContent(
                    word = word,
                    verseRefDisplay = verseRefDisplay,
                    activeBookName = activeBookName,
                    catalogMap = catalogMap,
                    wordMorphDetail = wordMorphDetail,
                    wordSyntaxDetail = wordSyntaxDetail,
                    recommendedRules = recommendedRules,
                    lemmaConcordance = lemmaConcordance,
                    wordConcordance = wordConcordance,
                    loadingConcordance = loadingConcordance,
                    resolvedTflsjKey = resolvedTflsjKey,
                    resolvedTflsjText = resolvedTflsjText,
                    autoTranslateStepBible = autoTranslateStepBible,
                    translatedTbesgKey = translatedTbesgKey,
                    translatedTbesgGloss = translatedTbesgGloss,
                    translatedTbesgEntry = translatedTbesgEntry,
                    translatedTbesgProvenance = translatedTbesgProvenance,
                    translatedTbesgFailed = translatedTbesgFailed,
                    translatedTflsjKey = translatedTflsjKey,
                    translatedTflsjText = translatedTflsjText,
                    translatedTflsjProvenance = translatedTflsjProvenance,
                    translatedTflsjFailed = translatedTflsjFailed,
                    onToggleAutoTranslate = onToggleAutoTranslate,
                    openStrongsStatus = openStrongsStatus,
                    resolvedOpenStrongsKey = resolvedOpenStrongsKey,
                    resolvedOpenStrongsEntry = resolvedOpenStrongsEntry,
                    translatedOpenStrongsText = translatedOpenStrongsText,
                    translatedOpenStrongsProvenance = translatedOpenStrongsProvenance,
                    translatedOpenStrongsDoneKey = translatedOpenStrongsDoneKey,
                    onRetryOpenStrongs = onRetryOpenStrongs,
                    onClose = onClose,
                    onJumpToRef = onJumpToRef,
                    onJumpToPassage = onJumpToPassage,
                    onOpenGrammarRule = onOpenGrammarRule,
                    onOpenCourseModule = onOpenCourseModule,
                    onOpenLemmaInBook = onOpenLemmaInBook,
                    onSaveManualTranslation = onSaveManualTranslation
                )
            }
        }
    }
}

@Composable
fun WordDetailSidebar(
    word: WordData?,
    verseRefDisplay: String,
    activeBookName: String,
    catalogMap: Map<String, BibleBookMeta>,
    wordMorphDetail: WordMorphDetail?,
    wordSyntaxDetail: WordSyntaxDetail?,
    recommendedRules: List<GrammarRuleEntry>,
    lemmaConcordance: LemmaConcordanceEntry?,
    wordConcordance: WordConcordanceReport? = null,
    loadingConcordance: Boolean = false,
    resolvedTflsjKey: String?,
    resolvedTflsjText: String?,
    autoTranslateStepBible: Boolean,
    translatedTbesgKey: String?,
    translatedTbesgGloss: String?,
    translatedTbesgEntry: String?,
    translatedTbesgProvenance: DataProvenance,
    translatedTbesgFailed: Boolean,
    translatedTflsjKey: String?,
    translatedTflsjText: String?,
    translatedTflsjProvenance: DataProvenance,
    translatedTflsjFailed: Boolean,
    onToggleAutoTranslate: () -> Unit,
    openStrongsStatus: OpenStrongsStatus,
    resolvedOpenStrongsKey: String?,
    resolvedOpenStrongsEntry: StrongDictionaryEntry?,
    translatedOpenStrongsText: String?,
    translatedOpenStrongsProvenance: DataProvenance,
    translatedOpenStrongsDoneKey: String?,
    onRetryOpenStrongs: () -> Unit,
    onClose: () -> Unit,
    onJumpToRef: (String) -> Unit,
    onJumpToPassage: (String, String, String) -> Unit = { _, _, _ -> },
    onOpenGrammarRule: (String) -> Unit,
    onOpenCourseModule: (Int) -> Unit,
    onOpenLemmaInBook: (String, String) -> Unit,
    onSaveManualTranslation: (sourceId: String, entryId: String, sourceVersion: String, originalText: String, correctedText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    ScholarCard(modifier = modifier) {
        if (word == null) {
            Text(
                text = "Inspector filológico y sintáctico",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Toca cualquier palabra griega o hebrea",
                fontFamily = GentiumPlusFamily,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Aquí verás: (A) glosa, diccionario Strong y concordancia en los 66 libros, (B) análisis morfológico griego o hebreo, (C) análisis sintáctico y (D) explicación pedagógica directa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                WordDetailContent(
                    word = word,
                    verseRefDisplay = verseRefDisplay,
                    activeBookName = activeBookName,
                    catalogMap = catalogMap,
                    wordMorphDetail = wordMorphDetail,
                    wordSyntaxDetail = wordSyntaxDetail,
                    recommendedRules = recommendedRules,
                    lemmaConcordance = lemmaConcordance,
                    wordConcordance = wordConcordance,
                    loadingConcordance = loadingConcordance,
                    resolvedTflsjKey = resolvedTflsjKey,
                    resolvedTflsjText = resolvedTflsjText,
                    autoTranslateStepBible = autoTranslateStepBible,
                    translatedTbesgKey = translatedTbesgKey,
                    translatedTbesgGloss = translatedTbesgGloss,
                    translatedTbesgEntry = translatedTbesgEntry,
                    translatedTbesgProvenance = translatedTbesgProvenance,
                    translatedTbesgFailed = translatedTbesgFailed,
                    translatedTflsjKey = translatedTflsjKey,
                    translatedTflsjText = translatedTflsjText,
                    translatedTflsjProvenance = translatedTflsjProvenance,
                    translatedTflsjFailed = translatedTflsjFailed,
                    onToggleAutoTranslate = onToggleAutoTranslate,
                    openStrongsStatus = openStrongsStatus,
                    resolvedOpenStrongsKey = resolvedOpenStrongsKey,
                    resolvedOpenStrongsEntry = resolvedOpenStrongsEntry,
                    translatedOpenStrongsText = translatedOpenStrongsText,
                    translatedOpenStrongsProvenance = translatedOpenStrongsProvenance,
                    translatedOpenStrongsDoneKey = translatedOpenStrongsDoneKey,
                    onRetryOpenStrongs = onRetryOpenStrongs,
                    onClose = onClose,
                    onJumpToRef = onJumpToRef,
                    onJumpToPassage = onJumpToPassage,
                    onOpenGrammarRule = onOpenGrammarRule,
                    onOpenCourseModule = onOpenCourseModule,
                    onOpenLemmaInBook = onOpenLemmaInBook,
                    onSaveManualTranslation = onSaveManualTranslation
                )
            }
        }
    }
}

private data class PendingManualEdit(
    val sourceId: String,
    val entryId: String,
    val sourceVersion: String,
    val originalText: String,
    val currentSpanish: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailContent(
    word: WordData,
    verseRefDisplay: String,
    activeBookName: String,
    catalogMap: Map<String, BibleBookMeta>,
    wordMorphDetail: WordMorphDetail?,
    wordSyntaxDetail: WordSyntaxDetail?,
    recommendedRules: List<GrammarRuleEntry>,
    lemmaConcordance: LemmaConcordanceEntry?,
    wordConcordance: WordConcordanceReport? = null,
    loadingConcordance: Boolean = false,
    resolvedTflsjKey: String?,
    resolvedTflsjText: String?,
    autoTranslateStepBible: Boolean,
    translatedTbesgKey: String?,
    translatedTbesgGloss: String?,
    translatedTbesgEntry: String?,
    translatedTbesgProvenance: DataProvenance,
    translatedTbesgFailed: Boolean,
    translatedTflsjKey: String?,
    translatedTflsjText: String?,
    translatedTflsjProvenance: DataProvenance,
    translatedTflsjFailed: Boolean,
    onToggleAutoTranslate: () -> Unit,
    openStrongsStatus: OpenStrongsStatus,
    resolvedOpenStrongsKey: String?,
    resolvedOpenStrongsEntry: StrongDictionaryEntry?,
    translatedOpenStrongsText: String?,
    translatedOpenStrongsProvenance: DataProvenance,
    translatedOpenStrongsDoneKey: String?,
    onRetryOpenStrongs: () -> Unit,
    onClose: () -> Unit,
    onJumpToRef: (String) -> Unit,
    onJumpToPassage: (String, String, String) -> Unit = { _, _, _ -> },
    onOpenGrammarRule: (String) -> Unit,
    onOpenCourseModule: (Int) -> Unit,
    onOpenLemmaInBook: (String, String) -> Unit,
    onSaveManualTranslation: (sourceId: String, entryId: String, sourceVersion: String, originalText: String, correctedText: String) -> Unit
) {
    val guide = remember(word.id, word.morphCode) { CcatParser.buildPedagogicalGuide(word) }
    val rawTflsjText = if (resolvedTflsjKey == word.id && resolvedTflsjText != null) {
        resolvedTflsjText
    } else {
        word.lexiconTFLSJ.entry
    }
    val displayTbesgGloss = if (autoTranslateStepBible && translatedTbesgKey == word.id && !translatedTbesgGloss.isNullOrBlank()) {
        translatedTbesgGloss
    } else {
        word.lexiconTBESG.briefEnglishGloss
    }
    val displayTbesgEntry = if (autoTranslateStepBible && translatedTbesgKey == word.id && !translatedTbesgEntry.isNullOrBlank()) {
        translatedTbesgEntry
    } else {
        word.lexiconTBESG.entry
    }
    val tflsjDisplayText = if (autoTranslateStepBible && translatedTflsjKey == word.id && !translatedTflsjText.isNullOrBlank()) {
        translatedTflsjText
    } else {
        rawTflsjText
    }

    var expandLexicon by remember(word.id) { mutableStateOf(true) }
    var expandMorph by remember(word.id) { mutableStateOf(true) }
    var expandSyntax by remember(word.id) { mutableStateOf(true) }
    var expandPedagogy by remember(word.id) { mutableStateOf(true) }
    var expandOccurrences by remember(word.id) { mutableStateOf(false) }
    var expandVariants by remember(word.id) { mutableStateOf(false) }
    var showTegmcEn by remember(word.id) { mutableStateOf(false) }
    var pendingEdit by remember { mutableStateOf<PendingManualEdit?>(null) }
    var showFullConcordanceModal by remember(word.id) { mutableStateOf(false) }
    var concTestamentFilter by remember(word.id) { mutableStateOf("ALL") }
    var concSelectedBookId by remember(word.id) { mutableStateOf<String?>(null) }
    var showAllConcordanceBooks by remember(word.id) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header block
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (verseRefDisplay.isNotEmpty()) {
                        Text(
                            text = verseRefDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "Palabra ${word.position}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("·", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = word.strongsId,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                val isHebrewWord = word.corpusSource == "HEB"
                val scriptFont = if (isHebrewWord) NotoSerifHebrewFamily else GentiumPlusFamily
                Spacer(modifier = Modifier.height(2.dp))
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isHebrewWord) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = word.greekForm,
                        fontFamily = scriptFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isHebrewWord) 28.sp else 26.sp,
                        lineHeight = 34.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = word.transliteration,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("·", color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = "Lema: ${word.lemma}",
                        fontFamily = scriptFont,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_inspector_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close_inspector)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // A. INFORMACIÓN LÉXICA (Diccionario Strong ES integrado + Concordancia 66 libros)
        val strongHeadlineEntry = if (resolvedOpenStrongsKey == word.id) resolvedOpenStrongsEntry else null
        val lexiconSubtitle = word.glossEs.takeIf { it.isNotBlank() && it != "sin dato" }
            ?: strongHeadlineEntry?.toConciseSpanishGloss()?.takeIf { it.isNotBlank() }
            ?: displayTbesgGloss
        FlatAccordionSection(
            title = "A. Información léxica",
            subtitle = lexiconSubtitle,
            expanded = expandLexicon,
            onToggle = { expandLexicon = !expandLexicon }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, FlatBoxShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary, FlatBoxShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val strongEntry = if (resolvedOpenStrongsKey == word.id) resolvedOpenStrongsEntry else null
                        Text(
                            text = if (strongEntry != null) {
                                "DICCIONARIO STRONG · ${strongEntry.code}"
                            } else {
                                "DICCIONARIO STRONG INTEGRADO (ES)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    when {
                        openStrongsStatus.isDownloading -> {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Indexando diccionario Strong integrado (griego y hebreo)…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        !openStrongsStatus.isReady && openStrongsStatus.error != null -> {
                            Text(
                                text = openStrongsStatus.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = onRetryOpenStrongs,
                                shape = FlatBoxShape,
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("retry_open_strongs_button")
                            ) {
                                Text("Indexar diccionario Strong")
                            }
                        }
                        resolvedOpenStrongsKey == word.id && resolvedOpenStrongsEntry != null -> {
                            val entry = resolvedOpenStrongsEntry
                            val spanishBody = entry.toFormattedSpanishText()
                            Text(
                                text = "Definición Strong oficial (español · sin conexión)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = spanishBody.ifBlank { "(Entrada sin definición)" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        word.strongsId.isBlank() || word.strongsId == "sin dato" -> {
                            Text(
                                text = "Sin código Strong asignado en este término.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        resolvedOpenStrongsKey == word.id -> {
                            Text(
                                text = "Sin entrada Strong para ${word.strongsId} en el diccionario integrado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            Text(
                                text = "Consultando Strong (${word.strongsId})…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Whole-Bible verse-level concordance (OT + NT for Greek, OT for Hebrew)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val activeReport = wordConcordance?.takeIf { it.wordId == word.id }
                when {
                    loadingConcordance && activeReport == null -> {
                        Text(
                            text = "Cargando concordancia por libro, capítulo y versículo…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    activeReport != null && activeReport.references.isNotEmpty() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (activeReport.isHebrew) {
                                    "Concordancia bíblica completa (AT Hebreo · 39 libros)"
                                } else {
                                    "Concordancia bíblica completa (AT LXX + NT · 66 libros)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (activeReport.isHebrew) {
                                    "Total: ${activeReport.otVerseCount} versículos en ${activeReport.bookCounts.size} libros del Antiguo Testamento"
                                } else {
                                    "Total: ${activeReport.references.size} versículos (AT: ${activeReport.otVerseCount} · NT: ${activeReport.ntVerseCount}) en ${activeReport.bookCounts.size} libros"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (!activeReport.isHebrew) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val tabOptions = listOf(
                                        "ALL" to "Todos (${activeReport.references.size})",
                                        "OT" to "AT (${activeReport.otVerseCount})",
                                        "NT" to "NT (${activeReport.ntVerseCount})"
                                    )
                                    tabOptions.forEach { (key, label) ->
                                        val selected = concTestamentFilter == key
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                    FlatBoxShape
                                                )
                                                .border(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                    FlatBoxShape
                                                )
                                                .clickable {
                                                    concTestamentFilter = key
                                                    concSelectedBookId = null
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("concordance_filter_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            val booksForFilter = activeReport.bookCounts.filter { (meta, _) ->
                                when (concTestamentFilter) {
                                    "OT" -> meta.testament != "NT"
                                    "NT" -> meta.testament == "NT"
                                    else -> true
                                }
                            }

                            if (booksForFilter.isNotEmpty()) {
                                val displayedBooks = if (showAllConcordanceBooks || booksForFilter.size <= 14) {
                                    booksForFilter
                                } else {
                                    booksForFilter.take(14)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val allSelected = concSelectedBookId == null
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .background(
                                                if (allSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                FlatBoxShape
                                            )
                                            .border(
                                                1.dp,
                                                if (allSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                                FlatBoxShape
                                            )
                                            .clickable { concSelectedBookId = null }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Todos los libros",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    displayedBooks.forEach { (meta, count) ->
                                        val isSel = concSelectedBookId == meta.id
                                        val prefixTag = if (meta.testament == "NT") "NT·" else ""
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 34.dp)
                                                .background(
                                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                    FlatBoxShape
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                    FlatBoxShape
                                                )
                                                .clickable {
                                                    concSelectedBookId = if (isSel) null else meta.id
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$prefixTag${meta.nameEs} ($count)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (booksForFilter.size > 14) {
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 34.dp)
                                                .background(MaterialTheme.colorScheme.surface, FlatBoxShape)
                                                .border(1.dp, MaterialTheme.colorScheme.primary, FlatBoxShape)
                                                .clickable { showAllConcordanceBooks = !showAllConcordanceBooks }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (showAllConcordanceBooks) "Contraer libros" else "+ ${booksForFilter.size - 14} libros más",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            val filteredRefs = activeReport.references.filter { ref ->
                                val passTestament = when (concTestamentFilter) {
                                    "OT" -> ref.testament != "NT"
                                    "NT" -> ref.testament == "NT"
                                    else -> true
                                }
                                val passBook = concSelectedBookId == null || ref.bookId == concSelectedBookId
                                passTestament && passBook
                            }

                            val previewRefs = filteredRefs.take(24)
                            if (previewRefs.isNotEmpty()) {
                                Text(
                                    text = "Citas bíblicas (${filteredRefs.size}): toca cualquiera para abrir el versículo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    previewRefs.forEach { ref ->
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .background(MaterialTheme.colorScheme.surface, FlatBoxShape)
                                                .border(
                                                    1.dp,
                                                    if (ref.testament == "NT") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                                    FlatBoxShape
                                                )
                                                .clickable {
                                                    onJumpToPassage(ref.bookId, ref.chapterKey, ref.verseKey)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${ref.bookNameEs} ${ref.refDisplay} →",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showFullConcordanceModal = true },
                                shape = FlatBoxShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("open_full_concordance_button")
                            ) {
                                Text(
                                    text = if (filteredRefs.size > 24) {
                                        "Ver los ${filteredRefs.size} versículos completos (capítulo y versículo)"
                                    } else {
                                        "Abrir vista completa de concordancia (${activeReport.references.size})"
                                    }
                                )
                            }
                        }
                    }
                    lemmaConcordance != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Concordancia bíblica completa (66 libros)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Total: ${lemmaConcordance.lxx + lemmaConcordance.nt} apariciones (AT LXX: ${lemmaConcordance.lxx} · NT: ${lemmaConcordance.nt})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "Sin otras apariciones registradas para este término.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // B. ANÁLISIS MORFOLÓGICO (CCAT / TAGNT + STEPBible TEGMC)
        FlatAccordionSection(
            title = "B. Análisis morfológico",
            subtitle = "${wordMorphDetail?.posLabel ?: "Morfología"} · ${word.morphCode}",
            expanded = expandMorph,
            onToggle = { expandMorph = !expandMorph }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fuente: ${wordMorphDetail?.sourceLabel ?: if (word.corpusSource == "NT") "STEPBible TAGNT" else "CCAT lxxmorph"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = word.morphCode,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                wordMorphDetail?.fields?.forEach { (k, v) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = k,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = v,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = word.decomposition,
                    fontFamily = GentiumPlusFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // TEGMC Official Grammatical Code Note
                if (wordMorphDetail?.tegmcSummaryEs != null || wordMorphDetail?.tegmcDescriptionEs != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, FlatBoxShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, FlatBoxShape)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STEPBible TEGMC (CC BY 4.0)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!wordMorphDetail.tegmcDescriptionEn.isNullOrBlank()) {
                                TextButton(
                                    onClick = { showTegmcEn = !showTegmcEn },
                                    modifier = Modifier.heightIn(min = 32.dp)
                                ) {
                                    Text(if (showTegmcEn) "Ver ES" else "Ver EN", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        wordMorphDetail.tegmcSummaryEs?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val descText = if (showTegmcEn) {
                            wordMorphDetail.tegmcDescriptionEn
                        } else {
                            wordMorphDetail.tegmcDescriptionEs ?: wordMorphDetail.tegmcDescriptionEn
                        }
                        descText?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (word.isLoadedTerm && !word.loadedTermNote.isNullOrEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.tertiaryContainer, FlatBoxShape)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = word.loadedTermNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // C. ANÁLISIS SINTÁCTICO (MACULA Greek SBLGNT separado de Inferencia contextual)
        FlatAccordionSection(
            title = "C. Análisis sintáctico",
            subtitle = wordSyntaxDetail?.contextualRole ?: "Función en la cláusula",
            expanded = expandSyntax,
            onToggle = { expandSyntax = !expandSyntax }
        ) {
            if (wordSyntaxDetail != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val isConfirmed = !wordSyntaxDetail.isContextualInferenceOnly
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isConfirmed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                FlatBoxShape
                            )
                            .border(
                                1.dp,
                                if (isConfirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                FlatBoxShape
                            )
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (isConfirmed) {
                                "Dato confirmado: ${wordSyntaxDetail.confirmedSourceName} · ${wordSyntaxDetail.confirmedSourceRole}"
                            } else {
                                "Interpretación contextual (heurística): no procede de anotación arbórea explícita"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isConfirmed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Función: ${wordSyntaxDetail.contextualRole}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = wordSyntaxDetail.contextualExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!wordSyntaxDetail.louwNidaCode.isNullOrBlank()) {
                        Text(
                            text = "Dominio semántico Louw-Nida (MACULA): ${wordSyntaxDetail.louwNidaCode}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (wordSyntaxDetail.alternativeReadings.isNotEmpty()) {
                        Text(
                            text = "Lecturas alternativas a considerar:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        wordSyntaxDetail.alternativeReadings.forEach { alt ->
                            Text(
                                text = "• $alt",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // D. EXPLICACIÓN PEDAGÓGICA Y REGLAS DIRECTAS
        FlatAccordionSection(
            title = "D. Explicación pedagógica y reglas",
            subtitle = guide.posCategory.label,
            expanded = expandPedagogy,
            onToggle = { expandPedagogy = !expandPedagogy }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = guide.roleExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = guide.structureTip,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (recommendedRules.isNotEmpty()) {
                    Text(
                        text = "Reglas gramaticales aplicables a esta palabra:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    recommendedRules.forEach { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, FlatBoxShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline, FlatBoxShape)
                                .clickable { onOpenGrammarRule(rule.id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rule.simpleSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Aprender",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val primaryRuleId = recommendedRules.firstOrNull()?.id
                    if (primaryRuleId != null) {
                        OutlinedButton(
                            onClick = { onOpenGrammarRule(primaryRuleId) },
                            shape = FlatBoxShape,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("inspector_learn_rule_button")
                        ) {
                            Text("Aprender esta regla")
                        }
                    }
                    if (word.corpusSource != "HEB") {
                        TextButton(
                            onClick = { onOpenCourseModule(guide.recommendedModule) },
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("inspector_learn_module_button")
                        ) {
                            Text("Abrir lección completa (Módulo ${guide.recommendedModule})")
                            Spacer(modifier = Modifier.size(4.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_call_made),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Occurrences in Active Book
        FlatAccordionSection(
            title = "Ocurrencias en $activeBookName",
            subtitle = "${word.otherLxxUses.totalInGenesis} apariciones",
            expanded = expandOccurrences,
            onToggle = { expandOccurrences = !expandOccurrences }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (word.otherLxxUses.sampleRefs.isNotEmpty()) {
                    word.otherLxxUses.sampleRefs.forEachIndexed { idx, occ ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = occ.ref,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = { onJumpToRef(occ.ref) },
                                    modifier = Modifier.heightIn(min = 32.dp)
                                ) {
                                    Text("Ir al versículo", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (word.corpusSource == "HEB") LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = occ.context,
                                    fontFamily = if (word.corpusSource == "HEB") NotoSerifHebrewFamily else GentiumPlusFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "sin dato en la muestra cargada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Textual Variants
        FlatAccordionSection(
            title = when (word.corpusSource) {
                "HEB" -> "Edición del texto hebreo"
                "NT" -> "Variantes textuales (TAGNT)"
                else -> "Variantes de manuscritos (CCAT)"
            },
            subtitle = if (!word.variants.isNullOrEmpty()) "${word.variants.size} variantes" else word.variantStatus,
            expanded = expandVariants,
            onToggle = { expandVariants = !expandVariants }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!word.variants.isNullOrEmpty()) {
                    word.variants.forEach { vBlock ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Base: ${vBlock.baseReading} (${vBlock.baseWitnesses})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            vBlock.readings.forEach { reading ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant, FlatBoxShape)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = reading.readingGreek,
                                        fontFamily = GentiumPlusFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Testigos: ${reading.witnesses} · ${reading.variantType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = reading.effectOnMeaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = word.variantStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    pendingEdit?.let { edit ->
        var draftText by remember(edit) { mutableStateOf(edit.currentSpanish) }
        AlertDialog(
            onDismissRequest = { pendingEdit = null },
            title = { Text("Corregir traducción (${edit.sourceId})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Original (EN): ${edit.originalText.take(220)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        label = { Text("Traducción revisada (ES)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onSaveManualTranslation(
                                edit.sourceId,
                                edit.entryId,
                                edit.sourceVersion,
                                edit.originalText,
                                draftText
                            )
                            pendingEdit = null
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingEdit = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val modalReport = wordConcordance?.takeIf { it.wordId == word.id }
    if (showFullConcordanceModal && modalReport != null) {
        FullConcordanceDialog(
            report = modalReport,
            initialTestamentFilter = concTestamentFilter,
            initialBookId = concSelectedBookId,
            onJumpToPassage = { bookId, chKey, vKey ->
                showFullConcordanceModal = false
                onJumpToPassage(bookId, chKey, vKey)
            },
            onDismiss = { showFullConcordanceModal = false }
        )
    }
}

@Composable
private fun FullConcordanceDialog(
    report: WordConcordanceReport,
    initialTestamentFilter: String,
    initialBookId: String?,
    onJumpToPassage: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var testamentFilter by remember(report.wordId) { mutableStateOf(initialTestamentFilter) }
    var selectedBookId by remember(report.wordId) { mutableStateOf(initialBookId) }

    val availableBooks = remember(report, testamentFilter) {
        report.bookCounts.filter { (meta, _) ->
            when (testamentFilter) {
                "OT" -> meta.testament != "NT"
                "NT" -> meta.testament == "NT"
                else -> true
            }
        }
    }

    val filteredRefs = remember(report, testamentFilter, selectedBookId) {
        report.references.filter { ref ->
            val passT = when (testamentFilter) {
                "OT" -> ref.testament != "NT"
                "NT" -> ref.testament == "NT"
                else -> true
            }
            val passB = selectedBookId == null || ref.bookId == selectedBookId
            passT && passB
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Concordancia: ${report.queryLabel}",
                            fontFamily = if (report.isHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (report.isHebrew) {
                                "${report.otVerseCount} versículos en ${report.bookCounts.size} libros (AT Hebreo)"
                            } else {
                                "${report.references.size} versículos (AT: ${report.otVerseCount} · NT: ${report.ntVerseCount}) en ${report.bookCounts.size} libros"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                if (!report.isHebrew) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "ALL" to "Todos (${report.references.size})",
                            "OT" to "AT (${report.otVerseCount})",
                            "NT" to "NT (${report.ntVerseCount})"
                        ).forEach { (key, label) ->
                            val sel = testamentFilter == key
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .background(
                                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        FlatBoxShape
                                    )
                                    .border(
                                        1.dp,
                                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        FlatBoxShape
                                    )
                                    .clickable {
                                        testamentFilter = key
                                        selectedBookId = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val allBooksSel = selectedBookId == null
                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .background(
                                if (allBooksSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                FlatBoxShape
                            )
                            .border(
                                1.dp,
                                if (allBooksSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                FlatBoxShape
                            )
                            .clickable { selectedBookId = null }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Todos (${filteredRefs.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    availableBooks.forEach { (meta, cnt) ->
                        val isSel = selectedBookId == meta.id
                        val prefix = if (meta.testament == "NT") "NT·" else ""
                        Box(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    FlatBoxShape
                                )
                                .border(
                                    1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    FlatBoxShape
                                )
                                .clickable { selectedBookId = if (isSel) null else meta.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$prefix${meta.nameEs} ($cnt)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = filteredRefs,
                        key = { "${it.bookId}:${it.chapterKey}:${it.verseKey}" }
                    ) { ref ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), FlatBoxShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FlatBoxShape)
                                .clickable { onJumpToPassage(ref.bookId, ref.chapterKey, ref.verseKey) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (ref.testament == "NT") MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                            FlatBoxShape
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (ref.testament == "NT") "NT" else "AT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ref.testament == "NT") MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "${ref.bookNameEs} ${ref.refDisplay}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Abrir →",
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

@Composable
private fun FlatAccordionSection(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onToggle)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Contraer" else "Expandir",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        if (expanded) {
            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                content()
            }
        }
    }
}
