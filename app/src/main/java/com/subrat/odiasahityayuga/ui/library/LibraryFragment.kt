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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.R
import com.example.databinding.FragmentLibraryBinding
import com.subrat.odiasahityayuga.adapters.AcademicCardAdapter
import com.subrat.odiasahityayuga.adapters.AcademicCardModel
import com.subrat.odiasahityayuga.adapters.ModuleTileAdapter
import com.subrat.odiasahityayuga.adapters.ModuleTileModel
import com.subrat.odiasahityayuga.data.entities.LiteraryWorkEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryDialogs
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private val allTiles = listOf(
        ModuleTileModel("word_by_word", R.drawable.ic_book, "ପଦ-ଅନ୍ୱୟ ଶିକ୍ଷଣ", "ମୂଳପାଠ + ୧୧ ସ୍ତର"),
        ModuleTileModel("dictionary", R.drawable.ic_search, "ଓଡ଼ିଆ ଅଭିଧାନ", "ସାହିତ୍ୟିକ ଶବ୍ଦାର୍ଥ"),
        ModuleTileModel("grammar", R.drawable.ic_note, "ଓଡ଼ିଆ ବ୍ୟାକରଣ", "ସମ୍ପୂର୍ଣ୍ଣ ବ୍ୟାକରଣ"),
        ModuleTileModel("theory", R.drawable.ic_nav_library, "ସାହିତ୍ୟତତ୍ତ୍ୱ", "ପ୍ରାଚ୍ୟ, ପାଶ୍ଚାତ୍ୟ, ଗବେଷଣା"),
        ModuleTileModel("awards", R.drawable.ic_award, "ସାହିତ୍ୟ ପୁରସ୍କାର", "ଜ୍ଞାନପୀଠ ଓ ଏକାଡେମୀ"),
        ModuleTileModel("syllabus", R.drawable.ic_nav_exam, "ପାଠ୍ୟକ୍ରମ", "+୨, +୩, MA, B.Ed, NET"),
        ModuleTileModel("bookmarks", R.drawable.ic_bookmark, "ବୁକ୍‌ମାର୍କ", "ସାଇତା ପ୍ରବନ୍ଧ ଓ କୃତି"),
        ModuleTileModel("notes", R.drawable.ic_note, "ବ୍ୟକ୍ତିଗତ ନୋଟ୍", "ନିଜସ୍ୱ ଗବେଷଣା ନୋଟ୍"),
        ModuleTileModel("history", R.drawable.ic_history, "ପଠନ ଇତିହାସ", "ଶେଷ ପଠିତ ବିଷୟ"),
        ModuleTileModel("compare", R.drawable.ic_compare, "ସାହିତ୍ୟିକ ତୁଳନା", "ପାଖାପାଖି ବିଶ୍ଳେଷଣ"),
        ModuleTileModel("planner", R.drawable.ic_calendar, "ଅଧ୍ୟୟନ ଯୋଜନା", "ଦୈନିକ ଲକ୍ଷ୍ୟ ଟ୍ରାକର୍"),
        ModuleTileModel("downloads", R.drawable.ic_download, "ଅଫଲାଇନ୍ ପ୍ୟାକେଜ୍", "JSON ଆମଦାନୀ ଓ ସୂଚୀ")
    )

    private var allWorks: List<LiteraryWorkEntity> = emptyList()
    private var cachedWriters: List<WriterEntity> = emptyList()
    private var query = ""
    private lateinit var tileAdapter: ModuleTileAdapter
    private lateinit var worksAdapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tileAdapter = ModuleTileAdapter { t ->
            val dest = when (t.id) {
                "word_by_word" -> R.id.wordByWordFragment
                "dictionary" -> R.id.dictionaryFragment
                "grammar" -> R.id.grammarFragment
                "theory" -> R.id.theoryFragment
                "awards" -> R.id.awardsFragment
                "syllabus" -> R.id.syllabusFragment
                "bookmarks" -> R.id.bookmarksFragment
                "notes" -> R.id.notesFragment
                "history" -> R.id.readingHistoryFragment
                "compare" -> R.id.compareWritersFragment
                "planner" -> R.id.studyPlannerFragment
                "downloads" -> R.id.downloadsContentFragment
                else -> R.id.timelineFragment
            }
            findNavController().navigate(dest)
        }
        binding.rvLibraryModules.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvLibraryModules.adapter = tileAdapter

        worksAdapter = AcademicCardAdapter(onClick = { item ->
            val workId = item.payload as? String ?: return@AcademicCardAdapter
            findNavController().navigate(R.id.workDetailFragment, bundleOf("workId" to workId))
        })
        binding.rvLibraryWorks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLibraryWorks.adapter = worksAdapter

        binding.etSearch.doAfterTextChanged {
            query = it?.toString().orEmpty()
            applyFilter()
        }

        binding.fabAddWork.setOnClickListener {
            AddEntryDialogs.showAddWorkDialog(
                context = requireContext(),
                vm = vm,
                writers = cachedWriters,
                prefillTitle = query
            )
        }

        applyFilter()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.repository.writersChronological.collect { cachedWriters = it } }
                launch {
                    vm.repository.allWorks.collect { works ->
                        allWorks = works
                        applyFilter()
                    }
                }
            }
        }
    }

    private fun applyFilter() {
        val q = AcademicUtils.normalizeSearchQuery(query).lowercase()
        val filteredTiles = allTiles.filter { t ->
            q.isBlank() || t.titleOdia.lowercase().contains(q) || t.subtitleOdia.lowercase().contains(q)
        }
        tileAdapter.submitList(filteredTiles)

        val filteredWorks = allWorks.filter { wk ->
            q.isBlank() ||
                wk.titleOdia.lowercase().contains(q) ||
                wk.titleEnglish.lowercase().contains(q) ||
                wk.writerNameOdia.lowercase().contains(q) ||
                wk.genreOdia.lowercase().contains(q) ||
                wk.coreTheme.lowercase().contains(q)
        }
        worksAdapter.submitList(filteredWorks.map { wk ->
            AcademicCardModel(
                id = wk.id,
                badgePrimary = wk.genreOdia,
                badgeSecondary = if (wk.hasOriginalText) "ମୂଳପାଠ ଉପଲବ୍ଧ" else "ବିଶ୍ଳେଷଣ",
                title = wk.titleOdia,
                subtitle = "${wk.writerNameOdia} • ${wk.publicationYear}",
                body = wk.introduction,
                payload = wk.id
            )
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
