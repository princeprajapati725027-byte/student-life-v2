package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class Phase4Repository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.logErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Career Progress ---
    fun observeCareerProgress(userId: String): Flow<List<CareerProgress>> =
        db.collection("users").document(userId).collection("career_progress").snapshots()
            .map { snap ->
                snap.toObjects(CareerProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logErrors(OperationType.LIST, "users/$userId/career_progress", userId)

    suspend fun saveCareerProgress(trackId: String, completedSteps: List<String>, notes: String): Result<Unit> =
        runSafe(OperationType.WRITE, "users/career_progress/$trackId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("career_progress").document(trackId).set(
                mapOf(
                    "trackId" to trackId.take(60),
                    "completedSteps" to completedSteps.take(30),
                    "notes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Scholarships & Events ---
    fun observeScholarshipsEvents(userId: String): Flow<List<ScholarshipEvent>> =
        db.collection("scholarships_events").snapshots()
            .map { snap ->
                snap.toObjects(ScholarshipEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "scholarships_events", userId)

    suspend fun saveScholarshipEvent(item: ScholarshipEvent): Result<Unit> =
        runSafe(OperationType.WRITE, "scholarships_events") {
            requireUserId()
            val col = db.collection("scholarships_events")
            val ref = if (item.id.isNotBlank() && !item.id.startsWith("def_")) col.document(item.id) else col.document()
            val base = mutableMapOf<String, Any>(
                "title" to item.title.trim().take(160),
                "entryType" to if (item.entryType == "EVENT") "EVENT" else "SCHOLARSHIP",
                "eligibility" to item.eligibility.trim().take(300),
                "deadline" to item.deadline.trim().take(80),
                "amountOrPrize" to item.amountOrPrize.trim().take(100),
                "applyUrl" to item.applyUrl.trim().take(400),
                "description" to item.description.trim().take(800),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (item.id.isBlank() || item.id.startsWith("def_")) {
                base["createdAt"] = FieldValue.serverTimestamp()
                ref.set(base).await()
            } else {
                ref.update(base).await()
            }
        }

    suspend fun deleteScholarshipEvent(itemId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "scholarships_events/$itemId") {
            db.collection("scholarships_events").document(itemId).delete().await()
        }

    // --- Attendance Tracker ---
    fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> =
        db.collection("users").document(userId).collection("attendance").snapshots()
            .map { snap ->
                snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.subjectName.lowercase() }
            }
            .logErrors(OperationType.LIST, "users/$userId/attendance", userId)

    suspend fun addAttendanceSubject(subjectName: String): Result<Unit> =
        runSafe(OperationType.CREATE, "users/attendance") {
            val uid = requireUserId()
            require(subjectName.isNotBlank()) { "Subject name is required." }
            db.collection("users").document(uid).collection("attendance").document().set(
                mapOf(
                    "subjectName" to subjectName.trim().take(100),
                    "presentCount" to 0L,
                    "absentCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun markAttendance(recordId: String, present: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/attendance/$recordId") {
            val uid = requireUserId()
            val field = if (present) "presentCount" else "absentCount"
            db.collection("users").document(uid).collection("attendance").document(recordId).update(
                mapOf(
                    field to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteAttendanceSubject(recordId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/attendance/$recordId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("attendance").document(recordId).delete().await()
        }

    // --- Student Budget Tracker ---
    fun observeBudgetEntries(userId: String): Flow<List<BudgetEntry>> =
        db.collection("users").document(userId).collection("budget_entries").snapshots()
            .map { snap ->
                snap.toObjects(BudgetEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "users/$userId/budget_entries", userId)

    suspend fun addBudgetEntry(entry: BudgetEntry): Result<Unit> =
        runSafe(OperationType.CREATE, "users/budget_entries") {
            val uid = requireUserId()
            require(entry.title.isNotBlank() && entry.amountInr > 0) { "Enter a valid title and amount." }
            db.collection("users").document(uid).collection("budget_entries").document().set(
                mapOf(
                    "title" to entry.title.trim().take(120),
                    "category" to entry.category.take(50),
                    "entryType" to if (entry.entryType == "INCOME") "INCOME" else "EXPENSE",
                    "amountInr" to entry.amountInr,
                    "dateLabel" to entry.dateLabel.ifBlank { ImageHelper.formatShortDate(System.currentTimeMillis()) }.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteBudgetEntry(entryId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/budget_entries/$entryId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("budget_entries").document(entryId).delete().await()
        }

    // --- Language Learning Logs ---
    fun observeLanguageLogs(userId: String): Flow<List<LanguageLog>> =
        db.collection("users").document(userId).collection("language_logs").snapshots()
            .map { snap ->
                snap.toObjects(LanguageLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "users/$userId/language_logs", userId)

    suspend fun addLanguageLog(language: String, minutes: Long, dateLabel: String): Result<Unit> =
        runSafe(OperationType.CREATE, "users/language_logs") {
            val uid = requireUserId()
            require(minutes > 0) { "Enter at least 1 minute of practice." }
            db.collection("users").document(uid).collection("language_logs").document().set(
                mapOf(
                    "language" to language.take(60),
                    "minutesPracticed" to minutes.coerceAtMost(600L),
                    "dateLabel" to dateLabel.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Certificates Vault ---
    fun observeCertificates(userId: String): Flow<List<CertificateItem>> =
        db.collection("users").document(userId).collection("certificates").snapshots()
            .map { snap ->
                snap.toObjects(CertificateItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "users/$userId/certificates", userId)

    suspend fun addCertificate(item: CertificateItem): Result<Unit> =
        runSafe(OperationType.CREATE, "users/certificates") {
            val uid = requireUserId()
            require(item.title.isNotBlank()) { "Certificate title is required." }
            db.collection("users").document(uid).collection("certificates").document().set(
                mapOf(
                    "title" to item.title.trim().take(140),
                    "issuer" to item.issuer.trim().take(120),
                    "dateLabel" to item.dateLabel.trim().take(40),
                    "imageData" to item.imageData.take(195_000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteCertificate(certId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/certificates/$certId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("certificates").document(certId).delete().await()
        }

    // --- Support Tickets ---
    fun observeMyTickets(userId: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "support_tickets", userId)

    fun observeAllTickets(adminUid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets").snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "support_tickets", adminUid)

    suspend fun createSupportTicket(
        userName: String,
        userRole: String,
        issueType: String,
        description: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "support_tickets") {
        val uid = requireUserId()
        require(description.isNotBlank()) { "Please describe your issue." }
        db.collection("support_tickets").document().set(
            mapOf(
                "userId" to uid,
                "userName" to userName.ifBlank { "User" }.take(100),
                "userRole" to userRole.take(30),
                "issueType" to issueType.take(60),
                "description" to description.trim().take(1200),
                "status" to "OPEN",
                "adminReply" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun replySupportTicket(ticketId: String, reply: String, markResolved: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "support_tickets/$ticketId") {
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "adminReply" to reply.trim().take(1000),
                    "status" to if (markResolved) "RESOLVED" else "OPEN",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Broadcast Notifications ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("notifications").snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "notifications", userId)

    suspend fun sendBroadcastNotification(title: String, message: String): Result<Unit> =
        runSafe(OperationType.CREATE, "notifications") {
            require(title.isNotBlank() && message.isNotBlank()) { "Title and message are required." }
            db.collection("notifications").document().set(
                mapOf(
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteNotification(notifId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "notifications/$notifId") {
            db.collection("notifications").document(notifId).delete().await()
        }

    private suspend fun runSafe(op: OperationType, path: String, block: suspend () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
