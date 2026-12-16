package com.subrat.odiasahityayuga.ui.tools

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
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
        binding.fabAction.setOnClickListener { showNoteEditorDialog(null) }

        adapter = AcademicCardAdapter(
            onClick = { card ->
                val note = card.payload as? PersonalNoteEntity ?: return@AcademicCardAdapter
                showNoteEditorDialog(note)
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

    private fun showNoteEditorDialog(existing: PersonalNoteEntity?) {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etTitle = EditText(requireContext()).apply {
            hint = "ନୋଟ୍ ଶୀର୍ଷକ"
            setText(existing?.title.orEmpty())
        }
        val etTags = EditText(requireContext()).apply {
            hint = "ଟ୍ୟାଗ୍ (ଉଦା: UGC NET, ରାଧାନାଥ)"
            setText(existing?.tags.orEmpty())
        }
        val etContent = EditText(requireContext()).apply {
            hint = "ଆପଣଙ୍କର ଅଧ୍ୟୟନ ନୋଟ୍ ଏଠାରେ ଲେଖନ୍ତୁ..."
            minLines = 4
            setText(existing?.content.orEmpty())
        }
        layout.addView(etTitle)
        layout.addView(etTags)
        layout.addView(etContent)

        val builder = AlertDialog.Builder(requireContext())
            .setTitle(if (existing == null) "ନୂତନ ଅଧ୍ୟୟନ ନୋଟ୍" else "ନୋଟ୍ ସମ୍ପାଦନା")
            .setView(layout)
            .setPositiveButton("ସଂରକ୍ଷଣ") { _, _ ->
                val title = etTitle.text.toString().trim()
                val content = etContent.text.toString().trim()
                if (title.isNotEmpty() || content.isNotEmpty()) {
                    vm.saveNote(
                        PersonalNoteEntity(
                            id = existing?.id ?: 0L,
                            linkedItemType = existing?.linkedItemType ?: "GENERAL",
                            linkedItemId = existing?.linkedItemId ?: "",
                            linkedItemTitle = existing?.linkedItemTitle ?: "",
                            title = title.ifBlank { "ଶୀର୍ଷକହୀନ ନୋଟ୍" },
                            content = content,
                            tags = etTags.text.toString().trim(),
                            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            .setNegativeButton("ବାତିଲ୍", null)
        if (existing != null) {
            builder.setNeutralButton("ସେୟାର") { _, _ ->
                AcademicUtils.shareText(requireContext(), existing.title, existing.content)
            }
        }
        builder.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
