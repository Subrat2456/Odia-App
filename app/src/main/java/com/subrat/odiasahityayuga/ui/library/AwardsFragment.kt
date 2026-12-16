package com.subrat.odiasahityayuga.ui.library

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
import com.google.android.material.chip.Chip
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.data.entities.AwardRecipientEntity
import com.subrat.odiasahityayuga.data.entities.LiteraryAwardEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryDialogs
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class AwardsFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var awards: List<LiteraryAwardEntity> = emptyList()
    private var recipients: List<AwardRecipientEntity> = emptyList()
    private var cachedWriters: List<WriterEntity> = emptyList()
    private var selectedAwardId = "ALL"
    private var query = ""
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_awards)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ପୁରସ୍କାର, ବିଜେତା ବା କୃତି ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            renderList()
        }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ବିଜେତା"
        binding.fabAction.setIconResource(R.drawable.ic_add)
        binding.fabAction.setOnClickListener {
            AddEntryDialogs.showAddAwardRecipientDialog(
                context = requireContext(),
                vm = vm,
                awards = awards,
                writers = cachedWriters
            )
        }

        adapter = AcademicCardAdapter(onClick = { card ->
            when (val p = card.payload) {
                is LiteraryAwardEntity -> {
                    val msg = "ପ୍ରଦାନକାରୀ: ${p.awardingInstitution}\nପ୍ରତିଷ୍ଠା ବର୍ଷ: ${p.establishedYear}\nପ୍ରଥମ ଓଡ଼ିଆ ବିଜେତା: ${p.firstOdiaRecipient}\n\nଇତିହାସ ଓ ଉଦ୍ଦେଶ୍ୟ:\n${p.historyAndObjective}\n\nସନ୍ଦର୍ଭ: ${p.officialReference}"
                    AlertDialog.Builder(requireContext())
                        .setTitle(p.nameOdia)
                        .setMessage(msg)
                        .setPositiveButton("ଠିକ୍ ଅଛି", null)
                        .show()
                }
                is AwardRecipientEntity -> {
                    val writerId = p.linkedWriterId
                    if (!writerId.isNullOrBlank()) {
                        findNavController().navigate(
                            R.id.writerProfileFragment,
                            bundleOf("writerId" to writerId)
                        )
                    }
                }
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.repository.writersChronological.collect { cachedWriters = it } }
                launch {
                    vm.repository.allAwards.collect { list ->
                        awards = list
                        buildAwardChips()
                        renderList()
                    }
                }
                launch {
                    vm.repository.allAwardRecipients.collect { list ->
                        recipients = list
                        renderList()
                    }
                }
            }
        }
    }

    private fun buildAwardChips() {
        binding.chipScrollContainer.visibility = View.VISIBLE
        binding.chipGroupFilters.removeAllViews()
        val allChip = Chip(requireContext()).apply {
            text = "ସମସ୍ତ ପୁରସ୍କାର"
            isCheckable = true
            isChecked = selectedAwardId == "ALL"
            setOnClickListener {
                selectedAwardId = "ALL"
                renderList()
            }
        }
        binding.chipGroupFilters.addView(allChip)
        awards.forEach { a ->
            val chip = Chip(requireContext()).apply {
                text = a.nameOdia
                isCheckable = true
                isChecked = selectedAwardId == a.id
                setOnClickListener {
                    selectedAwardId = a.id
                    renderList()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun renderList() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val cards = mutableListOf<AcademicCardModel>()
        val targetAwards = awards.filter { selectedAwardId == "ALL" || it.id == selectedAwardId }
        targetAwards.forEach { a ->
            val awardMatches = q.isBlank() ||
                a.nameOdia.lowercase().contains(q) ||
                a.nameEnglish.lowercase().contains(q) ||
                a.awardingInstitution.lowercase().contains(q)
            val recs = recipients.filter { r ->
                r.awardId == a.id && (
                    q.isBlank() ||
                        r.recipientNameOdia.lowercase().contains(q) ||
                        r.recipientNameEnglish.lowercase().contains(q) ||
                        r.awardedWorkOdia.lowercase().contains(q) ||
                        r.awardYear.toString().contains(q)
                    )
            }.sortedByDescending { it.awardYear }

            if (awardMatches || recs.isNotEmpty()) {
                cards.add(
                    AcademicCardModel(
                        id = "award_${a.id}",
                        badgePrimary = "ପୁରସ୍କାର ପରିଚୟ",
                        badgeSecondary = a.establishedYear,
                        title = a.nameOdia,
                        subtitle = "${a.nameEnglish} • ${a.awardingInstitution}",
                        body = "ପ୍ରଥମ ଓଡ଼ିଆ ବିଜେତା: ${a.firstOdiaRecipient}\n${a.historyAndObjective}",
                        payload = a
                    )
                )
            }
            recs.forEach { r ->
                cards.add(
                    AcademicCardModel(
                        id = "rec_${r.id}",
                        badgePrimary = "${a.nameOdia} • ${AcademicUtils.toOdiaDigits(r.awardYear)}",
                        badgeSecondary = if (!r.linkedWriterId.isNullOrBlank()) "ପ୍ରବନ୍ଧ ଖୋଲନ୍ତୁ →" else "",
                        title = r.recipientNameOdia,
                        subtitle = "${r.recipientNameEnglish} • କୃତି: ${r.awardedWorkOdia}",
                        body = "",
                        payload = r
                    )
                )
            }
        }
        adapter.submitList(cards)
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text =
            "${AcademicUtils.toOdiaDigits(cards.size)} ଟି ତଥ୍ୟ • ବିଜେତାଙ୍କ ପ୍ରବନ୍ଧ ପଢ଼ିବାକୁ କ୍ଲିକ୍ କରନ୍ତୁ"
        binding.tvEmptyState.visibility = if (cards.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
