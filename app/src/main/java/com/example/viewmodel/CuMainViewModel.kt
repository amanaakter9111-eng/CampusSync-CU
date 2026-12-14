package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityComment
import com.example.data.CommunityPost
import com.example.data.CuRepository
import com.example.data.ExamDeadline
import com.example.data.PostTag
import com.example.data.PreferencesRepository
import com.example.data.QuizQuestion
import com.example.data.RoutineCategory
import com.example.data.RoutineItem
import com.example.data.StudyLog
import com.example.data.StudyNote
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StudyTimerState(
    val subject: String = "Algorithms & Data Structures",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val running: Boolean = false
)

class CuMainViewModel(
    private val repository: CuRepository,
    private val preferencesRepository: PreferencesRepository,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _selectedPostIdForComments = MutableStateFlow<String?>(null)
    val selectedPostIdForComments: StateFlow<String?> = _selectedPostIdForComments.asStateFlow()

    private val _timerState = MutableStateFlow(StudyTimerState())
    val timerState: StateFlow<StudyTimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiStateFlow("profile")

    val routinesState: StateFlow<UiState<List<RoutineItem>>> =
        repository.observeRoutines(currentUserId)
            .toUiStateFlow("routines")

    val examsState: StateFlow<UiState<List<ExamDeadline>>> =
        repository.observeExams(currentUserId)
            .toUiStateFlow("exams")

    val notesState: StateFlow<UiState<List<StudyNote>>> =
        repository.observeNotes(currentUserId)
            .toUiStateFlow("notes")

    val studyLogsState: StateFlow<UiState<List<StudyLog>>> =
        repository.observeStudyLogs(currentUserId)
            .toUiStateFlow("study logs")

    val customQuizzesState: StateFlow<UiState<List<QuizQuestion>>> =
        repository.observeCustomQuizzes(currentUserId)
            .toUiStateFlow("custom quizzes")

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts()
            .toUiStateFlow("community posts")

    @Suppress("OPT_IN_USAGE")
    val postCommentsState: StateFlow<UiState<List<CommunityComment>>> =
        _selectedPostIdForComments
            .flatMapLatest { postId ->
                if (postId.isNullOrBlank()) flowOf(emptyList())
                else repository.observePostComments(postId)
            }
            .toUiStateFlow("post comments")

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ThemeMode.SYSTEM
    )

    val biometricLockEnabled: StateFlow<Boolean> = preferencesRepository.biometricLockEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    val offlineModeOnly: StateFlow<Boolean> = preferencesRepository.offlineModeOnly.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(initialDisplayName)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    // --- Routine Actions ---

    fun addRoutineItem(
        title: String,
        category: RoutineCategory,
        location: String,
        dayOfWeek: String,
        startTimeMinutes: Long,
        durationMinutes: Long,
        reminderEnabled: Boolean,
        notes: String,
        onAdded: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addRoutineItem(
                title = title,
                category = category,
                location = location,
                dayOfWeek = dayOfWeek,
                startTimeMinutes = startTimeMinutes,
                durationMinutes = durationMinutes,
                reminderEnabled = reminderEnabled,
                notes = notes
            ).onSuccess { id ->
                _snackbarMessages.tryEmit("Added \"$title\" to your CU routine")
                onAdded(id)
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Could not save routine item")
            }
        }
    }

    fun seedStarterRoutines() {
        viewModelScope.launch {
            repository.seedStarterRoutines()
                .onSuccess { _snackbarMessages.tryEmit("Starter CU daily routine loaded") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to seed routine") }
        }
    }

    fun toggleRoutineCompleted(routineId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleRoutineCompleted(routineId, completed)
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteRoutineItem(routineId: String) {
        viewModelScope.launch {
            repository.deleteRoutineItem(routineId)
                .onSuccess { _snackbarMessages.tryEmit("Routine item removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Exam Actions ---

    fun addExam(
        courseCode: String,
        title: String,
        examDateMillis: Long,
        room: String,
        syllabusTopics: String,
        reminderEnabled: Boolean,
        onAdded: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addExam(courseCode, title, examDateMillis, room, syllabusTopics, reminderEnabled)
                .onSuccess { id ->
                    _snackbarMessages.tryEmit("Exam $courseCode added")
                    onAdded(id)
                }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not add exam") }
        }
    }

    fun updateExamProgress(examId: String, progressPercent: Long) {
        viewModelScope.launch {
            repository.updateExamProgress(examId, progressPercent)
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to update progress") }
        }
    }

    fun deleteExam(examId: String) {
        viewModelScope.launch {
            repository.deleteExam(examId)
                .onSuccess { _snackbarMessages.tryEmit("Exam removed") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Notes Actions ---

    fun saveNote(noteId: String?, title: String, courseTag: String, content: String) {
        viewModelScope.launch {
            repository.saveNote(noteId, title, courseTag, content)
                .onSuccess { _snackbarMessages.tryEmit("Note saved & synced") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not save note") }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onSuccess { _snackbarMessages.tryEmit("Note deleted") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Study Timer & Quiz Logging ---

    fun setTimerDurationMinutes(minutes: Int, subject: String) {
        timerJob?.cancel()
        val secs = (minutes.coerceIn(5, 120)) * 60
        _timerState.value = StudyTimerState(
            subject = subject,
            totalSeconds = secs,
            remainingSeconds = secs,
            running = false
        )
    }

    fun toggleTimer() {
        val current = _timerState.value
        if (current.running) {
            timerJob?.cancel()
            _timerState.value = current.copy(running = false)
        } else {
            _timerState.value = current.copy(running = true)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.remainingSeconds > 0 && _timerState.value.running) {
                    delay(1000L)
                    val next = _timerState.value.remainingSeconds - 1
                    _timerState.value = _timerState.value.copy(remainingSeconds = next)
                }
                if (_timerState.value.remainingSeconds == 0 && _timerState.value.running) {
                    val finished = _timerState.value
                    _timerState.value = finished.copy(running = false, remainingSeconds = finished.totalSeconds)
                    val mins = (finished.totalSeconds / 60).toLong().coerceAtLeast(1L)
                    repository.logStudyOrQuiz("STUDY_SESSION", finished.subject, mins, 100L)
                    _snackbarMessages.tryEmit("Study session logged: $mins mins of ${finished.subject}!")
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val current = _timerState.value
        _timerState.value = current.copy(remainingSeconds = current.totalSeconds, running = false)
    }

    fun completeStudySessionNow() {
        timerJob?.cancel()
        val current = _timerState.value
        val elapsedMins = ((current.totalSeconds - current.remainingSeconds) / 60)
            .coerceAtLeast(5)
            .toLong()
        _timerState.value = current.copy(remainingSeconds = current.totalSeconds, running = false)
        viewModelScope.launch {
            repository.logStudyOrQuiz("STUDY_SESSION", current.subject, elapsedMins, 100L)
                .onSuccess { _snackbarMessages.tryEmit("Logged $elapsedMins min study session") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to log study session") }
        }
    }

    fun logQuizAttempt(subject: String, scorePercent: Long) {
        viewModelScope.launch {
            repository.logStudyOrQuiz("QUIZ_ATTEMPT", subject, 10L, scorePercent)
                .onSuccess { _snackbarMessages.tryEmit("Quiz score ($scorePercent%) saved to Analytics") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not save quiz score") }
        }
    }

    fun addCustomQuizQuestion(
        subject: String,
        question: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctIndex: Int,
        explanation: String
    ) {
        viewModelScope.launch {
            repository.addCustomQuizQuestion(subject, question, optionA, optionB, optionC, optionD, correctIndex, explanation)
                .onSuccess { _snackbarMessages.tryEmit("Custom quiz question added") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to save question") }
        }
    }

    // --- Community Forum ---

    fun selectPostForComments(postId: String?) {
        _selectedPostIdForComments.value = postId
    }

    fun createCommunityPost(authorName: String, authorDept: String, tag: PostTag, title: String, body: String) {
        viewModelScope.launch {
            repository.createCommunityPost(authorName, authorDept, tag, title, body)
                .onSuccess { _snackbarMessages.tryEmit("Posted to CU Community Forum") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to publish post") }
        }
    }

    fun toggleUpvotePost(postId: String) {
        viewModelScope.launch {
            repository.toggleUpvotePost(postId)
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not update upvote") }
        }
    }

    fun addComment(postId: String, authorName: String, body: String) {
        viewModelScope.launch {
            repository.addComment(postId, authorName, body)
                .onSuccess { _snackbarMessages.tryEmit("Reply posted") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not post reply") }
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess { _snackbarMessages.tryEmit("Post deleted") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not delete post") }
        }
    }

    // --- Profile & Preferences ---

    fun updateProfile(
        displayName: String,
        department: String,
        batch: String,
        hall: String,
        dailyStudyGoalMinutes: Long,
        shuttleDirection: String
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, department, batch, hall, dailyStudyGoalMinutes, shuttleDirection)
                .onSuccess { _snackbarMessages.tryEmit("Profile saved") }
                .onFailure { _snackbarMessages.tryEmit(it.localizedMessage ?: "Could not save profile") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricLockEnabled(enabled)
            _snackbarMessages.tryEmit(if (enabled) "Biometric app lock enabled" else "Biometric app lock disabled")
        }
    }

    fun setOfflineModeOnly(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setOfflineModeOnly(enabled)
            repository.setNetworkEnabled(!enabled)
            _snackbarMessages.tryEmit(
                if (enabled) "Offline Study Mode active (using local Firestore cache)"
                else "Cloud synchronization resumed"
            )
        }
    }

    fun applyOfflinePreferenceSilently(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNetworkEnabled(!enabled)
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private companion object {
        const val TAG = "CuMainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
