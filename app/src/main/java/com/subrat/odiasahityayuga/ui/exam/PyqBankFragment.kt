package com.subrat.odiasahityayuga.ui.exam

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
import com.subrat.odiasahityayuga.data.entities.QuestionEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class PyqBankFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allQuestions: List<QuestionEntity> = emptyList()
    private var filterKey = "ALL"
    private var query = ""
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = "PYQ ଓ ପ୍ରଶ୍ନୋତ୍ତର ଭଣ୍ଡାର"
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ପ୍ରଶ୍ନ, ବିଷୟ ବା ପରୀକ୍ଷା ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ପ୍ରଶ୍ନ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_QUESTION,
                    "prefillTitle" to query.trim()
                )
            )
        }

        setupChips()

        adapter = AcademicCardAdapter(onClick = { card ->
            val q = card.payload as? QuestionEntity ?: return@AcademicCardAdapter
            val body = if (q.questionFormat == "DESCRIPTIVE") {
                "ପ୍ରଶ୍ନ (${AcademicUtils.toOdiaDigits(q.marksWeight)} ନମ୍ବର):\n${q.questionText}\n\nଆଦର୍ଶ ଉତ୍ତର:\n${q.descriptiveAnswer}\n\nପରୀକ୍ଷା ଟିପ୍ପଣୀ:\n${q.explanation}\n\nସନ୍ଦର୍ଭ: ${q.sourceCitation}"
            } else {
                val opts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                val correct = opts.getOrElse(q.correctOptionIndex) { "" }
                "ପ୍ରଶ୍ନ:\n${q.questionText}\n\n(କ) ${q.optionA}\n(ଖ) ${q.optionB}\n(ଗ) ${q.optionC}\n(ଘ) ${q.optionD}\n\nସଠିକ୍ ଉତ୍ତର: $correct\n\nବ୍ୟାଖ୍ୟା:\n${q.explanation}\n\nସନ୍ଦର୍ଭ: ${q.sourceCitation}"
            }
            AlertDialog.Builder(requireContext())
                .setTitle("${q.examName} (${AcademicUtils.toOdiaDigits(q.examYear)})")
                .setMessage(body)
                .setPositiveButton("ଠିକ୍ ଅଛି", null)
                .show()
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allQuestions.collect { list ->
                    allQuestions = list
                    applyFilter()
                }
            }
        }
    }

    private fun setupChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        val filters = listOf(
            "ALL" to "ସମସ୍ତ",
            "PYQ" to "ପୂର୍ବବର୍ଷ (PYQ)",
            "DESCRIPTIVE" to "ଦୀର୍ଘ/ସଂକ୍ଷିପ୍ତ (1-20 Marks)",
            "MCQ" to "ବହୁବିକଳ୍ପ (MCQ)",
            "CHRONOLOGICAL" to "କାଳକ୍ରମ",
            "MATCHING" to "ସ୍ତମ୍ଭ ମିଳନ",
            "ASSERTION_REASON" to "ଉକ୍ତି-କାରଣ"
        )
        binding.chipGroupFilters.removeAllViews()
        filters.forEachIndexed { idx, (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    filterKey = key
                    applyFilter()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun applyFilter() {
        val qNorm = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filtered = allQuestions.filter { item ->
            val fOk = when (filterKey) {
                "ALL" -> true
                "PYQ" -> item.isOfficialPyq
                else -> item.questionFormat == filterKey
            }
            val qOk = qNorm.isBlank() ||
                item.questionText.lowercase().contains(qNorm) ||
                item.subjectTagOdia.lowercase().contains(qNorm) ||
                item.examName.lowercase().contains(qNorm)
            fOk && qOk
        }
        adapter.submitList(filtered.map { item ->
            AcademicCardModel(
                id = item.id,
                badgePrimary = item.subjectTagOdia,
                badgeSecondary = "${AcademicUtils.toOdiaDigits(item.marksWeight)} ନମ୍ବର • ${item.examName}",
                title = item.questionText,
                subtitle = if (item.questionFormat == "DESCRIPTIVE") "ଆଦର୍ଶ ଉତ୍ତର ଦେଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ" else "ଉତ୍ତର ଓ ବ୍ୟାଖ୍ୟା ଦେଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ",
                body = "",
                payload = item
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ପ୍ରଶ୍ନ"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
