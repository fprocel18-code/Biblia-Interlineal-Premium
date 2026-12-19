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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.R
import com.example.data.GrammarRuleEntry
import com.example.data.OtTextEdition
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSerifHebrewFamily
import com.example.utils.GrammaticalGlossary

private val SheetControlShape = RoundedCornerShape(6.dp)
private val HEBREW_SCRIPT_REGEX = Regex("[\\u0590-\\u05FF]")

private fun containsHebrewScript(text: String): Boolean = HEBREW_SCRIPT_REGEX.containsMatchIn(text)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrammarLibrarySheet(
    rules: List<GrammarRuleEntry>,
    initialTab: Int,
    initialRuleId: String?,
    onJumpToPassage: (String, String, String, OtTextEdition?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var activeTab by remember(initialTab, initialRuleId) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var expandedRuleId by remember(initialRuleId) { mutableStateOf(initialRuleId) }

    var glossarySearchQuery by remember { mutableStateOf("") }
    var selectedGlossaryCategory by remember { mutableStateOf("Todos") }

    val categories = remember(rules) {
        listOf("Todos") + rules.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val ruleSearchIndex = remember(rules) {
        rules.map { r ->
            r to buildString {
                append(r.title.lowercase()).append(' ')
                append(r.simpleSummary.lowercase()).append(' ')
                append(r.plainExplanation.lowercase()).append(' ')
                append(r.detailedExplanation.lowercase()).append(' ')
                append(r.subCategory.lowercase())
                for (ex in r.concreteExamples) {
                    append(' ').append(ex.greek.lowercase())
                    append(' ').append(ex.literal.lowercase())
                    append(' ').append(ex.explanation.lowercase())
                }
            }
        }
    }

    val filteredRules = remember(ruleSearchIndex, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        ruleSearchIndex.mapNotNull { (r, hay) ->
            val matchesCat = selectedCategory == "Todos" || r.category == selectedCategory
            if (matchesCat && (q.isEmpty() || hay.contains(q))) r else null
        }
    }

    val allGlossaryTerms = remember { GrammaticalGlossary.TERMINOLOGY_ENTRIES }
    val glossarySearchIndex = remember(allGlossaryTerms) {
        allGlossaryTerms.map { term ->
            term to buildString {
                append(term.spanishTerm.lowercase()).append(' ')
                append(term.englishTerm.lowercase()).append(' ')
                append(term.category.lowercase()).append(' ')
                append(term.note.lowercase()).append(' ')
                append(term.plainExplanation.lowercase())
            }
        }
    }
    val glossaryCategories = remember(allGlossaryTerms) {
        listOf("Todos") + allGlossaryTerms.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val filteredGlossary = remember(glossarySearchIndex, selectedGlossaryCategory, glossarySearchQuery) {
        val q = glossarySearchQuery.trim().lowercase()
        glossarySearchIndex.mapNotNull { (term, hay) ->
            val matchesCat = selectedGlossaryCategory == "Todos" || term.category == selectedGlossaryCategory
            if (matchesCat && (q.isEmpty() || hay.contains(q))) term else null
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
                        text = "Gramática de Griego Koiné y Hebreo Bíblico",
                        fontFamily = GentiumPlusFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${rules.size} reglas gramaticales · ${allGlossaryTerms.size} términos · Técnico y con peras y manzanas",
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
                        0 to "Reglas gramaticales (${rules.size})",
                        1 to "Glosario completo (${allGlossaryTerms.size})"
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
                                        placeholder = "Buscar regla (ej. aoristo, genitivo absoluto, constructo, binyanim…)",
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
                                    Text(
                                        text = "Mostrando ${filteredRules.size} de ${rules.size} reglas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                            items(filteredRules, key = { it.id }, contentType = { "grammar_rule" }) { rule ->
                                val isExpanded = expandedRuleId == rule.id
                                ScholarCard(contentPadding = PaddingValues(12.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    expandedRuleId = if (isExpanded) null else rule.id
                                                }
                                                .testTag("grammar_rule_header_${rule.id}"),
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
                                                    if (rule.sourceProvenance.isNotBlank()) {
                                                        Text(
                                                            text = "· ${rule.sourceProvenance}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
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

                                            if (rule.plainExplanation.isNotBlank()) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(MaterialTheme.colorScheme.secondaryContainer, SheetControlShape)
                                                        .border(1.dp, MaterialTheme.colorScheme.secondary, SheetControlShape)
                                                        .padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "Explicación sencilla — con peras y manzanas",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                    Text(
                                                        text = rule.plainExplanation,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Explicación técnica y gramatical",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = rule.detailedExplanation,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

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
                                                    val exIsHebrew = containsHebrewScript(ex.greek)
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(MaterialTheme.colorScheme.surfaceVariant, SheetControlShape)
                                                            .padding(8.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        CompositionLocalProvider(
                                                            LocalLayoutDirection provides if (exIsHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
                                                        ) {
                                                            Text(
                                                                text = ex.greek,
                                                                fontFamily = if (exIsHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = if (exIsHebrew) 20.sp else 18.sp,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.fillMaxWidth()
                                                            )
                                                        }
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
                                                    val refIsHebrew = containsHebrewScript(ref.greekSnippet)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .background(MaterialTheme.colorScheme.primaryContainer, SheetControlShape)
                                                            .border(1.dp, MaterialTheme.colorScheme.primary, SheetControlShape)
                                                            .clickable {
                                                                val preferOt = when {
                                                                    ref.bookId.startsWith("lxx_") && refIsHebrew -> OtTextEdition.HEBREW
                                                                    ref.bookId.startsWith("lxx_") -> OtTextEdition.LXX
                                                                    else -> null
                                                                }
                                                                onDismiss()
                                                                onJumpToPassage(ref.bookId, ref.chapterKey, ref.verseKey, preferOt)
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = ref.label,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                            if (ref.greekSnippet.isNotBlank()) {
                                                                CompositionLocalProvider(
                                                                    LocalLayoutDirection provides if (refIsHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
                                                                ) {
                                                                    Text(
                                                                        text = ref.greekSnippet,
                                                                        fontFamily = if (refIsHebrew) NotoSerifHebrewFamily else GentiumPlusFamily,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = if (refIsHebrew) 18.sp else 16.sp,
                                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                        modifier = Modifier.fillMaxWidth()
                                                                    )
                                                                }
                                                            }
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

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "glossary_filters") {
                            ScholarCard(contentPadding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Glosario gramatical de Griego Koiné y Hebreo Bíblico",
                                        fontFamily = GentiumPlusFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Cada término incluye su equivalencia técnica, definición académica y una explicación cotidiana «con peras y manzanas».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FastSearchField(
                                        value = glossarySearchQuery,
                                        onValueChange = { glossarySearchQuery = it },
                                        placeholder = "Buscar término (ej. aoristo, constructo, binyan, Colwell, dativo…)",
                                        inputTestTag = "glossary_search_input"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        glossaryCategories.forEach { cat ->
                                            FilterToggleChip(
                                                label = cat,
                                                selected = selectedGlossaryCategory == cat,
                                                onClick = { selectedGlossaryCategory = cat }
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Mostrando ${filteredGlossary.size} de ${allGlossaryTerms.size} términos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (filteredGlossary.isEmpty()) {
                            item(key = "glossary_empty") {
                                ScholarCard {
                                    Text(
                                        text = "No se encontraron términos en el glosario para «$glossarySearchQuery».",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(filteredGlossary, key = { "${it.category}::${it.spanishTerm}" }, contentType = { "glossary_term" }) { term ->
                                ScholarCard(contentPadding = PaddingValues(12.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = term.spanishTerm,
                                                    fontFamily = GentiumPlusFamily,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Equivalencia técnica: ${term.englishTerm}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, SheetControlShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, SheetControlShape)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = term.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = term.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (term.plainExplanation.isNotBlank()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.secondaryContainer, SheetControlShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.secondary, SheetControlShape)
                                                    .padding(9.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Con peras y manzanas",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    text = term.plainExplanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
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
    }
}
