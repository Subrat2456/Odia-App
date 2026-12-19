package com.subrat.odiasahityayuga.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.subrat.odiasahityayuga.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LiteraryPeriodDao {
    @Query("SELECT * FROM literary_periods ORDER BY orderIndex ASC")
    fun getAllPeriods(): Flow<List<LiteraryPeriodEntity>>

    @Query("SELECT * FROM literary_periods WHERE categoryType = :type ORDER BY orderIndex ASC")
    fun getPeriodsByType(type: String): Flow<List<LiteraryPeriodEntity>>

    @Query("SELECT * FROM literary_periods WHERE id = :id LIMIT 1")
    fun observePeriodById(id: String): Flow<LiteraryPeriodEntity?>

    @Query("SELECT * FROM literary_periods WHERE id = :id LIMIT 1")
    suspend fun getPeriodById(id: String): LiteraryPeriodEntity?

    @Query("SELECT * FROM literary_periods WHERE nameOdia LIKE '%' || :q || '%' OR nameEnglish LIKE '%' || :q || '%' OR summaryOdia LIKE '%' || :q || '%' ORDER BY orderIndex ASC")
    suspend fun searchPeriods(q: String): List<LiteraryPeriodEntity>

    @Query("SELECT COUNT(*) FROM literary_periods")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LiteraryPeriodEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LiteraryPeriodEntity)
}

@Dao
interface WriterDao {
    @Query("SELECT * FROM writers ORDER BY birthYearSort ASC, nameOdia ASC")
    fun getAllWritersChronological(): Flow<List<WriterEntity>>

    @Query("SELECT * FROM writers ORDER BY nameOdia ASC")
    fun getAllWritersAlphabetical(): Flow<List<WriterEntity>>

    @Query("SELECT * FROM writers ORDER BY featuredOrder ASC, birthYearSort ASC LIMIT :limit")
    fun getFeaturedWriters(limit: Int = 10): Flow<List<WriterEntity>>

    @Query("SELECT * FROM writers WHERE periodId = :periodId ORDER BY birthYearSort ASC")
    fun getWritersByPeriod(periodId: String): Flow<List<WriterEntity>>

    @Query("SELECT * FROM writers WHERE id = :id LIMIT 1")
    fun observeWriterById(id: String): Flow<WriterEntity?>

    @Query("SELECT * FROM writers WHERE id = :id LIMIT 1")
    suspend fun getWriterById(id: String): WriterEntity?

    @Query(
        """
        SELECT * FROM writers
        WHERE nameOdia LIKE '%' || :q || '%'
           OR nameEnglish LIKE '%' || :q || '%'
           OR transliterationKeywords LIKE '%' || :q || '%'
           OR literaryTitle LIKE '%' || :q || '%'
           OR primaryGenres LIKE '%' || :q || '%'
           OR awardsSummary LIKE '%' || :q || '%'
           OR genderCategory LIKE '%' || :q || '%'
           OR majorWorksSummary LIKE '%' || :q || '%'
           OR periodNameOdia LIKE '%' || :q || '%'
        ORDER BY birthYearSort ASC
        """
    )
    suspend fun searchWriters(q: String): List<WriterEntity>

    @Query("SELECT COUNT(*) FROM writers")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM writers WHERE verificationStatus = :status")
    suspend fun countByStatus(status: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WriterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WriterEntity)
}

@Dao
interface LiteraryWorkDao {
    @Query("SELECT * FROM literary_works ORDER BY titleOdia ASC")
    fun getAllWorks(): Flow<List<LiteraryWorkEntity>>

    @Query("SELECT * FROM literary_works WHERE hasOriginalText = 1 ORDER BY titleOdia ASC")
    fun getWorksWithOriginalText(): Flow<List<LiteraryWorkEntity>>

    @Query("SELECT * FROM literary_works WHERE writerId = :writerId ORDER BY publicationYear ASC")
    fun getWorksByWriter(writerId: String): Flow<List<LiteraryWorkEntity>>

    @Query("SELECT * FROM literary_works WHERE id = :id LIMIT 1")
    fun observeWorkById(id: String): Flow<LiteraryWorkEntity?>

    @Query("SELECT * FROM literary_works WHERE id = :id LIMIT 1")
    suspend fun getWorkById(id: String): LiteraryWorkEntity?

    @Query(
        """
        SELECT * FROM literary_works
        WHERE titleOdia LIKE '%' || :q || '%'
           OR titleEnglish LIKE '%' || :q || '%'
           OR writerNameOdia LIKE '%' || :q || '%'
           OR genreOdia LIKE '%' || :q || '%'
           OR coreTheme LIKE '%' || :q || '%'
        ORDER BY titleOdia ASC
        """
    )
    suspend fun searchWorks(q: String): List<LiteraryWorkEntity>

    @Query("SELECT COUNT(*) FROM literary_works")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LiteraryWorkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LiteraryWorkEntity)
}

@Dao
interface OriginalTextDao {
    @Query("SELECT * FROM original_text_sections WHERE workId = :workId ORDER BY sectionNumber ASC")
    fun getSectionsForWork(workId: String): Flow<List<OriginalTextSectionEntity>>

    @Query("SELECT * FROM original_text_sections WHERE workId = :workId ORDER BY sectionNumber ASC")
    suspend fun getSectionsForWorkSync(workId: String): List<OriginalTextSectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<OriginalTextSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: OriginalTextSectionEntity)
}

@Dao
interface DictionaryDao {
    @Query("SELECT * FROM dictionary_words ORDER BY wordOdia ASC")
    fun getAllWords(): Flow<List<DictionaryWordEntity>>

    @Query(
        """
        SELECT * FROM dictionary_words
        WHERE wordOdia LIKE '%' || :q || '%'
           OR transliteration LIKE '%' || :q || '%'
           OR simpleMeaning LIKE '%' || :q || '%'
           OR spellingVariants LIKE '%' || :q || '%'
           OR synonyms LIKE '%' || :q || '%'
        ORDER BY wordOdia ASC
        """
    )
    suspend fun searchWords(q: String): List<DictionaryWordEntity>

    @Query("SELECT * FROM dictionary_words WHERE wordOdia = :exactWord LIMIT 1")
    suspend fun findExactWord(exactWord: String): DictionaryWordEntity?

    @Query("SELECT * FROM dictionary_words WHERE id = :id LIMIT 1")
    suspend fun getWordById(id: String): DictionaryWordEntity?

    @Query("SELECT COUNT(*) FROM dictionary_words")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DictionaryWordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DictionaryWordEntity)
}

@Dao
interface GrammarDao {
    @Query("SELECT * FROM grammar_chapters ORDER BY chapterOrder ASC")
    fun getAllChapters(): Flow<List<GrammarChapterEntity>>

    @Query("SELECT * FROM grammar_chapters WHERE id = :id LIMIT 1")
    suspend fun getChapterById(id: String): GrammarChapterEntity?

    @Query(
        """
        SELECT * FROM grammar_chapters
        WHERE titleOdia LIKE '%' || :q || '%'
           OR titleEnglish LIKE '%' || :q || '%'
           OR categoryOdia LIKE '%' || :q || '%'
           OR definitionOdia LIKE '%' || :q || '%'
           OR rulesOdia LIKE '%' || :q || '%'
           OR examplesOdia LIKE '%' || :q || '%'
        ORDER BY chapterOrder ASC
        """
    )
    suspend fun searchGrammar(q: String): List<GrammarChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<GrammarChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: GrammarChapterEntity)
}

@Dao
interface TheoryDao {
    @Query("SELECT * FROM literary_theories ORDER BY orderIndex ASC")
    fun getAllTheories(): Flow<List<LiteraryTheoryEntity>>

    @Query("SELECT * FROM literary_theories WHERE id = :id LIMIT 1")
    suspend fun getTheoryById(id: String): LiteraryTheoryEntity?

    @Query("SELECT * FROM literary_theories WHERE moduleCategory = :category ORDER BY orderIndex ASC")
    fun getTheoriesByCategory(category: String): Flow<List<LiteraryTheoryEntity>>

    @Query(
        """
        SELECT * FROM literary_theories
        WHERE titleOdia LIKE '%' || :q || '%'
           OR titleEnglish LIKE '%' || :q || '%'
           OR theoristName LIKE '%' || :q || '%'
           OR moduleLabelOdia LIKE '%' || :q || '%'
           OR summaryOdia LIKE '%' || :q || '%'
        ORDER BY orderIndex ASC
        """
    )
    suspend fun searchTheories(q: String): List<LiteraryTheoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LiteraryTheoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LiteraryTheoryEntity)
}

@Dao
interface AwardDao {
    @Query("SELECT * FROM literary_awards ORDER BY orderIndex ASC")
    fun getAllAwards(): Flow<List<LiteraryAwardEntity>>

    @Query("SELECT * FROM literary_awards WHERE id = :id LIMIT 1")
    suspend fun getAwardById(id: String): LiteraryAwardEntity?

    @Query("SELECT * FROM award_recipients WHERE awardId = :awardId ORDER BY awardYear DESC")
    fun getRecipientsForAward(awardId: String): Flow<List<AwardRecipientEntity>>

    @Query("SELECT * FROM award_recipients WHERE awardId = :awardId ORDER BY awardYear DESC")
    suspend fun getRecipientsForAwardSync(awardId: String): List<AwardRecipientEntity>

    @Query("SELECT * FROM award_recipients WHERE id = :id LIMIT 1")
    suspend fun getRecipientById(id: String): AwardRecipientEntity?

    @Query("SELECT * FROM award_recipients ORDER BY awardYear DESC")
    fun getAllRecipients(): Flow<List<AwardRecipientEntity>>

    @Query(
        """
        SELECT * FROM literary_awards
        WHERE nameOdia LIKE '%' || :q || '%'
           OR nameEnglish LIKE '%' || :q || '%'
           OR awardingInstitution LIKE '%' || :q || '%'
           OR historyAndObjective LIKE '%' || :q || '%'
        ORDER BY orderIndex ASC
        """
    )
    suspend fun searchAwards(q: String): List<LiteraryAwardEntity>

    @Query("SELECT * FROM award_recipients WHERE recipientNameOdia LIKE '%' || :q || '%' OR recipientNameEnglish LIKE '%' || :q || '%' OR awardedWorkOdia LIKE '%' || :q || '%'")
    suspend fun searchRecipients(q: String): List<AwardRecipientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAwards(items: List<LiteraryAwardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAward(item: LiteraryAwardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipients(items: List<AwardRecipientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipient(item: AwardRecipientEntity)
}

@Dao
interface SyllabusDao {
    @Query("SELECT * FROM syllabi ORDER BY levelCode ASC, semesterOrPaper ASC")
    fun getAllSyllabi(): Flow<List<SyllabusEntity>>

    @Query("SELECT * FROM syllabi WHERE id = :id LIMIT 1")
    suspend fun getSyllabusById(id: String): SyllabusEntity?

    @Query("SELECT * FROM syllabi WHERE levelCode = :level ORDER BY semesterOrPaper ASC")
    fun getSyllabiByLevel(level: String): Flow<List<SyllabusEntity>>

    @Query(
        """
        SELECT * FROM syllabi
        WHERE unitTitle LIKE '%' || :q || '%'
           OR levelLabelOdia LIKE '%' || :q || '%'
           OR universityName LIKE '%' || :q || '%'
           OR semesterOrPaper LIKE '%' || :q || '%'
           OR chaptersSummary LIKE '%' || :q || '%'
        ORDER BY levelCode ASC, semesterOrPaper ASC
        """
    )
    suspend fun searchSyllabi(q: String): List<SyllabusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SyllabusEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SyllabusEntity)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY examYear DESC, marksWeight ASC")
    fun getAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE id = :id LIMIT 1")
    suspend fun getQuestionById(id: String): QuestionEntity?

    @Query("SELECT * FROM questions WHERE linkedType = :type AND linkedId = :id ORDER BY marksWeight ASC")
    fun getQuestionsForItem(type: String, id: String): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE questionFormat IN ('MCQ', 'CHRONOLOGICAL', 'MATCHING', 'ASSERTION_REASON') ORDER BY examYear DESC")
    fun getObjectiveQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE questionFormat IN ('MCQ', 'CHRONOLOGICAL', 'MATCHING', 'ASSERTION_REASON')")
    suspend fun getObjectiveQuestionsSync(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE isOfficialPyq = 1 ORDER BY examYear DESC")
    fun getPyqQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE questionText LIKE '%' || :q || '%' OR descriptiveAnswer LIKE '%' || :q || '%' OR subjectTagOdia LIKE '%' || :q || '%'")
    suspend fun searchQuestions(q: String): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QuestionEntity)
}

@Dao
interface UserStudyDao {
    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllBookmarksSync(): List<BookmarkEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE itemType = :type AND itemId = :id)")
    fun isBookmarked(type: String, id: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE itemType = :type AND itemId = :id")
    suspend fun deleteBookmark(type: String, id: String)

    @Query("SELECT * FROM bookmarks WHERE title LIKE '%' || :q || '%' OR subtitle LIKE '%' || :q || '%' ORDER BY createdAt DESC")
    suspend fun searchBookmarks(q: String): List<BookmarkEntity>

    // Highlights
    @Query("SELECT * FROM highlights ORDER BY createdAt DESC")
    fun getAllHighlights(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE itemId = :itemId ORDER BY createdAt DESC")
    fun getHighlightsForItem(itemId: String): Flow<List<HighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: HighlightEntity)

    @Delete
    suspend fun deleteHighlight(highlight: HighlightEntity)

    // Personal Notes
    @Query("SELECT * FROM personal_notes ORDER BY updatedAt DESC")
    fun getAllNotes(): Flow<List<PersonalNoteEntity>>

    @Query("SELECT * FROM personal_notes")
    suspend fun getAllNotesSync(): List<PersonalNoteEntity>

    @Query("SELECT * FROM personal_notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): PersonalNoteEntity?

    @Query("SELECT * FROM personal_notes WHERE title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%' OR tags LIKE '%' || :q || '%' ORDER BY updatedAt DESC")
    fun searchNotes(q: String): Flow<List<PersonalNoteEntity>>

    @Query("SELECT * FROM personal_notes WHERE title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%' OR tags LIKE '%' || :q || '%' ORDER BY updatedAt DESC")
    suspend fun searchNotesSync(q: String): List<PersonalNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: PersonalNoteEntity): Long

    @Delete
    suspend fun deleteNote(note: PersonalNoteEntity)

    // Reading History
    @Query("SELECT * FROM reading_history ORDER BY lastOpenedAt DESC")
    fun getAllHistory(): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun getRecentHistory(limit: Int = 6): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history WHERE itemType = :type AND itemId = :id LIMIT 1")
    suspend fun getHistoryItem(type: String, id: String): ReadingHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: ReadingHistoryEntity)

    @Query("DELETE FROM reading_history")
    suspend fun clearHistory()

    // Study Goals
    @Query("SELECT * FROM study_goals ORDER BY isCompleted ASC, createdAt DESC")
    fun getAllStudyGoals(): Flow<List<StudyGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyGoal(goal: StudyGoalEntity)

    @Update
    suspend fun updateStudyGoal(goal: StudyGoalEntity)

    @Delete
    suspend fun deleteStudyGoal(goal: StudyGoalEntity)

    // Examination Results
    @Query("SELECT * FROM examination_results ORDER BY completedAt DESC")
    fun getAllExamResults(): Flow<List<ExaminationResultEntity>>

    @Query("SELECT * FROM examination_results")
    suspend fun getAllExamResultsSync(): List<ExaminationResultEntity>

    @Query("SELECT * FROM examination_results WHERE id = :id LIMIT 1")
    suspend fun getExamResultById(id: Long): ExaminationResultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamResult(result: ExaminationResultEntity): Long

    // References & Content Versions
    @Query("SELECT * FROM reference_sources ORDER BY categoryOdia ASC, author ASC")
    fun getAllReferences(): Flow<List<ReferenceSourceEntity>>

    @Query("SELECT * FROM reference_sources WHERE id = :id LIMIT 1")
    suspend fun getReferenceById(id: String): ReferenceSourceEntity?

    @Query(
        """
        SELECT * FROM reference_sources
        WHERE title LIKE '%' || :q || '%'
           OR author LIKE '%' || :q || '%'
           OR publisher LIKE '%' || :q || '%'
           OR categoryOdia LIKE '%' || :q || '%'
        ORDER BY categoryOdia ASC, author ASC
        """
    )
    suspend fun searchReferences(q: String): List<ReferenceSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferences(items: List<ReferenceSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReference(item: ReferenceSourceEntity)

    @Query("SELECT * FROM content_versions ORDER BY installedAt DESC")
    fun getAllContentVersions(): Flow<List<ContentVersionEntity>>

    @Query("SELECT * FROM content_versions WHERE packageId = :packageId LIMIT 1")
    suspend fun getContentVersionSync(packageId: String): ContentVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentVersion(version: ContentVersionEntity)
}
