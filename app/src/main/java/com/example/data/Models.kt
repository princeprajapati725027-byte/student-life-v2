package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "princeprajapati725027@gmail.com"

enum class UserRole(val label: String, val subtitle: String) {
    STUDENT("Student", "Study, Diet, Sports, Community & Work"),
    COMPANY("Company", "Post Projects & Hire Student Talent"),
    ADVERTISER("Advertiser", "Promote Brands & Chat with Admin"),
    ADMIN("Admin", "Verify Payments, Ads, Chats & Payouts");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class OrderStatus(val label: String) {
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED_IN_PROGRESS("Payment Verified (In Progress)"),
    DELIVERED("Delivered"),
    REJECTED_REFUNDED("Rejected / Refunded");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_VERIFICATION
    }
}

enum class TxType(val label: String) {
    RECHARGE("Wallet Recharge"),
    PAYOUT("Project Payout"),
    AD_PAYMENT("Ad Payment"),
    WITHDRAWAL("Withdrawal"),
    TIMETABLE_ORDER("Timetable Order");

    companion object {
        fun fromRaw(raw: String?): TxType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECHARGE
    }
}

enum class TxStatus(val label: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    SUCCESSFUL("Successful"),
    FAILED("Failed"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): TxStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ApplicationStatus(val label: String) {
    APPLIED("Applied"),
    SHORTLISTED("Shortlisted"),
    ASSIGNED("Assigned"),
    COMPLETED("Completed"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ApplicationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: APPLIED
    }
}

enum class ProjectStatus(val label: String) {
    OPEN("Open"),
    ASSIGNED("Assigned"),
    COMPLETED("Completed"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): ProjectStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class AdStatus(val label: String) {
    PENDING("Pending Approval"),
    APPROVED("Approved (Live)"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): AdStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class SportEntryType(val label: String) {
    PR("Personal Record"),
    COMPETITION("Competition"),
    ACHIEVEMENT("Achievement");

    companion object {
        fun fromRaw(raw: String?): SportEntryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PR
    }
}

val ALL_BOARDS = listOf("CBSE", "ICSE", "State Board")
val ALL_TARGET_EXAMS = listOf("Board Exam", "JEE", "NEET", "NDA", "SSC", "Olympiad")
val ALL_SKILLS = listOf(
    "Writing", "Translation", "Graphic Design",
    "Video Editing", "Coding", "Data Entry", "Notes Creation"
)
val ALL_SPORTS = listOf(
    "Running", "Sprinting 100m", "Sprinting 200m", "Sprinting 400m",
    "Sprinting 1600m", "Athletics", "Kabaddi", "Cricket", "Football", "Other"
)
val COMMUNITY_TOPICS = listOf(
    "All", "Education", "School Fees", "Environment", "Economics",
    "History", "Science", "Technology", "Society", "Politics", "Sports"
)
val REPORT_REASONS = listOf("Spam", "Abusive Content", "Misinformation", "Inappropriate")
val AD_SECTIONS = listOf("Home Banner", "Study Section", "Community Feed", "Featured Placement")

data class PackageOption(
    val id: String = "",
    val name: String = "",
    val priceInr: Double = 0.0,
    val description: String = ""
)

val DEFAULT_TIMETABLE_PACKAGES = listOf(
    PackageOption("basic_weekly", "Basic Weekly Plan", 99.0, "7-day balanced school + self-study schedule"),
    PackageOption("exam_revision", "Exam Revision Plan", 199.0, "Focused Board/JEE/NEET revision & mock test calendar"),
    PackageOption("master_plan", "School + Coaching Master Plan", 299.0, "Full 30-day custom plan balancing coaching, sports & sleep")
)

val DEFAULT_AD_PACKAGES = listOf(
    PackageOption("home_banner", "Home Banner", 499.0, "High-visibility banner on Student Home screen (7 days)"),
    PackageOption("study_section", "Study Section", 349.0, "Targeted card inside Study Planner & Materials (7 days)"),
    PackageOption("community_feed", "Community Feed", 299.0, "Native sponsored post inside Student Community (7 days)"),
    PackageOption("featured_placement", "Featured Placement", 799.0, "Multi-section featured sponsor badge across the app (14 days)")
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val role: String = UserRole.STUDENT.name,
    val classLevel: Int = 10,
    val board: String = "CBSE",
    val schoolName: String = "",
    val city: String = "",
    val photoData: String = "",
    val bio: String = "",
    val skills: List<String> = emptyList(),
    val portfolioLinks: List<String> = emptyList(),
    val companyName: String = "",
    val companyVerified: Boolean = false,
    val businessName: String = "",
    val emailVerified: Boolean = false,
    val walletAvailable: Double = 0.0,
    val walletPending: Double = 0.0,
    val walletTotalEarned: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val subject: String = "",
    val notes: String = "",
    val source: String = "Self",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamCountdown(
    @DocumentId val id: String = "",
    val examName: String = "",
    val examDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "General",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyMaterial(
    @DocumentId val id: String = "",
    val classLevel: Int = 10,
    val subject: String = "",
    val title: String = "",
    val url: String = "",
    val board: String = "CBSE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DietPlan(
    @DocumentId val id: String = "",
    val title: String = "",
    val dailyBudgetInr: Int = 150,
    val foodPreference: String = "Vegetarian",
    val goal: String = "General Health",
    val restrictions: List<String> = emptyList(),
    val totalCalories: Int = 0,
    val totalProteinG: Int = 0,
    val totalCarbsG: Int = 0,
    val totalFatsG: Int = 0,
    val totalCostInr: Int = 0,
    val mealsSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SportsLog(
    @DocumentId val id: String = "",
    val entryType: String = SportEntryType.PR.name,
    val sport: String = "Running",
    val eventTitle: String = "",
    val metricValue: Double = 0.0,
    val metricUnit: String = "sec",
    val lowerIsBetter: Boolean = true,
    val dateLabel: String = "",
    val location: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentQrConfig(
    val upiId: String = "",
    val merchantName: String = "Student Life Platform",
    val qrImageData: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    val commissionPercent: Double = 10.0,
    val packagesJson: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val classLevel: Int = 10,
    val board: String = "CBSE",
    val schoolTimings: String = "",
    val coachingTimings: String = "",
    val weakSubjects: String = "",
    val strongSubjects: String = "",
    val targetExam: String = "Board Exam",
    val sportsSleepHours: String = "",
    val packageName: String = "",
    val amountInr: Double = 0.0,
    val utr: String = "",
    val screenshotData: String = "",
    val status: String = OrderStatus.PENDING_VERIFICATION.name,
    val deliveredSlots: List<String> = emptyList(),
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkProject(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val companyName: String = "",
    val companyVerified: Boolean = false,
    val title: String = "",
    val category: String = "Writing",
    val description: String = "",
    val requiredSkills: List<String> = emptyList(),
    val budgetInr: Double = 0.0,
    val deadline: String = "",
    val status: String = ProjectStatus.OPEN.name,
    val assignedStudentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkApplication(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val companyId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentSkills: List<String> = emptyList(),
    val pitch: String = "",
    val portfolioLink: String = "",
    val budgetInr: Double = 0.0,
    val status: String = ApplicationStatus.APPLIED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorClass: String = "",
    val title: String = "",
    val topic: String = "Education",
    val content: String = "",
    val imageData: String = "",
    val likedByUids: List<String> = emptyList(),
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val parentCommentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityReport(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postTitle: String = "",
    val reporterId: String = "",
    val reason: String = "Spam",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdCampaign(
    @DocumentId val id: String = "",
    val advertiserId: String = "",
    val advertiserName: String = "",
    val title: String = "",
    val description: String = "",
    val imageData: String = "",
    val targetSection: String = "Home Banner",
    val packageName: String = "",
    val amountInr: Double = 0.0,
    val utr: String = "",
    val screenshotData: String = "",
    val status: String = AdStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdThread(
    @DocumentId val id: String = "",
    val advertiserId: String = "",
    val advertiserName: String = "",
    val callApproved: Boolean = false,
    val lastMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderRole: String = "ADVERTISER",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = UserRole.STUDENT.name,
    val txType: String = TxType.RECHARGE.name,
    val amountInr: Double = 0.0,
    val commissionInr: Double = 0.0,
    val netAmountInr: Double = 0.0,
    val status: String = TxStatus.PENDING.name,
    val utr: String = "",
    val payoutDetails: String = "",
    val guardianConfirmed: Boolean = false,
    val description: String = "",
    val screenshotData: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Formats delivered slots stored in Firestore as "startTime|endTime|subject|notes".
 */
fun encodeTimetableSlot(start: String, end: String, subject: String, notes: String): String {
    return listOf(start, end, subject, notes).joinToString("|") { it.replace("|", "/") }
}

fun decodeTimetableSlot(encoded: String): TimetableSlot {
    val parts = encoded.split("|")
    return TimetableSlot(
        startTime = parts.getOrNull(0).orEmpty().ifBlank { "06:00 AM" },
        endTime = parts.getOrNull(1).orEmpty().ifBlank { "07:00 AM" },
        subject = parts.getOrNull(2).orEmpty().ifBlank { "Study" },
        notes = parts.getOrNull(3).orEmpty(),
        source = "Admin Custom Plan"
    )
}
