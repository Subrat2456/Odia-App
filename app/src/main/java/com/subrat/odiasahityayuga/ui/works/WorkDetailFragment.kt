package com.subrat.odiasahityayuga.ui.works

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
import com.example.databinding.FragmentDetailScrollBinding
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.data.entities.LiteraryWorkEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class WorkDetailFragment : Fragment() {

    private var _binding: FragmentDetailScrollBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var currentWork: LiteraryWorkEntity? = null
    private var isBookmarked = false
    private var showEnglishSubtitles = true

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailScrollBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val workId = arguments?.getString("workId").orEmpty()
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ପାଠକ ମୋଡ୍"
        binding.btnSecondaryAction.visibility = View.VISIBLE

        binding.btnPrimaryAction.setOnClickListener {
            if (workId.isNotBlank()) {
                findNavController().navigate(
                    R.id.readerFragment,
                    bundleOf("itemType" to "WORK", "itemId" to workId)
                )
            }
        }
        binding.btnSecondaryAction.setOnClickListener {
            val w = currentWork ?: return@setOnClickListener
            vm.toggleBookmark("WORK", w.id, w.titleOdia, "${w.writerNameOdia} • ${w.genreOdia}", isBookmarked)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.repository.observeWork(workId).collect { work ->
                        if (work != null) {
                            currentWork = work
                            renderWork(work)
                        } else {
                            currentWork = null
                            renderMissingWork(workId)
                        }
                    }
                }
                launch {
                    vm.readerSettings.collect { settings ->
                        if (showEnglishSubtitles != settings.showEnglishSubtitles) {
                            showEnglishSubtitles = settings.showEnglishSubtitles
                            currentWork?.let { renderWork(it) }
                        }
                    }
                }
                launch {
                    vm.repository.isBookmarked("WORK", workId).collect { bm ->
                        isBookmarked = bm
                        binding.btnSecondaryAction.text = if (bm) "ସାଇତା" else "ବୁକ୍‌ମାର୍କ"
                        binding.btnSecondaryAction.setIconResource(
                            if (bm) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                        )
                    }
                }
            }
        }
    }

    private fun renderMissingWork(workId: String) {
        binding.toolbar.title = "କୃତି ବିବରଣୀ"
        binding.tvDetailBadge.text = "ଅଜ୍ଞାତ କୃତି"
        binding.tvDetailTitle.text = "କୃତି ବିବରଣୀ ମିଳିଲା ନାହିଁ"
        binding.tvDetailSubtitle.text = "ଦୟାକରି ଗ୍ରନ୍ଥାଳୟରୁ ଅନ୍ୟ କୃତି ବାଛନ୍ତୁ କିମ୍ବା ନୂତନ କୃତି ଯୋଡ଼ନ୍ତୁ।"
        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ନୂତନ କୃତି ଯୋଡ଼ନ୍ତୁ"
        binding.btnPrimaryAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf("entryType" to AddEntryFragment.TYPE_WORK)
            )
        }
        binding.btnSecondaryAction.visibility = View.GONE

        binding.sectionsContainer.removeAllViews()
        AcademicSectionInflater.addSectionBlock(
            binding.sectionsContainer,
            "ସୂଚନା",
            "ଚୟନିତ କୃତି (${workId.ifBlank { "—" }}) ତଥ୍ୟାଧାରରେ ଉପଲବ୍ଧ ନାହିଁ କିମ୍ବା ହଟାଯାଇଛି। ଆପଣ ତଳୁ ଗ୍ରନ୍ଥାଳୟକୁ ଯାଇ ଅନ୍ୟ କୃତି ପଢ଼ିପାରିବେ କିମ୍ବା ନୂତନ କୃତି ଯୋଡ଼ିପାରିବେ।"
        )
        AcademicSectionInflater.addSimpleClickableCard(
            container = binding.sectionsContainer,
            badge = "ସାହିତ୍ୟ ଗ୍ରନ୍ଥାଳୟ",
            title = "ସମସ୍ତ କୃତି ତାଲିକା ଦେଖନ୍ତୁ",
            subtitle = "Open Literary Works Library",
            body = "ଓଡ଼ିଆ ସାହିତ୍ୟର ସମସ୍ତ ଯୁଗର ମୌଳିକ କୃତି ଓ ସମୀକ୍ଷା ପଢ଼ିବା ପାଇଁ ଏଠାରେ ଟ୍ୟାପ୍ କରନ୍ତୁ।"
        ) {
            findNavController().navigate(R.id.libraryFragment)
        }
    }

    private fun renderWork(w: LiteraryWorkEntity) {
        binding.toolbar.title = w.titleOdia
        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ପାଠକ ମୋଡ୍"
        binding.btnPrimaryAction.setOnClickListener {
            findNavController().navigate(
                R.id.readerFragment,
                bundleOf("itemType" to "WORK", "itemId" to w.id)
            )
        }
        binding.btnSecondaryAction.visibility = View.VISIBLE

        val domainBadge = if (w.isPublicDomain) "ସାର୍ବଜନୀନ କ୍ଷେତ୍ର (Public Domain)" else "କପିରାଇଟ୍ ସୁରକ୍ଷିତ (ମୌଳିକ ସମୀକ୍ଷା)"
        binding.tvDetailBadge.text = "${w.genreOdia} • $domainBadge"
        binding.tvDetailTitle.text = w.titleOdia
        binding.tvDetailSubtitle.text = if (showEnglishSubtitles && w.titleEnglish.isNotBlank()) {
            "${w.titleEnglish} • ରଚୟିତା: ${w.writerNameOdia} • ପ୍ରକାଶନ: ${w.publicationYear}"
        } else {
            "ରଚୟିତା: ${w.writerNameOdia} • ପ୍ରକାଶନ: ${w.publicationYear}"
        }

        binding.sectionsContainer.removeAllViews()

        if (w.hasOriginalText && w.isPublicDomain) {
            AcademicSectionInflater.addSimpleClickableCard(
                container = binding.sectionsContainer,
                badge = "୧୧-ସ୍ତରୀୟ ମୂଳପାଠ ଶିକ୍ଷଣ",
                title = "‘${w.titleOdia}’ର ମୂଳପାଠ, ପଦାର୍ଥ, ଅନ୍ୱୟ ଓ ଭାବାର୍ଥ ପଢ଼ନ୍ତୁ",
                subtitle = "Word-by-Word Interactive Learning",
                body = "ପ୍ରତ୍ୟେକ ଓଡ଼ିଆ ଶବ୍ଦ ଉପରେ ଟ୍ୟାପ୍ କରି ତୁରନ୍ତ ଅଭିଧାନ ଅର୍ଥ ଓ ୧୧-ସ୍ତରୀୟ ଗବେଷଣା ବ୍ୟାଖ୍ୟା ଦେଖନ୍ତୁ।"
            ) {
                findNavController().navigate(
                    R.id.wordByWordFragment,
                    bundleOf("workId" to w.id)
                )
            }
        }

        AcademicSectionInflater.addSimpleClickableCard(
            container = binding.sectionsContainer,
            badge = "ସ୍ରଷ୍ଟା ପରିଚୟ",
            title = w.writerNameOdia,
            subtitle = "ସାହିତ୍ୟିକଙ୍କ ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରବନ୍ଧ ପଢ଼ନ୍ତୁ",
            body = "ରଚନା କାଳ: ${w.compositionYear} • ପ୍ରକାଶକ: ${w.publisher}\n${w.copyrightNotice}"
        ) {
            findNavController().navigate(
                R.id.writerProfileFragment,
                bundleOf("writerId" to w.writerId)
            )
        }

        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧. ପରିଚୟ", w.introduction)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୨. ରଚନା ପୃଷ୍ଠଭୂମି", w.background)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୩. ନାମକରଣର ସାର୍ଥକତା", w.titleSignificance)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୪. ମୂଳ ବିଷୟବସ୍ତୁ", w.coreTheme)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୫. କାହାଣୀ / କାବ୍ୟ ସାରାଂଶ", w.storySummary)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୬. ପ୍ରମୁଖ ଚରିତ୍ର ଓ ବିଶ୍ଳେଷଣ", "${w.majorCharacters}\n\n${w.characterAnalysis}")
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୭. ଭାବଧାରା, ରସ ଓ ଭାବ", "${w.emotionalTheme}\n\nରସ ଓ ଭାବ: ${w.rasaAndBhava}")
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୮. ଛନ୍ଦ, ଅଳଙ୍କାର, ଭାଷା ଓ ଶୈଳୀ", "ଛନ୍ଦ: ${w.chhanda}\nଅଳଙ୍କାର: ${w.alankara}\n\nଭାଷା ଓ ଶୈଳୀ: ${w.languageAndStyle}")
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୯. ପ୍ରତୀକ ଓ ଚିତ୍ରକଳ୍ପ", w.symbolsAndImagery)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୦. ସାମାଜିକ, ଦାର୍ଶନିକ ଓ ମାନବୀୟ ମୂଲ୍ୟବୋଧ", "ସାମାଜିକ ଚେତନା: ${w.socialConsciousness}\n\nଦାର୍ଶନିକ ଚେତନା: ${w.philosophicalConsciousness}\n\nମାନବୀୟ ମୂଲ୍ୟବୋଧ: ${w.humanValues}")
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୧. ସାହିତ୍ୟିକ ଗୁରୁତ୍ୱ ଓ ସମାଲୋଚନା", "${w.literaryImportance}\n\nସମାଲୋଚନାତ୍ମକ ମୂଲ୍ୟାୟନ: ${w.criticalEvaluation}\n\nସୀମାବଦ୍ଧତା: ${w.limitations}")
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୨. ଉପସଂହାର ଓ ସନ୍ଦର୍ଭ", "${w.conclusion}\n\nସନ୍ଦର୍ଭ: ${w.referencesText}")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
