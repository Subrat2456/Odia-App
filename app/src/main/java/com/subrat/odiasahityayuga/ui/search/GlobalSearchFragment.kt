package com.subrat.odiasahityayuga.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.R
import com.example.databinding.FragmentListScreenBinding
import com.google.android.material.chip.Chip
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.domain.models.GlobalSearchResult
import com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class GlobalSearchFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var latestResult = GlobalSearchResult()
    private var selectedCategory = "ALL"
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_global_search)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = getString(R.string.search_hint_global)

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ଯୋଡ଼ନ୍ତୁ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            val currentQuery = binding.etSearch.text?.toString()?.trim().orEmpty()
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_CHOOSER,
                    "allowTypeSwitch" to true,
                    "prefillTitle" to currentQuery
                )
            )
        }

        setupCategoryChips()

        adapter = AcademicCardAdapter(onClick = { card ->
            when (val p = card.payload) {
                is WriterEntity -> findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to p.id))
                is LiteraryPeriodEntity -> findNavController().navigate(R.id.periodDetailFragment, bundleOf("periodId" to p.id))
                is LiteraryWorkEntity -> findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to p.id))
                is DictionaryWordEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_DICTIONARY, "itemId" to p.id)
                )
                is GrammarChapterEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_GRAMMAR, "itemId" to p.id)
                )
                is LiteraryTheoryEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_THEORY, "itemId" to p.id)
                )
                is LiteraryAwardEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_AWARD, "itemId" to p.id)
                )
                is AwardRecipientEntity -> {
                    val wid = p.linkedWriterId
                    if (!wid.isNullOrBlank()) {
                        findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to wid))
                    } else {
                        findNavController().navigate(
                            R.id.academicDetailFragment,
                            bundleOf("detailType" to AcademicDetailFragment.TYPE_AWARD_RECIPIENT, "itemId" to p.id)
                        )
                    }
                }
                is SyllabusEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_SYLLABUS, "itemId" to p.id)
                )
                is QuestionEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_QUESTION, "itemId" to p.id)
                )
                is PersonalNoteEntity -> findNavController().navigate(
                    R.id.addEntryFragment,
                    bundleOf("entryType" to AddEntryFragment.TYPE_NOTE, "noteId" to p.id)
                )
                is BookmarkEntity -> {
                    when (p.itemType) {
                        "WRITER" -> findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to p.itemId))
                        "PERIOD" -> findNavController().navigate(R.id.periodDetailFragment, bundleOf("periodId" to p.itemId))
                        "WORK" -> findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to p.itemId))
                        "DICTIONARY", "GRAMMAR", "THEORY", "AWARD", "AWARD_RECIPIENT",
                        "SYLLABUS", "QUESTION", "REFERENCE" -> findNavController().navigate(
                            R.id.academicDetailFragment,
                            bundleOf("detailType" to p.itemType, "itemId" to p.itemId)
                        )
                        else -> findNavController().navigate(R.id.bookmarksFragment)
                    }
                }
                is ReferenceSourceEntity -> findNavController().navigate(
                    R.id.academicDetailFragment,
                    bundleOf("detailType" to AcademicDetailFragment.TYPE_REFERENCE, "itemId" to p.id)
                )
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.etSearch.doAfterTextChanged {
            vm.runGlobalSearch(it?.toString().orEmpty())
        }
        val initial = arguments?.getString("initialQuery").orEmpty()
        if (initial.isNotBlank()) {
            binding.etSearch.setText(initial)
        } else {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text =
                "ଓଡ଼ିଆ ବା ଇଂରାଜୀରେ ଲେଖି ସମଗ୍ର କୋଷରୁ ଖୋଜନ୍ତୁ (ସାହିତ୍ୟିକ, ଯୁଗ, କୃତି, ଶବ୍ଦ, ବ୍ୟାକରଣ, ତତ୍ତ୍ୱ, ପୁରସ୍କାର, ପାଠ୍ୟକ୍ରମ, ପ୍ରଶ୍ନ, ନୋଟ୍ ଓ ସନ୍ଦର୍ଭ) କିମ୍ବା ‘+ ନୂତନ ଯୋଡ଼ନ୍ତୁ’ ଦବାନ୍ତୁ।"
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.searchResult.collect { res ->
                        latestResult = res
                        renderResults()
                    }
                }
            }
        }
    }

    private fun setupCategoryChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        val filters = listOf(
            "ALL" to "ସମସ୍ତ",
            "WRITER" to "ସାହିତ୍ୟିକ",
            "PERIOD" to "ଯୁଗ",
            "WORK" to "କୃତି",
            "WORD" to "ଅଭିଧାନ",
            "GRAMMAR_THEORY" to "ବ୍ୟାକରଣ / ତତ୍ତ୍ୱ",
            "AWARD_SYLLABUS" to "ପୁରସ୍କାର / ପାଠ୍ୟକ୍ରମ",
            "QUESTION" to "ପ୍ରଶ୍ନୋତ୍ତର",
            "PERSONAL" to "ନୋଟ୍ / ବୁକ୍‌ମାର୍କ / ସନ୍ଦର୍ଭ"
        )
        binding.chipGroupFilters.removeAllViews()
        filters.forEachIndexed { idx, (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    selectedCategory = key
                    renderResults()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun renderResults() {
        val res = latestResult
        val cards = mutableListOf<AcademicCardModel>()

        if (selectedCategory == "ALL" || selectedCategory == "WRITER") {
            res.writers.forEach { w ->
                cards.add(AcademicCardModel("w_${w.id}", "ସାହିତ୍ୟିକ", w.periodNameOdia, w.nameOdia, "${w.nameEnglish} • ${w.lifespanOdia}", w.majorWorksSummary, w))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "PERIOD") {
            res.periods.forEach { p ->
                cards.add(AcademicCardModel("p_${p.id}", "ସାହିତ୍ୟ ଯୁଗ", p.timeRangeOdia, p.nameOdia, p.nameEnglish, p.summaryOdia, p))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "WORK") {
            res.works.forEach { wk ->
                cards.add(AcademicCardModel("wk_${wk.id}", "ସାହିତ୍ୟ କୃତି", wk.genreOdia, wk.titleOdia, "${wk.writerNameOdia} • ${wk.publicationYear}", wk.introduction, wk))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "WORD") {
            res.words.forEach { wd ->
                cards.add(AcademicCardModel("wd_${wd.id}", "ଅଭିଧାନ ଶବ୍ଦ", wd.partOfSpeech, wd.wordOdia, wd.transliteration, wd.simpleMeaning, wd))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "GRAMMAR_THEORY") {
            res.grammarChapters.forEach { g ->
                cards.add(AcademicCardModel("g_${g.id}", "ବ୍ୟାକରଣ", g.categoryOdia, g.titleOdia, g.titleEnglish, g.definitionOdia, g))
            }
            res.theories.forEach { t ->
                cards.add(AcademicCardModel("t_${t.id}", "ସାହିତ୍ୟତତ୍ତ୍ୱ", t.moduleLabelOdia, t.titleOdia, t.theoristName, t.summaryOdia, t))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "AWARD_SYLLABUS") {
            res.awards.forEach { a ->
                cards.add(AcademicCardModel("a_${a.id}", "ସାହିତ୍ୟ ପୁରସ୍କାର", a.establishedYear, a.nameOdia, a.awardingInstitution, a.historyAndObjective, a))
            }
            res.recipients.forEach { r ->
                cards.add(AcademicCardModel("r_${r.id}", "ପୁରସ୍କାର ବିଜେତା", AcademicUtils.toOdiaDigits(r.awardYear), r.recipientNameOdia, r.awardedWorkOdia, "", r))
            }
            res.syllabi.forEach { s ->
                cards.add(AcademicCardModel("s_${s.id}", "ପାଠ୍ୟକ୍ରମ", s.levelLabelOdia, s.unitTitle, "${s.universityName} • ${s.semesterOrPaper}", s.chaptersSummary, s))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "QUESTION") {
            res.questions.forEach { q ->
                cards.add(AcademicCardModel("q_${q.id}", "ପ୍ରଶ୍ନୋତ୍ତର", q.examName, q.questionText, q.subjectTagOdia, "", q))
            }
        }
        if (selectedCategory == "ALL" || selectedCategory == "PERSONAL") {
            res.notes.forEach { n ->
                cards.add(AcademicCardModel("n_${n.id}", "ବ୍ୟକ୍ତିଗତ ନୋଟ୍", n.tags.ifBlank { "ନୋଟ୍" }, n.title, n.linkedItemTitle, n.content, n))
            }
            res.bookmarks.forEach { b ->
                val bmLabel = when (b.itemType) {
                    "WRITER" -> "ସାହିତ୍ୟିକ"
                    "PERIOD" -> "ସାହିତ୍ୟ ଯୁଗ"
                    "WORK" -> "ସାହିତ୍ୟ କୃତି"
                    "DICTIONARY" -> "ଅଭିଧାନ"
                    "GRAMMAR" -> "ବ୍ୟାକରଣ"
                    "THEORY" -> "ସାହିତ୍ୟତତ୍ତ୍ୱ"
                    "AWARD" -> "ପୁରସ୍କାର"
                    "AWARD_RECIPIENT" -> "ପୁରସ୍କାର ବିଜେତା"
                    "SYLLABUS" -> "ପାଠ୍ୟକ୍ରମ"
                    "QUESTION" -> "ପ୍ରଶ୍ନୋତ୍ତର"
                    "REFERENCE" -> "ସନ୍ଦର୍ଭ ଗ୍ରନ୍ଥ"
                    else -> b.itemType
                }
                cards.add(AcademicCardModel("b_${b.id}", "ବୁକ୍‌ମାର୍କ", bmLabel, b.title, b.subtitle, "", b))
            }
            res.references.forEach { ref ->
                cards.add(AcademicCardModel("ref_${ref.id}", "ସନ୍ଦର୍ଭ ଗ୍ରନ୍ଥ", ref.categoryOdia, ref.title, ref.author, "${ref.publisher} (${ref.editionAndYear})", ref))
            }
        }

        adapter.submitList(cards)
        val qLen = binding.etSearch.text?.toString()?.trim()?.length ?: 0
        if (qLen >= 1) {
            binding.tvListCountMeta.visibility = View.VISIBLE
            binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(cards.size)} ଟି ଫଳାଫଳ ମିଳିଲା"
            binding.tvEmptyState.text = "କୌଣସି ଫଳାଫଳ ମିଳିଲା ନାହିଁ। ତଳେ ‘+ ନୂତନ ଯୋଡ଼ନ୍ତୁ’ ବଟନ୍‌ରୁ ଏହି ବିଷୟ ଯୋଡ଼ିପାରିବେ।"
            binding.tvEmptyState.visibility = if (cards.isEmpty()) View.VISIBLE else View.GONE
        } else {
            binding.tvListCountMeta.visibility = View.GONE
            binding.tvEmptyState.text =
                "ଓଡ଼ିଆ ବା ଇଂରାଜୀରେ ଲେଖି ସମଗ୍ର କୋଷରୁ ଖୋଜନ୍ତୁ (ସାହିତ୍ୟିକ, ଯୁଗ, କୃତି, ଶବ୍ଦ, ବ୍ୟାକରଣ, ତତ୍ତ୍ୱ, ପୁରସ୍କାର, ପାଠ୍ୟକ୍ରମ, ପ୍ରଶ୍ନ, ନୋଟ୍ ଓ ସନ୍ଦର୍ଭ) କିମ୍ବା ‘+ ନୂତନ ଯୋଡ଼ନ୍ତୁ’ ଦବାନ୍ତୁ।"
            binding.tvEmptyState.visibility = View.VISIBLE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
