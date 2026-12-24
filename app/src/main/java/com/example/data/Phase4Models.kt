package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class CareerResource(val label: String, val url: String)

data class CareerTrack(
    val id: String,
    val title: String,
    val category: String,
    val badge: String,
    val eligibility: String,
    val examPattern: String,
    val roadmapSteps: List<String>,
    val checklistItems: List<String>,
    val freeResources: List<CareerResource>
)

val CAREER_CATEGORIES = listOf("All", "Government & Defence", "Professional", "Practical Skills")

val CAREER_TRACKS = listOf(
    CareerTrack(
        id = "nda",
        title = "NDA (National Defence Academy)",
        category = "Government & Defence",
        badge = "Defence",
        eligibility = "Age 16.5–19.5 yrs • Class 12 appearing/passed (PCM required for Air Force & Navy).",
        examPattern = "Written Exam: Maths (300) + GAT (600) = 900 marks • 5-day SSB Interview (900 marks).",
        roadmapSteps = listOf(
            "Master Class 11–12 NCERT Mathematics & Physics fundamentals",
            "Build daily English reading + current affairs habit for GAT",
            "Practice previous 10 years UPSC NDA question papers timed",
            "Train daily running, push-ups & stamina for SSB physicals",
            "Prepare PPDT, OIR, WAT, SRT & personal interview stories"
        ),
        checklistItems = listOf(
            "Complete NCERT Maths Algebra & Calculus",
            "Complete GAT English Grammar & Vocabulary",
            "Revise Indian History, Geography & Polity basics",
            "Solve 5 past NDA mock papers",
            "Build 1600m run stamina under 6:30 min"
        ),
        freeResources = listOf(
            CareerResource("UPSC Official NDA Portal", "https://upsc.gov.in"),
            CareerResource("NCERT Official Textbooks", "https://ncert.nic.in/textbook.php")
        )
    ),
    CareerTrack(
        id = "upsc",
        title = "UPSC Civil Services (IAS/IPS)",
        category = "Government & Defence",
        badge = "Civil Services",
        eligibility = "Graduation in any stream • Age 21–32 yrs (relaxations as per official norms).",
        examPattern = "Prelims (GS + CSAT) → Mains (9 descriptive papers) → Personality Interview (275 marks).",
        roadmapSteps = listOf(
            "Start early with Class 6–12 NCERT History, Geography, Polity & Economics",
            "Read one national newspaper daily & make concise issue notes",
            "Pick one Optional Subject aligned with your genuine interest",
            "Practice daily answer writing (150–250 words) & CSAT comprehension",
            "Attempt full-length Prelims & Mains test series"
        ),
        checklistItems = listOf(
            "Read NCERT Polity (Class 9–12)",
            "Read NCERT History (Class 6–12)",
            "Read NCERT Geography (Class 6–12)",
            "Complete daily current affairs notes (30 days)",
            "Write 5 practice Mains GS answers"
        ),
        freeResources = listOf(
            CareerResource("UPSC Official Website", "https://upsc.gov.in"),
            CareerResource("PIB India News", "https://pib.gov.in")
        )
    ),
    CareerTrack(
        id = "ssc",
        title = "SSC (CGL / CHSL / MTS)",
        category = "Government & Defence",
        badge = "Govt Jobs",
        eligibility = "CHSL: Class 12 pass (18–27 yrs) • CGL: Graduation (18–32 yrs) • MTS: Class 10 pass.",
        examPattern = "Tier-1 (Objective CBT: Quant, Reasoning, English, GK) → Tier-2 CBT + Typing/Skill Test.",
        roadmapSteps = listOf(
            "Build fast arithmetic speed (tables, squares, percentages, ratios)",
            "Practice Reasoning puzzles daily for high accuracy",
            "Strengthen English grammar rules, idioms & reading comprehension",
            "Cover static GK + last 6 months current affairs",
            "Take timed mocks focusing on accuracy over guesswork"
        ),
        checklistItems = listOf(
            "Master Percentage, Ratio & Profit/Loss",
            "Complete 20 Reasoning topic drills",
            "Memorize 200 high-frequency vocab words",
            "Revise Indian Constitution & Science one-liners",
            "Practice typing speed (35 WPM English)"
        ),
        freeResources = listOf(
            CareerResource("SSC Official Portal", "https://ssc.gov.in")
        )
    ),
    CareerTrack(
        id = "railway",
        title = "Railway (RRB NTPC / Group D / ALP)",
        category = "Government & Defence",
        badge = "Railways",
        eligibility = "Group D: Class 10/ITI • NTPC UG: Class 12 • NTPC Grad: Degree • ALP: ITI/Diploma/Engg.",
        examPattern = "CBT-1 (Maths, Reasoning, General Awareness/Science) → CBT-2 → PET/CBAT as applicable.",
        roadmapSteps = listOf(
            "Cover Class 9–10 NCERT Science (Physics, Chemistry, Biology) deeply",
            "Practice Railway Maths & Reasoning previous year shifts",
            "Follow daily railway & national current affairs",
            "Build physical fitness if applying for PET posts"
        ),
        checklistItems = listOf(
            "Complete NCERT Class 9–10 Science",
            "Revise Railway Maths core chapters",
            "Solve 3 full RRB CBT-1 mock tests",
            "Build 1km running endurance"
        ),
        freeResources = listOf(
            CareerResource("Indian Railways RRB Portal", "https://www.indianrailways.gov.in")
        )
    ),
    CareerTrack(
        id = "jee",
        title = "Engineering (JEE Main & Advanced)",
        category = "Professional",
        badge = "STEM",
        eligibility = "Class 12 with Physics, Chemistry & Mathematics (check JoSAA/NTA board criteria).",
        examPattern = "JEE Main (300 marks: PCM MCQs + Numericals) → Top qualifiers take JEE Advanced.",
        roadmapSteps = listOf(
            "Build rock-solid NCERT concept clarity in Physics, Chemistry & Maths",
            "Solve graded problems daily — maintain a Mistake Notebook",
            "Revise formulas every weekend and take chapter tests",
            "Shift to full 3-hour CBT mock tests 4 months before exam"
        ),
        checklistItems = listOf(
            "Complete NCERT Chemistry line-by-line",
            "Finish Physics Mechanics & Electrodynamics",
            "Finish Maths Calculus & Coordinate Geometry",
            "Maintain active Mistake Notebook",
            "Attempt 5 full 3-hour mock tests"
        ),
        freeResources = listOf(
            CareerResource("NTA JEE Main Official", "https://jeemain.nta.nic.in"),
            CareerResource("NCERT Exemplar Problems", "https://ncert.nic.in/exemplar-problems.php")
        )
    ),
    CareerTrack(
        id = "neet",
        title = "Medical (NEET UG)",
        category = "Professional",
        badge = "Medical",
        eligibility = "Class 12 with Physics, Chemistry, Biology/Biotech & English • Min age 17 yrs.",
        examPattern = "720 marks offline MCQ: Biology (360), Physics (180), Chemistry (180) • +4/-1 marking.",
        roadmapSteps = listOf(
            "Memorize & understand every NCERT Biology line, diagram & table",
            "Master Organic & Inorganic Chemistry NCERT reactions",
            "Practice Physics numericals daily to remove math fear",
            "Track OMR bubbling speed & negative marking in mocks"
        ),
        checklistItems = listOf(
            "Revise NCERT Biology Class 11 (2x)",
            "Revise NCERT Biology Class 12 (2x)",
            "Master Chemistry NCERT Named Reactions",
            "Solve Physics PYQs (last 10 years)",
            "Take 5 timed OMR mock tests"
        ),
        freeResources = listOf(
            CareerResource("NTA NEET Official", "https://neet.nta.nic.in"),
            CareerResource("NCERT Biology Textbooks", "https://ncert.nic.in/textbook.php")
        )
    ),
    CareerTrack(
        id = "business",
        title = "Business & Entrepreneurship",
        category = "Professional",
        badge = "Startup",
        eligibility = "Open to all students (Classes 6–12 & college) — zero degree barrier to learn.",
        examPattern = "Skill-based path: Problem Discovery → Prototype → Customer Feedback → Revenue & Finance.",
        roadmapSteps = listOf(
            "Learn basic accounting, unit economics, profit margins & pricing",
            "Identify a real everyday problem faced by students or local shops",
            "Build a low-cost MVP and talk to 10 real potential users",
            "Learn ethical marketing, communication & customer retention",
            "Explore IPMAT / CUET / B.Com / BBA / Startup competitions"
        ),
        checklistItems = listOf(
            "Understand Revenue, Cost & Profit Margin",
            "Write 1-page problem & solution canvas",
            "Interview 5 potential users about a real problem",
            "Pitch a 2-minute idea to friends or teacher"
        ),
        freeResources = listOf(
            CareerResource("Startup India Learning", "https://www.startupindia.gov.in")
        )
    ),
    CareerTrack(
        id = "english",
        title = "English Speaking & Fluency",
        category = "Practical Skills",
        badge = "Communication",
        eligibility = "Open to Classes 6–12 • Daily 20 minutes practice recommended.",
        examPattern = "Fluency milestones: Vocabulary → Grammar → Listening → Daily Speaking → Storytelling.",
        roadmapSteps = listOf(
            "Read 1 short English article/story aloud every day",
            "Learn 5 practical phrases instead of memorizing isolated words",
            "Record a 1-minute voice note summarizing your day",
            "Practice speaking with a friend or mirror without fear of mistakes"
        ),
        checklistItems = listOf(
            "Read aloud 10 min/day for 7 days",
            "Learn 35 daily conversational phrases",
            "Watch/listen to 5 English explainers with subtitles",
            "Record five 1-minute self-introductions"
        ),
        freeResources = listOf(
            CareerResource("British Council LearnEnglish", "https://learnenglish.britishcouncil.org")
        )
    ),
    CareerTrack(
        id = "coding",
        title = "Coding & Software Development",
        category = "Practical Skills",
        badge = "Tech Skill",
        eligibility = "Open to Classes 6–12 • Works on laptop or mobile coding apps.",
        examPattern = "Roadmap: Logic & Scratch/Python → Web (HTML/CSS/JS) → Android/Kotlin → Real Projects.",
        roadmapSteps = listOf(
            "Start with Python or JavaScript fundamentals (loops, functions, lists)",
            "Build 3 tiny real projects (calculator, quiz app, portfolio site)",
            "Learn Git & GitHub to showcase projects publicly",
            "Explore Data Structures & Algorithms or Android/Web specialization"
        ),
        checklistItems = listOf(
            "Learn Variables, Loops & Functions",
            "Build a CLI Quiz or Calculator project",
            "Create a simple HTML/CSS personal page",
            "Publish first project README on GitHub"
        ),
        freeResources = listOf(
            CareerResource("freeCodeCamp Curriculum", "https://www.freecodecamp.org"),
            CareerResource("Android Developers Training", "https://developer.android.com/courses")
        )
    ),
    CareerTrack(
        id = "communication",
        title = "Communication & Public Speaking",
        category = "Practical Skills",
        badge = "Life Skill",
        eligibility = "Open to all students — essential for SSB, interviews, debates & leadership.",
        examPattern = "Core pillars: Active Listening → Clear Structure → Body Language → Persuasion.",
        roadmapSteps = listOf(
            "Structure every answer using Point → Reason → Example → Summary",
            "Practice calm eye contact, posture & slower clear pacing",
            "Join school debates, anchoring, or morning assembly speeches",
            "Learn respectful disagreement & active listening"
        ),
        checklistItems = listOf(
            "Practice 60-sec impromptu talk on 5 topics",
            "Prepare a crisp 45-sec personal intro",
            "Write & deliver a 3-min structured speech",
            "Practice active listening in group study"
        ),
        freeResources = listOf(
            CareerResource("SWAYAM Free Courses", "https://swayam.gov.in")
        )
    )
)

data class FlashcardItem(val front: String, val back: String, val pronunciation: String)

val LANGUAGE_FLASHCARDS: Map<String, List<FlashcardItem>> = mapOf(
    "English" to listOf(
        FlashcardItem("Perseverance", "Steady effort despite difficulty", "/ˌpɜː.sɪˈvɪə.rəns/"),
        FlashcardItem("Concise", "Short, clear, and to the point", "/kənˈsaɪs/"),
        FlashcardItem("Resilient", "Able to bounce back from setbacks", "/rɪˈzɪl.jənt/"),
        FlashcardItem("Eloquent", "Fluent and persuasive in speaking", "/ˈel.ə.kwənt/")
    ),
    "Mandarin Chinese" to listOf(
        FlashcardItem("你好 (Nǐ hǎo)", "Hello", "nee how"),
        FlashcardItem("谢谢 (Xièxie)", "Thank you", "syeh-syeh"),
        FlashcardItem("学习 (Xuéxí)", "To study / learn", "shweh-shee"),
        FlashcardItem("加油 (Jiāyóu)", "Keep going! You can do it!", "jyah-yoh")
    ),
    "Hindi" to listOf(
        FlashcardItem("संकल्प (Sankalp)", "Firm determination / resolution", "sun-kulp"),
        FlashcardItem("परिश्रम (Parishram)", "Hard work / diligence", "pa-rish-rum"),
        FlashcardItem("धैर्य (Dhairya)", "Patience & composure", "dhair-ya"),
        FlashcardItem("संवाद (Samvaad)", "Thoughtful conversation", "sum-vaad")
    ),
    "Spanish" to listOf(
        FlashcardItem("¡Hola!", "Hello", "OH-lah"),
        FlashcardItem("Gracias", "Thank you", "GRAH-syahs"),
        FlashcardItem("Estudiar", "To study", "es-too-DYAHR"),
        FlashcardItem("Éxito", "Success", "EK-see-toh")
    )
)

val BUDGET_CATEGORIES = listOf("Pocket Money", "Food", "Books", "Travel", "Coaching", "Sports", "Project Income", "Other")
val SUPPORT_ISSUE_TYPES = listOf("Technical Issue", "Payment / UTR", "Custom Timetable", "Work Hub", "Ad / Company", "Account / Other")

@Keep
@IgnoreExtraProperties
data class CareerProgress(
    @DocumentId val id: String = "",
    val trackId: String = "",
    val completedSteps: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScholarshipEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val entryType: String = "SCHOLARSHIP", // SCHOLARSHIP or EVENT
    val eligibility: String = "",
    val deadline: String = "",
    val amountOrPrize: String = "",
    val applyUrl: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val subjectName: String = "",
    val presentCount: Long = 0L,
    val absentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalClasses: Long get() = presentCount + absentCount
    val percentage: Float get() = if (totalClasses == 0L) 100f else (presentCount.toFloat() / totalClasses.toFloat()) * 100f
}

@Keep
@IgnoreExtraProperties
data class BudgetEntry(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Food",
    val entryType: String = "EXPENSE", // INCOME or EXPENSE
    val amountInr: Double = 0.0,
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LanguageLog(
    @DocumentId val id: String = "",
    val language: String = "English",
    val minutesPracticed: Long = 0L,
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CertificateItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val issuer: String = "",
    val dateLabel: String = "",
    val imageData: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = "STUDENT",
    val issueType: String = "Technical Issue",
    val description: String = "",
    val status: String = "OPEN", // OPEN or RESOLVED
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

val DEFAULT_SCHOLARSHIPS_EVENTS = listOf(
    ScholarshipEvent(
        id = "def_nmms",
        title = "National Means-cum-Merit Scholarship (NMMSS)",
        entryType = "SCHOLARSHIP",
        eligibility = "Class 8 students in govt/aided schools (official income norms apply)",
        deadline = "Check NSP portal",
        amountOrPrize = "₹12,000 / year",
        applyUrl = "https://scholarships.gov.in",
        description = "Central sector scholarship supporting meritorious students from Class 9 to 12."
    ),
    ScholarshipEvent(
        id = "def_inspire",
        title = "INSPIRE Awards – MANAK",
        entryType = "EVENT",
        eligibility = "Classes 6–10 students with innovative science ideas",
        deadline = "Annual school nomination",
        amountOrPrize = "₹10,000 prototype grant",
        applyUrl = "https://www.inspireawards-dst.gov.in",
        description = "Department of Science & Technology initiative encouraging creative student prototypes."
    ),
    ScholarshipEvent(
        id = "def_nsp",
        title = "National Scholarship Portal (Pre/Post Matric)",
        entryType = "SCHOLARSHIP",
        eligibility = "Classes 6–12 eligible categories per state/central schemes",
        deadline = "Rolling yearly cycles",
        amountOrPrize = "Varies by scheme",
        applyUrl = "https://scholarships.gov.in",
        description = "Single official government portal for verified central and state scholarships."
    )
)
