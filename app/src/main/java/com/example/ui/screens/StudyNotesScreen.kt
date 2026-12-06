package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.StudyNote
import com.example.data.StudyNotesRepository
import com.example.ui.components.ScholarCard
import com.example.ui.components.onGoogleSignInClicked
import com.example.ui.theme.GentiumPlusFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private val NoteShape = RoundedCornerShape(8.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyNotesScreen(
    notesFlow: Flow<List<StudyNote>>,
    repository: StudyNotesRepository,
    currentUserId: String?,
    onAuthSuccess: () -> Unit,
    onJumpToVerse: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var notesList by remember { mutableStateOf<List<StudyNote>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }

    // Observe notes flow when authenticated
    androidx.compose.runtime.LaunchedEffect(currentUserId) {
        if (!currentUserId.isNullOrBlank()) {
            notesFlow.collect { notesList = it }
        } else {
            notesList = emptyList()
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
                note.verseRef.contains(searchQuery, ignoreCase = true)
            val matchesTag = selectedTagFilter == null || note.tags.contains(selectedTagFilter)
            matchesSearch && matchesTag
        }
    }

    if (currentUserId.isNullOrBlank()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ScholarCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Notas de estudio en la nube",
                        fontFamily = GentiumPlusFamily,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Inicia sesión con tu cuenta de Google para guardar, organizar con etiquetas y sincronizar tus notas de estudio bíblico de forma segura.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() },
                                scope = scope
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("google_sign_in_notes_button")
                    ) {
                        Text("Iniciar sesión con Google")
                    }
                }
            }
        }
        return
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
                            text = "Mis Notas de Estudio y Etiquetas",
                            fontFamily = GentiumPlusFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar en notas o versículos…") },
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
                                allTags.forEach { tag ->
                                    val count = notesList.count { it.tags.contains(tag) }
                                    FilterChipCustom(
                                        label = "#$tag ($count)",
                                        selected = selectedTagFilter == tag,
                                        onClick = { selectedTagFilter = if (selectedTagFilter == tag) null else tag }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item(key = "empty_notes") {
                    ScholarCard {
                        Text(
                            text = if (notesList.isEmpty()) "No tienes notas de estudio creadas todavía. Pulsa el botón + para añadir la primera." else "No hay notas que coincidan con la búsqueda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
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
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingNote = note
                                            showEditorDialog = true
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar nota", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                repository.deleteNote(note.id).onSuccess {
                                                    Toast.makeText(context, "Nota eliminada", Toast.LENGTH_SHORT).show()
                                                }.onFailure {
                                                    Toast.makeText(context, "Error al eliminar nota", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar nota", tint = MaterialTheme.colorScheme.error)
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

                            if (note.bookId.isNotBlank() && note.verseRef.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        // Try to parse bookId and verse Ref e.g. lxx_gen 1:1
                                        val parts = note.verseRef.split(" ")
                                        val chVs = parts.lastOrNull()?.split(":")
                                        if (chVs != null && chVs.size == 2) {
                                            onJumpToVerse(note.bookId, chVs[0], chVs[1])
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 32.dp)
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
        NoteEditorDialog(
            initialNote = editingNote,
            onDismiss = { showEditorDialog = false },
            onSave = { title, content, bookId, verseRef, tags ->
                scope.launch {
                    val res = if (editingNote == null) {
                        repository.addNote(title, content, bookId, verseRef, tags)
                    } else {
                        repository.updateNote(editingNote!!.id, title, content, bookId, verseRef, tags)
                    }
                    res.onSuccess {
                        Toast.makeText(context, if (editingNote == null) "Nota creada" else "Nota actualizada", Toast.LENGTH_SHORT).show()
                        showEditorDialog = false
                    }.onFailure {
                        Toast.makeText(context, "Error al guardar nota", Toast.LENGTH_SHORT).show()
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
            .heightIn(min = 34.dp)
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
    var title by remember { mutableStateOf(initialNote?.title ?: "") }
    var content by remember { mutableStateOf(initialNote?.content ?: "") }
    var verseRef by remember { mutableStateOf(initialNote?.verseRef ?: "") }
    var tagsInput by remember { mutableStateOf(initialNote?.tags?.joinToString(", ") ?: "") }
    val bookId = initialNote?.bookId ?: "lxx_gen"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialNote == null) "Nueva Nota de Estudio" else "Editar Nota de Estudio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título de la nota") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = verseRef,
                    onValueChange = { verseRef = it },
                    label = { Text("Referencia bíblica (ej. Génesis 1:1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Contenido / Exégesis / Reflexión") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Etiquetas (separadas por comas, ej. Teología, Anartro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                }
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
