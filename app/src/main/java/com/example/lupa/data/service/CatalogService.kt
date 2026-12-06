package com.example.lupa.data.service

import androidx.room.withTransaction
import com.example.lupa.data.local.AppDatabase
import com.example.lupa.data.local.entity.AuthorEntity
import com.example.lupa.data.local.entity.BookAuthorCrossRef
import com.example.lupa.data.local.entity.BookEntity
import com.example.lupa.domain.model.CatalogBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

class CatalogService(
    private val context: android.content.Context,
    private val database: AppDatabase
) {
    private val bookDao = database.bookDao()
    private val authorDao = database.authorDao()

    data class CatalogResult(
        val books: List<CatalogBook>,
        val hasNext: Boolean,
        val hasPrevious: Boolean
    )

    suspend fun searchCatalog(query: String = "", topic: String = "", page: Int = 1): CatalogResult = withContext(Dispatchers.IO) {
        val books = mutableListOf<CatalogBook>()
        var hasNext = false
        var hasPrevious = false
        try {
            val sb = StringBuilder("https://gutendex.com/books/?page=$page")

            val effectiveSearch = when {
                query.isNotBlank() && topic.isNotBlank() -> "$query $topic"
                query.isNotBlank() -> query
                topic.isNotBlank() -> topic
                else -> ""
            }

            if (effectiveSearch.isNotBlank()) {
                sb.append("&search=").append(URLEncoder.encode(effectiveSearch, "UTF-8"))
            }

            val url = URL(sb.toString())
            val conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            conn.connectTimeout = 6000
            conn.readTimeout = 6000

            if (conn.responseCode in 200..299) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val root = JSONObject(jsonStr)
                hasNext = !root.optString("next", "null").let { it.isEmpty() || it == "null" }
                hasPrevious = !root.optString("previous", "null").let { it.isEmpty() || it == "null" }

                val results = root.optJSONArray("results")
                if (results != null) {
                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val id = item.optInt("id").toString()
                        val title = item.optString("title", "Unknown Title")

                        val authorsArray = item.optJSONArray("authors")
                        val authorName = if (authorsArray != null && authorsArray.length() > 0) {
                            authorsArray.optJSONObject(0)?.optString("name", "Unknown Author") ?: "Unknown Author"
                        } else {
                            "Unknown Author"
                        }

                        val formats = item.optJSONObject("formats")
                        val epubUrl = formats?.optString("application/epub+zip") ?: ""

                        if (epubUrl.isNotBlank()) {
                            books.add(
                                CatalogBook(
                                    id = id,
                                    title = title,
                                    author = authorName,
                                    description = "Project Gutenberg Ebook #$id",
                                    downloadUrl = epubUrl
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        CatalogResult(books, hasNext, hasPrevious)
    }

    suspend fun downloadAndImportBook(catalogBook: CatalogBook): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL(catalogBook.downloadUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            connection.instanceFollowRedirects = true
            connection.connect()

            if (connection.responseCode !in 200..299) {
                return@withContext false
            }

            val inputStream = connection.inputStream
            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val fileName = "catalog_${catalogBook.id}_${UUID.randomUUID()}.epub"
            val destFile = File(booksDir, fileName)

            destFile.outputStream().use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }

            database.withTransaction {
                val bookId = bookDao.insertBook(
                    BookEntity(
                        title = catalogBook.title,
                        filePath = destFile.absolutePath,
                        isBuiltin = false
                    )
                )
                val authorId = authorDao.findByName(catalogBook.author)?.id ?: authorDao.insert(AuthorEntity(name = catalogBook.author))
                bookDao.insertBookAuthorCrossRef(
                    BookAuthorCrossRef(bookId = bookId, authorId = authorId, position = 0)
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
