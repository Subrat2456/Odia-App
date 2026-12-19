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
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class WritersListFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allWriters: List<WriterEntity> = emptyList()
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
        binding.tilSearch.hint = "ସାହିତ୍ୟିକ, ଉପାଧି, ବିଭାଗ ବା କୃତି ଖୋଜନ୍ତୁ (Odia / English)..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.toolbar.menu.clear()
        binding.toolbar.menu.add(0, 1001, 0, "ଅ-କ୍ଷ କ୍ରମ").apply {
            setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == 1001) {
                sortByAlpha = !sortByAlpha
                item.title = if (sortByAlpha) "ସମୟକ୍ରମ" else "ଅ-କ୍ଷ କ୍ରମ"
                applyFilter()
                true
            } else {
                false
            }
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ସାହିତ୍ୟିକ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_WRITER,
                    "prefillTitle" to query.trim(),
                    "prefillId" to periodArg
                )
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
                launch {
                    vm.readerSettings.collect { settings ->
                        if (adapter.showEnglishSubtitles != settings.showEnglishSubtitles) {
                            adapter.showEnglishSubtitles = settings.showEnglishSubtitles
                            adapter.notifyDataSetChanged()
                        }
                    }
                }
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
            "ANCIENT" to "ପ୍ରାଚୀନ / ଚର୍ଯ୍ୟା",
            "MEDIEVAL" to "ମଧ୍ୟଯୁଗୀୟ",
            "MODERN" to "ଆଧୁନିକ",
            "CONTEMPORARY" to "ସମକାଳୀନ",
            "WOMEN" to "ମହିଳା ସାହିତ୍ୟିକ",
            "TITLES" to "ଉପାଧି ପ୍ରାପ୍ତ",
            "JNANPITH" to "ଜ୍ଞାନପୀଠ ବିଜେତା",
            "GENRE:ଉପନ୍ୟାସ" to "ଔପନ୍ୟାସିକ",
            "GENRE:କ୍ଷୁଦ୍ରଗଳ୍ପ" to "ଗାଳ୍ପିକ",
            "GENRE:ନାଟକ" to "ନାଟ୍ୟକାର",
            "GENRE:ପ୍ରବନ୍ଧ" to "ପ୍ରାବନ୍ଧିକ",
            "GENRE:ସମାଲୋଚନା" to "ସମାଲୋଚକ ଓ ଇତିହାସକାର",
            "GENRE:ଭାଷାତତ୍ତ୍ୱ" to "ଭାଷାବିତ୍ ଓ ବ୍ୟାକରଣ",
            "GENRE:ଅଭିଧାନ" to "ଅଭିଧାନ ପ୍ରଣେତା",
            "GENRE:ଶିଶୁ ସାହିତ୍ୟ" to "ଶିଶୁ ସାହିତ୍ୟିକ",
            "GENRE:ବିଜ୍ଞାନ ସାହିତ୍ୟ" to "ବିଜ୍ଞାନ ସାହିତ୍ୟିକ",
            "GENRE:ହାସ୍ୟ-ବ୍ୟଙ୍ଗ" to "ହାସ୍ୟ ଓ ବ୍ୟଙ୍ଗ",
            "GENRE:ଆତ୍ମଜୀବନୀ" to "ଆତ୍ମଜୀବନୀ",
            "GENRE:ଜୀବନୀ" to "ଜୀବନୀ",
            "GENRE:ଭ୍ରମଣ ସାହିତ୍ୟ" to "ଭ୍ରମଣ ସାହିତ୍ୟ",
            "GENRE:ଲୋକସାହିତ୍ୟ" to "ଲୋକସାହିତ୍ୟ ଗବେଷକ",
            "GENRE:ଅନୁବାଦ" to "ଅନୁବାଦକ",
            "GENRE:ଦଳିତ ସାହିତ୍ୟ" to "ଦଳିତ ସାହିତ୍ୟିକ",
            "GENRE:ସାମ୍ବାଦିକତା" to "ସାମ୍ବାଦିକ ଓ ସମ୍ପାଦକ",
            "GENRE:ଗୀତିକବିତା" to "ଗୀତିକବି ଓ ଗୀତିକାର"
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
        var list = allWriters.filter { w ->
            val filterOk = when {
                eraFilter == "ALL" -> true
                eraFilter == "WOMEN" ->
                    w.genderCategory.contains("ମହିଳା") ||
                        w.genderCategory.contains("ନାରୀ") ||
                        w.primaryGenres.contains("ମହିଳା ସାହିତ୍ୟ")
                eraFilter == "TITLES" ->
                    w.literaryTitle.isNotBlank() && w.literaryTitle != "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
                eraFilter == "JNANPITH" ->
                    w.awardsSummary.contains("ଜ୍ଞାନପୀଠ")
                eraFilter.startsWith("GENRE:") -> {
                    val g = eraFilter.removePrefix("GENRE:")
                    when (g) {
                        "ଜୀବନୀ" -> w.primaryGenres.split(",").any { it.trim() == "ଜୀବନୀ" }
                        "ପ୍ରବନ୍ଧ" -> w.primaryGenres.contains("ପ୍ରବନ୍ଧ") || w.primaryGenres.contains("ରମ୍ୟରଚନା")
                        "ସମାଲୋଚନା" -> w.primaryGenres.contains("ସମାଲୋଚନା") || w.primaryGenres.contains("ସାହିତ୍ୟ ଇତିହାସ")
                        "ଭାଷାତତ୍ତ୍ୱ" -> w.primaryGenres.contains("ଭାଷାତତ୍ତ୍ୱ") || w.primaryGenres.contains("ବ୍ୟାକରଣ")
                        "ଗୀତିକବିତା" -> w.primaryGenres.contains("ଗୀତିକବିତା") || w.primaryGenres.contains("ପଦାବଳୀ") || w.primaryGenres.contains("ଭଜନ")
                        else -> w.primaryGenres.contains(g)
                    }
                }
                else -> w.eraGroup.equals(eraFilter, ignoreCase = true)
            }
            val qOk = q.isBlank() ||
                w.nameOdia.lowercase().contains(q) ||
                w.nameEnglish.lowercase().contains(q) ||
                w.transliterationKeywords.lowercase().contains(q) ||
                w.literaryTitle.lowercase().contains(q) ||
                w.primaryGenres.lowercase().contains(q) ||
                w.awardsSummary.lowercase().contains(q) ||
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
