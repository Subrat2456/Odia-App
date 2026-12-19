package com.subrat.odiasahityayuga.ui.periods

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
import com.subrat.odiasahityayuga.adapters.PeriodListAdapter
import com.subrat.odiasahityayuga.data.entities.LiteraryPeriodEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class TimelineFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allPeriods: List<LiteraryPeriodEntity> = emptyList()
    private var selectedCategory = "ALL"
    private var query = ""
    private lateinit var adapter: PeriodListAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_timeline)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ସାହିତ୍ୟ ଯୁଗ ବା ଧାରା ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ଯୁଗ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_PERIOD,
                    "prefillTitle" to query.trim(),
                    "nextOrder" to (allPeriods.size + 1)
                )
            )
        }

        setupCategoryChips()

        adapter = PeriodListAdapter { period ->
            findNavController().navigate(
                R.id.periodDetailFragment,
                bundleOf("periodId" to period.id)
            )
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
                    vm.repository.allPeriods.collect { list ->
                        allPeriods = list
                        applyFilter()
                    }
                }
            }
        }
    }

    private fun setupCategoryChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        val filters = listOf(
            "ALL" to "ସମସ୍ତ (୩୦)",
            "HISTORICAL_ERA" to "ଐତିହାସିକ ଯୁଗ",
            "LITERARY_MOVEMENT" to "ସାହିତ୍ୟିକ ଆନ୍ଦୋଳନ",
            "GENRE_THEMATIC" to "ବିଭାଗ ଓ ବିଷୟଧାରା"
        )
        binding.chipGroupFilters.removeAllViews()
        filters.forEachIndexed { idx, (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    selectedCategory = key
                    applyFilter()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filtered = allPeriods.filter { p ->
            val catOk = selectedCategory == "ALL" || p.categoryType == selectedCategory
            val qOk = q.isBlank() ||
                p.nameOdia.lowercase().contains(q) ||
                p.nameEnglish.lowercase().contains(q) ||
                p.summaryOdia.lowercase().contains(q)
            catOk && qOk
        }
        adapter.submitList(filtered)
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ସାହିତ୍ୟ ଯୁଗ / ଧାରା"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
