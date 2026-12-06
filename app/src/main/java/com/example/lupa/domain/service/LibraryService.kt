package com.example.lupa.domain.service

import android.net.Uri
import com.example.lupa.domain.model.BookDto

interface LibraryService {
    suspend fun addBook(uri: Uri): BookDto
    suspend fun listBooks(): List<BookDto>
    suspend fun deleteBook(bookId: Long)
    suspend fun saveLocator(bookId: Long, locatorJson: String)
    suspend fun getBook(bookId: Long): BookDto?
}
