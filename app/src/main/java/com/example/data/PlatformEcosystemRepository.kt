package com.example.data

import android.content.Context
import com.example.R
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

class PlatformEcosystemRepository(
    private val db: FirebaseFirestore,
    private val coreRepo: StudentCoreRepository
) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        StudentCoreRepository(context)
    )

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

    // --- Work Hub (Projects & Applications) ---
    fun observeWorkProjects(userId: String): Flow<List<WorkProject>> =
        db.collection("work_projects").snapshots()
            .map { snap ->
                snap.toObjects(WorkProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "work_projects", userId)

    suspend fun createWorkProject(project: WorkProject): Result<Unit> =
        runSafe(OperationType.CREATE, "work_projects") {
            val uid = requireUserId()
            require(project.title.isNotBlank()) { "Project title is required." }
            require(project.budgetInr > 0) { "Budget must be greater than ₹0." }
            db.collection("work_projects").document().set(
                mapOf(
                    "companyId" to uid,
                    "companyName" to project.companyName.trim().ifBlank { "Student Partner" }.take(140),
                    "companyVerified" to project.companyVerified,
                    "title" to project.title.trim().take(140),
                    "category" to project.category.trim().take(80),
                    "description" to project.description.trim().take(1500),
                    "requiredSkills" to project.requiredSkills.take(15),
                    "budgetInr" to project.budgetInr,
                    "deadline" to project.deadline.trim().ifBlank { "Flexible" }.take(60),
                    "status" to ProjectStatus.OPEN.name,
                    "assignedStudentId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeStudentApplications(userId: String): Flow<List<WorkApplication>> =
        db.collection("work_applications")
            .whereEqualTo("studentId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "work_applications", userId)

    fun observeCompanyApplications(companyId: String): Flow<List<WorkApplication>> =
        db.collection("work_applications")
            .whereEqualTo("companyId", companyId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "work_applications", companyId)

    suspend fun applyToProject(
        project: WorkProject,
        studentName: String,
        studentSkills: List<String>,
        pitch: String,
        portfolioLink: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "work_applications") {
        val uid = requireUserId()
        require(pitch.isNotBlank()) { "Please enter a short pitch explaining your fit." }
        db.collection("work_applications").document().set(
            mapOf(
                "projectId" to project.id,
                "projectTitle" to project.title.take(140),
                "companyId" to project.companyId,
                "studentId" to uid,
                "studentName" to studentName.trim().ifBlank { "Student" }.take(100),
                "studentSkills" to studentSkills.take(15),
                "pitch" to pitch.trim().take(1000),
                "portfolioLink" to portfolioLink.trim().take(300),
                "budgetInr" to project.budgetInr,
                "status" to ApplicationStatus.APPLIED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateApplicationStatus(
        app: WorkApplication,
        newStatus: ApplicationStatus,
        commissionPercent: Double
    ): Result<Unit> = runSafe(OperationType.UPDATE, "work_applications/${app.id}") {
        val uid = requireUserId()
        db.collection("work_applications").document(app.id).update(
            mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()

        if (newStatus == ApplicationStatus.ASSIGNED && app.projectId.isNotBlank()) {
            db.collection("work_projects").document(app.projectId).update(
                mapOf(
                    "status" to ProjectStatus.ASSIGNED.name,
                    "assignedStudentId" to app.studentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else if (newStatus == ApplicationStatus.COMPLETED && app.projectId.isNotBlank()) {
            db.collection("work_projects").document(app.projectId).update(
                mapOf("status" to ProjectStatus.COMPLETED.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val fee = (app.budgetInr * (commissionPercent / 100.0)).coerceAtLeast(0.0)
            val net = (app.budgetInr - fee).coerceAtLeast(0.0)
            db.collection("transactions").document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to "Company Payout -> ${app.studentName}",
                    "userRole" to UserRole.COMPANY.name,
                    "txType" to TxType.PAYOUT.name,
                    "amountInr" to app.budgetInr,
                    "commissionInr" to fee,
                    "netAmountInr" to net,
                    "status" to TxStatus.PENDING.name,
                    "payoutDetails" to "studentId:${app.studentId}|project:${app.projectTitle}".take(300),
                    "description" to "Payout for completed work: ${app.projectTitle}".take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- Community Posts, Comments & Reports ---
    fun observeCommunityPosts(userId: String): Flow<List<CommunityPost>> =
        db.collection("community_posts").snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "community_posts", userId)

    suspend fun createCommunityPost(
        authorName: String,
        authorClass: String,
        title: String,
        topic: String,
        content: String,
        imageData: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "community_posts") {
        val uid = requireUserId()
        require(title.isNotBlank() && content.isNotBlank()) { "Title and content are required." }
        db.collection("community_posts").document().set(
            mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Student" }.take(100),
                "authorClass" to authorClass.take(40),
                "title" to title.trim().take(160),
                "topic" to topic.take(60),
                "content" to content.trim().take(2500),
                "imageData" to imageData.take(195_000),
                "likedByUids" to emptyList<String>(),
                "likeCount" to 0L,
                "commentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun togglePostLike(post: CommunityPost): Result<Unit> =
        runSafe(OperationType.UPDATE, "community_posts/${post.id}") {
            val uid = requireUserId()
            val alreadyLiked = uid in post.likedByUids
            val updatedList = if (alreadyLiked) {
                post.likedByUids.filterNot { it == uid }
            } else {
                (post.likedByUids + uid).distinct().take(500)
            }
            db.collection("community_posts").document(post.id).update(
                mapOf(
                    "likedByUids" to updatedList,
                    "likeCount" to updatedList.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "community_posts/$postId") {
            db.collection("community_posts").document(postId).delete().await()
        }

    fun observeComments(postId: String, userId: String): Flow<List<CommunityComment>> =
        db.collection("community_posts").document(postId).collection("comments").snapshots()
            .map { snap ->
                snap.toObjects(CommunityComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "community_posts/$postId/comments", userId)

    suspend fun addComment(
        postId: String,
        authorName: String,
        content: String,
        parentCommentId: String = ""
    ): Result<Unit> = runSafe(OperationType.CREATE, "community_posts/$postId/comments") {
        val uid = requireUserId()
        require(content.isNotBlank()) { "Comment cannot be empty." }
        db.collection("community_posts").document(postId).collection("comments").document().set(
            mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Student" }.take(100),
                "content" to content.trim().take(1000),
                "parentCommentId" to parentCommentId.take(128),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("community_posts").document(postId).update(
            mapOf(
                "commentCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun reportPost(post: CommunityPost, reason: String, details: String): Result<Unit> =
        runSafe(OperationType.CREATE, "community_reports") {
            val uid = requireUserId()
            db.collection("community_reports").document().set(
                mapOf(
                    "postId" to post.id,
                    "postTitle" to post.title.take(160),
                    "reporterId" to uid,
                    "reason" to reason,
                    "details" to details.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeReports(adminUid: String): Flow<List<CommunityReport>> =
        db.collection("community_reports").snapshots()
            .map { snap ->
                snap.toObjects(CommunityReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "community_reports", adminUid)

    suspend fun resolveReport(report: CommunityReport, deletePost: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "community_reports/${report.id}") {
            if (deletePost && report.postId.isNotBlank()) {
                db.collection("community_posts").document(report.postId).delete().await()
            }
            db.collection("community_reports").document(report.id).update(
                mapOf("status" to if (deletePost) "ACTIONED" else "DISMISSED")
            ).await()
        }

    // --- Advertisements ---
    fun observeApprovedAds(userId: String): Flow<List<AdCampaign>> =
        db.collection("ads")
            .whereEqualTo("status", AdStatus.APPROVED.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logErrors(OperationType.LIST, "ads", userId)

    fun observeMyAds(advertiserId: String): Flow<List<AdCampaign>> =
        db.collection("ads")
            .whereEqualTo("advertiserId", advertiserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "ads", advertiserId)

    fun observeAllAds(adminUid: String): Flow<List<AdCampaign>> =
        db.collection("ads").snapshots()
            .map { snap ->
                snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "ads", adminUid)

    suspend fun submitAd(ad: AdCampaign): Result<Unit> =
        runSafe(OperationType.CREATE, "ads") {
            val uid = requireUserId()
            val cleanUtr = ad.utr.trim()
            coreRepo.claimUtr(cleanUtr, "AD_PAYMENT", ad.amountInr).getOrThrow()

            db.collection("ads").document().set(
                mapOf(
                    "advertiserId" to uid,
                    "advertiserName" to ad.advertiserName.trim().ifBlank { "Advertiser" }.take(120),
                    "title" to ad.title.trim().take(140),
                    "description" to ad.description.trim().take(600),
                    "imageData" to ad.imageData.take(195_000),
                    "targetSection" to ad.targetSection,
                    "packageName" to ad.packageName.take(100),
                    "amountInr" to ad.amountInr,
                    "utr" to cleanUtr,
                    "screenshotData" to ad.screenshotData.take(195_000),
                    "status" to AdStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("transactions").document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to ad.advertiserName.trim().ifBlank { "Advertiser" }.take(120),
                    "userRole" to UserRole.ADVERTISER.name,
                    "txType" to TxType.AD_PAYMENT.name,
                    "amountInr" to ad.amountInr,
                    "commissionInr" to 0.0,
                    "netAmountInr" to ad.amountInr,
                    "status" to TxStatus.PENDING.name,
                    "utr" to cleanUtr,
                    "description" to "Ad Campaign: ${ad.title} (${ad.targetSection})".take(400),
                    "screenshotData" to ad.screenshotData.take(195_000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateAdStatus(adId: String, status: AdStatus): Result<Unit> =
        runSafe(OperationType.UPDATE, "ads/$adId") {
            db.collection("ads").document(adId).update(
                mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- Advertiser Communication (Admin-Approved Calls Only) ---
    fun observeMyAdThread(advertiserId: String): Flow<AdThread?> =
        db.collection("ad_threads").document(advertiserId).snapshots()
            .map { snap -> snap.toObject(AdThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logErrors(OperationType.GET, "ad_threads/$advertiserId", advertiserId)

    fun observeAllAdThreads(adminUid: String): Flow<List<AdThread>> =
        db.collection("ad_threads").snapshots()
            .map { snap ->
                snap.toObjects(AdThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "ad_threads", adminUid)

    fun observeAdMessages(advertiserId: String, currentUid: String): Flow<List<AdMessage>> =
        db.collection("ad_threads").document(advertiserId).collection("messages").snapshots()
            .map { snap ->
                snap.toObjects(AdMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "ad_threads/$advertiserId/messages", currentUid)

    suspend fun sendAdMessage(
        advertiserId: String,
        advertiserName: String,
        senderRole: String,
        senderName: String,
        text: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "ad_threads/$advertiserId/messages") {
        val uid = requireUserId()
        require(text.isNotBlank()) { "Message cannot be empty." }
        val threadRef = db.collection("ad_threads").document(advertiserId)
        val snap = threadRef.get().await()
        if (!snap.exists()) {
            threadRef.set(
                mapOf(
                    "advertiserId" to advertiserId,
                    "advertiserName" to advertiserName.ifBlank { "Advertiser" }.take(120),
                    "callApproved" to false,
                    "lastMessage" to text.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            threadRef.update(
                mapOf(
                    "lastMessage" to text.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        threadRef.collection("messages").document().set(
            mapOf(
                "senderId" to uid,
                "senderRole" to senderRole,
                "senderName" to senderName.ifBlank { senderRole }.take(120),
                "text" to text.trim().take(1500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setAdCallApproval(advertiserId: String, approved: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "ad_threads/$advertiserId") {
            db.collection("ad_threads").document(advertiserId).update(
                mapOf(
                    "callApproved" to approved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Wallets & Transactions ---
    fun observeMyTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "transactions", userId)

    fun observeAllTransactions(adminUid: String): Flow<List<WalletTransaction>> =
        db.collection("transactions").snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logErrors(OperationType.LIST, "transactions", adminUid)

    suspend fun submitWalletRecharge(
        companyName: String,
        amountInr: Double,
        utr: String,
        screenshotData: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "transactions") {
        val uid = requireUserId()
        require(amountInr >= 100.0) { "Minimum wallet recharge is ₹100." }
        coreRepo.claimUtr(utr, "COMPANY_RECHARGE", amountInr).getOrThrow()

        db.collection("transactions").document().set(
            mapOf(
                "userId" to uid,
                "userName" to companyName.ifBlank { "Company" }.take(120),
                "userRole" to UserRole.COMPANY.name,
                "txType" to TxType.RECHARGE.name,
                "amountInr" to amountInr,
                "commissionInr" to 0.0,
                "netAmountInr" to amountInr,
                "status" to TxStatus.PENDING.name,
                "utr" to utr.trim(),
                "description" to "Company Wallet Recharge (₹${amountInr.toInt()})".take(400),
                "screenshotData" to screenshotData.take(195_000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun submitWithdrawalRequest(
        studentName: String,
        amountInr: Double,
        payoutDetails: String,
        guardianConfirmed: Boolean,
        commissionPercent: Double
    ): Result<Unit> = runSafe(OperationType.CREATE, "transactions") {
        val uid = requireUserId()
        require(amountInr >= 100.0) { "Minimum withdrawal amount is ₹100." }
        require(payoutDetails.isNotBlank()) { "Please enter your UPI ID or Bank details." }
        require(guardianConfirmed) { "Guardian supervision confirmation is required for students under 18." }

        val fee = amountInr * (commissionPercent / 100.0)
        val net = (amountInr - fee).coerceAtLeast(0.0)
        db.collection("transactions").document().set(
            mapOf(
                "userId" to uid,
                "userName" to studentName.ifBlank { "Student" }.take(120),
                "userRole" to UserRole.STUDENT.name,
                "txType" to TxType.WITHDRAWAL.name,
                "amountInr" to amountInr,
                "commissionInr" to fee,
                "netAmountInr" to net,
                "status" to TxStatus.PENDING.name,
                "payoutDetails" to payoutDetails.trim().take(300),
                "guardianConfirmed" to true,
                "description" to "Student Withdrawal to ${payoutDetails.trim()}".take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminUpdateTransactionStatus(tx: WalletTransaction, newStatus: TxStatus): Result<Unit> =
        runSafe(OperationType.UPDATE, "transactions/${tx.id}") {
            db.collection("transactions").document(tx.id).update(
                mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()

            // Credit wallet balance on successful recharge or project payout
            if (newStatus == TxStatus.SUCCESSFUL && tx.status != TxStatus.SUCCESSFUL.name) {
                when (tx.txType) {
                    TxType.RECHARGE.name -> {
                        db.collection("users").document(tx.userId).update(
                            mapOf(
                                "walletAvailable" to FieldValue.increment(tx.amountInr),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    TxType.PAYOUT.name -> {
                        val studentId = tx.payoutDetails
                            .substringAfter("studentId:", "")
                            .substringBefore("|")
                        if (studentId.isNotBlank()) {
                            db.collection("users").document(studentId).update(
                                mapOf(
                                    "walletAvailable" to FieldValue.increment(tx.netAmountInr),
                                    "walletTotalEarned" to FieldValue.increment(tx.netAmountInr),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
        }

    // --- Seed Realistic Demo Projects & Community Samples inside signed-in workspace ---
    suspend fun seedDemoWorkspace(userName: String): Result<Unit> =
        runSafe(OperationType.WRITE, "demo_seed") {
            val uid = requireUserId()

            val sampleProjects = listOf(
                Triple("Class 10 Science Formula Notes", "Notes Creation", 750.0) to "Create crisp chapter-wise PDF summary notes for Physics & Chemistry.",
                Triple("Hindi to English Worksheet Translation", "Translation", 500.0) to "Translate 10 practice worksheets cleanly for CBSE students.",
                Triple("School Science Fair Poster Design", "Graphic Design", 900.0) to "Design 2 vibrant A3 posters in Canva/Figma for inter-school event."
            )
            sampleProjects.forEach { (meta, desc) ->
                db.collection("work_projects").document().set(
                    mapOf(
                        "companyId" to uid,
                        "companyName" to "EduSpark India (Demo)",
                        "companyVerified" to true,
                        "title" to meta.first,
                        "category" to meta.second,
                        "description" to desc,
                        "requiredSkills" to listOf(meta.second, "Writing"),
                        "budgetInr" to meta.third,
                        "deadline" to "25 Jan 2027",
                        "status" to ProjectStatus.OPEN.name,
                        "assignedStudentId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val samplePosts = listOf(
                Triple("Best revision routine for Board Exams?", "Education", "Share your morning vs night study split that actually works without burning out!"),
                Triple("How I stay under ₹120/day for healthy hostel food", "Sports", "Soaked chana, oats, roasted peanuts, and dal-roti gave me great stamina for 1600m practice.")
            )
            samplePosts.forEach { (title, topic, content) ->
                db.collection("community_posts").document().set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to userName.ifBlank { "Student" }.take(100),
                        "authorClass" to "Class 10 • CBSE",
                        "title" to title,
                        "topic" to topic,
                        "content" to content,
                        "imageData" to "",
                        "likedByUids" to emptyList<String>(),
                        "likeCount" to 0L,
                        "commentCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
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
