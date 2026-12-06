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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BibleBookMeta
import com.example.data.DataProvenance
import com.example.data.GrammarRuleEntry
import com.example.data.LemmaConcordanceEntry
import com.example.data.OpenStrongsStatus
import com.example.data.StrongDictionaryEntry
import com.example.data.WordData
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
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
                text = "Toca cualquier palabra griega",
                fontFamily = GentiumPlusFamily,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Aquí verás: (A) información léxica y concordancia en los 66 libros, (B) análisis morfológico CCAT/TAGNT + TEGMC, (C) análisis sintáctico MACULA/contextual y (D) explicación pedagógica directa.",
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = word.greekForm,
                    fontFamily = GentiumPlusFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
                        fontFamily = GentiumPlusFamily,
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

        // A. INFORMACIÓN LÉXICA (Strong + STEPBible + Concordancia 66 libros)
        FlatAccordionSection(
            title = "A. Información léxica",
            subtitle = displayTbesgGloss,
            expanded = expandLexicon,
            onToggle = { expandLexicon = !expandLexicon }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Built-in OpenScriptures Strong's Dictionary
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
                                "DICCIONARIO STRONG INTEGRADO"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        if (strongEntry != null) {
                            TextButton(
                                onClick = onToggleAutoTranslate,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("toggle_open_strongs_translate_button")
                            ) {
                                Text(
                                    text = if (autoTranslateStepBible) "Ver EN" else "Traducir ES",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    when {
                        openStrongsStatus.isDownloading -> {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Descargando diccionario Strong oficial (griego y hebreo)…",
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
                                Text("Descargar diccionario Strong")
                            }
                        }
                        word.strongsId.isBlank() || word.strongsId == "sin dato" -> {
                            Text(
                                text = "Sin código Strong asignado en el índice del corpus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        openStrongsStatus.isReady && resolvedOpenStrongsKey == word.id && resolvedOpenStrongsEntry != null -> {
                            val entry = resolvedOpenStrongsEntry
                            val rawEn = entry.toFormattedEnglishText()
                            val isTranslatingStrong = autoTranslateStepBible &&
                                translatedOpenStrongsDoneKey != word.id &&
                                rawEn.isNotBlank()
                            val hasStrongEs = !translatedOpenStrongsText.isNullOrBlank()
                            val displayStrongText = if (autoTranslateStepBible && hasStrongEs) {
                                translatedOpenStrongsText
                            } else {
                                rawEn
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        isTranslatingStrong -> "Traduciendo al español…"
                                        autoTranslateStepBible && hasStrongEs -> translatedOpenStrongsProvenance.labelEs
                                        else -> "Dato lingüístico original (EN)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (autoTranslateStepBible && rawEn.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            pendingEdit = PendingManualEdit(
                                                sourceId = "OpenScriptures-Strong",
                                                entryId = entry.code,
                                                sourceVersion = "OpenScriptures-1.0",
                                                originalText = rawEn,
                                                currentSpanish = displayStrongText
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 34.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Corregir", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Text(
                                text = displayStrongText.ifBlank { "(Entrada sin definición)" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        openStrongsStatus.isReady && resolvedOpenStrongsKey == word.id -> {
                            Text(
                                text = "Sin entrada Strong integrada para ${word.strongsId}.",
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

                // STEPBible TBESG & TFLSJ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isTranslating = autoTranslateStepBible &&
                        word.lexiconTBESG.entry != "sin dato" &&
                        translatedTbesgKey != word.id
                    val anyFailed = autoTranslateStepBible && (translatedTbesgFailed || translatedTflsjFailed)
                    Text(
                        text = when {
                            isTranslating -> "Traduciendo léxico STEPBible…"
                            anyFailed -> "Original EN (sin conexión)"
                            autoTranslateStepBible -> translatedTbesgProvenance.labelEs
                            else -> "Dato lingüístico original (EN)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = onToggleAutoTranslate,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("toggle_stepbible_translate_button")
                    ) {
                        Text(
                            text = if (autoTranslateStepBible) "Ver original (EN)" else "Traducir (ES)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Léxico TBESG:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (autoTranslateStepBible && word.lexiconTBESG.entry != "sin dato") {
                        TextButton(
                            onClick = {
                                val entryKey = word.strongsId.takeIf { it.isNotBlank() && it != "sin dato" } ?: word.lemma
                                pendingEdit = PendingManualEdit(
                                    sourceId = "STEPBible-TBESG",
                                    entryId = entryKey,
                                    sourceVersion = "TBESG-1.0",
                                    originalText = word.lexiconTBESG.entry,
                                    currentSpanish = displayTbesgEntry
                                )
                            },
                            modifier = Modifier.heightIn(min = 32.dp)
                        ) {
                            Text("Corregir", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    text = displayTbesgEntry,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Léxico TFLSJ (${translatedTflsjProvenance.labelEs}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (autoTranslateStepBible && !rawTflsjText.startsWith("sin dato") && !rawTflsjText.startsWith("Cargando")) {
                        TextButton(
                            onClick = {
                                val strongKey = word.strongsId.takeIf { it.isNotBlank() && it != "sin dato" } ?: word.id
                                pendingEdit = PendingManualEdit(
                                    sourceId = "STEPBible-TFLSJ",
                                    entryId = strongKey,
                                    sourceVersion = "TFLSJ-1.0",
                                    originalText = rawTflsjText,
                                    currentSpanish = tflsjDisplayText
                                )
                            },
                            modifier = Modifier.heightIn(min = 32.dp)
                        ) {
                            Text("Corregir", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    text = tflsjDisplayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Whole-Bible 66-book concordance via lemma_index.json
                if (lemmaConcordance != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                        if (lemmaConcordance.books.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                lemmaConcordance.books.forEach { bId ->
                                    val label = catalogMap[bId]?.nameEs ?: bId
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, FlatBoxShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, FlatBoxShape)
                                            .clickable { onOpenLemmaInBook(bId, word.lemma) }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$label →",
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
                            Text(
                                text = occ.context,
                                fontFamily = GentiumPlusFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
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
            title = if (word.corpusSource == "NT") "Variantes textuales (TAGNT)" else "Variantes de manuscritos (CCAT)",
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
