package com.subrat.odiasahityayuga.ui.exam

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentExamHubBinding
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class ExamHubFragment : Fragment() {

    private var _binding: FragmentExamHubBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentExamHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnStartMockTest.setOnClickListener {
            findNavController().navigate(R.id.mockTestFragment)
        }
        binding.cardPracticeQuiz.setOnClickListener {
            findNavController().navigate(R.id.quizFragment)
        }
        binding.cardPyqAndDescriptive.setOnClickListener {
            findNavController().navigate(R.id.pyqBankFragment)
        }
        binding.cardSyllabusHub.setOnClickListener {
            findNavController().navigate(R.id.syllabusFragment)
        }
        binding.cardResultsAnalytics.setOnClickListener {
            findNavController().navigate(R.id.resultsAnalyticsFragment)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allExamResults.collect { results ->
                    if (results.isNotEmpty()) {
                        val latest = results.first()
                        binding.tvExamRecentStats.text =
                            "ମୋଟ ପରୀକ୍ଷା: ${AcademicUtils.toOdiaDigits(results.size)} • ଶେଷ ଫଳାଫଳ: ${AcademicUtils.toOdiaDigits(latest.score)}/${AcademicUtils.toOdiaDigits(latest.maxScore)} (${AcademicUtils.toOdiaDigits(latest.accuracyPercent.toInt())}%)"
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
