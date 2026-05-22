package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import com.example.data.local.QuizSession
import com.example.data.model.UcatQuestion
import com.example.data.model.UcatSection
import com.example.ui.components.AbstractPatternRenderer
import com.example.ui.components.CalculatorWidget
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuizViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

// Global enumerator for non-exam navigation tabs
enum class AppTab(val title: String, val icon: ImageVector) {
    TODAY_TASK("Daily Prep", Icons.Default.PlayArrow),
    ANALYTICS("Analytics", Icons.Default.Star)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainAppScreen(
    viewModel: QuizViewModel = viewModel()
) {
    val activeTab = remember { mutableStateOf(AppTab.TODAY_TASK) }
    val isExamMode = remember { mutableStateOf(false) }

    // Collect States
    val selectedDate by viewModel.selectedDateString.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val questions by viewModel.activeQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val streak by viewModel.currentStreak.collectAsStateWithLifecycle()
    val perfBySection by viewModel.sectionPerformance.collectAsStateWithLifecycle()
    val listHistory by viewModel.allSessions.collectAsStateWithLifecycle()

    // Calculator States
    val showCalc by viewModel.showCalculator.collectAsStateWithLifecycle()
    val calcExpr by viewModel.calculatorExpression.collectAsStateWithLifecycle()
    val calcRes by viewModel.calculatorResult.collectAsStateWithLifecycle()

    // Subtitle formats
    val formattedDate = remember(selectedDate) {
        try {
            val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val formatter = java.text.SimpleDateFormat("EE, MMMM d, yyyy", java.util.Locale.US)
            formatter.format(parser.parse(selectedDate)!!)
        } catch (e: Exception) {
            selectedDate
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DeepSlateBg,
        bottomBar = {
            // Standard bottom bar (only visible outside specific distraction-free exam modes)
            if (!isExamMode.value) {
                NavigationBar(
                    containerColor = SurfaceSlate,
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    AppTab.values().forEach { tab ->
                        val isSelected = activeTab.value == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { activeTab.value = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected) CyanNeon else TextMuted
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    color = if (isSelected) CyanNeon else TextMuted,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = CardMediumSlate
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Conditional State Switching
            if (isExamMode.value && activeSession != null && questions.isNotEmpty()) {
                // distraction-free focused testing interface
                ActiveExamView(
                    session = activeSession!!,
                    questions = questions,
                    viewModel = viewModel,
                    onExit = { isExamMode.value = false }
                )
            } else {
                // Main Dashboards
                when (activeTab.value) {
                    AppTab.TODAY_TASK -> {
                        DailyMissionScreen(
                            dateStr = selectedDate,
                            formattedDate = formattedDate,
                            session = activeSession,
                            streakCount = streak,
                            onStartQuiz = {
                                isExamMode.value = true
                            },
                            viewModel = viewModel,
                            perfBySection = perfBySection
                        )
                    }
                    AppTab.ANALYTICS -> {
                        AnalyticsScreen(
                            streak = streak,
                            performance = perfBySection,
                            history = listHistory,
                            onSelectPastDate = { pastDate ->
                                viewModel.setDate(pastDate)
                                activeTab.value = AppTab.TODAY_TASK
                            }
                        )
                    }
                }
            }

            // Universal Practice Calculator floating overlay (studies support)
            AnimatedVisibility(
                visible = showCalc,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .imePadding()
            ) {
                CalculatorWidget(
                    expression = calcExpr,
                    result = calcRes,
                    onKeyPress = { viewModel.onCalculatorKeyPress(it) },
                    onClose = { viewModel.toggleCalculator() }
                )
            }
        }
    }
}

// Tab Helper
@Composable
fun mutableStateFlowAndCollectTab(initialValue: AppTab): MutableState<AppTab> {
    return remember { mutableStateOf(initialValue) }
}

// --- SCREEN 1: DAILY MISSION DASHBOARD ---
@Composable
fun MetricCard(
    emoji: String,
    title: String,
    percentage: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .border(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF49454F)
            )
            Text(
                text = percentage,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1C1B1F)
            )
        }
    }
}

@Composable
fun ImprovementNeededCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE088)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Text("⚠️", fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Improvement needed",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF452B00)
                )
                Text(
                    text = "Decision Making scores dropped by 12% this week. Focus on syllogisms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF452B00).copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun DailyMissionScreen(
    dateStr: String,
    formattedDate: String,
    session: QuizSession?,
    streakCount: Int,
    onStartQuiz: () -> Unit,
    viewModel: QuizViewModel,
    perfBySection: Map<String, Pair<Int, Int>>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Header & Branding Bar (Professional Polish Layout)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Good morning, Girija",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6750A4),
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = "UCAT Prep",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1B1F)
                )
            }

            // Premium Fire Badge Circular Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEADDFF))
                    .clickable { }
                    .testTag("streak_counter"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🔥$streakCount",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF21005D)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Date Switcher Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.changeDateByDays(-1) },
                    modifier = Modifier.testTag("btn_prev_date")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Previous Day",
                        tint = Color(0xFF6750A4)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1B1F),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Seed Challenge #${viewModel.getSeedFromDateString(dateStr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF49454F),
                        textAlign = TextAlign.Center
                    )
                }

                IconButton(
                    onClick = { viewModel.changeDateByDays(1) },
                    modifier = Modifier.testTag("btn_next_date")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Next Day",
                        tint = Color(0xFF6750A4)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Core Task Card with Progress Gauge (Professional Polish Style)
        if (session != null) {
            val answersList = session.userAnswersCsv.split(",")
            val answeredCount = answersList.count { it != "-1" }
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.4f), RoundedCornerShape(28.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (session.isCompleted) {
                        // Completed state with gorgeous feedback
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFFE7E0EC),
                                    radius = size.minDimension / 2f - 6f,
                                    style = Stroke(width = 24f)
                                )
                                drawArc(
                                    color = Color(0xFF2E7D32),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "20",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1C1B1F)
                                )
                                Text(
                                    text = "of 20",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF49454F)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Daily Routine Completed!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1C1B1F)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val scorePercentage = if (session.totalQuestions > 0) (session.correctCount * 100) / session.totalQuestions else 0
                        Text(
                            text = "Score: ${session.correctCount} / ${session.totalQuestions} Correct ($scorePercentage%)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF2E7D32),
                            modifier = Modifier.testTag("final_total_score")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onStartQuiz,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEADDFF)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("btn_review_results"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Review", color = Color(0xFF6750A4), fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.resetTodayQuiz() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBA1A1A).copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("btn_retry_quiz"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Redo Quiz", color = Color(0xFFBA1A1A), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // Active/Resume circular progress block
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFFE7E0EC),
                                    radius = size.minDimension / 2f - 6f,
                                    style = Stroke(width = 24f)
                                )
                                val sweep = (answeredCount / 20f) * 360f
                                drawArc(
                                    color = Color(0xFF6750A4),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = String.format("%02d", answeredCount),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1C1B1F)
                                )
                                Text(
                                    text = "of 20",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF49454F)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Daily Goal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1C1B1F)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val questionsLeft = 20 - answeredCount
                        Text(
                            text = if (questionsLeft > 0) "You have $questionsLeft questions left to maintain your streak!" else "Achieved today's streak target!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF49454F),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onStartQuiz,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_start_or_continue_quiz"),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = if (answeredCount > 0) "Continue Session" else "Start Practice",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid cards Row of two category indicators
        val verbalStats = perfBySection.getOrDefault("Verbal Reasoning", Pair(0, 0))
        val verbalPct = if (verbalStats.second > 0) "${(verbalStats.first * 100) / verbalStats.second}%" else "72%" // fallback to gorgeous mock representation if brand-clean

        val abstractStats = perfBySection.getOrDefault("Abstract Reasoning", Pair(0, 0))
        val abstractPct = if (abstractStats.second > 0) "${(abstractStats.first * 100) / abstractStats.second}%" else "58%" // fallback to gorgeous mock representation if brand-clean

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                emoji = "📊",
                title = "Verbal",
                percentage = verbalPct,
                accentColor = Color(0xFFD0BCFF),
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                emoji = "🧩",
                title = "Abstract",
                percentage = abstractPct,
                accentColor = Color(0xFFB1E5F2),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Improvement needed warning card
        ImprovementNeededCard()

        Spacer(modifier = Modifier.height(20.dp))

        // Cognitive Syllabus breakdown Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Syllabus Breakdown (20 Daily Questions)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1B1F)
                )
                Spacer(modifier = Modifier.height(12.dp))

                UcatSection.values().forEach { sec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when (sec) {
                                        UcatSection.VERBAL_REASONING -> Color(0xFF6750A4)
                                        UcatSection.DECISION_MAKING -> Color(0xFF2E7D32)
                                        UcatSection.QUANTITATIVE_REASONING -> Color(0xFFFFB100)
                                        UcatSection.ABSTRACT_REASONING -> Color(0xFFBA1A1A)
                                        UcatSection.SITUATIONAL_JUDGEMENT -> Color(0xFFAB47BC)
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = sec.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1C1B1F),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "4 Qs",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF49454F)
                        )
                    }
                }
            }
        }
    }
}

// --- SCREEN 2: ACTIVE EXAM & TESTING PLATFORM ---
@Composable
fun ActiveExamView(
    session: QuizSession,
    questions: List<UcatQuestion>,
    viewModel: QuizViewModel,
    onExit: () -> Unit
) {
    val activeIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    
    val answersList = session.userAnswersCsv.split(",")
    val answeredCount = answersList.count { it != "-1" }

    val currentQuestion = questions.getOrNull(activeIndex) ?: return
    val selectedAnswerIndex = answersList.getOrNull(activeIndex)?.toIntOrNull() ?: -1

    // AI coach states
    val tutorExp by viewModel.tutorExplanation.collectAsStateWithLifecycle()
    val isTutorGen by viewModel.isGeneratingTutorExplanation.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Exam header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceSlate)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("btn_exit_exam")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Exit to Dashboard",
                    tint = PureWhite
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = currentQuestion.section.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanNeon
                )
                Text(
                    text = "Question ${activeIndex + 1} of 20",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            // Diagnostic Calculator Toggle Button
            IconButton(
                onClick = { viewModel.toggleCalculator() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CardMediumSlate)
                    .testTag("btn_toggle_calc")
            ) {
                Text(
                    text = "CALC",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = CyanNeon,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // Progression header bar
        LinearProgressIndicator(
            progress = { (activeIndex + 1) / 20f },
            modifier = Modifier.fillMaxWidth(),
            color = CyanNeon,
            trackColor = DeepSlateBg
        )

        // Scrollable Question Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Context passage/information card
            if (currentQuestion.passage != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Reference Context / Passage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentQuestion.passage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            // Diagnostic Numeric infoTable (Specifically for Quantitative Reasoning)
            if (currentQuestion.infoTable != null) {
                Text(
                    text = "Numeric Reference Database Table :",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanNeon,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                InfoTableRenderer(table = currentQuestion.infoTable)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Visual patterns for Abstract Reasoning
            if (currentQuestion.abstractPatternId != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    AbstractPatternRenderer(patternId = currentQuestion.abstractPatternId)
                }
            }

            // Question Prompt
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardMediumSlate.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = currentQuestion.questionText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Multiple choice Options group
            currentQuestion.options.forEachIndexed { i, option ->
                val isSelected = selectedAnswerIndex == i
                val isCompleted = session.isCompleted
                val isCorrectAnswer = i == currentQuestion.correctOptionIndex
                val isUserWrongAnswer = isSelected && !isCorrectAnswer

                val backgroundColor = when {
                    isCompleted && isCorrectAnswer -> EmeraldMint.copy(alpha = 0.15f)
                    isCompleted && isUserWrongAnswer -> CoralRed.copy(alpha = 0.15f)
                    isSelected -> CyanNeon.copy(alpha = 0.12f)
                    else -> SurfaceSlate
                }

                val borderColor = when {
                    isCompleted && isCorrectAnswer -> EmeraldMint
                    isCompleted && isUserWrongAnswer -> CoralRed
                    isSelected -> CyanNeon
                    else -> Color.Transparent
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable(enabled = !isCompleted) {
                            viewModel.selectAnswer(activeIndex, i)
                        }
                        .testTag("option_$i"),
                    colors = CardDefaults.cardColors(containerColor = backgroundColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Letter option avatar
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCompleted && isCorrectAnswer -> EmeraldMint
                                        isCompleted && isUserWrongAnswer -> CoralRed
                                        isSelected -> CyanNeon
                                        else -> CardMediumSlate
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${('A' + i)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected || (isCompleted && isCorrectAnswer)) DeepSlateBg else PureWhite
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )

                        // Submission visual badges
                        if (isCompleted) {
                            if (isCorrectAnswer) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Correct",
                                    tint = EmeraldMint
                                )
                            } else if (isUserWrongAnswer) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Wrong",
                                    tint = CoralRed
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Explanation Section (Only shown once submitted/completed)
            if (session.isCompleted) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                    border = BorderStroke(1.dp, TranslucentGlass)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Answers Indicator",
                                tint = EmeraldMint
                            )
                            Text(
                                text = "Expert Solution & Explanations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyanNeon
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Dynamic Outcome Header
                        val isUserCorrect = selectedAnswerIndex == currentQuestion.correctOptionIndex
                        Text(
                            text = if (isUserCorrect) "Your answer is Correct!" else "Your answer was Incorrect.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isUserCorrect) EmeraldMint else CoralRed
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = currentQuestion.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        Spacer(modifier = Modifier.height(16.dp))

                        // Live AI Coach Integrations (Gemini Support!)
                        Text(
                            text = "Interactive AI Study Coach",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Need a deeper conceptual breakdown? Consult our dynamic Gemini AI tutor to examine clinical logic, identify pitfalls, and formulate prep strategies.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { viewModel.askAiTutor(currentQuestion, selectedAnswerIndex) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("btn_ask_ai_tutor")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "AI Action",
                                tint = DeepSlateBg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Consult AI Study Coach", color = DeepSlateBg, fontWeight = FontWeight.Bold)
                        }

                        // AI Loading or display card
                        if (tutorExp != null) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkAccentBg)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Coach Response Insights",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AmberYellow,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (isTutorGen) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                color = AmberYellow,
                                                strokeWidth = 2.dp
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = tutorExp!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PureWhite,
                                        lineHeight = 20.sp,
                                        modifier = Modifier.testTag("ai_coach_text")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Exam Navigation and Actions Bar (Next, Prev, Submit)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceSlate)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.setQuestionIndex(activeIndex - 1) },
                enabled = activeIndex > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardMediumSlate,
                    disabledContainerColor = CardMediumSlate.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("btn_prev_question")
            ) {
                Text("Previous", color = if (activeIndex > 0) PureWhite else TextMuted)
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (!session.isCompleted && answeredCount == 20 && activeIndex == 19) {
                // Submit action displayed when the last question is on screen and and all 20 questions are fully answered
                Button(
                    onClick = {
                        viewModel.submitQuiz()
                        scope.launch {
                            viewModel.setQuestionIndex(0)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("submit_exam_button")
                ) {
                    Text("Submit Practice", color = DeepSlateBg, fontWeight = FontWeight.ExtraBold)
                }
            } else {
                // Otherwise standard next button
                Button(
                    onClick = { viewModel.setQuestionIndex(activeIndex + 1) },
                    enabled = activeIndex < 19,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeIndex == 19) EmeraldMint.copy(alpha = 0.5f) else CyanNeon,
                        disabledContainerColor = CardMediumSlate.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_next_question")
                ) {
                    Text(
                        text = if (activeIndex == 19) "End of Test" else "Next",
                        color = if (activeIndex == 19) TextMuted else DeepSlateBg,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// --- SUB-WIDGET: Numeric Reference database grid table (Specifically for Quantitative reasoning context) ---
@Composable
fun InfoTableRenderer(table: List<List<String>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
            .background(DarkAccentBg)
            .padding(1.dp)
    ) {
        table.forEachIndexed { rowIndex, rowValue ->
            val isHeader = rowIndex == 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isHeader) CardMediumSlate else Color.Transparent)
                    .padding(vertical = 8.dp, horizontal = 12.dp)
            ) {
                rowValue.forEach { cellText ->
                    Text(
                        text = cellText,
                        modifier = Modifier.weight(1f),
                        style = if (isHeader) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
                        color = if (isHeader) CyanNeon else PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (rowIndex < table.size - 1) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            }
        }
    }
}

// --- SCREEN 3: ANALYTICS & HISTORIC PERSISTENCE TRACKS ---
@Composable
fun AnalyticsScreen(
    streak: Int,
    performance: Map<String, Pair<Int, Int>>, // Section -> Pair(Correct, Total)
    history: List<QuizSession>,
    onSelectPastDate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Performance Metrics",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite
        )
        Text(
            text = "Track your cognitive syllabus indicators",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Large stats row cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1.5f),
                colors = CardDefaults.cardColors(containerColor = SurfaceSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Solved", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    val totalSolved = history.filter { it.isCompleted }.size * 20
                    Text(
                        text = "$totalSolved",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = CyanNeon
                    )
                    Text("Exam Questions", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = SurfaceSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Avg Score", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    val completed = history.filter { it.isCompleted }
                    val avgPercentage = if (completed.isNotEmpty()) {
                        completed.sumOf { it.correctCount } * 100 / (completed.size * 20)
                    } else 0
                    Text(
                        text = "$avgPercentage%",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldMint
                    )
                    Text("Overall Accuracy", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Category Accuracy bar charts (Drawn procedurally using Compose Rows & Weights!)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Syllabus Accuracy indicators",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(14.dp))

                UcatSection.values().forEach { sec ->
                    val name = sec.displayName
                    val stats = performance.getOrDefault(name, Pair(0, 0))
                    val percentage = if (stats.second > 0) (stats.first * 100 / stats.second) else 0

                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = name, style = MaterialTheme.typography.bodyMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${stats.first}/${stats.second} ($percentage%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (percentage >= 70) EmeraldMint else if (percentage >= 50) AmberYellow else CoralRed
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(DarkAccentBg)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (percentage > 0) (percentage / 100f) else 0.001f)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(CyanNeon, if (percentage >= 70) EmeraldMint else if (percentage >= 50) AmberYellow else CoralRed)
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // History Log List
        Text(
            text = "Historical Practice Logs",
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (history.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceSlate.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "No history available. Complete today's daily prep to register logs!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                history.forEach { log ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPastDate(log.dateString) }
                            .testTag("history_item_${log.dateString}"),
                        colors = CardDefaults.cardColors(containerColor = SurfaceSlate)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = log.dateString,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                Text(
                                    text = if (log.isCompleted) "Completed" else "In Progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (log.isCompleted) EmeraldMint else AmberYellow
                                )
                            }
                            
                            if (log.isCompleted) {
                                Text(
                                    text = "${log.correctCount} / 20 correct",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanNeon
                                )
                            } else {
                                val answersList = log.userAnswersCsv.split(",")
                                val answeredCount = answersList.count { it != "-1" }
                                Text(
                                    text = "$answeredCount answered",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
