package com.example.lupa.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lupa.data.local.entity.BookAuthorCrossRef
import com.example.lupa.data.local.entity.BookEntity

@Dao
interface BookDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookAuthorCrossRef(crossRef: BookAuthorCrossRef)

    @Query("SELECT * FROM books ORDER BY added_at DESC")
    suspend fun getAllBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun getBookById(id: Long): BookEntity?

    @Query("SELECT COUNT(*) FROM books WHERE is_builtin = 0")
    suspend fun getUserBookCount(): Int

    @Query("UPDATE books SET last_locator = :locatorJson WHERE id = :bookId")
    suspend fun updateLastLocator(bookId: Long, locatorJson: String)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: Long)
}
