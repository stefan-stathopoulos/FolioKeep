package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.EntryFormat
import com.example.data.model.Excerpt
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.data.model.FolioIcon
import com.example.data.model.ReadingStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class FolioKeepRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeFolios(userId: String): Flow<List<Folio>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/folios"
        emitAll(
            db.collection("users").document(userId).collection("folios")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Folio::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeEntries(userId: String): Flow<List<FolioEntry>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/entries"
        emitAll(
            db.collection("users").document(userId).collection("entries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FolioEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeExcerpts(userId: String): Flow<List<Excerpt>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/excerpts"
        emitAll(
            db.collection("users").document(userId).collection("excerpts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Excerpt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Excerpt> { it.pinned }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        userId: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun createFolio(
        name: String,
        description: String,
        accentColorHex: String,
        iconKey: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folios"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            val cleanColor = validateHexColor(accentColorHex)
            val cleanIcon = FolioIcon.fromKey(iconKey).key
            require(cleanName.length in 1..60) { "Folio name must be 1 to 60 characters." }
            require(cleanDesc.length <= 240) { "Description cannot exceed 240 characters." }

            val docRef = db.collection("users").document(uid).collection("folios").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to cleanDesc,
                "accentColorHex" to cleanColor,
                "iconKey" to cleanIcon,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateFolio(
        folioId: String,
        name: String,
        description: String,
        accentColorHex: String,
        iconKey: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folios/$folioId"
        return try {
            val uid = requireUserId()
            require(folioId.isNotBlank()) { "Folio ID is required." }
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            val cleanColor = validateHexColor(accentColorHex)
            val cleanIcon = FolioIcon.fromKey(iconKey).key
            require(cleanName.length in 1..60) { "Folio name must be 1 to 60 characters." }
            require(cleanDesc.length <= 240) { "Description cannot exceed 240 characters." }

            val docRef = db.collection("users").document(uid).collection("folios").document(folioId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "accentColorHex" to cleanColor,
                    "iconKey" to cleanIcon,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteFolio(
        folioId: String,
        entriesInFolio: List<FolioEntry>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folios/$folioId"
        return try {
            val uid = requireUserId()
            require(folioId.isNotBlank()) { "Folio ID is required." }
            val userDoc = db.collection("users").document(uid)
            val folioRef = userDoc.collection("folios").document(folioId)
            docPath = folioRef.path

            val batch = db.batch()
            entriesInFolio.filter { it.folioId == folioId && it.id.isNotBlank() }.forEach { entry ->
                val entryRef = userDoc.collection("entries").document(entry.id)
                batch.update(
                    entryRef,
                    mapOf(
                        "folioId" to "",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.delete(folioRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createEntry(
        folioId: String,
        title: String,
        author: String,
        format: EntryFormat,
        status: ReadingStatus,
        currentPage: Long,
        totalPages: Long,
        rating: Long,
        favorite: Boolean,
        notes: String,
        tags: List<String>,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanAuthor = author.trim()
            val cleanNotes = notes.trim()
            val cleanTags = sanitizeTags(tags)
            val cleanTotal = totalPages.coerceIn(0L, 50000L)
            val cleanCurrent = if (cleanTotal > 0L) currentPage.coerceIn(0L, cleanTotal) else currentPage.coerceIn(0L, 50000L)
            val cleanRating = rating.coerceIn(0L, 5L)

            require(cleanTitle.length in 1..140) { "Title must be 1 to 140 characters." }
            require(cleanAuthor.length in 1..100) { "Author must be 1 to 100 characters." }
            require(cleanNotes.length <= 4000) { "Notes cannot exceed 4000 characters." }

            val docRef = db.collection("users").document(uid).collection("entries").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "folioId" to folioId.trim(),
                "title" to cleanTitle,
                "author" to cleanAuthor,
                "format" to format.name,
                "status" to status.name,
                "currentPage" to cleanCurrent,
                "totalPages" to cleanTotal,
                "rating" to cleanRating,
                "favorite" to favorite,
                "notes" to cleanNotes,
                "tags" to cleanTags,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateEntry(
        entryId: String,
        folioId: String,
        title: String,
        author: String,
        format: EntryFormat,
        status: ReadingStatus,
        currentPage: Long,
        totalPages: Long,
        rating: Long,
        favorite: Boolean,
        notes: String,
        tags: List<String>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required." }
            val cleanTitle = title.trim()
            val cleanAuthor = author.trim()
            val cleanNotes = notes.trim()
            val cleanTags = sanitizeTags(tags)
            val cleanTotal = totalPages.coerceIn(0L, 50000L)
            val cleanCurrent = if (cleanTotal > 0L) currentPage.coerceIn(0L, cleanTotal) else currentPage.coerceIn(0L, 50000L)
            val cleanRating = rating.coerceIn(0L, 5L)

            require(cleanTitle.length in 1..140) { "Title must be 1 to 140 characters." }
            require(cleanAuthor.length in 1..100) { "Author must be 1 to 100 characters." }
            require(cleanNotes.length <= 4000) { "Notes cannot exceed 4000 characters." }

            val docRef = db.collection("users").document(uid).collection("entries").document(entryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "folioId" to folioId.trim(),
                    "title" to cleanTitle,
                    "author" to cleanAuthor,
                    "format" to format.name,
                    "status" to status.name,
                    "currentPage" to cleanCurrent,
                    "totalPages" to cleanTotal,
                    "rating" to cleanRating,
                    "favorite" to favorite,
                    "notes" to cleanNotes,
                    "tags" to cleanTags,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateEntryProgress(
        entryId: String,
        currentPage: Long,
        totalPages: Long,
        status: ReadingStatus,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required." }
            val boundedPage = if (totalPages > 0L) {
                currentPage.coerceIn(0L, totalPages.coerceAtMost(50000L))
            } else {
                currentPage.coerceIn(0L, 50000L)
            }
            val docRef = db.collection("users").document(uid).collection("entries").document(entryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "currentPage" to boundedPage,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleEntryFavorite(entryId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required." }
            val docRef = db.collection("users").document(uid).collection("entries").document(entryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateEntryRating(entryId: String, rating: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required." }
            val docRef = db.collection("users").document(uid).collection("entries").document(entryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "rating" to rating.coerceIn(0L, 5L),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteEntry(
        entryId: String,
        linkedExcerpts: List<Excerpt>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required." }
            val userDoc = db.collection("users").document(uid)
            val entryRef = userDoc.collection("entries").document(entryId)
            docPath = entryRef.path

            val batch = db.batch()
            linkedExcerpts.filter { it.entryId == entryId && it.id.isNotBlank() }.forEach { excerpt ->
                batch.delete(userDoc.collection("excerpts").document(excerpt.id))
            }
            batch.delete(entryRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createExcerpt(
        entryId: String,
        entryTitle: String,
        quoteText: String,
        reflection: String,
        pageNumber: Long,
        pinned: Boolean,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/excerpts"
        return try {
            val uid = requireUserId()
            val cleanQuote = quoteText.trim()
            val cleanReflection = reflection.trim()
            val cleanEntryTitle = entryTitle.trim().take(140)
            val cleanPage = pageNumber.coerceIn(0L, 50000L)

            require(entryId.isNotBlank()) { "Linked entry is required." }
            require(cleanEntryTitle.isNotBlank()) { "Entry title is required." }
            require(cleanQuote.length in 1..2000) { "Quote must be 1 to 2000 characters." }
            require(cleanReflection.length <= 1000) { "Reflection cannot exceed 1000 characters." }

            val docRef = db.collection("users").document(uid).collection("excerpts").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "entryId" to entryId.trim(),
                "entryTitle" to cleanEntryTitle,
                "quoteText" to cleanQuote,
                "reflection" to cleanReflection,
                "pageNumber" to cleanPage,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateExcerpt(
        excerptId: String,
        entryTitle: String,
        quoteText: String,
        reflection: String,
        pageNumber: Long,
        pinned: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/excerpts/$excerptId"
        return try {
            val uid = requireUserId()
            require(excerptId.isNotBlank()) { "Excerpt ID is required." }
            val cleanQuote = quoteText.trim()
            val cleanReflection = reflection.trim()
            val cleanEntryTitle = entryTitle.trim().take(140)
            val cleanPage = pageNumber.coerceIn(0L, 50000L)

            require(cleanEntryTitle.isNotBlank()) { "Entry title is required." }
            require(cleanQuote.length in 1..2000) { "Quote must be 1 to 2000 characters." }
            require(cleanReflection.length <= 1000) { "Reflection cannot exceed 1000 characters." }

            val docRef = db.collection("users").document(uid).collection("excerpts").document(excerptId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "entryTitle" to cleanEntryTitle,
                    "quoteText" to cleanQuote,
                    "reflection" to cleanReflection,
                    "pageNumber" to cleanPage,
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleExcerptPinned(excerptId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/excerpts/$excerptId"
        return try {
            val uid = requireUserId()
            require(excerptId.isNotBlank()) { "Excerpt ID is required." }
            val docRef = db.collection("users").document(uid).collection("excerpts").document(excerptId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteExcerpt(excerptId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/excerpts/$excerptId"
        return try {
            val uid = requireUserId()
            require(excerptId.isNotBlank()) { "Excerpt ID is required." }
            val docRef = db.collection("users").document(uid).collection("excerpts").document(excerptId)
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

    private fun validateHexColor(hex: String): String {
        val trimmed = hex.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(trimmed)) trimmed else "#1E4D3B"
    }

    private fun sanitizeTags(tags: List<String>): List<String> {
        return tags
            .map { it.trim().take(32) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)
    }
}
