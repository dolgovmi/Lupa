package com.example.lupa.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lupa.data.local.entity.WordContextEntity
import com.example.lupa.data.local.entity.WordEntity

@Dao
interface WordDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWord(word: WordEntity): Long

    @Query("SELECT * FROM words WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): WordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWordContext(context: WordContextEntity): Long

    @Query("SELECT COUNT(*) FROM words")
    suspend fun getWordCount(): Int

    @Query("SELECT * FROM words ORDER BY created_at DESC")
    suspend fun getAllWords(): List<WordEntity>

    @Query("SELECT * FROM word_contexts WHERE word_id = :wordId")
    suspend fun getContextsForWord(wordId: Long): List<WordContextEntity>

    @Query("SELECT COUNT(*) FROM word_contexts WHERE word_id = :wordId AND book_id = :bookId")
    suspend fun hasContextInBook(wordId: Long, bookId: Long): Int

    @Query("DELETE FROM words WHERE id = :wordId")
    suspend fun deleteWordById(wordId: Long)
}
