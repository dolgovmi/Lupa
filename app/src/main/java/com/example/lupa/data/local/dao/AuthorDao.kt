package com.example.lupa.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lupa.data.local.entity.AuthorEntity

@Dao
interface AuthorDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(author: AuthorEntity): Long

    @Query("SELECT * FROM authors WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): AuthorEntity?

    @Query("DELETE FROM authors WHERE id NOT IN (SELECT DISTINCT author_id FROM book_authors)")
    suspend fun deleteOrphanAuthors()
}
