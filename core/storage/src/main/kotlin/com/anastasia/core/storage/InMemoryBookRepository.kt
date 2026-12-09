package com.anastasia.core.storage

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.ReadingPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class InMemoryBookRepository : BookRepository {
    private val books = MutableStateFlow<List<Book>>(emptyList())

    override fun observeLibrary(): Flow<List<Book>> = books

    override suspend fun getBook(bookId: BookId): Book? =
        books.value.firstOrNull { it.id == bookId }

    override suspend fun saveBook(book: Book) {
        val withoutExisting = books.value.filterNot { it.id == book.id }
        books.value = withoutExisting + book
    }

    override suspend fun updatePosition(
        bookId: BookId,
        position: ReadingPosition,
    ) {
        books.value =
            books.value.map { existing ->
                if (existing.id == bookId) existing.copy(currentPosition = position) else existing
            }
    }
}
