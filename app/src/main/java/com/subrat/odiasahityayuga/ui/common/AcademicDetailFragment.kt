package com.subrat.odiasahityayuga.ui.common

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentDetailScrollBinding
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class AcademicDetailFragment : Fragment() {

    private var _binding: FragmentDetailScrollBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var detailType: String = TYPE_DICTIONARY
    private var itemId: String = ""
    private var numericId: Long = 0L

    private var shareTitle: String = ""
    private var shareBody: String = ""

    private var selectedOptionForQuestion: Int? = null
    private var answerRevealedForQuestion: Boolean = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailScrollBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        detailType = arguments?.getString("detailType").orEmpty().ifBlank { TYPE_DICTIONARY }
        itemId = arguments?.getString("itemId").orEmpty()
        numericId = arguments?.getLong("numericId", 0L) ?: 0L

        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        setupToolbarShareAndPrint()
        loadDetailContent()
    }

    private fun setupToolbarShareAndPrint() {
        binding.toolbar.menu.clear()
        binding.toolbar.menu.add(0, MENU_SHARE, 0, "ସେୟାର")
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        binding.toolbar.menu.add(0, MENU_PRINT, 1, "ପ୍ରିଣ୍ଟ / PDF")
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (shareTitle.isBlank()) return@setOnMenuItemClickListener false
            when (item.itemId) {
                MENU_SHARE -> {
                    AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
                    true
                }
                MENU_PRINT -> {
                    AcademicUtils.printAcademicContent(
                        requireContext(),
                        shareTitle,
                        shareTitle,
                        shareBody
                    )
                    true
                }
                else -> false
            }
        }
    }

    private fun loadDetailContent() {
        viewLifecycleOwner.lifecycleScope.launch {
            when (detailType) {
                TYPE_DICTIONARY -> {
                    val word = vm.repository.getDictionaryWordById(itemId)
                    if (word != null) renderDictionaryWord(word) else renderNotFound("ଶବ୍ଦ ବିବରଣୀ")
                }
                TYPE_GRAMMAR -> {
                    val ch = vm.repository.getGrammarChapterById(itemId)
                    if (ch != null) renderGrammarChapter(ch) else renderNotFound("ବ୍ୟାକରଣ ଅଧ୍ୟାୟ")
                }
                TYPE_THEORY -> {
                    val th = vm.repository.getTheoryById(itemId)
                    if (th != null) renderTheory(th) else renderNotFound("ସାହିତ୍ୟତତ୍ତ୍ୱ")
                }
                TYPE_AWARD -> {
                    val award = vm.repository.getAwardById(itemId)
                    if (award != null) {
                        val recs = vm.repository.getAwardRecipientsSync(award.id)
                        renderAward(award, recs)
                    } else renderNotFound("ସାହିତ୍ୟ ପୁରସ୍କାର")
                }
                TYPE_AWARD_RECIPIENT -> {
                    val rec = vm.repository.getAwardRecipientById(itemId)
                    if (rec != null) {
                        val award = vm.repository.getAwardById(rec.awardId)
                        renderAwardRecipient(rec, award)
                    } else renderNotFound("ପୁରସ୍କାର ବିଜେତା")
                }
                TYPE_SYLLABUS -> {
                    val syl = vm.repository.getSyllabusById(itemId)
                    if (syl != null) renderSyllabus(syl) else renderNotFound("ପାଠ୍ୟକ୍ରମ ଏକକ")
                }
                TYPE_QUESTION -> {
                    val q = vm.repository.getQuestionById(itemId)
                    if (q != null) renderQuestion(q) else renderNotFound("ପ୍ରଶ୍ନୋତ୍ତର")
                }
                TYPE_REFERENCE -> {
                    val ref = vm.repository.getReferenceById(itemId)
                    if (ref != null) renderReference(ref) else renderNotFound("ସନ୍ଦର୍ଭ ଗ୍ରନ୍ଥ")
                }
                TYPE_EXAM_RESULT -> {
                    val res = vm.repository.getExamResultById(numericId)
                    if (res != null) renderExamResult(res) else renderNotFound("ପରୀକ୍ଷା ଫଳାଫଳ")
                }
                else -> renderNotFound("ବିବରଣୀ")
            }
        }
    }

    private fun renderDictionaryWord(w: DictionaryWordEntity) {
        if (_binding == null) return
        binding.toolbar.title = w.wordOdia
        binding.tvDetailBadge.text = "${w.partOfSpeech} • ଓଡ଼ିଆ ଅଭିଧାନ"
        binding.tvDetailTitle.text = w.wordOdia
        binding.tvDetailSubtitle.text = "ଉଚ୍ଚାରଣ: ${w.transliteration}"

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "କୋଷରେ ଖୋଜନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_search)
        binding.btnPrimaryAction.setOnClickListener {
            findNavController().navigate(R.id.globalSearchFragment, bundleOf("initialQuery" to w.wordOdia))
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ନୋଟ୍ ଲେଖନ୍ତୁ"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_note)
        binding.btnSecondaryAction.setOnClickListener {
            openAddNote("DICTIONARY", w.id, w.wordOdia, "${w.wordOdia} — ${w.simpleMeaning}")
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ଶବ୍ଦ ପରିଚୟ",
            listOf(
                "ମୂଳ ଶବ୍ଦ" to w.wordOdia,
                "ଉଚ୍ଚାରଣ (Transliteration)" to w.transliteration,
                "ପଦ ବିଭାଗ" to w.partOfSpeech,
                "ବନାନ ଭେଦ" to w.spellingVariants.ifBlank { "—" },
                "ପ୍ରତିଶବ୍ଦ" to w.synonyms.ifBlank { "—" },
                "ବିପରୀତ ଶବ୍ଦ" to w.antonyms.ifBlank { "—" }
            )
        )
        AcademicSectionInflater.addSectionBlock(c, "୧. ସରଳ ଅର୍ଥ", w.simpleMeaning)
        AcademicSectionInflater.addSectionBlock(c, "୨. ପ୍ରସଙ୍ଗଗତ ଅର୍ଥ (Contextual Meaning)", w.contextualMeaning)
        AcademicSectionInflater.addSectionBlock(c, "୩. ସାହିତ୍ୟିକ ପ୍ରୟୋଗ ଓ ଉଦାହରଣ", w.literaryUsage)

        shareTitle = "${w.wordOdia} (${w.transliteration})"
        shareBody = "ପଦ: ${w.partOfSpeech}\nସରଳ ଅର୍ଥ: ${w.simpleMeaning}\nପ୍ରସଙ୍ଗଗତ ଅର୍ଥ: ${w.contextualMeaning}\nସାହିତ୍ୟିକ ପ୍ରୟୋଗ: ${w.literaryUsage}\nପ୍ରତିଶବ୍ଦ: ${w.synonyms}"
    }

    private fun renderGrammarChapter(ch: GrammarChapterEntity) {
        if (_binding == null) return
        binding.toolbar.title = ch.titleOdia
        binding.tvDetailBadge.text = "ଅଧ୍ୟାୟ ${AcademicUtils.toOdiaDigits(ch.chapterOrder)} • ${ch.categoryOdia}"
        binding.tvDetailTitle.text = ch.titleOdia
        binding.tvDetailSubtitle.text = ch.titleEnglish

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ନୋଟ୍ ଲେଖନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_note)
        binding.btnPrimaryAction.setOnClickListener {
            openAddNote("GRAMMAR", ch.id, ch.titleOdia, ch.titleOdia)
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସେୟାର"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_share)
        binding.btnSecondaryAction.setOnClickListener {
            AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addSectionBlock(c, "୧. ସଂଜ୍ଞା (Definition)", ch.definitionOdia)
        AcademicSectionInflater.addSectionBlock(c, "୨. ବିସ୍ତୃତ ନିୟମାବଳୀ (Rules)", ch.rulesOdia)
        AcademicSectionInflater.addSectionBlock(c, "୩. ସାହିତ୍ୟିକ ଉଦାହରଣ (Examples)", ch.examplesOdia)

        val exercises = AcademicUtils.parseGrammarExercises(ch.exercisesJson)
        if (exercises.isNotEmpty()) {
            AcademicSectionInflater.addSectionBlock(
                c,
                "୪. ପରୀକ୍ଷା ଅଭ୍ୟାସ ପ୍ରଶ୍ନୋତ୍ତର (${AcademicUtils.toOdiaDigits(exercises.size)})",
                "ପ୍ରତ୍ୟେକ ପ୍ରଶ୍ନର ଉତ୍ତର ଓ ବ୍ୟାଖ୍ୟା ଯାଞ୍ଚ କରିବା ପାଇଁ ବଟନ୍‌ରେ ଟ୍ୟାପ୍ କରନ୍ତୁ:"
            )
            exercises.forEachIndexed { idx, ex ->
                AcademicSectionInflater.addInteractiveExerciseCard(
                    container = c,
                    number = idx + 1,
                    question = ex.question,
                    answer = ex.answer,
                    explanation = ex.explanation
                )
            }
        }

        shareTitle = "${ch.titleOdia} (${ch.titleEnglish})"
        shareBody = "ସଂଜ୍ଞା:\n${ch.definitionOdia}\n\nନିୟମାବଳୀ:\n${ch.rulesOdia}\n\nଉଦାହରଣ:\n${ch.examplesOdia}"
    }

    private fun renderTheory(th: LiteraryTheoryEntity) {
        if (_binding == null) return
        binding.toolbar.title = th.titleOdia
        binding.tvDetailBadge.text = "${th.moduleLabelOdia} • ${th.eraOrPeriod}"
        binding.tvDetailTitle.text = th.titleOdia
        binding.tvDetailSubtitle.text = "${th.titleEnglish} • ପ୍ରବକ୍ତା: ${th.theoristName}"

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ନୋଟ୍ ଲେଖନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_note)
        binding.btnPrimaryAction.setOnClickListener {
            openAddNote("THEORY", th.id, th.titleOdia, th.titleOdia)
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସମ୍ପର୍କିତ ଖୋଜନ୍ତୁ"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_search)
        binding.btnSecondaryAction.setOnClickListener {
            findNavController().navigate(R.id.globalSearchFragment, bundleOf("initialQuery" to th.theoristName))
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ତତ୍ତ୍ୱ ସାରାଂଶ",
            listOf(
                "ବିଭାଗ" to th.moduleLabelOdia,
                "ପ୍ରବକ୍ତା / ଆଚାର୍ଯ୍ୟ" to th.theoristName,
                "କାଳଖଣ୍ଡ / ପରମ୍ପରା" to th.eraOrPeriod,
                "ଇଂରାଜୀ ଶୀର୍ଷକ" to th.titleEnglish
            )
        )
        AcademicSectionInflater.addSectionBlock(c, "୧. ମୂଳ ସାରାଂଶ", th.summaryOdia)
        AcademicSectionInflater.addSectionBlock(c, "୨. ବିସ୍ତୃତ ଶାସ୍ତ୍ରୀୟ ଓ ତାତ୍ତ୍ୱିକ ଆଲୋଚନା", th.detailedExplanation)
        AcademicSectionInflater.addSectionBlock(c, "୩. ଓଡ଼ିଆ ସାହିତ୍ୟରେ ପ୍ରୟୋଗ ଓ ଉଦାହରଣ", th.odiaExamples)
        AcademicSectionInflater.addSectionBlock(c, "୪. ସମାଲୋଚନାତ୍ମକ ପ୍ରାସଙ୍ଗିକତା", th.criticalRelevance)
        AcademicSectionInflater.addSectionBlock(c, "୫. ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ", th.referencesText)

        shareTitle = th.titleOdia
        shareBody = "${th.titleEnglish} (${th.theoristName})\n\n${th.summaryOdia}\n\n${th.detailedExplanation}\n\nଓଡ଼ିଆ ଉଦାହରଣ:\n${th.odiaExamples}"
    }

    private fun renderAward(a: LiteraryAwardEntity, recipients: List<AwardRecipientEntity>) {
        if (_binding == null) return
        binding.toolbar.title = a.nameOdia
        binding.tvDetailBadge.text = "ସାହିତ୍ୟ ପୁରସ୍କାର • ପ୍ରତିଷ୍ଠା: ${a.establishedYear}"
        binding.tvDetailTitle.text = a.nameOdia
        binding.tvDetailSubtitle.text = "${a.nameEnglish} • ${a.awardingInstitution}"

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ନୂତନ ବିଜେତା ଯୋଡ଼ନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_add)
        binding.btnPrimaryAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf("entryType" to AddEntryFragment.TYPE_AWARD_RECIPIENT)
            )
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସେୟାର"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_share)
        binding.btnSecondaryAction.setOnClickListener {
            AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ପୁରସ୍କାର ପରିଚୟ",
            listOf(
                "ପୁରସ୍କାର ନାମ" to a.nameOdia,
                "ଇଂରାଜୀ ନାମ" to a.nameEnglish,
                "ପ୍ରଦାନକାରୀ ଅନୁଷ୍ଠାନ" to a.awardingInstitution,
                "ପ୍ରତିଷ୍ଠା ବର୍ଷ" to a.establishedYear,
                "ପ୍ରଥମ ଓଡ଼ିଆ ବିଜେତା" to a.firstOdiaRecipient,
                "ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ" to a.officialReference
            )
        )
        AcademicSectionInflater.addSectionBlock(c, "ଇତିହାସ ଓ ଉଦ୍ଦେଶ୍ୟ", a.historyAndObjective)

        if (recipients.isNotEmpty()) {
            AcademicSectionInflater.addSectionBlock(
                c,
                "ଓଡ଼ିଆ ବିଜେତା ତାଲିକା (${AcademicUtils.toOdiaDigits(recipients.size)})",
                "ସାହିତ୍ୟିକଙ୍କ ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରବନ୍ଧ ବା ବିଜେତା ବିବରଣୀ ପଢ଼ିବା ପାଇଁ ଟ୍ୟାପ୍ କରନ୍ତୁ:"
            )
            recipients.sortedByDescending { it.awardYear }.forEach { r ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = AcademicUtils.toOdiaDigits(r.awardYear),
                    title = r.recipientNameOdia,
                    subtitle = "${r.recipientNameEnglish} • କୃତି: ${r.awardedWorkOdia}",
                    body = if (!r.linkedWriterId.isNullOrBlank()) "ସାହିତ୍ୟିକଙ୍କ ପ୍ରୋଫାଇଲ୍ ଖୋଲିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ →" else "ବିଜେତା ବିବରଣୀ ଦେଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ →"
                ) {
                    val wid = r.linkedWriterId
                    if (!wid.isNullOrBlank()) {
                        findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to wid))
                    } else {
                        findNavController().navigate(
                            R.id.academicDetailFragment,
                            bundleOf("detailType" to TYPE_AWARD_RECIPIENT, "itemId" to r.id)
                        )
                    }
                }
            }
        }

        shareTitle = a.nameOdia
        shareBody = "ପ୍ରଦାନକାରୀ: ${a.awardingInstitution}\nପ୍ରତିଷ୍ଠା: ${a.establishedYear}\nପ୍ରଥମ ଓଡ଼ିଆ ବିଜେତା: ${a.firstOdiaRecipient}\n\n${a.historyAndObjective}"
    }

    private fun renderAwardRecipient(r: AwardRecipientEntity, award: LiteraryAwardEntity?) {
        if (_binding == null) return
        binding.toolbar.title = r.recipientNameOdia
        binding.tvDetailBadge.text = "${award?.nameOdia ?: "ସାହିତ୍ୟ ପୁରସ୍କାର"} • ${AcademicUtils.toOdiaDigits(r.awardYear)}"
        binding.tvDetailTitle.text = r.recipientNameOdia
        binding.tvDetailSubtitle.text = r.recipientNameEnglish

        val wid = r.linkedWriterId
        binding.btnPrimaryAction.visibility = View.VISIBLE
        if (!wid.isNullOrBlank()) {
            binding.btnPrimaryAction.text = "ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ"
            binding.btnPrimaryAction.setIconResource(R.drawable.ic_book)
            binding.btnPrimaryAction.setOnClickListener {
                findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to wid))
            }
        } else {
            binding.btnPrimaryAction.text = "କୋଷରେ ଖୋଜନ୍ତୁ"
            binding.btnPrimaryAction.setIconResource(R.drawable.ic_search)
            binding.btnPrimaryAction.setOnClickListener {
                findNavController().navigate(R.id.globalSearchFragment, bundleOf("initialQuery" to r.recipientNameOdia))
            }
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସେୟାର"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_share)
        binding.btnSecondaryAction.setOnClickListener {
            AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ପୁରସ୍କାର ବିଜେତା ବିବରଣୀ",
            listOf(
                "ବିଜେତା (ଓଡ଼ିଆ)" to r.recipientNameOdia,
                "Recipient (English)" to r.recipientNameEnglish,
                "ପୁରସ୍କାର" to (award?.nameOdia ?: r.awardId),
                "ବର୍ଷ" to AcademicUtils.toOdiaDigits(r.awardYear),
                "ପୁରସ୍କୃତ କୃତି" to r.awardedWorkOdia,
                "ପ୍ରଦାନକାରୀ ଅନୁଷ୍ଠାନ" to (award?.awardingInstitution ?: "")
            )
        )
        if (award != null) {
            AcademicSectionInflater.addSimpleClickableCard(
                container = c,
                badge = "ପୁରସ୍କାର ପରିଚୟ",
                title = award.nameOdia,
                subtitle = award.awardingInstitution,
                body = award.historyAndObjective
            ) {
                findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to TYPE_AWARD, "itemId" to award.id)
                )
            }
        }

        shareTitle = "${r.recipientNameOdia} (${award?.nameOdia ?: ""})"
        shareBody = "ବର୍ଷ: ${AcademicUtils.toOdiaDigits(r.awardYear)}\nପୁରସ୍କୃତ କୃତି: ${r.awardedWorkOdia}"
    }

    private suspend fun renderSyllabus(s: SyllabusEntity) {
        if (_binding == null) return
        binding.toolbar.title = s.unitTitle
        binding.tvDetailBadge.text = "${s.levelLabelOdia} • ${s.syllabusVersion}"
        binding.tvDetailTitle.text = s.unitTitle
        binding.tvDetailSubtitle.text = "${s.universityName} • ${s.courseName} • ${s.semesterOrPaper}"

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ନୋଟ୍ ଲେଖନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_note)
        binding.btnPrimaryAction.setOnClickListener {
            openAddNote("SYLLABUS", s.id, s.unitTitle, s.unitTitle)
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସେୟାର"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_share)
        binding.btnSecondaryAction.setOnClickListener {
            AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
        }

        val periodIds = s.linkedPeriodIds.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val writerIds = s.linkedWriterIds.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val periods = periodIds.mapNotNull { vm.repository.getPeriodById(it) }
        val writers = writerIds.mapNotNull { vm.repository.getWriterById(it) }

        if (_binding == null) return
        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ପାଠ୍ୟକ୍ରମ ସାରଣୀ",
            listOf(
                "ସ୍ତର" to s.levelLabelOdia,
                "ବିଶ୍ୱବିଦ୍ୟାଳୟ / ବୋର୍ଡ" to s.universityName,
                "ପାଠ୍ୟକ୍ରମ (Course)" to s.courseName,
                "ପେପର୍ / ସେମିଷ୍ଟାର୍" to s.semesterOrPaper,
                "ସଂସ୍କରଣ" to s.syllabusVersion
            )
        )
        AcademicSectionInflater.addSectionBlock(c, "ସମ୍ପୂର୍ଣ୍ଣ ପାଠ୍ୟ ବିଷୟବସ୍ତୁ", s.chaptersSummary)

        if (periods.isNotEmpty()) {
            AcademicSectionInflater.addSectionBlock(
                c,
                "ସଂପୃକ୍ତ ସାହିତ୍ୟ ଯୁଗ (${AcademicUtils.toOdiaDigits(periods.size)})",
                "ବିସ୍ତୃତ ଇତିହାସ ପଢ଼ିବା ପାଇଁ ଯୁଗ ଉପରେ ଟ୍ୟାପ୍ କରନ୍ତୁ:"
            )
            periods.forEach { p ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = p.timeRangeOdia,
                    title = p.nameOdia,
                    subtitle = p.nameEnglish,
                    body = p.summaryOdia
                ) {
                    findNavController().navigate(R.id.periodDetailFragment, bundleOf("periodId" to p.id))
                }
            }
        }

        if (writers.isNotEmpty()) {
            AcademicSectionInflater.addSectionBlock(
                c,
                "ସଂପୃକ୍ତ ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ (${AcademicUtils.toOdiaDigits(writers.size)})",
                "ପ୍ରତ୍ୟେକ ସାହିତ୍ୟିକଙ୍କ ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରବନ୍ଧ ପଢ଼ିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ:"
            )
            writers.forEach { w ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = w.periodNameOdia,
                    title = w.nameOdia,
                    subtitle = "${w.nameEnglish} • ${w.lifespanOdia}",
                    body = w.majorWorksSummary
                ) {
                    findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to w.id))
                }
            }
        }

        shareTitle = s.unitTitle
        shareBody = "${s.levelLabelOdia} (${s.universityName} - ${s.semesterOrPaper})\n\n${s.chaptersSummary}"
    }

    private suspend fun renderQuestion(q: QuestionEntity) {
        if (_binding == null) return
        binding.toolbar.title = "ପ୍ରଶ୍ନୋତ୍ତର ବିବରଣୀ"
        val pyqBadge = if (q.isOfficialPyq) "PYQ" else "ଅଭ୍ୟାସ"
        binding.tvDetailBadge.text = "${q.examName} (${AcademicUtils.toOdiaDigits(q.examYear)}) • ${AcademicUtils.toOdiaDigits(q.marksWeight)} ନମ୍ବର • $pyqBadge"
        binding.tvDetailTitle.text = q.subjectTagOdia
        binding.tvDetailSubtitle.text = "ପ୍ରକାର: ${q.questionFormat} • ସନ୍ଦର୍ଭ: ${q.sourceCitation}"

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = if (answerRevealedForQuestion) "ଉତ୍ତର ଲୁଚାନ୍ତୁ" else "ଉତ୍ତର ଦେଖାନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_book)
        binding.btnPrimaryAction.setOnClickListener {
            answerRevealedForQuestion = !answerRevealedForQuestion
            viewLifecycleOwner.lifecycleScope.launch { renderQuestion(q) }
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ନୋଟ୍ ଲେଖନ୍ତୁ"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_note)
        binding.btnSecondaryAction.setOnClickListener {
            openAddNote("QUESTION", q.id, q.subjectTagOdia, q.questionText)
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addSectionBlock(c, "ପ୍ରଶ୍ନ", q.questionText)

        if (q.questionFormat == "DESCRIPTIVE") {
            if (answerRevealedForQuestion || q.descriptiveAnswer.isNotBlank()) {
                AcademicSectionInflater.addSectionBlock(
                    c,
                    "ଆଦର୍ଶ ଉତ୍ତର (${AcademicUtils.toOdiaDigits(q.marksWeight)} ନମ୍ବର)",
                    q.descriptiveAnswer
                )
            }
            AcademicSectionInflater.addSectionBlock(c, "ପରୀକ୍ଷା ଟିପ୍ପଣୀ ଓ ବିଶ୍ଳେଷଣ", q.explanation)
        } else {
            val opts = listOf(
                "କ" to q.optionA,
                "ଖ" to q.optionB,
                "ଗ" to q.optionC,
                "ଘ" to q.optionD
            )
            val revealed = answerRevealedForQuestion || selectedOptionForQuestion != null
            opts.forEachIndexed { idx, (label, text) ->
                if (text.isNotBlank()) {
                    val isRight = if (revealed) idx == q.correctOptionIndex else null
                    val isWrongSel = revealed && selectedOptionForQuestion == idx && idx != q.correctOptionIndex
                    AcademicSectionInflater.addSelectableOptionCard(
                        container = c,
                        optionLabel = label,
                        optionText = text,
                        isRevealedCorrect = isRight,
                        isSelectedWrong = isWrongSel
                    ) {
                        selectedOptionForQuestion = idx
                        answerRevealedForQuestion = true
                        viewLifecycleOwner.lifecycleScope.launch { renderQuestion(q) }
                    }
                }
            }
            if (revealed) {
                val correctLabel = opts.getOrNull(q.correctOptionIndex)?.let { "(${it.first}) ${it.second}" }.orEmpty()
                AcademicSectionInflater.addSectionBlock(c, "ସଠିକ୍ ଉତ୍ତର", correctLabel)
                AcademicSectionInflater.addSectionBlock(c, "ବିସ୍ତୃତ ବ୍ୟାଖ୍ୟା", q.explanation)
            }
        }
        AcademicSectionInflater.addSectionBlock(c, "ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ", q.sourceCitation)

        // Show direct link to associated Writer / Period / Work if available
        when (q.linkedType.uppercase()) {
            "WRITER" -> vm.repository.getWriterById(q.linkedId)?.let { w ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = "ସଂପୃକ୍ତ ସାହିତ୍ୟିକ",
                    title = "${w.nameOdia}ଙ୍କ ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରବନ୍ଧ ପଢ଼ନ୍ତୁ",
                    subtitle = w.periodNameOdia,
                    body = w.majorWorksSummary
                ) {
                    findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to w.id))
                }
            }
            "PERIOD" -> vm.repository.getPeriodById(q.linkedId)?.let { p ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = "ସଂପୃକ୍ତ ସାହିତ୍ୟ ଯୁଗ",
                    title = p.nameOdia,
                    subtitle = p.timeRangeOdia,
                    body = p.summaryOdia
                ) {
                    findNavController().navigate(R.id.periodDetailFragment, bundleOf("periodId" to p.id))
                }
            }
            "WORK" -> vm.repository.getWorkById(q.linkedId)?.let { wk ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = "ସଂପୃକ୍ତ କୃତି",
                    title = wk.titleOdia,
                    subtitle = "${wk.writerNameOdia} • ${wk.genreOdia}",
                    body = wk.introduction
                ) {
                    findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to wk.id))
                }
            }
            "THEORY" -> vm.repository.getTheoryById(q.linkedId)?.let { th ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = "ସଂପୃକ୍ତ ସାହିତ୍ୟତତ୍ତ୍ୱ",
                    title = th.titleOdia,
                    subtitle = th.moduleLabelOdia,
                    body = th.summaryOdia
                ) {
                    findNavController().navigate(
                        R.id.academicDetailFragment,
                        bundleOf("detailType" to TYPE_THEORY, "itemId" to th.id)
                    )
                }
            }
            "GRAMMAR" -> vm.repository.getGrammarChapterById(q.linkedId)?.let { g ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = "ସଂପୃକ୍ତ ବ୍ୟାକରଣ",
                    title = g.titleOdia,
                    subtitle = g.categoryOdia,
                    body = g.definitionOdia
                ) {
                    findNavController().navigate(
                        R.id.academicDetailFragment,
                        bundleOf("detailType" to TYPE_GRAMMAR, "itemId" to g.id)
                    )
                }
            }
            "AWARD" -> vm.repository.getAwardById(q.linkedId)?.let { a ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = "ସଂପୃକ୍ତ ପୁରସ୍କାର",
                    title = a.nameOdia,
                    subtitle = a.awardingInstitution,
                    body = a.historyAndObjective
                ) {
                    findNavController().navigate(
                        R.id.academicDetailFragment,
                        bundleOf("detailType" to TYPE_AWARD, "itemId" to a.id)
                    )
                }
            }
        }

        shareTitle = "${q.examName} (${AcademicUtils.toOdiaDigits(q.examYear)}) - ${q.subjectTagOdia}"
        shareBody = if (q.questionFormat == "DESCRIPTIVE") {
            "ପ୍ରଶ୍ନ:\n${q.questionText}\n\nଆଦର୍ଶ ଉତ୍ତର:\n${q.descriptiveAnswer}\n\nବ୍ୟାଖ୍ୟା:\n${q.explanation}"
        } else {
            "ପ୍ରଶ୍ନ:\n${q.questionText}\n(କ) ${q.optionA}\n(ଖ) ${q.optionB}\n(ଗ) ${q.optionC}\n(ଘ) ${q.optionD}\n\nବ୍ୟାଖ୍ୟା: ${q.explanation}"
        }
    }

    private fun renderReference(ref: ReferenceSourceEntity) {
        if (_binding == null) return
        binding.toolbar.title = "ସନ୍ଦର୍ଭ ଗ୍ରନ୍ଥ"
        binding.tvDetailBadge.text = "${ref.categoryOdia} • ଯାଞ୍ଚ: ${ref.verificationDate}"
        binding.tvDetailTitle.text = ref.title
        binding.tvDetailSubtitle.text = "ଲେଖକ / ସଂସ୍ଥା: ${ref.author}"

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "କୋଷରେ ଖୋଜନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_search)
        binding.btnPrimaryAction.setOnClickListener {
            findNavController().navigate(R.id.globalSearchFragment, bundleOf("initialQuery" to ref.author))
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସେୟାର"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_share)
        binding.btnSecondaryAction.setOnClickListener {
            AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
        }

        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ପ୍ରାମାଣିକ ଗ୍ରନ୍ଥସୂଚୀ ବିବରଣୀ",
            listOf(
                "ଗ୍ରନ୍ଥ / ପ୍ରବନ୍ଧ ଶୀର୍ଷକ" to ref.title,
                "ଲେଖକ / ସଂସ୍ଥା" to ref.author,
                "ପ୍ରକାଶକ" to ref.publisher,
                "ସଂସ୍କରଣ ଓ ବର୍ଷ" to ref.editionAndYear,
                "ବିଭାଗ" to ref.categoryOdia,
                "ଅଭିଲେଖ / ISBN / ସୂତ୍ର" to ref.urlOrArchive,
                "ଶେଷ ଯାଞ୍ଚ ତାରିଖ" to ref.verificationDate
            )
        )
        AcademicSectionInflater.addSectionBlock(
            c,
            "ଗବେଷଣା ଉଦ୍ଧୃତି (Citation)",
            "${ref.author}। ‘${ref.title}’। ${ref.publisher}, ${ref.editionAndYear}। (${ref.urlOrArchive})"
        )

        shareTitle = ref.title
        shareBody = "ଲେଖକ: ${ref.author}\nପ୍ରକାଶକ: ${ref.publisher} (${ref.editionAndYear})\nଅଭିଲେଖ: ${ref.urlOrArchive}"
    }

    private fun renderExamResult(res: ExaminationResultEntity) {
        if (_binding == null) return
        binding.toolbar.title = "ପରୀକ୍ଷା ଫଳାଫଳ ବିଶ୍ଳେଷଣ"
        val pct = AcademicUtils.toOdiaDigits(res.accuracyPercent.toInt())
        binding.tvDetailBadge.text = "${res.examMode} • $pct% ସଠିକତା"
        binding.tvDetailTitle.text = "${res.examTitle}: ${AcademicUtils.toOdiaDigits(res.score)} / ${AcademicUtils.toOdiaDigits(res.maxScore)}"
        binding.tvDetailSubtitle.text = AcademicUtils.formatTimestamp(res.completedAt)

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ପୁନଃ ପରୀକ୍ଷା ଦିଅନ୍ତୁ"
        binding.btnPrimaryAction.setIconResource(R.drawable.ic_nav_exam)
        binding.btnPrimaryAction.setOnClickListener {
            val dest = if (res.examMode == "UGC_NET_MOCK") R.id.mockTestFragment else R.id.quizFragment
            findNavController().navigate(dest)
        }

        binding.btnSecondaryAction.visibility = View.VISIBLE
        binding.btnSecondaryAction.text = "ସେୟାର"
        binding.btnSecondaryAction.setIconResource(R.drawable.ic_share)
        binding.btnSecondaryAction.setOnClickListener {
            AcademicUtils.shareText(requireContext(), shareTitle, shareBody)
        }

        val mins = res.durationSeconds / 60
        val secs = res.durationSeconds % 60
        val skipped = (res.totalQuestions - res.attemptedCount).coerceAtLeast(0)
        val c = binding.sectionsContainer
        c.removeAllViews()
        AcademicSectionInflater.addKeyValueTable(
            c,
            "ସମ୍ପୂର୍ଣ୍ଣ ପରୀକ୍ଷା ବିବରଣୀ",
            listOf(
                "ପରୀକ୍ଷା" to res.examTitle,
                "ମୋଟ ପ୍ରଶ୍ନ" to AcademicUtils.toOdiaDigits(res.totalQuestions),
                "ଉତ୍ତର ଦିଆଯାଇଛି" to AcademicUtils.toOdiaDigits(res.attemptedCount),
                "ସଠିକ୍ ଉତ୍ତର" to AcademicUtils.toOdiaDigits(res.correctCount),
                "ଭୁଲ୍ ଉତ୍ତର" to AcademicUtils.toOdiaDigits(res.incorrectCount),
                "ଛଡ଼ାଯାଇଥିବା ପ୍ରଶ୍ନ" to AcademicUtils.toOdiaDigits(skipped),
                "ମୋଟ ନମ୍ବର" to "${AcademicUtils.toOdiaDigits(res.score)} / ${AcademicUtils.toOdiaDigits(res.maxScore)}",
                "ସଠିକତା" to "$pct%",
                "ବ୍ୟୟିତ ସମୟ" to "${AcademicUtils.toOdiaDigits(mins.toInt())} ମିନିଟ୍ ${AcademicUtils.toOdiaDigits(secs.toInt())} ସେକେଣ୍ଡ"
            )
        )

        val breakdownArray = runCatching { org.json.JSONArray(res.subjectBreakdownJson) }.getOrNull()
        if (breakdownArray != null && breakdownArray.length() > 0) {
            val subjectRows = mutableListOf<Pair<String, String>>()
            for (i in 0 until breakdownArray.length()) {
                val obj = breakdownArray.optJSONObject(i) ?: continue
                val subj = obj.optString("subject").ifBlank { "ସାଧାରଣ" }
                val total = obj.optInt("total", 0)
                val cor = obj.optInt("correct", 0)
                val wrg = obj.optInt("wrong", 0)
                subjectRows.add(
                    subj to "ସଠିକ୍ ${AcademicUtils.toOdiaDigits(cor)} / ${AcademicUtils.toOdiaDigits(total)} (ଭୁଲ୍ ${AcademicUtils.toOdiaDigits(wrg)})"
                )
            }
            if (subjectRows.isNotEmpty()) {
                AcademicSectionInflater.addKeyValueTable(c, "ବିଷୟଭିତ୍ତିକ ପ୍ରଦର୍ଶନ (Subject Breakdown)", subjectRows)
            }
        }

        val wrongArray = runCatching { org.json.JSONArray(res.wrongReviewJson) }.getOrNull()
        if (wrongArray != null && wrongArray.length() > 0) {
            AcademicSectionInflater.addSectionBlock(
                c,
                "ଭୁଲ୍ ଉତ୍ତର ସମୀକ୍ଷା (${AcademicUtils.toOdiaDigits(wrongArray.length())}ଟି ପ୍ରଶ୍ନ)",
                "ପ୍ରତିଟି ଭୁଲ୍ ଉତ୍ତରର ସଠିକ୍ ବିକଳ୍ପ ଓ ବ୍ୟାଖ୍ୟା ଦେଖିବାକୁ କାର୍ଡରେ ଟ୍ୟାପ୍ କରନ୍ତୁ।"
            )
            for (i in 0 until wrongArray.length()) {
                val obj = wrongArray.optJSONObject(i) ?: continue
                val qId = obj.optString("questionId")
                val subj = obj.optString("subject")
                val qText = obj.optString("questionText")
                val chosen = obj.optString("chosenText")
                val correctAns = obj.optString("correctText")
                AcademicSectionInflater.addSimpleClickableCard(
                    container = c,
                    badge = subj.ifBlank { "ଭୁଲ୍ ଉତ୍ତର" },
                    title = qText,
                    subtitle = "ଆପଣଙ୍କ ଉତ୍ତର: $chosen • ସଠିକ୍ ଉତ୍ତର: $correctAns",
                    body = obj.optString("explanation")
                ) {
                    if (qId.isNotBlank()) {
                        findNavController().navigate(
                            R.id.academicDetailFragment,
                            bundleOf("detailType" to TYPE_QUESTION, "itemId" to qId)
                        )
                    }
                }
            }
        }

        AcademicSectionInflater.addSimpleClickableCard(
            container = c,
            badge = "PYQ ଭଣ୍ଡାର",
            title = "ଅଧିକ ପ୍ରଶ୍ନୋତ୍ତର ଓ ବ୍ୟାଖ୍ୟା ଅଭ୍ୟାସ କରନ୍ତୁ",
            subtitle = "PYQ & Question Bank",
            body = "ଦୀର୍ଘ, ସଂକ୍ଷିପ୍ତ, କାଳକ୍ରମ ଓ ଉକ୍ତି-କାରଣ ପ୍ରଶ୍ନ ଦେଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ।"
        ) {
            findNavController().navigate(R.id.pyqBankFragment)
        }

        shareTitle = res.examTitle
        shareBody = "ନମ୍ବର: ${res.score}/${res.maxScore} (${res.accuracyPercent.toInt()}%)\nସଠିକ୍: ${res.correctCount}, ଭୁଲ୍: ${res.incorrectCount}"
    }

    private fun renderNotFound(label: String) {
        if (_binding == null) return
        binding.toolbar.title = label
        binding.tvDetailBadge.text = "ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
        binding.tvDetailTitle.text = "$label ମିଳିଲା ନାହିଁ"
        binding.tvDetailSubtitle.text = "ଚୟନିତ ବିଷୟଟି ତଥ୍ୟାଧାରରେ ଉପଲବ୍ଧ ନାହିଁ।"
        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ଫେରିଯାଆନ୍ତୁ"
        binding.btnPrimaryAction.setOnClickListener { findNavController().navigateUp() }
        binding.btnSecondaryAction.visibility = View.GONE
        binding.sectionsContainer.removeAllViews()
    }

    private fun openAddNote(linkedType: String, linkedId: String, linkedTitle: String, prefillTitle: String) {
        findNavController().navigate(
            R.id.addEntryFragment,
            bundleOf(
                "entryType" to AddEntryFragment.TYPE_NOTE,
                "linkedType" to linkedType,
                "prefillId" to linkedId,
                "linkedTitle" to linkedTitle,
                "prefillTitle" to prefillTitle
            )
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TYPE_DICTIONARY = "DICTIONARY"
        const val TYPE_GRAMMAR = "GRAMMAR"
        const val TYPE_THEORY = "THEORY"
        const val TYPE_AWARD = "AWARD"
        const val TYPE_AWARD_RECIPIENT = "AWARD_RECIPIENT"
        const val TYPE_SYLLABUS = "SYLLABUS"
        const val TYPE_QUESTION = "QUESTION"
        const val TYPE_REFERENCE = "REFERENCE"
        const val TYPE_EXAM_RESULT = "EXAM_RESULT"

        private const val MENU_SHARE = 301
        private const val MENU_PRINT = 302
    }
}
