package com.anastasia.core.model

import kotlinx.coroutines.flow.Flow

interface BookRepository {
    fun observeLibrary(): Flow<List<Book>>

    suspend fun getBook(bookId: BookId): Book?

    suspend fun saveBook(book: Book)

    suspend fun updatePosition(
        bookId: BookId,
        position: ReadingPosition,
    )
}

interface LookupRepository {
    fun observeAll(): Flow<List<LookupEntry>>

    fun observeForBook(bookId: BookId): Flow<List<LookupEntry>>

    suspend fun findCached(
        bookId: BookId,
        selection: TextSelection,
    ): LookupEntry?

    suspend fun save(entry: LookupEntry)

    suspend fun appendFollowUp(
        lookupId: LookupId,
        turn: FollowUpTurn,
    )
}
