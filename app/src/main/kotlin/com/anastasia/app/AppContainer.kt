package com.anastasia.app

import android.content.Context
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.reader.GutendexCatalogService
import com.anastasia.core.reader.PublicDomainCatalogService
import com.anastasia.core.storage.AnastasiaDatabase
import com.anastasia.core.storage.RoomBookRepository
import com.anastasia.core.storage.RoomLookupRepository

class AppContainer(context: Context) {
    private val database: AnastasiaDatabase = AnastasiaDatabase.create(context)

    val bookRepository: BookRepository = RoomBookRepository(database.bookDao())
    val lookupRepository: LookupRepository = RoomLookupRepository(database.lookupDao())
    val catalogService: PublicDomainCatalogService = GutendexCatalogService()
}
