package com.subrat.odiasahityayuga.ui.tools

import android.app.AlertDialog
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
import com.example.databinding.FragmentCompareWritersBinding
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class CompareWritersFragment : Fragment() {

    private var _binding: FragmentCompareWritersBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var writers: List<WriterEntity> = emptyList()
    private var writerA: WriterEntity? = null
    private var writerB: WriterEntity? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCompareWritersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val argA = arguments?.getString("writerAId").orEmpty()
        val argB = arguments?.getString("writerBId").orEmpty()

        binding.btnPickWriterA.setOnClickListener { pickWriter(isFirst = true) }
        binding.btnPickWriterB.setOnClickListener { pickWriter(isFirst = false) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.repository.writersChronological.collect { list ->
                    writers = list
                    if (writerA == null && list.isNotEmpty()) {
                        writerA = list.firstOrNull { it.id == argA }
                            ?: list.firstOrNull { it.id == "radhanath_ray" }
                            ?: list.first()
                    }
                    if (writerB == null && list.size > 1) {
                        writerB = list.firstOrNull { it.id == argB }
                            ?: list.firstOrNull { it.id == "fakir_mohan_senapati" && it.id != writerA?.id }
                            ?: list.firstOrNull { it.id != writerA?.id }
                    }
                    renderComparison()
                }
            }
        }
    }

    private fun pickWriter(isFirst: Boolean) {
        if (writers.isEmpty()) return
        val ctx = requireContext()
        val layout = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
        }
        val etSearch = android.widget.EditText(ctx).apply {
            hint = "ସାହିତ୍ୟିକ ଖୋଜନ୍ତୁ (Odia / English)..."
        }
        val listView = android.widget.ListView(ctx)
        var filtered = writers
        val listAdapter = android.widget.ArrayAdapter(
            ctx,
            android.R.layout.simple_list_item_1,
            filtered.map { "${it.nameOdia} (${it.periodNameOdia})" }.toMutableList()
        )
        listView.adapter = listAdapter
        layout.addView(etSearch)
        layout.addView(listView)

        val dialog = AlertDialog.Builder(ctx)
            .setTitle(if (isFirst) "ପ୍ରଥମ ସାହିତ୍ୟିକ ଚୟନ କରନ୍ତୁ" else "ଦ୍ୱିତୀୟ ସାହିତ୍ୟିକ ଚୟନ କରନ୍ତୁ")
            .setView(layout)
            .setNegativeButton("ବାତିଲ୍", null)
            .create()

        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                filtered = writers.filter { w ->
                    q.isBlank() || w.nameOdia.lowercase().contains(q) || w.nameEnglish.lowercase().contains(q) || w.periodNameOdia.lowercase().contains(q)
                }
                listAdapter.clear()
                listAdapter.addAll(filtered.map { "${it.nameOdia} (${it.periodNameOdia})" })
                listAdapter.notifyDataSetChanged()
            }
        })

        listView.setOnItemClickListener { _, _, position, _ ->
            val picked = filtered.getOrNull(position)
            if (picked != null) {
                if (isFirst) writerA = picked else writerB = picked
                renderComparison()
            }
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun renderComparison() {
        val a = writerA ?: return
        val b = writerB ?: return
        binding.btnPickWriterA.text = a.nameOdia
        binding.btnPickWriterB.text = b.nameOdia

        val container = binding.compareTableContainer
        container.removeAllViews()

        val rows = listOf(
            "ସାହିତ୍ୟ ଯୁଗ" to ("${a.nameOdia}: ${a.periodNameOdia}\n${b.nameOdia}: ${b.periodNameOdia}"),
            "ଜୀବନକାଳ" to ("${a.nameOdia}: ${a.lifespanOdia}\n${b.nameOdia}: ${b.lifespanOdia}"),
            "ସାହିତ୍ୟିକ ଉପାଧି" to ("${a.nameOdia}: ${a.literaryTitle}\n${b.nameOdia}: ${b.literaryTitle}"),
            "ପ୍ରଧାନ ସାହିତ୍ୟ ବିଭାଗ" to ("${a.nameOdia}: ${a.primaryGenres}\n${b.nameOdia}: ${b.primaryGenres}"),
            "ପ୍ରଥମ କୃତି" to ("${a.nameOdia}: ${a.firstWork}\n${b.nameOdia}: ${b.firstWork}"),
            "ପ୍ରମୁଖ କୃତି" to ("${a.nameOdia}: ${a.majorWorksSummary}\n\n${b.nameOdia}: ${b.majorWorksSummary}"),
            "ସାହିତ୍ୟ ଦର୍ଶନ" to ("${a.nameOdia}: ${a.literaryPhilosophy}\n\n${b.nameOdia}: ${b.literaryPhilosophy}"),
            "ପୁରସ୍କାର ଓ ସମ୍ମାନ" to ("${a.nameOdia}: ${a.awardsSummary}\n\n${b.nameOdia}: ${b.awardsSummary}"),
            "ମୌଳିକ ଅବଦାନ" to ("${a.nameOdia}: ${a.contributionDetailedText}\n\n${b.nameOdia}: ${b.contributionDetailedText}")
        )
        rows.forEach { (heading, body) ->
            AcademicSectionInflater.addSectionBlock(container, heading, body)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
