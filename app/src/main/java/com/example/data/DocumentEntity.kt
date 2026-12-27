package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val isFavorite: Boolean = false,
    val titleStyle: String = "",
)

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val author: String = "",
    val sourceDocumentId: Long? = null,
    val sourceTitle: String = "",
    val isFavorite: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
