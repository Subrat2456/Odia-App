package com.subrat.odiasahityayuga.ui.home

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
import androidx.recyclerview.widget.GridLayoutManager
import com.example.R
import com.example.databinding.FragmentHomeBinding
import com.subrat.odiasahityayuga.adapters.ModuleTileAdapter
import com.subrat.odiasahityayuga.adapters.ModuleTileModel
import com.subrat.odiasahityayuga.data.entities.LiteraryAwardEntity
import com.subrat.odiasahityayuga.data.entities.LiteraryPeriodEntity
import com.subrat.odiasahityayuga.data.entities.LiteraryWorkEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryDialogs
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var cachedPeriods: List<LiteraryPeriodEntity> = emptyList()
    private var cachedWriters: List<WriterEntity> = emptyList()
    private var cachedAwards: List<LiteraryAwardEntity> = emptyList()
    private var cachedWorks: List<LiteraryWorkEntity> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        vm.refreshInventory()

        setupQuickActions()
        setupDailyFact()
        setupQuickGrid()
        observeDynamicData()
    }

    private fun setupQuickActions() {
        binding.cardGlobalSearchBar.setOnClickListener {
            findNavController().navigate(R.id.globalSearchFragment)
        }
        binding.btnHomeQuickAdd.setOnClickListener {
            AddEntryDialogs.showQuickAddChooserDialog(
                context = requireContext(),
                vm = vm,
                periods = cachedPeriods,
                writers = cachedWriters,
                awards = cachedAwards,
                works = cachedWorks
            )
        }
        binding.cardStatPeriods.setOnClickListener {
            findNavController().navigate(R.id.timelineFragment)
        }
        binding.cardStatWriters.setOnClickListener {
            findNavController().navigate(R.id.writersListFragment)
        }
        binding.cardStatQuestions.setOnClickListener {
            findNavController().navigate(R.id.examHubFragment)
        }
        val openRadhanath = View.OnClickListener {
            findNavController().navigate(
                R.id.writerProfileFragment,
                bundleOf("writerId" to "radhanath_ray")
            )
        }
        binding.cardFeaturedWriter.setOnClickListener(openRadhanath)
        binding.btnOpenFeaturedProfile.setOnClickListener(openRadhanath)
        binding.btnOpenTimeline.setOnClickListener {
            findNavController().navigate(R.id.timelineFragment)
        }
        binding.tvFeaturedSummary.text =
            "ଆଧୁନିକ ଓଡ଼ିଆ କାବ୍ୟଧାରାର ଯୁଗପ୍ରବର୍ତ୍ତକ କବିବର ରାଧାନାଥ ରାୟଙ୍କ ସମ୍ପୂର୍ଣ୍ଣ ଜୀବନୀ, କୃତି ତାଲିକା, କୃତିତ୍ୱ, ପ୍ରକୃତି ଚିତ୍ରଣ, ଅମିତ୍ରାକ୍ଷର ଛନ୍ଦ, ସମାଲୋଚନା ଓ ପରୀକ୍ଷା ଉପଯୋଗୀ ପ୍ରଶ୍ନୋତ୍ତର।"
    }

    private fun setupDailyFact() {
        val fact = vm.repository.getDailyLiteraryFact()
        binding.tvDailyFactTitle.text = "ଆଜିର ସାହିତ୍ୟ ତଥ୍ୟ: ${fact.titleOdia}"
        binding.tvDailyFactBody.text = fact.factOdia
        binding.tvDailyFactSource.text = "ସୂତ୍ର: ${fact.sourceOdia}"
    }

    private fun setupQuickGrid() {
        val tiles = listOf(
            ModuleTileModel("timeline", R.drawable.ic_timeline, "୩୦ ସାହିତ୍ୟ ଯୁଗ", "ପ୍ରାଚୀନରୁ ଡିଜିଟାଲ୍ ଯୁଗ"),
            ModuleTileModel("word_by_word", R.drawable.ic_book, "ପଦ-ଅନ୍ୱୟ ଶିକ୍ଷଣ", "୧୧-ସ୍ତରୀୟ ମୂଳପାଠ ବ୍ୟାଖ୍ୟା"),
            ModuleTileModel("dictionary", R.drawable.ic_search, "ଓଡ଼ିଆ ଅଭିଧାନ", "ସାହିତ୍ୟିକ ଶବ୍ଦକୋଷ"),
            ModuleTileModel("grammar", R.drawable.ic_note, "ଓଡ଼ିଆ ବ୍ୟାକରଣ", "ଧ୍ୱନି, ସମାସ, ଛନ୍ଦ, ଅଳଙ୍କାର"),
            ModuleTileModel("theory", R.drawable.ic_nav_library, "ସାହିତ୍ୟତତ୍ତ୍ୱ", "ପ୍ରାଚ୍ୟ, ପାଶ୍ଚାତ୍ୟ ଓ ଗବେଷଣା"),
            ModuleTileModel("awards", R.drawable.ic_award, "ସାହିତ୍ୟ ପୁରସ୍କାର", "ଜ୍ଞାନପୀଠ ଓ ଏକାଡେମୀ"),
            ModuleTileModel("mock_test", R.drawable.ic_nav_exam, "UGC NET ମକ୍", "Paper-2 ପରୀକ୍ଷା ଅଭ୍ୟାସ"),
            ModuleTileModel("compare", R.drawable.ic_compare, "ସାହିତ୍ୟିକ ତୁଳନା", "ପାଖାପାଖି ବିଶ୍ଳେଷଣ"),
            ModuleTileModel("notes", R.drawable.ic_note, "ବ୍ୟକ୍ତିଗତ ନୋଟ୍", "ନିଜସ୍ୱ ଗବେଷଣା ନୋଟ୍"),
            ModuleTileModel("planner", R.drawable.ic_calendar, "ଅଧ୍ୟୟନ ଯୋଜନା", "ଦୈନିକ ଲକ୍ଷ୍ୟ ଓ ପ୍ରଗତି")
        )
        val adapter = ModuleTileAdapter { tile ->
            val dest = when (tile.id) {
                "timeline" -> R.id.timelineFragment
                "word_by_word" -> R.id.wordByWordFragment
                "dictionary" -> R.id.dictionaryFragment
                "grammar" -> R.id.grammarFragment
                "theory" -> R.id.theoryFragment
                "awards" -> R.id.awardsFragment
                "mock_test" -> R.id.mockTestFragment
                "compare" -> R.id.compareWritersFragment
                "notes" -> R.id.notesFragment
                "planner" -> R.id.studyPlannerFragment
                else -> R.id.libraryFragment
            }
            findNavController().navigate(dest)
        }
        binding.rvHomeQuickGrid.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvHomeQuickGrid.adapter = adapter
        adapter.submitList(tiles)
    }

    private fun observeDynamicData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.repository.allPeriods.collect { cachedPeriods = it } }
                launch { vm.repository.writersChronological.collect { cachedWriters = it } }
                launch { vm.repository.allAwards.collect { cachedAwards = it } }
                launch { vm.repository.allWorks.collect { cachedWorks = it } }
                launch {
                    vm.inventory.collect { inv ->
                        if (inv != null) {
                            binding.tvStatPeriodCount.text = AcademicUtils.toOdiaDigits(inv.totalPeriods)
                            binding.tvStatWriterCount.text = AcademicUtils.toOdiaDigits(
                                inv.verifiedWriters + inv.partiallyDocumentedWriters + inv.awaitingVerificationWriters
                            )
                            binding.tvStatQuestionCount.text = AcademicUtils.toOdiaDigits(inv.totalQuestions)
                        }
                    }
                }
                launch {
                    vm.repository.recentReadingHistory.collect { list ->
                        val latest = list.firstOrNull()
                        if (latest != null) {
                            binding.cardContinueReading.visibility = View.VISIBLE
                            binding.tvContinueTitle.text = latest.title
                            binding.tvContinueSubtitle.text =
                                "${latest.subtitle} • ପଠନ ପ୍ରଗତି: ${AcademicUtils.toOdiaDigits(latest.progressPercent)}%"
                            binding.cardContinueReading.setOnClickListener {
                                findNavController().navigate(
                                    R.id.readerFragment,
                                    bundleOf("itemType" to latest.itemType, "itemId" to latest.itemId)
                                )
                            }
                        } else {
                            binding.cardContinueReading.visibility = View.GONE
                        }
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
