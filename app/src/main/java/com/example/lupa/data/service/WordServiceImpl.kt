package com.example.lupa.data.service

import androidx.room.withTransaction
import com.example.lupa.core.config.AppConfig
import com.example.lupa.core.error.AppError
import com.example.lupa.core.error.ErrorCode
import com.example.lupa.data.local.AppDatabase
import com.example.lupa.data.local.entity.ReviewCardEntity
import com.example.lupa.data.local.entity.WordContextEntity
import com.example.lupa.data.local.entity.WordEntity
import com.example.lupa.domain.model.SavedWordDto
import com.example.lupa.domain.service.WordService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WordServiceImpl(
    private val database: AppDatabase
) : WordService {

    private val wordDao = database.wordDao()
    private val bookDao = database.bookDao()
    private val reviewCardDao = database.reviewCardDao()

    override suspend fun save(
        bookId: Long?,
        word: String,
        translation: String,
        sentence: String,
        sentenceTranslation: String
    ): SavedWordDto = withContext(Dispatchers.IO) {
        val trimmedWord = word.trim().lowercase()
        val trimmedTranslation = translation.trim()
        val trimmedSentence = sentence.trim()
        val trimmedSentenceTranslation = sentenceTranslation.trim()

        if (trimmedWord.isEmpty() || trimmedSentence.isEmpty()) {
            throw AppError(ErrorCode.E_VAL, "Слово и предложение не могут быть пустыми")
        }

        val totalWords = wordDao.getWordCount()
        val existingWord = wordDao.findByText(trimmedWord)

        if (existingWord == null && totalWords >= AppConfig.MAX_FREE_WORDS) {
            throw AppError(ErrorCode.E_LIMIT)
        }

        // Validate bookId exists in DB to prevent foreign key constraint failures for sample/mock book IDs
        val validBookId = if (bookId != null) {
            val book = bookDao.getBookById(bookId)
            if (book != null) bookId else null
        } else {
            null
        }

        if (existingWord != null && validBookId != null) {
            val hasContext = wordDao.hasContextInBook(existingWord.id, validBookId)
            if (hasContext > 0) {
                throw AppError(ErrorCode.E_DUP)
            }
        }

        var wordId: Long = 0

        database.withTransaction {
            val wId = existingWord?.id ?: wordDao.insertWord(
                WordEntity(
                    text = trimmedWord,
                    translation = trimmedTranslation
                )
            )
            wordId = wId

            val contextEntity = WordContextEntity(
                wordId = wId,
                bookId = validBookId,
                sentence = trimmedSentence,
                sentenceTranslation = trimmedSentenceTranslation
            )
            val cId = wordDao.insertWordContext(contextEntity)

            reviewCardDao.insertCard(
                ReviewCardEntity(
                    contextId = cId,
                    ease = AppConfig.SM2_DEFAULT_EASE,
                    intervalDays = 0,
                    repetitions = 0,
                    dueAt = System.currentTimeMillis()
                )
            )
        }

        SavedWordDto(
            id = wordId,
            word = trimmedWord,
            translation = trimmedTranslation,
            sentence = trimmedSentence,
            sentenceTranslation = trimmedSentenceTranslation,
            bookId = validBookId,
            createdAt = System.currentTimeMillis()
        )
    }

    override suspend fun listWords(): List<SavedWordDto> = withContext(Dispatchers.IO) {
        val words = wordDao.getAllWords()
        val result = mutableListOf<SavedWordDto>()
        for (word in words) {
            val contexts = wordDao.getContextsForWord(word.id)
            for (ctx in contexts) {
                result.add(
                    SavedWordDto(
                        id = word.id,
                        word = word.text,
                        translation = word.translation,
                        sentence = ctx.sentence,
                        sentenceTranslation = ctx.sentenceTranslation,
                        bookId = ctx.bookId,
                        createdAt = ctx.createdAt
                    )
                )
            }
        }
        result
    }

    override suspend fun deleteWord(wordId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            wordDao.deleteWordById(wordId)
        }
    }
}
