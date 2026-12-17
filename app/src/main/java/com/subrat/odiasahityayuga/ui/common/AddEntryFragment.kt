package com.subrat.odiasahityayuga.ui.common

import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.databinding.FragmentAddEntryBinding
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class AddEntryFragment : Fragment() {

    private var _binding: FragmentAddEntryBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var currentType: String = TYPE_WRITER
    private var allowSwitch: Boolean = false
    private var prefillTitle: String = ""
    private var prefillId: String = ""
    private var linkedTypeArg: String = ""
    private var linkedTitleArg: String = ""
    private var editingNoteId: Long = 0L
    private var editingNote: PersonalNoteEntity? = null
    private var nextOrder: Int = 1

    private var cachedPeriods: List<LiteraryPeriodEntity> = emptyList()
    private var cachedWriters: List<WriterEntity> = emptyList()
    private var cachedAwards: List<LiteraryAwardEntity> = emptyList()
    private var cachedWorks: List<LiteraryWorkEntity> = emptyList()
    private var filteredBookmarkItems: List<BookmarkCandidate> = emptyList()
    private var field1Watcher: TextWatcher? = null

    private data class BookmarkCandidate(
        val itemType: String,
        val itemId: String,
        val label: String,
        val title: String,
        val subtitle: String
    )

    private lateinit var tils: List<TextInputLayout>
    private lateinit var ets: List<TextInputEditText>

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddEntryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tils = listOf(
            binding.tilField1, binding.tilField2, binding.tilField3, binding.tilField4,
            binding.tilField5, binding.tilField6, binding.tilField7, binding.tilField8
        )
        ets = listOf(
            binding.etField1, binding.etField2, binding.etField3, binding.etField4,
            binding.etField5, binding.etField6, binding.etField7, binding.etField8
        )

        val rawType = arguments?.getString("entryType").orEmpty().ifBlank { TYPE_CHOOSER }
        allowSwitch = (rawType == TYPE_CHOOSER) || (arguments?.getBoolean("allowTypeSwitch", false) == true)
        currentType = if (rawType == TYPE_CHOOSER) TYPE_WRITER else rawType
        prefillTitle = arguments?.getString("prefillTitle").orEmpty()
        prefillId = arguments?.getString("prefillId").orEmpty()
        linkedTypeArg = arguments?.getString("linkedType").orEmpty()
        linkedTitleArg = arguments?.getString("linkedTitle").orEmpty()
        editingNoteId = arguments?.getLong("noteId", 0L) ?: 0L
        nextOrder = arguments?.getInt("nextOrder", 1)?.coerceAtLeast(1) ?: 1

        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.btnCancel.setOnClickListener { findNavController().navigateUp() }
        binding.btnSave.setOnClickListener { saveCurrentEntry() }
        binding.btnSecondary.setOnClickListener {
            val n = editingNote ?: return@setOnClickListener
            AcademicUtils.shareText(requireContext(), n.title, n.content)
        }

        setupTypeSwitcherChips()
        configureFormForType(currentType, preserveCurrentText = false)

        if (editingNoteId > 0L && currentType == TYPE_NOTE) {
            viewLifecycleOwner.lifecycleScope.launch {
                val existing = vm.repository.getNoteById(editingNoteId)
                if (existing != null && _binding != null) {
                    editingNote = existing
                    binding.toolbar.title = "ଅଧ୍ୟୟନ ନୋଟ୍ ସମ୍ପାଦନା"
                    binding.tvModeTitle.text = "ନୋଟ୍ ସମ୍ପାଦନା କରନ୍ତୁ"
                    binding.tvModeSubtitle.text = existing.linkedItemTitle.ifBlank { "ବ୍ୟକ୍ତିଗତ ଗବେଷଣା ନୋଟ୍" }
                    ets[0].setText(existing.title)
                    ets[1].setText(existing.tags)
                    ets[2].setText(existing.content)
                    binding.btnSecondary.visibility = View.VISIBLE
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.repository.allPeriods.collect { list ->
                        cachedPeriods = list
                        refreshDynamicSpinnersFor(TYPE_PERIOD)
                    }
                }
                launch {
                    vm.repository.writersChronological.collect { list ->
                        cachedWriters = list
                        refreshDynamicSpinnersFor(TYPE_WRITER)
                    }
                }
                launch {
                    vm.repository.allAwards.collect { list ->
                        cachedAwards = list
                        refreshDynamicSpinnersFor(TYPE_AWARD_RECIPIENT)
                    }
                }
                launch {
                    vm.repository.allWorks.collect { list ->
                        cachedWorks = list
                        refreshDynamicSpinnersFor(TYPE_ORIGINAL_SECTION)
                    }
                }
            }
        }
    }

    private fun setupTypeSwitcherChips() {
        if (!allowSwitch) {
            binding.typeSwitcherScroll.visibility = View.GONE
            return
        }
        binding.typeSwitcherScroll.visibility = View.VISIBLE
        val options = listOf(
            TYPE_WRITER to "ସାହିତ୍ୟିକ",
            TYPE_WORK to "କୃତି",
            TYPE_PERIOD to "ସାହିତ୍ୟ ଯୁଗ",
            TYPE_NOTE to "ନୋଟ୍",
            TYPE_DICTIONARY to "ଅଭିଧାନ",
            TYPE_QUESTION to "ପ୍ରଶ୍ନୋତ୍ତର",
            TYPE_GRAMMAR to "ବ୍ୟାକରଣ",
            TYPE_THEORY to "ସାହିତ୍ୟତତ୍ତ୍ୱ",
            TYPE_ORIGINAL_SECTION to "ପଦ-ଅନ୍ୱୟ",
            TYPE_AWARD_RECIPIENT to "ପୁରସ୍କାର ବିଜେତା",
            TYPE_SYLLABUS to "ପାଠ୍ୟକ୍ରମ",
            TYPE_BOOKMARK to "ବୁକ୍‌ମାର୍କ",
            TYPE_STUDY_GOAL to "ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ",
            TYPE_REFERENCE to "ସନ୍ଦର୍ଭ"
        )
        binding.chipGroupEntryType.removeAllViews()
        options.forEach { (typeKey, label) ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = label
                isCheckable = true
                isChecked = (typeKey == currentType)
                minimumHeight = (48 * resources.displayMetrics.density).toInt()
                setOnClickListener {
                    if (currentType != typeKey) {
                        currentType = typeKey
                        configureFormForType(typeKey, preserveCurrentText = false)
                    }
                }
            }
            binding.chipGroupEntryType.addView(chip)
        }
    }

    private fun resetAllFields() {
        field1Watcher?.let { ets[0].removeTextChangedListener(it) }
        field1Watcher = null
        binding.groupSpinner1.visibility = View.GONE
        binding.groupSpinner2.visibility = View.GONE
        binding.spinner1.onItemSelectedListener = null
        binding.spinner2.onItemSelectedListener = null
        binding.btnSecondary.visibility = View.GONE
        tils.forEachIndexed { idx, til ->
            til.visibility = View.GONE
            til.error = null
            til.hint = ""
            ets[idx].setText("")
            ets[idx].minLines = 1
            ets[idx].inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        binding.btnSave.text = "ସଂରକ୍ଷଣ କରନ୍ତୁ"
    }

    private fun showField(
        index: Int,
        hint: String,
        initialText: String = "",
        minLines: Int = 1,
        inputType: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    ) {
        val til = tils[index]
        val et = ets[index]
        til.visibility = View.VISIBLE
        til.hint = hint
        et.minLines = minLines
        et.inputType = if (minLines > 1) {
            inputType or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        } else {
            inputType
        }
        et.setText(initialText)
    }

    private fun setSpinner(
        spinnerGroup: View,
        labelView: android.widget.TextView,
        spinner: Spinner,
        label: String,
        options: List<String>,
        preselectIndex: Int = 0
    ) {
        spinnerGroup.visibility = View.VISIBLE
        labelView.text = label
        val items = options.ifEmpty { listOf("ଲୋଡ୍ ହେଉଛି...") }
        spinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, items)
        if (preselectIndex in items.indices) {
            spinner.setSelection(preselectIndex)
        }
    }

    private fun configureFormForType(type: String, preserveCurrentText: Boolean) {
        if (!preserveCurrentText) resetAllFields()
        when (type) {
            TYPE_WRITER -> {
                binding.toolbar.title = "ନୂତନ ସାହିତ୍ୟିକ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeBadge.text = "ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ"
                binding.tvModeTitle.text = "ନୂତନ ସାହିତ୍ୟିକଙ୍କ ତଥ୍ୟ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "ଅଫଲାଇନ୍ ସାହିତ୍ୟ କୋଷରେ ସ୍ୱତନ୍ତ୍ର ପ୍ରବନ୍ଧ ପୃଷ୍ଠା ସୃଷ୍ଟି ହେବ।"
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "କାଳ ବିଭାଗ (Era)",
                    ERA_OPTIONS.map { it.second }, 2
                )
                refreshDynamicSpinnersFor(TYPE_WRITER)
                showField(0, "ସାହିତ୍ୟିକଙ୍କ ନାମ (ଓଡ଼ିଆ) *", prefillTitle)
                showField(1, "Name in English (e.g. Gangadhar Meher)")
                showField(2, "ସାହିତ୍ୟିକ ଉପାଧି (ଉଦା: ସ୍ୱଭାବ କବି)")
                showField(3, "ଜୀବନକାଳ (ଉଦା: ୧୮୬୨ – ୧୯୨୪)")
                showField(4, "ପ୍ରଧାନ ସାହିତ୍ୟ ବିଭାଗ (ଉଦା: କାବ୍ୟ, ପ୍ରବନ୍ଧ)")
                showField(5, "ପ୍ରମୁଖ କୃତି ସମୂହ", minLines = 2)
                showField(6, "ସଂକ୍ଷିପ୍ତ ପରିଚୟ ଓ ଅବଦାନ *", minLines = 3)
            }

            TYPE_WORK -> {
                binding.toolbar.title = "ନୂତନ ସାହିତ୍ୟ କୃତି ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeBadge.text = "ସାହିତ୍ୟ କୃତି"
                binding.tvModeTitle.text = "ନୂତନ ଗ୍ରନ୍ଥ / କାବ୍ୟ / ଗଳ୍ପ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "ରଚୟିତାଙ୍କ ସହ ସଂଯୁକ୍ତ ସ୍ୱତନ୍ତ୍ର କୃତି ବିଶ୍ଳେଷଣ ପୃଷ୍ଠା ପ୍ରସ୍ତୁତ ହେବ।"
                refreshDynamicSpinnersFor(TYPE_WORK)
                showField(0, "କୃତିର ନାମ (ଓଡ଼ିଆ) *", prefillTitle)
                showField(1, "Title in English")
                showField(2, "ସାହିତ୍ୟ ବିଭାଗ (କାବ୍ୟ / ଉପନ୍ୟାସ / ଗଳ୍ପ / ନାଟକ)")
                showField(3, "ପ୍ରକାଶନ ବର୍ଷ (ଉଦା: ୧୯୨୫)")
                showField(4, "ମୂଳ ବିଷୟବସ୍ତୁ", minLines = 2)
                showField(5, "ପରିଚୟ ଓ ସାରାଂଶ *", minLines = 3)
            }

            TYPE_PERIOD -> {
                binding.toolbar.title = "ନୂତନ ସାହିତ୍ୟ ଯୁଗ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeBadge.text = "ସାହିତ୍ୟ ଯୁଗ / ଧାରା"
                binding.tvModeTitle.text = "ନୂତନ ଯୁଗ ବା ସାହିତ୍ୟିକ ଆନ୍ଦୋଳନ"
                binding.tvModeSubtitle.text = "ସମୟକ୍ରମ ଇତିହାସରେ ନୂତନ ଧାରା ଯୋଡ଼ାଯିବ।"
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "ବର୍ଗୀକରଣ",
                    PERIOD_CATEGORIES.map { it.second }, 0
                )
                showField(0, "ଯୁଗ ବା ଧାରାର ନାମ (ଓଡ଼ିଆ) *", prefillTitle)
                showField(1, "English Name")
                showField(2, "ସମୟ ସୀମା (ଉଦା: ୧୯୫୦ – ୧୯୮୦)")
                showField(3, "ପ୍ରମୁଖ ସାହିତ୍ୟିକ ଓ କୃତି", minLines = 2)
                showField(4, "ସାରାଂଶ ଓ ବୈଶିଷ୍ଟ୍ୟ *", minLines = 3)
            }

            TYPE_ORIGINAL_SECTION -> {
                binding.toolbar.title = "ନୂତନ ପଦ-ଅନ୍ୱୟ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeBadge.text = "୧୧-ସ୍ତରୀୟ ମୂଳପାଠ"
                binding.tvModeTitle.text = "ମୂଳପାଠ, ଅନ୍ୱୟ ଓ ଭାବାର୍ଥ ଅଂଶ"
                binding.tvModeSubtitle.text = "ପଦ-ଅନ୍ୱୟ ଶିକ୍ଷଣ ବିଭାଗରେ ନୂତନ ପଦ ସଂଯୋଜିତ ହେବ।"
                refreshDynamicSpinnersFor(TYPE_ORIGINAL_SECTION)
                showField(0, "ପଦ / ଅଂଶ ଶୀର୍ଷକ *", prefillTitle)
                showField(1, "ମୂଳପାଠ (Original Verse/Prose) *", minLines = 3)
                showField(2, "ସରଳାର୍ଥ (Simple Meaning) *", minLines = 2)
                showField(3, "ଭାବାର୍ଥ ଓ ବ୍ୟାଖ୍ୟା", minLines = 2)
            }

            TYPE_DICTIONARY -> {
                binding.toolbar.title = "ନୂତନ ଅଭିଧାନ ଶବ୍ଦ"
                binding.tvModeBadge.text = "ଓଡ଼ିଆ ଅଭିଧାନ"
                binding.tvModeTitle.text = "ସାହିତ୍ୟିକ ଶବ୍ଦ ଓ ଅର୍ଥ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "ପଦ-ଅନ୍ୱୟ ଓ ଶବ୍ଦାର୍ଥ ସନ୍ଧାନରେ ତୁରନ୍ତ ଉପଲବ୍ଧ ହେବ।"
                showField(0, "ଓଡ଼ିଆ ଶବ୍ଦ *", prefillTitle)
                showField(1, "ଇଂରାଜୀ ଉଚ୍ଚାରଣ (Transliteration)")
                showField(2, "ପଦ ବିଭାଗ (ବିଶେଷ୍ୟ / ବିଶେଷଣ / କ୍ରିୟା / ଅବ୍ୟୟ)")
                showField(3, "ସରଳ ଅର୍ଥ *", minLines = 2)
                showField(4, "ସାହିତ୍ୟିକ ପ୍ରୟୋଗ / ଉଦାହରଣ", minLines = 2)
                showField(5, "ପ୍ରତିଶବ୍ଦ (Synonyms)")
                showField(6, "ବିପରୀତ ଶବ୍ଦ (Antonyms)")
            }

            TYPE_GRAMMAR -> {
                binding.toolbar.title = "ନୂତନ ବ୍ୟାକରଣ ଅଧ୍ୟାୟ"
                binding.tvModeBadge.text = "ଓଡ଼ିଆ ବ୍ୟାକରଣ"
                binding.tvModeTitle.text = "ବ୍ୟାକରଣ ନିୟମ ଓ ଉଦାହରଣ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "ଛାତ୍ରଛାତ୍ରୀଙ୍କ ଅଭ୍ୟାସ ପାଇଁ ନୂତନ ବ୍ୟାକରଣ ସୂତ୍ର ଯୋଡ଼ାଯିବ।"
                showField(0, "ଅଧ୍ୟାୟ ଶୀର୍ଷକ (ଓଡ଼ିଆ) *", prefillTitle)
                showField(1, "Chapter Title (English)")
                showField(2, "ବିଭାଗ (ଧ୍ୱନି / ଶବ୍ଦ / ବାକ୍ୟ / ଛନ୍ଦ / ଅଳଙ୍କାର)")
                showField(3, "ସଂଜ୍ଞା (Definition) *", minLines = 2)
                showField(4, "ନିୟମାବଳୀ (Rules)", minLines = 3)
                showField(5, "ଉଦାହରଣ (Examples)", minLines = 2)
            }

            TYPE_THEORY -> {
                binding.toolbar.title = "ନୂତନ ସାହିତ୍ୟତତ୍ତ୍ୱ"
                binding.tvModeBadge.text = "ସାହିତ୍ୟତତ୍ତ୍ୱ"
                binding.tvModeTitle.text = "ପ୍ରାଚ୍ୟ / ପାଶ୍ଚାତ୍ୟ / ଗବେଷଣା ତତ୍ତ୍ୱ"
                binding.tvModeSubtitle.text = "UGC NET ଓ MA ସ୍ତରୀୟ ସମାଲୋଚନା ତତ୍ତ୍ୱ କୋଷ।"
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "ତତ୍ତ୍ୱ ବିଭାଗ",
                    THEORY_CATEGORIES.map { it.second }, 0
                )
                showField(0, "ସାହିତ୍ୟତତ୍ତ୍ୱ ଶୀର୍ଷକ (ଓଡ଼ିଆ) *", prefillTitle)
                showField(1, "English Title")
                showField(2, "ପ୍ରବକ୍ତା / ଆଚାର୍ଯ୍ୟ (Theorist)")
                showField(3, "ମୂଳ ସାରାଂଶ ଓ ବିସ୍ତୃତ ଆଲୋଚନା *", minLines = 3)
                showField(4, "ଓଡ଼ିଆ ସାହିତ୍ୟରେ ପ୍ରୟୋଗ / ଉଦାହରଣ", minLines = 2)
            }

            TYPE_AWARD_RECIPIENT -> {
                binding.toolbar.title = "ନୂତନ ପୁରସ୍କାର ବିଜେତା"
                binding.tvModeBadge.text = "ସାହିତ୍ୟ ପୁରସ୍କାର"
                binding.tvModeTitle.text = "ପୁରସ୍କାର ଓ ସମ୍ମାନ ବିଜେତା ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "ପୁରସ୍କାର ତାଲିକାରେ ନୂତନ ବିଜେତା ଓ କୃତି ସାମିଲ ହେବ।"
                refreshDynamicSpinnersFor(TYPE_AWARD_RECIPIENT)
                showField(0, "ପୁରସ୍କାର ବର୍ଷ (ଉଦା: 2024) *", "2024", inputType = InputType.TYPE_CLASS_NUMBER)
                showField(1, "ବିଜେତାଙ୍କ ନାମ (ଓଡ଼ିଆ) *", prefillTitle)
                showField(2, "Recipient Name (English)")
                showField(3, "ପୁରସ୍କୃତ କୃତି *")
            }

            TYPE_SYLLABUS -> {
                binding.toolbar.title = "ନୂତନ ପାଠ୍ୟକ୍ରମ ଏକକ"
                binding.tvModeBadge.text = "ପାଠ୍ୟକ୍ରମ (Syllabus)"
                binding.tvModeTitle.text = "ନୂତନ ପାଠ୍ୟକ୍ରମ ୟୁନିଟ୍ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "+୨, +୩, MA, B.Ed ବା UGC NET ପାଠ୍ୟକ୍ରମ ଯୋଡ଼ନ୍ତୁ।"
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "ପାଠ୍ୟକ୍ରମ ସ୍ତର",
                    SYLLABUS_LEVELS.map { it.second }, 0
                )
                showField(0, "ବିଶ୍ୱବିଦ୍ୟାଳୟ / ବୋର୍ଡ (ଉଦା: ଉତ୍କଳ / UGC)")
                showField(1, "ସେମିଷ୍ଟାର୍ / ପେପର୍ (ଉଦା: Paper-II / Sem-3)")
                showField(2, "ଏକକ ଶୀର୍ଷକ (Unit Title) *", prefillTitle)
                showField(3, "ପାଠ୍ୟ ବିଷୟବସ୍ତୁ *", minLines = 3)
            }

            TYPE_QUESTION -> {
                binding.toolbar.title = "ନୂତନ ପ୍ରଶ୍ନୋତ୍ତର ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeBadge.text = "ପରୀକ୍ଷା ପ୍ରଶ୍ନ ଭଣ୍ଡାର"
                binding.tvModeTitle.text = "ନୂତନ MCQ ବା ଦୀର୍ଘ ଉତ୍ତର ପ୍ରଶ୍ନ"
                binding.tvModeSubtitle.text = "PYQ ଭଣ୍ଡାର ଓ ଅଭ୍ୟାସ କ୍ୱିଜ୍‌ରେ ସାମିଲ ହେବ।"
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "ପ୍ରଶ୍ନର ପ୍ରକାର",
                    QUESTION_FORMATS.map { it.second }, 0
                )
                setSpinner(
                    binding.groupSpinner2, binding.tvSpinner2Label, binding.spinner2,
                    "ସଠିକ୍ ବିକଳ୍ପ (MCQ ପାଇଁ)",
                    listOf("କ (Option A)", "ଖ (Option B)", "ଗ (Option C)", "ଘ (Option D)"), 0
                )
                showField(0, "ପରୀକ୍ଷା ନାମ (ଉଦା: UGC NET / +3 / MA)")
                showField(1, "ବିଷୟ ଟ୍ୟାଗ୍ (ଉଦା: ରାଧାନାଥ ଯୁଗ)")
                showField(2, "ପ୍ରଶ୍ନ *", prefillTitle, minLines = 2)
                showField(3, "ବିକଳ୍ପ (କ) — MCQ ପାଇଁ")
                showField(4, "ବିକଳ୍ପ (ଖ) — MCQ ପାଇଁ")
                showField(5, "ବିକଳ୍ପ (ଗ) — MCQ ପାଇଁ")
                showField(6, "ବିକଳ୍ପ (ଘ) — MCQ ପାଇଁ")
                showField(7, "ଆଦର୍ଶ ଉତ୍ତର / ବ୍ୟାଖ୍ୟା *", minLines = 3)
                binding.spinner1.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                        val isMcq = pos == 0
                        val vis = if (isMcq) View.VISIBLE else View.GONE
                        binding.groupSpinner2.visibility = vis
                        tils[3].visibility = vis
                        tils[4].visibility = vis
                        tils[5].visibility = vis
                        tils[6].visibility = vis
                    }
                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            }

            TYPE_BOOKMARK -> {
                binding.toolbar.title = "ନୂତନ ବୁକ୍‌ମାର୍କ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeBadge.text = "ବୁକ୍‌ମାର୍କ"
                binding.tvModeTitle.text = "ପସନ୍ଦର ବିଷୟ ବୁକ୍‌ମାର୍କ କରନ୍ତୁ"
                binding.tvModeSubtitle.text = "ସାହିତ୍ୟିକ, ଯୁଗ ବା କୃତି ଖୋଜି ତାଲିକାରୁ ଚୟନ କରନ୍ତୁ।"
                showField(0, "ତାଲିକାରୁ ଖୋଜନ୍ତୁ (Filter by title)...", prefillTitle)
                rebuildBookmarkSpinner("")
                val watcher = object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        rebuildBookmarkSpinner(s?.toString().orEmpty())
                    }
                }
                field1Watcher = watcher
                ets[0].addTextChangedListener(watcher)
                binding.btnSave.text = "ବୁକ୍‌ମାର୍କ ସାଇତନ୍ତୁ"
            }

            TYPE_NOTE -> {
                val isEditing = editingNote != null || editingNoteId > 0L
                binding.toolbar.title = if (isEditing) "ଅଧ୍ୟୟନ ନୋଟ୍ ସମ୍ପାଦନା" else "ନୂତନ ଅଧ୍ୟୟନ ନୋଟ୍"
                binding.tvModeBadge.text = "ବ୍ୟକ୍ତିଗତ ନୋଟ୍"
                binding.tvModeTitle.text = if (isEditing) "ନୋଟ୍ ସମ୍ପାଦନା କରନ୍ତୁ" else "ନୂତନ ଅଧ୍ୟୟନ ନୋଟ୍ ଲେଖନ୍ତୁ"
                binding.tvModeSubtitle.text = linkedTitleArg.ifBlank { "ଆପଣଙ୍କର ଗବେଷଣା ଟିପ୍ପଣୀ ଓ ପରୀକ୍ଷା ସାରାଂଶ ଅଫଲାଇନ୍‌ରେ ସୁରକ୍ଷିତ ରହିବ।" }
                showField(0, "ନୋଟ୍ ଶୀର୍ଷକ *", prefillTitle)
                showField(1, "ଟ୍ୟାଗ୍ (ଉଦା: UGC NET, ସାରଳା ଦାସ)", linkedTypeArg)
                showField(2, "ଅଧ୍ୟୟନ ନୋଟ୍ *", minLines = 6)
            }

            TYPE_STUDY_GOAL -> {
                binding.toolbar.title = "ନୂତନ ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ"
                binding.tvModeBadge.text = "ଅଧ୍ୟୟନ ଯୋଜନା"
                binding.tvModeTitle.text = "ଦୈନିକ / ସାପ୍ତାହିକ ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ"
                binding.tvModeSubtitle.text = "ନିଜର ପ୍ରସ୍ତୁତି ପ୍ରଗତି ଟ୍ରାକ୍ କରିବା ପାଇଁ ଲକ୍ଷ୍ୟ ସ୍ଥିର କରନ୍ତୁ।"
                showField(0, "ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ (ଉଦା: ରାଧାନାଥ ଯୁଗ ଓ ଚିଲିକା ସମାପ୍ତ) *", prefillTitle)
                showField(1, "ପରୀକ୍ଷା ସ୍ତର (UGC NET / MA / BA / +2)", "UGC NET Odia")
                showField(2, "ଲକ୍ଷ୍ୟ ତାରିଖ (ଉଦା: ଆଜି / ଏହି ସପ୍ତାହ)", "ଏହି ସପ୍ତାହ")
                showField(3, "ବିସ୍ତୃତ ବିବରଣୀ / ବିଷୟବସ୍ତୁ", minLines = 3)
            }

            TYPE_HIGHLIGHT_NOTE -> {
                binding.toolbar.title = "ନୋଟ୍ ଓ ହାଇଲାଇଟ୍ ସଂରକ୍ଷଣ"
                binding.tvModeBadge.text = "ପାଠକ ଟିପ୍ପଣୀ"
                binding.tvModeTitle.text = "ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ ଉଦ୍ଧୃତି ଓ ନୋଟ୍"
                binding.tvModeSubtitle.text = linkedTitleArg.ifBlank { "ପାଠକ ମୋଡ୍‌ରେ ପଠିତ ପ୍ରବନ୍ଧ ସହ ସଂଯୁକ୍ତ" }
                showField(0, "ନୋଟ୍ / ହାଇଲାଇଟ୍ ଶୀର୍ଷକ *", prefillTitle.ifBlank { linkedTitleArg })
                showField(1, "ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ ଟିପ୍ପଣୀ ବା ଉଦ୍ଧୃତି *", minLines = 5)
            }

            TYPE_REFERENCE -> {
                binding.toolbar.title = "ନୂତନ ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ"
                binding.tvModeBadge.text = "ଗ୍ରନ୍ଥସୂଚୀ ଓ ସନ୍ଦର୍ଭ"
                binding.tvModeTitle.text = "ଆଧାର ଗ୍ରନ୍ଥ / ଅଭିଲେଖ ଯୋଡ଼ନ୍ତୁ"
                binding.tvModeSubtitle.text = "ଗବେଷଣା ଓ ଉଦ୍ଧୃତି ପାଇଁ ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ ସଂଯୋଜିତ ହେବ।"
                showField(0, "ଗ୍ରନ୍ଥ / ପ୍ରବନ୍ଧ ଶୀର୍ଷକ *", prefillTitle)
                showField(1, "ଲେଖକ / ସଂସ୍ଥା *")
                showField(2, "ପ୍ରକାଶକ (Publisher)")
                showField(3, "ସଂସ୍କରଣ ଓ ବର୍ଷ")
                showField(4, "ବିଭାଗ (ସାହିତ୍ୟ ଇତିହାସ / ସମାଲୋଚନା)")
                showField(5, "ଅଭିଲେଖ / ସୂତ୍ର (ISBN / Archive)")
            }
        }
    }

    private fun refreshDynamicSpinnersFor(sourceChanged: String) {
        if (_binding == null) return
        when (currentType) {
            TYPE_WRITER -> if (sourceChanged == TYPE_PERIOD || sourceChanged == TYPE_WRITER) {
                val periodIdx = if (prefillId.isNotBlank()) {
                    cachedPeriods.indexOfFirst { it.id == prefillId }.coerceAtLeast(0)
                } else 0
                setSpinner(
                    binding.groupSpinner2, binding.tvSpinner2Label, binding.spinner2,
                    "ସାହିତ୍ୟ ଯୁଗ",
                    cachedPeriods.map { it.nameOdia }.ifEmpty { listOf("ସାଧାରଣ") },
                    periodIdx
                )
            }

            TYPE_WORK -> if (sourceChanged == TYPE_WRITER) {
                val writerIdx = if (prefillId.isNotBlank()) {
                    cachedWriters.indexOfFirst { it.id == prefillId }.coerceAtLeast(0)
                } else 0
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "ରଚୟିତା (ସାହିତ୍ୟିକ)",
                    cachedWriters.map { it.nameOdia }.ifEmpty { listOf("ଓଡ଼ିଆ ସାହିତ୍ୟିକ") },
                    writerIdx
                )
            }

            TYPE_ORIGINAL_SECTION -> if (sourceChanged == TYPE_ORIGINAL_SECTION) {
                val workIdx = if (prefillId.isNotBlank()) {
                    cachedWorks.indexOfFirst { it.id == prefillId }.coerceAtLeast(0)
                } else 0
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "କୃତି ଚୟନ",
                    cachedWorks.map { "${it.titleOdia} (${it.writerNameOdia})" }.ifEmpty { listOf("କୃତି ଲୋଡ୍ ହେଉଛି...") },
                    workIdx
                )
            }

            TYPE_AWARD_RECIPIENT -> if (sourceChanged == TYPE_AWARD_RECIPIENT || sourceChanged == TYPE_WRITER) {
                setSpinner(
                    binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
                    "ପୁରସ୍କାର ନାମ",
                    cachedAwards.map { it.nameOdia }.ifEmpty { listOf("ପୁରସ୍କାର ଲୋଡ୍ ହେଉଛି...") },
                    0
                )
                setSpinner(
                    binding.groupSpinner2, binding.tvSpinner2Label, binding.spinner2,
                    "ସଂଯୁକ୍ତ ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ (ଇଚ୍ଛାଧୀନ)",
                    listOf("(କୌଣସି ନୁହେଁ)") + cachedWriters.map { it.nameOdia },
                    0
                )
            }

            TYPE_BOOKMARK -> rebuildBookmarkSpinner(ets[0].text?.toString().orEmpty())
        }
    }

    private fun rebuildBookmarkSpinner(filterQuery: String) {
        val q = filterQuery.trim().lowercase()
        val list = mutableListOf<BookmarkCandidate>()
        cachedWriters.forEach {
            list.add(BookmarkCandidate("WRITER", it.id, "ସାହିତ୍ୟିକ: ${it.nameOdia} (${it.periodNameOdia})", it.nameOdia, it.periodNameOdia))
        }
        cachedPeriods.forEach {
            list.add(BookmarkCandidate("PERIOD", it.id, "ଯୁଗ: ${it.nameOdia} (${it.timeRangeOdia})", it.nameOdia, it.timeRangeOdia))
        }
        cachedWorks.forEach {
            list.add(BookmarkCandidate("WORK", it.id, "କୃତି: ${it.titleOdia} (${it.writerNameOdia})", it.titleOdia, it.writerNameOdia))
        }
        filteredBookmarkItems = list.filter { item ->
            q.isBlank() || item.label.lowercase().contains(q)
        }.take(250)

        setSpinner(
            binding.groupSpinner1, binding.tvSpinner1Label, binding.spinner1,
            "ବୁକ୍‌ମାର୍କ କରିବାକୁ ବିଷୟ ଚୟନ କରନ୍ତୁ (${AcademicUtils.toOdiaDigits(filteredBookmarkItems.size)})",
            filteredBookmarkItems.map { it.label }.ifEmpty { listOf("କୌଣସି ବିଷୟ ମିଳିଲା ନାହିଁ") },
            0
        )
    }

    private fun textOf(index: Int): String = ets[index].text?.toString()?.trim().orEmpty()

    private fun saveCurrentEntry() {
        tils.forEach { it.error = null }
        when (currentType) {
            TYPE_WRITER -> {
                val nameOdia = textOf(0)
                if (nameOdia.isBlank()) {
                    tils[0].error = "ଦୟାକରି ସାହିତ୍ୟିକଙ୍କ ନାମ ଲେଖନ୍ତୁ"
                    return
                }
                val nameEng = textOf(1).ifBlank { nameOdia }
                val title = textOf(2).ifBlank { "ଓଡ଼ିଆ ସାହିତ୍ୟିକ" }
                val lifespan = textOf(3).ifBlank { "ଅନୁସନ୍ଧାନାଧୀନ" }
                val genres = textOf(4).ifBlank { "ସାହିତ୍ୟ" }
                val majorWorks = textOf(5).ifBlank { "ପ୍ରମୁଖ ରଚନାବଳୀ" }
                val intro = textOf(6).ifBlank { "$nameOdia ଓଡ଼ିଆ ସାହିତ୍ୟର ଜଣେ ଉଲ୍ଲେଖନୀୟ ସାହିତ୍ୟିକ।" }
                val eraCode = ERA_OPTIONS.getOrElse(binding.spinner1.selectedItemPosition) { ERA_OPTIONS[2] }.first
                val selectedPeriod = cachedPeriods.getOrNull(binding.spinner2.selectedItemPosition)

                val sectionsJson = JSONArray().apply {
                    put(JSONObject().apply {
                        put("number", 1)
                        put("heading", "ପରିଚୟ ଓ ଜୀବନୀ")
                        put("body", intro)
                        put("quotation", "")
                        put("subPoints", JSONArray())
                    })
                    put(JSONObject().apply {
                        put("number", 2)
                        put("heading", "ପ୍ରମୁଖ ସାହିତ୍ୟ କୃତି")
                        put("body", majorWorks)
                        put("quotation", "")
                        put("subPoints", JSONArray())
                    })
                }.toString()
                val bioJson = JSONArray().apply {
                    put(JSONObject().put("label", "ନାମ").put("value", nameOdia))
                    put(JSONObject().put("label", "ଉପାଧି").put("value", title))
                    put(JSONObject().put("label", "ଜୀବନକାଳ").put("value", lifespan))
                    put(JSONObject().put("label", "ସାହିତ୍ୟ ଯୁଗ").put("value", selectedPeriod?.nameOdia ?: "ସାଧାରଣ"))
                    put(JSONObject().put("label", "ବିଭାଗ").put("value", genres))
                }.toString()

                vm.addWriter(
                    WriterEntity(
                        id = "custom_writer_${System.currentTimeMillis()}",
                        nameOdia = nameOdia,
                        nameEnglish = nameEng,
                        transliterationKeywords = "$nameOdia $nameEng $title",
                        academicArticleTitle = "$nameOdia — ସାହିତ୍ୟିକ ପରିଚୟ ଓ କୃତିତ୍ୱ",
                        literaryTitle = title,
                        titleAwardedBy = "ସ୍ୱ-ସଂଯୋଜିତ ଗବେଷଣା ତଥ୍ୟ",
                        aliases = "",
                        penName = "",
                        birthDateOdia = lifespan,
                        birthYearSort = 2000,
                        deathDateOdia = "",
                        lifespanOdia = lifespan,
                        birthPlaceOdia = "ଓଡ଼ିଶା",
                        fatherName = "",
                        motherName = "",
                        educationSummary = "",
                        professionSummary = "ସାହିତ୍ୟ ସାଧନା",
                        periodId = selectedPeriod?.id,
                        periodNameOdia = selectedPeriod?.nameOdia ?: "ଆଧୁନିକ ଓଡ଼ିଆ ସାହିତ୍ୟ",
                        eraGroup = eraCode,
                        genderCategory = "ସାଧାରଣ",
                        primaryGenres = genres,
                        firstWork = majorWorks.substringBefore(",").trim(),
                        lastWork = "",
                        majorWorksSummary = majorWorks,
                        awardsSummary = "",
                        literaryPhilosophy = intro,
                        verificationStatus = "PARTIALLY_DOCUMENTED",
                        verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                        modeShortIntro = intro,
                        modeSimpleDiscussion = "$intro\n\nପ୍ରମୁଖ କୃତି: $majorWorks",
                        modeDetailedDiscussion = "$intro\n\nପ୍ରମୁଖ କୃତି: $majorWorks",
                        modeResearchDiscussion = intro,
                        modeExamUsefulAnswer = "$nameOdia ($lifespan) — ପ୍ରମୁଖ କୃତି: $majorWorks",
                        modeWordByWordNote = majorWorks,
                        modeKeyFacts = "ଉପାଧି: $title • ଯୁଗ: ${selectedPeriod?.nameOdia ?: eraCode} • କୃତି: $majorWorks",
                        modeQuickRevision = "$nameOdia: $majorWorks",
                        articleSectionsJson = sectionsJson,
                        biographyTableJson = bioJson,
                        bibliographyJson = "[]",
                        characteristicsJson = "[]",
                        influencesText = "",
                        languageAndStyleText = "",
                        philosophyDetailedText = intro,
                        contributionDetailedText = intro,
                        comparisonWithContemporaries = "",
                        awardsDetailedText = "",
                        criticOpinionsText = "",
                        limitationsText = "",
                        conclusionText = intro,
                        referencesText = "ଉପଭୋକ୍ତାଙ୍କ ଦ୍ୱାରା ଅଫଲାଇନ୍ କୋଷରେ ସଂଯୋଜିତ",
                        featuredOrder = 999
                    )
                )
                Toast.makeText(requireContext(), "‘$nameOdia’ ସଫଳତାର ସହ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_WORK -> {
                val title = textOf(0)
                if (title.isBlank()) {
                    tils[0].error = "ଦୟାକରି କୃତିର ନାମ ଲେଖନ୍ତୁ"
                    return
                }
                val selectedWriter = cachedWriters.getOrNull(binding.spinner1.selectedItemPosition)
                val writerId = selectedWriter?.id ?: prefillId.ifBlank { "radhanath_ray" }
                val writerName = selectedWriter?.nameOdia ?: "ଓଡ଼ିଆ ସାହିତ୍ୟିକ"
                val year = textOf(3).ifBlank { "ଅଜ୍ଞାତ" }
                val summary = textOf(5).ifBlank { "$title — $writerName ଙ୍କ ଏକ ବିଶିଷ୍ଟ ରଚନା।" }
                val theme = textOf(4).ifBlank { summary }
                vm.addWork(
                    LiteraryWorkEntity(
                        id = "custom_work_${System.currentTimeMillis()}",
                        writerId = writerId,
                        writerNameOdia = writerName,
                        titleOdia = title,
                        titleEnglish = textOf(1).ifBlank { title },
                        genreOdia = textOf(2).ifBlank { "ସାହିତ୍ୟ କୃତି" },
                        compositionYear = year,
                        publicationYear = year,
                        editionNotes = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                        publisher = "",
                        isPublicDomain = false,
                        hasOriginalText = false,
                        copyrightNotice = "",
                        introduction = summary,
                        background = "",
                        titleSignificance = "",
                        coreTheme = theme,
                        storySummary = summary,
                        majorCharacters = "",
                        characterAnalysis = "",
                        emotionalTheme = "",
                        rasaAndBhava = "",
                        chhanda = "",
                        alankara = "",
                        languageAndStyle = "",
                        symbolsAndImagery = "",
                        socialConsciousness = "",
                        philosophicalConsciousness = "",
                        humanValues = "",
                        literaryImportance = summary,
                        criticalEvaluation = "",
                        limitations = "",
                        conclusion = summary,
                        referencesText = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                        verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(requireContext(), "‘$title’ କୃତି ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_PERIOD -> {
                val name = textOf(0)
                if (name.isBlank()) {
                    tils[0].error = "ଦୟାକରି ଯୁଗର ନାମ ଲେଖନ୍ତୁ"
                    return
                }
                val (catType, catLabel) = PERIOD_CATEGORIES.getOrElse(binding.spinner1.selectedItemPosition) { PERIOD_CATEGORIES[0] }
                val major = textOf(3)
                val summary = textOf(4).ifBlank { "$name ବିଷୟରେ ଅଧ୍ୟୟନ ଟିପ୍ପଣୀ।" }
                vm.addPeriod(
                    LiteraryPeriodEntity(
                        id = "custom_period_${System.currentTimeMillis()}",
                        orderIndex = nextOrder,
                        nameOdia = name,
                        nameEnglish = textOf(1).ifBlank { name },
                        categoryType = catType,
                        categoryLabelOdia = catLabel,
                        timeRangeOdia = textOf(2).ifBlank { "ସମକାଳୀନ" },
                        startYearApprox = 2000,
                        summaryOdia = summary,
                        historicalBackground = summary,
                        socialConditions = "",
                        politicalBackground = "",
                        religiousInfluences = "",
                        literaryCharacteristics = summary,
                        languageStyle = "",
                        majorWritersSummary = major,
                        majorWorksSummary = major,
                        literaryMovementsNote = "",
                        contributions = summary,
                        limitations = "",
                        scholarlyDebates = "",
                        examNotes = "$name • $major",
                        referencesText = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ",
                        verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(requireContext(), "‘$name’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_ORIGINAL_SECTION -> {
                val title = textOf(0)
                val mula = textOf(1)
                if (title.isBlank()) {
                    tils[0].error = "ଶୀର୍ଷକ ଲେଖନ୍ତୁ"
                    return
                }
                if (mula.isBlank()) {
                    tils[1].error = "ମୂଳପାଠ ଲେଖନ୍ତୁ"
                    return
                }
                val wk = cachedWorks.getOrNull(binding.spinner1.selectedItemPosition)
                if (wk == null) {
                    Toast.makeText(requireContext(), "କୃତି ତାଲିକା ଲୋଡ୍ ହେଉଛି", Toast.LENGTH_SHORT).show()
                    return
                }
                val saralartha = textOf(2).ifBlank { mula }
                val bhabartha = textOf(3).ifBlank { saralartha }
                vm.addOriginalTextSection(
                    OriginalTextSectionEntity(
                        id = "custom_sec_${System.currentTimeMillis()}",
                        workId = wk.id,
                        sectionNumber = 99,
                        sectionTitle = title,
                        mulaPatha = mula,
                        shabdarthaJson = "[]",
                        padartha = saralartha,
                        anwaya = mula,
                        gadyarupa = saralartha,
                        saralartha = saralartha,
                        bhabartha = bhabartha,
                        saramarma = bhabartha,
                        byakhya = bhabartha,
                        samalochana = "",
                        rasaChhandaAlankara = ""
                    )
                )
                Toast.makeText(requireContext(), "ମୂଳପାଠ ଅଂଶ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_DICTIONARY -> {
                val word = textOf(0)
                val meaning = textOf(3)
                if (word.isBlank()) {
                    tils[0].error = "ଶବ୍ଦ ଲେଖନ୍ତୁ"
                    return
                }
                if (meaning.isBlank()) {
                    tils[3].error = "ସରଳ ଅର୍ଥ ଲେଖନ୍ତୁ"
                    return
                }
                vm.addDictionaryWord(
                    DictionaryWordEntity(
                        id = "custom_word_${System.currentTimeMillis()}",
                        wordOdia = word,
                        transliteration = textOf(1).ifBlank { word },
                        partOfSpeech = textOf(2).ifBlank { "ବିଶେଷ୍ୟ" },
                        spellingVariants = "",
                        simpleMeaning = meaning,
                        contextualMeaning = meaning,
                        literaryUsage = textOf(4).ifBlank { meaning },
                        synonyms = textOf(5),
                        antonyms = textOf(6)
                    )
                )
                Toast.makeText(requireContext(), "‘$word’ ଅଭିଧାନରେ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_GRAMMAR -> {
                val title = textOf(0)
                val def = textOf(3)
                if (title.isBlank()) {
                    tils[0].error = "ଅଧ୍ୟାୟ ଶୀର୍ଷକ ଲେଖନ୍ତୁ"
                    return
                }
                if (def.isBlank()) {
                    tils[3].error = "ସଂଜ୍ଞା ଲେଖନ୍ତୁ"
                    return
                }
                vm.addGrammarChapter(
                    GrammarChapterEntity(
                        id = "custom_grammar_${System.currentTimeMillis()}",
                        chapterOrder = nextOrder,
                        titleOdia = title,
                        titleEnglish = textOf(1).ifBlank { title },
                        categoryOdia = textOf(2).ifBlank { "ଓଡ଼ିଆ ବ୍ୟାକରଣ" },
                        definitionOdia = def,
                        rulesOdia = textOf(4).ifBlank { def },
                        examplesOdia = textOf(5),
                        exercisesJson = "[]"
                    )
                )
                Toast.makeText(requireContext(), "‘$title’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_THEORY -> {
                val title = textOf(0)
                val summary = textOf(3)
                if (title.isBlank()) {
                    tils[0].error = "ଶୀର୍ଷକ ଲେଖନ୍ତୁ"
                    return
                }
                if (summary.isBlank()) {
                    tils[3].error = "ଆଲୋଚନା ଲେଖନ୍ତୁ"
                    return
                }
                val (catCode, catLabel) = THEORY_CATEGORIES.getOrElse(binding.spinner1.selectedItemPosition) { THEORY_CATEGORIES[0] }
                vm.addTheory(
                    LiteraryTheoryEntity(
                        id = "custom_theory_${System.currentTimeMillis()}",
                        orderIndex = nextOrder,
                        moduleCategory = catCode,
                        moduleLabelOdia = catLabel,
                        titleOdia = title,
                        titleEnglish = textOf(1).ifBlank { title },
                        theoristName = textOf(2).ifBlank { "ଆଚାର୍ଯ୍ୟ" },
                        eraOrPeriod = "ଶାସ୍ତ୍ରୀୟ / ଆଧୁନିକ",
                        summaryOdia = summary,
                        detailedExplanation = summary,
                        odiaExamples = textOf(4),
                        criticalRelevance = summary,
                        referencesText = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(requireContext(), "‘$title’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_AWARD_RECIPIENT -> {
                val year = textOf(0).toIntOrNull() ?: 2024
                val name = textOf(1)
                if (name.isBlank()) {
                    tils[1].error = "ବିଜେତାଙ୍କ ନାମ ଲେଖନ୍ତୁ"
                    return
                }
                val award = cachedAwards.getOrNull(binding.spinner1.selectedItemPosition)
                if (award == null) {
                    Toast.makeText(requireContext(), "ପୁରସ୍କାର ତାଲିକା ଲୋଡ୍ ହେଉଛି", Toast.LENGTH_SHORT).show()
                    return
                }
                val writerIdx = binding.spinner2.selectedItemPosition - 1
                val linkedId = cachedWriters.getOrNull(writerIdx)?.id
                vm.addAwardRecipient(
                    AwardRecipientEntity(
                        id = "custom_rec_${System.currentTimeMillis()}",
                        awardId = award.id,
                        awardYear = year,
                        recipientNameOdia = name,
                        recipientNameEnglish = textOf(2).ifBlank { name },
                        awardedWorkOdia = textOf(3).ifBlank { "ସାମଗ୍ରିକ ଅବଦାନ" },
                        linkedWriterId = linkedId
                    )
                )
                Toast.makeText(requireContext(), "‘$name’ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_SYLLABUS -> {
                val unit = textOf(2)
                val chapters = textOf(3)
                if (unit.isBlank()) {
                    tils[2].error = "ଏକକ ଶୀର୍ଷକ ଲେଖନ୍ତୁ"
                    return
                }
                if (chapters.isBlank()) {
                    tils[3].error = "ପାଠ୍ୟ ବିଷୟବସ୍ତୁ ଲେଖନ୍ତୁ"
                    return
                }
                val (code, label) = SYLLABUS_LEVELS.getOrElse(binding.spinner1.selectedItemPosition) { SYLLABUS_LEVELS[0] }
                vm.addSyllabus(
                    SyllabusEntity(
                        id = "custom_syl_${System.currentTimeMillis()}",
                        levelCode = code,
                        levelLabelOdia = label,
                        universityName = textOf(0).ifBlank { "ଓଡ଼ିଶା ବିଶ୍ୱବିଦ୍ୟାଳୟ" },
                        courseName = label,
                        semesterOrPaper = textOf(1).ifBlank { "Custom Unit" },
                        unitTitle = unit,
                        chaptersSummary = chapters,
                        linkedPeriodIds = "",
                        linkedWriterIds = "",
                        syllabusVersion = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(requireContext(), "‘$unit’ ପାଠ୍ୟକ୍ରମରେ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_QUESTION -> {
                val qText = textOf(2)
                if (qText.isBlank()) {
                    tils[2].error = "ଦୟାକରି ପ୍ରଶ୍ନ ଲେଖନ୍ତୁ"
                    return
                }
                val fmt = QUESTION_FORMATS.getOrElse(binding.spinner1.selectedItemPosition) { QUESTION_FORMATS[0] }.first
                val desc = textOf(7)
                vm.addQuestion(
                    QuestionEntity(
                        id = "custom_q_${System.currentTimeMillis()}",
                        linkedType = "GENERAL",
                        linkedId = "custom",
                        questionFormat = fmt,
                        marksWeight = if (fmt == "MCQ") 2 else 10,
                        examName = textOf(0).ifBlank { "ସ୍ୱ-ଅଭ୍ୟାସ" },
                        examYear = 2025,
                        isOfficialPyq = false,
                        subjectTagOdia = textOf(1).ifBlank { "ଓଡ଼ିଆ ସାହିତ୍ୟ" },
                        questionText = qText,
                        optionA = textOf(3).ifBlank { "ବିକଳ୍ପ କ" },
                        optionB = textOf(4).ifBlank { "ବିକଳ୍ପ ଖ" },
                        optionC = textOf(5).ifBlank { "ବିକଳ୍ପ ଗ" },
                        optionD = textOf(6).ifBlank { "ବିକଳ୍ପ ଘ" },
                        correctOptionIndex = binding.spinner2.selectedItemPosition.coerceIn(0, 3),
                        descriptiveAnswer = desc,
                        explanation = desc.ifBlank { "ଉପଭୋକ୍ତାଙ୍କ ଦ୍ୱାରା ସଂଯୋଜିତ" },
                        sourceCitation = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(requireContext(), "ନୂତନ ପ୍ରଶ୍ନ ସଫଳତାର ସହ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_BOOKMARK -> {
                val chosen = filteredBookmarkItems.getOrNull(binding.spinner1.selectedItemPosition)
                if (chosen == null) {
                    Toast.makeText(requireContext(), "ଦୟାକରି ଏକ ବିଷୟ ଚୟନ କରନ୍ତୁ", Toast.LENGTH_SHORT).show()
                    return
                }
                vm.addBookmark(
                    BookmarkEntity(
                        itemType = chosen.itemType,
                        itemId = chosen.itemId,
                        title = chosen.title,
                        subtitle = chosen.subtitle
                    )
                )
                Toast.makeText(requireContext(), "ବୁକ୍‌ମାର୍କ ସାଇତାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_NOTE -> {
                val title = textOf(0)
                val tags = textOf(1)
                val content = textOf(2)
                if (title.isBlank() && content.isBlank()) {
                    tils[0].error = "ଶୀର୍ଷକ ବା ନୋଟ୍ ଲେଖନ୍ତୁ"
                    return
                }
                val existing = editingNote
                vm.saveNote(
                    PersonalNoteEntity(
                        id = existing?.id ?: 0L,
                        linkedItemType = existing?.linkedItemType ?: linkedTypeArg.ifBlank { "GENERAL" },
                        linkedItemId = existing?.linkedItemId ?: prefillId,
                        linkedItemTitle = existing?.linkedItemTitle ?: linkedTitleArg,
                        title = title.ifBlank { "ଶୀର୍ଷକହୀନ ନୋଟ୍" },
                        content = content,
                        tags = tags,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                Toast.makeText(requireContext(), "ନୋଟ୍ ସୁରକ୍ଷିତ ହେଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_STUDY_GOAL -> {
                val title = textOf(0)
                if (title.isBlank()) {
                    tils[0].error = "ଦୟାକରି ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ ଲେଖନ୍ତୁ"
                    return
                }
                vm.saveStudyGoal(
                    StudyGoalEntity(
                        title = title,
                        targetExam = textOf(1).ifBlank { "UGC NET Odia" },
                        targetDateLabel = textOf(2).ifBlank { "ଏହି ସପ୍ତାହ" },
                        dailyMinutesTarget = 60,
                        completedMinutesToday = 0,
                        subjectsSummary = textOf(3),
                        revisionNotes = "",
                        isCompleted = false
                    )
                )
                Toast.makeText(requireContext(), "ଅଧ୍ୟୟନ ଲକ୍ଷ୍ୟ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_HIGHLIGHT_NOTE -> {
                val title = textOf(0).ifBlank { linkedTitleArg }
                val noteBody = textOf(1)
                if (noteBody.isBlank()) {
                    tils[1].error = "ଟିପ୍ପଣୀ ବା ଉଦ୍ଧୃତି ଲେଖନ୍ତୁ"
                    return
                }
                val itemType = linkedTypeArg.ifBlank { "GENERAL" }
                val itemId = prefillId
                val itemTitle = linkedTitleArg.ifBlank { title }
                vm.saveNote(
                    PersonalNoteEntity(
                        linkedItemType = itemType,
                        linkedItemId = itemId,
                        linkedItemTitle = itemTitle,
                        title = title.ifBlank { itemTitle },
                        content = noteBody,
                        tags = itemType
                    )
                )
                vm.addHighlight(
                    HighlightEntity(
                        itemType = itemType,
                        itemId = itemId,
                        itemTitle = itemTitle,
                        sectionTitle = title.ifBlank { itemTitle },
                        highlightedText = noteBody,
                        noteText = noteBody,
                        colorHex = "#C4922B"
                    )
                )
                Toast.makeText(requireContext(), "ନୋଟ୍ ଓ ହାଇଲାଇଟ୍ ସୁରକ୍ଷିତ ହେଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }

            TYPE_REFERENCE -> {
                val title = textOf(0)
                val author = textOf(1)
                if (title.isBlank()) {
                    tils[0].error = "ଗ୍ରନ୍ଥ ଶୀର୍ଷକ ଲେଖନ୍ତୁ"
                    return
                }
                if (author.isBlank()) {
                    tils[1].error = "ଲେଖକ / ସଂସ୍ଥା ଲେଖନ୍ତୁ"
                    return
                }
                vm.addReference(
                    ReferenceSourceEntity(
                        id = "custom_ref_${System.currentTimeMillis()}",
                        author = author,
                        title = title,
                        publisher = textOf(2).ifBlank { "ସ୍ୱ-ସଂଯୋଜିତ" },
                        editionAndYear = textOf(3).ifBlank { "୨୦୨୫" },
                        categoryOdia = textOf(4).ifBlank { "ଗବେଷଣା ସନ୍ଦର୍ଭ" },
                        urlOrArchive = textOf(5),
                        verificationDate = "ଉପଭୋକ୍ତା ସଂଯୋଜିତ"
                    )
                )
                Toast.makeText(requireContext(), "‘$title’ ସନ୍ଦର୍ଭରେ ଯୋଡ଼ାଗଲା!", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
        }
    }

    override fun onDestroyView() {
        field1Watcher = null
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TYPE_CHOOSER = "CHOOSER"
        const val TYPE_WRITER = "WRITER"
        const val TYPE_WORK = "WORK"
        const val TYPE_PERIOD = "PERIOD"
        const val TYPE_ORIGINAL_SECTION = "ORIGINAL_SECTION"
        const val TYPE_DICTIONARY = "DICTIONARY"
        const val TYPE_GRAMMAR = "GRAMMAR"
        const val TYPE_THEORY = "THEORY"
        const val TYPE_AWARD_RECIPIENT = "AWARD_RECIPIENT"
        const val TYPE_SYLLABUS = "SYLLABUS"
        const val TYPE_QUESTION = "QUESTION"
        const val TYPE_BOOKMARK = "BOOKMARK"
        const val TYPE_NOTE = "NOTE"
        const val TYPE_STUDY_GOAL = "STUDY_GOAL"
        const val TYPE_HIGHLIGHT_NOTE = "HIGHLIGHT_NOTE"
        const val TYPE_REFERENCE = "REFERENCE"

        private val ERA_OPTIONS = listOf(
            "ANCIENT" to "ପ୍ରାଚୀନ",
            "MEDIEVAL" to "ମଧ୍ୟଯୁଗୀୟ",
            "MODERN" to "ଆଧୁନିକ",
            "CONTEMPORARY" to "ସମକାଳୀନ"
        )
        private val PERIOD_CATEGORIES = listOf(
            "HISTORICAL_ERA" to "ଐତିହାସିକ ଯୁଗ",
            "LITERARY_MOVEMENT" to "ସାହିତ୍ୟିକ ଆନ୍ଦୋଳନ",
            "GENRE_THEMATIC" to "ବିଭାଗ ଓ ବିଷୟଧାରା"
        )
        private val THEORY_CATEGORIES = listOf(
            "BHASHATATWA" to "ଓଡ଼ିଆ ଭାଷାତତ୍ତ୍ୱ",
            "KAVYATATWA" to "କାବ୍ୟତତ୍ତ୍ୱ",
            "PRACHYA" to "ପ୍ରାଚ୍ୟ ତତ୍ତ୍ୱ",
            "PASCHATYA" to "ପାଶ୍ଚାତ୍ୟ ତତ୍ତ୍ୱ",
            "RESEARCH_METHODOLOGY" to "ଗବେଷଣା ପଦ୍ଧତି"
        )
        private val SYLLABUS_LEVELS = listOf(
            "PLUS2" to "+୨ CHSE",
            "BA" to "+୩ / BA",
            "MA" to "MA / PG",
            "BED" to "B.Ed / OSSTET",
            "UGC_NET" to "UGC NET / OPSC / SSB"
        )
        private val QUESTION_FORMATS = listOf(
            "MCQ" to "ବହୁବିକଳ୍ପ (MCQ)",
            "DESCRIPTIVE" to "ଦୀର୍ଘ / ସଂକ୍ଷିପ୍ତ ଉତ୍ତର"
        )
    }
}
