package com.anastasia.core.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.TextSelection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Database(
    entities = [BookEntity::class, LookupEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AnastasiaDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun lookupDao(): LookupDao

    companion object {
        fun create(context: Context): AnastasiaDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AnastasiaDatabase::class.java,
                "anastasia.db",
            ).build()
    }
}

class RoomBookRepository(
    private val bookDao: BookDao,
) : BookRepository {
    override fun observeLibrary(): Flow<List<Book>> =
        bookDao.observeAll().map { entities -> entities.map(StorageMapper::toDomain) }

    override suspend fun getBook(bookId: BookId): Book? = bookDao.getById(bookId.value)?.let(StorageMapper::toDomain)

    override suspend fun saveBook(book: Book) {
        bookDao.upsert(StorageMapper.toEntity(book))
    }

    override suspend fun updatePosition(
        bookId: BookId,
        position: ReadingPosition,
    ) {
        bookDao.updatePosition(
            bookId = bookId.value,
            chapterIndex = position.chapterIndex.value,
            characterOffset = position.characterOffset.value,
        )
    }
}

class RoomLookupRepository(
    private val lookupDao: LookupDao,
) : LookupRepository {
    override fun observeAll(): Flow<List<LookupEntry>> =
        lookupDao.observeAll().map { entities -> entities.map(StorageMapper::toDomain) }

    override fun observeForBook(bookId: BookId): Flow<List<LookupEntry>> =
        lookupDao.observeForBook(bookId.value).map { entities -> entities.map(StorageMapper::toDomain) }

    override suspend fun findCached(
        bookId: BookId,
        selection: TextSelection,
    ): LookupEntry? =
        lookupDao.findCached(
            bookId = bookId.value,
            chapterIndex = selection.chapterIndex.value,
            startOffset = selection.startOffset.value,
            endOffset = selection.endOffset.value,
        )?.let(StorageMapper::toDomain)

    override suspend fun save(entry: LookupEntry) {
        lookupDao.upsert(StorageMapper.toEntity(entry))
    }

    override suspend fun appendFollowUp(
        lookupId: LookupId,
        turn: FollowUpTurn,
    ) {
        val existing = lookupDao.getById(lookupId.value)?.let(StorageMapper::toDomain) ?: return
        val updated = existing.copy(followUpTurns = existing.followUpTurns + turn)
        lookupDao.upsert(StorageMapper.toEntity(updated))
    }
}
