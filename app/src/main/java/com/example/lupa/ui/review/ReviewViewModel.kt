package com.example.lupa.ui.review

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lupa.domain.model.CardDto
import com.example.lupa.domain.service.ReviewService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class ReviewUiState(
    val dueCards: List<CardDto> = emptyList(),
    val currentIndex: Int = 0,
    val options: List<String> = emptyList(),
    val selectedAnswer: String? = null,
    val isAnswerCorrect: Boolean? = null,
    val isLoading: Boolean = true,
    val isFinished: Boolean = false
)

class ReviewViewModel(
    private val reviewService: ReviewService,
    context: Context
) : ViewModel(), TextToSpeech.OnInitListener {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
        loadDueCards()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
        }
    }

    fun speakWord(word: String) {
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    fun loadDueCards() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val cards = reviewService.getTodayCards()
            val options = generateOptions(cards, 0)
            _uiState.update {
                it.copy(
                    dueCards = cards,
                    currentIndex = 0,
                    options = options,
                    isLoading = false,
                    isFinished = cards.isEmpty(),
                    selectedAnswer = null,
                    isAnswerCorrect = null
                )
            }
        }
    }

    fun restartSession() {
        val currentCards = _uiState.value.dueCards
        if (currentCards.isNotEmpty()) {
            val options = generateOptions(currentCards, 0)
            _uiState.update {
                it.copy(
                    currentIndex = 0,
                    options = options,
                    selectedAnswer = null,
                    isAnswerCorrect = null,
                    isFinished = false
                )
            }
        } else {
            loadDueCards()
        }
    }

    private fun generateOptions(cards: List<CardDto>, index: Int): List<String> {
        if (cards.isEmpty() || index >= cards.size) return emptyList()
        val correct = cards[index].translation

        val fallbackDistractors = listOf(
            "потому что", "однако", "когда", "если", "между тем",
            "поэтому", "кроме того", "возможно", "разумеется", "на самом деле",
            "теперь", "тогда", "всегда", "никогда", "снова", "быстро"
        )

        val otherCards = cards.filter { it.translation != correct }.map { it.translation }
        val pool = (otherCards + fallbackDistractors).distinct().filter { it != correct }

        val wrongOptions = pool.shuffled().take(3)
        return (wrongOptions + correct).shuffled()
    }

    fun answerCard(answer: String) {
        val state = _uiState.value
        if (state.dueCards.isEmpty() || state.currentIndex >= state.dueCards.size) return
        val currentCard = state.dueCards[state.currentIndex]
        val isCorrect = answer.equals(currentCard.translation, ignoreCase = true)

        _uiState.update {
            it.copy(
                selectedAnswer = answer,
                isAnswerCorrect = isCorrect
            )
        }

        viewModelScope.launch {
            val quality = if (isCorrect) 5 else 1
            reviewService.gradeCard(currentCard.cardId, quality)
        }
    }

    fun nextCard() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.dueCards.size) {
            _uiState.update { it.copy(isFinished = true) }
        } else {
            val options = generateOptions(state.dueCards, nextIndex)
            _uiState.update {
                it.copy(
                    currentIndex = nextIndex,
                    options = options,
                    selectedAnswer = null,
                    isAnswerCorrect = null
                )
            }
        }
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
    }
}
