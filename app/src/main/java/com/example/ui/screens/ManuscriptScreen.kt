package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VerseData
import com.example.data.WordData
import com.example.ui.ImageHotspot
import com.example.ui.components.FilterToggleChip
import com.example.ui.components.ScholarCard
import com.example.ui.theme.GentiumPlusFamily
import com.example.utils.CcatParser
import kotlin.math.roundToInt

private data class UncialToken(
    val text: String,
    val isNomenSacrum: Boolean
)

private fun toUncialToken(word: WordData, useNominaSacra: Boolean): UncialToken {
    if (useNominaSacra) {
        when (word.greekForm) {
            "θεὸς", "θεός" -> return UncialToken("ΘΣ", true)
            "θεοῦ" -> return UncialToken("ΘΥ", true)
            "πνεῦμα" -> return UncialToken("ΠΝΑ", true)
            "οὐρανὸν" -> return UncialToken("ΟΥΝΟΝ", true)
        }
    }
    val plain = CcatParser.stripGreekDiacritics(word.greekForm)
        .replace('ς', 'C')
        .replace('σ', 'C')
        .uppercase()
    return UncialToken(plain, false)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManuscriptScreen(
    verses: List<VerseData>,
    selectedWordId: String?,
    uploadedImageUri: Uri?,
    hotspots: List<ImageHotspot>,
    onPickImage: (Uri?) -> Unit,
    onAddHotspot: (WordData, String, Float, Float) -> Unit,
    onSelectWord: (WordData, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scriptioContinua by remember { mutableStateOf(true) }
    var nominaSacra by remember { mutableStateOf(true) }
    var linkingPair by remember { mutableStateOf<Pair<WordData, String>?>(null) }
    var showWordPicker by remember { mutableStateOf(false) }

    val allWords = remember(verses) {
        verses.flatMap { v -> v.words.map { w -> w to v.refDisplay } }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            linkingPair = null
            onPickImage(uri)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Manuscript Photo Slot (Zero-Permission Photo Picker)
        item(key = "facsimile_slot") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Vista fotografía / facsímil de manuscrito",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Espacio reservado hasta cargar una fotografía con licencia de uso verificada (p. ej. P. Amherst 3 / 912 o Codex Alexandrinus).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pick_manuscript_image_button")
                    ) {
                        Icon(painter = painterResource(R.drawable.ic_add_photo_alternate), contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Cargar imagen con licencia")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (uploadedImageUri == null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Espacio reservado para fotografía de manuscrito",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "No se ha incluido ninguna imagen externa sin licencia verificada. Cuando cargues una fotografía de papiro o códice, podrás tocar sobre la imagen para enlazar cada palabra manuscrita con su entrada en la interlineal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_link),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Enlazar palabra sobre la imagen:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box {
                                        OutlinedButton(
                                            onClick = { showWordPicker = true },
                                            modifier = Modifier.heightIn(min = 44.dp)
                                        ) {
                                            Text(
                                                text = linkingPair?.let { "${it.second} · ${it.first.greekForm}" }
                                                    ?: "Selecciona palabra para marcar…",
                                                fontFamily = GentiumPlusFamily
                                            )
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                        }
                                        DropdownMenu(
                                            expanded = showWordPicker,
                                            onDismissRequest = { showWordPicker = false }
                                        ) {
                                            allWords.forEach { (w, ref) ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            "$ref · ${w.greekForm} (${w.glossEs})",
                                                            fontFamily = GentiumPlusFamily
                                                        )
                                                    },
                                                    onClick = {
                                                        linkingPair = w to ref
                                                        showWordPicker = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            linkingPair = null
                                            onPickImage(null)
                                        },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Quitar imagen")
                                    }
                                }
                            }
                        }

                        if (linkingPair != null) {
                            Text(
                                text = "Toca el punto exacto de la fotografía donde aparece «${linkingPair!!.first.greekForm}» para fijar el enlace interactivo.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = 420.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .pointerInput(linkingPair) {
                                    detectTapGestures { offset ->
                                        val activePair = linkingPair ?: return@detectTapGestures
                                        if (size.width > 0 && size.height > 0) {
                                            val xFrac = offset.x / size.width.toFloat()
                                            val yFrac = offset.y / size.height.toFloat()
                                            onAddHotspot(activePair.first, activePair.second, xFrac, yFrac)
                                            linkingPair = null
                                        }
                                    }
                                }
                        ) {
                            val boxW = constraints.maxWidth.toFloat()
                            val boxH = constraints.maxHeight.toFloat()
                            AsyncImage(
                                model = uploadedImageUri,
                                contentDescription = "Facsímil de manuscrito cargado por el usuario",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            hotspots.forEach { hs ->
                                val match = allWords.find { it.first.id == hs.wordId }
                                val isSel = selectedWordId == hs.wordId
                                Surface(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (hs.xFraction * boxW).roundToInt() - 36,
                                                (hs.yFraction * boxH).roundToInt() - 20
                                            )
                                        }
                                        .clickable {
                                            if (match != null) onSelectWord(match.first, match.second)
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = hs.greekForm,
                                        fontFamily = GentiumPlusFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Interactive Diplomatic Uncial Transcription
        item(key = "diplomatic_uncial") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Esquema diplomático uncial interactivo (Gn 1:1–5)",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Representación tipográfica de lectura continua en mayúsculas lunares (C = sigma lunar) y convención de nomina sacra con supralínea. Toca cualquier palabra para abrir su análisis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterToggleChip(
                            label = "Scriptio continua",
                            selected = scriptioContinua,
                            onClick = { scriptioContinua = !scriptioContinua },
                            modifier = Modifier.testTag("toggle_scriptio_continua")
                        )
                        FilterToggleChip(
                            label = "Nomina sacra (ΘΣ, ΠΝΑ)",
                            selected = nominaSacra,
                            onClick = { nominaSacra = !nominaSacra },
                            modifier = Modifier.testTag("toggle_nomina_sacra")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (scriptioContinua) 2.dp else 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allWords.forEach { (word, verseRef) ->
                                val token = remember(word.id, nominaSacra) {
                                    toUncialToken(word, nominaSacra)
                                }
                                val isSelected = selectedWordId == word.id
                                val lineColor = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelectWord(word, verseRef) }
                                        .testTag("uncial_${word.id}"),
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = token.text,
                                        fontFamily = GentiumPlusFamily,
                                        fontSize = 18.sp,
                                        letterSpacing = 1.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp, vertical = 6.dp)
                                            .then(
                                                if (token.isNomenSacrum) {
                                                    Modifier.drawBehind {
                                                        drawLine(
                                                            color = lineColor,
                                                            start = Offset(0f, 2f),
                                                            end = Offset(size.width, 2f),
                                                            strokeWidth = 2.5f
                                                        )
                                                    }
                                                } else Modifier
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Verified Witness Summary
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WitnessCard(
                            title = "Papiro 912 (P. Amherst 3 · s. III–IV)",
                            description = "Testimonio más antiguo de Gn 1:1–5 en el verso del fragmento (conserva dos versiones: LXX = 912¹ y Áquila = 912²). En Gn 1:5, 912¹ omite 12 palabras por homoioteleuton."
                        )
                        WitnessCard(
                            title = "Grandes unciales (A, B, S · ss. IV–V)",
                            description = "Según 01Gen-Wevers-Intro: B (Vaticano, s. IV) inicia en Gn 46:28 (Gn 1–46 es suplemento del s. XV, Bˢ); S (Sinaítico, s. IV) solo conserva Gn 23:19–24:4; A (Alejandrino, s. V) tiene restauradas por mano posterior las 4 primeras líneas de p.1a."
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WitnessCard(title: String, description: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
