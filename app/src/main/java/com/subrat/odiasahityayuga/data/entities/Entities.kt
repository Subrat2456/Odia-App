package com.subrat.odiasahityayuga.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "literary_periods",
    indices = [Index(value = ["orderIndex"]), Index(value = ["categoryType"])]
)
data class LiteraryPeriodEntity(
    @PrimaryKey val id: String,
    val orderIndex: Int,
    val nameOdia: String,
    val nameEnglish: String,
    /** HISTORICAL_ERA, LITERARY_MOVEMENT, or GENRE_THEMATIC */
    val categoryType: String,
    val categoryLabelOdia: String,
    val timeRangeOdia: String,
    val startYearApprox: Int,
    val summaryOdia: String,
    val historicalBackground: String,
    val socialConditions: String,
    val politicalBackground: String,
    val religiousInfluences: String,
    val literaryCharacteristics: String,
    val languageStyle: String,
    val majorWritersSummary: String,
    val majorWorksSummary: String,
    val literaryMovementsNote: String,
    val contributions: String,
    val limitations: String,
    val scholarlyDebates: String,
    val examNotes: String,
    val referencesText: String,
    val verificationDate: String
)

@Entity(
    tableName = "writers",
    foreignKeys = [
        ForeignKey(
            entity = LiteraryPeriodEntity::class,
            parentColumns = ["id"],
            childColumns = ["periodId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["periodId"]),
        Index(value = ["nameOdia"]),
        Index(value = ["nameEnglish"]),
        Index(value = ["eraGroup"]),
        Index(value = ["birthYearSort"])
    ]
)
data class WriterEntity(
    @PrimaryKey val id: String,
    val nameOdia: String,
    val nameEnglish: String,
    val transliterationKeywords: String,
    val academicArticleTitle: String,
    val literaryTitle: String,
    val titleAwardedBy: String,
    val aliases: String,
    val penName: String,
    val birthDateOdia: String,
    val birthYearSort: Int,
    val deathDateOdia: String,
    val lifespanOdia: String,
    val birthPlaceOdia: String,
    val fatherName: String,
    val motherName: String,
    val educationSummary: String,
    val professionSummary: String,
    val periodId: String?,
    val periodNameOdia: String,
    /** ANCIENT, MEDIEVAL, MODERN, CONTEMPORARY */
    val eraGroup: String,
    val genderCategory: String,
    val primaryGenres: String,
    val firstWork: String,
    val lastWork: String,
    val majorWorksSummary: String,
    val awardsSummary: String,
    val literaryPhilosophy: String,
    /** VERIFIED, PARTIALLY_DOCUMENTED, AWAITING_VERIFICATION */
    val verificationStatus: String,
    val verificationDate: String,
    /** 8 Learning Modes */
    val modeShortIntro: String,
    val modeSimpleDiscussion: String,
    val modeDetailedDiscussion: String,
    val modeResearchDiscussion: String,
    val modeExamUsefulAnswer: String,
    val modeWordByWordNote: String,
    val modeKeyFacts: String,
    val modeQuickRevision: String,
    /** Full 20-Section Structured Academic Article JSON */
    val articleSectionsJson: String,
    val biographyTableJson: String,
    val bibliographyJson: String,
    val characteristicsJson: String,
    val influencesText: String,
    val languageAndStyleText: String,
    val philosophyDetailedText: String,
    val contributionDetailedText: String,
    val comparisonWithContemporaries: String,
    val awardsDetailedText: String,
    val criticOpinionsText: String,
    val limitationsText: String,
    val conclusionText: String,
    val referencesText: String,
    val featuredOrder: Int = 999
)

@Entity(
    tableName = "literary_works",
    foreignKeys = [
        ForeignKey(
            entity = WriterEntity::class,
            parentColumns = ["id"],
            childColumns = ["writerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["writerId"]), Index(value = ["genreOdia"]), Index(value = ["titleOdia"])]
)
data class LiteraryWorkEntity(
    @PrimaryKey val id: String,
    val writerId: String,
    val writerNameOdia: String,
    val titleOdia: String,
    val titleEnglish: String,
    val genreOdia: String,
    val compositionYear: String,
    val publicationYear: String,
    val editionNotes: String,
    val publisher: String,
    val isPublicDomain: Boolean,
    val hasOriginalText: Boolean,
    val copyrightNotice: String,
    val introduction: String,
    val background: String,
    val titleSignificance: String,
    val coreTheme: String,
    val storySummary: String,
    val majorCharacters: String,
    val characterAnalysis: String,
    val emotionalTheme: String,
    val rasaAndBhava: String,
    val chhanda: String,
    val alankara: String,
    val languageAndStyle: String,
    val symbolsAndImagery: String,
    val socialConsciousness: String,
    val philosophicalConsciousness: String,
    val humanValues: String,
    val literaryImportance: String,
    val criticalEvaluation: String,
    val limitations: String,
    val conclusion: String,
    val referencesText: String,
    val verificationDate: String
)

@Entity(
    tableName = "original_text_sections",
    foreignKeys = [
        ForeignKey(
            entity = LiteraryWorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["workId", "sectionNumber"])]
)
data class OriginalTextSectionEntity(
    @PrimaryKey val id: String,
    val workId: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val mulaPatha: String,
    /** JSON array of {"word": "...", "meaning": "...", "context": "..."} */
    val shabdarthaJson: String,
    val padartha: String,
    val anwaya: String,
    val gadyarupa: String,
    val saralartha: String,
    val bhabartha: String,
    val saramarma: String,
    val byakhya: String,
    val samalochana: String,
    val rasaChhandaAlankara: String
)

@Entity(
    tableName = "dictionary_words",
    indices = [Index(value = ["wordOdia"]), Index(value = ["transliteration"])]
)
data class DictionaryWordEntity(
    @PrimaryKey val id: String,
    val wordOdia: String,
    val transliteration: String,
    val partOfSpeech: String,
    val spellingVariants: String,
    val simpleMeaning: String,
    val contextualMeaning: String,
    val literaryUsage: String,
    val synonyms: String,
    val antonyms: String
)

@Entity(
    tableName = "grammar_chapters",
    indices = [Index(value = ["chapterOrder"])]
)
data class GrammarChapterEntity(
    @PrimaryKey val id: String,
    val chapterOrder: Int,
    val titleOdia: String,
    val titleEnglish: String,
    val categoryOdia: String,
    val definitionOdia: String,
    val rulesOdia: String,
    val examplesOdia: String,
    val exercisesJson: String
)

@Entity(
    tableName = "literary_theories",
    indices = [Index(value = ["moduleCategory"]), Index(value = ["orderIndex"])]
)
data class LiteraryTheoryEntity(
    @PrimaryKey val id: String,
    val orderIndex: Int,
    /** BHASHATATWA, KAVYATATWA, PRACHYA, PASCHATYA, RESEARCH_METHODOLOGY */
    val moduleCategory: String,
    val moduleLabelOdia: String,
    val titleOdia: String,
    val titleEnglish: String,
    val theoristName: String,
    val eraOrPeriod: String,
    val summaryOdia: String,
    val detailedExplanation: String,
    val odiaExamples: String,
    val criticalRelevance: String,
    val referencesText: String
)

@Entity(
    tableName = "literary_awards",
    indices = [Index(value = ["orderIndex"])]
)
data class LiteraryAwardEntity(
    @PrimaryKey val id: String,
    val orderIndex: Int,
    val nameOdia: String,
    val nameEnglish: String,
    val awardingInstitution: String,
    val establishedYear: String,
    val firstOdiaRecipient: String,
    val historyAndObjective: String,
    val officialReference: String
)

@Entity(
    tableName = "award_recipients",
    foreignKeys = [
        ForeignKey(
            entity = LiteraryAwardEntity::class,
            parentColumns = ["id"],
            childColumns = ["awardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["awardId"]), Index(value = ["awardYear"])]
)
data class AwardRecipientEntity(
    @PrimaryKey val id: String,
    val awardId: String,
    val awardYear: Int,
    val recipientNameOdia: String,
    val recipientNameEnglish: String,
    val awardedWorkOdia: String,
    val linkedWriterId: String?
)

@Entity(
    tableName = "syllabi",
    indices = [Index(value = ["levelCode"]), Index(value = ["universityName"])]
)
data class SyllabusEntity(
    @PrimaryKey val id: String,
    val levelCode: String,
    val levelLabelOdia: String,
    val universityName: String,
    val courseName: String,
    val semesterOrPaper: String,
    val unitTitle: String,
    val chaptersSummary: String,
    val linkedPeriodIds: String,
    val linkedWriterIds: String,
    val syllabusVersion: String
)

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["linkedType", "linkedId"]),
        Index(value = ["questionFormat"]),
        Index(value = ["examName", "examYear"])
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    /** WRITER, PERIOD, WORK, GRAMMAR, THEORY, GENERAL */
    val linkedType: String,
    val linkedId: String,
    /** MCQ, CHRONOLOGICAL, MATCHING, ASSERTION_REASON, ONE_MARK, TWO_MARK, FIVE_MARK, TEN_MARK, FIFTEEN_MARK, TWENTY_MARK, SHORT_NOTE */
    val questionFormat: String,
    val marksWeight: Int,
    val examName: String,
    val examYear: Int,
    val isOfficialPyq: Boolean,
    val subjectTagOdia: String,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOptionIndex: Int,
    val descriptiveAnswer: String,
    val explanation: String,
    val sourceCitation: String
)

@Entity(tableName = "examination_results")
data class ExaminationResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examTitle: String,
    val examMode: String,
    val totalQuestions: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val score: Int,
    val maxScore: Int,
    val accuracyPercent: Float,
    val durationSeconds: Long,
    val subjectBreakdownJson: String,
    val wrongReviewJson: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["itemType", "itemId"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** WRITER, WORK, PERIOD, QUESTION, THEORY */
    val itemType: String,
    val itemId: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "highlights",
    indices = [Index(value = ["itemId"])]
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemType: String,
    val itemId: String,
    val itemTitle: String,
    val sectionTitle: String,
    val highlightedText: String,
    val noteText: String,
    val colorHex: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "personal_notes")
data class PersonalNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val linkedItemType: String,
    val linkedItemId: String,
    val linkedItemTitle: String,
    val title: String,
    val content: String,
    val tags: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reading_history",
    indices = [Index(value = ["itemType", "itemId"], unique = true)]
)
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemType: String,
    val itemId: String,
    val title: String,
    val subtitle: String,
    val scrollPosition: Int,
    val progressPercent: Int,
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_goals")
data class StudyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetExam: String,
    val targetDateLabel: String,
    val dailyMinutesTarget: Int,
    val completedMinutesToday: Int,
    val subjectsSummary: String,
    val revisionNotes: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reference_sources")
data class ReferenceSourceEntity(
    @PrimaryKey val id: String,
    val author: String,
    val title: String,
    val publisher: String,
    val editionAndYear: String,
    val categoryOdia: String,
    val urlOrArchive: String,
    val verificationDate: String
)

@Entity(tableName = "content_versions")
data class ContentVersionEntity(
    @PrimaryKey val packageId: String,
    val packageTitleOdia: String,
    val versionName: String,
    val installedAt: Long,
    val writerCount: Int,
    val workCount: Int,
    val periodCount: Int,
    val questionCount: Int,
    val statusLabel: String
)
