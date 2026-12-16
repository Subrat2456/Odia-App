package com.subrat.odiasahityayuga.ui.writers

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
import com.subrat.odiasahityayuga.data.entities.LiteraryPeriodEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryDialogs
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class WritersListFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allWriters: List<WriterEntity> = emptyList()
    private var cachedPeriods: List<LiteraryPeriodEntity> = emptyList()
    private var eraFilter = "ALL"
    private var sortByAlpha = false
    private var query = ""
    private lateinit var adapter: WriterListAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val periodArg = arguments?.getString("periodId").orEmpty()
        binding.toolbar.title = getString(R.string.title_writers)
        if (periodArg.isNotBlank()) {
            binding.toolbar.setNavigationIcon(R.drawable.ic_back)
            binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ସାହିତ୍ୟିକଙ୍କ ନାମ ବା କୃତି ଖୋଜନ୍ତୁ (Odia / English)..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ସାହିତ୍ୟିକ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            AddEntryDialogs.showAddWriterDialog(
                context = requireContext(),
                vm = vm,
                periods = cachedPeriods,
                prefillName = query.trim()
            )
        }

        setupChips()

        adapter = WriterListAdapter { writer ->
            findNavController().navigate(
                R.id.writerProfileFragment,
                bundleOf("writerId" to writer.id)
            )
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.repository.allPeriods.collect { cachedPeriods = it } }
                launch {
                    val flow = if (periodArg.isNotBlank()) {
                        vm.repository.getWritersByPeriod(periodArg)
                    } else {
                        vm.repository.writersChronological
                    }
                    flow.collect { list ->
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
            "WOMEN" to "ନାରୀ ସାହିତ୍ୟିକ",
            "SORT_ALPHA" to "ଅ-କ୍ଷ କ୍ରମ"
        )
        binding.chipGroupFilters.removeAllViews()
        options.forEachIndexed { idx, (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    if (key == "SORT_ALPHA") {
                        sortByAlpha = !sortByAlpha
                    } else {
                        eraFilter = key
                    }
                    applyFilter()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        var list = allWriters.filter { w ->
            val filterOk = when (eraFilter) {
                "ALL" -> true
                "WOMEN" -> w.genderCategory.contains("ମହିଳା") || w.genderCategory.contains("ନାରୀ")
                else -> w.eraGroup.equals(eraFilter, ignoreCase = true)
            }
            val qOk = q.isBlank() ||
                w.nameOdia.lowercase().contains(q) ||
                w.nameEnglish.lowercase().contains(q) ||
                w.transliterationKeywords.lowercase().contains(q) ||
                w.majorWorksSummary.lowercase().contains(q) ||
                w.periodNameOdia.lowercase().contains(q)
            filterOk && qOk
        }
        if (sortByAlpha) {
            list = list.sortedBy { it.nameOdia }
        }
        adapter.submitList(list)
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text =
            "ମୋଟ ${AcademicUtils.toOdiaDigits(list.size)} ଜଣ ସ୍ୱତନ୍ତ୍ର ସାହିତ୍ୟିକ (ପ୍ରତ୍ୟେକଙ୍କ ପାଇଁ ପୃଥକ୍ ପ୍ରବନ୍ଧ)"
        binding.tvEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
