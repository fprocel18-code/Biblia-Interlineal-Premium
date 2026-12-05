package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.OpenStrongsStatus
import com.example.data.StrongDictionaryEntry
import com.example.data.WordData
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.utils.CcatParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailBottomSheet(
    word: WordData,
    verseRefDisplay: String,
    activeBookName: String,
    resolvedTflsjKey: String?,
    resolvedTflsjText: String?,
    autoTranslateStepBible: Boolean,
    translatedTbesgKey: String?,
    translatedTbesgGloss: String?,
    translatedTbesgEntry: String?,
    translatedTbesgFailed: Boolean,
    translatedTflsjKey: String?,
    translatedTflsjText: String?,
    translatedTflsjFailed: Boolean,
    onToggleAutoTranslate: () -> Unit,
    openStrongsStatus: OpenStrongsStatus,
    resolvedOpenStrongsKey: String?,
    resolvedOpenStrongsEntry: StrongDictionaryEntry?,
    translatedOpenStrongsText: String?,
    translatedOpenStrongsDoneKey: String?,
    onRetryOpenStrongs: () -> Unit,
    onClose: () -> Unit,
    onJumpToRef: (String) -> Unit,
    onOpenLearnModule: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            WordDetailContent(
                word = word,
                verseRefDisplay = verseRefDisplay,
                activeBookName = activeBookName,
                resolvedTflsjKey = resolvedTflsjKey,
                resolvedTflsjText = resolvedTflsjText,
                autoTranslateStepBible = autoTranslateStepBible,
                translatedTbesgKey = translatedTbesgKey,
                translatedTbesgGloss = translatedTbesgGloss,
                translatedTbesgEntry = translatedTbesgEntry,
                translatedTbesgFailed = translatedTbesgFailed,
                translatedTflsjKey = translatedTflsjKey,
                translatedTflsjText = translatedTflsjText,
                translatedTflsjFailed = translatedTflsjFailed,
                onToggleAutoTranslate = onToggleAutoTranslate,
                openStrongsStatus = openStrongsStatus,
                resolvedOpenStrongsKey = resolvedOpenStrongsKey,
                resolvedOpenStrongsEntry = resolvedOpenStrongsEntry,
                translatedOpenStrongsText = translatedOpenStrongsText,
                translatedOpenStrongsDoneKey = translatedOpenStrongsDoneKey,
                onRetryOpenStrongs = onRetryOpenStrongs,
                onClose = onClose,
                onJumpToRef = onJumpToRef,
                onOpenLearnModule = onOpenLearnModule
            )
        }
    }
}

@Composable
fun WordDetailSidebar(
    word: WordData?,
    verseRefDisplay: String,
    activeBookName: String,
    resolvedTflsjKey: String?,
    resolvedTflsjText: String?,
    autoTranslateStepBible: Boolean,
    translatedTbesgKey: String?,
    translatedTbesgGloss: String?,
    translatedTbesgEntry: String?,
    translatedTbesgFailed: Boolean,
    translatedTflsjKey: String?,
    translatedTflsjText: String?,
    translatedTflsjFailed: Boolean,
    onToggleAutoTranslate: () -> Unit,
    openStrongsStatus: OpenStrongsStatus,
    resolvedOpenStrongsKey: String?,
    resolvedOpenStrongsEntry: StrongDictionaryEntry?,
    translatedOpenStrongsText: String?,
    translatedOpenStrongsDoneKey: String?,
    onRetryOpenStrongs: () -> Unit,
    onClose: () -> Unit,
    onJumpToRef: (String) -> Unit,
    onOpenLearnModule: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ScholarCard(modifier = modifier) {
        if (word == null) {
            Text(
                text = "Inspector filológico",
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
                text = "Aquí verás la guía pedagógica, el diccionario Strong integrado (traducido automáticamente al español), el análisis morfológico completo, las definiciones léxicas STEPBible (TBESG y TFLSJ), variantes textuales y ocurrencias en el corpus.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                WordDetailContent(
                    word = word,
                    verseRefDisplay = verseRefDisplay,
                    activeBookName = activeBookName,
                    resolvedTflsjKey = resolvedTflsjKey,
                    resolvedTflsjText = resolvedTflsjText,
                    autoTranslateStepBible = autoTranslateStepBible,
                    translatedTbesgKey = translatedTbesgKey,
                    translatedTbesgGloss = translatedTbesgGloss,
                    translatedTbesgEntry = translatedTbesgEntry,
                    translatedTbesgFailed = translatedTbesgFailed,
                    translatedTflsjKey = translatedTflsjKey,
                    translatedTflsjText = translatedTflsjText,
                    translatedTflsjFailed = translatedTflsjFailed,
                    onToggleAutoTranslate = onToggleAutoTranslate,
                    openStrongsStatus = openStrongsStatus,
                    resolvedOpenStrongsKey = resolvedOpenStrongsKey,
                    resolvedOpenStrongsEntry = resolvedOpenStrongsEntry,
                    translatedOpenStrongsText = translatedOpenStrongsText,
                    translatedOpenStrongsDoneKey = translatedOpenStrongsDoneKey,
                    onRetryOpenStrongs = onRetryOpenStrongs,
                    onClose = onClose,
                    onJumpToRef = onJumpToRef,
                    onOpenLearnModule = onOpenLearnModule
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailContent(
    word: WordData,
    verseRefDisplay: String,
    activeBookName: String,
    resolvedTflsjKey: String?,
    resolvedTflsjText: String?,
    autoTranslateStepBible: Boolean,
    translatedTbesgKey: String?,
    translatedTbesgGloss: String?,
    translatedTbesgEntry: String?,
    translatedTbesgFailed: Boolean,
    translatedTflsjKey: String?,
    translatedTflsjText: String?,
    translatedTflsjFailed: Boolean,
    onToggleAutoTranslate: () -> Unit,
    openStrongsStatus: OpenStrongsStatus,
    resolvedOpenStrongsKey: String?,
    resolvedOpenStrongsEntry: StrongDictionaryEntry?,
    translatedOpenStrongsText: String?,
    translatedOpenStrongsDoneKey: String?,
    onRetryOpenStrongs: () -> Unit,
    onClose: () -> Unit,
    onJumpToRef: (String) -> Unit,
    onOpenLearnModule: (Int) -> Unit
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

    // Accordion expansion states
    var expandGuide by remember(word.id) { mutableStateOf(false) }
    var expandMorph by remember(word.id) { mutableStateOf(true) }
    var expandLexicon by remember(word.id) { mutableStateOf(true) }
    var expandOccurrences by remember(word.id) { mutableStateOf(false) }
    var expandVariants by remember(word.id) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = word.greekForm,
                    fontFamily = GentiumPlusFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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

        // Built-in OpenScriptures Strong's Dictionary (EN -> ES translated automatically)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                text = if (autoTranslateStepBible) "Ver original (EN)" else "Traducir (ES)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                when {
                    openStrongsStatus.isDownloading -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Descargando diccionario Strong oficial (griego y hebreo)… Se traducirá y guardará sin conexión.",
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
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("retry_open_strongs_button")
                        ) {
                            Text("Descargar diccionario Strong")
                        }
                    }
                    word.strongsId.isBlank() || word.strongsId == "sin dato" -> {
                        Text(
                            text = "Esta forma no tiene código Strong asignado en el índice del corpus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    openStrongsStatus.isReady && resolvedOpenStrongsKey == word.id && resolvedOpenStrongsEntry != null -> {
                        val entry = resolvedOpenStrongsEntry
                        val rawEn = entry.toFormattedEnglishText()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (entry.lemma.isNotBlank()) {
                                Text(
                                    text = entry.lemma,
                                    fontFamily = GentiumPlusFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (entry.translit.isNotBlank()) {
                                Text(
                                    text = entry.translit,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entry.pronunciation.isNotBlank()) {
                                Text(
                                    text = "(${entry.pronunciation})",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val isTranslatingStrong = autoTranslateStepBible &&
                            translatedOpenStrongsDoneKey != word.id &&
                            rawEn.isNotBlank()
                        val hasStrongEs = !translatedOpenStrongsText.isNullOrBlank()
                        Text(
                            text = when {
                                isTranslatingStrong -> "Traduciendo al español…"
                                autoTranslateStepBible && hasStrongEs -> "Traducción automática al español"
                                autoTranslateStepBible -> "En inglés (sin conexión para traducir)"
                                else -> "Original en inglés (James Strong)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val displayStrongText = if (autoTranslateStepBible && hasStrongEs) {
                            translatedOpenStrongsText
                        } else {
                            rawEn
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
                            text = "Consultando diccionario Strong (${word.strongsId})…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1. ACCORDION: Beginner Step-by-Step Guide
        AccordionSection(
            title = "Guía pedagógica para principiantes",
            subtitle = guide.posCategory.label,
            expanded = expandGuide,
            onToggle = { expandGuide = !expandGuide }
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
                TextButton(
                    onClick = { onOpenLearnModule(guide.recommendedModule) },
                    modifier = Modifier.testTag("inspector_learn_module_button")
                ) {
                    Text("Estudiar este tema en Aprender (Módulo ${guide.recommendedModule})")
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_call_made),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // 3. ACCORDION: Morphology & Decomposition
        AccordionSection(
            title = "Morfología y descomposición",
            subtitle = word.morphCode,
            expanded = expandMorph,
            onToggle = { expandMorph = !expandMorph }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (word.corpusSource == "NT") "Código TAGNT" else "Código CCAT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = word.morphCode,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column {
                    Text(
                        text = "Análisis gramatical",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = word.morphAnalysisEs,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column {
                    Text(
                        text = "Descomposición (prefijo + raíz + análisis)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = word.decomposition,
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (word.isLoadedTerm && !word.loadedTermNote.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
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
        }

        // 4. ACCORDION: STEPBible Lexicons (TBESG & TFLSJ)
        AccordionSection(
            title = "Léxico STEPBible (TBESG y TFLSJ)",
            subtitle = displayTbesgGloss,
            expanded = expandLexicon,
            onToggle = { expandLexicon = !expandLexicon }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            isTranslating -> "Traduciendo al español…"
                            anyFailed -> "En inglés (sin conexión para traducir)"
                            autoTranslateStepBible -> "Traducción automática al español"
                            else -> "Texto original (inglés)"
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
                Text(
                    text = "Glosa base TBESG:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = displayTbesgEntry,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Entrada TFLSJ:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tflsjDisplayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 5. ACCORDION: Other Occurrences in Book
        AccordionSection(
            title = "Otros usos en $activeBookName",
            subtitle = "${word.otherLxxUses.totalInGenesis} apariciones",
            expanded = expandOccurrences,
            onToggle = { expandOccurrences = !expandOccurrences }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (word.otherLxxUses.sampleRefs.isNotEmpty()) {
                    word.otherLxxUses.sampleRefs.forEachIndexed { idx, occ ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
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

        // 6. ACCORDION: Manuscript Variants
        AccordionSection(
            title = if (word.corpusSource == "NT") "Variantes textuales (TAGNT)" else "Variantes de manuscritos (CCAT)",
            subtitle = if (!word.variants.isNullOrEmpty()) "${word.variants.size} variantes" else word.variantStatus,
            expanded = expandVariants,
            onToggle = { expandVariants = !expandVariants }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!word.variants.isNullOrEmpty()) {
                    word.variants.forEach { vBlock ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Base: ${vBlock.baseReading} (${vBlock.baseWitnesses})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            vBlock.readings.forEach { reading ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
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
}

@Composable
private fun AccordionSection(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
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
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))
                content()
            }
        }
    }
}
