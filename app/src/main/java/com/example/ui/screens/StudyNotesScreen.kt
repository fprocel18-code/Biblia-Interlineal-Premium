package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackupImportMode
import com.example.data.StudyNote
import com.example.data.StudyNotesRepository
import com.example.ui.components.ScholarCard
import com.example.ui.theme.GentiumPlusFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NoteShape = RoundedCornerShape(8.dp)
private val VERSE_REF_REGEX = Regex("(Prolog|\\d+):([0-9]+[a-z]?)")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyNotesScreen(
    notesFlow: Flow<List<StudyNote>>,
    repository: StudyNotesRepository,
    onJumpToVerse: (String, String, String) -> Unit,
    draftBookId: String? = null,
    draftVerseRef: String? = null,
    onConsumeDraft: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localeEs = remember { Locale.forLanguageTag("es-ES") }
    val dateFormat = remember(localeEs) { SimpleDateFormat("dd/MM/yyyy HH:mm", localeEs) }
    val fileDateFormat = remember(localeEs) { SimpleDateFormat("yyyyMMdd", localeEs) }

    var notesList by remember { mutableStateOf<List<StudyNote>>(emptyList()) }
    var notesError by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var pendingDeleteNote by remember { mutableStateOf<StudyNote?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var pendingImportCount by remember { mutableStateOf(0) }

    LaunchedEffect(repository) {
        notesError = null
        try {
            repository.ensureLoaded()
            notesFlow.collect { notesList = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            notesError = e.message ?: "Error al cargar las notas locales."
        }
    }

    LaunchedEffect(draftBookId, draftVerseRef) {
        if (!draftBookId.isNullOrBlank() || !draftVerseRef.isNullOrBlank()) {
            editingNote = StudyNote(
                id = "",
                bookId = draftBookId ?: "lxx_gen",
                verseRef = draftVerseRef ?: ""
            )
            showEditorDialog = true
            onConsumeDraft()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val jsonContent = pendingExportJson
        pendingExportJson = null
        if (uri != null && jsonContent != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(jsonContent.toByteArray(Charsets.UTF_8))
                        } ?: error("No se pudo abrir el archivo de destino.")
                    }
                }
                res.onSuccess {
                    Toast.makeText(
                        context,
                        "Copia de seguridad guardada (${notesList.size} notas)",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "No se pudo guardar la copia de seguridad.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        } ?: error("No se pudo leer el archivo seleccionado.")
                        val parsed = StudyNotesRepository.parseBackupNotes(raw)
                        require(parsed.isNotEmpty()) {
                            "El archivo seleccionado no contiene notas válidas."
                        }
                        raw to parsed.size
                    }
                }
                readResult.onSuccess { (rawJson, count) ->
                    if (notesList.isEmpty()) {
                        repository.importBackupJson(rawJson, BackupImportMode.MERGE)
                            .onSuccess { summary ->
                                Toast.makeText(
                                    context,
                                    "Respaldo cargado: ${summary.importedCount} notas restauradas",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message ?: "Error al restaurar el respaldo.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    } else {
                        pendingImportJson = rawJson
                        pendingImportCount = count
                    }
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "El archivo JSON no es un respaldo válido.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val allTags = remember(notesList) {
        notesList.flatMap { it.tags }.distinct().sorted()
    }

    val filteredNotes = remember(notesList, searchQuery, selectedTagFilter) {
        notesList.filter { note ->
            val matchesSearch = searchQuery.isBlank() ||
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.content.contains(searchQuery, ignoreCase = true) ||
                note.verseRef.contains(searchQuery, ignoreCase = true) ||
                note.tags.any { it.contains(searchQuery, ignoreCase = true) }
            val matchesTag = selectedTagFilter == null || note.tags.contains(selectedTagFilter)
            matchesSearch && matchesTag
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingNote = null
                    showEditorDialog = true
                },
                modifier = Modifier.testTag("add_study_note_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir nota de estudio")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "notes_header") {
                ScholarCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Mis Notas de Estudio Locales",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Guardadas dentro de la aplicación (${notesList.size} notas). Exporta un respaldo JSON antes de desinstalar o cambiar de dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        repository.exportBackupJson().onSuccess { jsonText ->
                                            pendingExportJson = jsonText
                                            val stamp = fileDateFormat.format(Date())
                                            exportBackupLauncher.launch("notas_biblia_interlineal_$stamp.json")
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message ?: "Error al preparar el respaldo.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = notesList.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("export_notes_backup_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_download),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Exportar respaldo (.json)")
                            }

                            OutlinedButton(
                                onClick = {
                                    importBackupLauncher.launch(
                                        arrayOf("application/json", "text/plain", "*/*")
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("import_notes_backup_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_upload_file),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Cargar respaldo (.json)")
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar en notas, etiquetas o versículos…") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_search_input")
                        )

                        if (allTags.isNotEmpty()) {
                            Text(
                                text = "Filtrar por etiqueta:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChipCustom(
                                    label = "Todas (${notesList.size})",
                                    selected = selectedTagFilter == null,
                                    onClick = { selectedTagFilter = null }
                                )
                                val tagCounts = remember(notesList) {
                                    val counts = HashMap<String, Int>(allTags.size * 2)
                                    for (n in notesList) {
                                        for (t in n.tags) {
                                            counts[t] = (counts[t] ?: 0) + 1
                                        }
                                    }
                                    counts
                                }
                                allTags.forEach { tag ->
                                    val count = tagCounts[tag] ?: 0
                                    FilterChipCustom(
                                        label = "#$tag ($count)",
                                        selected = selectedTagFilter == tag,
                                        onClick = {
                                            selectedTagFilter = if (selectedTagFilter == tag) null else tag
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!notesError.isNullOrBlank()) {
                item(key = "notes_error") {
                    ScholarCard {
                        Text(
                            text = notesError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item(key = "empty_notes") {
                    ScholarCard {
                        Text(
                            text = if (notesList.isEmpty()) {
                                "No tienes notas de estudio creadas todavía. Pulsa el botón + para añadir la primera o usa «Cargar respaldo (.json)» para restaurar notas anteriores."
                            } else {
                                "No hay notas que coincidan con la búsqueda."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredNotes, key = { it.id }, contentType = { "note_card" }) { note ->
                    ScholarCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (note.verseRef.isNotBlank()) {
                                        Text(
                                            text = "Pasaje: ${note.verseRef}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val stamp = note.updatedAtMillis.takeIf { it > 0L } ?: note.createdAtMillis
                                    if (stamp > 0L) {
                                        Text(
                                            text = "Actualizada: ${dateFormat.format(Date(stamp))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingNote = note
                                            showEditorDialog = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("edit_note_${note.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Editar nota",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteNote = note },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_note_${note.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar nota",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (note.tags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    note.tags.forEach { tag ->
                                        Box(
                                            modifier = Modifier
                                                .background(MaterialTheme.colorScheme.primaryContainer, NoteShape)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            val refMatch = remember(note.bookId, note.verseRef) {
                                if (note.bookId.isNotBlank() && note.verseRef.isNotBlank()) {
                                    VERSE_REF_REGEX.find(note.verseRef)
                                } else null
                            }
                            if (refMatch != null) {
                                TextButton(
                                    onClick = {
                                        onJumpToVerse(note.bookId, refMatch.groupValues[1], refMatch.groupValues[2])
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("note_jump_verse_${note.id}")
                                ) {
                                    Text("Ir al pasaje en Interlineal", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        val existingId = editingNote?.id?.takeIf { it.isNotBlank() }
        NoteEditorDialog(
            initialNote = editingNote,
            onDismiss = { showEditorDialog = false },
            onSave = { title, content, bookId, verseRef, tags ->
                scope.launch {
                    val res = if (existingId == null) {
                        repository.addNote(title, content, bookId, verseRef, tags)
                    } else {
                        repository.updateNote(existingId, title, content, bookId, verseRef, tags)
                    }
                    res.onSuccess {
                        Toast.makeText(
                            context,
                            if (existingId == null) "Nota guardada" else "Nota actualizada",
                            Toast.LENGTH_SHORT
                        ).show()
                        showEditorDialog = false
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Error al guardar nota", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    val deleteTarget = pendingDeleteNote
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            title = { Text("Eliminar nota") },
            text = {
                Text("¿Deseas eliminar «${deleteTarget.title}»? Esta acción no se puede deshacer salvo desde una copia de seguridad JSON.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteNote = null
                        scope.launch {
                            repository.deleteNote(deleteTarget.id).onSuccess {
                                Toast.makeText(context, "Nota eliminada", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Error al eliminar nota", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val importJson = pendingImportJson
    if (importJson != null) {
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Restaurar copia de seguridad") },
            text = {
                Text("Se encontraron $pendingImportCount notas en el archivo JSON. ¿Cómo deseas cargarlas respecto a tus ${notesList.size} notas actuales?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingImportJson = null
                        scope.launch {
                            repository.importBackupJson(importJson, BackupImportMode.MERGE)
                                .onSuccess { summary ->
                                    Toast.makeText(
                                        context,
                                        "Respaldo combinado: ${summary.importedCount} notas importadas (${summary.totalAfterImport} en total)",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                .onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.message ?: "Error al importar respaldo.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        }
                    }
                ) {
                    Text("Combinar")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            pendingImportJson = null
                            scope.launch {
                                repository.importBackupJson(importJson, BackupImportMode.REPLACE)
                                    .onSuccess { summary ->
                                        Toast.makeText(
                                            context,
                                            "Notas reemplazadas: ${summary.totalAfterImport} notas restauradas",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.message ?: "Error al reemplazar notas.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                        }
                    ) {
                        Text("Reemplazar todo", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { pendingImportJson = null }) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }
}

@Composable
private fun FilterChipCustom(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                NoteShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initialNote: StudyNote?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, List<String>) -> Unit
) {
    val isEditingExisting = !initialNote?.id.isNullOrBlank()
    var title by remember { mutableStateOf(initialNote?.title ?: "") }
    var content by remember { mutableStateOf(initialNote?.content ?: "") }
    var verseRef by remember { mutableStateOf(initialNote?.verseRef ?: "") }
    var tagsInput by remember { mutableStateOf(initialNote?.tags?.joinToString(", ") ?: "") }
    val bookId = initialNote?.bookId?.takeIf { it.isNotBlank() } ?: "lxx_gen"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditingExisting) "Editar Nota de Estudio" else "Nueva Nota de Estudio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título de la nota") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )
                OutlinedTextField(
                    value = verseRef,
                    onValueChange = { verseRef = it },
                    label = { Text("Referencia bíblica (ej. Génesis 1:1)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_ref_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Contenido / Exégesis / Reflexión") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .testTag("note_content_input")
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Etiquetas (separadas por comas, ej. Teología, Anartro)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_tags_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        onSave(title, content, bookId, verseRef, tags)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank(),
                modifier = Modifier.testTag("save_note_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
