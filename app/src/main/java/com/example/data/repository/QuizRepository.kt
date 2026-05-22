package com.example.data.repository

import com.example.data.local.QuizSession
import com.example.data.local.QuizSessionDao
import com.example.data.model.UcatQuestion
import com.example.data.model.UcatQuestionPool
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class QuizRepository(private val quizSessionDao: QuizSessionDao) {

    // Obtain reactive flow of all sessions for history and streak analytics
    val allSessions: Flow<List<QuizSession>> = quizSessionDao.getAllSessions()

    // Formatter for calendar dates
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun getTodayDateString(): String {
        return dateFormatter.format(Date())
    }

    // Hash or convert date string to a deterministic day integer seed
    fun getSeedFromDateString(dateString: String): Int {
        return try {
            val parts = dateString.split("-")
            val year = parts[0].toIntOrNull() ?: 2026
            val month = parts[1].toIntOrNull() ?: 5
            val day = parts[2].toIntOrNull() ?: 22
            val calendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
            }
            calendar.get(Calendar.DAY_OF_YEAR)
        } catch (e: Exception) {
            System.currentTimeMillis().toInt()
        }
    }

    // Load or generate a daily 20-question session
    suspend fun getOrCreateSession(dateString: String): QuizSession {
        val existing = quizSessionDao.getSessionByDateSync(dateString)
        if (existing != null) {
            return existing
        }

        // Generate a fresh set of 20 questions for this specific day seed
        val seed = getSeedFromDateString(dateString)
        val questions = UcatQuestionPool.generateDailyQuiz(seed)
        val questionIdsCsv = questions.joinToString(",") { it.id }
        
        // Populate answers as -1 (unanswered) for all 20 questions
        val userAnswersCsv = List(20) { "-1" }.joinToString(",")

        val newSession = QuizSession(
            dateString = dateString,
            questionIdsCsv = questionIdsCsv,
            userAnswersCsv = userAnswersCsv,
            isCompleted = false,
            correctCount = 0,
            totalQuestions = 20,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        
        quizSessionDao.insertOrUpdateSession(newSession)
        return newSession
    }

    // Save user answer at specific index
    suspend fun saveAnswer(dateString: String, questionIndex: Int, selectedOptionIndex: Int) {
        val session = quizSessionDao.getSessionByDateSync(dateString) ?: return
        
        val answers = session.userAnswersCsv.split(",").toMutableList()
        if (questionIndex in 0 until answers.size) {
            answers[questionIndex] = selectedOptionIndex.toString()
        }
        
        val updatedSession = session.copy(
            userAnswersCsv = answers.joinToString(","),
            lastActiveTimestamp = System.currentTimeMillis()
        )
        quizSessionDao.insertOrUpdateSession(updatedSession)
    }

    // Reset today's progress if requested
    suspend fun resetSession(dateString: String) {
        quizSessionDao.deleteSessionByDate(dateString)
        getOrCreateSession(dateString)
    }

    // Submit and calculate score
    suspend fun submitSession(dateString: String): QuizSession {
        val session = quizSessionDao.getSessionByDateSync(dateString) ?: throw IllegalStateException("Session not found")
        
        val qIds = session.questionIdsCsv.split(",")
        val answers = session.userAnswersCsv.split(",")
        
        var correct = 0
        for (i in qIds.indices) {
            val question = UcatQuestionPool.getQuestionById(qIds[i])
            val userAnswerIndex = answers.getOrNull(i)?.toIntOrNull() ?: -1
            if (question != null && userAnswerIndex == question.correctOptionIndex) {
                correct++
            }
        }

        val completedSession = session.copy(
            isCompleted = true,
            correctCount = correct,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        quizSessionDao.insertOrUpdateSession(completedSession)
        return completedSession
    }

    // Calculate streaks from completed sessions
    fun calculateCurrentStreak(sessions: List<QuizSession>): Int {
        if (sessions.isEmpty()) return 0
        
        val completedDatesSet = sessions.filter { it.isCompleted }.map { it.dateString }.toSet()
        if (completedDatesSet.isEmpty()) return 0

        val calendar = Calendar.getInstance()
        val todayStr = dateFormatter.format(calendar.time)
        
        calendar.add(Calendar.DAY_OF_MONTH, -1)
        val yesterdayStr = dateFormatter.format(calendar.time)

        // Streak is only active if the user completed a quiz today or yesterday
        val hasCompletedTodayStr = completedDatesSet.contains(todayStr)
        val hasCompletedYesterdayStr = completedDatesSet.contains(yesterdayStr)
        
        if (!hasCompletedTodayStr && !hasCompletedYesterdayStr) {
            return 0
        }

        var streak = 0
        val checkCalendar = Calendar.getInstance()
        
        // Start checking from today if completed today, otherwise from yesterday
        if (!hasCompletedTodayStr) {
            checkCalendar.add(Calendar.DAY_OF_MONTH, -1)
        }

        while (true) {
            val dateToCheck = dateFormatter.format(checkCalendar.time)
            if (completedDatesSet.contains(dateToCheck)) {
                streak++
                checkCalendar.add(Calendar.DAY_OF_MONTH, -1)
            } else {
                break
            }
        }
        return streak
    }

    // Fetch full questions objects list for a session
    fun getQuestionsForSession(session: QuizSession): List<UcatQuestion> {
        val qIds = session.questionIdsCsv.split(",")
        return qIds.mapNotNull { UcatQuestionPool.getQuestionById(it) }
    }
}
