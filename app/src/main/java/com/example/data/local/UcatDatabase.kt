package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [QuizSession::class], version = 1, exportSchema = false)
abstract class UcatDatabase : RoomDatabase() {
    abstract val quizSessionDao: QuizSessionDao

    companion object {
        @Volatile
        private var INSTANCE: UcatDatabase? = null

        fun getDatabase(context: Context): UcatDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    UcatDatabase::class.java,
                    "ucat_prep_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
