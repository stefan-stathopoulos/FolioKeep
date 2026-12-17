package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FolioKeepRepository
import com.example.data.model.EntryFormat
import com.example.data.model.Excerpt
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.data.model.ReadingStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All"),
    READING("Reading"),
    QUEUED("Queued"),
    FINISHED("Finished"),
    STARRED("Starred"),
}

data class LibraryDashboardData(
    val folios: List<Folio>,
    val entries: List<FolioEntry>,
    val excerpts: List<Excerpt>,
) {
    val activeEntries: List<FolioEntry>
        get() = entries.filter { it.statusEnum == ReadingStatus.READING }

    val finishedCount: Int
        get() = entries.count { it.statusEnum == ReadingStatus.FINISHED }

    val totalPagesRead: Long
        get() = entries.sumOf { entry ->
            if (entry.statusEnum == ReadingStatus.FINISHED && entry.totalPages > 0L) {
                entry.totalPages
            } else {
                entry.currentPage
            }
        }
}

class FolioKeepViewModel(
    private val repository: FolioKeepRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(LibraryFilter.ALL)
    val activeFilter: StateFlow<LibraryFilter> = _activeFilter.asStateFlow()

    private val _excerptQuery = MutableStateFlow("")
    val excerptQuery: StateFlow<String> = _excerptQuery.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    val dashboardState: StateFlow<UiState<LibraryDashboardData>> = combine(
        repository.observeFolios(currentUserId),
        repository.observeEntries(currentUserId),
        repository.observeExcerpts(currentUserId),
    ) { folios, entries, excerpts ->
        LibraryDashboardData(folios = folios, entries = entries, excerpts = excerpts)
    }
        .toUiStateFlow("Failed to sync your FolioKeep library")

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream observation error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: LibraryFilter) {
        _activeFilter.value = filter
    }

    fun updateExcerptQuery(query: String) {
        _excerptQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun saveFolio(
        folioId: String?,
        name: String,
        description: String,
        accentColorHex: String,
        iconKey: String,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = if (folioId.isNullOrBlank()) {
                repository.createFolio(name, description, accentColorHex, iconKey).map { Unit }
            } else {
                repository.updateFolio(folioId, name, description, accentColorHex, iconKey)
            }
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (folioId.isNullOrBlank()) "Folio created" else "Folio updated"
                    onComplete()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not save folio"
                }
            )
        }
    }

    fun deleteFolio(folioId: String, allEntries: List<FolioEntry>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteFolio(folioId, allEntries)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Folio removed; entries moved to Unfiled"
                    onComplete()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not delete folio"
                }
            )
        }
    }

    fun saveEntry(
        entryId: String?,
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
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = if (entryId.isNullOrBlank()) {
                repository.createEntry(
                    folioId = folioId,
                    title = title,
                    author = author,
                    format = format,
                    status = status,
                    currentPage = currentPage,
                    totalPages = totalPages,
                    rating = rating,
                    favorite = favorite,
                    notes = notes,
                    tags = tags,
                ).map { Unit }
            } else {
                repository.updateEntry(
                    entryId = entryId,
                    folioId = folioId,
                    title = title,
                    author = author,
                    format = format,
                    status = status,
                    currentPage = currentPage,
                    totalPages = totalPages,
                    rating = rating,
                    favorite = favorite,
                    notes = notes,
                    tags = tags,
                )
            }
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (entryId.isNullOrBlank()) "Added to your desk" else "Entry updated"
                    onComplete()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not save entry"
                }
            )
        }
    }

    fun updateEntryProgress(
        entry: FolioEntry,
        newPage: Long,
        newStatus: ReadingStatus? = null,
    ) {
        viewModelScope.launch {
            val bounded = if (entry.totalPages > 0L) {
                newPage.coerceIn(0L, entry.totalPages)
            } else {
                newPage.coerceAtLeast(0L)
            }
            val resolvedStatus = newStatus ?: when {
                entry.totalPages > 0L && bounded >= entry.totalPages -> ReadingStatus.FINISHED
                bounded > 0L && entry.statusEnum == ReadingStatus.QUEUED -> ReadingStatus.READING
                else -> entry.statusEnum
            }
            val result = repository.updateEntryProgress(
                entryId = entry.id,
                currentPage = bounded,
                totalPages = entry.totalPages,
                status = resolvedStatus,
            )
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update progress"
            }
        }
    }

    fun toggleFavorite(entry: FolioEntry) {
        viewModelScope.launch {
            repository.toggleEntryFavorite(entry.id, !entry.favorite)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update favorite"
                }
        }
    }

    fun updateRating(entry: FolioEntry, rating: Long) {
        viewModelScope.launch {
            repository.updateEntryRating(entry.id, rating)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update rating"
                }
        }
    }

    fun deleteEntry(
        entryId: String,
        allExcerpts: List<Excerpt>,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteEntry(entryId, allExcerpts)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Entry removed"
                    onComplete()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not delete entry"
                }
            )
        }
    }

    fun saveExcerpt(
        excerptId: String?,
        entryId: String,
        entryTitle: String,
        quoteText: String,
        reflection: String,
        pageNumber: Long,
        pinned: Boolean,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = if (excerptId.isNullOrBlank()) {
                repository.createExcerpt(
                    entryId = entryId,
                    entryTitle = entryTitle,
                    quoteText = quoteText,
                    reflection = reflection,
                    pageNumber = pageNumber,
                    pinned = pinned,
                ).map { Unit }
            } else {
                repository.updateExcerpt(
                    excerptId = excerptId,
                    entryTitle = entryTitle,
                    quoteText = quoteText,
                    reflection = reflection,
                    pageNumber = pageNumber,
                    pinned = pinned,
                )
            }
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (excerptId.isNullOrBlank()) "Passage captured" else "Passage updated"
                    onComplete()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not save passage"
                }
            )
        }
    }

    fun toggleExcerptPinned(excerpt: Excerpt) {
        viewModelScope.launch {
            repository.toggleExcerptPinned(excerpt.id, !excerpt.pinned)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update pin"
                }
        }
    }

    fun deleteExcerpt(excerptId: String) {
        viewModelScope.launch {
            repository.deleteExcerpt(excerptId)
                .onSuccess {
                    _snackbarMessage.value = "Passage deleted"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not delete passage"
                }
        }
    }

    private companion object {
        const val TAG = "FolioKeepVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
