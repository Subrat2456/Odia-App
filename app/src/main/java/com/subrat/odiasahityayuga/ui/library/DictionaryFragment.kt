package com.subrat.odiasahityayuga.ui.library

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
import com.subrat.odiasahityayuga.data.entities.DictionaryWordEntity
import com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class DictionaryFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allWords: List<DictionaryWordEntity> = emptyList()
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_dictionary)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ଓଡ଼ିଆ ଶବ୍ଦ ବା ଇଂରାଜୀ ଉଚ୍ଚାରଣ ଖୋଜନ୍ତୁ..."
        val initQ = arguments?.getString("initialQuery").orEmpty()
        if (initQ.isNotBlank()) binding.etSearch.setText(initQ)

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ଶବ୍ଦ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_DICTIONARY,
                    "prefillTitle" to binding.etSearch.text?.toString()?.trim().orEmpty()
                )
            )
        }

        adapter = AcademicCardAdapter(onClick = { card ->
            val word = card.payload as? DictionaryWordEntity ?: return@AcademicCardAdapter
            findNavController().navigate(
                R.id.academicDetailFragment,
                bundleOf(
                    "detailType" to AcademicDetailFragment.TYPE_DICTIONARY,
                    "itemId" to word.id
                )
            )
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.etSearch.doAfterTextChanged {
            filter(it?.toString().orEmpty())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allDictionaryWords.collect { list ->
                    allWords = list
                    filter(binding.etSearch.text?.toString().orEmpty())
                }
            }
        }
    }

    private fun filter(raw: String) {
        val q = AcademicUtils.normalizeSearchQuery(raw).lowercase()
        val filtered = allWords.filter { w ->
            q.isBlank() ||
                w.wordOdia.lowercase().contains(q) ||
                w.transliteration.lowercase().contains(q) ||
                w.simpleMeaning.lowercase().contains(q) ||
                w.synonyms.lowercase().contains(q)
        }
        adapter.submitList(filtered.map { w ->
            AcademicCardModel(
                id = w.id,
                badgePrimary = w.partOfSpeech,
                badgeSecondary = w.transliteration,
                title = w.wordOdia,
                subtitle = w.simpleMeaning,
                body = "ସାହିତ୍ୟିକ ପ୍ରୟୋଗ: ${w.literaryUsage}",
                payload = w
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ଶବ୍ଦ"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
