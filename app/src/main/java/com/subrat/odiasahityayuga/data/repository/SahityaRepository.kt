package com.subrat.odiasahityayuga.data.repository

import com.subrat.odiasahityayuga.data.database.OdiaSahityaDatabase
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.data.importer.ContentImporter
import com.subrat.odiasahityayuga.data.importer.PackageImportResult
import com.subrat.odiasahityayuga.domain.models.ContentInventorySummary
import com.subrat.odiasahityayuga.domain.models.DailyLiteraryFact
import com.subrat.odiasahityayuga.domain.models.GlobalSearchResult
import com.subrat.odiasahityayuga.domain.models.InitStatus
import com.subrat.odiasahityayuga.utils.AcademicUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class SahityaRepository(
    private val db: OdiaSahityaDatabase,
    private val importer: ContentImporter
) {
    private val _initStatus = MutableStateFlow<InitStatus>(
        InitStatus.Loading(0, "ଓଡ଼ିଆ ସାହିତ୍ୟ କୋଷ ଆରମ୍ଭ ହେଉଛି...")
    )
    val initStatus: StateFlow<InitStatus> = _initStatus.asStateFlow()

    suspend fun ensureInitialized() {
        if (_initStatus.value is InitStatus.Ready) return
        runCatching {
            importer.initializeDatabaseIfNeeded { progress, message ->
                _initStatus.value = InitStatus.Loading(progress, message)
            }
            _initStatus.value = InitStatus.Ready
        }.onFailure { ex ->
            _initStatus.value = InitStatus.Error(
                "ତଥ୍ୟଭଣ୍ଡାର ଆରମ୍ଭ କରିବାରେ ତ୍ରୁଟି: ${ex.localizedMessage ?: "ଅଜଣା ତ୍ରୁଟି"}"
            )
        }
    }

    // Literary Periods
    val allPeriods: Flow<List<LiteraryPeriodEntity>> = db.literaryPeriodDao().getAllPeriods()
    fun observePeriod(id: String): Flow<LiteraryPeriodEntity?> = db.literaryPeriodDao().observePeriodById(id)
    suspend fun getPeriodById(id: String): LiteraryPeriodEntity? = db.literaryPeriodDao().getPeriodById(id)

    // Writers
    val writersChronological: Flow<List<WriterEntity>> = db.writerDao().getAllWritersChronological()
    val writersAlphabetical: Flow<List<WriterEntity>> = db.writerDao().getAllWritersAlphabetical()
    val featuredWriters: Flow<List<WriterEntity>> = db.writerDao().getFeaturedWriters(10)
    fun getWritersByPeriod(periodId: String): Flow<List<WriterEntity>> = db.writerDao().getWritersByPeriod(periodId)
    fun observeWriter(id: String): Flow<WriterEntity?> = db.writerDao().observeWriterById(id)
    suspend fun getWriterById(id: String): WriterEntity? = db.writerDao().getWriterById(id)

    // Works & Original Texts
    val allWorks: Flow<List<LiteraryWorkEntity>> = db.literaryWorkDao().getAllWorks()
    val worksWithOriginalText: Flow<List<LiteraryWorkEntity>> = db.literaryWorkDao().getWorksWithOriginalText()
    fun getWorksByWriter(writerId: String): Flow<List<LiteraryWorkEntity>> = db.literaryWorkDao().getWorksByWriter(writerId)
    fun observeWork(id: String): Flow<LiteraryWorkEntity?> = db.literaryWorkDao().observeWorkById(id)
    fun getOriginalTextSections(workId: String): Flow<List<OriginalTextSectionEntity>> =
        db.originalTextDao().getSectionsForWork(workId)

    // Dictionary, Grammar, Theory, Awards, Syllabi
    val allDictionaryWords: Flow<List<DictionaryWordEntity>> = db.dictionaryDao().getAllWords()
    suspend fun searchDictionary(q: String): List<DictionaryWordEntity> =
        db.dictionaryDao().searchWords(AcademicUtils.normalizeSearchQuery(q))
    suspend fun lookupExactWord(word: String): DictionaryWordEntity? {
        val cleaned = word.trim().trim('।', ',', '.', ';', ':', '?', '!', '“', '”', '‘', '’', '(', ')')
        return db.dictionaryDao().findExactWord(cleaned)
            ?: db.dictionaryDao().searchWords(cleaned).firstOrNull()
    }

    suspend fun getDictionaryWordById(id: String): DictionaryWordEntity? = db.dictionaryDao().getWordById(id)

    val allGrammarChapters: Flow<List<GrammarChapterEntity>> = db.grammarDao().getAllChapters()
    suspend fun getGrammarChapterById(id: String): GrammarChapterEntity? = db.grammarDao().getChapterById(id)
    val allTheories: Flow<List<LiteraryTheoryEntity>> = db.theoryDao().getAllTheories()
    suspend fun getTheoryById(id: String): LiteraryTheoryEntity? = db.theoryDao().getTheoryById(id)
    fun getTheoriesByCategory(cat: String): Flow<List<LiteraryTheoryEntity>> = db.theoryDao().getTheoriesByCategory(cat)
    val allAwards: Flow<List<LiteraryAwardEntity>> = db.awardDao().getAllAwards()
    suspend fun getAwardById(id: String): LiteraryAwardEntity? = db.awardDao().getAwardById(id)
    fun getAwardRecipients(awardId: String): Flow<List<AwardRecipientEntity>> = db.awardDao().getRecipientsForAward(awardId)
    suspend fun getAwardRecipientsSync(awardId: String): List<AwardRecipientEntity> = db.awardDao().getRecipientsForAwardSync(awardId)
    suspend fun getAwardRecipientById(id: String): AwardRecipientEntity? = db.awardDao().getRecipientById(id)
    val allAwardRecipients: Flow<List<AwardRecipientEntity>> = db.awardDao().getAllRecipients()
    val allSyllabi: Flow<List<SyllabusEntity>> = db.syllabusDao().getAllSyllabi()
    suspend fun getSyllabusById(id: String): SyllabusEntity? = db.syllabusDao().getSyllabusById(id)

    // Questions & Exam Results
    val allQuestions: Flow<List<QuestionEntity>> = db.questionDao().getAllQuestions()
    val objectiveQuestions: Flow<List<QuestionEntity>> = db.questionDao().getObjectiveQuestions()
    val pyqQuestions: Flow<List<QuestionEntity>> = db.questionDao().getPyqQuestions()
    fun getQuestionsForItem(type: String, id: String): Flow<List<QuestionEntity>> =
        db.questionDao().getQuestionsForItem(type, id)
    suspend fun getObjectiveQuestionsSync(): List<QuestionEntity> = db.questionDao().getObjectiveQuestionsSync()
    suspend fun getQuestionById(id: String): QuestionEntity? = db.questionDao().getQuestionById(id)
    suspend fun getWorkById(id: String): LiteraryWorkEntity? = db.literaryWorkDao().getWorkById(id)

    val allExamResults: Flow<List<ExaminationResultEntity>> = db.userStudyDao().getAllExamResults()
    suspend fun getExamResultById(id: Long): ExaminationResultEntity? = db.userStudyDao().getExamResultById(id)
    suspend fun saveExamResult(result: ExaminationResultEntity): Long = db.userStudyDao().insertExamResult(result)

    // Bookmarks, Highlights, Notes, History, Study Goals
    val allBookmarks: Flow<List<BookmarkEntity>> = db.userStudyDao().getAllBookmarks()
    fun isBookmarked(type: String, id: String): Flow<Boolean> = db.userStudyDao().isBookmarked(type, id)
    suspend fun toggleBookmark(type: String, id: String, title: String, subtitle: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            db.userStudyDao().deleteBookmark(type, id)
        } else {
            db.userStudyDao().upsertBookmark(
                BookmarkEntity(itemType = type, itemId = id, title = title, subtitle = subtitle)
            )
        }
    }
    suspend fun removeBookmark(type: String, id: String) = db.userStudyDao().deleteBookmark(type, id)

    val allHighlights: Flow<List<HighlightEntity>> = db.userStudyDao().getAllHighlights()
    fun getHighlightsForItem(itemId: String): Flow<List<HighlightEntity>> = db.userStudyDao().getHighlightsForItem(itemId)
    suspend fun addHighlight(h: HighlightEntity) = db.userStudyDao().insertHighlight(h)
    suspend fun deleteHighlight(h: HighlightEntity) = db.userStudyDao().deleteHighlight(h)

    val allNotes: Flow<List<PersonalNoteEntity>> = db.userStudyDao().getAllNotes()
    fun searchNotes(q: String): Flow<List<PersonalNoteEntity>> = db.userStudyDao().searchNotes(q)
    suspend fun getNoteById(id: Long): PersonalNoteEntity? = db.userStudyDao().getNoteById(id)
    suspend fun saveNote(note: PersonalNoteEntity): Long = db.userStudyDao().upsertNote(note)
    suspend fun deleteNote(note: PersonalNoteEntity) = db.userStudyDao().deleteNote(note)

    val allReadingHistory: Flow<List<ReadingHistoryEntity>> = db.userStudyDao().getAllHistory()
    val recentReadingHistory: Flow<List<ReadingHistoryEntity>> = db.userStudyDao().getRecentHistory(5)
    suspend fun getHistoryItem(type: String, id: String): ReadingHistoryEntity? =
        db.userStudyDao().getHistoryItem(type, id)
    suspend fun recordReadingProgress(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        scrollPosition: Int,
        progressPercent: Int
    ) {
        db.userStudyDao().upsertHistory(
            ReadingHistoryEntity(
                itemType = itemType,
                itemId = itemId,
                title = title,
                subtitle = subtitle,
                scrollPosition = scrollPosition,
                progressPercent = progressPercent.coerceIn(0, 100),
                lastOpenedAt = System.currentTimeMillis()
            )
        )
    }
    suspend fun clearReadingHistory() = db.userStudyDao().clearHistory()

    val allStudyGoals: Flow<List<StudyGoalEntity>> = db.userStudyDao().getAllStudyGoals()
    suspend fun saveStudyGoal(goal: StudyGoalEntity) = db.userStudyDao().upsertStudyGoal(goal)
    suspend fun deleteStudyGoal(goal: StudyGoalEntity) = db.userStudyDao().deleteStudyGoal(goal)

    val allReferences: Flow<List<ReferenceSourceEntity>> = db.userStudyDao().getAllReferences()
    suspend fun getReferenceById(id: String): ReferenceSourceEntity? = db.userStudyDao().getReferenceById(id)
    val allContentVersions: Flow<List<ContentVersionEntity>> = db.userStudyDao().getAllContentVersions()

    suspend fun addPeriod(period: LiteraryPeriodEntity) = db.literaryPeriodDao().insert(period)
    suspend fun addWriter(writer: WriterEntity) = db.writerDao().insert(writer)
    suspend fun addWork(work: LiteraryWorkEntity) = db.literaryWorkDao().insert(work)
    suspend fun addOriginalTextSection(section: OriginalTextSectionEntity) = db.originalTextDao().insert(section)
    suspend fun addDictionaryWord(word: DictionaryWordEntity) = db.dictionaryDao().insert(word)
    suspend fun addGrammarChapter(chapter: GrammarChapterEntity) = db.grammarDao().insert(chapter)
    suspend fun addTheory(theory: LiteraryTheoryEntity) = db.theoryDao().insert(theory)
    suspend fun addAward(award: LiteraryAwardEntity) = db.awardDao().insertAward(award)
    suspend fun addAwardRecipient(recipient: AwardRecipientEntity) = db.awardDao().insertRecipient(recipient)
    suspend fun addSyllabus(syllabus: SyllabusEntity) = db.syllabusDao().insert(syllabus)
    suspend fun addQuestion(question: QuestionEntity) = db.questionDao().insert(question)
    suspend fun addBookmark(bookmark: BookmarkEntity) = db.userStudyDao().upsertBookmark(bookmark)
    suspend fun addReference(reference: ReferenceSourceEntity) = db.userStudyDao().insertReference(reference)

    suspend fun importOfflinePackage(rawJson: String): PackageImportResult =
        importer.importExternalPackageJson(rawJson)

    suspend fun globalSearch(rawQuery: String): GlobalSearchResult = withContext(Dispatchers.IO) {
        val q = AcademicUtils.normalizeSearchQuery(rawQuery)
        if (q.isBlank()) return@withContext GlobalSearchResult()
        GlobalSearchResult(
            periods = db.literaryPeriodDao().searchPeriods(q),
            writers = db.writerDao().searchWriters(q),
            works = db.literaryWorkDao().searchWorks(q),
            words = db.dictionaryDao().searchWords(q),
            grammarChapters = db.grammarDao().searchGrammar(q),
            theories = db.theoryDao().searchTheories(q),
            awards = db.awardDao().searchAwards(q),
            recipients = db.awardDao().searchRecipients(q),
            syllabi = db.syllabusDao().searchSyllabi(q),
            questions = db.questionDao().searchQuestions(q),
            notes = db.userStudyDao().searchNotesSync(q),
            bookmarks = db.userStudyDao().searchBookmarks(q),
            references = db.userStudyDao().searchReferences(q)
        )
    }

    suspend fun getContentInventory(): ContentInventorySummary = withContext(Dispatchers.IO) {
        ContentInventorySummary(
            verifiedWriters = db.writerDao().countByStatus("VERIFIED"),
            partiallyDocumentedWriters = db.writerDao().countByStatus("PARTIALLY_DOCUMENTED"),
            awaitingVerificationWriters = db.writerDao().countByStatus("AWAITING_VERIFICATION"),
            totalPeriods = db.literaryPeriodDao().count(),
            totalWorks = db.literaryWorkDao().count(),
            totalQuestions = db.questionDao().count(),
            totalDictionaryWords = db.dictionaryDao().count(),
            plannedExpansionsNote = "ଏହି ସଂସ୍କରଣରେ ପ୍ରାଚୀନ ଚର୍ଯ୍ୟାପଦଠାରୁ ସମକାଳୀନ ଓଡ଼ିଆ ସାହିତ୍ୟ ପର୍ଯ୍ୟନ୍ତ ପ୍ରାମାଣିକ ପ୍ରବନ୍ଧ ସଂଯୋଜିତ ହୋଇଛି। ଅତିରିକ୍ତ ଆଞ୍ଚଳିକ, ଦଳିତ, ଆଦିବାସୀ ଓ ସମକାଳୀନ ସାହିତ୍ୟିକମାନଙ୍କୁ ଅଫଲାଇନ୍ ପ୍ୟାକେଜ୍ ମାଧ୍ୟମରେ ପରବର୍ତ୍ତୀ ପର୍ଯ୍ୟାୟରେ ଯୋଡ଼ାଯାଇପାରିବ।"
        )
    }

    suspend fun exportUserDataBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "Odia Sahitya Yuga")
        root.put("backupVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val notesArr = JSONArray()
        db.userStudyDao().getAllNotesSync().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("linkedItemType", n.linkedItemType)
                put("linkedItemId", n.linkedItemId)
                put("linkedItemTitle", n.linkedItemTitle)
                put("title", n.title)
                put("content", n.content)
                put("tags", n.tags)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("notes", notesArr)

        val bmArr = JSONArray()
        db.userStudyDao().getAllBookmarksSync().forEach { b ->
            bmArr.put(JSONObject().apply {
                put("itemType", b.itemType)
                put("itemId", b.itemId)
                put("title", b.title)
                put("subtitle", b.subtitle)
                put("createdAt", b.createdAt)
            })
        }
        root.put("bookmarks", bmArr)
        root.toString(2)
    }

    fun getDailyLiteraryFact(): DailyLiteraryFact {
        val facts = listOf(
            DailyLiteraryFact(
                titleOdia = "ଓଡ଼ିଆ ଭାଷାର ଶାସ୍ତ୍ରୀୟ ମାନ୍ୟତା",
                factOdia = "୨୦୧୪ ମସିହା ଫେବୃଆରୀ ୨୦ ତାରିଖରେ ଭାରତ ସରକାର ଓଡ଼ିଆ ଭାଷାକୁ ଭାରତର ଷଷ୍ଠ ଶାସ୍ତ୍ରୀୟ ଭାଷା (Classical Language) ଭାବରେ ସ୍ୱୀକୃତି ପ୍ରଦାନ କରିଥିଲେ। ଓଡ଼ିଆର ପ୍ରାଚୀନ ଶିଳାଲେଖ ଓ ଅବିଚ୍ଛିନ୍ନ ସାହିତ୍ୟିକ ପରମ୍ପରା ଏହାର ପ୍ରମୁଖ ଆଧାର।",
                sourceOdia = "ଭାରତ ସରକାରଙ୍କ ସଂସ୍କୃତି ମନ୍ତ୍ରଣାଳୟ ବିଜ୍ଞପ୍ତି (୨୦୧୪)"
            ),
            DailyLiteraryFact(
                titleOdia = "ଆଦିକବି ସାରଳା ଦାସଙ୍କ ମହାଭାରତ",
                factOdia = "ପଞ୍ଚଦଶ ଶତାବ୍ଦୀରେ ସୂର୍ଯ୍ୟବଂଶୀ ଗଜପତି କପିଳେନ୍ଦ୍ର ଦେବଙ୍କ ରାଜତ୍ୱ କାଳରେ ଆଦିକବି ସାରଳା ଦାସ ଦାଣ୍ଡିବୃତ୍ତରେ ଓଡ଼ିଆ ମହାଭାରତ ରଚନା କରି ଓଡ଼ିଆ ଭାଷାକୁ ସାହିତ୍ୟିକ ମର୍ଯ୍ୟାଦା ପ୍ରଦାନ କରିଥିଲେ।",
                sourceOdia = "ଡ. ଆର୍ତ୍ତବଲ୍ଲଭ ମହାନ୍ତି (ସମ୍ପାଦିତ) ସାରଳା ମହାଭାରତ",
                linkedWriterId = "sarala_das"
            ),
            DailyLiteraryFact(
                titleOdia = "ଆଧୁନିକ ଓଡ଼ିଆ କାବ୍ୟର ପ୍ରବର୍ତ୍ତକ ରାଧାନାଥ ରାୟ",
                factOdia = "କବିବର ରାଧାନାଥ ରାୟ ‘ମହାଯାତ୍ରା’ କାବ୍ୟରେ ଓଡ଼ିଆ ସାହିତ୍ୟରେ ପ୍ରଥମ ଥର ପାଇଁ ଅମିତ୍ରାକ୍ଷର ଛନ୍ଦର ସଫଳ ପ୍ରୟୋଗ କରିଥିଲେ ଏବଂ ‘ଚିଲିକା’ ଖଣ୍ଡକାବ୍ୟରେ ଓଡ଼ିଶାର ପ୍ରକୃତିକୁ ଅମର କରିଦେଇଥିଲେ।",
                sourceOdia = "ଡ. ନଟବର ସାମନ୍ତରାୟ — ଓଡ଼ିଆ ସାହିତ୍ୟର ଇତିହାସ (୧୮୦୩–୧୯୨୦)",
                linkedWriterId = "radhanath_ray"
            ),
            DailyLiteraryFact(
                titleOdia = "ପ୍ରଥମ ଆଧୁନିକ ଓଡ଼ିଆ କ୍ଷୁଦ୍ରଗଳ୍ପ ‘ରେବତୀ’",
                factOdia = "୧୮୯୮ ମସିହାରେ ‘ଉତ୍କଳ ସାହିତ୍ୟ’ ପତ୍ରିକାରେ ପ୍ରକାଶିତ ବ୍ୟାସକବି ଫକୀରମୋହନ ସେନାପତିଙ୍କ ‘ରେବତୀ’ ଓଡ଼ିଆ ସାହିତ୍ୟର ପ୍ରଥମ ସାର୍ଥକ ଆଧୁନିକ କ୍ଷୁଦ୍ରଗଳ୍ପ ଭାବରେ ସର୍ବସମ୍ମତ।",
                sourceOdia = "ଉତ୍କଳ ସାହିତ୍ୟ (୧୮୯୮) ଓ ଫକୀରମୋହନ ଗ୍ରନ୍ଥାବଳୀ",
                linkedWriterId = "fakir_mohan_senapati"
            ),
            DailyLiteraryFact(
                titleOdia = "ପ୍ରଥମ ଜ୍ଞାନପୀଠ ବିଜେତା ଓଡ଼ିଆ ସାହିତ୍ୟିକ",
                factOdia = "୧୯୭୩ ମସିହାରେ କଥାସମ୍ରାଟ ଗୋପୀନାଥ ମହାନ୍ତି ତାଙ୍କର କାଳଜୟୀ ଉପନ୍ୟାସ ‘ମାଟିମଟାଳ’ ପାଇଁ ପ୍ରଥମ ଓଡ଼ିଆ ସାହିତ୍ୟିକ ଭାବରେ ଭାରତୀୟ ଜ୍ଞାନପୀଠ ପୁରସ୍କାର ଲାଭ କରିଥିଲେ।",
                sourceOdia = "ଭାରତୀୟ ଜ୍ଞାନପୀଠ ଅଭିଲେଖାଗାର (୧୯୭୩)",
                linkedWriterId = "gopinath_mohanty"
            )
        )
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % facts.size
        return facts[dayIndex]
    }
}
