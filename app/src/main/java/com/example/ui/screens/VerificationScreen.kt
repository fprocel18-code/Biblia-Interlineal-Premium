package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BatchData
import com.example.data.BookCorpus
import com.example.data.OpenStrongsStatus
import com.example.ui.SampleMeta
import com.example.ui.components.ScholarCard
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.utils.ParsedMlxxVersePreview
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerificationScreen(
    batch: BatchData?,
    samples: List<SampleMeta>,
    sampleSourceName: String,
    activeBook: BookCorpus?,
    uploadedMlxxName: String,
    uploadedMlxxPreview: List<ParsedMlxxVersePreview>?,
    openStrongsStatus: OpenStrongsStatus,
    onRetryOpenStrongs: () -> Unit,
    onLoadBatch1Json: suspend () -> String,
    onResample20: () -> Unit,
    onJumpToBookVerse: (String, String, String) -> Unit,
    onLoadMlxx: (String, String) -> Unit,
    onOpenTranslationQa: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val nf = remember { NumberFormat.getIntegerInstance(Locale("es", "ES")) }

    var copiedJson by remember { mutableStateOf(false) }
    var showRawJson by remember { mutableStateOf(false) }
    var rawJsonPreview by remember { mutableStateOf<String?>(null) }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedJson) {
        if (copiedJson) {
            delay(2000)
            copiedJson = false
        }
    }

    LaunchedEffect(showRawJson) {
        if (showRawJson && rawJsonPreview == null) {
            rawJsonPreview = runCatching {
                onLoadBatch1Json().take(18000)
            }.getOrNull()
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    val openMlxxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        } ?: ""
                        val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "archivo.mlxx"
                        fileName to text
                    }.getOrNull()
                }
                if (loaded != null) {
                    onLoadMlxx(loaded.first, loaded.second)
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0a. Data provenance & Translation QA card
        item(key = "provenance_qa_card") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Procedencia, licencias y calidad de traducciones (CC BY 4.0)",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Todas las fuentes lingüísticas mantienen su atribución original y se separan explícitamente de las traducciones automáticas y de la inferencia contextual:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "• AT Septuaginta (39 libros): CCAT / CATSS lxxmorph (Universidad de Pensilvania).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• NT Griego y Léxicos (27 libros): STEPBible TAGNT, TBESG, TFLSJ y TEGMC (CC BY 4.0).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Sintaxis NT anotada: MACULA Greek SBLGNT (Clear-Bible, CC BY 4.0).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Diccionario Strong: OpenScriptures Strong's Dictionary (Dominio público).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenTranslationQa,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_translation_qa_button")
                    ) {
                        Text("Abrir Glosario, Memoria de Traducción y QA")
                    }
                }
            }
        }

        // 0. Built-in OpenScriptures Strong's Dictionary (EN -> ES)
        item(key = "open_strongs_card") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Diccionario Strong integrado (EN → ES)",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Léxico Strong oficial de dominio público (OpenScriptures) guardado en SQLite local y traducido automáticamente al español en cada palabra y en Buscar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    when {
                        openStrongsStatus.isDownloading -> {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Descargando e indexando entradas griegas y hebreas…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        openStrongsStatus.isReady -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "${nf.format(openStrongsStatus.greekCount)} entradas griegas · ${nf.format(openStrongsStatus.hebrewCount)} entradas hebreas · Listo sin conexión",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                            if (openStrongsStatus.hebrewCount < 1000) {
                                OutlinedButton(
                                    onClick = onRetryOpenStrongs,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("retry_open_strongs_hebrew_button")
                                ) {
                                    Text("Completar entradas hebreas Strong")
                                }
                            }
                        }
                        else -> {
                            if (!openStrongsStatus.error.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = openStrongsStatus.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = onRetryOpenStrongs,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("retry_open_strongs_datos_button")
                            ) {
                                Text("Descargar / Reintentar Strong")
                            }
                        }
                    }
                }
            }
        }

        // 1. Structured JSON for Batch 1
        item(key = "batch1_json") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Datos estructurados (JSON) · Tanda 1: Génesis 1:1–5",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (batch != null) {
                        Text(
                            text = "${batch.status} · ${batch.totalWords} palabras analizadas desde fuentes verificadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val jsonText = onLoadBatch1Json()
                                    clipboardManager.setText(AnnotatedString(jsonText))
                                    copiedJson = true
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("copy_json_button")
                        ) {
                            if (copiedJson) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_content_copy),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (copiedJson) "Copiado" else "Copiar JSON")
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    pendingExportContent = onLoadBatch1Json()
                                    createDocLauncher.launch("genesis_1_1_5.json")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("download_json_button")
                        ) {
                            Icon(painter = painterResource(R.drawable.ic_download), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Exportar JSON")
                        }
                    }

                    if (batch != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            batch.sources.forEach { src ->
                                Text(
                                    text = "• $src",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = { showRawJson = !showRawJson },
                        modifier = Modifier.testTag("toggle_raw_json_button")
                    ) {
                        Text(if (showRawJson) "Ocultar vista previa JSON" else "Mostrar vista previa JSON completa")
                    }

                    if (showRawJson) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                val preview = rawJsonPreview
                                Text(
                                    text = if (preview == null) {
                                        "Cargando vista previa JSON…"
                                    } else {
                                        preview + if (preview.length >= 18000) "\n… (vista previa truncada; usa Copiar o Exportar para el JSON completo)" else ""
                                    },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Discrepancies with CCAT
        if (batch != null && batch.ccatDiscrepancies.isNotEmpty()) {
            item(key = "ccat_discrepancies") {
                ScholarCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Discrepancias entre análisis filológico y CCAT (Tanda 1)",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Diferencias documentadas al contrastar 01.Gen.1.mlxx con la sintaxis griega, TBESG y TFLSJ. El texto griego original no se ha alterado; los casos dudosos llevan marca [?].",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                batch.ccatDiscrepancies.forEachIndexed { idx, d ->
                                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = d.ref,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text("·", color = MaterialTheme.colorScheme.outline)
                                                Text(
                                                    text = d.form,
                                                    fontFamily = GentiumPlusFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 17.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = "CCAT: ${d.ccatCode}",
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Análisis: ${d.philologicalAnalysis}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = d.explanation,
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

        // 3. Random 20-verse sample
        item(key = "random_20_sample") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Muestra aleatoria de 20 versículos para revisión humana",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Fuente actual de muestra: $sampleSourceName. Pulsa «Nueva muestra» para sortear 20 versículos del libro abierto en el lector (${activeBook?.nameEs ?: "Génesis"}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResample20,
                            enabled = activeBook != null,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("resample_20_button")
                        ) {
                            Icon(painter = painterResource(R.drawable.ic_shuffle), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Nueva muestra (${activeBook?.nameEs ?: "libro"})")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = withContext(Dispatchers.Default) {
                                        GsonBuilder().setPrettyPrinting().create()
                                            .toJson(samples.map { it.sample })
                                    }
                                    pendingExportContent = json
                                    createDocLauncher.launch("muestra_20_versiculos.json")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("export_sample_button")
                        ) {
                            Icon(painter = painterResource(R.drawable.ic_download), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Exportar muestra")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column {
                            samples.forEachIndexed { idx, item ->
                                val s = item.sample
                                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            val spPart = if (s.refSpanish.isNotEmpty() && s.refSpanish != s.refGreek) " (${s.refSpanish})" else ""
                                            Text(
                                                text = "${idx + 1}. ${s.refGreek}$spPart",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text("·", color = MaterialTheme.colorScheme.outline)
                                            Text(
                                                text = "${s.wordCount} palabras",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                onJumpToBookVerse(item.bookId, item.chapterKey, item.verseKey)
                                            }
                                        ) {
                                            Text("Inspeccionar")
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Icon(painter = painterResource(R.drawable.ic_call_made), contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = s.greekText,
                                        fontFamily = GentiumPlusFamily,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val morphPreview = s.words.take(8).joinToString(" · ") { "${it.form}[${it.morph}]" } +
                                        if (s.words.size > 8) " …" else ""
                                    Text(
                                        text = morphPreview,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Local .mlxx CCAT File Uploader (Zero-Permission SAF)
        item(key = "mlxx_loader") {
            ScholarCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cargar archivo CCAT lxxmorph adicional (.mlxx)",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Si deseas inspeccionar un archivo .mlxx propio sin modificar el corpus integrado, cárgalo aquí para convertir su Beta Code a Unicode politónico al instante.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            openMlxxLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_mlxx_button")
                    ) {
                        Icon(painter = painterResource(R.drawable.ic_upload_file), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Seleccionar .mlxx")
                    }

                    if (uploadedMlxxPreview != null) {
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
                                    text = "Vista previa de «$uploadedMlxxName» (primeros ${uploadedMlxxPreview.size} versículos)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                uploadedMlxxPreview.forEach { v ->
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = v.ref,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = v.greekText,
                                        fontFamily = GentiumPlusFamily,
                                        fontSize = 15.sp,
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
