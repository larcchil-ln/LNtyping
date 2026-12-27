package com.example.data

import com.example.util.TextStats
import kotlinx.coroutines.flow.Flow

class DocumentRepository(
    private val dao: DocumentDao,
    private val quoteDao: QuoteDao,
) {
    val allDocuments: Flow<List<DocumentEntity>> = dao.observeAll()
    val favoriteDocuments: Flow<List<DocumentEntity>> = dao.observeFavorites()
    val allQuotes: Flow<List<QuoteEntity>> = quoteDao.observeAll()
    val favoriteQuotes: Flow<List<QuoteEntity>> = quoteDao.observeFavorites()

    fun searchDocuments(query: String): Flow<List<DocumentEntity>> =
        if (query.isBlank()) dao.observeAll() else dao.search(query.trim())

    fun recentDocuments(limit: Int = 10): Flow<List<DocumentEntity>> = dao.observeRecent(limit)

    suspend fun getById(id: Long): DocumentEntity? = dao.getById(id)

    suspend fun getMostRecent(): DocumentEntity? = dao.getMostRecent()

    suspend fun getAllSnapshot(): List<DocumentEntity> = dao.getAllSnapshot()

    suspend fun createDocument(
        title: String,
        content: String = "",
    ): DocumentEntity {
        val now = System.currentTimeMillis()
        val stats = TextStats.compute(content)
        val draft = DocumentEntity(
            title = title.ifBlank { "Untitled Draft" },
            content = content,
            createdAt = now,
            updatedAt = now,
            wordCount = stats.words,
            charCount = stats.characters,
            isFavorite = false,
        )
        val id = dao.insert(draft)
        return draft.copy(id = id)
    }

    suspend fun saveDocument(document: DocumentEntity) {
        val stats = TextStats.compute(document.content)
        dao.update(
            document.copy(
                updatedAt = System.currentTimeMillis(),
                wordCount = stats.words,
                charCount = stats.characters,
            ),
        )
    }

    suspend fun renameDocument(id: Long, newTitle: String) {
        val current = dao.getById(id) ?: return
        dao.update(
            current.copy(
                title = newTitle.trim().ifBlank { "Untitled Draft" },
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }

    suspend fun setTitleStyle(id: Long, style: String) {
        dao.setTitleStyle(id, style)
    }

    suspend fun deleteDocument(id: Long) {
        dao.deleteById(id)
    }

    suspend fun count(): Int = dao.count()

    suspend fun saveQuote(
        text: String,
        author: String = "",
        sourceDocumentId: Long? = null,
        sourceTitle: String = "",
        isFavorite: Boolean = true,
    ): QuoteEntity {
        val entity = QuoteEntity(
            text = text.trim(),
            author = author.trim(),
            sourceDocumentId = sourceDocumentId,
            sourceTitle = sourceTitle,
            isFavorite = isFavorite,
            createdAt = System.currentTimeMillis(),
        )
        val id = quoteDao.insert(entity)
        return entity.copy(id = id)
    }

    suspend fun deleteQuote(id: Long) {
        quoteDao.deleteById(id)
    }

    suspend fun getAllQuotesSnapshot(): List<QuoteEntity> = quoteDao.getAllSnapshot()

    suspend fun getFavoriteQuotesSnapshot(): List<QuoteEntity> = quoteDao.getFavoritesSnapshot()
}
