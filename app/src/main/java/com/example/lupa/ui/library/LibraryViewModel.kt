package com.example.lupa.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lupa.data.service.CatalogService
import com.example.lupa.domain.model.BookDto
import com.example.lupa.domain.model.CatalogBook
import com.example.lupa.domain.service.LibraryService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val books: List<BookDto> = emptyList(),
    val catalogBooks: List<CatalogBook> = emptyList(),
    val searchQuery: String = "",
    val catalogPage: Int = 1,
    val hasNextPage: Boolean = false,
    val hasPreviousPage: Boolean = false,
    val selectedTab: Int = 0, // 0: My Books, 1: Catalog
    val isLoading: Boolean = false,
    val isDownloading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class LibraryViewModel(
    private val libraryService: LibraryService,
    private val catalogService: CatalogService
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState(isLoading = true))
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        loadBooks()
        loadCatalog(1)
    }

    fun loadBooks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val books = libraryService.listBooks()
                _uiState.update { it.copy(books = books, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage, isLoading = false) }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun searchCatalog() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isLoading = true, catalogPage = 1) }
            try {
                val result = catalogService.searchCatalog(
                    query = state.searchQuery,
                    page = 1
                )
                _uiState.update {
                    it.copy(
                        catalogBooks = result.books,
                        hasNextPage = result.hasNext,
                        hasPreviousPage = result.hasPrevious,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage, isLoading = false) }
            }
        }
    }

    fun loadCatalog(page: Int = 1) {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isLoading = true, catalogPage = page) }
            try {
                val result = catalogService.searchCatalog(
                    query = state.searchQuery,
                    page = page
                )
                _uiState.update {
                    it.copy(
                        catalogBooks = result.books,
                        hasNextPage = result.hasNext,
                        hasPreviousPage = result.hasPrevious,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage, isLoading = false) }
            }
        }
    }

    fun nextCatalogPage() {
        if (_uiState.value.hasNextPage) {
            loadCatalog(_uiState.value.catalogPage + 1)
        }
    }

    fun previousCatalogPage() {
        if (_uiState.value.catalogPage > 1) {
            loadCatalog(_uiState.value.catalogPage - 1)
        }
    }

    fun selectTab(tabIndex: Int) {
        _uiState.update { it.copy(selectedTab = tabIndex) }
        if (tabIndex == 1 && _uiState.value.catalogBooks.isEmpty()) {
            loadCatalog(1)
        }
    }

    fun addBook(uri: Uri) {
        viewModelScope.launch {
            try {
                libraryService.addBook(uri)
                loadBooks()
                _uiState.update { it.copy(successMessage = "Книга успешно добавлена!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }
    }

    fun downloadCatalogBook(catalogBook: CatalogBook) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true, errorMessage = null) }
            try {
                val success = catalogService.downloadAndImportBook(catalogBook)
                if (success) {
                    loadBooks()
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            successMessage = "Книга «${catalogBook.title}» успешно скачана!",
                            selectedTab = 0 // Switch to My Books
                        )
                    }
                } else {
                    _uiState.update { it.copy(isDownloading = false, errorMessage = "Не удалось скачать книгу. Проверьте интернет-соединение.") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isDownloading = false, errorMessage = e.localizedMessage) }
            }
        }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch {
            try {
                libraryService.deleteBook(bookId)
                loadBooks()
                _uiState.update { it.copy(successMessage = "Книга удалена") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
