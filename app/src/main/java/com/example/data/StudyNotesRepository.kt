package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class StudyNotesRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google para acceder a las notas.")
    }

    fun observeNotes(): Flow<List<StudyNote>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/study_notes"
        emitAll(
            db.collection("users").document(uid).collection("study_notes")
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
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/study_notes"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid).collection("study_notes").document()
            val payload = mapOf(
                "userId" to verifiedUid,
                "title" to title.trim(),
                "content" to content.trim(),
                "bookId" to bookId,
                "verseRef" to verseRef,
                "tags" to tags.map { it.trim() }.filter { it.isNotBlank() },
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
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/study_notes/$noteId"
        return try {
            val verifiedUid = requireUserId()
            require(noteId.isNotBlank()) { "ID de nota no válido" }
            val docRef = db.collection("users").document(verifiedUid).collection("study_notes").document(noteId)
            val updates = mapOf(
                "title" to title.trim(),
                "content" to content.trim(),
                "bookId" to bookId,
                "verseRef" to verseRef,
                "tags" to tags.map { it.trim() }.filter { it.isNotBlank() },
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
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/study_notes/$noteId"
        return try {
            val verifiedUid = requireUserId()
            require(noteId.isNotBlank()) { "ID de nota no válido" }
            db.collection("users").document(verifiedUid).collection("study_notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StudyNotesRepo", "Failed to delete note at $path", e)
            Result.failure(e)
        }
    }
}
