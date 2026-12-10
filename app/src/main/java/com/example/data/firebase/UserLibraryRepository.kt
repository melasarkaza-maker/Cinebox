package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.MovieItem
import com.example.data.model.WatchProgress
import com.example.data.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserLibraryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "item_default" }
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        val path = "users/$userId/watchlist"
        emitAll(
            db.collection("users").document(userId).collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchProgress>> = flow {
        val path = "users/$userId/watch_history"
        emitAll(
            db.collection("users").document(userId).collection("watch_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addToWatchlist(item: MovieItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watchlist"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(item.subjectId)
            val docRef = db.collection("users").document(uid).collection("watchlist").document(docId)
            docPath = docRef.path

            val existing = docRef.get().await()
            val subjectType = if (item.subjectType == 2) 2 else 1
            val optionalFields = mapOf<String, Any?>(
                "posterUrl" to item.posterUrl.take(600).takeIf { it.isNotBlank() },
                "backdropUrl" to item.backdropUrl.take(600).takeIf { it.isNotBlank() },
                "releaseYear" to item.releaseYear.take(20).takeIf { it.isNotBlank() },
                "rating" to item.rating.coerceIn(0.0, 10.0),
                "detailPath" to item.detailPath.take(300).takeIf { it.isNotBlank() },
                "genreLabel" to item.genreLabel.take(120).takeIf { it.isNotBlank() },
            ).filterValues { it != null }

            if (existing.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("title", item.title.take(200).ifBlank { "Tanpa Judul" })
                    put("subjectType", subjectType)
                    putAll(optionalFields.mapValues { it.value!! })
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("subjectId", item.subjectId.take(64).ifBlank { docId })
                    put("title", item.title.take(200).ifBlank { "Tanpa Judul" })
                    put("subjectType", subjectType)
                    putAll(optionalFields.mapValues { it.value!! })
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromWatchlist(subjectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watchlist"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(subjectId)
            val docRef = db.collection("users").document(uid).collection("watchlist").document(docId)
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

    suspend fun upsertWatchProgress(
        subjectId: String,
        title: String,
        posterUrl: String,
        backdropUrl: String,
        subjectType: Int,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeTitle: String,
        positionMs: Long,
        durationMs: Long,
        detailPath: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watch_history"
        return try {
            val uid = requireUserId()
            val safeSubjectId = subjectId.take(64).ifBlank { "unknown" }
            val rawHistoryId = if (subjectType == 2 && seasonNumber > 0 && episodeNumber > 0) {
                "${safeSubjectId}_s${seasonNumber}_e${episodeNumber}"
            } else {
                safeSubjectId
            }
            val docId = sanitizeDocId(rawHistoryId)
            val docRef = db.collection("users").document(uid).collection("watch_history").document(docId)
            docPath = docRef.path

            val safeType = if (subjectType == 2) 2 else 1
            val safeSeason = seasonNumber.coerceIn(0, 200)
            val safeEpisode = episodeNumber.coerceIn(0, 5000)
            val safePos = positionMs.coerceAtLeast(0L)
            val safeDur = durationMs.coerceAtLeast(0L)

            val optionalFields = mapOf<String, Any?>(
                "posterUrl" to posterUrl.take(600).takeIf { it.isNotBlank() },
                "backdropUrl" to backdropUrl.take(600).takeIf { it.isNotBlank() },
                "episodeTitle" to episodeTitle.take(200).takeIf { it.isNotBlank() },
                "detailPath" to detailPath.take(300).takeIf { it.isNotBlank() },
            ).filterValues { it != null }

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("title", title.take(200).ifBlank { "Tanpa Judul" })
                    put("subjectType", safeType)
                    put("seasonNumber", safeSeason)
                    put("episodeNumber", safeEpisode)
                    put("positionMs", safePos)
                    put("durationMs", safeDur)
                    putAll(optionalFields.mapValues { it.value!! })
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("subjectId", safeSubjectId)
                    put("title", title.take(200).ifBlank { "Tanpa Judul" })
                    put("subjectType", safeType)
                    put("seasonNumber", safeSeason)
                    put("episodeNumber", safeEpisode)
                    put("positionMs", safePos)
                    put("durationMs", safeDur)
                    putAll(optionalFields.mapValues { it.value!! })
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromHistory(historyId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watch_history"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(historyId)
            val docRef = db.collection("users").document(uid).collection("watch_history").document(docId)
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
}
