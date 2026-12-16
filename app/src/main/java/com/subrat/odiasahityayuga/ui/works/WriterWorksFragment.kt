package com.subrat.odiasahityayuga.ui.works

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
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class WriterWorksFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val writerId = arguments?.getString("writerId").orEmpty()
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.toolbar.title = "ସାହିତ୍ୟିକଙ୍କ କୃତି ସମୂହ"

        val adapter = AcademicCardAdapter(onClick = { card ->
            val workId = card.payload as? String
            if (!workId.isNullOrBlank()) {
                findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to workId))
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.repository.observeWriter(writerId).collect { w ->
                        if (w != null) {
                            binding.toolbar.title = "${w.nameOdia}ଙ୍କ କୃତି"
                        }
                    }
                }
                launch {
                    vm.repository.getWorksByWriter(writerId).collect { works ->
                        val items = works.map { wk ->
                            AcademicCardModel(
                                id = wk.id,
                                badgePrimary = wk.genreOdia,
                                badgeSecondary = if (wk.isPublicDomain) "ସାର୍ବଜନୀନ କ୍ଷେତ୍ର" else "ସମୀକ୍ଷା",
                                title = wk.titleOdia,
                                subtitle = "${wk.titleEnglish} • ପ୍ରକାଶନ: ${wk.publicationYear}",
                                body = wk.introduction,
                                payload = wk.id
                            )
                        }
                        adapter.submitList(items)
                        binding.tvListCountMeta.visibility = View.VISIBLE
                        binding.tvListCountMeta.text =
                            "ବିସ୍ତୃତ ବିଶ୍ଳେଷଣ ଉପଲବ୍ଧ: ${AcademicUtils.toOdiaDigits(items.size)} ଟି କୃତି"
                        binding.tvEmptyState.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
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
