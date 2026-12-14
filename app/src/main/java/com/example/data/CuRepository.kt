package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FirestoreProvider {
    @Volatile
    private var configuredDb: FirebaseFirestore? = null

    fun getDatabase(context: Context): FirebaseFirestore {
        return configuredDb ?: synchronized(this) {
            configuredDb ?: run {
                val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                .build()
                        )
                        .build()
                    db.firestoreSettings = settings
                } catch (_: IllegalStateException) {
                    // Settings already initialized on this instance
                }
                configuredDb = db
                db
            }
        }
    }
}

class CuRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(FirestoreProvider.getDatabase(context))

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun setNetworkEnabled(enabled: Boolean): Result<Unit> = try {
        if (enabled) db.enableNetwork().await() else db.disableNetwork().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- User Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots().map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
        )
    }

    suspend fun ensureProfileInitialized(
        displayName: String,
        department: String = "Computer Science & Engineering",
        batch: String = "2022-23",
        hall: String = "Non-Resident (Shuttle Commuter)"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val cleanName = displayName.trim().ifBlank { "CU Student" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "department" to department.take(80),
                    "batch" to batch.take(30),
                    "hall" to hall.take(60),
                    "dailyStudyGoalMinutes" to 180L,
                    "shuttleDirection" to "TO_CAMPUS",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        department: String,
        batch: String,
        hall: String,
        dailyStudyGoalMinutes: Long,
        shuttleDirection: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val validName = displayName.trim().ifBlank { "CU Student" }.take(80)
            val validGoal = dailyStudyGoalMinutes.coerceIn(30L, 720L)
            val validDir = if (shuttleDirection == "TO_CITY") "TO_CITY" else "TO_CAMPUS"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to validName,
                    "department" to department.trim().take(80),
                    "batch" to batch.trim().take(30),
                    "hall" to hall.trim().take(60),
                    "dailyStudyGoalMinutes" to validGoal,
                    "shuttleDirection" to validDir,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Routines ---

    fun observeRoutines(userId: String): Flow<List<RoutineItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            db.collection("users").document(userId).collection("routines")
                .orderBy("startTimeMinutes", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoutineItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun addRoutineItem(
        title: String,
        category: RoutineCategory,
        location: String,
        dayOfWeek: String,
        startTimeMinutes: Long,
        durationMinutes: Long,
        reminderEnabled: Boolean,
        notes: String
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            val docRef = db.collection("users").document(uid).collection("routines").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "location" to location.trim().take(100),
                "dayOfWeek" to dayOfWeek.take(10),
                "startTimeMinutes" to startTimeMinutes.coerceIn(0L, 1439L),
                "durationMinutes" to durationMinutes.coerceIn(5L, 480L),
                "completed" to false,
                "reminderEnabled" to reminderEnabled,
                "notes" to notes.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterRoutines(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val colRef = db.collection("users").document(uid).collection("routines")
            CuCampusData.starterRoutinePayloads(uid).forEach { item ->
                val docRef = colRef.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "title" to item.title,
                        "category" to item.category,
                        "location" to item.location,
                        "dayOfWeek" to item.dayOfWeek,
                        "startTimeMinutes" to item.startTimeMinutes,
                        "durationMinutes" to item.durationMinutes,
                        "completed" to false,
                        "reminderEnabled" to item.reminderEnabled,
                        "notes" to item.notes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutineCompleted(routineId: String, completed: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/$routineId"
        return try {
            val uid = requireUserId()
            require(routineId.isNotBlank())
            path = "users/$uid/routines/$routineId"
            db.document(path).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutineItem(routineId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/$routineId"
        return try {
            val uid = requireUserId()
            require(routineId.isNotBlank())
            path = "users/$uid/routines/$routineId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Exams ---

    fun observeExams(userId: String): Flow<List<ExamDeadline>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("exams")
                .orderBy("examDateMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamDeadline::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun addExam(
        courseCode: String,
        title: String,
        examDateMillis: Long,
        room: String,
        syllabusTopics: String,
        reminderEnabled: Boolean
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams"
        return try {
            val uid = requireUserId()
            val cleanCode = courseCode.trim().take(30)
            val cleanTitle = title.trim().take(120)
            require(cleanCode.isNotEmpty() && cleanTitle.isNotEmpty()) { "Course code and title are required" }
            val docRef = db.collection("users").document(uid).collection("exams").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "courseCode" to cleanCode,
                    "title" to cleanTitle,
                    "examDateMillis" to examDateMillis.coerceAtLeast(1L),
                    "room" to room.trim().take(80),
                    "syllabusTopics" to syllabusTopics.trim().take(500),
                    "progressPercent" to 0L,
                    "reminderEnabled" to reminderEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateExamProgress(examId: String, progressPercent: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val uid = requireUserId()
            require(examId.isNotBlank())
            path = "users/$uid/exams/$examId"
            db.document(path).update(
                mapOf(
                    "progressPercent" to progressPercent.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExam(examId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val uid = requireUserId()
            require(examId.isNotBlank())
            path = "users/$uid/exams/$examId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Study Notes (Exportable to PDF) ---

    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun saveNote(noteId: String?, title: String, courseTag: String, content: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) { "Title and note content cannot be empty" }
            val colRef = db.collection("users").document(uid).collection("notes")
            if (noteId.isNullOrBlank()) {
                val docRef = colRef.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "courseTag" to courseTag.trim().take(40),
                        "content" to cleanContent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = colRef.document(noteId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "courseTag" to courseTag.trim().take(40),
                        "content" to cleanContent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            path = "users/$uid/notes/$noteId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Study & Quiz Analytics Logs ---

    fun observeStudyLogs(userId: String): Flow<List<StudyLog>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("study_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun logStudyOrQuiz(
        logType: String,
        subject: String,
        durationMinutes: Long,
        scorePercent: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/study_logs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("study_logs").document()
            path = docRef.path
            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val validType = if (logType == "QUIZ_ATTEMPT") "QUIZ_ATTEMPT" else "STUDY_SESSION"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "logType" to validType,
                    "subject" to subject.trim().ifBlank { "General Study" }.take(80),
                    "durationMinutes" to durationMinutes.coerceIn(0L, 480L),
                    "scorePercent" to scorePercent.coerceIn(0L, 100L),
                    "dayKey" to dayKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Custom Quiz Questions ---

    fun observeCustomQuizzes(userId: String): Flow<List<QuizQuestion>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("quiz_questions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuizQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun addCustomQuizQuestion(
        subject: String,
        question: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctIndex: Int,
        explanation: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quiz_questions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("quiz_questions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subject" to subject.trim().ifBlank { "Custom" }.take(60),
                    "question" to question.trim().take(300),
                    "optionA" to optionA.trim().take(150),
                    "optionB" to optionB.trim().take(150),
                    "optionC" to optionC.trim().take(150),
                    "optionD" to optionD.trim().take(150),
                    "correctIndex" to correctIndex.coerceIn(0, 3).toLong(),
                    "explanation" to explanation.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Community Forum ---

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        requireUserId()
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("visibility", "CAMPUS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<CommunityComment>> = flow {
        requireUserId()
        require(postId.isNotBlank())
        emitAll(
            db.collection("community_posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "CAMPUS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
        )
    }

    suspend fun createCommunityPost(
        authorName: String,
        authorDept: String,
        tag: PostTag,
        title: String,
        body: String
    ): Result<Unit> {
        var path = "community_posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanBody = body.trim().take(1500)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and message are required" }
            val docRef = db.collection("community_posts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "CU Student" }.take(80),
                    "authorDept" to authorDept.trim().take(60),
                    "tag" to tag.name,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "visibility" to "CAMPUS",
                    "upvoteCount" to 0L,
                    "commentCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleUpvotePost(postId: String): Result<Unit> {
        var path = "community_posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank())
            val postRef = db.collection("community_posts").document(postId)
            val voteRef = postRef.collection("votes").document(uid)
            val voteSnap = voteRef.get().await()
            val batch = db.batch()
            if (voteSnap.exists()) {
                batch.delete(voteRef)
                batch.update(
                    postRef,
                    mapOf(
                        "upvoteCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    voteRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "upvoteCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, authorName: String, body: String): Result<Unit> {
        var path = "community_posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim().take(600)
            require(postId.isNotBlank() && cleanBody.isNotEmpty())
            val postRef = db.collection("community_posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "CU Student" }.take(80),
                    "body" to cleanBody,
                    "visibility" to "CAMPUS",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val path = "community_posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
