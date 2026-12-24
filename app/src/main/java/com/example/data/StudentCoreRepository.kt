package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class StudentCoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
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

    // --- User Profile ---
    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId).snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.GET, "users/$userId", userId)

    fun observeAllStudents(adminUid: String): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "users", adminUid)

    suspend fun ensureUserProfile(
        uid: String,
        email: String,
        displayName: String,
        isEmailVerified: Boolean,
        requestedRole: UserRole
    ): Result<Unit> = runSafe(OperationType.WRITE, "users/$uid") {
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val safeRole = if (requestedRole == UserRole.ADMIN && email.equals(ADMIN_EMAIL, true) && isEmailVerified) {
                UserRole.ADMIN.name
            } else if (requestedRole == UserRole.ADMIN) {
                UserRole.STUDENT.name
            } else {
                requestedRole.name
            }
            val payload = mapOf(
                "userId" to uid,
                "email" to email.take(160),
                "fullName" to displayName.ifBlank { "Student" }.take(100),
                "role" to safeRole,
                "classLevel" to 10,
                "board" to "CBSE",
                "schoolName" to "",
                "city" to "",
                "bio" to "",
                "skills" to emptyList<String>(),
                "portfolioLinks" to emptyList<String>(),
                "companyName" to "",
                "companyVerified" to false,
                "businessName" to "",
                "emailVerified" to isEmailVerified,
                "walletAvailable" to 0.0,
                "walletPending" to 0.0,
                "walletTotalEarned" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        }
    }

    suspend fun updateProfile(profile: UserProfile): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/${profile.userId}") {
            val uid = requireUserId()
            check(uid == profile.userId) { "Cannot update another user's profile." }
            val safeRole = if (profile.role == UserRole.ADMIN.name && auth.currentUser?.email.equals(ADMIN_EMAIL, true)) {
                UserRole.ADMIN.name
            } else if (profile.role == UserRole.ADMIN.name) {
                UserRole.STUDENT.name
            } else {
                profile.role
            }
            val payload = mapOf(
                "fullName" to profile.fullName.trim().ifBlank { "Student" }.take(100),
                "role" to safeRole,
                "classLevel" to profile.classLevel.coerceIn(6, 12),
                "board" to profile.board.take(40),
                "schoolName" to profile.schoolName.trim().take(160),
                "city" to profile.city.trim().take(100),
                "photoData" to profile.photoData.take(145_000),
                "bio" to profile.bio.trim().take(500),
                "skills" to profile.skills.take(20),
                "portfolioLinks" to profile.portfolioLinks.take(10),
                "companyName" to profile.companyName.trim().take(160),
                "businessName" to profile.businessName.trim().take(160),
                "emailVerified" to (auth.currentUser?.isEmailVerified ?: false),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(payload).await()
        }

    suspend fun adminVerifyCompany(companyUserId: String, verified: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/$companyUserId") {
            db.collection("users").document(companyUserId).update(
                mapOf("companyVerified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- Timetable Slots ---
    fun observeTimetable(userId: String): Flow<List<TimetableSlot>> =
        db.collection("users").document(userId).collection("timetable_slots").snapshots()
            .map { snap ->
                snap.toObjects(TimetableSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.startTime }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/timetable_slots", userId)

    suspend fun addTimetableSlot(slot: TimetableSlot): Result<Unit> =
        runSafe(OperationType.CREATE, "users/timetable_slots") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("timetable_slots").document()
            ref.set(
                mapOf(
                    "startTime" to slot.startTime.trim().take(20),
                    "endTime" to slot.endTime.trim().take(20),
                    "subject" to slot.subject.trim().take(120),
                    "notes" to slot.notes.trim().take(300),
                    "source" to slot.source.ifBlank { "Self" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun applyDeliveredTimetable(slots: List<String>): Result<Unit> =
        runSafe(OperationType.WRITE, "users/timetable_slots") {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("timetable_slots")
            val batch = db.batch()
            slots.forEach { encoded ->
                val s = decodeTimetableSlot(encoded)
                val ref = col.document()
                batch.set(
                    ref,
                    mapOf(
                        "startTime" to s.startTime.take(20),
                        "endTime" to s.endTime.take(20),
                        "subject" to s.subject.take(120),
                        "notes" to s.notes.take(300),
                        "source" to "Admin Custom Plan",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun deleteTimetableSlot(slotId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/timetable_slots/$slotId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("timetable_slots").document(slotId).delete().await()
        }

    // --- Exams ---
    fun observeExams(userId: String): Flow<List<ExamCountdown>> =
        db.collection("users").document(userId).collection("exams").snapshots()
            .map { snap ->
                snap.toObjects(ExamCountdown::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.examDateMillis }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/exams", userId)

    suspend fun addExam(name: String, dateMillis: Long): Result<Unit> =
        runSafe(OperationType.CREATE, "users/exams") {
            val uid = requireUserId()
            require(name.isNotBlank()) { "Exam name is required." }
            db.collection("users").document(uid).collection("exams").document().set(
                mapOf(
                    "examName" to name.trim().take(120),
                    "examDateMillis" to dateMillis.coerceAtLeast(1L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteExam(examId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/exams/$examId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("exams").document(examId).delete().await()
        }

    // --- Study Tasks ---
    fun observeTasks(userId: String): Flow<List<StudyTask>> =
        db.collection("users").document(userId).collection("tasks").snapshots()
            .map { snap ->
                snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<StudyTask> { it.completed }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/tasks", userId)

    suspend fun addTask(title: String, subject: String): Result<Unit> =
        runSafe(OperationType.CREATE, "users/tasks") {
            val uid = requireUserId()
            require(title.isNotBlank()) { "Task title is required." }
            db.collection("users").document(uid).collection("tasks").document().set(
                mapOf(
                    "title" to title.trim().take(160),
                    "subject" to subject.trim().ifBlank { "General" }.take(80),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleTask(taskId: String, completed: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/tasks/$taskId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("tasks").document(taskId).update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteTask(taskId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/tasks/$taskId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
        }

    // --- Diet Plans ---
    fun observeDietPlans(userId: String): Flow<List<DietPlan>> =
        db.collection("users").document(userId).collection("diet_plans").snapshots()
            .map { snap ->
                snap.toObjects(DietPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/diet_plans", userId)

    suspend fun saveDietPlan(plan: GeneratedDietPlan): Result<Unit> =
        runSafe(OperationType.CREATE, "users/diet_plans") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("diet_plans").document().set(
                mapOf(
                    "title" to plan.title.take(120),
                    "dailyBudgetInr" to plan.dailyBudgetInr.coerceIn(30, 5000),
                    "foodPreference" to plan.foodPreference.take(40),
                    "goal" to plan.goal.take(60),
                    "restrictions" to plan.restrictions.take(10),
                    "totalCalories" to plan.totalCalories,
                    "totalProteinG" to plan.totalProteinG,
                    "totalCarbsG" to plan.totalCarbsG,
                    "totalFatsG" to plan.totalFatsG,
                    "totalCostInr" to plan.totalCostInr,
                    "mealsSummary" to plan.toSummaryString().take(2400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteDietPlan(planId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/diet_plans/$planId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("diet_plans").document(planId).delete().await()
        }

    // --- Sports Logs ---
    fun observeSportsLogs(userId: String): Flow<List<SportsLog>> =
        db.collection("users").document(userId).collection("sports_logs").snapshots()
            .map { snap ->
                snap.toObjects(SportsLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/sports_logs", userId)

    suspend fun addSportsLog(log: SportsLog): Result<Unit> =
        runSafe(OperationType.CREATE, "users/sports_logs") {
            val uid = requireUserId()
            require(log.eventTitle.isNotBlank()) { "Event/title is required." }
            db.collection("users").document(uid).collection("sports_logs").document().set(
                mapOf(
                    "entryType" to log.entryType,
                    "sport" to log.sport.take(60),
                    "eventTitle" to log.eventTitle.trim().take(140),
                    "metricValue" to log.metricValue,
                    "metricUnit" to log.metricUnit.trim().take(30),
                    "lowerIsBetter" to log.lowerIsBetter,
                    "dateLabel" to log.dateLabel.trim().ifBlank { "Today" }.take(40),
                    "location" to log.location.trim().take(140),
                    "notes" to log.notes.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteSportsLog(logId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/sports_logs/$logId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("sports_logs").document(logId).delete().await()
        }

    // --- Study Materials ---
    fun observeStudyMaterials(userId: String): Flow<List<StudyMaterial>> =
        db.collection("study_materials").snapshots()
            .map { snap ->
                snap.toObjects(StudyMaterial::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.classLevel }
            }
            .logFirestoreErrors(OperationType.LIST, "study_materials", userId)

    suspend fun addStudyMaterial(material: StudyMaterial): Result<Unit> =
        runSafe(OperationType.CREATE, "study_materials") {
            requireUserId()
            db.collection("study_materials").document().set(
                mapOf(
                    "classLevel" to material.classLevel.coerceIn(6, 12),
                    "subject" to material.subject.trim().take(80),
                    "title" to material.title.trim().take(160),
                    "url" to material.url.trim().take(500),
                    "board" to material.board.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- App Config (Permanent Admin QR, Packages, Commission) ---
    fun observePaymentQr(userId: String): Flow<PaymentQrConfig> =
        db.collection("app_config").document("payment_qr").snapshots()
            .map { snap ->
                snap.toObject(PaymentQrConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PaymentQrConfig()
            }
            .logFirestoreErrors(OperationType.GET, "app_config/payment_qr", userId)

    suspend fun savePaymentQr(upiId: String, merchantName: String, qrImageData: String): Result<Unit> =
        runSafe(OperationType.WRITE, "app_config/payment_qr") {
            requireUserId()
            db.collection("app_config").document("payment_qr").set(
                mapOf(
                    "upiId" to upiId.trim().take(120),
                    "merchantName" to merchantName.trim().take(120),
                    "qrImageData" to qrImageData.take(195_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }

    suspend fun deletePaymentQr(): Result<Unit> =
        runSafe(OperationType.DELETE, "app_config/payment_qr") {
            requireUserId()
            db.collection("app_config").document("payment_qr").delete().await()
        }

    fun observePlatformSettings(userId: String): Flow<PlatformSettings> =
        db.collection("app_config").document("platform_settings").snapshots()
            .map { snap ->
                snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlatformSettings()
            }
            .logFirestoreErrors(OperationType.GET, "app_config/platform_settings", userId)

    suspend fun savePlatformSettings(
        commissionPercent: Double,
        timetablePackages: List<PackageOption>,
        adPackages: List<PackageOption>
    ): Result<Unit> = runSafe(OperationType.WRITE, "app_config/platform_settings") {
        requireUserId()
        val json = JSONObject().apply {
            put("timetable", encodePackages(timetablePackages))
            put("ads", encodePackages(adPackages))
        }.toString()
        db.collection("app_config").document("platform_settings").set(
            mapOf(
                "commissionPercent" to commissionPercent.coerceIn(0.0, 50.0),
                "packagesJson" to json.take(9800),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Anti-Duplicate UTR Helper ---
    suspend fun claimUtr(utr: String, purpose: String, amountInr: Double): Result<Unit> =
        runSafe(OperationType.CREATE, "used_utrs/$utr") {
            val uid = requireUserId()
            val clean = utr.trim()
            require(ImageHelper.isValidUtr(clean)) { "UTR must be an exact 12-digit numeric ID." }
            val ref = db.collection("used_utrs").document(clean)
            if (ref.get().await().exists()) {
                throw IllegalStateException("This UTR number ($clean) has already been used.")
            }
            ref.set(
                mapOf(
                    "utr" to clean,
                    "userId" to uid,
                    "purpose" to purpose.take(60),
                    "amountInr" to amountInr,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Timetable Orders ---
    fun observeMyTimetableOrders(userId: String): Flow<List<TimetableOrder>> =
        db.collection("timetable_orders")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TimetableOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "timetable_orders", userId)

    fun observeAllTimetableOrders(adminUid: String): Flow<List<TimetableOrder>> =
        db.collection("timetable_orders").snapshots()
            .map { snap ->
                snap.toObjects(TimetableOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "timetable_orders", adminUid)

    suspend fun createTimetableOrder(order: TimetableOrder): Result<Unit> =
        runSafe(OperationType.CREATE, "timetable_orders") {
            val uid = requireUserId()
            val cleanUtr = order.utr.trim()
            claimUtr(cleanUtr, "TIMETABLE_ORDER", order.amountInr).getOrThrow()

            val orderRef = db.collection("timetable_orders").document()
            orderRef.set(
                mapOf(
                    "userId" to uid,
                    "studentName" to order.studentName.trim().ifBlank { "Student" }.take(100),
                    "classLevel" to order.classLevel.coerceIn(6, 12),
                    "board" to order.board.take(40),
                    "schoolTimings" to order.schoolTimings.trim().take(120),
                    "coachingTimings" to order.coachingTimings.trim().take(120),
                    "weakSubjects" to order.weakSubjects.trim().take(200),
                    "strongSubjects" to order.strongSubjects.trim().take(200),
                    "targetExam" to order.targetExam.trim().take(80),
                    "sportsSleepHours" to order.sportsSleepHours.trim().take(100),
                    "packageName" to order.packageName.trim().take(100),
                    "amountInr" to order.amountInr,
                    "utr" to cleanUtr,
                    "screenshotData" to order.screenshotData.take(195_000),
                    "status" to OrderStatus.PENDING_VERIFICATION.name,
                    "deliveredSlots" to emptyList<String>(),
                    "adminNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("transactions").document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to order.studentName.trim().ifBlank { "Student" }.take(120),
                    "userRole" to UserRole.STUDENT.name,
                    "txType" to TxType.TIMETABLE_ORDER.name,
                    "amountInr" to order.amountInr,
                    "commissionInr" to 0.0,
                    "netAmountInr" to order.amountInr,
                    "status" to TxStatus.PENDING.name,
                    "utr" to cleanUtr,
                    "description" to "Custom Timetable: ${order.packageName}".take(400),
                    "screenshotData" to order.screenshotData.take(195_000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateTimetableOrderStatus(
        orderId: String,
        status: OrderStatus,
        deliveredSlots: List<String>? = null,
        adminNotes: String = ""
    ): Result<Unit> = runSafe(OperationType.UPDATE, "timetable_orders/$orderId") {
        val updates = mutableMapOf<String, Any>(
            "status" to status.name,
            "adminNotes" to adminNotes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (deliveredSlots != null) {
            updates["deliveredSlots"] = deliveredSlots.take(40)
        }
        db.collection("timetable_orders").document(orderId).update(updates).await()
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

    companion object {
        private fun encodePackages(items: List<PackageOption>): JSONArray = JSONArray().apply {
            items.forEach { pkg ->
                put(
                    JSONObject().apply {
                        put("id", pkg.id)
                        put("name", pkg.name)
                        put("priceInr", pkg.priceInr)
                        put("description", pkg.description)
                    }
                )
            }
        }

        fun decodePackages(json: String, key: String, fallback: List<PackageOption>): List<PackageOption> {
            if (json.isBlank()) return fallback
            return try {
                val arr = JSONObject(json).optJSONArray(key) ?: return fallback
                val result = mutableListOf<PackageOption>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    result.add(
                        PackageOption(
                            id = obj.optString("id", "pkg_$i"),
                            name = obj.optString("name", "Package"),
                            priceInr = obj.optDouble("priceInr", 99.0),
                            description = obj.optString("description", "")
                        )
                    )
                }
                if (result.isEmpty()) fallback else result
            } catch (_: Exception) {
                fallback
            }
        }
    }
}
