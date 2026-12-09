package com.anastasia.core.model

import kotlinx.serialization.Serializable

@JvmInline
@Serializable
value class LookupId(val value: String) {
    init {
        require(value.isNotBlank()) { "LookupId must not be blank." }
    }
}

@Serializable
enum class SelectionKind {
    WORD,
    PHRASE,
    SENTENCE,
}

@Serializable
data class PassageMetadata(
    val bookTitle: String,
    val author: String,
    val chapterTitle: String,
) {
    init {
        require(bookTitle.isNotBlank()) { "PassageMetadata.bookTitle must not be blank." }
    }
}

@ConsistentCopyVisibility
@Serializable
data class SpoilerSafeContext private constructor(
    val metadata: PassageMetadata,
    val selection: TextSelection,
    val precedingExcerpt: String,
    val cutoffPosition: ReadingPosition,
) {
    companion object {
        fun create(
            metadata: PassageMetadata,
            selection: TextSelection,
            precedingExcerpt: String,
            cutoffPosition: ReadingPosition,
        ): SpoilerSafeContext {
            require(selection.chapterIndex == cutoffPosition.chapterIndex) {
                "Selection chapter (${selection.chapterIndex.value}) must match " +
                    "cutoff chapter (${cutoffPosition.chapterIndex.value})."
            }
            require(selection.endOffset <= cutoffPosition.characterOffset) {
                "Selection endOffset (${selection.endOffset.value}) must not exceed " +
                    "cutoff (${cutoffPosition.characterOffset.value})."
            }
            return SpoilerSafeContext(
                metadata = metadata,
                selection = selection,
                precedingExcerpt = precedingExcerpt,
                cutoffPosition = cutoffPosition,
            )
        }
    }
}

@Serializable
data class QuickExplanation(
    val plainMeaning: String,
    val literaryOrHistoricalNote: String?,
) {
    init {
        require(plainMeaning.isNotBlank()) { "QuickExplanation.plainMeaning must not be blank." }
    }
}

@Serializable
data class FollowUpTurn(
    val role: TurnRole,
    val message: String,
    val timestampEpochMillis: Long,
) {
    init {
        require(message.isNotBlank()) { "FollowUpTurn.message must not be blank." }
    }
}

@Serializable
enum class TurnRole {
    READER,
    GUIDE,
}

@Serializable
data class LookupEntry(
    val id: LookupId,
    val bookId: BookId,
    val bookTitle: String,
    val selection: TextSelection,
    val kind: SelectionKind,
    val explanation: QuickExplanation,
    val followUpTurns: List<FollowUpTurn> = emptyList(),
    val createdAtEpochMillis: Long,
)

sealed interface LookupSheetState {
    data object Hidden : LookupSheetState

    data class Loading(val selectedText: String) : LookupSheetState

    data class Ready(
        val entry: LookupEntry,
        val fromOfflineCache: Boolean,
    ) : LookupSheetState

    data class OfflineUnavailable(
        val selectedText: String,
        val message: String,
    ) : LookupSheetState
}
