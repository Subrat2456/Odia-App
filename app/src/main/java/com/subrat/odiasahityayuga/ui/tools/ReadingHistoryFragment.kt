package com.subrat.odiasahityayuga.ui.tools

import android.app.AlertDialog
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
import com.subrat.odiasahityayuga.data.entities.ReadingHistoryEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class ReadingHistoryFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allHistory: List<ReadingHistoryEntity> = emptyList()
    private var query = ""
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_history)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ପଠିତ ପ୍ରବନ୍ଧ ବା ବିଷୟ ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ଇତିହାସ ସଫା"
        binding.fabAction.setIconResource(R.drawable.ic_delete)
        binding.fabAction.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("ପଠନ ଇତିହାସ ସଫା କରିବେ?")
                .setMessage("ସମସ୍ତ ପଠନ ଇତିହାସ ବିଲୋପ କରାଯିବ। (ଆପଣଙ୍କର ବୁକ୍‌ମାର୍କ ଓ ନୋଟ୍ ସୁରକ୍ଷିତ ରହିବ।)")
                .setPositiveButton("ସଫା କରନ୍ତୁ") { _, _ -> vm.clearHistory() }
                .setNegativeButton("ବାତିଲ୍", null)
                .show()
        }

        adapter = AcademicCardAdapter(onClick = { card ->
            val h = card.payload as? ReadingHistoryEntity ?: return@AcademicCardAdapter
            findNavController().navigate(
                R.id.readerFragment,
                bundleOf("itemType" to h.itemType, "itemId" to h.itemId)
            )
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allReadingHistory.collect { list ->
                    allHistory = list
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filtered = allHistory.filter { h ->
            q.isBlank() || h.title.lowercase().contains(q) || h.subtitle.lowercase().contains(q)
        }
        adapter.submitList(filtered.map { h ->
            AcademicCardModel(
                id = "${h.itemType}_${h.itemId}",
                badgePrimary = "ପ୍ରଗତି: ${AcademicUtils.toOdiaDigits(h.progressPercent)}%",
                badgeSecondary = AcademicUtils.formatTimestamp(h.lastOpenedAt),
                title = h.title,
                subtitle = h.subtitle,
                body = "ପଠନ ଜାରି ରଖିବାକୁ ଟ୍ୟାପ୍ କରନ୍ତୁ",
                payload = h
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ପଠିତ ପ୍ରବନ୍ଧ"
        binding.tvEmptyState.text = "ଏପର୍ଯ୍ୟନ୍ତ କୌଣସି ପ୍ରବନ୍ଧ ପାଠକ ମୋଡ୍‌ରେ ପଢ଼ାଯାଇନାହିଁ।"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.fabAction.visibility = if (allHistory.isEmpty()) View.GONE else View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
