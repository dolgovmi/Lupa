package com.example.lupa.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.lupa.data.local.dao.AuthorDao
import com.example.lupa.data.local.dao.BookDao
import com.example.lupa.data.local.dao.ReviewCardDao
import com.example.lupa.data.local.dao.SettingDao
import com.example.lupa.data.local.dao.WordDao
import com.example.lupa.data.local.entity.AuthorEntity
import com.example.lupa.data.local.entity.BookAuthorCrossRef
import com.example.lupa.data.local.entity.BookEntity
import com.example.lupa.data.local.entity.ReviewCardEntity
import com.example.lupa.data.local.entity.SettingEntity
import com.example.lupa.data.local.entity.WordContextEntity
import com.example.lupa.data.local.entity.WordEntity

@Database(
    entities = [
        AuthorEntity::class,
        BookEntity::class,
        BookAuthorCrossRef::class,
        WordEntity::class,
        WordContextEntity::class,
        ReviewCardEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun authorDao(): AuthorDao
    abstract fun bookDao(): BookDao
    abstract fun wordDao(): WordDao
    abstract fun reviewCardDao(): ReviewCardDao
    abstract fun settingDao(): SettingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lupa.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
