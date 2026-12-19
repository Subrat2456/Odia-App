package com.subrat.odiasahityayuga.ui.periods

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
import com.subrat.odiasahityayuga.data.entities.LiteraryPeriodEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class PeriodDetailFragment : Fragment() {

    private var _binding: FragmentDetailScrollBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var currentPeriod: LiteraryPeriodEntity? = null
    private var isBookmarked = false
    private var showEnglishSubtitles = true
    private var linkedWriters: List<WriterEntity> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailScrollBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val periodId = arguments?.getString("periodId").orEmpty()
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "ପାଠକ ମୋଡ୍"
        binding.btnSecondaryAction.visibility = View.VISIBLE

        binding.btnPrimaryAction.setOnClickListener {
            if (periodId.isNotBlank()) {
                findNavController().navigate(
                    R.id.readerFragment,
                    bundleOf("itemType" to "PERIOD", "itemId" to periodId)
                )
            }
        }
        binding.btnSecondaryAction.setOnClickListener {
            val p = currentPeriod ?: return@setOnClickListener
            vm.toggleBookmark("PERIOD", p.id, p.nameOdia, p.timeRangeOdia, isBookmarked)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.repository.observePeriod(periodId).collect { period ->
                        if (period != null) {
                            currentPeriod = period
                            renderPeriod(period)
                        } else if (currentPeriod == null) {
                            renderMissingPeriod(periodId)
                        }
                    }
                }
                launch {
                    vm.repository.writersChronological.collect { allWriters ->
                        linkedWriters = allWriters.filter { w ->
                            w.periodId == periodId || matchesThematicPeriod(periodId, w)
                        }
                        currentPeriod?.let { renderPeriod(it) }
                    }
                }
                launch {
                    vm.readerSettings.collect { settings ->
                        if (showEnglishSubtitles != settings.showEnglishSubtitles) {
                            showEnglishSubtitles = settings.showEnglishSubtitles
                            currentPeriod?.let { renderPeriod(it) }
                        }
                    }
                }
                launch {
                    vm.repository.isBookmarked("PERIOD", periodId).collect { bm ->
                        isBookmarked = bm
                        binding.btnSecondaryAction.text = if (bm) "ସାଇତା ହୋଇଛି" else "ବୁକ୍‌ମାର୍କ"
                        binding.btnSecondaryAction.setIconResource(
                            if (bm) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                        )
                    }
                }
            }
        }
    }

    private fun renderPeriod(p: LiteraryPeriodEntity) {
        binding.toolbar.title = p.nameOdia
        binding.tvDetailBadge.text =
            "କ୍ରମ ${AcademicUtils.toOdiaDigits(p.orderIndex)} • ${p.categoryLabelOdia}"
        binding.tvDetailTitle.text = p.nameOdia
        binding.tvDetailSubtitle.text = if (showEnglishSubtitles && p.nameEnglish.isNotBlank()) {
            "${p.nameEnglish} • ସମୟସୀମା: ${p.timeRangeOdia}"
        } else {
            "ସମୟସୀମା: ${p.timeRangeOdia}"
        }

        binding.sectionsContainer.removeAllViews()
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧. ସଂକ୍ଷିପ୍ତ ପରିଚୟ", p.summaryOdia)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୨. ଐତିହାସିକ ପୃଷ୍ଠଭୂମି", p.historicalBackground)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୩. ସାମାଜିକ ଅବସ୍ଥା", p.socialConditions)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୪. ରାଜନୈତିକ ପୃଷ୍ଠଭୂମି", p.politicalBackground)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୫. ଧାର୍ମିକ ଓ ଦାର୍ଶନିକ ପ୍ରଭାବ", p.religiousInfluences)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୬. ସାହିତ୍ୟିକ ବୈଶିଷ୍ଟ୍ୟ", p.literaryCharacteristics)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୭. ଭାଷା ଓ ଶୈଳୀ", p.languageStyle)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୮. ପ୍ରମୁଖ ସାହିତ୍ୟିକ ଓ କୃତି", "${p.majorWritersSummary}\n\nପ୍ରମୁଖ କୃତି: ${p.majorWorksSummary}")
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୯. ସାହିତ୍ୟିକ ଆନ୍ଦୋଳନ ଓ ଧାରା", p.literaryMovementsNote)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୦. ଓଡ଼ିଆ ସାହିତ୍ୟକୁ ଅବଦାନ", p.contributions)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୧. ସୀମାବଦ୍ଧତା", p.limitations)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୨. ଯୁଗବିଭାଜନ ଉପରେ ଗବେଷକଙ୍କ ମତଭେଦ", p.scholarlyDebates)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୩. ପରୀକ୍ଷା ଉପଯୋଗୀ ବିନ୍ଦୁ (UGC NET / University)", p.examNotes)
        AcademicSectionInflater.addSectionBlock(binding.sectionsContainer, "୧୪. ଗବେଷଣା ସନ୍ଦର୍ଭ", p.referencesText)

        if (linkedWriters.isNotEmpty()) {
            AcademicSectionInflater.addSectionBlock(
                binding.sectionsContainer,
                "ଏହି ଯୁଗର ସ୍ୱତନ୍ତ୍ର ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ (${AcademicUtils.toOdiaDigits(linkedWriters.size)})",
                "ପ୍ରତ୍ୟେକ ସାହିତ୍ୟିକଙ୍କ ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରବନ୍ଧ ପଢ଼ିବା ପାଇଁ ନିମ୍ନରେ କ୍ଲିକ୍ କରନ୍ତୁ:"
            )
            linkedWriters.forEach { w ->
                AcademicSectionInflater.addSimpleClickableCard(
                    container = binding.sectionsContainer,
                    badge = w.literaryTitle.takeIf { it != "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ" } ?: w.eraGroup,
                    title = w.nameOdia,
                    subtitle = if (showEnglishSubtitles && w.nameEnglish.isNotBlank()) {
                        "${w.nameEnglish} • ${w.lifespanOdia}"
                    } else {
                        w.lifespanOdia
                    },
                    body = w.majorWorksSummary
                ) {
                    findNavController().navigate(
                        R.id.writerProfileFragment,
                        bundleOf("writerId" to w.id)
                    )
                }
            }
        }
    }

    private fun matchesThematicPeriod(periodId: String, w: WriterEntity): Boolean {
        val g = w.primaryGenres
        return when (periodId) {
            "padabali_sahitya" -> g.contains("ପଦାବଳୀ")
            "bhakti_sahitya" -> g.contains("ଭକ୍ତି") || g.contains("ଭଜନ")
            "santha_sahitya" -> g.contains("ସନ୍ଥ") || g.contains("ମାଳିକା")
            "bhanja_sahitya" -> w.id in setOf("upendra_bhanja", "dhananjaya_bhanja")
            "gandhibadi_sahitya" -> g.contains("ଗାନ୍ଧୀବାଦୀ") || w.id in setOf("gopabandhu_das", "acharya_harihar_das", "harekrushna_mahatab", "kalindi_charan_panigrahi", "sarala_devi", "rama_devi")
            "nabya_sahitya" -> g.contains("ନବ୍ୟ ସାହିତ୍ୟ")
            "uttara_adhunika" -> g.contains("ଉତ୍ତର")
            "naribadi_sahitya" -> w.genderCategory.contains("ମହିଳା") || g.contains("ମହିଳା ସାହିତ୍ୟ")
            "dalita_sahitya" -> g.contains("ଦଳିତ")
            "adibasi_sahitya" -> g.contains("ଆଦିବାସୀ")
            "lokasahitya" -> g.contains("ଲୋକସାହିତ୍ୟ")
            "shishu_sahitya" -> g.contains("ଶିଶୁ ସାହିତ୍ୟ")
            "ekabinsha_shatabdi", "digital_yuga_sahitya" -> w.eraGroup == "CONTEMPORARY"
            else -> false
        }
    }

    private fun renderMissingPeriod(periodId: String) {
        if (_binding == null) return
        binding.toolbar.title = "ସାହିତ୍ୟ ଯୁଗ"
        binding.tvDetailBadge.text = "ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
        binding.tvDetailTitle.text = "ଏହି ଯୁଗର ବିବରଣୀ ମିଳିଲା ନାହିଁ"
        binding.tvDetailSubtitle.text = periodId.ifBlank { "ଅଜ୍ଞାତ ଯୁଗ" }
        binding.btnPrimaryAction.visibility = View.VISIBLE
        binding.btnPrimaryAction.text = "୩୦ ଯୁଗ ତାଲିକା"
        binding.btnPrimaryAction.setOnClickListener {
            findNavController().navigate(R.id.timelineFragment)
        }
        binding.btnSecondaryAction.visibility = View.GONE
        binding.sectionsContainer.removeAllViews()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
