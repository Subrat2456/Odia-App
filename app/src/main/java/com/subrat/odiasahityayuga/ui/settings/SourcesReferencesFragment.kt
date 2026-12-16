package com.subrat.odiasahityayuga.ui.settings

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
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class SourcesReferencesFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_sources)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val adapter = AcademicCardAdapter(onClick = {})
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allReferences.collect { list ->
                    adapter.submitList(list.map { ref ->
                        AcademicCardModel(
                            id = ref.id,
                            badgePrimary = ref.categoryOdia,
                            badgeSecondary = "ଯାଞ୍ଚ: ${ref.verificationDate}",
                            title = ref.title,
                            subtitle = "ଲେଖକ / ସଂସ୍ଥା: ${ref.author}",
                            body = "ପ୍ରକାଶକ: ${ref.publisher} (${ref.editionAndYear})\nଅଭିଲେଖ: ${ref.urlOrArchive}"
                        )
                    })
                    binding.tvListCountMeta.visibility = View.VISIBLE
                    binding.tvListCountMeta.text =
                        "ମୋଟ ${AcademicUtils.toOdiaDigits(list.size)} ଟି ପ୍ରାମାଣିକ ଗ୍ରନ୍ଥ ଓ ଅଭିଲେଖ"
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
