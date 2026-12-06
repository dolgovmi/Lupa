package com.example.lupa.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lupa.core.error.AppError
import com.example.lupa.domain.model.BookDto
import com.example.lupa.domain.model.TranslationDto
import com.example.lupa.domain.model.TranslationKind
import com.example.lupa.domain.service.LibraryService
import com.example.lupa.domain.service.TranslationService
import com.example.lupa.domain.service.WordService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.zip.ZipFile

data class ReaderUiState(
    val book: BookDto? = null,
    val pages: List<String> = emptyList(),
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val bookBaseUrl: String = "",
    val isLoading: Boolean = false,
    val activeTranslation: Pair<TranslationDto, TranslationDto>? = null,
    val isTranslationLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ReaderViewModel(
    private val bookId: Long,
    private val libraryService: LibraryService,
    private val translationService: TranslationService,
    private val wordService: WordService
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState(isLoading = true))
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    init {
        loadBook()
    }

    private fun loadBook() {
        viewModelScope.launch {
            try {
                val book = libraryService.getBook(bookId)
                val file = if (book != null) File(book.filePath) else null
                val (pages, baseUrl) = if (file != null) {
                    extractEpubPages(file)
                } else {
                    listOf("<h1>Книга не найдена</h1>") to ""
                }

                val savedPage = parsePageFromLocator(book?.lastLocator)
                val targetPage = savedPage.coerceIn(1, pages.size.coerceAtLeast(1))

                _uiState.update {
                    it.copy(
                        book = book,
                        pages = pages,
                        totalPages = pages.size.coerceAtLeast(1),
                        currentPage = targetPage,
                        bookBaseUrl = baseUrl,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage, isLoading = false) }
            }
        }
    }

    private fun parsePageFromLocator(locatorJson: String?): Int {
        if (locatorJson.isNullOrBlank()) return 1
        return try {
            val regex = Regex("\"page\"\\s*:\\s*(\\d+)")
            val match = regex.find(locatorJson)
            match?.groupValues?.get(1)?.toInt()?.coerceAtLeast(1) ?: 1
        } catch (_: Exception) {
            1
        }
    }

    private fun extractEpubPages(file: File): Pair<List<String>, String> {
        val ext = file.extension.lowercase()
        try {
            if (ext == "epub") {
                val unzippedDir = File(file.parentFile, file.nameWithoutExtension + "_unzipped")
                if (!unzippedDir.exists()) {
                    unzipEpub(file, unzippedDir)
                }

                val htmlFiles = unzippedDir.walkTopDown().filter {
                    it.extension.lowercase() in listOf("html", "xhtml", "htm")
                }.sortedBy { it.name }.toList()

                if (htmlFiles.isNotEmpty()) {
                    val allHtml = htmlFiles.joinToString("\n") { it.readText(Charsets.UTF_8) }
                    val baseUrl = "file://" + htmlFiles.first().parentFile?.absolutePath + "/"
                    val pages = paginateHtmlContent(allHtml)
                    return pages to baseUrl
                }
            }
        } catch (_: Exception) {}

        // Fallback for txt files
        return try {
            val text = file.readText(Charsets.UTF_8)
            val rawParagraphs = text.split(Regex("\n\\s*\n"))
            val formattedParagraphs = rawParagraphs.map { p ->
                val cleaned = p.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                if (cleaned.isNotEmpty()) "<p>$cleaned</p>" else ""
            }.filter { it.isNotEmpty() }

            val allHtml = formattedParagraphs.joinToString("\n")
            val pages = paginateHtmlContent(allHtml)
            pages to ("file://" + file.parent + "/")
        } catch (_: Exception) {
            listOf("<p>Не удалось прочитать файл книги.</p>") to ("file://" + file.parent + "/")
        }
    }

    private fun paginateHtmlContent(html: String): List<String> {
        val regex = Regex("<p[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
        val matches = regex.findAll(html).map { it.groupValues[1] }.toList()
        if (matches.isEmpty()) {
            return listOf(html)
        }

        val allSentences = mutableListOf<String>()
        val sentenceRegex = Regex("(?<!\\b(Mr|Mrs|Ms|Dr|Prof|Sr|Jr|St|Vol|No)\\.)(?<=[.!?])\\s+")
        for (p in matches) {
            val sentences = p.split(sentenceRegex).map { it.trim() }.filter { it.isNotEmpty() }
            if (sentences.isEmpty()) {
                allSentences.add(p)
            } else {
                allSentences.addAll(sentences)
            }
        }

        if (allSentences.isEmpty()) return listOf(html)

        val pages = mutableListOf<String>()
        var currentPage = StringBuilder()
        var currentChars = 0

        for (s in allSentences) {
            val sentenceHtml = "<p>$s</p>\n"
            if (currentChars + sentenceHtml.length > 1000 && currentPage.isNotEmpty()) {
                pages.add(currentPage.toString())
                currentPage = StringBuilder()
                currentChars = 0
            }
            currentPage.append(sentenceHtml)
            currentChars += sentenceHtml.length
        }

        if (currentPage.isNotEmpty()) {
            pages.add(currentPage.toString())
        }
        return pages.ifEmpty { listOf(html) }
    }

    private fun unzipEpub(epubFile: File, outputDir: File) {
        if (outputDir.exists() && outputDir.list()?.isNotEmpty() == true) return
        outputDir.mkdirs()
        ZipFile(epubFile).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                val destFile = File(outputDir, entry.name)
                if (entry.isDirectory) {
                    destFile.mkdirs()
                } else {
                    destFile.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }

    fun nextPage() {
        _uiState.update { state ->
            val next = (state.currentPage + 1).coerceAtMost(state.totalPages)
            savePage(next)
            state.copy(currentPage = next)
        }
    }

    fun previousPage() {
        _uiState.update { state ->
            val prev = (state.currentPage - 1).coerceAtLeast(1)
            savePage(prev)
            state.copy(currentPage = prev)
        }
    }

    private fun savePage(page: Int) {
        viewModelScope.launch {
            try {
                libraryService.saveLocator(bookId, "{\"page\": $page}")
            } catch (_: Exception) {}
        }
    }

    fun onWordTapped(word: String, sentence: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTranslationLoading = true, errorMessage = null, successMessage = null) }
            try {
                val wordTranslation = translationService.translate(word, TranslationKind.WORD)
                val sentenceTranslation = translationService.translate(sentence, TranslationKind.SENTENCE)
                _uiState.update {
                    it.copy(
                        activeTranslation = wordTranslation to sentenceTranslation,
                        isTranslationLoading = false
                    )
                }
            } catch (e: AppError) {
                _uiState.update { it.copy(errorMessage = e.message, isTranslationLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage, isTranslationLoading = false) }
            }
        }
    }

    fun saveCurrentTranslation() {
        val translation = _uiState.value.activeTranslation ?: return
        val wordDto = translation.first
        val sentenceDto = translation.second

        viewModelScope.launch {
            try {
                wordService.save(
                    bookId = bookId,
                    word = wordDto.text,
                    translation = wordDto.translatedText,
                    sentence = sentenceDto.text,
                    sentenceTranslation = sentenceDto.translatedText
                )
                _uiState.update {
                    it.copy(
                        activeTranslation = null,
                        successMessage = "Слово успешно сохранено!"
                    )
                }
            } catch (e: AppError) {
                _uiState.update { it.copy(errorMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }
    }

    fun dismissTranslation() {
        _uiState.update { it.copy(activeTranslation = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
