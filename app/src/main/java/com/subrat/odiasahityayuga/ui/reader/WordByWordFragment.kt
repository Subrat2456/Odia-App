package com.subrat.odiasahityayuga.ui.reader

import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentWordByWordBinding
import com.google.android.material.chip.Chip
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.data.entities.LiteraryWorkEntity
import com.subrat.odiasahityayuga.data.entities.OriginalTextSectionEntity
import com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class WordByWordFragment : Fragment() {

    private var _binding: FragmentWordByWordBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var availableWorks: List<LiteraryWorkEntity> = emptyList()
    private var selectedWorkId: String = ""
    private var currentSection: OriginalTextSectionEntity? = null
    private var searchQuery: String = ""
    private var sectionCollectJob: Job? = null
    private var lookupJob: Job? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWordByWordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        selectedWorkId = arguments?.getString("workId").orEmpty()
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.btnAddOriginalSection.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_ORIGINAL_SECTION,
                    "prefillId" to selectedWorkId
                )
            )
        }
        binding.etSearchWord.doAfterTextChanged {
            searchQuery = it?.toString().orEmpty().trim()
            buildWorkChips()
            currentSection?.let { sec ->
                if (searchQuery.isNotBlank()) {
                    lookupTappedWord(searchQuery, AcademicUtils.parseWordMeanings(sec.shabdarthaJson))
                } else {
                    binding.cardWordMeaningPopup.visibility = View.GONE
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.repository.worksWithOriginalText.collect { works ->
                        availableWorks = works
                        if (selectedWorkId.isBlank() && works.isNotEmpty()) {
                            selectedWorkId = works.first().id
                        }
                        buildWorkChips()
                        loadSectionsForSelectedWork()
                    }
                }
            }
        }
    }

    private fun buildWorkChips() {
        val q = AcademicUtils.normalizeSearchQuery(searchQuery).lowercase()
        val filtered = availableWorks.filter { wk ->
            q.isBlank() || wk.titleOdia.lowercase().contains(q) || wk.writerNameOdia.lowercase().contains(q)
        }.ifEmpty { availableWorks }

        binding.chipGroupSections.removeAllViews()
        filtered.forEach { wk ->
            val chip = Chip(requireContext()).apply {
                text = wk.titleOdia
                isCheckable = true
                isChecked = wk.id == selectedWorkId
                setOnClickListener {
                    selectedWorkId = wk.id
                    loadSectionsForSelectedWork()
                }
            }
            binding.chipGroupSections.addView(chip)
        }
    }

    private fun loadSectionsForSelectedWork() {
        if (selectedWorkId.isBlank()) return
        sectionCollectJob?.cancel()
        sectionCollectJob = viewLifecycleOwner.lifecycleScope.launch {
            vm.repository.getOriginalTextSections(selectedWorkId).collect { sections ->
                val sec = sections.firstOrNull() ?: return@collect
                currentSection = sec
                renderOriginalTextSection(sec)
            }
        }
    }

    private fun renderOriginalTextSection(sec: OriginalTextSectionEntity) {
        binding.tvMulaSectionTitle.text = sec.sectionTitle
        binding.cardWordMeaningPopup.visibility = View.GONE

        val raw = sec.mulaPatha
        val spannable = SpannableString(raw)
        val wordMeanings = AcademicUtils.parseWordMeanings(sec.shabdarthaJson)
        val regex = Regex("\\S+")
        regex.findAll(raw).forEach { match ->
            val wordToken = match.value
            val cleaned = wordToken.trim('।', ',', '.', ';', ':', '?', '!', '“', '”', '‘', '’', '(', ')')
            val span = object : ClickableSpan() {
                override fun onClick(widget: View) {
                    lookupTappedWord(cleaned, wordMeanings)
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.isUnderlineText = false
                    ds.color = ContextCompat.getColor(requireContext(), R.color.reader_sepia_text)
                }
            }
            spannable.setSpan(span, match.range.first, match.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        binding.tvTappableMulaPatha.text = spannable
        binding.tvTappableMulaPatha.movementMethod = LinkMovementMethod.getInstance()

        val container = binding.layersContainer
        container.removeAllViews()

        val shabdarthaFormatted = wordMeanings.joinToString("\n") { entry ->
            if (entry.context.isNotBlank()) "• ${entry.word} — ${entry.meaning} (${entry.context})"
            else "• ${entry.word} — ${entry.meaning}"
        }
        AcademicSectionInflater.addSectionBlock(container, "୨. ଶବ୍ଦାର୍ଥ (Word-by-Word Glossary)", shabdarthaFormatted)
        AcademicSectionInflater.addSectionBlock(container, "୩. ପଦାର୍ଥ (Phrase Meaning)", sec.padartha)
        AcademicSectionInflater.addSectionBlock(container, "୪. ଅନ୍ୱୟ (Prose Word Order)", sec.anwaya)
        AcademicSectionInflater.addSectionBlock(container, "୫. ଗଦ୍ୟରୂପ (Standard Prose Form)", sec.gadyarupa)
        AcademicSectionInflater.addSectionBlock(container, "୬. ସରଳାର୍ଥ (Simple Meaning)", sec.saralartha)
        AcademicSectionInflater.addSectionBlock(container, "୭. ଭାବାର୍ଥ (Inner Emotional Meaning)", sec.bhabartha)
        AcademicSectionInflater.addSectionBlock(container, "୮. ସାରମର୍ମ (Essence)", sec.saramarma)
        AcademicSectionInflater.addSectionBlock(container, "୯. ବ୍ୟାଖ୍ୟା (Detailed Academic Explanation)", sec.byakhya)
        AcademicSectionInflater.addSectionBlock(container, "୧୦. ସମାଲୋଚନା (Critical Appreciation)", sec.samalochana)
        AcademicSectionInflater.addSectionBlock(container, "୧୧. ରସ, ଛନ୍ଦ ଓ ଅଳଙ୍କାର ବିଶ୍ଳେଷଣ", sec.rasaChhandaAlankara)
    }

    private fun lookupTappedWord(
        word: String,
        localGlossary: List<com.subrat.odiasahityayuga.domain.models.WordMeaningEntry>
    ) {
        if (word.isBlank()) return
        binding.cardWordMeaningPopup.visibility = View.VISIBLE
        binding.tvPopupWord.text = "ଶବ୍ଦ: $word"

        val localMatch = localGlossary.firstOrNull {
            it.word.contains(word) || word.contains(it.word)
        }
        if (localMatch != null) {
            val ctx = if (localMatch.context.isNotBlank()) "\nପ୍ରସଙ୍ଗ: ${localMatch.context}" else ""
            binding.tvPopupMeaning.text = "ଅର୍ଥ: ${localMatch.meaning}$ctx"
        }

        lookupJob?.cancel()
        lookupJob = viewLifecycleOwner.lifecycleScope.launch {
            val dictMatch = vm.repository.lookupExactWord(word)
            if (_binding == null) return@launch
            if (dictMatch != null) {
                if (localMatch == null) {
                    binding.tvPopupMeaning.text =
                        "ପଦ: ${dictMatch.partOfSpeech}\nସରଳ ଅର୍ଥ: ${dictMatch.simpleMeaning}\nସାହିତ୍ୟିକ ପ୍ରୟୋଗ: ${dictMatch.literaryUsage}"
                }
                binding.tvPopupActionHint.text = "ପୂର୍ଣ୍ଣ ଅଭିଧାନ ବିବରଣୀ ଦେଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ →"
                binding.cardWordMeaningPopup.setOnClickListener {
                    findNavController().navigate(
                        R.id.academicDetailFragment,
                        bundleOf(
                            "detailType" to AcademicDetailFragment.TYPE_DICTIONARY,
                            "itemId" to dictMatch.id
                        )
                    )
                }
            } else {
                if (localMatch == null) {
                    binding.tvPopupMeaning.text =
                        "ଏହି ଶବ୍ଦଟିର ବିଶେଷ ଅର୍ଥ ପାଇଁ ନିମ୍ନସ୍ଥ ‘ଶବ୍ଦାର୍ଥ’ ଓ ‘ସରଳାର୍ଥ’ ବିଭାଗ ଦେଖନ୍ତୁ କିମ୍ବା ଅଭିଧାନରେ ଯୋଡ଼ନ୍ତୁ।"
                }
                binding.tvPopupActionHint.text = "ଏହି ଶବ୍ଦକୁ ଅଭିଧାନରେ ଯୋଡ଼ିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ +"
                binding.cardWordMeaningPopup.setOnClickListener {
                    findNavController().navigate(
                        R.id.addEntryFragment,
                        bundleOf(
                            "entryType" to AddEntryFragment.TYPE_DICTIONARY,
                            "prefillTitle" to word
                        )
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
