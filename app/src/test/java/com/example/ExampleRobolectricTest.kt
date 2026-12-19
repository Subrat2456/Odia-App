package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.subrat.odiasahityayuga.data.database.OdiaSahityaDatabase
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.data.importer.ContentImporter
import com.subrat.odiasahityayuga.data.repository.SahityaRepository
import com.subrat.odiasahityayuga.domain.models.InitStatus
import com.subrat.odiasahityayuga.utils.AcademicUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: OdiaSahityaDatabase
    private lateinit var repository: SahityaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, OdiaSahityaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val importer = ContentImporter(context, db)
        repository = SahityaRepository(db, importer)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_isOdiaSahityaYuga() {
        assertEquals("ଓଡ଼ିଆ ସାହିତ୍ୟ ଯୁଗ", context.getString(R.string.app_name))
    }

    @Test
    fun offlineDatabaseInitialization_seedsAllVerifiedAcademicContent() = runBlocking {
        repository.ensureInitialized()
        assertEquals(
            "Expected InitStatus.Ready but got ${repository.initStatus.value}",
            InitStatus.Ready,
            repository.initStatus.value
        )

        val inventory = repository.getContentInventory()
        val totalWriters = inventory.verifiedWriters +
            inventory.partiallyDocumentedWriters +
            inventory.awaitingVerificationWriters

        assertEquals("Expected all 30 literary periods", 30, inventory.totalPeriods)
        assertTrue("Expected at least 165 individual writers, got $totalWriters", totalWriters >= 165)
        assertTrue("Expected at least 180 literary works, got ${inventory.totalWorks}", inventory.totalWorks >= 180)
        assertTrue("Expected at least 90 questions, got ${inventory.totalQuestions}", inventory.totalQuestions >= 90)
        assertTrue("Expected at least 70 dictionary words, got ${inventory.totalDictionaryWords}", inventory.totalDictionaryWords >= 70)

        val grammarCount = repository.allGrammarChapters.first().size
        val theoryCount = repository.allTheories.first().size
        val syllabusCount = repository.allSyllabi.first().size
        val awardCount = repository.allAwards.first().size
        val recipientCount = repository.allAwardRecipients.first().size
        val refCount = repository.allReferences.first().size

        assertTrue("Expected at least 12 grammar chapters, got $grammarCount", grammarCount >= 12)
        assertTrue("Expected at least 13 literary theories, got $theoryCount", theoryCount >= 13)
        assertTrue("Expected at least 13 syllabi, got $syllabusCount", syllabusCount >= 13)
        assertTrue("Expected at least 8 awards, got $awardCount", awardCount >= 8)
        assertTrue("Expected at least 50 award recipients, got $recipientCount", recipientCount >= 50)
        assertTrue("Expected at least 17 references, got $refCount", refCount >= 17)

        val allWriters = repository.writersChronological.first()
        val allWorks = repository.allWorks.first()
        val writerIds = allWriters.map { it.id }.toSet()
        val workIds = allWorks.map { it.id }.toSet()

        // Every seeded writer must have populated sections with non-blank body and at least 1 linked work
        allWriters.forEach { w ->
            val secs = AcademicUtils.parseArticleSections(w.articleSectionsJson)
            assertTrue("Writer ${w.id} should have article sections", secs.isNotEmpty())
            assertTrue("Writer ${w.id} sections must have non-blank body", secs.all { it.body.isNotBlank() })
            assertTrue(
                "Writer ${w.id} (${w.nameOdia}) should have at least 1 LiteraryWorkEntity",
                allWorks.any { it.writerId == w.id }
            )
            val bibs = AcademicUtils.parseBibliography(w.bibliographyJson)
            bibs.forEach { bib ->
                if (bib.linkedWorkId.isNotBlank()) {
                    assertTrue(
                        "Writer ${w.id} bib linkedWorkId '${bib.linkedWorkId}' missing from works",
                        workIds.contains(bib.linkedWorkId)
                    )
                }
            }
        }

        // Every award recipient linkedWriterId must resolve to a seeded writer
        repository.allAwardRecipients.first().forEach { rec ->
            val lid = rec.linkedWriterId
            if (!lid.isNullOrBlank()) {
                assertTrue(
                    "AwardRecipient '${rec.id}' references unknown writer '$lid'",
                    writerIds.contains(lid)
                )
            }
        }

        val radhanath = repository.getWriterById("radhanath_ray")
        assertNotNull(radhanath)
        assertEquals("କବିବର ରାଧାନାଥ ରାୟଙ୍କ କୃତି ଓ କୃତିତ୍ୱ", radhanath!!.academicArticleTitle)
        assertEquals("କବିବର", radhanath.literaryTitle)
        val sections = AcademicUtils.parseArticleSections(radhanath.articleSectionsJson)
        val bioRows = AcademicUtils.parseBiographyTable(radhanath.biographyTableJson)
        val bibItems = AcademicUtils.parseBibliography(radhanath.bibliographyJson)
        val charItems = AcademicUtils.parseCharacteristics(radhanath.characteristicsJson)
        assertTrue("Radhanath flagship profile should have detailed sections, got ${sections.size}", sections.size >= 5)
        assertTrue("Radhanath biography table should be populated", bioRows.size >= 8)
        assertTrue("Radhanath bibliography should be populated", bibItems.size >= 5)
        assertTrue("Radhanath characteristics should be populated", charItems.size >= 4)

        // Verify writers across every major section 1-32 and Parts 3-4
        val spotCheckIds = listOf(
            "sarahapa", "luipa", "matsyendranath", "markanda_das", "batsa_das",
            "madhabi_dasi", "shishu_shankara_das", "brajanath_badajena", "bhakta_salabega",
            "gourishankar_ray", "laxmikanta_mahapatra", "godabarish_mishra", "annadashankar_ray",
            "bhagabaticharan_panigrahi", "guruprasad_mohanty", "gayatribala_panda",
            "kahnucharan_mohanty", "manoranjan_das", "natabar_samantaray", "gopalachandra_praharaj",
            "dash_benhur", "gokulananda_mohapatra", "faturananda", "mahendra_kumar_mishra",
            "akhila_nayak", "baishnab_pani", "aswini_kumar_ghosh", "susmita_bagchi"
        )
        spotCheckIds.forEach { id ->
            val w = repository.getWriterById(id)
            assertNotNull("Expected writer $id to be seeded", w)
            assertTrue("Writer $id should have non-empty article sections", AcademicUtils.parseArticleSections(w!!.articleSectionsJson).isNotEmpty())
        }

        // Charyagiti scholarly note check
        val saraha = repository.getWriterById("sarahapa")!!
        assertTrue(saraha.modeShortIntro.contains("ପୂର୍ବ ଭାରତୀୟ"))

        // Jnanpith & Titles global search check
        val jnanpithSearch = repository.globalSearch("ଜ୍ଞାନପୀଠ")
        assertTrue(jnanpithSearch.writers.size >= 4)
        assertTrue(repository.globalSearch("ଗଣକବି").writers.any { it.id == "baishnab_pani" })
        assertTrue(repository.globalSearch("ବିଜ୍ଞାନ ସାହିତ୍ୟ").writers.any { it.id == "gokulananda_mohapatra" })

        // Verify full-screen AddEntryFragment resource exists
        assertNotNull(context.resources.getLayout(R.layout.fragment_add_entry))
    }

    @Test
    fun globalSearchAndUserPersistence_workOffline() = runBlocking {
        repository.ensureInitialized()

        val searchEn = repository.globalSearch("Radhanath")
        assertTrue(searchEn.writers.any { it.id == "radhanath_ray" })

        val searchOdia = repository.globalSearch("ଚିଲିକା")
        assertTrue(searchOdia.works.any { it.id == "chilika" })

        repository.toggleBookmark("WRITER", "sarala_das", "ସାରଳା ଦାସ", "ସାରଳା ଯୁଗ", false)
        assertTrue(repository.isBookmarked("WRITER", "sarala_das").first())

        val savedId = repository.saveNote(
            PersonalNoteEntity(
                linkedItemType = "WRITER",
                linkedItemId = "radhanath_ray",
                linkedItemTitle = "ରାଧାନାଥ ରାୟ",
                title = "UGC NET ନୋଟ୍",
                content = "ମହାଯାତ୍ରା — ପ୍ରଥମ ଅମିତ୍ରାକ୍ଷର ମହାକାବ୍ୟ",
                tags = "NET"
            )
        )
        assertEquals(1, repository.allNotes.first().size)
        val fetchedNote = repository.getNoteById(savedId)
        assertNotNull(fetchedNote)
        assertEquals("UGC NET ନୋଟ୍", fetchedNote!!.title)

        val noteSearch = repository.globalSearch("ମହାଯାତ୍ରା")
        assertTrue(noteSearch.notes.any { it.title == "UGC NET ନୋଟ୍" })

        val bmSearch = repository.globalSearch("ସାରଳା")
        assertTrue(bmSearch.bookmarks.any { it.itemId == "sarala_das" })

        val backupJson = repository.exportUserDataBackupJson()
        assertTrue(backupJson.contains("UGC NET ନୋଟ୍"))
    }

    @Test
    fun customAddAcrossAllEntities_persistsAndAppearsInGlobalSearch() = runBlocking {
        repository.ensureInitialized()

        repository.addDictionaryWord(
            DictionaryWordEntity(
                id = "custom_word_test",
                wordOdia = "କାବ୍ୟଶ୍ରୀ",
                transliteration = "Kavyashri",
                partOfSpeech = "ବିଶେଷ୍ୟ",
                spellingVariants = "",
                simpleMeaning = "କାବ୍ୟର ସୌନ୍ଦର୍ଯ୍ୟ",
                contextualMeaning = "ସାହିତ୍ୟିକ ଆଲୋଚନା",
                literaryUsage = "କବିଙ୍କ କାବ୍ୟଶ୍ରୀ ପ୍ରଶଂସନୀୟ",
                synonyms = "ଶୋଭା",
                antonyms = ""
            )
        )
        repository.addGrammarChapter(
            GrammarChapterEntity(
                id = "custom_gram_test",
                chapterOrder = 99,
                titleOdia = "ବିଶେଷ ଅଳଙ୍କାର ଅଭ୍ୟାସ",
                titleEnglish = "Special Alankara",
                categoryOdia = "ଅଳଙ୍କାର",
                definitionOdia = "ଶବ୍ଦ ଓ ଅର୍ଥର ସୌନ୍ଦର୍ଯ୍ୟ",
                rulesOdia = "ଉପମା ଓ ରୂପକ",
                examplesOdia = "ଚନ୍ଦ୍ରମୁଖୀ",
                exercisesJson = "[]"
            )
        )
        repository.addTheory(
            LiteraryTheoryEntity(
                id = "custom_theory_test",
                orderIndex = 99,
                moduleCategory = "KAVYATATWA",
                moduleLabelOdia = "କାବ୍ୟତତ୍ତ୍ୱ",
                titleOdia = "ଧ୍ୱନି ସିଦ୍ଧାନ୍ତ ପରୀକ୍ଷା",
                titleEnglish = "Dhvani Theory Note",
                theoristName = "ଆନନ୍ଦବର୍ଦ୍ଧନ",
                eraOrPeriod = "ଶାସ୍ତ୍ରୀୟ",
                summaryOdia = "ବ୍ୟଙ୍ଗ୍ୟାର୍ଥର ପ୍ରାଧାନ୍ୟ",
                detailedExplanation = "ଧ୍ୱନ୍ୟାଲୋକ ଆଧାରିତ",
                odiaExamples = "ଚିଲିକା କାବ୍ୟ",
                criticalRelevance = "ଉଚ୍ଚତର ଗବେଷଣା",
                referencesText = "ଧ୍ୱନ୍ୟାଲୋକ"
            )
        )
        repository.addSyllabus(
            SyllabusEntity(
                id = "custom_syl_test",
                levelCode = "UGC_NET",
                levelLabelOdia = "UGC NET",
                universityName = "NTA UGC",
                courseName = "Odia Code 23",
                semesterOrPaper = "Unit-X",
                unitTitle = "ଗବେଷଣା ପ୍ରଣାଳୀ ସ୍ୱତନ୍ତ୍ର ଏକକ",
                chaptersSummary = "ପାଠ ସମୀକ୍ଷା ଓ ପାଣ୍ଡୁଲିପି ବିଜ୍ଞାନ",
                linkedPeriodIds = "",
                linkedWriterIds = "",
                syllabusVersion = "Custom"
            )
        )
        repository.addQuestion(
            QuestionEntity(
                id = "custom_q_test",
                linkedType = "GENERAL",
                linkedId = "custom",
                questionFormat = "MCQ",
                marksWeight = 2,
                examName = "Practice",
                examYear = 2025,
                isOfficialPyq = false,
                subjectTagOdia = "ପାଣ୍ଡୁଲିପି",
                questionText = "କାବ୍ୟଶ୍ରୀ ପରୀକ୍ଷା ପ୍ରଶ୍ନ?",
                optionA = "କ",
                optionB = "ଖ",
                optionC = "ଗ",
                optionD = "ଘ",
                correctOptionIndex = 0,
                descriptiveAnswer = "",
                explanation = "ସଠିକ୍",
                sourceCitation = "Custom"
            )
        )
        repository.addReference(
            ReferenceSourceEntity(
                id = "custom_ref_test",
                author = "ଡ. ଗବେଷକ",
                title = "ଓଡ଼ିଆ ପାଣ୍ଡୁଲିପି ଅଭିଲେଖ",
                publisher = "ଓଡ଼ିଶା ସାହିତ୍ୟ ଏକାଡେମୀ",
                editionAndYear = "୨୦୨୫",
                categoryOdia = "ଗବେଷଣା",
                urlOrArchive = "Archive",
                verificationDate = "୨୦୨୫"
            )
        )

        assertTrue(repository.globalSearch("କାବ୍ୟଶ୍ରୀ").words.any { it.id == "custom_word_test" })
        assertTrue(repository.globalSearch("ବିଶେଷ ଅଳଙ୍କାର").grammarChapters.any { it.id == "custom_gram_test" })
        assertTrue(repository.globalSearch("ଧ୍ୱନି ସିଦ୍ଧାନ୍ତ ପରୀକ୍ଷା").theories.any { it.id == "custom_theory_test" })
        assertTrue(repository.globalSearch("ପାଣ୍ଡୁଲିପି ବିଜ୍ଞାନ").syllabi.any { it.id == "custom_syl_test" })
        assertTrue(repository.globalSearch("କାବ୍ୟଶ୍ରୀ").questions.any { it.id == "custom_q_test" })
        assertTrue(repository.globalSearch("ଓଡ଼ିଆ ପାଣ୍ଡୁଲିପି ଅଭିଲେଖ").references.any { it.id == "custom_ref_test" })
    }

    @Test
    fun fullScreenDetailAndPickerLookups_resolveAllEntityTypes() = runBlocking {
        repository.ensureInitialized()

        val period = repository.allPeriods.first().first()
        val word = repository.allDictionaryWords.first().first()
        val grammar = repository.allGrammarChapters.first().first()
        val theory = repository.allTheories.first().first()
        val award = repository.allAwards.first().first()
        val recipient = repository.allAwardRecipients.first().first()
        val syllabus = repository.allSyllabi.first().first()
        val question = repository.allQuestions.first().first()
        val reference = repository.allReferences.first().first()
        val work = repository.allWorks.first().first()

        assertNotNull(repository.getPeriodById(period.id))
        assertNotNull(repository.getDictionaryWordById(word.id))
        assertNotNull(repository.getGrammarChapterById(grammar.id))
        assertNotNull(repository.getTheoryById(theory.id))
        assertNotNull(repository.getAwardById(award.id))
        assertTrue(repository.getAwardRecipientsSync(award.id).isNotEmpty())
        assertNotNull(repository.getAwardRecipientById(recipient.id))
        assertNotNull(repository.getSyllabusById(syllabus.id))
        assertNotNull(repository.getQuestionById(question.id))
        assertNotNull(repository.getReferenceById(reference.id))
        assertNotNull(repository.getWorkById(work.id))

        val savedResultId = repository.saveExamResult(
            ExaminationResultEntity(
                examMode = "PRACTICE",
                examTitle = "ପରୀକ୍ଷା ଯାଞ୍ଚ",
                totalQuestions = 10,
                attemptedCount = 10,
                correctCount = 8,
                incorrectCount = 2,
                score = 8,
                maxScore = 10,
                accuracyPercent = 80f,
                durationSeconds = 95L,
                subjectBreakdownJson = "[]",
                wrongReviewJson = "[]"
            )
        )
        val fetchedResult = repository.getExamResultById(savedResultId)
        assertNotNull(fetchedResult)
        assertEquals("ପରୀକ୍ଷା ଯାଞ୍ଚ", fetchedResult!!.examTitle)

        // Verify updated full-screen picker/palette layouts and route constants
        assertNotNull(context.resources.getLayout(R.layout.fragment_compare_writers))
        assertNotNull(context.resources.getLayout(R.layout.fragment_quiz_exam))
        assertNotNull(context.resources.getLayout(R.layout.fragment_detail_scroll))
        assertEquals("DICTIONARY", com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment.TYPE_DICTIONARY)
        assertEquals("EXAM_RESULT", com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment.TYPE_EXAM_RESULT)
        assertEquals("writer_picker_result", com.subrat.odiasahityayuga.ui.common.WriterPickerFragment.RESULT_KEY)
    }

    @Test
    fun bookAdditionsIntegrityVersionUpgradeAndAnalytics_workAccurately() = runBlocking {
        // 1. Seed initial 1.1.0 content
        repository.ensureInitialized()

        // 2. Verify Dr. Surendra Kumar Moharana 2015 book & new entries are present
        val refs = repository.allReferences.first()
        assertEquals("Expected 20 unique references", 20, refs.size)
        val refPairs = refs.map { "${it.title.trim()}|${it.author.trim()}" }.toSet()
        assertEquals("References should have zero duplicate (title, author) pairs", refs.size, refPairs.size)
        val moharanaRef = repository.getReferenceById("ref_18")
        assertNotNull("Expected ref_18 for Dr. Surendra Kumar Moharana", moharanaRef)
        assertTrue(moharanaRef!!.urlOrArchive.contains("odia-sahityara-itihasa-2015"))
        assertTrue(repository.getReferenceById("ref_13")!!.author.contains("ସୂର୍ଯ୍ୟନାରାୟଣ ଦାଶ"))

        assertNotNull(repository.getWriterById("surendra_kumar_moharana"))
        assertNotNull(repository.getWriterById("biswanath_kar"))
        assertNotNull(repository.getWriterById("bhupati_pandit"))
        assertNotNull(repository.getTheoryById("th_itihasa_01"))

        // 3. Verify every QuestionEntity linkedId resolves to an actual entity
        val periodIds = repository.allPeriods.first().map { it.id }.toSet()
        val theoryIds = repository.allTheories.first().map { it.id }.toSet()
        val grammarIds = repository.allGrammarChapters.first().map { it.id }.toSet()
        val writerIds = repository.writersChronological.first().map { it.id }.toSet()
        val workIds = repository.allWorks.first().map { it.id }.toSet()
        val awardIds = repository.allAwards.first().map { it.id }.toSet()

        val allQuestions = repository.allQuestions.first()
        assertTrue("Expected at least 100 questions", allQuestions.size >= 100)
        allQuestions.forEach { q ->
            if (q.linkedId.isBlank()) return@forEach
            val ok = when (q.linkedType) {
                "PERIOD" -> periodIds.contains(q.linkedId)
                "THEORY" -> theoryIds.contains(q.linkedId)
                "GRAMMAR" -> grammarIds.contains(q.linkedId)
                "WRITER" -> writerIds.contains(q.linkedId)
                "WORK" -> workIds.contains(q.linkedId)
                "AWARD" -> awardIds.contains(q.linkedId)
                else -> true
            }
            assertTrue("Question ${q.id} has broken link ${q.linkedType}:${q.linkedId}", ok)
        }

        // 4. Verify 1.0.0 -> 1.1.0 DB upgrade refreshes seeded tables while preserving user notes/bookmarks
        repository.toggleBookmark("THEORY", "th_itihasa_01", "ଇତିହାସ ରଚନା ପରମ୍ପରା", "ମହାରଣା (୨୦୧୫)", false)
        repository.saveNote(
            PersonalNoteEntity(
                linkedItemType = "WRITER",
                linkedItemId = "surendra_kumar_moharana",
                linkedItemTitle = "ଡ. ସୁରେନ୍ଦ୍ର କୁମାର ମହାରଣା",
                title = "ମହାରଣା ସନ୍ଦର୍ଭ ନୋଟ୍",
                content = "୨୦୧୫ ସଂସ୍କରଣ ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ ତଥ୍ୟ",
                tags = "Historiography"
            )
        )
        db.userStudyDao().upsertContentVersion(
            ContentVersionEntity(
                packageId = "core_odia_sahitya_v1",
                packageTitleOdia = "Old core",
                versionName = "1.0.0",
                installedAt = 1L,
                writerCount = 10,
                workCount = 10,
                periodCount = 10,
                questionCount = 10,
                statusLabel = "Old"
            )
        )
        val upgradeImporter = ContentImporter(context, db)
        upgradeImporter.initializeDatabaseIfNeeded { _, _ -> }

        val upgradedVersion = db.userStudyDao().getContentVersionSync("core_odia_sahitya_v1")
        assertEquals("1.1.0", upgradedVersion?.versionName)
        assertTrue("User bookmark must survive content upgrade", repository.isBookmarked("THEORY", "th_itihasa_01").first())
        assertTrue("User note must survive content upgrade", repository.allNotes.first().any { it.title == "ମହାରଣା ସନ୍ଦର୍ଭ ନୋଟ୍" })

        // 5. Verify AcademicUtils.buildExamAnalytics builds accurate breakdown & wrong review JSON
        val sampleMcqs = allQuestions.filter { it.questionFormat != "DESCRIPTIVE" }.take(3)
        assertEquals(3, sampleMcqs.size)
        val selected = mapOf(
            0 to sampleMcqs[0].correctOptionIndex,
            1 to (sampleMcqs[1].correctOptionIndex + 1) % 4
        )
        val analytics = AcademicUtils.buildExamAnalytics(sampleMcqs, selected)
        val breakdowns = org.json.JSONArray(analytics.subjectBreakdownJson)
        val wrongs = org.json.JSONArray(analytics.wrongReviewJson)
        assertTrue(breakdowns.length() > 0)
        assertEquals(1, wrongs.length())
        assertEquals(sampleMcqs[1].id, wrongs.getJSONObject(0).getString("questionId"))
    }
}
