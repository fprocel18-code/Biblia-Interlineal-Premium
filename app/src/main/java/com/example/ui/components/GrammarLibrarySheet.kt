package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CourseModule
import com.example.data.GrammarRuleEntry
import com.example.data.GrammarTranslationRecord
import com.example.data.GrammarTranslationRevision
import com.example.data.ReviewStatus
import com.example.data.TranslationQaReport
import com.example.data.TranslationStatus
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.utils.GrammaticalGlossary

private val SheetControlShape = RoundedCornerShape(6.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrammarLibrarySheet(
    rules: List<GrammarRuleEntry>,
    courseModules: List<CourseModule>,
    initialTab: Int,
    initialRuleId: String?,
    initialModuleNumber: Int,
    qaReport: TranslationQaReport?,
    translationRecords: List<GrammarTranslationRecord>,
    onGetRevisions: (String, String) -> List<GrammarTranslationRevision>,
    onSaveManualCorrection: (sourceId: String, entryId: String, sourceVersion: String, originalText: String, correctedText: String) -> Unit,
    onRestoreRevision: (Long) -> Unit,
    onRefreshQa: () -> Unit,
    onJumpToPassage: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var activeTab by remember(initialTab, initialRuleId, initialModuleNumber) { mutableIntStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var expandedRuleId by remember(initialRuleId) { mutableStateOf(initialRuleId) }
    var selectedModuleNum by remember(initialModuleNumber) { mutableIntStateOf(initialModuleNumber) }
    val exerciseAnswers = remember { mutableStateMapOf<String, Int>() }

    var editingRecord by remember { mutableStateOf<GrammarTranslationRecord?>(null) }
    var historyTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val categories = remember(rules) {
        listOf("Todos") + rules.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val filteredRules = remember(rules, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        rules.filter { r ->
            val matchesCat = selectedCategory == "Todos" || r.category == selectedCategory
            val matchesQ = q.isEmpty() ||
                r.title.lowercase().contains(q) ||
                r.simpleSummary.lowercase().contains(q) ||
                r.detailedExplanation.lowercase().contains(q) ||
                r.concreteExamples.any { it.greek.lowercase().contains(q) || it.literal.lowercase().contains(q) }
            matchesCat && matchesQ
        }
    }

    val rulesListState = rememberLazyListState()

    LaunchedEffect(initialRuleId, filteredRules.size, activeTab) {
        if (activeTab == 0 && !initialRuleId.isNullOrBlank()) {
            expandedRuleId = initialRuleId
            val idx = filteredRules.indexOfFirst { it.id == initialRuleId }
            if (idx >= 0) {
                rulesListState.scrollToItem(idx + 1)
            }
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == 2) {
            onRefreshQa()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gramática de Griego Koiné",
                        fontFamily = GentiumPlusFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Integrada al lector · ${rules.size} temas y ${courseModules.size} módulos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_grammar_sheet_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar biblioteca gramatical")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                SegmentedTabs(
                    items = listOf(
                        0 to "Biblioteca (${rules.size})",
                        1 to "Curso (${courseModules.size} mód.)",
                        2 to "Glosario y QA"
                    ),
                    selected = activeTab,
                    onSelect = { activeTab = it },
                    tagPrefix = "grammar_tab",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        state = rulesListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "library_filters") {
                            ScholarCard(contentPadding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FastSearchField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = "Buscar regla (ej. anartro, aoristo, genitivo, ὁ)…",
                                        inputTestTag = "grammar_search_input"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        categories.forEach { cat ->
                                            FilterToggleChip(
                                                label = cat,
                                                selected = selectedCategory == cat,
                                                onClick = { selectedCategory = cat }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredRules.isEmpty()) {
                            item(key = "library_empty") {
                                ScholarCard {
                                    Text(
                                        text = "No se encontraron reglas para «$searchQuery».",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(filteredRules, key = { it.id }) { rule ->
                                val isExpanded = expandedRuleId == rule.id
                                ScholarCard(contentPadding = PaddingValues(12.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    expandedRuleId = if (isExpanded) null else rule.id
                                                },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "${rule.category} · ${rule.subCategory}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = "· ${rule.sourceProvenance}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = rule.title,
                                                    fontFamily = GentiumPlusFamily,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = rule.simpleSummary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = if (isExpanded) "Contraer regla" else "Expandir regla",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        if (isExpanded) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Text(
                                                text = rule.detailedExplanation,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )

                                            if (rule.rigorNote.isNotBlank()) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(MaterialTheme.colorScheme.tertiaryContainer, SheetControlShape)
                                                        .border(1.dp, MaterialTheme.colorScheme.tertiary, SheetControlShape)
                                                        .padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "Rigor filológico (evita confusiones frecuentes)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                    Text(
                                                        text = rule.rigorNote,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                }
                                            }

                                            if (rule.concreteExamples.isNotEmpty()) {
                                                Text(
                                                    text = "Ejemplos concretos",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                rule.concreteExamples.forEach { ex ->
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(MaterialTheme.colorScheme.surfaceVariant, SheetControlShape)
                                                            .padding(8.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = ex.greek,
                                                            fontFamily = GentiumPlusFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 18.sp,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = "Traducción orientativa: ${ex.literal}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = ex.explanation,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            if (rule.bibleRefs.isNotEmpty()) {
                                                Text(
                                                    text = "Ver ejemplos reales en la Biblia:",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                rule.bibleRefs.forEach { ref ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .background(MaterialTheme.colorScheme.primaryContainer, SheetControlShape)
                                                            .border(1.dp, MaterialTheme.colorScheme.primary, SheetControlShape)
                                                            .clickable {
                                                                onDismiss()
                                                                onJumpToPassage(ref.bookId, ref.chapterKey, ref.verseKey)
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "${ref.label} · ${ref.greekSnippet}",
                                                                fontFamily = GentiumPlusFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                            if (ref.whyItFits.isNotBlank()) {
                                                                Text(
                                                                    text = ref.whyItFits,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                                )
                                                            }
                                                        }
                                                        Icon(
                                                            painter = painterResource(R.drawable.ic_call_made),
                                                            contentDescription = "Abrir ${ref.label}",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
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

                1 -> {
                    val activeModule = courseModules.find { it.moduleNumber == selectedModuleNum }
                        ?: courseModules.firstOrNull()
                    val moduleExercises = activeModule?.lessons?.mapNotNull { it.exercise } ?: emptyList()
                    val score = moduleExercises.count { exerciseAnswers[it.id] == it.correctIndex }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "course_module_selector") {
                            ScholarCard(contentPadding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Curso progresivo de Griego Koiné (6 módulos)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        courseModules.forEach { mod ->
                                            val sel = mod.moduleNumber == (activeModule?.moduleNumber ?: 1)
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 42.dp)
                                                    .background(
                                                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                        SheetControlShape
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        SheetControlShape
                                                    )
                                                    .clickable { selectedModuleNum = mod.moduleNumber }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    .testTag("course_module_pill_${mod.moduleNumber}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "M${mod.moduleNumber}. ${mod.title.substringBefore(',')}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (activeModule != null) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "${activeModule.level} · ${activeModule.title}",
                                            fontFamily = GentiumPlusFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = activeModule.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (moduleExercises.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Práctica del módulo: $score / ${moduleExercises.size} aciertos",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                TextButton(
                                                    onClick = {
                                                        moduleExercises.forEach { exerciseAnswers.remove(it.id) }
                                                    },
                                                    modifier = Modifier.heightIn(min = 36.dp)
                                                ) {
                                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Reiniciar")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (activeModule != null) {
                            items(activeModule.lessons, key = { it.id }) { lesson ->
                                ScholarCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = lesson.title,
                                            fontFamily = GentiumPlusFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Objetivo: ${lesson.objective}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = lesson.clearExplanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.primaryContainer, SheetControlShape)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "Regla clave:",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = lesson.grammarRule,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }

                                        if (lesson.tableRows.isNotEmpty()) {
                                            if (lesson.tableTitle.isNotBlank()) {
                                                Text(
                                                    text = lesson.tableTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, SheetControlShape)
                                            ) {
                                                if (lesson.tableHeaders.isNotEmpty()) {
                                                    CourseTableRowView(
                                                        c1 = lesson.tableHeaders.getOrElse(0) { "" },
                                                        c2 = lesson.tableHeaders.getOrElse(1) { "" },
                                                        c3 = lesson.tableHeaders.getOrElse(2) { "" },
                                                        c4 = lesson.tableHeaders.getOrElse(3) { "" },
                                                        isHeader = true
                                                    )
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                                }
                                                lesson.tableRows.forEachIndexed { idx, row ->
                                                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                    CourseTableRowView(
                                                        c1 = row.col1,
                                                        c2 = row.col2,
                                                        c3 = row.col3,
                                                        c4 = row.col4,
                                                        isHeader = false
                                                    )
                                                }
                                            }
                                        }

                                        lesson.bibleRef?.let { ref ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, SheetControlShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, SheetControlShape)
                                                    .clickable {
                                                        onDismiss()
                                                        onJumpToPassage(ref.bookId, ref.chapterKey, ref.verseKey)
                                                    }
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${ref.label} · ${ref.greekSnippet}",
                                                        fontFamily = GentiumPlusFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    if (lesson.wordAnalysisNote.isNotBlank()) {
                                                        Text(
                                                            text = lesson.wordAnalysisNote,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_call_made),
                                                    contentDescription = "Abrir en interlineal",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        if (lesson.relatedRuleId.isNotBlank()) {
                                            TextButton(
                                                onClick = {
                                                    expandedRuleId = lesson.relatedRuleId
                                                    selectedCategory = "Todos"
                                                    searchQuery = ""
                                                    activeTab = 0
                                                },
                                                modifier = Modifier.heightIn(min = 40.dp)
                                            ) {
                                                Text("Consultar ficha completa de esta regla →")
                                            }
                                        }

                                        lesson.exercise?.let { ex ->
                                            val chosenIdx = exerciseAnswers[ex.id]
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "Ejercicio práctico",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = ex.prompt,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (ex.greekPrompt.isNotBlank()) {
                                                    Text(
                                                        text = ex.greekPrompt,
                                                        fontFamily = GentiumPlusFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 20.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                ex.options.forEachIndexed { oIdx, opt ->
                                                    val isPicked = chosenIdx == oIdx
                                                    val isCorrect = oIdx == ex.correctIndex
                                                    val bg = when {
                                                        chosenIdx == null -> MaterialTheme.colorScheme.surfaceVariant
                                                        isCorrect -> MaterialTheme.colorScheme.secondaryContainer
                                                        isPicked -> MaterialTheme.colorScheme.errorContainer
                                                        else -> MaterialTheme.colorScheme.surface
                                                    }
                                                    val border = when {
                                                        chosenIdx == null -> MaterialTheme.colorScheme.outline
                                                        isCorrect -> MaterialTheme.colorScheme.secondary
                                                        isPicked -> MaterialTheme.colorScheme.error
                                                        else -> MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .background(bg, SheetControlShape)
                                                            .border(1.dp, border, SheetControlShape)
                                                            .clickable { exerciseAnswers[ex.id] = oIdx }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = opt,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (chosenIdx != null && isCorrect) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Respuesta correcta",
                                                                tint = MaterialTheme.colorScheme.secondary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (chosenIdx != null) {
                                                    val ok = chosenIdx == ex.correctIndex
                                                    Text(
                                                        text = if (ok) ex.reasonedFeedback else "No exactamente. ${ex.reasonedFeedback}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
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

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "qa_summary_card") {
                            ScholarCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Memoria de traducciones y QA",
                                            fontFamily = GentiumPlusFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedButton(
                                            onClick = onRefreshQa,
                                            shape = SheetControlShape,
                                            modifier = Modifier
                                                .heightIn(min = 40.dp)
                                                .testTag("run_translation_qa_button")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Ejecutar QA")
                                        }
                                    }
                                    if (qaReport != null) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            QaBadge("Total: ${qaReport.totalRecords}")
                                            QaBadge("Automáticas: ${qaReport.autoTranslatedCount}")
                                            QaBadge("Revisadas: ${qaReport.reviewedCount}")
                                            QaBadge("Desactualizadas: ${qaReport.staleCount}")
                                            QaBadge("Duplicados: ${qaReport.duplicateEntryCount}")
                                        }
                                    } else {
                                        Text(
                                            text = "Sin registros traducidos aún; al abrir palabras o códigos TEGMC se guardarán con hash y versión para auditoría.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (translationRecords.isNotEmpty()) {
                            item(key = "records_header") {
                                Text(
                                    text = "Registros guardados (editables con historial de revisiones)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(translationRecords.take(40), key = { "${it.sourceId}::${it.entryId}" }) { rec ->
                                ScholarCard(contentPadding = PaddingValues(10.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${rec.sourceId} · ${rec.entryId} (v${rec.sourceVersion})",
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = when {
                                                    rec.reviewStatus == ReviewStatus.APPROVED -> "Revisada manualmente"
                                                    rec.translationStatus == TranslationStatus.STALE -> "Requiere revisión"
                                                    else -> rec.translationStatus.labelEs
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Original (EN): ${rec.originalText.take(140)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Español: ${rec.translatedText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = { editingRecord = rec },
                                                modifier = Modifier.heightIn(min = 38.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Corregir")
                                            }
                                            TextButton(
                                                onClick = { historyTarget = rec.sourceId to rec.entryId },
                                                modifier = Modifier.heightIn(min = 38.dp)
                                            ) {
                                                Text("Historial / Restaurar")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "glossary_header") {
                            ScholarCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Glosario terminológico oficial (EN → ES)",
                                        fontFamily = GentiumPlusFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Protege términos griegos, códigos Strong/TAGNT y unifica la traducción automática sin alterar los textos originales.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    GrammaticalGlossary.TERMINOLOGY_ENTRIES.forEachIndexed { idx, term ->
                                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Column(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${term.englishTerm} → ${term.spanishTerm}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = term.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = term.note,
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
        }

        editingRecord?.let { rec ->
            var draftText by remember(rec) { mutableStateOf(rec.translatedText) }
            AlertDialog(
                onDismissRequest = { editingRecord = null },
                title = { Text("Corregir traducción (${rec.sourceId})") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Original (EN): ${rec.originalText.take(240)}",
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
                                onSaveManualCorrection(
                                    rec.sourceId,
                                    rec.entryId,
                                    rec.sourceVersion,
                                    rec.originalText,
                                    draftText
                                )
                                editingRecord = null
                            }
                        }
                    ) {
                        Text("Guardar revisión")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingRecord = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        historyTarget?.let { (src, entry) ->
            val revisions = remember(src, entry, translationRecords) { onGetRevisions(src, entry) }
            AlertDialog(
                onDismissRequest = { historyTarget = null },
                title = { Text("Historial · $src ($entry)") },
                text = {
                    if (revisions.isEmpty()) {
                        Text("Aún no hay revisiones anteriores guardadas para esta entrada.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            revisions.take(6).forEach { rev ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant, SheetControlShape)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${rev.previousProvider} · ${rev.note}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = rev.previousTranslatedText.take(180),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(
                                        onClick = {
                                            onRestoreRevision(rev.revisionId)
                                            historyTarget = null
                                        }
                                    ) {
                                        Text("Restaurar esta versión")
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { historyTarget = null }) {
                        Text("Cerrar")
                    }
                }
            )
        }
    }
}

@Composable
private fun CourseTableRowView(
    c1: String,
    c2: String,
    c3: String,
    c4: String,
    isHeader: Boolean
) {
    val bg = if (isHeader) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val style = if (isHeader) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
    val weight = if (isHeader) FontWeight.Bold else FontWeight.Normal

    Row(
        modifier = Modifier
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = c1, fontFamily = GentiumPlusFamily, style = style, fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
        Text(text = c2, style = style, fontWeight = weight, modifier = Modifier.width(110.dp))
        Text(text = c3, style = style, fontWeight = weight, modifier = Modifier.width(130.dp))
        Text(text = c4, fontFamily = GentiumPlusFamily, style = style, fontWeight = weight, modifier = Modifier.width(150.dp))
    }
}

@Composable
private fun QaBadge(text: String) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, SheetControlShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, SheetControlShape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
