package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoutineCategory(val label: String) {
    CLASS("Class"),
    STUDY("Study"),
    MEAL("Meal"),
    EVENT("Campus Event"),
    SHUTTLE("Shuttle");

    companion object {
        fun fromRaw(raw: String): RoutineCategory =
            entries.firstOrNull { it.name == raw } ?: CLASS
    }
}

enum class PostTag(val label: String) {
    SHUTTLE("Shuttle Alert"),
    ACADEMICS("Academics"),
    EVENTS("Events"),
    DINING("Hall & Dining"),
    GENERAL("General");

    companion object {
        fun fromRaw(raw: String): PostTag =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "CU Student",
    val department: String = "Computer Science & Engineering",
    val batch: String = "2022-23",
    val hall: String = "Non-Resident",
    val dailyStudyGoalMinutes: Long = 180L,
    val shuttleDirection: String = "TO_CAMPUS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoutineItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = RoutineCategory.CLASS.name,
    val location: String = "",
    val dayOfWeek: String = "DAILY",
    val startTimeMinutes: Long = 540L,
    val durationMinutes: Long = 60L,
    val completed: Boolean = false,
    val reminderEnabled: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: RoutineCategory get() = RoutineCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class ExamDeadline(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseCode: String = "",
    val title: String = "",
    val examDateMillis: Long = 0L,
    val room: String = "",
    val syllabusTopics: String = "",
    val progressPercent: Long = 0L,
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val courseTag: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val logType: String = "STUDY_SESSION",
    val subject: String = "",
    val durationMinutes: Long = 0L,
    val scorePercent: Long = 0L,
    val dayKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val question: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctIndex: Long = 0L,
    val explanation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorDept: String = "",
    val tag: String = PostTag.GENERAL.name,
    val title: String = "",
    val body: String = "",
    val visibility: String = "CAMPUS",
    val upvoteCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tagEnum: PostTag get() = PostTag.fromRaw(tag)
}

@Keep
@IgnoreExtraProperties
data class CommunityComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val body: String = "",
    val visibility: String = "CAMPUS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityVote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
