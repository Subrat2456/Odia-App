package com.subrat.odiasahityayuga.ui.exam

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
import com.example.databinding.FragmentResultsBinding
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.ExaminationResultEntity
import com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class ResultsAnalyticsFragment : Fragment() {

    private var _binding: FragmentResultsBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentResultsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val adapter = AcademicCardAdapter(onClick = { card ->
            val r = card.payload as? ExaminationResultEntity ?: return@AcademicCardAdapter
            findNavController().navigate(
                R.id.academicDetailFragment,
                bundleOf(
                    "detailType" to AcademicDetailFragment.TYPE_EXAM_RESULT,
                    "numericId" to r.id
                )
            )
        })
        binding.rvResultsHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvResultsHistory.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allExamResults.collect { list ->
                    if (list.isEmpty()) {
                        binding.tvOverallAccuracy.text = "୦%"
                        binding.tvOverallSummary.text = "ଏପର୍ଯ୍ୟନ୍ତ କୌଣସି ପରୀକ୍ଷା ଦିଆଯାଇନାହିଁ।"
                        binding.tvNoResultsYet.visibility = View.VISIBLE
                        adapter.submitList(emptyList())
                    } else {
                        binding.tvNoResultsYet.visibility = View.GONE
                        val avgAcc = list.map { it.accuracyPercent.toDouble() }.average().toInt()
                        val totalMarks = list.sumOf { it.score }
                        val maxMarks = list.sumOf { it.maxScore }
                        binding.tvOverallAccuracy.text = "${AcademicUtils.toOdiaDigits(avgAcc)}%"
                        binding.tvOverallSummary.text =
                            "ମୋଟ ପରୀକ୍ଷା: ${AcademicUtils.toOdiaDigits(list.size)} • ମୋଟ ନମ୍ବର: ${AcademicUtils.toOdiaDigits(totalMarks)} / ${AcademicUtils.toOdiaDigits(maxMarks)}"

                        adapter.submitList(list.map { r ->
                            val mins = r.durationSeconds / 60
                            val secs = r.durationSeconds % 60
                            val skipped = (r.totalQuestions - r.attemptedCount).coerceAtLeast(0)
                            AcademicCardModel(
                                id = "res_${r.id}",
                                badgePrimary = r.examTitle,
                                badgeSecondary = "${AcademicUtils.toOdiaDigits(r.accuracyPercent.toInt())}% ସଠିକତା",
                                title = "ନମ୍ବର: ${AcademicUtils.toOdiaDigits(r.score)} / ${AcademicUtils.toOdiaDigits(r.maxScore)}",
                                subtitle = AcademicUtils.formatTimestamp(r.completedAt),
                                body = "ସଠିକ୍: ${AcademicUtils.toOdiaDigits(r.correctCount)} • ଭୁଲ୍: ${AcademicUtils.toOdiaDigits(r.incorrectCount)} • ଛଡ଼ାଯାଇଛି: ${AcademicUtils.toOdiaDigits(skipped)} • ସମୟ: ${AcademicUtils.toOdiaDigits(mins.toInt())} ମି. ${AcademicUtils.toOdiaDigits(secs.toInt())} ସେ.",
                                payload = r
                            )
                        })
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
