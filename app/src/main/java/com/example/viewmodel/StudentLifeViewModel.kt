package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.AdCampaign
import com.example.data.AdMessage
import com.example.data.AdStatus
import com.example.data.AdThread
import com.example.data.AppNotification
import com.example.data.ApplicationStatus
import com.example.data.AttendanceRecord
import com.example.data.BudgetEntry
import com.example.data.CareerProgress
import com.example.data.CertificateItem
import com.example.data.CommunityComment
import com.example.data.CommunityPost
import com.example.data.CommunityReport
import com.example.data.DEFAULT_AD_PACKAGES
import com.example.data.DEFAULT_TIMETABLE_PACKAGES
import com.example.data.DietPlan
import com.example.data.ExamCountdown
import com.example.data.GeneratedDietPlan
import com.example.data.ImageHelper
import com.example.data.LanguageLog
import com.example.data.OrderStatus
import com.example.data.PackageOption
import com.example.data.PaymentQrConfig
import com.example.data.Phase4Repository
import com.example.data.PlatformEcosystemRepository
import com.example.data.PlatformSettings
import com.example.data.ScholarshipEvent
import com.example.data.SportsLog
import com.example.data.StudentCoreRepository
import com.example.data.StudyMaterial
import com.example.data.StudyTask
import com.example.data.SupportTicket
import com.example.data.TimetableOrder
import com.example.data.TimetableSlot
import com.example.data.TxStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WalletTransaction
import com.example.data.WorkApplication
import com.example.data.WorkProject
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudentLifeViewModel(
    val coreRepo: StudentCoreRepository,
    val ecoRepo: PlatformEcosystemRepository,
    val phase4Repo: Phase4Repository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val isEmailVerified: Boolean,
    initialRole: UserRole
) : ViewModel() {

    val isTrueAdmin: Boolean = userEmail.equals(ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private val _activeRole = MutableStateFlow(
        if (initialRole == UserRole.ADMIN && !isTrueAdmin) UserRole.STUDENT else initialRole
    )
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _demoMode = MutableStateFlow(false)
    val demoMode: StateFlow<Boolean> = _demoMode.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            coreRepo.ensureUserProfile(
                uid = currentUserId,
                email = userEmail,
                displayName = userDisplayName,
                isEmailVerified = isEmailVerified,
                requestedRole = initialRole
            )
        }
    }

    private fun <T> Flow<T>.safeState(initial: T, tag: String): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w("StudentLifeVM", "Stream error in $tag", fsError ?: error)
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    // --- Core Student Flows ---
    val profile: StateFlow<UserProfile?> = coreRepo.observeProfile(currentUserId).safeState(null, "profile")
    val timetableSlots: StateFlow<List<TimetableSlot>> = coreRepo.observeTimetable(currentUserId).safeState(emptyList(), "timetable")
    val exams: StateFlow<List<ExamCountdown>> = coreRepo.observeExams(currentUserId).safeState(emptyList(), "exams")
    val tasks: StateFlow<List<StudyTask>> = coreRepo.observeTasks(currentUserId).safeState(emptyList(), "tasks")
    val dietPlans: StateFlow<List<DietPlan>> = coreRepo.observeDietPlans(currentUserId).safeState(emptyList(), "diet")
    val sportsLogs: StateFlow<List<SportsLog>> = coreRepo.observeSportsLogs(currentUserId).safeState(emptyList(), "sports")
    val studyMaterials: StateFlow<List<StudyMaterial>> = coreRepo.observeStudyMaterials(currentUserId).safeState(emptyList(), "materials")
    val paymentQr: StateFlow<PaymentQrConfig> = coreRepo.observePaymentQr(currentUserId).safeState(PaymentQrConfig(), "qr")
    val platformSettings: StateFlow<PlatformSettings> = coreRepo.observePlatformSettings(currentUserId).safeState(PlatformSettings(), "settings")

    val timetablePackages: StateFlow<List<PackageOption>> = platformSettings
        .map { StudentCoreRepository.decodePackages(it.packagesJson, "timetable", DEFAULT_TIMETABLE_PACKAGES) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DEFAULT_TIMETABLE_PACKAGES)

    val adPackages: StateFlow<List<PackageOption>> = platformSettings
        .map { StudentCoreRepository.decodePackages(it.packagesJson, "ads", DEFAULT_AD_PACKAGES) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DEFAULT_AD_PACKAGES)

    val myOrders: StateFlow<List<TimetableOrder>> = coreRepo.observeMyTimetableOrders(currentUserId).safeState(emptyList(), "myOrders")
    val workProjects: StateFlow<List<WorkProject>> = ecoRepo.observeWorkProjects(currentUserId).safeState(emptyList(), "projects")
    val myStudentApps: StateFlow<List<WorkApplication>> = ecoRepo.observeStudentApplications(currentUserId).safeState(emptyList(), "myApps")
    val myCompanyApps: StateFlow<List<WorkApplication>> = ecoRepo.observeCompanyApplications(currentUserId).safeState(emptyList(), "companyApps")
    val communityPosts: StateFlow<List<CommunityPost>> = ecoRepo.observeCommunityPosts(currentUserId).safeState(emptyList(), "posts")
    val approvedAds: StateFlow<List<AdCampaign>> = ecoRepo.observeApprovedAds(currentUserId).safeState(emptyList(), "approvedAds")
    val myAds: StateFlow<List<AdCampaign>> = ecoRepo.observeMyAds(currentUserId).safeState(emptyList(), "myAds")
    val myAdThread: StateFlow<AdThread?> = ecoRepo.observeMyAdThread(currentUserId).safeState(null, "myThread")
    val myAdMessages: StateFlow<List<AdMessage>> = ecoRepo.observeAdMessages(currentUserId, currentUserId).safeState(emptyList(), "myMessages")
    val myTransactions: StateFlow<List<WalletTransaction>> = ecoRepo.observeMyTransactions(currentUserId).safeState(emptyList(), "myTx")

    // --- Phase 4 Flows ---
    val careerProgress: StateFlow<List<CareerProgress>> = phase4Repo.observeCareerProgress(currentUserId).safeState(emptyList(), "careerProgress")
    val scholarshipsEvents: StateFlow<List<ScholarshipEvent>> = phase4Repo.observeScholarshipsEvents(currentUserId).safeState(emptyList(), "scholarships")
    val attendanceRecords: StateFlow<List<AttendanceRecord>> = phase4Repo.observeAttendance(currentUserId).safeState(emptyList(), "attendance")
    val budgetEntries: StateFlow<List<BudgetEntry>> = phase4Repo.observeBudgetEntries(currentUserId).safeState(emptyList(), "budget")
    val languageLogs: StateFlow<List<LanguageLog>> = phase4Repo.observeLanguageLogs(currentUserId).safeState(emptyList(), "languageLogs")
    val certificates: StateFlow<List<CertificateItem>> = phase4Repo.observeCertificates(currentUserId).safeState(emptyList(), "certificates")
    val myTickets: StateFlow<List<SupportTicket>> = phase4Repo.observeMyTickets(currentUserId).safeState(emptyList(), "myTickets")
    val notifications: StateFlow<List<AppNotification>> = phase4Repo.observeNotifications(currentUserId).safeState(emptyList(), "notifications")

    // --- Admin-only Flows (safely gated behind isTrueAdmin!) ---
    val allUsers: StateFlow<List<UserProfile>> =
        if (isTrueAdmin) coreRepo.observeAllStudents(currentUserId).safeState(emptyList(), "allUsers")
        else MutableStateFlow(emptyList())

    val allOrders: StateFlow<List<TimetableOrder>> =
        if (isTrueAdmin) coreRepo.observeAllTimetableOrders(currentUserId).safeState(emptyList(), "allOrders")
        else MutableStateFlow(emptyList())

    val allReports: StateFlow<List<CommunityReport>> =
        if (isTrueAdmin) ecoRepo.observeReports(currentUserId).safeState(emptyList(), "reports")
        else MutableStateFlow(emptyList())

    val allAds: StateFlow<List<AdCampaign>> =
        if (isTrueAdmin) ecoRepo.observeAllAds(currentUserId).safeState(emptyList(), "allAds")
        else MutableStateFlow(emptyList())

    val allAdThreads: StateFlow<List<AdThread>> =
        if (isTrueAdmin) ecoRepo.observeAllAdThreads(currentUserId).safeState(emptyList(), "allThreads")
        else MutableStateFlow(emptyList())

    val allTransactions: StateFlow<List<WalletTransaction>> =
        if (isTrueAdmin) ecoRepo.observeAllTransactions(currentUserId).safeState(emptyList(), "allTx")
        else MutableStateFlow(emptyList())

    val allTickets: StateFlow<List<SupportTicket>> =
        if (isTrueAdmin) phase4Repo.observeAllTickets(currentUserId).safeState(emptyList(), "allTickets")
        else MutableStateFlow(emptyList())

    fun observeCommentsForPost(postId: String): Flow<List<CommunityComment>> =
        ecoRepo.observeComments(postId, currentUserId).catch { emit(emptyList()) }

    fun observeMessagesForThread(advertiserId: String): Flow<List<AdMessage>> =
        ecoRepo.observeAdMessages(advertiserId, currentUserId).catch { emit(emptyList()) }

    fun switchRole(role: UserRole) {
        if (role == UserRole.ADMIN && !isTrueAdmin) {
            toast("Admin access is restricted to verified admin account ($ADMIN_EMAIL).")
            return
        }
        _activeRole.value = role
        toast("Switched workspace to ${role.label}")
    }

    fun toggleDemoMode(enabled: Boolean) {
        _demoMode.value = enabled
        if (enabled) toast("Demo sandbox mode enabled — tap 'Seed Sample Data' if lists are empty.")
        else toast("Live workspace mode active.")
    }

    fun toast(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    private fun perform(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess { if (successMsg.isNotBlank()) toast(successMsg) }
                .onFailure { toast(friendlyFirestoreMessage(it)) }
        }
    }

    // --- Actions ---
    fun updateProfile(updated: UserProfile) = perform("Profile saved!") { coreRepo.updateProfile(updated) }
    fun addSlot(slot: TimetableSlot) = perform("Timetable slot added!") { coreRepo.addTimetableSlot(slot) }
    fun deleteSlot(id: String) = perform("Slot removed") { coreRepo.deleteTimetableSlot(id) }
    fun applyDeliveredTimetable(slots: List<String>) = perform("Custom timetable applied to your Daily Planner!") {
        coreRepo.applyDeliveredTimetable(slots)
    }
    fun addExam(name: String, dateMillis: Long) = perform("Exam countdown added!") { coreRepo.addExam(name, dateMillis) }
    fun deleteExam(id: String) = perform("Exam removed") { coreRepo.deleteExam(id) }
    fun addTask(title: String, subject: String) = perform("Task added!") { coreRepo.addTask(title, subject) }
    fun toggleTask(id: String, done: Boolean) = perform("") { coreRepo.toggleTask(id, done) }
    fun deleteTask(id: String) = perform("Task deleted") { coreRepo.deleteTask(id) }
    fun saveDietPlan(plan: GeneratedDietPlan) = perform("Diet plan saved!") { coreRepo.saveDietPlan(plan) }
    fun deleteDietPlan(id: String) = perform("Diet plan deleted") { coreRepo.deleteDietPlan(id) }
    fun addSportsLog(log: SportsLog) = perform("Sports record saved!") { coreRepo.addSportsLog(log) }
    fun deleteSportsLog(id: String) = perform("Record removed") { coreRepo.deleteSportsLog(id) }
    fun addStudyMaterial(mat: StudyMaterial) = perform("Study material added!") { coreRepo.addStudyMaterial(mat) }

    fun submitTimetableOrder(order: TimetableOrder) = perform("Order submitted for Admin verification!") {
        coreRepo.createTimetableOrder(order)
    }
    fun adminUpdateOrder(orderId: String, status: OrderStatus, slots: List<String>? = null, notes: String = "") =
        perform("Order updated to ${status.label}") {
            coreRepo.updateTimetableOrderStatus(orderId, status, slots, notes)
        }

    fun savePaymentQr(upiId: String, merchantName: String, qrBase64: String) =
        perform("Permanent Admin UPI QR saved!") { coreRepo.savePaymentQr(upiId, merchantName, qrBase64) }
    fun deletePaymentQr() = perform("Admin UPI QR removed") { coreRepo.deletePaymentQr() }
    fun savePlatformSettings(commission: Double, ttPkgs: List<PackageOption>, adPkgs: List<PackageOption>) =
        perform("Platform packages & commission saved!") {
            coreRepo.savePlatformSettings(commission, ttPkgs, adPkgs)
        }
    fun adminVerifyCompany(companyUid: String, verified: Boolean) =
        perform(if (verified) "Company verified!" else "Company verification revoked") {
            coreRepo.adminVerifyCompany(companyUid, verified)
        }

    fun createWorkProject(project: WorkProject) = perform("Project posted to Student Work Hub!") {
        ecoRepo.createWorkProject(project)
    }
    fun applyToProject(project: WorkProject, pitch: String, portfolio: String) =
        perform("Application sent!") {
            val p = profile.value
            ecoRepo.applyToProject(
                project = project,
                studentName = p?.fullName?.ifBlank { userDisplayName } ?: userDisplayName,
                studentSkills = p?.skills.orEmpty(),
                pitch = pitch,
                portfolioLink = portfolio
            )
        }
    fun updateApplicationStatus(app: WorkApplication, status: ApplicationStatus) =
        perform("Application marked ${status.label}!") {
            ecoRepo.updateApplicationStatus(app, status, platformSettings.value.commissionPercent)
        }

    fun createPost(title: String, topic: String, content: String, imageData: String) =
        perform("Post published!") {
            val p = profile.value
            ecoRepo.createCommunityPost(
                authorName = p?.fullName?.ifBlank { userDisplayName } ?: userDisplayName,
                authorClass = "Class ${p?.classLevel ?: 10} • ${p?.board ?: "CBSE"}",
                title = title,
                topic = topic,
                content = content,
                imageData = imageData
            )
        }
    fun toggleLike(post: CommunityPost) = perform("") { ecoRepo.togglePostLike(post) }
    fun deletePost(postId: String) = perform("Post deleted") { ecoRepo.deleteCommunityPost(postId) }
    fun addComment(postId: String, content: String, parentCommentId: String = "") =
        perform("Comment posted!") {
            val name = profile.value?.fullName?.ifBlank { userDisplayName } ?: userDisplayName
            ecoRepo.addComment(postId, name, content, parentCommentId)
        }
    fun reportPost(post: CommunityPost, reason: String, details: String) =
        perform("Report sent to Admin moderation.") { ecoRepo.reportPost(post, reason, details) }
    fun resolveReport(report: CommunityReport, deletePost: Boolean) =
        perform(if (deletePost) "Post removed & report resolved." else "Report dismissed.") {
            ecoRepo.resolveReport(report, deletePost)
        }

    fun submitAd(ad: AdCampaign) = perform("Ad submitted for Admin approval!") { ecoRepo.submitAd(ad) }
    fun updateAdStatus(adId: String, status: AdStatus) =
        perform("Ad marked ${status.label}") { ecoRepo.updateAdStatus(adId, status) }

    fun sendAdMessage(advertiserId: String, advertiserName: String, senderRole: String, text: String) =
        perform("") {
            val senderName = profile.value?.fullName?.ifBlank { userDisplayName } ?: userDisplayName
            ecoRepo.sendAdMessage(advertiserId, advertiserName, senderRole, senderName, text)
        }
    fun setCallApproval(advertiserId: String, approved: Boolean) =
        perform(if (approved) "Audio/Video calls unlocked for advertiser!" else "Calls locked.") {
            ecoRepo.setAdCallApproval(advertiserId, approved)
        }

    fun submitRecharge(amount: Double, utr: String, screenshot: String) =
        perform("Recharge request submitted for verification!") {
            val name = profile.value?.companyName?.ifBlank { profile.value?.fullName } ?: userDisplayName
            ecoRepo.submitWalletRecharge(name.orEmpty(), amount, utr, screenshot)
        }
    fun submitWithdrawal(amount: Double, payoutDetails: String, guardianConfirmed: Boolean) =
        perform("Withdrawal request submitted!") {
            val name = profile.value?.fullName?.ifBlank { userDisplayName } ?: userDisplayName
            ecoRepo.submitWithdrawalRequest(
                name,
                amount,
                payoutDetails,
                guardianConfirmed,
                platformSettings.value.commissionPercent
            )
        }
    fun adminUpdateTx(tx: WalletTransaction, status: TxStatus) =
        perform("Transaction marked ${status.label}") { ecoRepo.adminUpdateTransactionStatus(tx, status) }

    fun seedDemoData() = perform("Sample projects & community posts added!") {
        val name = profile.value?.fullName?.ifBlank { userDisplayName } ?: userDisplayName
        ecoRepo.seedDemoWorkspace(name)
    }

    // --- Phase 4 Actions ---
    fun toggleCareerStep(trackId: String, step: String) {
        val current = careerProgress.value.firstOrNull { it.trackId == trackId }
        val updatedSteps = current?.completedSteps.orEmpty().toMutableList().apply {
            if (contains(step)) remove(step) else add(step)
        }
        perform("") { phase4Repo.saveCareerProgress(trackId, updatedSteps, current?.notes.orEmpty()) }
    }

    fun saveCareerNotes(trackId: String, notes: String) {
        val current = careerProgress.value.firstOrNull { it.trackId == trackId }
        perform("Career notes saved!") {
            phase4Repo.saveCareerProgress(trackId, current?.completedSteps.orEmpty(), notes)
        }
    }

    fun saveScholarshipEvent(item: ScholarshipEvent) =
        perform("Scholarship/Event saved!") { phase4Repo.saveScholarshipEvent(item) }

    fun deleteScholarshipEvent(id: String) =
        perform("Scholarship/Event removed") { phase4Repo.deleteScholarshipEvent(id) }

    fun addAttendanceSubject(subjectName: String) =
        perform("Subject added to Attendance Tracker!") { phase4Repo.addAttendanceSubject(subjectName) }

    fun markAttendance(recordId: String, present: Boolean) =
        perform("") { phase4Repo.markAttendance(recordId, present) }

    fun deleteAttendanceSubject(recordId: String) =
        perform("Subject removed") { phase4Repo.deleteAttendanceSubject(recordId) }

    fun addBudgetEntry(entry: BudgetEntry) =
        perform("Budget entry saved!") { phase4Repo.addBudgetEntry(entry) }

    fun deleteBudgetEntry(entryId: String) =
        perform("Entry removed") { phase4Repo.deleteBudgetEntry(entryId) }

    fun addLanguageLog(language: String, minutes: Long) =
        perform("Logged $minutes min of $language practice!") {
            phase4Repo.addLanguageLog(language, minutes, ImageHelper.formatShortDate(System.currentTimeMillis()))
        }

    fun addCertificate(item: CertificateItem) =
        perform("Certificate saved to Vault!") { phase4Repo.addCertificate(item) }

    fun deleteCertificate(certId: String) =
        perform("Certificate deleted") { phase4Repo.deleteCertificate(certId) }

    fun submitSupportTicket(issueType: String, description: String) =
        perform("Support ticket submitted!") {
            val name = profile.value?.fullName?.ifBlank { userDisplayName } ?: userDisplayName
            phase4Repo.createSupportTicket(name, activeRole.value.name, issueType, description)
        }

    fun replySupportTicket(ticketId: String, reply: String, markResolved: Boolean) =
        perform(if (markResolved) "Ticket resolved!" else "Reply sent!") {
            phase4Repo.replySupportTicket(ticketId, reply, markResolved)
        }

    fun sendBroadcastNotification(title: String, message: String) =
        perform("Broadcast notification sent!") {
            phase4Repo.sendBroadcastNotification(title, message)
        }

    fun deleteNotification(notifId: String) =
        perform("Notification removed") { phase4Repo.deleteNotification(notifId) }
}
