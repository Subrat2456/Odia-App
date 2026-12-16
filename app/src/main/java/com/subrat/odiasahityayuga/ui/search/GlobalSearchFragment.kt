package com.subrat.odiasahityayuga.ui.search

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
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class GlobalSearchFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_global_search)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = getString(R.string.search_hint_global)

        val adapter = AcademicCardAdapter(onClick = { card ->
            when (val p = card.payload) {
                is WriterEntity -> findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to p.id))
                is LiteraryPeriodEntity -> findNavController().navigate(R.id.periodDetailFragment, bundleOf("periodId" to p.id))
                is LiteraryWorkEntity -> findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to p.id))
                is DictionaryWordEntity -> findNavController().navigate(R.id.dictionaryFragment, bundleOf("initialQuery" to p.wordOdia))
                is AwardRecipientEntity -> {
                    val wid = p.linkedWriterId
                    if (!wid.isNullOrBlank()) {
                        findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to wid))
                    } else {
                        findNavController().navigate(R.id.awardsFragment)
                    }
                }
                is QuestionEntity -> findNavController().navigate(R.id.pyqBankFragment)
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.etSearch.doAfterTextChanged {
            vm.runGlobalSearch(it?.toString().orEmpty())
        }
        val initial = arguments?.getString("initialQuery").orEmpty()
        if (initial.isNotBlank()) {
            binding.etSearch.setText(initial)
        } else {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = "ଓଡ଼ିଆ ବା ଇଂରାଜୀରେ ଅତିକମ୍‌ରେ ୨ ଅକ୍ଷର ଲେଖି ଖୋଜନ୍ତୁ (ଉଦା: ରାଧାନାଥ, Radhanath, ଚିଲିକା, ସାରଳା, ଜ୍ଞାନପୀଠ)…"
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.searchResult.collect { res ->
                    val cards = mutableListOf<AcademicCardModel>()
                    res.writers.forEach { w ->
                        cards.add(AcademicCardModel("w_${w.id}", "ସାହିତ୍ୟିକ", w.periodNameOdia, w.nameOdia, "${w.nameEnglish} • ${w.lifespanOdia}", w.majorWorksSummary, w))
                    }
                    res.periods.forEach { p ->
                        cards.add(AcademicCardModel("p_${p.id}", "ସାହିତ୍ୟ ଯୁଗ", p.timeRangeOdia, p.nameOdia, p.nameEnglish, p.summaryOdia, p))
                    }
                    res.works.forEach { wk ->
                        cards.add(AcademicCardModel("wk_${wk.id}", "ସାହିତ୍ୟ କୃତି", wk.genreOdia, wk.titleOdia, "${wk.writerNameOdia} • ${wk.publicationYear}", wk.introduction, wk))
                    }
                    res.words.forEach { wd ->
                        cards.add(AcademicCardModel("wd_${wd.id}", "ଅଭିଧାନ ଶବ୍ଦ", wd.partOfSpeech, wd.wordOdia, wd.transliteration, wd.simpleMeaning, wd))
                    }
                    res.recipients.forEach { r ->
                        cards.add(AcademicCardModel("r_${r.id}", "ପୁରସ୍କାର ବିଜେତା", AcademicUtils.toOdiaDigits(r.awardYear), r.recipientNameOdia, r.awardedWorkOdia, "", r))
                    }
                    res.questions.forEach { q ->
                        cards.add(AcademicCardModel("q_${q.id}", "ପ୍ରଶ୍ନୋତ୍ତର", q.examName, q.questionText, q.subjectTagOdia, "", q))
                    }
                    adapter.submitList(cards)
                    val qLen = binding.etSearch.text?.toString()?.trim()?.length ?: 0
                    if (qLen >= 2) {
                        binding.tvListCountMeta.visibility = View.VISIBLE
                        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(cards.size)} ଟି ଫଳାଫଳ ମିଳିଲା"
                        binding.tvEmptyState.text = getString(R.string.empty_results)
                        binding.tvEmptyState.visibility = if (cards.isEmpty()) View.VISIBLE else View.GONE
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
