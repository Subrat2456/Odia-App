package com.subrat.odiasahityayuga.ui.tools

import android.app.AlertDialog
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
import com.example.databinding.FragmentStudyPlannerBinding
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.StudyGoalEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class StudyPlannerFragment : Fragment() {

    private var _binding: FragmentStudyPlannerBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudyPlannerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.fabAddGoal.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf("entryType" to AddEntryFragment.TYPE_STUDY_GOAL)
            )
        }

        val adapter = AcademicCardAdapter(
            onClick = { card ->
                val g = card.payload as? StudyGoalEntity ?: return@AcademicCardAdapter
                vm.saveStudyGoal(g.copy(isCompleted = !g.isCompleted))
            },
            onLongClick = { card ->
                val g = card.payload as? StudyGoalEntity ?: return@AcademicCardAdapter
                AlertDialog.Builder(requireContext())
                    .setTitle("ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ ହଟାଇବେ?")
                    .setMessage("‘${g.title}’ କୁ ବିଲୋପ କରିବେ କି?")
                    .setPositiveButton("ବିଲୋପ") { _, _ -> vm.deleteStudyGoal(g) }
                    .setNegativeButton("ବାତିଲ୍", null)
                    .show()
            }
        )
        binding.rvStudyGoals.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStudyGoals.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allStudyGoals.collect { list ->
                    val completed = list.count { it.isCompleted }
                    val pct = if (list.isNotEmpty()) (completed * 100) / list.size else 0
                    binding.progressPlanner.setProgressCompat(pct, true)
                    binding.tvPlannerProgressLabel.text =
                        "ଅଧ୍ୟୟନ ପ୍ରଗତି: ${AcademicUtils.toOdiaDigits(pct)}% (${AcademicUtils.toOdiaDigits(completed)} / ${AcademicUtils.toOdiaDigits(list.size)} ସମ୍ପୂର୍ଣ୍ଣ)"
                    binding.tvEmptyGoals.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE

                    adapter.submitList(list.map { g ->
                        AcademicCardModel(
                            id = "goal_${g.id}",
                            badgePrimary = if (g.isCompleted) "ସମ୍ପୂର୍ଣ୍ଣ ✓" else "ବାକି ଅଛି",
                            badgeSecondary = g.targetExam,
                            title = g.title,
                            subtitle = "ଲକ୍ଷ୍ୟ ତାରିଖ: ${g.targetDateLabel}",
                            body = "${g.subjectsSummary}\n(ସମ୍ପୂର୍ଣ୍ଣ ଚିହ୍ନିତ କରିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ • ହଟାଇବାକୁ ଚାପି ଧରନ୍ତୁ)",
                            payload = g
                        )
                    })
                }
            }
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
