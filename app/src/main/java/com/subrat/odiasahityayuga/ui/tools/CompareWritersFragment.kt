package com.subrat.odiasahityayuga.ui.tools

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
import com.example.databinding.FragmentCompareWritersBinding
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.ui.common.WriterPickerFragment
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class CompareWritersFragment : Fragment() {

    private var _binding: FragmentCompareWritersBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var writers: List<WriterEntity> = emptyList()
    private var selectedIdA: String = ""
    private var selectedIdB: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCompareWritersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val argA = arguments?.getString("writerAId").orEmpty()
        val argB = arguments?.getString("writerBId").orEmpty()
        if (selectedIdA.isBlank() && argA.isNotBlank()) selectedIdA = argA
        if (selectedIdB.isBlank() && argB.isNotBlank()) selectedIdB = argB

        parentFragmentManager.setFragmentResultListener(
            WriterPickerFragment.RESULT_KEY,
            viewLifecycleOwner
        ) { _, result ->
            val slot = result.getString("targetSlot").orEmpty()
            val pickedId = result.getString("writerId").orEmpty()
            if (pickedId.isNotBlank()) {
                if (slot == "A") selectedIdA = pickedId else if (slot == "B") selectedIdB = pickedId
                renderComparison()
            }
        }

        val openPickA = View.OnClickListener { openWriterPicker("A", selectedIdA) }
        val openPickB = View.OnClickListener { openWriterPicker("B", selectedIdB) }
        binding.btnPickWriterA.setOnClickListener(openPickA)
        binding.cardWriterA.setOnClickListener(openPickA)
        binding.btnPickWriterB.setOnClickListener(openPickB)
        binding.cardWriterB.setOnClickListener(openPickB)

        binding.btnSwapWriters.setOnClickListener {
            if (selectedIdA.isBlank() || selectedIdB.isBlank()) return@setOnClickListener
            val tmp = selectedIdA
            selectedIdA = selectedIdB
            selectedIdB = tmp
            renderComparison()
        }

        binding.btnOpenWriterA.setOnClickListener {
            if (selectedIdA.isNotBlank()) {
                findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to selectedIdA))
            }
        }
        binding.btnOpenWriterB.setOnClickListener {
            if (selectedIdB.isNotBlank()) {
                findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to selectedIdB))
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.writersChronological.collect { list ->
                    writers = list
                    if (selectedIdA.isBlank() && list.isNotEmpty()) {
                        selectedIdA = (list.firstOrNull { it.id == "radhanath_ray" } ?: list.first()).id
                    }
                    if (selectedIdB.isBlank() && list.size > 1) {
                        selectedIdB = (
                            list.firstOrNull { it.id == "fakir_mohan_senapati" && it.id != selectedIdA }
                                ?: list.firstOrNull { it.id != selectedIdA }
                            )?.id.orEmpty()
                    }
                    renderComparison()
                }
            }
        }
    }

    private fun openWriterPicker(slot: String, currentId: String) {
        findNavController().navigate(
            R.id.writerPickerFragment,
            bundleOf(
                "targetSlot" to slot,
                "selectedWriterId" to currentId,
                "title" to if (slot == "A") "ପ୍ରଥମ ସାହିତ୍ୟିକ ଚୟନ" else "ଦ୍ୱିତୀୟ ସାହିତ୍ୟିକ ଚୟନ"
            )
        )
    }

    private fun renderComparison() {
        val a = writers.firstOrNull { it.id == selectedIdA } ?: return
        val b = writers.firstOrNull { it.id == selectedIdB } ?: return
        binding.tvWriterAName.text = a.nameOdia
        binding.tvWriterAPeriod.text = "${a.periodNameOdia} • ${a.lifespanOdia}"
        binding.tvWriterBName.text = b.nameOdia
        binding.tvWriterBPeriod.text = "${b.periodNameOdia} • ${b.lifespanOdia}"

        val container = binding.compareTableContainer
        container.removeAllViews()

        if (a.id == b.id) {
            AcademicSectionInflater.addSectionBlock(
                container,
                "ସୂଚନା",
                "ଦୁଇଟି ଭିନ୍ନ ସାହିତ୍ୟିକ ଚୟନ କଲେ ତୁଳନା ଅଧିକ ସ୍ପଷ୍ଟ ହେବ। ଉପରେ ‘ଚୟନ’ ବଟନ୍‌ରୁ ଅନ୍ୟ ଜଣେ ସାହିତ୍ୟିକ ବାଛନ୍ତୁ।"
            )
        }

        val rows = listOf(
            "ସାହିତ୍ୟ ଯୁଗ" to ("${a.nameOdia}: ${a.periodNameOdia}\n${b.nameOdia}: ${b.periodNameOdia}"),
            "ଜୀବନକାଳ" to ("${a.nameOdia}: ${a.lifespanOdia}\n${b.nameOdia}: ${b.lifespanOdia}"),
            "ସାହିତ୍ୟିକ ଉପାଧି" to ("${a.nameOdia}: ${a.literaryTitle}\n${b.nameOdia}: ${b.literaryTitle}"),
            "ପ୍ରଧାନ ସାହିତ୍ୟ ବିଭାଗ" to ("${a.nameOdia}: ${a.primaryGenres}\n${b.nameOdia}: ${b.primaryGenres}"),
            "ପ୍ରଥମ କୃତି" to ("${a.nameOdia}: ${a.firstWork}\n${b.nameOdia}: ${b.firstWork}"),
            "ପ୍ରମୁଖ କୃତି" to ("${a.nameOdia}: ${a.majorWorksSummary}\n\n${b.nameOdia}: ${b.majorWorksSummary}"),
            "ସାହିତ୍ୟ ଦର୍ଶନ" to ("${a.nameOdia}: ${a.literaryPhilosophy}\n\n${b.nameOdia}: ${b.literaryPhilosophy}"),
            "ପୁରସ୍କାର ଓ ସମ୍ମାନ" to ("${a.nameOdia}: ${a.awardsSummary}\n\n${b.nameOdia}: ${b.awardsSummary}"),
            "ମୌଳିକ ଅବଦାନ" to ("${a.nameOdia}: ${a.contributionDetailedText}\n\n${b.nameOdia}: ${b.contributionDetailedText}")
        )
        rows.forEach { (heading, body) ->
            AcademicSectionInflater.addSectionBlock(container, heading, body)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
