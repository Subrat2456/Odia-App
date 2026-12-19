package com.subrat.odiasahityayuga.data.importer

import android.content.Context
import androidx.room.withTransaction
import com.subrat.odiasahityayuga.data.database.OdiaSahityaDatabase
import com.subrat.odiasahityayuga.data.entities.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class PackageImportResult(
    val success: Boolean,
    val messageOdia: String,
    val importedCount: Int = 0
)

class ContentImporter(
    private val context: Context,
    private val db: OdiaSahityaDatabase
) {

    suspend fun initializeDatabaseIfNeeded(
        onProgress: (Int, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        onProgress(10, "ସାହିତ୍ୟିକ ସୂଚୀପତ୍ର (Manifest) ପଠନ ହେଉଛି...")
        val manifestJson = JSONObject(readAssetText("content/manifest.json"))
        val contentVersion = manifestJson.optString("version", "1.0.0")
        val verificationDate = manifestJson.optString("verificationDate", "2026-12-18")

        val installedVersion = db.userStudyDao().getContentVersionSync("core_odia_sahitya_v1")
        val existingPeriods = db.literaryPeriodDao().count()
        val existingWriters = db.writerDao().count()
        val existingWorks = db.literaryWorkDao().count()
        val existingQuestions = db.questionDao().count()
        val existingWords = db.dictionaryDao().count()
        if (installedVersion?.versionName == contentVersion &&
            existingPeriods >= 30 &&
            existingWriters >= 160 &&
            existingWorks >= 180 &&
            existingQuestions >= 85 &&
            existingWords >= 65
        ) {
            onProgress(100, "ସ୍ଥାନୀୟ ତଥ୍ୟଭଣ୍ଡାର ପ୍ରସ୍ତୁତ ଅଛି")
            return@withContext
        }

        onProgress(22, "୩୦ଟି ସାହିତ୍ୟ ଯୁଗ ଓ ଧାରା ସଂରକ୍ଷଣ ହେଉଛି...")
        val periods = parsePeriods(readAssetText("content/literary_periods/periods.json"), verificationDate)

        onProgress(40, "ସ୍ୱତନ୍ତ୍ର ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ ଓ ବିଭାଗୀୟ କୋଷ ପଠନ ହେଉଛି...")
        val writerFiles = manifestJson.getJSONArray("writerFiles")
        val rawDetailedWriters = mutableListOf<WriterEntity>()
        for (i in 0 until writerFiles.length()) {
            val relPath = writerFiles.getString(i)
            rawDetailedWriters.add(parseWriter(readAssetText("content/$relPath"), verificationDate))
        }
        val enrichedDetailedWriters = ComprehensiveCatalogBuilder.enrichExistingWriters(rawDetailedWriters)
        val detailedIds = enrichedDetailedWriters.map { it.id }.toSet()
        val catalogWriters = ComprehensiveCatalogBuilder.buildAdditionalWriters(detailedIds)
        val rawAllWriters = enrichedDetailedWriters + catalogWriters

        onProgress(56, "ସାହିତ୍ୟ କୃତି ଓ ମୂଳପାଠ ସଂରକ୍ଷଣ ହେଉଛି...")
        val jsonWorks = parseWorks(readAssetText("content/literary_works/works.json"), verificationDate)
        val (works, allWriters) = ComprehensiveWorksBuilder.buildWorksAndLinkWriters(
            allWriters = rawAllWriters,
            existingWorks = jsonWorks,
            verificationDate = verificationDate
        )
        val originalTexts = parseOriginalTexts(readAssetText("content/original_texts/texts.json"))

        onProgress(68, "ଓଡ଼ିଆ ଅଭିଧାନ, ବ୍ୟାକରଣ ଓ ସାହିତ୍ୟତତ୍ତ୍ୱ ଯୋଡ଼ାଯାଉଛି...")
        val words = parseDictionary(readAssetText("content/dictionaries/dictionary.json"))
        val grammar = parseGrammar(readAssetText("content/grammar/grammar.json"))
        val theories = parseTheories(readAssetText("content/literary_theories/theories.json"))

        onProgress(82, "ପୁରସ୍କାର, ପାଠ୍ୟକ୍ରମ, ପ୍ରଶ୍ନୋତ୍ତର ଓ ସନ୍ଦର୍ଭ ସଂରକ୍ଷଣ ହେଉଛି...")
        val (awards, recipients) = parseAwards(readAssetText("content/awards/awards.json"))
        val syllabi = parseSyllabi(readAssetText("content/syllabi/syllabi.json"))
        val questions = parseQuestions(readAssetText("content/questions/questions.json"))
        val references = parseReferences(readAssetText("content/references/references.json"), verificationDate)

        onProgress(92, "Room SQLite ତଥ୍ୟଭଣ୍ଡାରରେ ସଂରକ୍ଷିତ ହେଉଛି...")
        db.withTransaction {
            db.literaryPeriodDao().insertAll(periods)
            db.writerDao().insertAll(allWriters)
            db.literaryWorkDao().insertAll(works)
            db.originalTextDao().insertAll(originalTexts)
            db.dictionaryDao().insertAll(words)
            db.grammarDao().insertAll(grammar)
            db.theoryDao().insertAll(theories)
            db.awardDao().insertAwards(awards)
            db.awardDao().insertRecipients(recipients)
            db.syllabusDao().insertAll(syllabi)
            db.questionDao().insertAll(questions)
            db.userStudyDao().insertReferences(references)
            db.userStudyDao().upsertContentVersion(
                ContentVersionEntity(
                    packageId = "core_odia_sahitya_v1",
                    packageTitleOdia = "ମୂଳ ଓଡ଼ିଆ ସାହିତ୍ୟ କୋଷ (Core Academic Archive)",
                    versionName = contentVersion,
                    installedAt = System.currentTimeMillis(),
                    writerCount = allWriters.size,
                    workCount = works.size,
                    periodCount = periods.size,
                    questionCount = questions.size,
                    statusLabel = "ପ୍ରାମାଣିକ ଓ ପ୍ରକାଶିତ (Verified)"
                )
            )
        }
        onProgress(100, "ତଥ୍ୟଭଣ୍ଡାର ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରସ୍ତୁତ!")
    }

    /**
     * Validates and imports an external offline JSON academic content package without affecting
     * existing user notes, bookmarks, highlights, or exam results.
     */
    suspend fun importExternalPackageJson(rawJson: String): PackageImportResult = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            val packageId = root.optString("packageId").trim()
            val packageTitle = root.optString("packageTitleOdia").trim()
            val version = root.optString("version", "1.0.0")
            if (packageId.isBlank() || packageTitle.isBlank()) {
                return@withContext PackageImportResult(
                    false,
                    "ଅବୈଧ ପ୍ୟାକେଜ୍: packageId କିମ୍ବା packageTitleOdia ଉପଲବ୍ଧ ନାହିଁ।"
                )
            }
            val verificationDate = root.optString("verificationDate", "2026-12-15")
            var imported = 0
            val writersToInsert = mutableListOf<WriterEntity>()
            val worksToInsert = mutableListOf<LiteraryWorkEntity>()
            val questionsToInsert = mutableListOf<QuestionEntity>()

            root.optJSONArray("writers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    writersToInsert.add(parseWriter(arr.getJSONObject(i).toString(), verificationDate))
                    imported++
                }
            }
            root.optJSONArray("works")?.let { arr ->
                worksToInsert.addAll(parseWorks(arr.toString(), verificationDate))
                imported += worksToInsert.size
            }
            root.optJSONArray("questions")?.let { arr ->
                questionsToInsert.addAll(parseQuestions(arr.toString()))
                imported += questionsToInsert.size
            }

            if (imported == 0) {
                return@withContext PackageImportResult(
                    false,
                    "ପ୍ୟାକେଜ୍‌ରେ କୌଣସି ବୈଧ ସାହିତ୍ୟିକ ତଥ୍ୟ (writers/works/questions) ମିଳିଲା ନାହିଁ।"
                )
            }

            db.withTransaction {
                if (writersToInsert.isNotEmpty()) db.writerDao().insertAll(writersToInsert)
                if (worksToInsert.isNotEmpty()) db.literaryWorkDao().insertAll(worksToInsert)
                if (questionsToInsert.isNotEmpty()) db.questionDao().insertAll(questionsToInsert)
                db.userStudyDao().upsertContentVersion(
                    ContentVersionEntity(
                        packageId = packageId,
                        packageTitleOdia = packageTitle,
                        versionName = version,
                        installedAt = System.currentTimeMillis(),
                        writerCount = writersToInsert.size,
                        workCount = worksToInsert.size,
                        periodCount = 0,
                        questionCount = questionsToInsert.size,
                        statusLabel = "ଅଫଲାଇନ୍ ଆମଦାନୀ (Imported)"
                    )
                )
            }
            PackageImportResult(
                true,
                "ସଫଳତାର ସହ $imported ଟି ତଥ୍ୟ ଅଫଲାଇନ୍‌ରେ ସଂଯୋଜିତ ହେଲା (ବ୍ୟକ୍ତିଗତ ନୋଟ୍ ସୁରକ୍ଷିତ ଅଛି)!",
                imported
            )
        }.getOrElse { ex ->
            PackageImportResult(false, "JSON ଯାଞ୍ଚ ବିଫଳ ହେଲା: ${ex.localizedMessage ?: "ଅଜଣା ତ୍ରୁଟି"}")
        }
    }

    private fun readAssetText(path: String): String {
        return context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun parsePeriods(json: String, defaultDate: String): List<LiteraryPeriodEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            LiteraryPeriodEntity(
                id = o.getString("id"),
                orderIndex = o.optInt("orderIndex", idx + 1),
                nameOdia = o.getString("nameOdia"),
                nameEnglish = o.optString("nameEnglish"),
                categoryType = o.optString("categoryType", "HISTORICAL_ERA"),
                categoryLabelOdia = o.optString("categoryLabelOdia", "ଐତିହାସିକ ସାହିତ୍ୟ ଯୁଗ"),
                timeRangeOdia = o.optString("timeRangeOdia"),
                startYearApprox = o.optInt("startYearApprox", 1000),
                summaryOdia = o.optString("summaryOdia"),
                historicalBackground = o.optString("historicalBackground"),
                socialConditions = o.optString("socialConditions"),
                politicalBackground = o.optString("politicalBackground"),
                religiousInfluences = o.optString("religiousInfluences"),
                literaryCharacteristics = o.optString("literaryCharacteristics"),
                languageStyle = o.optString("languageStyle"),
                majorWritersSummary = o.optString("majorWritersSummary"),
                majorWorksSummary = o.optString("majorWorksSummary"),
                literaryMovementsNote = o.optString("literaryMovementsNote"),
                contributions = o.optString("contributions"),
                limitations = o.optString("limitations"),
                scholarlyDebates = o.optString("scholarlyDebates"),
                examNotes = o.optString("examNotes"),
                referencesText = o.optString("referencesText"),
                verificationDate = o.optString("verificationDate", defaultDate)
            )
        }
    }

    private fun parseWriter(json: String, defaultDate: String): WriterEntity {
        val o = JSONObject(json)
        val noData = "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
        return WriterEntity(
            id = o.getString("id"),
            nameOdia = o.getString("nameOdia"),
            nameEnglish = o.optString("nameEnglish"),
            transliterationKeywords = o.optString("transliterationKeywords"),
            academicArticleTitle = o.optString("academicArticleTitle"),
            literaryTitle = o.optString("literaryTitle", noData),
            titleAwardedBy = o.optString("titleAwardedBy", noData),
            aliases = o.optString("aliases", noData),
            penName = o.optString("penName", noData),
            birthDateOdia = o.optString("birthDateOdia", noData),
            birthYearSort = o.optInt("birthYearSort", 1900),
            deathDateOdia = o.optString("deathDateOdia", noData),
            lifespanOdia = o.optString("lifespanOdia", noData),
            birthPlaceOdia = o.optString("birthPlaceOdia", noData),
            fatherName = o.optString("fatherName", noData),
            motherName = o.optString("motherName", noData),
            educationSummary = o.optString("educationSummary", noData),
            professionSummary = o.optString("professionSummary", noData),
            periodId = o.optString("periodId").ifBlank { null },
            periodNameOdia = o.optString("periodNameOdia"),
            eraGroup = o.optString("eraGroup", "MODERN"),
            genderCategory = o.optString("genderCategory", "ପୁରୁଷ"),
            primaryGenres = o.optString("primaryGenres"),
            firstWork = o.optString("firstWork", noData),
            lastWork = o.optString("lastWork", noData),
            majorWorksSummary = o.optString("majorWorksSummary"),
            awardsSummary = o.optString("awardsSummary", noData),
            literaryPhilosophy = o.optString("literaryPhilosophy"),
            verificationStatus = o.optString("verificationStatus", "VERIFIED"),
            verificationDate = o.optString("verificationDate", defaultDate),
            modeShortIntro = o.optString("modeShortIntro"),
            modeSimpleDiscussion = o.optString("modeSimpleDiscussion"),
            modeDetailedDiscussion = o.optString("modeDetailedDiscussion"),
            modeResearchDiscussion = o.optString("modeResearchDiscussion"),
            modeExamUsefulAnswer = o.optString("modeExamUsefulAnswer"),
            modeWordByWordNote = o.optString("modeWordByWordNote"),
            modeKeyFacts = o.optString("modeKeyFacts"),
            modeQuickRevision = o.optString("modeQuickRevision"),
            articleSectionsJson = o.optJSONArray("articleSections")?.toString() ?: "[]",
            biographyTableJson = o.optJSONArray("biographyTable")?.toString() ?: "[]",
            bibliographyJson = o.optJSONArray("bibliography")?.toString() ?: "[]",
            characteristicsJson = o.optJSONArray("characteristics")?.toString() ?: "[]",
            influencesText = o.optString("influencesText"),
            languageAndStyleText = o.optString("languageAndStyleText"),
            philosophyDetailedText = o.optString("philosophyDetailedText"),
            contributionDetailedText = o.optString("contributionDetailedText"),
            comparisonWithContemporaries = o.optString("comparisonWithContemporaries"),
            awardsDetailedText = o.optString("awardsDetailedText"),
            criticOpinionsText = o.optString("criticOpinionsText"),
            limitationsText = o.optString("limitationsText"),
            conclusionText = o.optString("conclusionText"),
            referencesText = o.optString("referencesText"),
            featuredOrder = o.optInt("featuredOrder", 999)
        )
    }

    private fun parseWorks(json: String, defaultDate: String): List<LiteraryWorkEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            LiteraryWorkEntity(
                id = o.getString("id"),
                writerId = o.getString("writerId"),
                writerNameOdia = o.getString("writerNameOdia"),
                titleOdia = o.getString("titleOdia"),
                titleEnglish = o.optString("titleEnglish"),
                genreOdia = o.optString("genreOdia"),
                compositionYear = o.optString("compositionYear", "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"),
                publicationYear = o.optString("publicationYear", "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"),
                editionNotes = o.optString("editionNotes"),
                publisher = o.optString("publisher"),
                isPublicDomain = o.optBoolean("isPublicDomain", false),
                hasOriginalText = o.optBoolean("hasOriginalText", false),
                copyrightNotice = o.optString("copyrightNotice"),
                introduction = o.optString("introduction"),
                background = o.optString("background"),
                titleSignificance = o.optString("titleSignificance"),
                coreTheme = o.optString("coreTheme"),
                storySummary = o.optString("storySummary"),
                majorCharacters = o.optString("majorCharacters"),
                characterAnalysis = o.optString("characterAnalysis"),
                emotionalTheme = o.optString("emotionalTheme"),
                rasaAndBhava = o.optString("rasaAndBhava"),
                chhanda = o.optString("chhanda"),
                alankara = o.optString("alankara"),
                languageAndStyle = o.optString("languageAndStyle"),
                symbolsAndImagery = o.optString("symbolsAndImagery"),
                socialConsciousness = o.optString("socialConsciousness"),
                philosophicalConsciousness = o.optString("philosophicalConsciousness"),
                humanValues = o.optString("humanValues"),
                literaryImportance = o.optString("literaryImportance"),
                criticalEvaluation = o.optString("criticalEvaluation"),
                limitations = o.optString("limitations"),
                conclusion = o.optString("conclusion"),
                referencesText = o.optString("referencesText"),
                verificationDate = o.optString("verificationDate", defaultDate)
            )
        }
    }

    private fun parseOriginalTexts(json: String): List<OriginalTextSectionEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            OriginalTextSectionEntity(
                id = o.getString("id"),
                workId = o.getString("workId"),
                sectionNumber = o.optInt("sectionNumber", idx + 1),
                sectionTitle = o.getString("sectionTitle"),
                mulaPatha = o.getString("mulaPatha"),
                shabdarthaJson = o.optJSONArray("shabdartha")?.toString() ?: "[]",
                padartha = o.optString("padartha"),
                anwaya = o.optString("anwaya"),
                gadyarupa = o.optString("gadyarupa"),
                saralartha = o.optString("saralartha"),
                bhabartha = o.optString("bhabartha"),
                saramarma = o.optString("saramarma"),
                byakhya = o.optString("byakhya"),
                samalochana = o.optString("samalochana"),
                rasaChhandaAlankara = o.optString("rasaChhandaAlankara")
            )
        }
    }

    private fun parseDictionary(json: String): List<DictionaryWordEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            DictionaryWordEntity(
                id = o.getString("id"),
                wordOdia = o.getString("wordOdia"),
                transliteration = o.optString("transliteration"),
                partOfSpeech = o.optString("partOfSpeech"),
                spellingVariants = o.optString("spellingVariants"),
                simpleMeaning = o.getString("simpleMeaning"),
                contextualMeaning = o.optString("contextualMeaning"),
                literaryUsage = o.optString("literaryUsage"),
                synonyms = o.optString("synonyms"),
                antonyms = o.optString("antonyms")
            )
        }
    }

    private fun parseGrammar(json: String): List<GrammarChapterEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            GrammarChapterEntity(
                id = o.getString("id"),
                chapterOrder = o.optInt("chapterOrder", idx + 1),
                titleOdia = o.getString("titleOdia"),
                titleEnglish = o.optString("titleEnglish"),
                categoryOdia = o.optString("categoryOdia"),
                definitionOdia = o.optString("definitionOdia"),
                rulesOdia = o.optString("rulesOdia"),
                examplesOdia = o.optString("examplesOdia"),
                exercisesJson = o.optJSONArray("exercises")?.toString() ?: "[]"
            )
        }
    }

    private fun parseTheories(json: String): List<LiteraryTheoryEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            LiteraryTheoryEntity(
                id = o.getString("id"),
                orderIndex = o.optInt("orderIndex", idx + 1),
                moduleCategory = o.getString("moduleCategory"),
                moduleLabelOdia = o.getString("moduleLabelOdia"),
                titleOdia = o.getString("titleOdia"),
                titleEnglish = o.optString("titleEnglish"),
                theoristName = o.optString("theoristName"),
                eraOrPeriod = o.optString("eraOrPeriod"),
                summaryOdia = o.optString("summaryOdia"),
                detailedExplanation = o.optString("detailedExplanation"),
                odiaExamples = o.optString("odiaExamples"),
                criticalRelevance = o.optString("criticalRelevance"),
                referencesText = o.optString("referencesText")
            )
        }
    }

    private fun parseAwards(json: String): Pair<List<LiteraryAwardEntity>, List<AwardRecipientEntity>> {
        val root = JSONObject(json)
        val awardsArr = root.getJSONArray("awards")
        val awards = List(awardsArr.length()) { idx ->
            val o = awardsArr.getJSONObject(idx)
            LiteraryAwardEntity(
                id = o.getString("id"),
                orderIndex = o.optInt("orderIndex", idx + 1),
                nameOdia = o.getString("nameOdia"),
                nameEnglish = o.optString("nameEnglish"),
                awardingInstitution = o.optString("awardingInstitution"),
                establishedYear = o.optString("establishedYear"),
                firstOdiaRecipient = o.optString("firstOdiaRecipient"),
                historyAndObjective = o.optString("historyAndObjective"),
                officialReference = o.optString("officialReference")
            )
        }
        val recArr = root.getJSONArray("recipients")
        val recipients = List(recArr.length()) { idx ->
            val o = recArr.getJSONObject(idx)
            AwardRecipientEntity(
                id = o.getString("id"),
                awardId = o.getString("awardId"),
                awardYear = o.getInt("awardYear"),
                recipientNameOdia = o.getString("recipientNameOdia"),
                recipientNameEnglish = o.optString("recipientNameEnglish"),
                awardedWorkOdia = o.optString("awardedWorkOdia"),
                linkedWriterId = o.optString("linkedWriterId").ifBlank { null }
            )
        }
        return awards to recipients
    }

    private fun parseSyllabi(json: String): List<SyllabusEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            SyllabusEntity(
                id = o.getString("id"),
                levelCode = o.getString("levelCode"),
                levelLabelOdia = o.getString("levelLabelOdia"),
                universityName = o.getString("universityName"),
                courseName = o.getString("courseName"),
                semesterOrPaper = o.getString("semesterOrPaper"),
                unitTitle = o.getString("unitTitle"),
                chaptersSummary = o.getString("chaptersSummary"),
                linkedPeriodIds = o.optString("linkedPeriodIds"),
                linkedWriterIds = o.optString("linkedWriterIds"),
                syllabusVersion = o.optString("syllabusVersion", "2025-26")
            )
        }
    }

    private fun parseQuestions(json: String): List<QuestionEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            QuestionEntity(
                id = o.getString("id"),
                linkedType = o.optString("linkedType", "GENERAL"),
                linkedId = o.optString("linkedId", "general"),
                questionFormat = o.optString("questionFormat", "MCQ"),
                marksWeight = o.optInt("marksWeight", 2),
                examName = o.optString("examName", "UGC NET Odia (Practice)"),
                examYear = o.optInt("examYear", 2024),
                isOfficialPyq = o.optBoolean("isOfficialPyq", false),
                subjectTagOdia = o.optString("subjectTagOdia", "ଓଡ଼ିଆ ସାହିତ୍ୟର ଇତିହାସ"),
                questionText = o.getString("questionText"),
                optionA = o.optString("optionA"),
                optionB = o.optString("optionB"),
                optionC = o.optString("optionC"),
                optionD = o.optString("optionD"),
                correctOptionIndex = o.optInt("correctOptionIndex", 0),
                descriptiveAnswer = o.optString("descriptiveAnswer"),
                explanation = o.optString("explanation"),
                sourceCitation = o.optString("sourceCitation")
            )
        }
    }

    private fun parseReferences(json: String, defaultDate: String): List<ReferenceSourceEntity> {
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            ReferenceSourceEntity(
                id = o.getString("id"),
                author = o.getString("author"),
                title = o.getString("title"),
                publisher = o.optString("publisher"),
                editionAndYear = o.optString("editionAndYear"),
                categoryOdia = o.optString("categoryOdia"),
                urlOrArchive = o.optString("urlOrArchive"),
                verificationDate = o.optString("verificationDate", defaultDate)
            )
        }
    }
}
