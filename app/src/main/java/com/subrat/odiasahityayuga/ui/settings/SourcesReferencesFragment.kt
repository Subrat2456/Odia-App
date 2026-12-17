package com.subrat.odiasahityayuga.ui.settings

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
import com.subrat.odiasahityayuga.data.entities.ReferenceSourceEntity
import com.subrat.odiasahityayuga.ui.common.AcademicDetailFragment
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class SourcesReferencesFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allRefs: List<ReferenceSourceEntity> = emptyList()
    private var query = ""
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_sources)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ସନ୍ଦର୍ଭ ଗ୍ରନ୍ଥ, ଲେଖକ ବା ପ୍ରକାଶକ ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ସନ୍ଦର୍ଭ"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            findNavController().navigate(
                R.id.addEntryFragment,
                bundleOf(
                    "entryType" to AddEntryFragment.TYPE_REFERENCE,
                    "prefillTitle" to query.trim()
                )
            )
        }

        adapter = AcademicCardAdapter(onClick = { card ->
            val ref = card.payload as? ReferenceSourceEntity ?: return@AcademicCardAdapter
            findNavController().navigate(
                R.id.academicDetailFragment,
                bundleOf(
                    "detailType" to AcademicDetailFragment.TYPE_REFERENCE,
                    "itemId" to ref.id
                )
            )
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allReferences.collect { list ->
                    allRefs = list
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filtered = allRefs.filter { ref ->
            q.isBlank() ||
                ref.title.lowercase().contains(q) ||
                ref.author.lowercase().contains(q) ||
                ref.publisher.lowercase().contains(q) ||
                ref.categoryOdia.lowercase().contains(q)
        }
        adapter.submitList(filtered.map { ref ->
            AcademicCardModel(
                id = ref.id,
                badgePrimary = ref.categoryOdia,
                badgeSecondary = "ଯାଞ୍ଚ: ${ref.verificationDate}",
                title = ref.title,
                subtitle = "ଲେଖକ / ସଂସ୍ଥା: ${ref.author}",
                body = "ପ୍ରକାଶକ: ${ref.publisher} (${ref.editionAndYear})\nଅଭିଲେଖ: ${ref.urlOrArchive}",
                payload = ref
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text =
            "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ପ୍ରାମାଣିକ ଗ୍ରନ୍ଥ ଓ ଅଭିଲେଖ"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
