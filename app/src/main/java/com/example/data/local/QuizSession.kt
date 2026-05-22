package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_sessions")
data class QuizSession(
    @PrimaryKey
    val dateString: String,              // Format: "YYYY-MM-DD" (acts as unique key for the day)
    val questionIdsCsv: String,          // Comma-separated quiz question IDs, e.g. "VR-1,VR-4,DM-1..."
    val userAnswersCsv: String,          // Comma-separated chosen option indices, e.g. "0,-1,3,2..." (use -1 for unanswered)
    val isCompleted: Boolean = false,    // Has user completed/submitted today's 20 questions
    val correctCount: Int = 0,           // Total correct answers
    val totalQuestions: Int = 20,        // Total questions (always 20)
    val lastActiveTimestamp: Long = System.currentTimeMillis()
)
