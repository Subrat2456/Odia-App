package com.subrat.odiasahityayuga.ui.library

import android.app.AlertDialog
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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.R
import com.example.databinding.FragmentListScreenBinding
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.GrammarChapterEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class GrammarFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_grammar)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val adapter = AcademicCardAdapter(onClick = { card ->
            val ch = card.payload as? GrammarChapterEntity ?: return@AcademicCardAdapter
            val exercises = AcademicUtils.parseGrammarExercises(ch.exercisesJson)
            val exText = if (exercises.isNotEmpty()) {
                "\n\nଅଭ୍ୟାସ ପ୍ରଶ୍ନୋତ୍ତର:\n" + exercises.mapIndexed { idx, ex ->
                    "${AcademicUtils.toOdiaDigits(idx + 1)}. ପ୍ରଶ୍ନ: ${ex.question}\nଉତ୍ତର: ${ex.answer}\nବ୍ୟାଖ୍ୟା: ${ex.explanation}"
                }.joinToString("\n\n")
            } else ""

            val msg = "ସଂଜ୍ଞା:\n${ch.definitionOdia}\n\nନିୟମାବଳୀ:\n${ch.rulesOdia}\n\nଉଦାହରଣ:\n${ch.examplesOdia}$exText"
            AlertDialog.Builder(requireContext())
                .setTitle("${ch.titleOdia} (${ch.titleEnglish})")
                .setMessage(msg)
                .setPositiveButton("ବନ୍ଦ କରନ୍ତୁ", null)
                .show()
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allGrammarChapters.collect { list ->
                    adapter.submitList(list.map { ch ->
                        AcademicCardModel(
                            id = ch.id,
                            badgePrimary = "ଅଧ୍ୟାୟ ${AcademicUtils.toOdiaDigits(ch.chapterOrder)}",
                            badgeSecondary = ch.categoryOdia,
                            title = ch.titleOdia,
                            subtitle = ch.titleEnglish,
                            body = "${ch.definitionOdia}\n\nଉଦାହରଣ: ${ch.examplesOdia}",
                            payload = ch
                        )
                    })
                    binding.tvListCountMeta.visibility = View.VISIBLE
                    binding.tvListCountMeta.text =
                        "ମୋଟ ${AcademicUtils.toOdiaDigits(list.size)} ଟି ବ୍ୟାକରଣ ଅଧ୍ୟାୟ (ସମ୍ପୂର୍ଣ୍ଣ ନିୟମ ଓ ଅଭ୍ୟାସ ପାଇଁ କ୍ଲିକ୍ କରନ୍ତୁ)"
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
