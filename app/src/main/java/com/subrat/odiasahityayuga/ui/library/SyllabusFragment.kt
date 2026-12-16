package com.subrat.odiasahityayuga.ui.library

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.R
import com.example.databinding.FragmentListScreenBinding
import com.google.android.material.chip.Chip
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.SyllabusEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class SyllabusFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allSyllabi: List<SyllabusEntity> = emptyList()
    private var selectedLevel = "ALL"
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_syllabus)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        setupChips()

        adapter = AcademicCardAdapter(onClick = { card ->
            val syl = card.payload as? SyllabusEntity ?: return@AcademicCardAdapter
            val firstWriter = syl.linkedWriterIds.split(",").map { it.trim() }.firstOrNull { it.isNotBlank() }
            if (firstWriter != null) {
                findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to firstWriter))
            } else {
                findNavController().navigate(R.id.timelineFragment)
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allSyllabi.collect { list ->
                    allSyllabi = list
                    applyFilter()
                }
            }
        }
    }

    private fun setupChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        val levels = listOf(
            "ALL" to "ସମସ୍ତ",
            "PLUS2" to "+୨ CHSE",
            "BA" to "+୩ / BA",
            "MA" to "MA / PG",
            "BED" to "B.Ed",
            "UGC_NET" to "UGC NET"
        )
        binding.chipGroupFilters.removeAllViews()
        levels.forEachIndexed { idx, (code, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = idx == 0
                setOnClickListener {
                    selectedLevel = code
                    applyFilter()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun applyFilter() {
        val filtered = allSyllabi.filter { selectedLevel == "ALL" || it.levelCode == selectedLevel }
        adapter.submitList(filtered.map { s ->
            AcademicCardModel(
                id = s.id,
                badgePrimary = s.levelLabelOdia,
                badgeSecondary = s.syllabusVersion,
                title = s.unitTitle,
                subtitle = "${s.universityName} • ${s.semesterOrPaper}",
                body = "${s.chaptersSummary}\n\n(ଅଧ୍ୟୟନ ଆରମ୍ଭ କରିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ)",
                payload = s
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ପାଠ୍ୟକ୍ରମ ଏକକ"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
