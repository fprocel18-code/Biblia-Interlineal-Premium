package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyNotesRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {

    constructor(context: Context) : this(
        db = if (FirebaseApp.getApps(context.applicationContext).isNotEmpty()) {
            runCatching {
                FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
            }.getOrNull()
        } else null,
        auth = if (FirebaseApp.getApps(context.applicationContext).isNotEmpty()) {
            runCatching { Firebase.auth }.getOrNull()
        } else null
    )

    private fun requireDb(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Firebase no está configurado en esta compilación (falta google-services.json).")
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google para acceder a las notas.")
    }

    fun observeNotes(): Flow<List<StudyNote>> = flow {
        val firestore = db
        if (firestore == null || auth == null) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/study_notes"
        emitAll(
            firestore.collection("users").document(uid).collection("study_notes")
                .snapshots()
                .map { snapshot -> snapshot.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        Log.w("StudyNotesRepo", "Error observing notes at $path: ${exceptionToLog.message}")
                    }
                    throw error
                }
        )
    }

    suspend fun addNote(title: String, content: String, bookId: String, verseRef: String, tags: List<String>): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/study_notes"
        return try {
            val firestore = requireDb()
            val verifiedUid = requireUserId()
            val cleanTitle = title.trim().take(200)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) {
                "El título y el contenido de la nota no pueden estar vacíos."
            }
            val cleanBookId = bookId.trim().take(64)
            val cleanVerseRef = verseRef.trim().take(64)
            val cleanTags = tags.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(20)
            val docRef = firestore.collection("users").document(verifiedUid).collection("study_notes").document()
            val payload = mapOf(
                "userId" to verifiedUid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "bookId" to cleanBookId,
                "verseRef" to cleanVerseRef,
                "tags" to cleanTags,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StudyNotesRepo", "Failed to add note at $path", e)
            Result.failure(e)
        }
    }

    suspend fun updateNote(noteId: String, title: String, content: String, bookId: String, verseRef: String, tags: List<String>): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/study_notes/$noteId"
        return try {
            val firestore = requireDb()
            val verifiedUid = requireUserId()
            require(noteId.isNotBlank()) { "ID de nota no válido" }
            val cleanTitle = title.trim().take(200)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) {
                "El título y el contenido de la nota no pueden estar vacíos."
            }
            val cleanBookId = bookId.trim().take(64)
            val cleanVerseRef = verseRef.trim().take(64)
            val cleanTags = tags.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(20)
            val docRef = firestore.collection("users").document(verifiedUid).collection("study_notes").document(noteId)
            val updates = mapOf(
                "title" to cleanTitle,
                "content" to cleanContent,
                "bookId" to cleanBookId,
                "verseRef" to cleanVerseRef,
                "tags" to cleanTags,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StudyNotesRepo", "Failed to update note at $path", e)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/study_notes/$noteId"
        return try {
            val firestore = requireDb()
            val verifiedUid = requireUserId()
            require(noteId.isNotBlank()) { "ID de nota no válido" }
            firestore.collection("users").document(verifiedUid).collection("study_notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StudyNotesRepo", "Failed to delete note at $path", e)
            Result.failure(e)
        }
    }
}
