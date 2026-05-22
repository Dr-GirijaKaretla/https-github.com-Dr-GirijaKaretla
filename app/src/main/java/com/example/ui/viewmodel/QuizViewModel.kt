package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.QuizSession
import com.example.data.local.UcatDatabase
import com.example.data.model.UcatQuestion
import com.example.data.api.GeminiTutorService
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val database = UcatDatabase.getDatabase(application)
    private val repository = QuizRepository(database.quizSessionDao)

    // Reactive streams from the database
    val allSessions: StateFlow<List<QuizSession>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently focused date string (Format: "YYYY-MM-DD")
    val selectedDateString = MutableStateFlow(repository.getTodayDateString())

    // Loaded active session
    val activeSession = MutableStateFlow<QuizSession?>(null)

    // The list of 20 questions chosen for the active session
    val activeQuestions = MutableStateFlow<List<UcatQuestion>>(emptyList())

    // Active focused question index (0 to 19)
    val currentQuestionIndex = MutableStateFlow(0)

    // AI Coach response states
    val tutorExplanation = MutableStateFlow<String?>(null)
    val isGeneratingTutorExplanation = MutableStateFlow(false)

    // Built-in Practice Calculator States
    val showCalculator = MutableStateFlow(false)
    val calculatorExpression = MutableStateFlow("")
    val calculatorResult = MutableStateFlow("0")

    private var sessionJob: Job? = null

    init {
        // Collect focused date changes, load session, and bind current questions
        viewModelScope.launch {
            selectedDateString.collect { dateStr ->
                try {
                    sessionJob?.cancel()
                    
                    // Triggers generation and persistence if not present
                    repository.getOrCreateSession(dateStr)

                    // Bind to reactive updates of today's session
                    sessionJob = viewModelScope.launch {
                        try {
                            database.quizSessionDao.getSessionByDate(dateStr).collect { session ->
                                activeSession.value = session
                                if (session != null) {
                                    activeQuestions.value = repository.getQuestionsForSession(session)
                                } else {
                                    activeQuestions.value = emptyList()
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("QuizViewModel", "Session collection failed", e)
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("QuizViewModel", "Failed to load/generate session for date: $dateStr", e)
                }
            }
        }
    }

    fun getSeedFromDateString(dateString: String): Int {
        return repository.getSeedFromDateString(dateString)
    }

    // Streaks derived dynamically from history
    val currentStreak: StateFlow<Int> = allSessions
        .map { repository.calculateCurrentStreak(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Correct counter by UCAT Section for analytics
    val sectionPerformance: StateFlow<Map<String, Pair<Int, Int>>> = allSessions.map { list ->
        val map = mutableMapOf<String, Pair<Int, Int>>() // Name -> Pair(Correct, Total)
        list.filter { it.isCompleted }.forEach { session ->
            val questions = repository.getQuestionsForSession(session)
            val answers = session.userAnswersCsv.split(",")
            questions.forEachIndexed { index, question ->
                val display = question.section.displayName
                val current = map.getOrDefault(display, Pair(0, 0))
                val answeredIndex = answers.getOrNull(index)?.toIntOrNull() ?: -1
                val isCorrect = answeredIndex == question.correctOptionIndex
                map[display] = Pair(
                    current.first + (if (isCorrect) 1 else 0),
                    current.second + 1
                )
            }
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Navigate Calendar dates
    fun changeDateByDays(days: Int) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        try {
            val date = sdf.parse(selectedDateString.value) ?: return
            val calendar = Calendar.getInstance().apply { time = date }
            calendar.add(Calendar.DAY_OF_YEAR, days)
            
            // Clean up navigation-related states
            currentQuestionIndex.value = 0
            tutorExplanation.value = null
            
            selectedDateString.value = sdf.format(calendar.time)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Set targeted date directly
    fun setDate(dateString: String) {
        currentQuestionIndex.value = 0
        tutorExplanation.value = null
        selectedDateString.value = dateString
    }

    // Select alternative question index
    fun setQuestionIndex(index: Int) {
        if (index in 0 until 20) {
            currentQuestionIndex.value = index
            tutorExplanation.value = null // clear explanation for new question
        }
    }

    // Log answer and persist in DB
    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        val dateStr = selectedDateString.value
        viewModelScope.launch {
            try {
                repository.saveAnswer(dateStr, questionIndex, optionIndex)
            } catch (e: Exception) {
                android.util.Log.e("QuizViewModel", "Failed to save answer", e)
            }
        }
    }

    // Restart/reset today's questions
    fun resetTodayQuiz() {
        val dateStr = selectedDateString.value
        viewModelScope.launch {
            try {
                currentQuestionIndex.value = 0
                tutorExplanation.value = null
                repository.resetSession(dateStr)
            } catch (e: Exception) {
                android.util.Log.e("QuizViewModel", "Failed to reset session", e)
            }
        }
    }

    // Finalize quiz and calculate score
    fun submitQuiz() {
        val dateStr = selectedDateString.value
        viewModelScope.launch {
            try {
                repository.submitSession(dateStr)
            } catch (e: Exception) {
                android.util.Log.e("QuizViewModel", "Failed to submit session", e)
            }
        }
    }

    // Request AI Tutoring breakdown via Gemini API
    fun askAiTutor(question: UcatQuestion, userAnswerIndex: Int) {
        val userAnswer = if (userAnswerIndex >= 0 && userAnswerIndex < question.options.size) {
            "${('A' + userAnswerIndex)}: ${question.options[userAnswerIndex]}"
        } else {
            "No answer provided"
        }
        val correctAnswer = "${('A' + question.correctOptionIndex)}: ${question.options[question.correctOptionIndex]}"

        isGeneratingTutorExplanation.value = true
        tutorExplanation.value = "Consulting your AI Study Coach... Please wait while notes are prepared."

        viewModelScope.launch {
            try {
                val result = GeminiTutorService.getExplanationOfQuestion(
                    category = question.section.displayName,
                    passage = question.passage,
                    question = question.questionText,
                    options = question.options,
                    userAnswer = userAnswer,
                    correctAnswer = correctAnswer
                )
                tutorExplanation.value = result
            } catch (e: Exception) {
                tutorExplanation.value = "AI Coach encountered an error: ${e.localizedMessage}"
            } finally {
                isGeneratingTutorExplanation.value = false
            }
        }
    }

    // --- Calculator Engine ---
    fun toggleCalculator() {
        showCalculator.value = !showCalculator.value
    }

    fun onCalculatorKeyPress(key: String) {
        val current = calculatorExpression.value
        when (key) {
            "C" -> {
                calculatorExpression.value = ""
                calculatorResult.value = "0"
            }
            "⌫" -> {
                if (current.isNotEmpty()) {
                    calculatorExpression.value = current.dropLast(1)
                }
            }
            "=" -> {
                evaluateCalculator()
            }
            else -> {
                calculatorExpression.value = current + key
            }
        }
    }

    private fun evaluateCalculator() {
        val expr = calculatorExpression.value
        if (expr.isEmpty()) {
            calculatorResult.value = "0"
            return
        }
        try {
            val result = evalExpression(expr.replace("×", "*").replace("÷", "/"))
            calculatorResult.value = if (result % 1.0 == 0.0) {
                result.toLong().toString()
            } else {
                String.format(Locale.US, "%.5f", result).trimEnd('0').trimEnd('.')
            }
        } catch (e: Exception) {
            calculatorResult.value = "Error"
        }
    }

    // Safe, non-eval based, robust string mathematical parsing engine
    private fun evalExpression(str: String): Double {
        return object : Any() {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < str.length) str[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    if (eat('+'.code)) x += parseTerm() // addition
                    else if (eat('-'.code)) x -= parseTerm() // subtraction
                    else return x
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    if (eat('*'.code)) x *= parseFactor() // multiplication
                    else if (eat('/'.code)) {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Divide by zero")
                        x /= divisor // division
                    } else return x
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor() // unary plus
                if (eat('-'.code)) return -parseFactor() // unary minus

                var x: Double
                val startPos = this.pos
                if (eat('('.code)) { // parentheses
                    x = parseExpression()
                    eat(')'.code)
                } else if (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) { // numbers
                    while (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) nextChar()
                    x = str.substring(startPos, this.pos).toDouble()
                } else {
                    throw RuntimeException("Unexpected: " + ch.toChar())
                }
                return x
            }
        }.parse()
    }
}
