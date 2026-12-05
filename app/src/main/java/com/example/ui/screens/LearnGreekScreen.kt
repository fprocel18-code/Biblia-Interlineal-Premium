package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ScholarCard
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily

private data class LearnModuleInfo(
    val id: Int,
    val label: String,
    @DrawableRes val iconRes: Int
)

private val LEARN_MODULES = listOf(
    LearnModuleInfo(1, "1. Alfabeto y acentos", R.drawable.ic_menu_book),
    LearnModuleInfo(2, "2. Composición de palabras", R.drawable.ic_layers),
    LearnModuleInfo(3, "3. Casos y artículo", R.drawable.ic_explore),
    LearnModuleInfo(4, "4. Verbos y códigos", R.drawable.ic_timeline),
    LearnModuleInfo(5, "5. Estructura y sintaxis", R.drawable.ic_merge_type),
    LearnModuleInfo(6, "6. Práctica guiada", R.drawable.ic_check_circle)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnGreekScreen(
    activeModule: Int,
    onSelectModule: (Int) -> Unit,
    onJumpToPassage: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLetter by remember { mutableStateOf(LearnGreekData.ALPHABET.first()) }
    var selectedDissect by remember { mutableStateOf(LearnGreekData.DISSECTED_WORDS.first()) }
    var selectedCaseIdx by remember { mutableIntStateOf(0) }
    var selectedCodeIdx by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<String, Int>() }

    val jumpTarget: (String) -> Unit = { target ->
        val parts = target.split(":")
        if (parts.size == 3) {
            onJumpToPassage(parts[0], parts[1], parts[2])
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Module Selector
        item(key = "module_selector") {
            ScholarCard {
                Text(
                    text = "Ruta de aprendizaje desde cero · Sin conocimientos previos de griego",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LEARN_MODULES.forEach { mod ->
                        val active = activeModule == mod.id
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectModule(mod.id) }
                                .testTag("learn_module_${mod.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(mod.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = mod.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeModule) {
            1 -> {
                item(key = "mod1_alphabet") {
                    ScholarCard {
                        Text(
                            text = "Módulo 1 · Las 24 letras del alfabeto griego",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Toca cualquier letra para ver su nombre, pronunciación orientativa, transliteración y una palabra real de la Biblia griega.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LearnGreekData.ALPHABET.forEach { letter ->
                                val isSel = selectedLetter.name == letter.name
                                Surface(
                                    modifier = Modifier
                                        .width(82.dp)
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedLetter = letter }
                                        .testTag("alpha_${letter.beta}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${letter.upper} ${letter.lower}${letter.finalForm?.let { "/$it" } ?: ""}",
                                            fontFamily = GentiumPlusFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = letter.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${selectedLetter.name} · Transliteración: ${selectedLetter.translit} · Beta Code: ${selectedLetter.beta}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${selectedLetter.upper} ${selectedLetter.lower}${selectedLetter.finalForm?.let { " (final: $it)" } ?: ""}",
                                    fontFamily = GentiumPlusFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Sonido: ${selectedLetter.sound}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Ejemplo bíblico",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = selectedLetter.exampleGreek,
                                                fontFamily = GentiumPlusFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = selectedLetter.exampleGloss,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        TextButton(onClick = { jumpTarget(selectedLetter.exampleRef) }) {
                                            Text("Ver en interlineal")
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Icon(painter = painterResource(R.drawable.ic_call_made), contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "mod1_diacritics") {
                    ScholarCard {
                        Text(
                            text = "Signos politónicos: espíritus, acentos, iota suscrita y diéresis",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                LearnGreekData.DIACRITIC_EXAMPLES.forEachIndexed { idx, ex ->
                                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = ex.word,
                                                fontFamily = GentiumPlusFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = ex.translit,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontStyle = FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        ex.marks.forEach { m ->
                                            Text(
                                                text = "• $m",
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

            2 -> {
                item(key = "mod2_dissect") {
                    ScholarCard {
                        Text(
                            text = "Módulo 2 · Cómo se construye una palabra griega",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "En griego una sola palabra combina varias piezas con significado propio: prefijo + aumento + raíz + sufijo de tiempo o modo + terminación personal o de caso. Selecciona una palabra real para desmontarla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LearnGreekData.DISSECTED_WORDS.forEach { dw ->
                                val active = selectedDissect.word == dw.word
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDissect = dw },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Text(
                                        text = dw.word,
                                        fontFamily = GentiumPlusFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                            text = selectedDissect.word,
                                            fontFamily = GentiumPlusFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 26.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "«${selectedDissect.gloss}» · ${selectedDissect.refLabel}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = { jumpTarget(selectedDissect.target) }) {
                                        Text("Abrir en ${selectedDissect.refLabel}")
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Icon(painter = painterResource(R.drawable.ic_call_made), contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }

                                Text(
                                    text = selectedDissect.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                selectedDissect.pieces.forEachIndexed { idx, pc ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. ${pc.role}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = pc.part,
                                                fontFamily = GentiumPlusFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = pc.detail,
                                                style = MaterialTheme.typography.bodySmall,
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

            3 -> {
                item(key = "mod3_cases") {
                    ScholarCard {
                        Text(
                            text = "Módulo 3 · Los 5 casos y la brújula del artículo (ὁ, ἡ, τό)",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "En español el orden de palabras decide quién hace la acción. En griego eso lo decide el caso en la terminación de la palabra y su artículo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LearnGreekData.CASES_DATA.forEachIndexed { idx, c ->
                                val active = selectedCaseIdx == idx
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedCaseIdx = idx },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Text(
                                        text = "${c.name} (${c.code})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        val chosenCase = LearnGreekData.CASES_DATA[selectedCaseIdx]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Caso ${chosenCase.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = chosenCase.functionEs,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = chosenCase.articleExample,
                                    fontFamily = GentiumPlusFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = chosenCase.corpusExample,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "mod3_article_table") {
                    ScholarCard {
                        Text(
                            text = "Tabla completa del artículo determinado (memorízala como brújula)",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Casi todos los sustantivos de 1.ª y 2.ª declinación imitan exactamente estas mismas terminaciones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            ArticleTableRow("Caso", "Masc. Sg./Pl.", "Fem. Sg./Pl.", "Neutro Sg./Pl.", isHeader = true)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            ArticleTableRow("Nominativo", "ὁ / οἱ", "ἡ / αἱ", "τό / τά")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ArticleTableRow("Genitivo", "τοῦ / τῶν", "τῆς / τῶν", "τοῦ / τῶν")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ArticleTableRow("Dativo", "τῷ / τοῖς", "τῇ / ταῖς", "τῷ / τοῖς")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ArticleTableRow("Acusativo", "τόν / τούς", "τήν / τάς", "τό / τά")
                        }
                    }
                }
            }

            4 -> {
                item(key = "mod4_verbs") {
                    ScholarCard {
                        Text(
                            text = "Módulo 4 · El verbo griego: aspecto, voz y modo",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            VerbConceptBox(
                                title = "1. Aspecto (cómo ocurre)",
                                bullets = listOf(
                                    "Imperfectivo (Presente / Imperfecto): proceso en curso o repetido (ἦν, ἐπεφέρετο).",
                                    "Aoristo: acción vista de manera global/completa, sin enfocar su duración (ἐποίησεν, εἶπεν).",
                                    "Estativo (Perfecto): acción pasada cuyo efecto permanece vigente."
                                )
                            )
                            VerbConceptBox(
                                title = "2. Voz (relación con el sujeto)",
                                bullets = listOf(
                                    "Activa: el sujeto realiza la acción (ἐκάλεσεν).",
                                    "Media: el sujeto participa en el resultado o actúa sobre sí (ἐποιησάμην).",
                                    "Pasiva: el sujeto recibe la acción. En presente e imperfecto las formas media y pasiva son idénticas (-ετο)."
                                )
                            )
                            VerbConceptBox(
                                title = "3. Modos y formas no finitas",
                                bullets = listOf(
                                    "Indicativo: afirmación real (único modo con aumento de tiempo pasado).",
                                    "Imperativo: mandato/exhortación (γενηθήτω).",
                                    "Subjuntivo / Optativo: posibilidad, propósito o deseo.",
                                    "Infinitivo y Participio: verbo usado como sustantivo o adjetivo."
                                )
                            )
                        }
                    }
                }

                item(key = "mod4_codes") {
                    ScholarCard {
                        Text(
                            text = "Cómo leer cualquier código morfológico (CCAT y TAGNT)",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LearnGreekData.CODE_BREAKDOWNS.forEachIndexed { idx, cb ->
                                val active = selectedCodeIdx == idx
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedCodeIdx = idx },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Text(
                                        text = cb.code,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        val cb = LearnGreekData.CODE_BREAKDOWNS[selectedCodeIdx]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cb.word,
                                        fontFamily = GentiumPlusFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Sistema: ${cb.system}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    cb.parts.forEach { pt ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = pt.tok,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = pt.desc,
                                                    style = MaterialTheme.typography.bodySmall,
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
            }

            5 -> {
                item(key = "mod5_syntax") {
                    ScholarCard {
                        Text(
                            text = "Módulo 5 · Estructura de la oración y rasgos de la LXX y el NT",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SyntaxRuleCard(
                                title = "1. Orden verbal inicial (V-S-O) y parataxis con καί",
                                refLabel = "Ver Gn 1:1",
                                body = "En griego clásico el orden es flexible para dar énfasis. En la Septuaginta abunda el orden Verbo – Sujeto – Objeto (ἐποίησεν ὁ θεὸς τὸν οὐρανόν) y el encadenamiento de cláusulas con καί («y»), reproduciendo la sintaxis narrativa hebrea.",
                                onJump = { jumpTarget("lxx_gen:1:1") }
                            )
                            SyntaxRuleCard(
                                title = "2. Partículas pospositivas (δέ, γάρ, μέν)",
                                refLabel = "Ver Gn 1:2",
                                body = "Aunque en español traducimos «pero» o «en efecto» al inicio de la oración, el griego coloca δέ o γάρ en segunda posición, a menudo separando el artículo del sustantivo (ἡ δὲ γῆ).",
                                onJump = { jumpTarget("lxx_gen:1:2") }
                            )
                            SyntaxRuleCard(
                                title = "3. Cláusulas nominales sin verbo y prolepsis",
                                refLabel = "Ver Gn 1:4",
                                body = "Tanto en la LXX como en el NT se omite a menudo el verbo copulativo «ser/estar» (καὶ σκότος ἐπάνω τῆς ἀβύσσου; ὅτι καλόν). También aparece la prolepsis: anticipar el sujeto de la subordinada como objeto del verbo principal (εἶδεν ὁ θεὸς τὸ φῶς ὅτι καλόν).",
                                onJump = { jumpTarget("lxx_gen:1:4") }
                            )
                            SyntaxRuleCard(
                                title = "4. Infinitivo articular y genitivo absoluto",
                                refLabel = "Ver Gn 2:4",
                                body = "Colocar el artículo neutro τό / τοῦ / τῷ delante de un infinitivo lo convierte en una frase temporal o final (p. ej. ἐν τῷ + infinitivo = «cuando / al + infinitivo», calco del hebreo בְּ + infinitivo constructo). El genitivo absoluto (sustantivo + participio ambos en genitivo) expresa una circunstancia de fondo independiente del sujeto principal.",
                                onJump = { jumpTarget("lxx_gen:2:4") }
                            )
                        }
                    }
                }
            }

            6 -> {
                item(key = "mod6_quiz") {
                    val correctCount = LearnGreekData.PRACTICE_QUESTIONS.count { answers[it.id] == it.correctIdx }
                    ScholarCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Módulo 6 · Laboratorio práctico desde cero",
                                    fontFamily = GentiumPlusFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Puntuación: $correctCount / ${LearnGreekData.PRACTICE_QUESTIONS.size} (${answers.size} respondidas)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { answers.clear() },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("reset_quiz_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Reiniciar")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            LearnGreekData.PRACTICE_QUESTIONS.forEachIndexed { qIdx, q ->
                                val picked = answers[q.id]
                                val isAnswered = picked != null
                                val isRight = picked == q.correctIdx

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${qIdx + 1}. ${q.prompt}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (q.greekPrompt != null) {
                                            Text(
                                                text = q.greekPrompt,
                                                fontFamily = GentiumPlusFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        q.options.forEachIndexed { oIdx, opt ->
                                            val chosen = picked == oIdx
                                            val correctOpt = oIdx == q.correctIdx
                                            val bg = when {
                                                isAnswered && correctOpt -> MaterialTheme.colorScheme.secondaryContainer
                                                isAnswered && chosen -> MaterialTheme.colorScheme.errorContainer
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                            val border = when {
                                                isAnswered && correctOpt -> MaterialTheme.colorScheme.secondary
                                                isAnswered && chosen -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.outline
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { answers[q.id] = oIdx }
                                                    .testTag("quiz_${q.id}_$oIdx"),
                                                shape = RoundedCornerShape(10.dp),
                                                color = bg,
                                                border = BorderStroke(1.dp, border)
                                            ) {
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                                )
                                            }
                                        }
                                        if (isAnswered) {
                                            Text(
                                                text = "${if (isRight) "Correcto:" else "Revisa:"} ${q.explanation}",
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
    }
}

@Composable
private fun ArticleTableRow(
    c1: String,
    c2: String,
    c3: String,
    c4: String,
    isHeader: Boolean = false
) {
    Row(
        modifier = Modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = c1,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHeader) FontWeight.Medium else FontWeight.SemiBold,
            color = if (isHeader) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(92.dp)
        )
        listOf(c2, c3, c4).forEach { cell ->
            Text(
                text = cell,
                fontFamily = if (isHeader) null else GentiumPlusFamily,
                fontSize = if (isHeader) 12.sp else 16.sp,
                fontWeight = if (isHeader) FontWeight.Medium else FontWeight.Normal,
                color = if (isHeader) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start,
                modifier = Modifier.width(105.dp)
            )
        }
    }
}

@Composable
private fun VerbConceptBox(title: String, bullets: List<String>) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            bullets.forEach { b ->
                Text(
                    text = "• $b",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SyntaxRuleCard(
    title: String,
    refLabel: String,
    body: String,
    onJump: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onJump) {
                    Text(refLabel)
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(painter = painterResource(R.drawable.ic_call_made), contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
