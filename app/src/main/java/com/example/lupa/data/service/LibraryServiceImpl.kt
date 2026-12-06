package com.example.lupa.data.service

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.lupa.core.config.AppConfig
import com.example.lupa.core.error.AppError
import com.example.lupa.core.error.ErrorCode
import com.example.lupa.data.local.AppDatabase
import com.example.lupa.data.local.entity.AuthorEntity
import com.example.lupa.data.local.entity.BookAuthorCrossRef
import com.example.lupa.data.local.entity.BookEntity
import com.example.lupa.domain.model.BookDto
import com.example.lupa.domain.service.LibraryService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class LibraryServiceImpl(
    private val context: Context,
    private val database: AppDatabase
) : LibraryService {

    private val bookDao = database.bookDao()
    private val authorDao = database.authorDao()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                copyBuiltinBooks()
            } catch (_: Exception) {}
        }
    }

    private suspend fun copyBuiltinBooks() {
        val existingBooks = bookDao.getAllBooks()
        if (existingBooks.isEmpty()) {
            val builtinBooks = listOf(
                Triple(
                    "Alice’s Adventures in Wonderland",
                    "Lewis Carroll",
                    "https://www.gutenberg.org/ebooks/11.epub.images"
                ),
                Triple(
                    "The Wonderful Wizard of Oz",
                    "L. Frank Baum",
                    "https://www.gutenberg.org/files/55/55-0.txt" // or epub
                    //"https://www.gutenberg.org/ebooks/55.epub.images"
                ),
                Triple(
                    "The Adventures of Sherlock Holmes",
                    "Arthur Conan Doyle",
                    "https://www.gutenberg.org/ebooks/1661.epub.images"
                )
            )

            database.withTransaction {
                for ((title, authorName, urlStr) in builtinBooks) {
                    val booksDir = File(context.filesDir, "books").apply { mkdirs() }
                    val file = File(booksDir, "${title.hashCode()}.epub")
                    if (!file.exists()) {
                        try {
                            val conn = URL(urlStr).openConnection() as HttpURLConnection
                            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                            conn.instanceFollowRedirects = true
                            conn.connect()
                            if (conn.responseCode in 200..299) {
                                conn.inputStream.use { input ->
                                    file.outputStream().use { output ->
                                        input.copyTo(output)
                                    }
                                }
                            }
                        } catch (_: Exception) {}
                    }

                    val bookId = bookDao.insertBook(
                        BookEntity(
                            title = title,
                            filePath = file.absolutePath,
                            isBuiltin = true
                        )
                    )
                    val authorId = authorDao.findByName(authorName)?.id ?: authorDao.insert(AuthorEntity(name = authorName))
                    bookDao.insertBookAuthorCrossRef(
                        BookAuthorCrossRef(bookId = bookId, authorId = authorId, position = 0)
                    )
                }
            }
        }
    }

    override suspend fun addBook(uri: Uri): BookDto = withContext(Dispatchers.IO) {
        val userBookCount = bookDao.getUserBookCount()
        if (userBookCount >= AppConfig.MAX_FREE_USER_BOOKS) {
            throw AppError(ErrorCode.E_LIMIT)
        }

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw AppError(ErrorCode.E_FILE, "Не удалось прочитать файл книги")

        val booksDir = File(context.filesDir, "books").apply { mkdirs() }
        val fileName = "book_${UUID.randomUUID()}.epub"
        val destFile = File(booksDir, fileName)

        try {
            destFile.outputStream().use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }
        } catch (e: Exception) {
            throw AppError(ErrorCode.E_FILE, "Ошибка при сохранении файла книги", e)
        }

        if (destFile.length() > 50L * 1024 * 1024) {
            destFile.delete()
            throw AppError(ErrorCode.E_FILE, "Размер книги превышает 50 МБ")
        }

        val title = destFile.nameWithoutExtension
        val authorNames = listOf("Unknown Author")

        val bookEntity = BookEntity(
            title = title,
            filePath = destFile.absolutePath,
            isBuiltin = false
        )

        val bookId = database.withTransaction {
            val bId = bookDao.insertBook(bookEntity)
            authorNames.forEachIndexed { index, authorName ->
                val author = authorDao.findByName(authorName)
                val authorId = author?.id ?: authorDao.insert(AuthorEntity(name = authorName))
                bookDao.insertBookAuthorCrossRef(
                    BookAuthorCrossRef(
                        bookId = bId,
                        authorId = authorId,
                        position = index
                    )
                )
            }
            bId
        }

        BookDto(
            id = bookId,
            title = title,
            authors = authorNames,
            filePath = destFile.absolutePath,
            isBuiltin = false,
            addedAt = bookEntity.addedAt,
            lastLocator = null
        )
    }

    override suspend fun listBooks(): List<BookDto> = withContext(Dispatchers.IO) {
        copyBuiltinBooks()
        val books = bookDao.getAllBooks()
        books.map { book ->
            BookDto(
                id = book.id,
                title = book.title,
                authors = emptyList(),
                filePath = book.filePath,
                isBuiltin = book.isBuiltin,
                addedAt = book.addedAt,
                lastLocator = book.lastLocator
            )
        }
    }

    override suspend fun deleteBook(bookId: Long) = withContext(Dispatchers.IO) {
        val book = bookDao.getBookById(bookId) ?: return@withContext
        try {
            File(book.filePath).delete()
        } catch (_: Exception) {}

        database.withTransaction {
            bookDao.deleteBookById(bookId)
            authorDao.deleteOrphanAuthors()
        }
    }

    override suspend fun saveLocator(bookId: Long, locatorJson: String) = withContext(Dispatchers.IO) {
        bookDao.updateLastLocator(bookId, locatorJson)
    }

    override suspend fun getBook(bookId: Long): BookDto? = withContext(Dispatchers.IO) {
        val book = bookDao.getBookById(bookId) ?: return@withContext null
        BookDto(
            id = book.id,
            title = book.title,
            authors = emptyList(),
            filePath = book.filePath,
            isBuiltin = book.isBuiltin,
            addedAt = book.addedAt,
            lastLocator = book.lastLocator
        )
    }
}
