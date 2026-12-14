package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.BuiltInQuizQuestion
import com.example.data.CuCampusData
import com.example.data.ExamDeadline
import com.example.data.QuizQuestion
import com.example.data.StudyNote
import com.example.ui.components.EmptyFeatureCard
import com.example.util.CalendarExporter
import com.example.util.PdfNoteExporter
import com.example.util.ReminderManager
import com.example.viewmodel.StudyTimerState
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    timerState: StudyTimerState,
    examsState: UiState<List<ExamDeadline>>,
    notesState: UiState<List<StudyNote>>,
    customQuizzesState: UiState<List<QuizQuestion>>,
    onSetTimer: (Int, String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onCompleteTimerNow: () -> Unit,
    onAddExam: (courseCode: String, title: String, examDateMillis: Long, room: String, syllabus: String, reminder: Boolean) -> Unit,
    onUpdateExamProgress: (String, Long) -> Unit,
    onDeleteExam: (String) -> Unit,
    onSaveNote: (noteId: String?, title: String, courseTag: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onLogQuizScore: (subject: String, scorePercent: Long) -> Unit,
    onAddCustomQuiz: (subject: String, question: String, optA: String, optB: String, optC: String, optD: String, correctIdx: Int, explanation: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Focus", "Exams", "Quizzes", "PDF Notes")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.widthIn(max = 920.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("study_tab_$idx")
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> FocusTimerSection(
                    timerState = timerState,
                    onSetTimer = onSetTimer,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onCompleteTimerNow = onCompleteTimerNow
                )
                1 -> ExamsSection(
                    examsState = examsState,
                    onAddExam = onAddExam,
                    onUpdateProgress = onUpdateExamProgress,
                    onDeleteExam = onDeleteExam,
                    onShowMessage = onShowMessage
                )
                2 -> QuizzesSection(
                    customQuizzesState = customQuizzesState,
                    onLogQuizScore = onLogQuizScore,
                    onAddCustomQuiz = onAddCustomQuiz
                )
                3 -> PdfNotesSection(
                    notesState = notesState,
                    onSaveNote = onSaveNote,
                    onDeleteNote = onDeleteNote,
                    onShowMessage = onShowMessage
                )
            }
        }
    }
}

@Composable
private fun FocusTimerSection(
    timerState: StudyTimerState,
    onSetTimer: (Int, String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onCompleteTimerNow: () -> Unit
) {
    var subjectInput by remember(timerState.subject) { mutableStateOf(timerState.subject) }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = MaterialTheme.colorScheme.primary
    val progress = if (timerState.totalSeconds > 0) {
        timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
    } else 1f
    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_study_night_1797267206429),
                    contentDescription = "Night study session desk",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Deep Study Focus",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Completed sessions log automatically to your analytics",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(190.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 14.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = progressColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (timerState.running) "FOCUSING" else "READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = subjectInput,
                        onValueChange = { subjectInput = it },
                        label = { Text("Study Subject / Course") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(15, 25, 45, 60).forEach { preset ->
                            FilterChip(
                                selected = timerState.totalSeconds == preset * 60,
                                onClick = { onSetTimer(preset, subjectInput.ifBlank { "General Study" }) },
                                label = { Text("${preset}m") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onToggleTimer,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("study_timer_toggle")
                        ) {
                            Icon(
                                imageVector = if (timerState.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (timerState.running) "Pause" else "Start")
                        }
                        OutlinedButton(
                            onClick = onResetTimer,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset")
                        }
                        OutlinedButton(
                            onClick = onCompleteTimerNow,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Log now")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamsSection(
    examsState: UiState<List<ExamDeadline>>,
    onAddExam: (String, String, Long, String, String, Boolean) -> Unit,
    onUpdateProgress: (String, Long) -> Unit,
    onDeleteExam: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddExam by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Upcoming Exams & Deadlines", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { showAddExam = true },
                    modifier = Modifier.testTag("add_exam_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Exam")
                }
            }
        }

        when (examsState) {
            is UiState.Loading -> {}
            is UiState.Error -> {
                item {
                    EmptyFeatureCard(Icons.Default.School, "Error loading exams", examsState.message)
                }
            }
            is UiState.Success -> {
                val exams = examsState.data
                if (exams.isEmpty()) {
                    item {
                        EmptyFeatureCard(
                            icon = Icons.Default.School,
                            title = "No Exams Scheduled",
                            subtitle = "Track midterms, finals, syllabus readiness, and set reminder notifications."
                        )
                    }
                } else {
                    items(exams, key = { it.id }) { exam ->
                        val daysLeft = ((exam.examDateMillis - System.currentTimeMillis()) / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(0L)
                        val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(exam.examDateMillis))

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = exam.courseCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "$daysLeft days left • $dateLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (exam.room.isNotBlank()) {
                                    Text("Room: ${exam.room}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (exam.syllabusTopics.isNotBlank()) {
                                    Text("Syllabus: ${exam.syllabusTopics}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Syllabus Readiness: ${exam.progressPercent}%",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = exam.progressPercent.toFloat(),
                                    onValueChange = {},
                                    onValueChangeFinished = { },
                                    valueRange = 0f..100f,
                                    enabled = false
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(25L, 50L, 75L, 100L).forEach { pct ->
                                        FilterChip(
                                            selected = exam.progressPercent == pct,
                                            onClick = { onUpdateProgress(exam.id, pct) },
                                            label = { Text("$pct%") }
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        ReminderManager.scheduleExamReminder(
                                            context = context,
                                            uniqueKey = "exam_${exam.id}",
                                            title = "Upcoming Exam: ${exam.courseCode}",
                                            message = "${exam.title} at ${exam.room.ifBlank { "CU Campus" }}",
                                            examDateMillis = exam.examDateMillis
                                        )
                                        onShowMessage("Exam alert scheduled")
                                    }) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = "Exam Reminder")
                                    }
                                    IconButton(onClick = {
                                        CalendarExporter.addExamToGoogleCalendar(context, exam)
                                    }) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = "Add to Google Calendar")
                                    }
                                    IconButton(onClick = { onDeleteExam(exam.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete exam", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExam) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var room by remember { mutableStateOf("") }
        var syllabus by remember { mutableStateOf("") }
        var daysAhead by remember { mutableIntStateOf(7) }

        AlertDialog(
            onDismissRequest = { showAddExam = false },
            title = { Text("Add Exam Deadline") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Course Code (e.g. CSE-311)") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title (e.g. Algorithms Final)") }, singleLine = true)
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room / Hall") }, singleLine = true)
                    OutlinedTextField(value = syllabus, onValueChange = { syllabus = it }, label = { Text("Syllabus Topics") }, maxLines = 2)
                    Text("Days from today: $daysAhead days", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = daysAhead.toFloat(),
                        onValueChange = { daysAhead = it.toInt().coerceIn(1, 90) },
                        valueRange = 1f..60f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val examMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(daysAhead.toLong())
                        onAddExam(code, title, examMillis, room, syllabus, true)
                        showAddExam = false
                    },
                    enabled = code.isNotBlank() && title.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddExam = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuizzesSection(
    customQuizzesState: UiState<List<QuizQuestion>>,
    onLogQuizScore: (String, Long) -> Unit,
    onAddCustomQuiz: (String, String, String, String, String, String, Int, String) -> Unit
) {
    val customQuestions = (customQuizzesState as? UiState.Success)?.data.orEmpty().map {
        BuiltInQuizQuestion(
            id = it.id,
            subject = it.subject,
            question = it.question,
            options = listOf(it.optionA, it.optionB, it.optionC, it.optionD),
            correctIndex = it.correctIndex.toInt(),
            explanation = it.explanation
        )
    }
    val allQuestions = remember(customQuestions) { CuCampusData.builtInQuizzes + customQuestions }
    val subjects = remember(allQuestions) { listOf("All Subjects") + allQuestions.map { it.subject }.distinct() }

    var selectedSubject by remember { mutableStateOf("All Subjects") }
    val pool = remember(allQuestions, selectedSubject) {
        if (selectedSubject == "All Subjects") allQuestions else allQuestions.filter { it.subject == selectedSubject }
    }

    var currentIndex by remember(selectedSubject) { mutableIntStateOf(0) }
    var selectedOption by remember(selectedSubject, currentIndex) { mutableStateOf<Int?>(null) }
    var correctCount by remember(selectedSubject) { mutableIntStateOf(0) }
    var quizFinished by remember(selectedSubject) { mutableStateOf(false) }
    var showAddQuestion by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Knowledge Retention Quiz", style = MaterialTheme.typography.titleLarge)
                    Text("Test yourself across CU subjects or custom cards", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { showAddQuestion = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Create")
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjects.forEach { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj) }
                    )
                }
            }
        }

        if (pool.isEmpty()) {
            item {
                EmptyFeatureCard(Icons.Default.Quiz, "No questions in this subject", "Add a custom quiz question to get started.")
            }
        } else if (quizFinished) {
            val pct = ((correctCount.toFloat() / pool.size) * 100).toInt()
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Quiz Completed!", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$correctCount / ${pool.size} Correct ($pct%)",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = {
                            currentIndex = 0
                            selectedOption = null
                            correctCount = 0
                            quizFinished = false
                        }) {
                            Text("Retake Quiz")
                        }
                    }
                }
            }
        } else {
            val q = pool[currentIndex.coerceIn(0, pool.lastIndex)]
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(q.subject, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("Question ${currentIndex + 1} of ${pool.size}", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(q.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(14.dp))

                        q.options.forEachIndexed { idx, optionText ->
                            val isAnswered = selectedOption != null
                            val isCorrect = idx == q.correctIndex
                            val isChosen = idx == selectedOption

                            val cardBg = when {
                                !isAnswered -> MaterialTheme.colorScheme.surfaceContainerHigh
                                isCorrect -> MaterialTheme.colorScheme.primaryContainer
                                isChosen -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            }

                            Card(
                                onClick = {
                                    if (selectedOption == null) {
                                        selectedOption = idx
                                        if (idx == q.correctIndex) correctCount++
                                    }
                                },
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${('A' + idx)}. $optionText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        if (selectedOption != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            if (q.explanation.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Button(
                                onClick = {
                                    if (currentIndex < pool.lastIndex) {
                                        currentIndex++
                                        selectedOption = null
                                    } else {
                                        quizFinished = true
                                        val pct = ((correctCount.toFloat() / pool.size) * 100).toLong()
                                        onLogQuizScore(selectedSubject, pct)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (currentIndex < pool.lastIndex) "Next Question" else "Finish & Save Score")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddQuestion) {
        var subj by remember { mutableStateOf("CSE") }
        var qText by remember { mutableStateOf("") }
        var optA by remember { mutableStateOf("") }
        var optB by remember { mutableStateOf("") }
        var optC by remember { mutableStateOf("") }
        var optD by remember { mutableStateOf("") }
        var correctIdx by remember { mutableIntStateOf(0) }
        var explanation by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddQuestion = false },
            title = { Text("Create Quiz Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subj, onValueChange = { subj = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("Question") }, maxLines = 2)
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true)
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true)
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true)
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { idx, lbl ->
                            FilterChip(
                                selected = correctIdx == idx,
                                onClick = { correctIdx = idx },
                                label = { Text("Ans: $lbl") }
                            )
                        }
                    }
                    OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation (optional)") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomQuiz(subj, qText, optA, optB, optC, optD, correctIdx, explanation)
                        showAddQuestion = false
                    },
                    enabled = qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank() && optC.isNotBlank() && optD.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddQuestion = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PdfNotesSection(
    notesState: UiState<List<StudyNote>>,
    onSaveNote: (String?, String, String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Study Notes & PDF Export", style = MaterialTheme.typography.titleLarge)
                    Text("Synced to cloud • Export any note as A4 PDF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        editingNote = null
                        showEditorDialog = true
                    },
                    modifier = Modifier.testTag("new_note_button")
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Note")
                }
            }
        }

        when (notesState) {
            is UiState.Loading -> {}
            is UiState.Error -> {
                item { EmptyFeatureCard(Icons.Default.MenuBook, "Error loading notes", notesState.message) }
            }
            is UiState.Success -> {
                val notes = notesState.data
                if (notes.isEmpty()) {
                    item {
                        EmptyFeatureCard(
                            icon = Icons.Default.PictureAsPdf,
                            title = "No Study Notes Yet",
                            subtitle = "Write lecture summaries or revision sheets and export them cleanly as formatted PDFs."
                        )
                    }
                } else {
                    items(notes, key = { it.id }) { note ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = note.courseTag.ifBlank { "GENERAL" },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingNote = note
                                            showEditorDialog = true
                                        }) {
                                            Icon(Icons.Default.EditNote, contentDescription = "Edit Note")
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Note", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        PdfNoteExporter.exportAndShareNote(context, note)
                                            .onFailure { onShowMessage("Failed to generate PDF: ${it.localizedMessage}") }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Export & Share as PDF")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        var title by remember(editingNote) { mutableStateOf(editingNote?.title ?: "") }
        var tag by remember(editingNote) { mutableStateOf(editingNote?.courseTag ?: "") }
        var content by remember(editingNote) { mutableStateOf(editingNote?.content ?: "") }

        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text(if (editingNote == null) "New Study Note" else "Edit Study Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note Title") }, singleLine = true)
                    OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Course Code / Tag") }, singleLine = true)
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Note Content") },
                        minLines = 5,
                        maxLines = 9
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(editingNote?.id, title, tag, content)
                        showEditorDialog = false
                    },
                    enabled = title.isNotBlank() && content.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditorDialog = false }) { Text("Cancel") } }
        )
    }
}
