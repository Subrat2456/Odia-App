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
import com.subrat.odiasahityayuga.data.entities.PersonalNoteEntity
import com.subrat.odiasahityayuga.ui.common.AddEntryFragment
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class NotesFragment : Fragment() {

    private var _binding: FragmentListScreenBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var allNotes: List<PersonalNoteEntity> = emptyList()
    private lateinit var adapter: AcademicCardAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_notes)
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tilSearch.visibility = View.VISIBLE
        binding.tilSearch.hint = "ନୋଟ୍ ଶୀର୍ଷକ, ବିଷୟ ବା ଟ୍ୟାଗ୍ ଖୋଜନ୍ତୁ..."
        binding.etSearch.doAfterTextChanged { filter(it?.toString().orEmpty()) }

        binding.fabAction.visibility = View.VISIBLE
        binding.fabAction.text = "ନୂତନ ନୋଟ୍"
        binding.fabAction.setOnClickListener { openNoteEditor(0L) }

        adapter = AcademicCardAdapter(
            onClick = { card ->
                val note = card.payload as? PersonalNoteEntity ?: return@AcademicCardAdapter
                openNoteEditor(note.id)
            },
            onLongClick = { card ->
                val note = card.payload as? PersonalNoteEntity ?: return@AcademicCardAdapter
                AlertDialog.Builder(requireContext())
                    .setTitle("ନୋଟ୍ ବିଲୋପ କରିବେ?")
                    .setMessage("‘${note.title}’ କୁ ସ୍ଥାୟୀ ଭାବରେ ହଟାଇବେ କି?")
                    .setPositiveButton("ବିଲୋପ") { _, _ -> vm.deleteNote(note) }
                    .setNegativeButton("ବାତିଲ୍", null)
                    .show()
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.allNotes.collect { list ->
                    allNotes = list
                    filter(binding.etSearch.text?.toString().orEmpty())
                }
            }
        }
    }

    private fun filter(raw: String) {
        val q = raw.trim().lowercase()
        val filtered = allNotes.filter { n ->
            q.isBlank() || n.title.lowercase().contains(q) || n.content.lowercase().contains(q) || n.tags.lowercase().contains(q)
        }
        adapter.submitList(filtered.map { n ->
            AcademicCardModel(
                id = "note_${n.id}",
                badgePrimary = n.tags.ifBlank { "ଅଧ୍ୟୟନ ନୋଟ୍" },
                badgeSecondary = AcademicUtils.formatTimestamp(n.updatedAt),
                title = n.title,
                subtitle = n.linkedItemTitle,
                body = n.content,
                payload = n
            )
        })
        binding.tvListCountMeta.visibility = View.VISIBLE
        binding.tvListCountMeta.text = "ମୋଟ ${AcademicUtils.toOdiaDigits(filtered.size)} ଟି ବ୍ୟକ୍ତିଗତ ନୋଟ୍"
        binding.tvEmptyState.text = "ଆପଣଙ୍କର ନିଜସ୍ୱ ଗବେଷଣା ବା ପରୀକ୍ଷା ନୋଟ୍ ଲେଖିବା ପାଇଁ '+' ବଟନ୍ ଦବାନ୍ତୁ।"
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openNoteEditor(noteId: Long) {
        findNavController().navigate(
            R.id.addEntryFragment,
            bundleOf(
                "entryType" to AddEntryFragment.TYPE_NOTE,
                "noteId" to noteId
            )
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
