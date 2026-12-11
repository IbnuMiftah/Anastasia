package com.anastasia.app

import android.content.Context
import com.anastasia.core.ai.ExplanationEngine
import com.anastasia.core.ai.GeminiExplanationEngine
import com.anastasia.core.ai.LookupOrchestrator
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.reader.GutendexCatalogService
import com.anastasia.core.reader.PublicDomainCatalogService
import com.anastasia.core.reader.SpoilerSafeContextExtractor
import com.anastasia.core.storage.AnastasiaDatabase
import com.anastasia.core.storage.RoomBookRepository
import com.anastasia.core.storage.RoomLookupRepository
import java.util.UUID

class AppContainer(context: Context) {
    private val database: AnastasiaDatabase = AnastasiaDatabase.create(context)

    val bookRepository: BookRepository = RoomBookRepository(database.bookDao())
    val lookupRepository: LookupRepository = RoomLookupRepository(database.lookupDao())
    val catalogService: PublicDomainCatalogService = GutendexCatalogService()
    val explanationEngine: ExplanationEngine =
        GeminiExplanationEngine(apiKeyProvider = { BuildConfig.GEMINI_API_KEY })
    val lookupOrchestrator: LookupOrchestrator =
        LookupOrchestrator(
            contextExtractor = SpoilerSafeContextExtractor(),
            explanationEngine = explanationEngine,
            lookupRepository = lookupRepository,
            idGenerator = { LookupId(UUID.randomUUID().toString()) },
            clockEpochMillis = { System.currentTimeMillis() },
        )
}
