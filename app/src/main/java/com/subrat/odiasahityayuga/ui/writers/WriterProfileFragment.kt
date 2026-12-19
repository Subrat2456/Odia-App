package com.subrat.odiasahityayuga.ui.writers

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentWriterProfileBinding
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.data.entities.LiteraryWorkEntity
import com.subrat.odiasahityayuga.data.entities.QuestionEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.domain.models.BiographyRow
import com.subrat.odiasahityayuga.domain.models.WriterLearningMode
import com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class WriterProfileFragment : Fragment() {

    private var _binding: FragmentWriterProfileBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var writer: WriterEntity? = null
    private var linkedWorks: List<LiteraryWorkEntity> = emptyList()
    private var linkedQuestions: List<QuestionEntity> = emptyList()
    private var isBookmarked = false
    private var activeTabIndex = 0
    private var activeMode = WriterLearningMode.SHORT_INTRO
    private var showEnglishSubtitles = true

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWriterProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val writerId = arguments?.getString("writerId").orEmpty()
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        setupLearningModeChips()
        setupTabs()

        binding.btnOpenInReader.setOnClickListener {
            if (writerId.isNotBlank()) {
                findNavController().navigate(
                    R.id.readerFragment,
                    bundleOf("itemType" to "WRITER", "itemId" to writerId)
                )
            }
        }
        binding.btnBookmarkWriter.setOnClickListener {
            val w = writer ?: return@setOnClickListener
            vm.toggleBookmark("WRITER", w.id, w.nameOdia, w.academicArticleTitle, isBookmarked)
        }
        binding.btnCompareWriter.setOnClickListener {
            if (writerId.isNotBlank()) {
                findNavController().navigate(
                    R.id.compareWritersFragment,
                    bundleOf("writerAId" to writerId)
                )
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.repository.observeWriter(writerId).collect { entity ->
                        if (entity != null) {
                            writer = entity
                            renderHeaderAndMode(entity)
                            renderActiveTab()
                        } else if (writer == null) {
                            renderMissingWriter(writerId)
                        }
                    }
                }
                launch {
                    vm.repository.getWorksByWriter(writerId).collect { works ->
                        linkedWorks = works
                        if (activeTabIndex == 2) renderActiveTab()
                    }
                }
                launch {
                    vm.repository.getQuestionsForItem("WRITER", writerId).collect { qs ->
                        linkedQuestions = qs
                        if (activeTabIndex == 4) renderActiveTab()
                    }
                }
                launch {
                    vm.readerSettings.collect { settings ->
                        if (showEnglishSubtitles != settings.showEnglishSubtitles) {
                            showEnglishSubtitles = settings.showEnglishSubtitles
                            writer?.let { renderHeaderAndMode(it) }
                        }
                    }
                }
                launch {
                    vm.repository.isBookmarked("WRITER", writerId).collect { bm ->
                        isBookmarked = bm
                        binding.btnBookmarkWriter.text = if (bm) "ସାଇତା" else "ସାଇତନ୍ତୁ"
                        binding.btnBookmarkWriter.setIconResource(
                            if (bm) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                        )
                    }
                }
            }
        }
    }

    private fun setupLearningModeChips() {
        binding.chipGroupLearningModes.removeAllViews()
        WriterLearningMode.entries.forEachIndexed { idx, mode ->
            val chip = Chip(requireContext()).apply {
                text = mode.labelOdia
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    activeMode = mode
                    writer?.let { renderLearningModeContent(it) }
                }
            }
            binding.chipGroupLearningModes.addView(chip)
        }
    }

    private fun setupTabs() {
        val tabLabels = listOf("ପରିଚୟ", "ଜୀବନୀ", "କୃତି", "କୃତିତ୍ୱ", "ପ୍ରଶ୍ନୋତ୍ତର", "ସନ୍ଦର୍ଭ")
        binding.tabLayoutWriter.removeAllTabs()
        tabLabels.forEach { label ->
            binding.tabLayoutWriter.addTab(binding.tabLayoutWriter.newTab().setText(label))
        }
        binding.tabLayoutWriter.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                activeTabIndex = tab?.position ?: 0
                renderActiveTab()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun renderHeaderAndMode(w: WriterEntity) {
        binding.toolbar.title = w.nameOdia
        val badge = w.literaryTitle.takeIf { it != "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ" } ?: w.periodNameOdia
        binding.tvWriterHeaderTitleBadge.text = "$badge • ${w.periodNameOdia}"
        binding.tvWriterAcademicArticleTitle.text = w.academicArticleTitle.ifBlank { "${w.nameOdia}ଙ୍କ କୃତି ଓ କୃତିତ୍ୱ" }
        binding.tvWriterHeaderSubtitle.text = if (showEnglishSubtitles && w.nameEnglish.isNotBlank()) {
            "${w.nameEnglish} • ${w.lifespanOdia} • ${w.primaryGenres}"
        } else {
            "${w.lifespanOdia} • ${w.primaryGenres}"
        }
        renderLearningModeContent(w)
    }

    private fun renderLearningModeContent(w: WriterEntity) {
        binding.tvLearningModeTitle.text = "ଅଧ୍ୟୟନ ମୋଡ୍: ${activeMode.labelOdia}"
        val content = when (activeMode) {
            WriterLearningMode.SHORT_INTRO -> w.modeShortIntro
            WriterLearningMode.SIMPLE_DISCUSSION -> w.modeSimpleDiscussion
            WriterLearningMode.DETAILED_DISCUSSION -> w.modeDetailedDiscussion
            WriterLearningMode.RESEARCH_DISCUSSION -> w.modeResearchDiscussion
            WriterLearningMode.EXAM_ANSWER -> w.modeExamUsefulAnswer
            WriterLearningMode.WORD_BY_WORD -> w.modeWordByWordNote
            WriterLearningMode.KEY_FACTS -> w.modeKeyFacts
            WriterLearningMode.QUICK_REVISION -> w.modeQuickRevision
        }
        binding.tvLearningModeBody.text = content.ifBlank { w.modeShortIntro }
    }

    private fun renderActiveTab() {
        val w = writer ?: return
        val container = binding.writerTabContentContainer
        container.removeAllViews()

        when (activeTabIndex) {
            0 -> { // ପରିଚୟ (Overview + Complete Structured Sections)
                val sections = AcademicUtils.parseArticleSections(w.articleSectionsJson)
                if (sections.isNotEmpty()) {
                    sections.forEach { sec ->
                        val bodyBuilder = StringBuilder(sec.body)
                        if (sec.quotation.isNotBlank()) {
                            bodyBuilder.append("\n\n“${sec.quotation}”")
                        }
                        if (sec.subPoints.isNotEmpty()) {
                            bodyBuilder.append("\n\n")
                            sec.subPoints.forEach { pt -> bodyBuilder.append("• $pt\n") }
                        }
                        AcademicSectionInflater.addSectionBlock(
                            container,
                            "${AcademicUtils.toOdiaDigits(sec.number)}. ${sec.heading}",
                            bodyBuilder.toString().trim()
                        )
                    }
                } else {
                    AcademicSectionInflater.addSectionBlock(container, "ପରିଚୟ", w.modeDetailedDiscussion)
                }
                AcademicSectionInflater.addSectionBlock(container, "ଉପସଂହାର", w.conclusionText)
            }

            1 -> { // ଜୀବନୀ (Biography Table)
                val parsedRows = AcademicUtils.parseBiographyTable(w.biographyTableJson)
                val rows = parsedRows.ifEmpty {
                    listOf(
                        BiographyRow("ପୂର୍ଣ୍ଣ ନାମ", w.nameOdia),
                        BiographyRow("ଇଂରାଜୀ ନାମ", w.nameEnglish),
                        BiographyRow("ସାହିତ୍ୟିକ ଉପାଧି", w.literaryTitle),
                        BiographyRow("ଉପାଧି ପ୍ରଦାନକାରୀ", w.titleAwardedBy),
                        BiographyRow("ଛଦ୍ମନାମ / ଅପର ନାମ", "${w.penName} / ${w.aliases}"),
                        BiographyRow("ଜନ୍ମ ତାରିଖ", w.birthDateOdia),
                        BiographyRow("ମୃତ୍ୟୁ ତାରିଖ", w.deathDateOdia),
                        BiographyRow("ଜନ୍ମସ୍ଥାନ", w.birthPlaceOdia),
                        BiographyRow("ପିତା", w.fatherName),
                        BiographyRow("ମାତା", w.motherName),
                        BiographyRow("ଶିକ୍ଷା", w.educationSummary),
                        BiographyRow("ବୃତ୍ତି", w.professionSummary),
                        BiographyRow("ସାହିତ୍ୟ ଯୁଗ", w.periodNameOdia),
                        BiographyRow("ପ୍ରଥମ ରଚନା", w.firstWork),
                        BiographyRow("ଶେଷ ରଚନା", w.lastWork),
                        BiographyRow("ପୁରସ୍କାର ଓ ସମ୍ମାନ", w.awardsSummary)
                    )
                }
                AcademicSectionInflater.addBiographyTable(container, rows)
                AcademicSectionInflater.addSectionBlock(container, "ସାହିତ୍ୟିକ ପ୍ରଭାବ ଓ ପ୍ରେରଣା", w.influencesText)
            }

            2 -> { // କୃତି (Literary Works + Bibliography)
                if (linkedWorks.isNotEmpty()) {
                    AcademicSectionInflater.addSectionBlock(
                        container,
                        "ବିସ୍ତୃତ ବିଶ୍ଳେଷଣ ଉପଲବ୍ଧ ଥିବା କୃତି (${AcademicUtils.toOdiaDigits(linkedWorks.size)})",
                        "ନିମ୍ନଲିଖିତ ପ୍ରତ୍ୟେକ କୃତିର ସ୍ୱତନ୍ତ୍ର ପୃଷ୍ଠା ଖୋଲି ସମ୍ପୂର୍ଣ୍ଣ ବିଶ୍ଳେଷଣ ଓ ମୂଳପାଠ ପଢ଼ନ୍ତୁ:"
                    )
                    linkedWorks.forEach { work ->
                        AcademicSectionInflater.addSimpleClickableCard(
                            container = container,
                            badge = "${work.genreOdia} • ${work.publicationYear}",
                            title = work.titleOdia,
                            subtitle = if (work.hasOriginalText) "ମୂଳପାଠ ଓ ପଦ-ଅନ୍ୱୟ ଉପଲବ୍ଧ" else "ବିସ୍ତୃତ ସମୀକ୍ଷା ଓ ବିଶ୍ଳେଷଣ",
                            body = work.introduction
                        ) {
                            findNavController().navigate(
                                R.id.workDetailFragment,
                                bundleOf("workId" to work.id)
                            )
                        }
                    }
                }
                val bib = AcademicUtils.parseBibliography(w.bibliographyJson)
                if (bib.isNotEmpty()) {
                    AcademicSectionInflater.addSectionBlock(
                        container,
                        "ସମ୍ପୂର୍ଣ୍ଣ କୃତି ତାଲିକା (Bibliography)",
                        "ବିଭାଗ ଅନୁସାରେ ପ୍ରକାଶିତ ଓ ପ୍ରାମାଣିକ ଗ୍ରନ୍ଥସୂଚୀ:"
                    )
                    bib.forEach { item ->
                        AcademicSectionInflater.addSimpleClickableCard(
                            container = container,
                            badge = "${item.category} • ${item.year}",
                            title = item.title,
                            subtitle = item.publisher.ifBlank { item.theme },
                            body = "${item.theme}\nଗୁରୁତ୍ୱ: ${item.importance}"
                        ) {
                            val targetWorkId = item.linkedWorkId.ifBlank {
                                linkedWorks.firstOrNull {
                                    it.titleOdia.equals(item.title, ignoreCase = true)
                                }?.id.orEmpty()
                            }
                            if (targetWorkId.isNotBlank()) {
                                findNavController().navigate(
                                    R.id.workDetailFragment,
                                    bundleOf("workId" to targetWorkId)
                                )
                            } else {
                                findNavController().navigate(
                                    R.id.writerWorksFragment,
                                    bundleOf("writerId" to w.id)
                                )
                            }
                        }
                    }
                }
                AcademicSectionInflater.addSimpleClickableCard(
                    container = container,
                    badge = "ସମସ୍ତ କୃତି ପୃଷ୍ଠା",
                    title = "${w.nameOdia}ଙ୍କ ସମସ୍ତ କୃତି ଦେଖନ୍ତୁ",
                    subtitle = "Writer's Dedicated Works Directory",
                    body = w.majorWorksSummary
                ) {
                    findNavController().navigate(
                        R.id.writerWorksFragment,
                        bundleOf("writerId" to w.id)
                    )
                }
            }

            3 -> { // କୃତିତ୍ୱ (Literary Achievements, Style, Philosophy, Criticism)
                val chars = AcademicUtils.parseCharacteristics(w.characteristicsJson)
                chars.forEachIndexed { idx, c ->
                    val text = if (c.exampleQuote.isNotBlank()) {
                        "${c.explanation}\n\nଉଦାହରଣ: “${c.exampleQuote}”"
                    } else c.explanation
                    AcademicSectionInflater.addSectionBlock(
                        container,
                        "ବୈଶିଷ୍ଟ୍ୟ ${AcademicUtils.toOdiaDigits(idx + 1)}: ${c.title}",
                        text
                    )
                }
                AcademicSectionInflater.addSectionBlock(container, "ଭାଷା, ଛନ୍ଦ, ଅଳଙ୍କାର ଓ ଶୈଳୀ", w.languageAndStyleText)
                AcademicSectionInflater.addSectionBlock(container, "ସାହିତ୍ୟ ଦର୍ଶନ ଓ ଜୀବନବୋଧ", w.philosophyDetailedText)
                AcademicSectionInflater.addSectionBlock(container, "ଓଡ଼ିଆ ସାହିତ୍ୟକୁ ମୌଳିକ ଅବଦାନ", w.contributionDetailedText)
                AcademicSectionInflater.addSectionBlock(container, "ସମସାମୟିକ ସାହିତ୍ୟିକଙ୍କ ସହ ତୁଳନା", w.comparisonWithContemporaries)
                AcademicSectionInflater.addSectionBlock(container, "ପୁରସ୍କାର ଓ ସ୍ୱୀକୃତି", w.awardsDetailedText)
                AcademicSectionInflater.addSectionBlock(container, "ସମାଲୋଚକମାନଙ୍କ ମତାମତ", w.criticOpinionsText)
                AcademicSectionInflater.addSectionBlock(container, "ସୀମାବଦ୍ଧତା ଓ ସମାଲୋଚନା", w.limitationsText)
            }

            4 -> { // ପ୍ରଶ୍ନୋତ୍ତର (Exam Questions linked to this writer)
                AcademicSectionInflater.addSectionBlock(
                    container,
                    "ପରୀକ୍ଷା ଉପଯୋଗୀ ସାରାଂଶ (+୨, +୩, MA, UGC NET)",
                    w.modeExamUsefulAnswer
                )
                if (linkedQuestions.isNotEmpty()) {
                    linkedQuestions.forEachIndexed { idx, q ->
                        val ansPreview = if (q.questionFormat == "DESCRIPTIVE") {
                            q.descriptiveAnswer
                        } else {
                            val opts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                            val correct = opts.getOrElse(q.correctOptionIndex) { "" }
                            "ସଠିକ୍ ଉତ୍ତର: $correct"
                        }
                        AcademicSectionInflater.addSimpleClickableCard(
                            container = container,
                            badge = "${q.examName} • ${AcademicUtils.toOdiaDigits(q.marksWeight)} ନମ୍ବର",
                            title = "ପ୍ରଶ୍ନ ${AcademicUtils.toOdiaDigits(idx + 1)}: ${q.questionText}",
                            subtitle = q.subjectTagOdia,
                            body = "$ansPreview\n\nସମ୍ପୂର୍ଣ୍ଣ ପ୍ରଶ୍ନ, ବିକଳ୍ପ ଓ ବ୍ୟାଖ୍ୟା ଦେଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ →"
                        ) {
                            findNavController().navigate(
                                R.id.academicDetailFragment,
                                bundleOf(
                                    "detailType" to AcademicDetailFragment.TYPE_QUESTION,
                                    "itemId" to q.id
                                )
                            )
                        }
                    }
                }
                AcademicSectionInflater.addSimpleClickableCard(
                    container = container,
                    badge = "ପରୀକ୍ଷା ଭଣ୍ଡାର",
                    title = "ସମସ୍ତ PYQ ଓ UGC NET ପ୍ରଶ୍ନୋତ୍ତର ଖୋଲନ୍ତୁ",
                    subtitle = "PYQ & Practice Bank",
                    body = "ଏହି ସାହିତ୍ୟିକ ଓ ଯୁଗ ଉପରେ ଅଧିକ ଅଭ୍ୟାସ ପ୍ରଶ୍ନ ଦେଖନ୍ତୁ।"
                ) {
                    findNavController().navigate(R.id.pyqBankFragment)
                }
            }

            5 -> { // ସନ୍ଦର୍ଭ (References & Verification Metadata)
                AcademicSectionInflater.addSectionBlock(container, "ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ ଓ ଗ୍ରନ୍ଥସୂଚୀ", w.referencesText)
                AcademicSectionInflater.addSectionBlock(
                    container,
                    "ତଥ୍ୟ ଯାଞ୍ଚ ବିବରଣୀ (Verification Metadata)",
                    "ଯାଞ୍ଚ ସ୍ଥିତି: ${w.verificationStatus}\nଶେଷ ଯାଞ୍ଚ ତାରିଖ: ${w.verificationDate}\n\nଦ୍ରଷ୍ଟବ୍ୟ: ଅପ୍ରାମାଣିକ ବା ଅଜଣା ଜୀବନୀ ତଥ୍ୟ ପାଇଁ ଏହି ଆପ୍ କଦାପି କାଳ୍ପନିକ ତଥ୍ୟ ବ୍ୟବହାର କରେ ନାହିଁ।"
                )
            }
        }
    }

    private fun renderMissingWriter(writerId: String) {
        if (_binding == null) return
        binding.toolbar.title = "ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ"
        binding.tvWriterHeaderTitleBadge.text = "ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
        binding.tvWriterAcademicArticleTitle.text = "ସାହିତ୍ୟିକ ପ୍ରୋଫାଇଲ୍ ମିଳିଲା ନାହିଁ"
        binding.tvWriterHeaderSubtitle.text = writerId.ifBlank { "ଅଜ୍ଞାତ ପ୍ରୋଫାଇଲ୍" }
        binding.tvLearningModeTitle.text = "ବିବରଣୀ ଉପଲବ୍ଧ ନାହିଁ"
        binding.tvLearningModeBody.text = "ଏହି ସାହିତ୍ୟିକଙ୍କ ତଥ୍ୟ ତଥ୍ୟାଧାରରେ ଉପଲବ୍ଧ ନାହିଁ। ଦୟାକରି ସାହିତ୍ୟିକ ତାଲିକାରୁ ଚୟନ କରନ୍ତୁ।"
        binding.writerTabContentContainer.removeAllViews()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
