package com.subrat.odiasahityayuga.ui.common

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
import com.subrat.odiasahityayuga.adapters.WriterListAdapter
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class WriterPickerFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allWriters: List<WriterEntity> = emptyList()
    private var eraFilter = "ALL"
    private var query = ""
    private var targetSlot = "A"
    private var selectedWriterId = ""
    private lateinit var adapter: WriterListAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        targetSlot = arguments?.getString("targetSlot").orEmpty().ifBlank { "A" }
        selectedWriterId = arguments?.getString("selectedWriterId").orEmpty()
        val title = arguments?.getString("title").orEmpty().ifBlank {
            if (targetSlot == "A") "ପ୍ରଥମ ସାହିତ୍ୟିକ ଚୟନ" else "ଦ୍ୱିତୀୟ ସାହିତ୍ୟିକ ଚୟନ"
        }

        binding.toolbar.title = title
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ସାହିତ୍ୟିକ, ଉପାଧି, ଯୁଗ ବା କୃତି ଖୋଜନ୍ତୁ (Odia / English)..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        setupChips()

        adapter = WriterListAdapter { writer ->
            parentFragmentManager.setFragmentResult(
                RESULT_KEY,
                bundleOf(
                    "targetSlot" to targetSlot,
                    "writerId" to writer.id
                )
            )
            findNavController().navigateUp()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.readerSettings.collect { settings ->
                        if (adapter.showEnglishSubtitles != settings.showEnglishSubtitles) {
                            adapter.showEnglishSubtitles = settings.showEnglishSubtitles
                            adapter.notifyDataSetChanged()
                        }
                    }
                }
                launch {
                    vm.repository.writersChronological.collect { list ->
                        allWriters = list
                        applyFilter()
                    }
                }
            }
        }
    }

    private fun setupChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        val options = listOf(
            "ALL" to "ସମସ୍ତ",
            "ANCIENT" to "ପ୍ରାଚୀନ",
            "MEDIEVAL" to "ମଧ୍ୟଯୁଗୀୟ",
            "MODERN" to "ଆଧୁନିକ",
            "CONTEMPORARY" to "ସମକାଳୀନ",
            "WOMEN" to "ମହିଳା",
            "JNANPITH" to "ଜ୍ଞାନପୀଠ"
        )
        binding.chipGroupFilters.removeAllViews()
        options.forEachIndexed { idx, (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    eraFilter = key
                    applyFilter()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filtered = allWriters.filter { w ->
            val eraOk = when (eraFilter) {
                "ALL" -> true
                "WOMEN" -> w.genderCategory.contains("ମହିଳା") || w.primaryGenres.contains("ମହିଳା")
                "JNANPITH" -> w.awardsSummary.contains("ଜ୍ଞାନପୀଠ")
                else -> w.eraGroup.equals(eraFilter, ignoreCase = true)
            }
            val qOk = q.isBlank() ||
                w.nameOdia.lowercase().contains(q) ||
                w.nameEnglish.lowercase().contains(q) ||
                w.transliterationKeywords.lowercase().contains(q) ||
                w.literaryTitle.lowercase().contains(q) ||
                w.periodNameOdia.lowercase().contains(q) ||
                w.majorWorksSummary.lowercase().contains(q)
            eraOk && qOk
        }.sortedByDescending { it.id == selectedWriterId }

        adapter.submitList(filtered)
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text =
            "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଜଣ ସାହିତ୍ୟିକ • ଚୟନ କରିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val RESULT_KEY = "writer_picker_result"
    }
}
