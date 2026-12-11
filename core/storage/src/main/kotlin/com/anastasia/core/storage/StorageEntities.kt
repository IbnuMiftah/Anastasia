package com.anastasia.core.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SelectionKind
import com.anastasia.core.model.TextSelection
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val sourceJson: String,
    val chaptersJson: String,
    val currentChapterIndex: Int,
    val currentCharacterOffset: Int,
)

@Entity(tableName = "lookup_entries")
data class LookupEntryEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val bookTitle: String,
    val chapterIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val selectedText: String,
    val kind: String,
    val explanationJson: String,
    val followUpTurnsJson: String,
    val createdAtEpochMillis: Long,
)

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY title ASC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    suspend fun getById(bookId: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BookEntity)

    @Query(
        "UPDATE books SET currentChapterIndex = :chapterIndex, " +
            "currentCharacterOffset = :characterOffset WHERE id = :bookId",
    )
    suspend fun updatePosition(
        bookId: String,
        chapterIndex: Int,
        characterOffset: Int,
    )
}

@Dao
interface LookupDao {
    @Query("SELECT * FROM lookup_entries ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<LookupEntryEntity>>

    @Query("SELECT * FROM lookup_entries WHERE bookId = :bookId ORDER BY createdAtEpochMillis DESC")
    fun observeForBook(bookId: String): Flow<List<LookupEntryEntity>>

    @Query(
        "SELECT * FROM lookup_entries WHERE bookId = :bookId AND chapterIndex = :chapterIndex " +
            "AND startOffset = :startOffset AND endOffset = :endOffset LIMIT 1",
    )
    suspend fun findCached(
        bookId: String,
        chapterIndex: Int,
        startOffset: Int,
        endOffset: Int,
    ): LookupEntryEntity?

    @Query("SELECT * FROM lookup_entries WHERE id = :lookupId LIMIT 1")
    suspend fun getById(lookupId: String): LookupEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LookupEntryEntity)
}

object StorageMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun toEntity(book: Book): BookEntity =
        BookEntity(
            id = book.id.value,
            title = book.title,
            author = book.author,
            sourceJson = json.encodeToString<BookSource>(book.source),
            chaptersJson = json.encodeToString<List<Chapter>>(book.chapters),
            currentChapterIndex = book.currentPosition.chapterIndex.value,
            currentCharacterOffset = book.currentPosition.characterOffset.value,
        )

    fun toDomain(entity: BookEntity): Book =
        Book(
            id = BookId(entity.id),
            title = entity.title,
            author = entity.author,
            source = json.decodeFromString<BookSource>(entity.sourceJson),
            chapters = json.decodeFromString<List<Chapter>>(entity.chaptersJson),
            currentPosition =
                ReadingPosition(
                    chapterIndex = ChapterIndex(entity.currentChapterIndex),
                    characterOffset = CharacterOffset(entity.currentCharacterOffset),
                ),
        )

    fun toEntity(entry: LookupEntry): LookupEntryEntity =
        LookupEntryEntity(
            id = entry.id.value,
            bookId = entry.bookId.value,
            bookTitle = entry.bookTitle,
            chapterIndex = entry.selection.chapterIndex.value,
            startOffset = entry.selection.startOffset.value,
            endOffset = entry.selection.endOffset.value,
            selectedText = entry.selection.selectedText,
            kind = entry.kind.name,
            explanationJson = json.encodeToString<QuickExplanation>(entry.explanation),
            followUpTurnsJson = json.encodeToString<List<FollowUpTurn>>(entry.followUpTurns),
            createdAtEpochMillis = entry.createdAtEpochMillis,
        )

    fun toDomain(entity: LookupEntryEntity): LookupEntry =
        LookupEntry(
            id = LookupId(entity.id),
            bookId = BookId(entity.bookId),
            bookTitle = entity.bookTitle,
            selection =
                TextSelection(
                    chapterIndex = ChapterIndex(entity.chapterIndex),
                    startOffset = CharacterOffset(entity.startOffset),
                    endOffset = CharacterOffset(entity.endOffset),
                    selectedText = entity.selectedText,
                ),
            kind = SelectionKind.valueOf(entity.kind),
            explanation = json.decodeFromString<QuickExplanation>(entity.explanationJson),
            followUpTurns = json.decodeFromString<List<FollowUpTurn>>(entity.followUpTurnsJson),
            createdAtEpochMillis = entity.createdAtEpochMillis,
        )
}
