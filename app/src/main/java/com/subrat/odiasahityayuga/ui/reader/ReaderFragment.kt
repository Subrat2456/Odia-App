package com.subrat.odiasahityayuga.ui.reader

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentReaderBinding
import com.subrat.odiasahityayuga.data.entities.HighlightEntity
import com.subrat.odiasahityayuga.data.entities.PersonalNoteEntity
import com.subrat.odiasahityayuga.data.local.AppThemeMode
import com.subrat.odiasahityayuga.data.local.ReaderSettings
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class ReaderFragment : Fragment(), TextToSpeech.OnInitListener {

    private var _binding: FragmentReaderBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var itemType: String = "WRITER"
    private var itemId: String = ""
    private var articleTitle: String = ""
    private var articleSubtitle: String = ""
    private var paragraphs: List<Pair<String, String>> = emptyList()

    private var isBookmarked = false
    private var isFullScreen = false
    private var isAutoScrolling = false
    private var autoScrollJob: Job? = null
    private var activeSearchQuery = ""
    private var currentSettings = ReaderSettings()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isSpeaking = false
    private var restoredScroll = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReaderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        itemType = arguments?.getString("itemType") ?: "WRITER"
        itemId = arguments?.getString("itemId").orEmpty()

        tts = TextToSpeech(requireContext().applicationContext, this)

        setupToolbarAndControls()
        observeSettingsAndBookmark()
        loadArticleContent()
    }

    private fun setupToolbarAndControls() {
        binding.btnReaderBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnReaderSearchToggle.setOnClickListener {
            binding.readerSearchBar.visibility =
                if (binding.readerSearchBar.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        binding.etReaderSearch.doAfterTextChanged {
            activeSearchQuery = it?.toString().orEmpty().trim()
            renderArticleParagraphs()
        }
        binding.btnReaderBookmark.setOnClickListener {
            if (itemId.isNotBlank()) {
                vm.toggleBookmark(itemType, itemId, articleTitle, articleSubtitle, isBookmarked)
            }
        }
        binding.btnReaderSettings.setOnClickListener {
            findNavController().navigate(R.id.settingsFragment)
        }
        binding.btnReaderTts.setOnClickListener {
            toggleSpeech()
        }
        binding.btnReaderThemeCycle.setOnClickListener {
            val modes = AppThemeMode.entries
            val next = modes[(modes.indexOf(currentSettings.themeMode) + 1) % modes.size]
            vm.setThemeMode(next)
            Toast.makeText(requireContext(), "ଥିମ୍: ${next.labelOdia}", Toast.LENGTH_SHORT).show()
        }
        binding.btnFontMinus.setOnClickListener {
            vm.setFontSize((currentSettings.fontSizeSp - 2f).coerceAtLeast(12f))
        }
        binding.btnFontPlus.setOnClickListener {
            vm.setFontSize((currentSettings.fontSizeSp + 2f).coerceAtMost(36f))
        }
        binding.btnAutoScroll.setOnClickListener {
            toggleAutoScroll()
        }
        binding.btnAddHighlightNote.setOnClickListener {
            showAddHighlightOrNoteDialog()
        }
        binding.btnExportPdf.setOnClickListener {
            exportPdf()
        }
        binding.btnPrintArticle.setOnClickListener {
            AcademicUtils.printAcademicContent(
                requireContext(),
                articleTitle.ifBlank { "odia_sahitya" },
                articleTitle,
                buildFullPlainText()
            )
        }
        binding.btnShareArticle.setOnClickListener {
            AcademicUtils.shareText(requireContext(), articleTitle, buildFullPlainText().take(2500))
        }
        binding.btnFullscreenToggle.setOnClickListener {
            isFullScreen = !isFullScreen
            binding.readerTopBar.visibility = if (isFullScreen) View.GONE else View.VISIBLE
            binding.btnFullscreenToggle.text = if (isFullScreen) "ସାଧାରଣ" else "ଫୁଲ୍-ସ୍କ୍ରିନ୍"
        }

        binding.readerScrollView.setOnScrollChangeListener { v, _, scrollY, _, _ ->
            val child = (v as ViewGroup).getChildAt(0) ?: return@setOnScrollChangeListener
            val maxScroll = (child.height - v.height).coerceAtLeast(1)
            val pct = ((scrollY * 100) / maxScroll).coerceIn(0, 100)
            binding.readerProgressBar.progress = pct
        }
    }

    private fun observeSettingsAndBookmark() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.readerSettings.collect { s ->
                        currentSettings = s
                        applyReaderThemeAndTypography()
                    }
                }
                launch {
                    vm.repository.isBookmarked(itemType, itemId).collect { bm ->
                        isBookmarked = bm
                        binding.btnReaderBookmark.setImageResource(
                            if (bm) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                        )
                    }
                }
            }
        }
    }

    private fun loadArticleContent() {
        viewLifecycleOwner.lifecycleScope.launch {
            val built = mutableListOf<Pair<String, String>>()
            when (itemType) {
                "WRITER" -> {
                    val w = vm.repository.getWriterById(itemId)
                    if (w != null) {
                        articleTitle = w.academicArticleTitle.ifBlank { "${w.nameOdia}ଙ୍କ କୃତି ଓ କୃତିତ୍ୱ" }
                        articleSubtitle = "${w.nameOdia} • ${w.periodNameOdia} • ${w.lifespanOdia}"
                        built.add("ସଂକ୍ଷିପ୍ତ ପରିଚୟ" to w.modeShortIntro)
                        val sections = AcademicUtils.parseArticleSections(w.articleSectionsJson)
                        sections.forEach { sec ->
                            val sb = StringBuilder(sec.body)
                            if (sec.quotation.isNotBlank()) sb.append("\n\n“${sec.quotation}”")
                            if (sec.subPoints.isNotEmpty()) {
                                sb.append("\n\n")
                                sec.subPoints.forEach { sb.append("• $it\n") }
                            }
                            built.add("${AcademicUtils.toOdiaDigits(sec.number)}. ${sec.heading}" to sb.toString().trim())
                        }
                        if (w.languageAndStyleText.isNotBlank()) built.add("ଭାଷା ଓ ଶୈଳୀ" to w.languageAndStyleText)
                        if (w.contributionDetailedText.isNotBlank()) built.add("ସାହିତ୍ୟିକ ଅବଦାନ" to w.contributionDetailedText)
                        if (w.criticOpinionsText.isNotBlank()) built.add("ସମାଲୋଚକଙ୍କ ମତାମତ" to w.criticOpinionsText)
                        if (w.conclusionText.isNotBlank()) built.add("ଉପସଂହାର" to w.conclusionText)
                        if (w.referencesText.isNotBlank()) built.add("ପ୍ରାମାଣିକ ସନ୍ଦର୍ଭ" to w.referencesText)
                    }
                }
                "PERIOD" -> {
                    val p = vm.repository.observePeriod(itemId).firstOrNull()
                    if (p != null) {
                        articleTitle = p.nameOdia
                        articleSubtitle = "${p.nameEnglish} • ${p.timeRangeOdia}"
                        built.add("ପରିଚୟ" to p.summaryOdia)
                        built.add("ଐତିହାସିକ ପୃଷ୍ଠଭୂମି" to p.historicalBackground)
                        built.add("ସାମାଜିକ ଓ ରାଜନୈତିକ ଅବସ୍ଥା" to "${p.socialConditions}\n\n${p.politicalBackground}")
                        built.add("ଧାର୍ମିକ ପ୍ରଭାବ" to p.religiousInfluences)
                        built.add("ସାହିତ୍ୟିକ ବୈଶିଷ୍ଟ୍ୟ ଓ ଭାଷା" to "${p.literaryCharacteristics}\n\n${p.languageStyle}")
                        built.add("ପ୍ରମୁଖ ସାହିତ୍ୟିକ ଓ କୃତି" to "${p.majorWritersSummary}\n\n${p.majorWorksSummary}")
                        built.add("ଅବଦାନ ଓ ସୀମାବଦ୍ଧତା" to "${p.contributions}\n\n${p.limitations}")
                        built.add("ଗବେଷକଙ୍କ ମତଭେଦ" to p.scholarlyDebates)
                        built.add("ପରୀକ୍ଷା ଉପଯୋଗୀ ତଥ୍ୟ" to p.examNotes)
                        built.add("ସନ୍ଦର୍ଭ" to p.referencesText)
                    }
                }
                "WORK" -> {
                    val wk = vm.repository.observeWork(itemId).firstOrNull()
                    if (wk != null) {
                        articleTitle = wk.titleOdia
                        articleSubtitle = "${wk.writerNameOdia} • ${wk.genreOdia} • ${wk.publicationYear}"
                        built.add("ପରିଚୟ ଓ ପୃଷ୍ଠଭୂମି" to "${wk.introduction}\n\n${wk.background}")
                        built.add("ନାମକରଣ ଓ ମୂଳ ବିଷୟ" to "${wk.titleSignificance}\n\n${wk.coreTheme}")
                        built.add("ସାରାଂଶ" to wk.storySummary)
                        built.add("ଚରିତ୍ର ବିଶ୍ଳେଷଣ" to "${wk.majorCharacters}\n\n${wk.characterAnalysis}")
                        built.add("ରସ, ଛନ୍ଦ, ଅଳଙ୍କାର ଓ ଶୈଳୀ" to "${wk.rasaAndBhava}\n\nଛନ୍ଦ: ${wk.chhanda}\nଅଳଙ୍କାର: ${wk.alankara}\n${wk.languageAndStyle}")
                        built.add("ସାମାଜିକ ଓ ଦାର୍ଶନିକ ଚେତନା" to "${wk.socialConsciousness}\n\n${wk.philosophicalConsciousness}")
                        built.add("ସମାଲୋଚନା ଓ ଉପସଂହାର" to "${wk.criticalEvaluation}\n\n${wk.conclusion}")
                        built.add("ସନ୍ଦର୍ଭ" to wk.referencesText)
                    }
                }
            }
            paragraphs = built.filter { it.second.isNotBlank() }
            binding.tvReaderTopTitle.text = articleTitle
            renderArticleParagraphs()

            // Restore last saved scroll position
            if (!restoredScroll) {
                restoredScroll = true
                val hist = vm.repository.getHistoryItem(itemType, itemId)
                if (hist != null && hist.scrollPosition > 0) {
                    binding.readerScrollView.post {
                        binding.readerScrollView.scrollTo(0, hist.scrollPosition)
                    }
                }
            }
        }
    }

    private fun applyReaderThemeAndTypography() {
        val (bgRes, textRes) = when (currentSettings.themeMode) {
            AppThemeMode.LIGHT -> R.color.reader_light_bg to R.color.reader_light_text
            AppThemeMode.SEPIA -> R.color.reader_sepia_bg to R.color.reader_sepia_text
            AppThemeMode.DARK -> R.color.reader_dark_bg to R.color.reader_dark_text
            AppThemeMode.AMOLED -> R.color.reader_amoled_bg to R.color.reader_amoled_text
        }
        binding.readerRoot.setBackgroundColor(ContextCompat.getColor(requireContext(), bgRes))
        renderArticleParagraphs(ContextCompat.getColor(requireContext(), textRes))
    }

    private fun renderArticleParagraphs(overrideTextColor: Int? = null) {
        val container = binding.readerContentContainer
        container.removeAllViews()
        if (paragraphs.isEmpty()) return

        val textColor = overrideTextColor ?: ContextCompat.getColor(
            requireContext(),
            when (currentSettings.themeMode) {
                AppThemeMode.LIGHT -> R.color.reader_light_text
                AppThemeMode.SEPIA -> R.color.reader_sepia_text
                AppThemeMode.DARK -> R.color.reader_dark_text
                AppThemeMode.AMOLED -> R.color.reader_amoled_text
            }
        )
        val typeface = AcademicUtils.resolveTypeface(requireContext(), currentSettings.fontFamily)
        val density = resources.displayMetrics.density
        var totalMatches = 0

        // Title header inside article
        val titleTv = TextView(requireContext()).apply {
            text = articleTitle
            textSize = (currentSettings.fontSizeSp + 5f).coerceAtMost(40f)
            setTextColor(textColor)
            this.typeface = AcademicUtils.resolveTypeface(
                requireContext(),
                com.subrat.odiasahityayuga.data.local.ReaderFontFamily.NOTO_SERIF_ORIYA
            )
            setPadding(0, 0, 0, (8 * density).toInt())
        }
        container.addView(titleTv)

        val subTv = TextView(requireContext()).apply {
            text = articleSubtitle
            textSize = (currentSettings.fontSizeSp - 3f).coerceAtLeast(12f)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.gold_accent))
            setPadding(0, 0, 0, (18 * density).toInt())
        }
        container.addView(subTv)

        paragraphs.forEach { (heading, body) ->
            val headingTv = TextView(requireContext()).apply {
                text = heading
                textSize = (currentSettings.fontSizeSp + 1.5f).coerceAtMost(38f)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.gold_accent))
                this.typeface = typeface
                setPadding(0, (12 * density).toInt(), 0, (6 * density).toInt())
            }
            container.addView(headingTv)

            val bodyTv = TextView(requireContext()).apply {
                textSize = currentSettings.fontSizeSp
                setTextColor(textColor)
                setLineSpacing(0f, currentSettings.lineSpacingMultiplier)
                setTextIsSelectable(true)
                this.typeface = typeface
                setPadding(0, 0, 0, (currentSettings.paragraphSpacingDp * density).toInt())
            }
            if (activeSearchQuery.length >= 2) {
                val spannable = SpannableString(body)
                val lowerBody = body.lowercase()
                val lowerQ = activeSearchQuery.lowercase()
                var idx = lowerBody.indexOf(lowerQ)
                while (idx >= 0) {
                    totalMatches++
                    spannable.setSpan(
                        BackgroundColorSpan(Color.parseColor("#66C4922B")),
                        idx,
                        idx + lowerQ.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    idx = lowerBody.indexOf(lowerQ, idx + lowerQ.length)
                }
                bodyTv.text = spannable
            } else {
                bodyTv.text = body
            }
            container.addView(bodyTv)
        }

        if (activeSearchQuery.length >= 2) {
            binding.tvSearchMatchCount.text = "${AcademicUtils.toOdiaDigits(totalMatches)} ମିଳିଲା"
        } else {
            binding.tvSearchMatchCount.text = ""
        }
    }

    private fun toggleAutoScroll() {
        isAutoScrolling = !isAutoScrolling
        binding.btnAutoScroll.text = if (isAutoScrolling) "ବନ୍ଦ କରନ୍ତୁ" else "ଅଟୋ-ସ୍କ୍ରଲ୍"
        autoScrollJob?.cancel()
        if (isAutoScrolling) {
            autoScrollJob = viewLifecycleOwner.lifecycleScope.launch {
                while (isActive && isAutoScrolling) {
                    binding.readerScrollView.smoothScrollBy(0, 4)
                    delay(currentSettings.autoScrollSpeedMs.toLong())
                }
            }
        }
    }

    private fun showAddHighlightOrNoteDialog() {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etTitle = EditText(requireContext()).apply {
            hint = "ନୋଟ୍ / ହାଇଲାଇଟ୍ ଶୀର୍ଷକ"
            setText(articleTitle)
        }
        val etContent = EditText(requireContext()).apply {
            hint = "ଆପଣଙ୍କର ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ ଟିପ୍ପଣୀ ବା ଉଦ୍ଧୃତି ଲେଖନ୍ତୁ..."
            minLines = 3
        }
        layout.addView(etTitle)
        layout.addView(etContent)

        AlertDialog.Builder(requireContext())
            .setTitle("ନୋଟ୍ ଓ ହାଇଲାଇଟ୍ ସଂରକ୍ଷଣ")
            .setView(layout)
            .setPositiveButton("ସଂରକ୍ଷଣ କରନ୍ତୁ") { _, _ ->
                val noteBody = etContent.text.toString().trim()
                if (noteBody.isNotEmpty()) {
                    vm.saveNote(
                        PersonalNoteEntity(
                            linkedItemType = itemType,
                            linkedItemId = itemId,
                            linkedItemTitle = articleTitle,
                            title = etTitle.text.toString().trim().ifBlank { articleTitle },
                            content = noteBody,
                            tags = itemType
                        )
                    )
                    vm.addHighlight(
                        HighlightEntity(
                            itemType = itemType,
                            itemId = itemId,
                            itemTitle = articleTitle,
                            sectionTitle = etTitle.text.toString().trim().ifBlank { articleTitle },
                            highlightedText = noteBody,
                            noteText = noteBody,
                            colorHex = "#C4922B"
                        )
                    )
                    Toast.makeText(requireContext(), "ନୋଟ୍ ଓ ହାଇଲାଇଟ୍ ସୁରକ୍ଷିତ ହେଲା!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("ବାତିଲ୍", null)
            .show()
    }

    private fun exportPdf() {
        val text = buildFullPlainText()
        if (text.isBlank()) return
        runCatching {
            val file = AcademicUtils.exportArticleToPdf(
                requireContext(),
                "${itemType.lowercase()}_$itemId",
                articleTitle,
                text
            )
            Toast.makeText(
                requireContext(),
                "PDF ସଫଳତାର ସହ ପ୍ରସ୍ତୁତ ହେଲା: ${file.name}",
                Toast.LENGTH_LONG
            ).show()
        }.onFailure {
            Toast.makeText(requireContext(), "PDF ରପ୍ତାନି ବିଫଳ ହେଲା", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildFullPlainText(): String {
        return paragraphs.joinToString("\n\n") { (h, b) -> "$h\n$b" }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val odiaLocale = Locale.forLanguageTag("or-IN")
            val availability = tts?.isLanguageAvailable(odiaLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = odiaLocale
                ttsReady = true
            } else {
                // Gracefully fall back if Odia TTS voice pack is not installed on device
                ttsReady = false
            }
        }
    }

    private fun toggleSpeech() {
        if (isSpeaking) {
            tts?.stop()
            isSpeaking = false
            Toast.makeText(requireContext(), "ଶ୍ରବଣ ମୋଡ୍ ବନ୍ଦ ହେଲା", Toast.LENGTH_SHORT).show()
            return
        }
        if (!ttsReady) {
            Toast.makeText(
                requireContext(),
                "ଆପଣଙ୍କ ଫୋନ୍‌ରେ ଓଡ଼ିଆ ଭଏସ୍ ପ୍ୟାକ୍ (Odia TTS) ଉପଲବ୍ଧ ନାହିଁ। ଦୟାକରି Device Settings > Text-to-Speech ରେ Odia (India) ଯୋଡ଼ନ୍ତୁ।",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val speechText = buildFullPlainText().take(3500)
        if (speechText.isNotBlank()) {
            tts?.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "odia_reader_tts")
            isSpeaking = true
            Toast.makeText(requireContext(), "ଶ୍ରବଣ ମୋଡ୍ ଆରମ୍ଭ ହେଲା...", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        saveReadingPosition()
    }

    private fun saveReadingPosition() {
        if (_binding == null || itemId.isBlank() || articleTitle.isBlank()) return
        val scrollY = binding.readerScrollView.scrollY
        val progress = binding.readerProgressBar.progress
        vm.recordReading(itemType, itemId, articleTitle, articleSubtitle, scrollY, progress)
    }

    override fun onDestroyView() {
        autoScrollJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroyView()
        _binding = null
    }
}
