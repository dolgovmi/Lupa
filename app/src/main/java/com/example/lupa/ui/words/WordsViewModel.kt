package com.example.lupa.ui.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lupa.domain.model.SavedWordDto
import com.example.lupa.domain.service.WordService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WordsUiState(
    val words: List<SavedWordDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class WordsViewModel(
    private val wordService: WordService
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordsUiState(isLoading = true))
    val uiState: StateFlow<WordsUiState> = _uiState.asStateFlow()

    init {
        loadWords()
    }

    fun loadWords() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val list = wordService.listWords()
                _uiState.update { it.copy(words = list, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage, isLoading = false) }
            }
        }
    }

    fun deleteWord(wordId: Long) {
        viewModelScope.launch {
            try {
                wordService.deleteWord(wordId)
                loadWords()
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }
    }
}
