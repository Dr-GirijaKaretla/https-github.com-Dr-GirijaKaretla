package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizSessionDao {

    @Query("SELECT * FROM quiz_sessions WHERE dateString = :dateString")
    fun getSessionByDate(dateString: String): Flow<QuizSession?>

    @Query("SELECT * FROM quiz_sessions WHERE dateString = :dateString")
    suspend fun getSessionByDateSync(dateString: String): QuizSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSession(session: QuizSession)

    @Query("SELECT * FROM quiz_sessions ORDER BY dateString DESC")
    fun getAllSessions(): Flow<List<QuizSession>>

    @Query("DELETE FROM quiz_sessions WHERE dateString = :dateString")
    suspend fun deleteSessionByDate(dateString: String)
}
