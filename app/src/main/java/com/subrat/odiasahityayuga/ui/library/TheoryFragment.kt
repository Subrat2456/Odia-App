package com.subrat.odiasahityayuga.ui.library

import android.app.AlertDialog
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
import com.subrat.odiasahityayuga.data.entities.LiteraryTheoryEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class TheoryFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allTheories: List<LiteraryTheoryEntity> = emptyList()
    private var selectedCat = "ALL"
    private var query = ""
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_theory)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ତତ୍ତ୍ୱ, ପ୍ରବକ୍ତା ବା ବିଷୟ ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ତତ୍ତ୍ୱ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_THEORY,
                    "prefillTitle" to query.trim(),
                    "nextOrder" to (allTheories.size + 1)
                )
            )
        }

        setupChips()

        adapter = AcademicCardAdapter(onClick = { card ->
            val t = card.payload as? LiteraryTheoryEntity ?: return@AcademicCardAdapter
            val body = buildString {
                append("ପ୍ରବକ୍ତା: ${t.theoristName} (${t.eraOrPeriod})\n\n")
                append("ବିସ୍ତୃତ ଆଲୋଚନା:\n${t.detailedExplanation}\n\n")
                append("ଓଡ଼ିଆ ସାହିତ୍ୟରେ ପ୍ରୟୋଗ ଓ ଉଦାହରଣ:\n${t.odiaExamples}\n\n")
                append("ସମାଲୋଚନାତ୍ମକ ପ୍ରାସଙ୍ଗିକତା:\n${t.criticalRelevance}\n\n")
                append("ସନ୍ଦର୍ଭ: ${t.referencesText}")
            }
            AlertDialog.Builder(requireContext())
                .setTitle(t.titleOdia)
                .setMessage(body)
                .setPositiveButton("ବନ୍ଦ କରନ୍ତୁ", null)
                .show()
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allTheories.collect { list ->
                    allTheories = list
                    applyFilter()
                }
            }
        }
    }

    private fun setupChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        val cats = listOf(
            "ALL" to "ସମସ୍ତ",
            "BHASHATATWA" to "ଓଡ଼ିଆ ଭାଷାତତ୍ତ୍ୱ",
            "KAVYATATWA" to "କାବ୍ୟତତ୍ତ୍ୱ",
            "PRACHYA" to "ପ୍ରାଚ୍ୟ ତତ୍ତ୍ୱ",
            "PASCHATYA" to "ପାଶ୍ଚାତ୍ୟ ତତ୍ତ୍ୱ",
            "RESEARCH_METHODOLOGY" to "ଗବେଷଣା ପଦ୍ଧତି"
        )
        binding.chipGroupFilters.removeAllViews()
        cats.forEachIndexed { idx, (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    selectedCat = key
                    applyFilter()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filtered = allTheories.filter { t ->
            val catOk = selectedCat == "ALL" || t.moduleCategory == selectedCat
            val qOk = q.isBlank() ||
                t.titleOdia.lowercase().contains(q) ||
                t.titleEnglish.lowercase().contains(q) ||
                t.theoristName.lowercase().contains(q) ||
                t.summaryOdia.lowercase().contains(q)
            catOk && qOk
        }
        adapter.submitList(filtered.map { t ->
            AcademicCardModel(
                id = t.id,
                badgePrimary = t.moduleLabelOdia,
                badgeSecondary = t.theoristName,
                title = t.titleOdia,
                subtitle = "${t.titleEnglish} • ${t.eraOrPeriod}",
                body = t.summaryOdia,
                payload = t
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ତତ୍ତ୍ୱ ପ୍ରବନ୍ଧ"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
