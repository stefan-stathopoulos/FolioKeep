package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EntryFormat(val label: String) {
    BOOK("Book"),
    ESSAY("Essay"),
    PAPER("Paper"),
    ARTICLE("Article");

    companion object {
        fun fromRaw(raw: String?): EntryFormat =
            entries.firstOrNull { it.name == raw } ?: BOOK
    }
}

enum class ReadingStatus(val label: String) {
    READING("Reading"),
    QUEUED("Queued"),
    FINISHED("Finished"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): ReadingStatus =
            entries.firstOrNull { it.name == raw } ?: READING
    }
}

enum class FolioIcon(val key: String, val label: String) {
    BOOK("book", "Book"),
    LAYERS("layers", "Stack"),
    COMPASS("compass", "Compass"),
    FEATHER("feather", "Quill"),
    BOOKMARK("bookmark", "Bookmark"),
    ARCHIVE("archive", "Archive");

    companion object {
        fun fromKey(key: String?): FolioIcon =
            entries.firstOrNull { it.key == key } ?: BOOK
    }
}

@Keep
@IgnoreExtraProperties
data class Folio(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val accentColorHex: String = "#1E4D3B",
    val iconKey: String = "book",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val iconEnum: FolioIcon
        get() = FolioIcon.fromKey(iconKey)
}

@Keep
@IgnoreExtraProperties
data class FolioEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folioId: String = "",
    val title: String = "",
    val author: String = "",
    val format: String = EntryFormat.BOOK.name,
    val status: String = ReadingStatus.READING.name,
    val currentPage: Long = 0L,
    val totalPages: Long = 0L,
    val rating: Long = 0L,
    val favorite: Boolean = false,
    val notes: String = "",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val formatEnum: EntryFormat
        get() = EntryFormat.fromRaw(format)

    val statusEnum: ReadingStatus
        get() = ReadingStatus.fromRaw(status)

    fun progressFraction(): Float {
        if (totalPages <= 0L) return if (statusEnum == ReadingStatus.FINISHED) 1f else 0f
        return (currentPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
    }

    fun progressPercent(): Int = (progressFraction() * 100f).toInt()
}

@Keep
@IgnoreExtraProperties
data class Excerpt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryId: String = "",
    val entryTitle: String = "",
    val quoteText: String = "",
    val reflection: String = "",
    val pageNumber: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
