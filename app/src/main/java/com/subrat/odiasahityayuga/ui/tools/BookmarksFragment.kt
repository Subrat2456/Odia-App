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
import com.example.databinding.FragmentListScreenBinding
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.BookmarkEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class BookmarksFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_bookmarks)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val adapter = AcademicCardAdapter(
            onClick = { card ->
                val bm = card.payload as? BookmarkEntity ?: return@AcademicCardAdapter
                when (bm.itemType) {
                    "WRITER" -> findNavController().navigate(R.id.writerProfileFragment, bundleOf("writerId" to bm.itemId))
                    "PERIOD" -> findNavController().navigate(R.id.periodDetailFragment, bundleOf("periodId" to bm.itemId))
                    "WORK" -> findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to bm.itemId))
                    else -> findNavController().navigate(
                        R.id.readerFragment,
                        bundleOf("itemType" to bm.itemType, "itemId" to bm.itemId)
                    )
                }
            },
            onLongClick = { card ->
                val bm = card.payload as? BookmarkEntity ?: return@AcademicCardAdapter
                AlertDialog.Builder(requireContext())
                    .setTitle("ବୁକ୍‌ମାର୍କ ହଟାଇବେ?")
                    .setMessage("‘${bm.title}’ କୁ ବୁକ୍‌ମାର୍କ ତାଲିକାରୁ ହଟାଇବେ କି?")
                    .setPositiveButton("ହଟାନ୍ତୁ") { _, _ -> vm.removeBookmark(bm.itemType, bm.itemId) }
                    .setNegativeButton("ବାତିଲ୍", null)
                    .show()
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allBookmarks.collect { list ->
                    adapter.submitList(list.map { bm ->
                        val typeLabel = when (bm.itemType) {
                            "WRITER" -> "ସାହିତ୍ୟିକ"
                            "PERIOD" -> "ସାହିତ୍ୟ ଯୁଗ"
                            "WORK" -> "ସାହିତ୍ୟ କୃତି"
                            else -> bm.itemType
                        }
                        AcademicCardModel(
                            id = "${bm.itemType}_${bm.itemId}",
                            badgePrimary = typeLabel,
                            badgeSecondary = AcademicUtils.formatTimestamp(bm.createdAt),
                            title = bm.title,
                            subtitle = bm.subtitle,
                            body = "(ହଟାଇବା ପାଇଁ ଦୀର୍ଘ ସମୟ ଚାପି ଧରନ୍ତୁ)",
                            payload = bm
                        )
                    })
                    binding.tvListCountMeta.visibility = View.VISIBLE
                    binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(list.size)} ଟି ବୁକ୍‌ମାର୍କ"
                    binding.tvEmptyState.text = "କୌଣସି ବୁକ୍‌ମାର୍କ ସାଇତା ହୋଇନାହିଁ। ପ୍ରବନ୍ଧ ବା କୃତି ପୃଷ୍ଠାରୁ ବୁକ୍‌ମାର୍କ ଯୋଡ଼ନ୍ତୁ।"
                    binding.tvEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
