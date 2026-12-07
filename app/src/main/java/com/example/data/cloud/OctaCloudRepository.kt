package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OctaCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna wajib masuk dengan Google sebelum mengakses Firestore.")
    }

    suspend fun syncUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Pengguna belum masuk."))
        val path = "users/$uid"
        return try {
            val user = auth.currentUser!!
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Pengguna Octa").take(120)
            val email = user.email.orEmpty().take(200)
            val photoUrl = user.photoUrl?.toString().orEmpty().take(500)

            if (existingSnap.exists()) {
                val updates = buildMap<String, Any> {
                    put("displayName", displayName)
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (email.isNotEmpty()) put("email", email)
                    if (photoUrl.isNotEmpty()) put("photoUrl", photoUrl)
                }
                docRef.update(updates).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("uid", uid)
                    put("displayName", displayName)
                    if (email.isNotEmpty()) put("email", email)
                    if (photoUrl.isNotEmpty()) put("photoUrl", photoUrl)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeNotes(userId: String): Flow<List<CloudSavedNote>> = flow {
        val path = "users/$userId/savedNotes"
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("savedNotes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudSavedNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addNote(title: String, content: String, category: String): Result<String> {
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(8000)
        val cleanCategory = category.trim().ifEmpty { "Catatan" }.take(40)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedNotes"
        return try {
            require(cleanTitle.isNotEmpty()) { "Judul catatan wajib diisi." }
            require(cleanContent.isNotEmpty()) { "Isi catatan wajib diisi." }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("savedNotes").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "content" to cleanContent,
                "category" to cleanCategory,
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNote(noteId: String, title: String, content: String, category: String): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(8000)
        val cleanCategory = category.trim().ifEmpty { "Catatan" }.take(40)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedNotes/$noteId"
        return try {
            require(noteId.isNotBlank()) { "ID catatan tidak valid." }
            require(cleanTitle.isNotEmpty()) { "Judul catatan wajib diisi." }
            require(cleanContent.isNotEmpty()) { "Isi catatan wajib diisi." }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("savedNotes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "category" to cleanCategory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedNotes/$noteId"
        return try {
            require(noteId.isNotBlank()) { "ID catatan tidak valid." }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("savedNotes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeChatSessions(userId: String): Flow<List<CloudChatSession>> = flow {
        val path = "users/$userId/chatSessions"
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("chatSessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudChatSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveChatSession(
        title: String,
        capabilityMode: String,
        previewText: String,
        messageCount: Int
    ): Result<String> {
        val cleanTitle = title.trim().ifEmpty { "Sesi Octa AI" }.take(120)
        val cleanMode = capabilityMode.trim().ifEmpty { "SEARCH" }.take(32)
        val cleanPreview = previewText.trim().take(16000)
        val safeCount = messageCount.coerceIn(1, 500).toLong()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatSessions"
        return try {
            require(cleanPreview.isNotEmpty()) { "Transkrip percakapan kosong." }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("chatSessions").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "capabilityMode" to cleanMode,
                    "previewText" to cleanPreview,
                    "messageCount" to safeCount,
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatSessions/$sessionId"
        return try {
            require(sessionId.isNotBlank()) { "ID sesi tidak valid." }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("chatSessions").document(sessionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeGameScores(userId: String): Flow<List<CloudGameScore>> = flow {
        val path = "users/$userId/gameScores"
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("gameScores")
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudGameScore::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveGameScore(score: Long, level: Long, durationSec: Long): Result<Unit> {
        val safeScore = score.coerceIn(0L, 1_000_000L)
        val safeLevel = level.coerceIn(1L, 999L)
        val safeDuration = durationSec.coerceIn(0L, 86_400L)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/gameScores"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("gameScores").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "score" to safeScore,
                    "level" to safeLevel,
                    "durationSec" to safeDuration,
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
