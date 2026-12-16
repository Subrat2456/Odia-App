package com.subrat.odiasahityayuga.ui.common

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import org.json.JSONArray
import org.json.JSONObject

object AddEntryDialogs {

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun createFormContainer(context: Context): Pair<ScrollView, LinearLayout> {
        val scroll = ScrollView(context)
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val padH = dp(context, 20)
            val padV = dp(context, 12)
            setPadding(padH, padV, padH, padV)
        }
        scroll.addView(
            layout,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        return scroll to layout
    }

    private fun addInputField(
        context: Context,
        container: LinearLayout,
        hint: String,
        initialText: String = "",
        minLines: Int = 1,
        inputType: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    ): TextInputEditText {
        val til = TextInputLayout(
            context,
            null,
            com.google.android.material.R.attr.textInputOutlinedStyle
        ).apply {
            this.hint = hint
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 10)
            }
        }
        val et = TextInputEditText(til.context).apply {
            setText(initialText)
            this.minLines = minLines
            this.inputType = if (minLines > 1) {
                inputType or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            } else {
                inputType
            }
        }
        til.addView(et)
        container.addView(til)
        return et
    }

    private fun addSpinnerField(
        context: Context,
        container: LinearLayout,
        label: String,
        options: List<String>,
        preselectIndex: Int = 0
    ): Spinner {
        val tv = TextView(context).apply {
            text = label
            textSize = 12f
            setPadding(dp(context, 4), dp(context, 4), 0, dp(context, 4))
        }
        container.addView(tv)
        val spinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, options)
            if (preselectIndex in options.indices) setSelection(preselectIndex)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 12)
            }
        }
        container.addView(spinner)
        return spinner
    }

    fun showQuickAddChooserDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillText: String = "",
        periods: List<LiteraryPeriodEntity> = emptyList(),
        writers: List<WriterEntity> = emptyList(),
        awards: List<LiteraryAwardEntity> = emptyList(),
        works: List<LiteraryWorkEntity> = emptyList()
    ) {
        val choices = arrayOf(
            "ନୂତନ ସାହିତ୍ୟିକ ଯୋଡ଼ନ୍ତୁ (Add Writer)",
            "ନୂତନ ସାହିତ୍ୟ କୃତି ଯୋଡ଼ନ୍ତୁ (Add Literary Work)",
            "ନୂତନ ସାହିତ୍ୟ ଯୁଗ / ଧାରା ଯୋଡ଼ନ୍ତୁ (Add Period)",
            "ନୂତନ ଅଭିଧାନ ଶବ୍ଦ ଯୋଡ଼ନ୍ତୁ (Add Dictionary Word)",
            "ନୂତନ ପ୍ରଶ୍ନୋତ୍ତର / MCQ ଯୋଡ଼ନ୍ତୁ (Add Question)",
            "ନୂତନ ବ୍ୟାକରଣ ଅଧ୍ୟାୟ ଯୋଡ଼ନ୍ତୁ (Add Grammar)",
            "ନୂତନ ସାହିତ୍ୟତତ୍ତ୍ୱ ଯୋଡ଼ନ୍ତୁ (Add Theory)",
            "ନୂତନ ବ୍ୟକ୍ତିଗତ ନୋଟ୍ ଯୋଡ଼ନ୍ତୁ (Add Study Note)",
            "ନୂତନ ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ ଯୋଡ଼ନ୍ତୁ (Add Reference)"
        )
        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ବିଷୟ ଯୋଡ଼ନ୍ତୁ (+ Add)")
            .setItems(choices) { _, which ->
                when (which) {
                    0 -> showAddWriterDialog(context, vm, periods, prefillText)
                    1 -> showAddWorkDialog(context, vm, writers, prefillTitle = prefillText)
                    2 -> showAddPeriodDialog(context, vm, prefillText)
                    3 -> showAddDictionaryWordDialog(context, vm, prefillText)
                    4 -> showAddQuestionDialog(context, vm, prefillText)
                    5 -> showAddGrammarDialog(context, vm, prefillText)
                    6 -> showAddTheoryDialog(context, vm, prefillText)
                    7 -> showAddNoteDialog(context, vm, prefillTitle = prefillText)
                    8 -> showAddReferenceDialog(context, vm, prefillText)
                }
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddWriterDialog(
        context: Context,
        vm: SahityaMainViewModel,
        periods: List<LiteraryPeriodEntity>,
        prefillName: String = "",
        onAdded: (WriterEntity) -> Unit = {}
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etNameOdia = addInputField(context, layout, "ସାହିତ୍ୟିକଙ୍କ ନାମ (ଓଡ଼ିଆ) *", prefillName)
        val etNameEnglish = addInputField(context, layout, "Name in English (e.g. Gangadhar Meher)")
        val etTitle = addInputField(context, layout, "ସାହିତ୍ୟିକ ଉପାଧି (ଉଦା: ସ୍ୱଭାବ କବି)")
        val etLifespan = addInputField(context, layout, "ଜୀବନକାଳ (ଉଦା: ୧୮୬୨ – ୧୯୨୪)")
        val eraOptions = listOf("ANCIENT" to "ପ୍ରାଚୀନ", "MEDIEVAL" to "ମଧ୍ୟଯୁଗୀୟ", "MODERN" to "ଆଧୁନିକ", "CONTEMPORARY" to "ସମକାଳୀନ")
        val spEra = addSpinnerField(context, layout, "କାଳ ବିଭାଗ (Era)", eraOptions.map { it.second }, 2)
        val periodChoices = if (periods.isNotEmpty()) periods else emptyList()
        val spPeriod = if (periodChoices.isNotEmpty()) {
            addSpinnerField(context, layout, "ସାହିତ୍ୟ ଯୁଗ", periodChoices.map { it.nameOdia })
        } else null
        val etGenres = addInputField(context, layout, "ପ୍ରଧାନ ସାହିତ୍ୟ ବିଭାଗ (ଉଦା: କାବ୍ୟ, ପ୍ରବନ୍ଧ)")
        val etMajorWorks = addInputField(context, layout, "ପ୍ରମୁଖ କୃତି ସମୂହ", minLines = 2)
        val etIntro = addInputField(context, layout, "ସଂକ୍ଷିପ୍ତ ପରିଚୟ ଓ ଅବଦାନ *", minLines = 3)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ସାହିତ୍ୟିକ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val nameOdia = etNameOdia.text?.toString()?.trim().orEmpty()
                if (nameOdia.isBlank()) {
                    Toast.makeText(context, "ଦୟାକରି ସାହିତ୍ୟିକଙ୍କ ନାମ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val nameEng = etNameEnglish.text?.toString()?.trim().orEmpty().ifBlank { nameOdia }
                val title = etTitle.text?.toString()?.trim().orEmpty().ifBlank { "ଓଡ଼ିଆ ସାହିତ୍ୟିକ" }
                val lifespan = etLifespan.text?.toString()?.trim().orEmpty().ifBlank { "ଅନୁସନ୍ଧାନାଧୀନ" }
                val eraCode = eraOptions[spEra.selectedItemPosition].first
                val selectedPeriod = spPeriod?.let { periodChoices.getOrNull(it.selectedItemPosition) }
                val genres = etGenres.text?.toString()?.trim().orEmpty().ifBlank { "ସାହିତ୍ୟ" }
                val majorWorks = etMajorWorks.text?.toString()?.trim().orEmpty().ifBlank { "ପ୍ରମୁଖ ରଚନାବଳୀ" }
                val intro = etIntro.text?.toString()?.trim().orEmpty().ifBlank {
                    "$nameOdia ଓଡ଼ିଆ ସାହିତ୍ୟର ଜଣେ ଉଲ୍ଲେଖନୀୟ ସାହିତ୍ୟିକ।"
                }
                val id = "custom_writer_${System.currentTimeMillis()}"
                val sectionsJson = JSONArray().apply {
                    put(JSONObject().apply {
                        put("number", 1)
                        put("heading", "ପରିଚୟ ଓ ଜୀବନୀ")
                        put("body", intro)
                        put("quotation", "")
                        put("subPoints", JSONArray())
                    })
                    put(JSONObject().apply {
                        put("number", 2)
                        put("heading", "ପ୍ରମୁଖ ସାହିତ୍ୟ କୃତି")
                        put("body", majorWorks)
                        put("quotation", "")
                        put("subPoints", JSONArray())
                    })
                }.toString()
                val bioJson = JSONArray().apply {
                    put(JSONObject().put("label", "ନାମ").put("value", nameOdia))
                    put(JSONObject().put("label", "ଉପାଧି").put("value", title))
                    put(JSONObject().put("label", "ଜୀବନକାଳ").put("value", lifespan))
                    put(JSONObject().put("label", "ସାହିତ୍ୟ ଯୁଗ").put("value", selectedPeriod?.nameOdia ?: "ସାଧାରଣ"))
                    put(JSONObject().put("label", "ବିଭାଗ").put("value", genres))
                }.toString()

                val writer = WriterEntity(
                    id = id,
                    nameOdia = nameOdia,
                    nameEnglish = nameEng,
                    transliterationKeywords = "$nameOdia $nameEng $title",
                    academicArticleTitle = "$nameOdia — ସାହିତ୍ୟିକ ପରିଚୟ ଓ କୃତିତ୍ୱ",
                    literaryTitle = title,
                    titleAwardedBy = "ସ୍ୱ-ସଂଯୋଜିତ ଗବେଷଣା ତଥ୍ୟ",
                    aliases = "",
                    penName = "",
                    birthDateOdia = lifespan,
                    birthYearSort = 2000,
                    deathDateOdia = "",
                    lifespanOdia = lifespan,
                    birthPlaceOdia = "ଓଡ଼ିଶା",
                    fatherName = "",
                    motherName = "",
                    educationSummary = "",
                    professionSummary = "ସାହିତ୍ୟ ସାଧନା",
                    periodId = selectedPeriod?.id,
                    periodNameOdia = selectedPeriod?.nameOdia ?: "ଆଧୁନିକ ଓଡ଼ିଆ ସାହିତ୍ୟ",
                    eraGroup = eraCode,
                    genderCategory = "ସାଧାରଣ",
                    primaryGenres = genres,
                    firstWork = majorWorks.substringBefore(",").trim(),
                    lastWork = "",
                    majorWorksSummary = majorWorks,
                    awardsSummary = "",
                    literaryPhilosophy = intro,
                    verificationStatus = "PARTIALLY_DOCUMENTED",
                    verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                    modeShortIntro = intro,
                    modeSimpleDiscussion = "$intro\n\nପ୍ରମୁଖ କୃତି: $majorWorks",
                    modeDetailedDiscussion = "$intro\n\nପ୍ରମୁଖ କୃତି: $majorWorks",
                    modeResearchDiscussion = intro,
                    modeExamUsefulAnswer = "$nameOdia ($lifespan) — ପ୍ରମୁଖ କୃତି: $majorWorks",
                    modeWordByWordNote = majorWorks,
                    modeKeyFacts = "ଉପାଧି: $title • ଯୁଗ: ${selectedPeriod?.nameOdia ?: eraCode} • କୃତି: $majorWorks",
                    modeQuickRevision = "$nameOdia: $majorWorks",
                    articleSectionsJson = sectionsJson,
                    biographyTableJson = bioJson,
                    bibliographyJson = "[]",
                    characteristicsJson = "[]",
                    influencesText = "",
                    languageAndStyleText = "",
                    philosophyDetailedText = intro,
                    contributionDetailedText = intro,
                    comparisonWithContemporaries = "",
                    awardsDetailedText = "",
                    criticOpinionsText = "",
                    limitationsText = "",
                    conclusionText = intro,
                    referencesText = "ଉପଭୋକ୍ତାଙ୍କ ଦ୍ୱାରା ଅଫଲାଇନ୍ କୋଷରେ ସଂଯୋଜିତ",
                    featuredOrder = 999
                )
                vm.addWriter(writer)
                onAdded(writer)
                Toast.makeText(context, "‘$nameOdia’ ସଫଳତାର ସହ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddPeriodDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillName: String = "",
        nextOrderIndex: Int = 31
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etNameOdia = addInputField(context, layout, "ଯୁଗ ବା ଧାରାର ନାମ (ଓଡ଼ିଆ) *", prefillName)
        val etNameEnglish = addInputField(context, layout, "English Name")
        val catOptions = listOf(
            "HISTORICAL_ERA" to "ଐତିହାସିକ ଯୁଗ",
            "LITERARY_MOVEMENT" to "ସାହିତ୍ୟିକ ଆନ୍ଦୋଳନ",
            "GENRE_THEMATIC" to "ବିଭାଗ ଓ ବିଷୟଧାରା"
        )
        val spCat = addSpinnerField(context, layout, "ବର୍ଗୀକରଣ", catOptions.map { it.second })
        val etTimeRange = addInputField(context, layout, "ସମୟ ସୀମା (ଉଦା: ୧୯୫୦ – ୧୯୮୦)")
        val etMajorWriters = addInputField(context, layout, "ପ୍ରମୁଖ ସାହିତ୍ୟିକ ଓ କୃତି", minLines = 2)
        val etSummary = addInputField(context, layout, "ସାରାଂଶ ଓ ବୈଶିଷ୍ଟ୍ୟ *", minLines = 3)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ସାହିତ୍ୟ ଯୁଗ / ଧାରା ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val name = etNameOdia.text?.toString()?.trim().orEmpty()
                if (name.isBlank()) {
                    Toast.makeText(context, "ଦୟାକରି ଯୁଗର ନାମ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val (catType, catLabel) = catOptions[spCat.selectedItemPosition]
                val summary = etSummary.text?.toString()?.trim().orEmpty().ifBlank { "$name ବିଷୟରେ ଅଧ୍ୟୟନ ଟିପ୍ପଣୀ।" }
                val major = etMajorWriters.text?.toString()?.trim().orEmpty()
                val period = LiteraryPeriodEntity(
                    id = "custom_period_${System.currentTimeMillis()}",
                    orderIndex = nextOrderIndex,
                    nameOdia = name,
                    nameEnglish = etNameEnglish.text?.toString()?.trim().orEmpty().ifBlank { name },
                    categoryType = catType,
                    categoryLabelOdia = catLabel,
                    timeRangeOdia = etTimeRange.text?.toString()?.trim().orEmpty().ifBlank { "ସମକାଳୀନ" },
                    startYearApprox = 2000,
                    summaryOdia = summary,
                    historicalBackground = summary,
                    socialConditions = "",
                    politicalBackground = "",
                    religiousInfluences = "",
                    literaryCharacteristics = summary,
                    languageStyle = "",
                    majorWritersSummary = major,
                    majorWorksSummary = major,
                    literaryMovementsNote = "",
                    contributions = summary,
                    limitations = "",
                    scholarlyDebates = "",
                    examNotes = "$name • $major",
                    referencesText = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                    verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                )
                vm.addPeriod(period)
                Toast.makeText(context, "‘$name’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddWorkDialog(
        context: Context,
        vm: SahityaMainViewModel,
        writers: List<WriterEntity>,
        preselectedWriterId: String? = null,
        prefillTitle: String = ""
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etTitleOdia = addInputField(context, layout, "କୃତିର ନାମ (ଓଡ଼ିଆ) *", prefillTitle)
        val etTitleEng = addInputField(context, layout, "Title in English")
        val preIdx = if (!preselectedWriterId.isNullOrBlank()) {
            writers.indexOfFirst { it.id == preselectedWriterId }.coerceAtLeast(0)
        } else 0
        val spWriter = if (writers.isNotEmpty()) {
            addSpinnerField(context, layout, "ରଚୟିତା (ସାହିତ୍ୟିକ)", writers.map { it.nameOdia }, preIdx)
        } else null
        val etGenre = addInputField(context, layout, "ସାହିତ୍ୟ ବିଭାଗ (ଉଦା: କାବ୍ୟ / ଉପନ୍ୟାସ / ଗଳ୍ପ / ନାଟକ)")
        val etYear = addInputField(context, layout, "ପ୍ରକାଶନ ବର୍ଷ (ଉଦା: ୧୯୨୫)")
        val etTheme = addInputField(context, layout, "ମୂଳ ବିଷୟବସ୍ତୁ", minLines = 2)
        val etSummary = addInputField(context, layout, "ପରିଚୟ ଓ ସାରାଂଶ *", minLines = 3)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ସାହିତ୍ୟ କୃତି ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitleOdia.text?.toString()?.trim().orEmpty()
                if (title.isBlank()) {
                    Toast.makeText(context, "ଦୟାକରି କୃତିର ନାମ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val selectedWriter = spWriter?.let { writers.getOrNull(it.selectedItemPosition) }
                val writerId = selectedWriter?.id ?: preselectedWriterId ?: "radhanath_ray"
                val writerName = selectedWriter?.nameOdia ?: "ଓଡ଼ିଆ ସାହିତ୍ୟିକ"
                val summary = etSummary.text?.toString()?.trim().orEmpty().ifBlank { "$title — $writerName ଙ୍କ ଏକ ବିଶିଷ୍ଟ ରଚନା।" }
                val theme = etTheme.text?.toString()?.trim().orEmpty().ifBlank { summary }
                val work = LiteraryWorkEntity(
                    id = "custom_work_${System.currentTimeMillis()}",
                    writerId = writerId,
                    writerNameOdia = writerName,
                    titleOdia = title,
                    titleEnglish = etTitleEng.text?.toString()?.trim().orEmpty().ifBlank { title },
                    genreOdia = etGenre.text?.toString()?.trim().orEmpty().ifBlank { "ସାହିତ୍ୟ କୃତି" },
                    compositionYear = etYear.text?.toString()?.trim().orEmpty(),
                    publicationYear = etYear.text?.toString()?.trim().orEmpty().ifBlank { "ଅଜ୍ଞାତ" },
                    editionNotes = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                    publisher = "",
                    isPublicDomain = false,
                    hasOriginalText = false,
                    copyrightNotice = "",
                    introduction = summary,
                    background = "",
                    titleSignificance = "",
                    coreTheme = theme,
                    storySummary = summary,
                    majorCharacters = "",
                    characterAnalysis = "",
                    emotionalTheme = "",
                    rasaAndBhava = "",
                    chhanda = "",
                    alankara = "",
                    languageAndStyle = "",
                    symbolsAndImagery = "",
                    socialConsciousness = "",
                    philosophicalConsciousness = "",
                    humanValues = "",
                    literaryImportance = summary,
                    criticalEvaluation = "",
                    limitations = "",
                    conclusion = summary,
                    referencesText = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                    verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                )
                vm.addWork(work)
                Toast.makeText(context, "‘$title’ କୃତି ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddDictionaryWordDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillWord: String = ""
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etWord = addInputField(context, layout, "ଓଡ଼ିଆ ଶବ୍ଦ *", prefillWord)
        val etTranslit = addInputField(context, layout, "ଇଂରାଜୀ ଉଚ୍ଚାରଣ (Transliteration)")
        val etPos = addInputField(context, layout, "ପଦ ବିଭାଗ (ବିଶେଷ୍ୟ / ବିଶେଷଣ / କ୍ରିୟା / ଅବ୍ୟୟ)")
        val etSimple = addInputField(context, layout, "ସରଳ ଅର୍ଥ *", minLines = 2)
        val etContext = addInputField(context, layout, "ସାହିତ୍ୟିକ ପ୍ରୟୋଗ / ଉଦାହରଣ", minLines = 2)
        val etSyn = addInputField(context, layout, "ପ୍ରତିଶବ୍ଦ (Synonyms)")
        val etAnt = addInputField(context, layout, "ବିପରୀତ ଶବ୍ଦ (Antonyms)")

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ଅଭିଧାନ ଶବ୍ଦ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val word = etWord.text?.toString()?.trim().orEmpty()
                val meaning = etSimple.text?.toString()?.trim().orEmpty()
                if (word.isBlank() || meaning.isBlank()) {
                    Toast.makeText(context, "ଶବ୍ଦ ଏବଂ ଅର୍ଥ ଲେଖିବା ଆବଶ୍ୟକ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                vm.addDictionaryWord(
                    DictionaryWordEntity(
                        id = "custom_word_${System.currentTimeMillis()}",
                        wordOdia = word,
                        transliteration = etTranslit.text?.toString()?.trim().orEmpty().ifBlank { word },
                        partOfSpeech = etPos.text?.toString()?.trim().orEmpty().ifBlank { "ବିଶେଷ୍ୟ" },
                        spellingVariants = "",
                        simpleMeaning = meaning,
                        contextualMeaning = meaning,
                        literaryUsage = etContext.text?.toString()?.trim().orEmpty().ifBlank { meaning },
                        synonyms = etSyn.text?.toString()?.trim().orEmpty(),
                        antonyms = etAnt.text?.toString()?.trim().orEmpty()
                    )
                )
                Toast.makeText(context, "‘$word’ ଅଭିଧାନରେ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddGrammarDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillTitle: String = "",
        nextOrder: Int = 9
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etTitleOdia = addInputField(context, layout, "ଅଧ୍ୟାୟ ଶୀର୍ଷକ (ଓଡ଼ିଆ) *", prefillTitle)
        val etTitleEng = addInputField(context, layout, "Chapter Title (English)")
        val etCat = addInputField(context, layout, "ବିଭାଗ (ଉଦା: ଧ୍ୱନି / ଶବ୍ଦ / ବାକ୍ୟ / ଛନ୍ଦ / ଅଳଙ୍କାର)")
        val etDef = addInputField(context, layout, "ସଂଜ୍ଞା (Definition) *", minLines = 2)
        val etRules = addInputField(context, layout, "ନିୟମାବଳୀ (Rules)", minLines = 3)
        val etEx = addInputField(context, layout, "ଉଦାହରଣ (Examples)", minLines = 2)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ବ୍ୟାକରଣ ଅଧ୍ୟାୟ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitleOdia.text?.toString()?.trim().orEmpty()
                val def = etDef.text?.toString()?.trim().orEmpty()
                if (title.isBlank() || def.isBlank()) {
                    Toast.makeText(context, "ଶୀର୍ଷକ ଏବଂ ସଂଜ୍ଞା ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                vm.addGrammarChapter(
                    GrammarChapterEntity(
                        id = "custom_grammar_${System.currentTimeMillis()}",
                        chapterOrder = nextOrder,
                        titleOdia = title,
                        titleEnglish = etTitleEng.text?.toString()?.trim().orEmpty().ifBlank { title },
                        categoryOdia = etCat.text?.toString()?.trim().orEmpty().ifBlank { "ଓଡ଼ିଆ ବ୍ୟାକରଣ" },
                        definitionOdia = def,
                        rulesOdia = etRules.text?.toString()?.trim().orEmpty().ifBlank { def },
                        examplesOdia = etEx.text?.toString()?.trim().orEmpty(),
                        exercisesJson = "[]"
                    )
                )
                Toast.makeText(context, "‘$title’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddTheoryDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillTitle: String = "",
        nextOrder: Int = 11
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etTitleOdia = addInputField(context, layout, "ସାହିତ୍ୟତତ୍ତ୍ୱ ଶୀର୍ଷକ (ଓଡ଼ିଆ) *", prefillTitle)
        val etTitleEng = addInputField(context, layout, "English Title")
        val catOptions = listOf(
            "BHASHATATWA" to "ଓଡ଼ିଆ ଭାଷାତତ୍ତ୍ୱ",
            "KAVYATATWA" to "କାବ୍ୟତତ୍ତ୍ୱ",
            "PRACHYA" to "ପ୍ରାଚ୍ୟ ତତ୍ତ୍ୱ",
            "PASCHATYA" to "ପାଶ୍ଚାତ୍ୟ ତତ୍ତ୍ୱ",
            "RESEARCH_METHODOLOGY" to "ଗବେଷଣା ପଦ୍ଧତି"
        )
        val spCat = addSpinnerField(context, layout, "ତତ୍ତ୍ୱ ବିଭାଗ", catOptions.map { it.second })
        val etTheorist = addInputField(context, layout, "ପ୍ରବକ୍ତା / ଆଚାର୍ଯ୍ୟ (Theorist)")
        val etSummary = addInputField(context, layout, "ମୂଳ ସାରାଂଶ ଓ ବିସ୍ତୃତ ଆଲୋଚନା *", minLines = 3)
        val etExamples = addInputField(context, layout, "ଓଡ଼ିଆ ସାହିତ୍ୟରେ ପ୍ରୟୋଗ / ଉଦାହରଣ", minLines = 2)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ସାହିତ୍ୟତତ୍ତ୍ୱ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitleOdia.text?.toString()?.trim().orEmpty()
                val summary = etSummary.text?.toString()?.trim().orEmpty()
                if (title.isBlank() || summary.isBlank()) {
                    Toast.makeText(context, "ଶୀର୍ଷକ ଏବଂ ଆଲୋଚନା ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val (catCode, catLabel) = catOptions[spCat.selectedItemPosition]
                vm.addTheory(
                    LiteraryTheoryEntity(
                        id = "custom_theory_${System.currentTimeMillis()}",
                        orderIndex = nextOrder,
                        moduleCategory = catCode,
                        moduleLabelOdia = catLabel,
                        titleOdia = title,
                        titleEnglish = etTitleEng.text?.toString()?.trim().orEmpty().ifBlank { title },
                        theoristName = etTheorist.text?.toString()?.trim().orEmpty().ifBlank { "ଆଚାର୍ଯ୍ୟ" },
                        eraOrPeriod = "ଶାସ୍ତ୍ରୀୟ / ଆଧୁନିକ",
                        summaryOdia = summary,
                        detailedExplanation = summary,
                        odiaExamples = etExamples.text?.toString()?.trim().orEmpty(),
                        criticalRelevance = summary,
                        referencesText = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(context, "‘$title’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddAwardRecipientDialog(
        context: Context,
        vm: SahityaMainViewModel,
        awards: List<LiteraryAwardEntity>,
        writers: List<WriterEntity>
    ) {
        if (awards.isEmpty()) {
            Toast.makeText(context, "ପୁରସ୍କାର ତାଲିକା ଲୋଡ୍ ହେଉଛି", Toast.LENGTH_SHORT).show()
            return
        }
        val (scroll, layout) = createFormContainer(context)
        val spAward = addSpinnerField(context, layout, "ପୁରସ୍କାର ନାମ", awards.map { it.nameOdia })
        val etYear = addInputField(
            context,
            layout,
            "ପୁରସ୍କାର ବର୍ଷ (ଉଦା: 2024) *",
            inputType = InputType.TYPE_CLASS_NUMBER
        )
        val etRecipientOdia = addInputField(context, layout, "ବିଜେତାଙ୍କ ନାମ (ଓଡ଼ିଆ) *")
        val etRecipientEng = addInputField(context, layout, "Recipient Name (English)")
        val etWork = addInputField(context, layout, "ପୁରସ୍କୃତ କୃତି *")
        val writerOptions = listOf("(କୌଣସି ନୁହେଁ)" to null) + writers.map { it.nameOdia to it.id }
        val spWriter = addSpinnerField(context, layout, "ସଂଯୁକ୍ତ ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ (ଇଚ୍ଛାଧୀନ)", writerOptions.map { it.first })

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ପୁରସ୍କାର ବିଜେତା ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val name = etRecipientOdia.text?.toString()?.trim().orEmpty()
                val year = etYear.text?.toString()?.trim()?.toIntOrNull() ?: 2024
                if (name.isBlank()) {
                    Toast.makeText(context, "ବିଜେତାଙ୍କ ନାମ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val award = awards[spAward.selectedItemPosition]
                val linkedId = writerOptions[spWriter.selectedItemPosition].second
                vm.addAwardRecipient(
                    AwardRecipientEntity(
                        id = "custom_rec_${System.currentTimeMillis()}",
                        awardId = award.id,
                        awardYear = year,
                        recipientNameOdia = name,
                        recipientNameEnglish = etRecipientEng.text?.toString()?.trim().orEmpty().ifBlank { name },
                        awardedWorkOdia = etWork.text?.toString()?.trim().orEmpty().ifBlank { "ସାମଗ୍ରିକ ଅବଦାନ" },
                        linkedWriterId = linkedId
                    )
                )
                Toast.makeText(context, "‘$name’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddSyllabusDialog(
        context: Context,
        vm: SahityaMainViewModel
    ) {
        val (scroll, layout) = createFormContainer(context)
        val levels = listOf(
            "PLUS2" to "+୨ CHSE",
            "BA" to "+୩ / BA",
            "MA" to "MA / PG",
            "BED" to "B.Ed",
            "UGC_NET" to "UGC NET"
        )
        val spLevel = addSpinnerField(context, layout, "ପାଠ୍ୟକ୍ରମ ସ୍ତର", levels.map { it.second })
        val etUni = addInputField(context, layout, "ବିଶ୍ୱବିଦ୍ୟାଳୟ / ବୋର୍ଡ (ଉଦା: ଉତ୍କଳ / UGC)")
        val etSem = addInputField(context, layout, "ସେମିଷ୍ଟାର୍ / ପେପର୍ (ଉଦା: Paper-II / Sem-3)")
        val etUnit = addInputField(context, layout, "ଏକକ ଶୀର୍ଷକ (Unit Title) *")
        val etChapters = addInputField(context, layout, "ପାଠ୍ୟ ବିଷୟବସ୍ତୁ *", minLines = 3)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ପାଠ୍ୟକ୍ରମ ଏକକ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val unit = etUnit.text?.toString()?.trim().orEmpty()
                val chapters = etChapters.text?.toString()?.trim().orEmpty()
                if (unit.isBlank() || chapters.isBlank()) {
                    Toast.makeText(context, "ଏକକ ଶୀର୍ଷକ ଏବଂ ବିଷୟବସ୍ତୁ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val (code, label) = levels[spLevel.selectedItemPosition]
                vm.addSyllabus(
                    SyllabusEntity(
                        id = "custom_syl_${System.currentTimeMillis()}",
                        levelCode = code,
                        levelLabelOdia = label,
                        universityName = etUni.text?.toString()?.trim().orEmpty().ifBlank { "ଓଡ଼ିଶା ବିଶ୍ୱବିଦ୍ୟାଳୟ" },
                        courseName = label,
                        semesterOrPaper = etSem.text?.toString()?.trim().orEmpty().ifBlank { "Custom Unit" },
                        unitTitle = unit,
                        chaptersSummary = chapters,
                        linkedPeriodIds = "",
                        linkedWriterIds = "",
                        syllabusVersion = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(context, "‘$unit’ ପାଠ୍ୟକ୍ରମରେ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddQuestionDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillQuestion: String = ""
    ) {
        val (scroll, layout) = createFormContainer(context)
        val formats = listOf("MCQ" to "ବହୁବିକଳ୍ପ (MCQ)", "DESCRIPTIVE" to "ଦୀର୍ଘ / ସଂକ୍ଷିପ୍ତ ଉତ୍ତର")
        val spFormat = addSpinnerField(context, layout, "ପ୍ରଶ୍ନର ପ୍ରକାର", formats.map { it.second })
        val etExam = addInputField(context, layout, "ପରୀକ୍ଷା ନାମ (ଉଦା: UGC NET / +3 / MA)")
        val etSubject = addInputField(context, layout, "ବିଷୟ ଟ୍ୟାଗ୍ (ଉଦା: ରାଧାନାଥ ଯୁଗ)")
        val etQuestion = addInputField(context, layout, "ପ୍ରଶ୍ନ *", prefillQuestion, minLines = 2)
        val etOptA = addInputField(context, layout, "ବିକଳ୍ପ (କ) — MCQ ପାଇଁ")
        val etOptB = addInputField(context, layout, "ବିକଳ୍ପ (ଖ) — MCQ ପାଇଁ")
        val etOptC = addInputField(context, layout, "ବିକଳ୍ପ (ଗ) — MCQ ପାଇଁ")
        val etOptD = addInputField(context, layout, "ବିକଳ୍ପ (ଘ) — MCQ ପାଇଁ")
        val spCorrect = addSpinnerField(context, layout, "ସଠିକ୍ ବିକଳ୍ପ (MCQ ପାଇଁ)", listOf("କ (Option A)", "ଖ (Option B)", "ଗ (Option C)", "ଘ (Option D)"))
        val etAnswer = addInputField(context, layout, "ଆଦର୍ଶ ଉତ୍ତର / ବ୍ୟାଖ୍ୟା *", minLines = 2)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ପ୍ରଶ୍ନୋତ୍ତର ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val qText = etQuestion.text?.toString()?.trim().orEmpty()
                if (qText.isBlank()) {
                    Toast.makeText(context, "ଦୟାକରି ପ୍ରଶ୍ନ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val fmt = formats[spFormat.selectedItemPosition].first
                val desc = etAnswer.text?.toString()?.trim().orEmpty()
                vm.addQuestion(
                    QuestionEntity(
                        id = "custom_q_${System.currentTimeMillis()}",
                        linkedType = "GENERAL",
                        linkedId = "custom",
                        questionFormat = fmt,
                        marksWeight = if (fmt == "MCQ") 2 else 10,
                        examName = etExam.text?.toString()?.trim().orEmpty().ifBlank { "ସ୍ୱ-ଅଭ୍ୟାସ" },
                        examYear = 2025,
                        isOfficialPyq = false,
                        subjectTagOdia = etSubject.text?.toString()?.trim().orEmpty().ifBlank { "ଓଡ଼ିଆ ସାହିତ୍ୟ" },
                        questionText = qText,
                        optionA = etOptA.text?.toString()?.trim().orEmpty().ifBlank { "ବିକଳ୍ପ କ" },
                        optionB = etOptB.text?.toString()?.trim().orEmpty().ifBlank { "ବିକଳ୍ପ ଖ" },
                        optionC = etOptC.text?.toString()?.trim().orEmpty().ifBlank { "ବିକଳ୍ପ ଗ" },
                        optionD = etOptD.text?.toString()?.trim().orEmpty().ifBlank { "ବିକଳ୍ପ ଘ" },
                        correctOptionIndex = spCorrect.selectedItemPosition,
                        descriptiveAnswer = desc,
                        explanation = desc.ifBlank { "ଉପଭୋକ୍ତାଙ୍କ ଦ୍ୱାରା ସଂଯୋଜିତ" },
                        sourceCitation = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(context, "ନୂତନ ପ୍ରଶ୍ନ ସଫଳତାର ସହ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddBookmarkDialog(
        context: Context,
        vm: SahityaMainViewModel,
        writers: List<WriterEntity>,
        periods: List<LiteraryPeriodEntity>,
        works: List<LiteraryWorkEntity>
    ) {
        val items = mutableListOf<Triple<String, String, Pair<String, String>>>()
        writers.forEach { items.add(Triple("WRITER", it.id, "ସାହିତ୍ୟିକ: ${it.nameOdia}" to it.periodNameOdia)) }
        periods.forEach { items.add(Triple("PERIOD", it.id, "ଯୁଗ: ${it.nameOdia}" to it.timeRangeOdia)) }
        works.forEach { items.add(Triple("WORK", it.id, "କୃତି: ${it.titleOdia}" to it.writerNameOdia)) }
        if (items.isEmpty()) return

        val labels = items.map { it.third.first }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle("ବୁକ୍‌ମାର୍କ ଯୋଡ଼ିବାକୁ ବିଷୟ ଚୟନ କରନ୍ତୁ")
            .setItems(labels) { _, idx ->
                val chosen = items[idx]
                vm.addBookmark(
                    BookmarkEntity(
                        itemType = chosen.first,
                        itemId = chosen.second,
                        title = chosen.third.first.substringAfter(": ").trim(),
                        subtitle = chosen.third.second
                    )
                )
                Toast.makeText(context, "ବୁକ୍‌ମାର୍କ ସାଇତାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddReferenceDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillTitle: String = ""
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etTitle = addInputField(context, layout, "ଗ୍ରନ୍ଥ / ପ୍ରବନ୍ଧ ଶୀର୍ଷକ *", prefillTitle)
        val etAuthor = addInputField(context, layout, "ଲେଖକ / ସଂସ୍ଥା *")
        val etPublisher = addInputField(context, layout, "ପ୍ରକାଶକ (Publisher)")
        val etYear = addInputField(context, layout, "ସଂସ୍କରଣ ଓ ବର୍ଷ")
        val etCategory = addInputField(context, layout, "ବିଭାଗ (ଉଦା: ସାହିତ୍ୟ ଇତିହାସ / ସମାଲୋଚନା)")
        val etArchive = addInputField(context, layout, "ଅଭିଲେଖ / ସୂତ୍ର (ISBN / Archive)")

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitle.text?.toString()?.trim().orEmpty()
                val author = etAuthor.text?.toString()?.trim().orEmpty()
                if (title.isBlank() || author.isBlank()) {
                    Toast.makeText(context, "ଶୀର୍ଷକ ଏବଂ ଲେଖକଙ୍କ ନାମ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                vm.addReference(
                    ReferenceSourceEntity(
                        id = "custom_ref_${System.currentTimeMillis()}",
                        author = author,
                        title = title,
                        publisher = etPublisher.text?.toString()?.trim().orEmpty().ifBlank { "ସ୍ୱ-ସଂଯୋଜିତ" },
                        editionAndYear = etYear.text?.toString()?.trim().orEmpty().ifBlank { "୨୦୨୫" },
                        categoryOdia = etCategory.text?.toString()?.trim().orEmpty().ifBlank { "ଗବେଷଣା ସନ୍ଦର୍ଭ" },
                        urlOrArchive = etArchive.text?.toString()?.trim().orEmpty(),
                        verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(context, "‘$title’ ସନ୍ଦର୍ଭରେ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddNoteDialog(
        context: Context,
        vm: SahityaMainViewModel,
        prefillTitle: String = ""
    ) {
        val (scroll, layout) = createFormContainer(context)
        val etTitle = addInputField(context, layout, "ନୋଟ୍ ଶୀର୍ଷକ *", prefillTitle)
        val etTags = addInputField(context, layout, "ଟ୍ୟାଗ୍ (ଉଦା: UGC NET, ସାରଳା ଦାସ)")
        val etContent = addInputField(context, layout, "ଅଧ୍ୟୟନ ନୋଟ୍ *", minLines = 4)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ଅଧ୍ୟୟନ ନୋଟ୍")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitle.text?.toString()?.trim().orEmpty()
                val content = etContent.text?.toString()?.trim().orEmpty()
                if (title.isBlank() && content.isBlank()) return@setPositiveButton
                vm.saveNote(
                    PersonalNoteEntity(
                        linkedItemType = "GENERAL",
                        linkedItemId = "",
                        linkedItemTitle = "",
                        title = title.ifBlank { "ଶୀର୍ଷକହୀନ ନୋଟ୍" },
                        content = content,
                        tags = etTags.text?.toString()?.trim().orEmpty()
                    )
                )
                Toast.makeText(context, "ନୋଟ୍ ସୁରକ୍ଷିତ ହେଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    fun showAddOriginalSectionDialog(
        context: Context,
        vm: SahityaMainViewModel,
        works: List<LiteraryWorkEntity>,
        preselectedWorkId: String
    ) {
        if (works.isEmpty()) return
        val (scroll, layout) = createFormContainer(context)
        val preIdx = works.indexOfFirst { it.id == preselectedWorkId }.coerceAtLeast(0)
        val spWork = addSpinnerField(context, layout, "କୃତି ଚୟନ", works.map { it.titleOdia }, preIdx)
        val etTitle = addInputField(context, layout, "ପଦ / ଅଂଶ ଶୀର୍ଷକ *")
        val etMula = addInputField(context, layout, "ମୂଳପାଠ (Original Verse/Prose) *", minLines = 3)
        val etSaralartha = addInputField(context, layout, "ସରଳାର୍ଥ (Simple Meaning) *", minLines = 2)
        val etBhabartha = addInputField(context, layout, "ଭାବାର୍ଥ ଓ ବ୍ୟାଖ୍ୟା", minLines = 2)

        AlertDialog.Builder(context)
            .setTitle("ନୂତନ ପଦ-ଅନ୍ୱୟ ଅଂଶ ଯୋଡ଼ନ୍ତୁ")
            .setView(scroll)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitle.text?.toString()?.trim().orEmpty()
                val mula = etMula.text?.toString()?.trim().orEmpty()
                if (title.isBlank() || mula.isBlank()) {
                    Toast.makeText(context, "ଶୀର୍ଷକ ଏବଂ ମୂଳପାଠ ଲେଖନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val wk = works[spWork.selectedItemPosition]
                vm.addOriginalTextSection(
                    OriginalTextSectionEntity(
                        id = "custom_sec_${System.currentTimeMillis()}",
                        workId = wk.id,
                        sectionNumber = 99,
                        sectionTitle = title,
                        mulaPatha = mula,
                        shabdarthaJson = "[]",
                        padartha = etSaralartha.text?.toString()?.trim().orEmpty(),
                        anwaya = mula,
                        gadyarupa = etSaralartha.text?.toString()?.trim().orEmpty(),
                        saralartha = etSaralartha.text?.toString()?.trim().orEmpty(),
                        bhabartha = etBhabartha.text?.toString()?.trim().orEmpty(),
                        saramarma = etBhabartha.text?.toString()?.trim().orEmpty(),
                        byakhya = etBhabartha.text?.toString()?.trim().orEmpty(),
                        samalochana = "",
                        rasaChhandaAlankara = ""
                    )
                )
                Toast.makeText(context, "ମୂଳପାଠ ଅଂଶ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }
}
