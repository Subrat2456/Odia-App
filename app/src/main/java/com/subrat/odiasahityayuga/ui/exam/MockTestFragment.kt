package com.subrat.odiasahityayuga.ui.exam

import android.app.AlertDialog
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentQuizExamBinding
import com.subrat.odiasahityayuga.data.entities.ExaminationResultEntity
import com.subrat.odiasahityayuga.data.entities.QuestionEntity
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class MockTestFragment : Fragment() {

    private var _binding: FragmentQuizExamBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var questions: List<QuestionEntity> = emptyList()
    private val selectedAnswers = mutableMapOf<Int, Int>()
    private val markedForReview = mutableSetOf<Int>()
    private var currentIndex = 0
    private var startMillis = 0L
    private var timer: CountDownTimer? = null
    private var submitted = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQuizExamBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_mock_test)
        binding.toolbar.setNavigationOnClickListener { confirmExit() }
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    confirmExit()
                }
            }
        )
        startMillis = System.currentTimeMillis()

        setupControls()
        loadMockQuestions()
    }

    private fun setupControls() {
        binding.chipMarkReview.setOnClickListener {
            if (binding.chipMarkReview.isChecked) markedForReview.add(currentIndex)
            else markedForReview.remove(currentIndex)
        }
        binding.btnPrevQuestion.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex--
                renderCurrentQuestion()
            }
        }
        binding.btnNextQuestion.setOnClickListener {
            if (currentIndex < questions.lastIndex) {
                currentIndex++
                renderCurrentQuestion()
            }
        }
        binding.btnQuestionPalette.setOnClickListener { togglePalette(show = binding.palettePanel.visibility != View.VISIBLE) }
        binding.btnClosePalette.setOnClickListener { togglePalette(show = false) }
        binding.btnSubmitExam.setOnClickListener { confirmSubmit() }
    }

    private fun loadMockQuestions() {
        viewLifecycleOwner.lifecycleScope.launch {
            questions = vm.repository.getObjectiveQuestionsSync().shuffled().take(40)
            if (questions.isNotEmpty()) {
                renderCurrentQuestion()
                // 45 minutes for up to 40 questions mock simulation (No negative marking, 2 marks each)
                startCountdown(45 * 60 * 1000L)
            } else {
                binding.tvQuestionCounter.text = "୦ / ୦"
                binding.tvQuestionTag.text = "ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
                binding.tvQuestionText.text = "ବର୍ତ୍ତମାନ ମକ୍ ପରୀକ୍ଷା ପାଇଁ କୌଣସି ପ୍ରଶ୍ନ ଉପଲବ୍ଧ ନାହିଁ।"
                binding.rgOptions.visibility = View.GONE
                binding.btnPrevQuestion.isEnabled = false
                binding.btnNextQuestion.isEnabled = false
                binding.btnSubmitExam.isEnabled = false
                binding.btnQuestionPalette.isEnabled = false
            }
        }
    }

    private fun startCountdown(durationMs: Long) {
        timer?.cancel()
        timer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                if (_binding == null) return
                val totalSec = millisUntilFinished / 1000L
                val min = totalSec / 60L
                val sec = totalSec % 60L
                binding.tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", min, sec)
            }

            override fun onFinish() {
                if (!submitted && isAdded) finishAndSaveMock()
            }
        }.start()
    }

    private fun renderCurrentQuestion() {
        val q = questions.getOrNull(currentIndex) ?: return
        binding.tvQuestionCounter.text =
            "ପ୍ରଶ୍ନ ${AcademicUtils.toOdiaDigits(currentIndex + 1)} / ${AcademicUtils.toOdiaDigits(questions.size)} (୨ ନମ୍ବର • No -ve)"
        binding.progressExam.max = questions.size
        binding.progressExam.progress = currentIndex + 1
        binding.tvQuestionTag.text = "${q.subjectTagOdia} • ${q.questionFormat}"
        binding.tvQuestionText.text = q.questionText
        binding.rbOptionA.text = "(କ) ${q.optionA}"
        binding.rbOptionB.text = "(ଖ) ${q.optionB}"
        binding.rbOptionC.text = "(ଗ) ${q.optionC}"
        binding.rbOptionD.text = "(ଘ) ${q.optionD}"
        binding.cardExplanation.visibility = View.GONE
        binding.chipMarkReview.isChecked = currentIndex in markedForReview

        binding.rgOptions.setOnCheckedChangeListener(null)
        val saved = selectedAnswers[currentIndex]
        if (saved != null) {
            val id = when (saved) {
                0 -> R.id.rbOptionA
                1 -> R.id.rbOptionB
                2 -> R.id.rbOptionC
                else -> R.id.rbOptionD
            }
            binding.rgOptions.check(id)
        } else {
            binding.rgOptions.clearCheck()
        }
        binding.rgOptions.setOnCheckedChangeListener { _, checkedId ->
            val chosen = when (checkedId) {
                R.id.rbOptionA -> 0
                R.id.rbOptionB -> 1
                R.id.rbOptionC -> 2
                R.id.rbOptionD -> 3
                else -> -1
            }
            if (chosen >= 0) selectedAnswers[currentIndex] = chosen
        }

        binding.btnPrevQuestion.isEnabled = currentIndex > 0
        binding.btnNextQuestion.isEnabled = currentIndex < questions.lastIndex
    }

    private fun togglePalette(show: Boolean) {
        if (show) {
            binding.tvPaletteSummary.text =
                "UGC NET ପ୍ରଶ୍ନ ପ୍ୟାଲେଟ୍ (${AcademicUtils.toOdiaDigits(selectedAnswers.size)}/${AcademicUtils.toOdiaDigits(questions.size)})"
            val grid = binding.gridQuestionPalette
            grid.removeAllViews()
            val d = resources.displayMetrics.density
            val margin = (4 * d).toInt()
            questions.indices.forEach { i ->
                val btn = com.google.android.material.button.MaterialButton(
                    requireContext(),
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = AcademicUtils.toOdiaDigits(i + 1)
                    minHeight = (48 * d).toInt()
                    insetTop = 0
                    insetBottom = 0
                    setPadding(0, 0, 0, 0)
                    val lp = GridLayout.LayoutParams().apply {
                        width = 0
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                        setMargins(margin, margin, margin, margin)
                    }
                    layoutParams = lp
                    when {
                        i in markedForReview -> {
                            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.gold_container))
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.on_gold_container))
                        }
                        i in selectedAnswers -> {
                            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.teal_container))
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.on_teal_container))
                        }
                    }
                    if (i == currentIndex) {
                        strokeColor = android.content.res.ColorStateList.valueOf(
                            ContextCompat.getColor(requireContext(), R.color.navy_primary)
                        )
                        strokeWidth = (2 * d).toInt()
                    }
                    setOnClickListener {
                        currentIndex = i
                        renderCurrentQuestion()
                        togglePalette(show = false)
                    }
                }
                grid.addView(btn)
            }
            binding.palettePanel.visibility = View.VISIBLE
            binding.quizQuestionScroll.visibility = View.GONE
        } else {
            binding.palettePanel.visibility = View.GONE
            binding.quizQuestionScroll.visibility = View.VISIBLE
        }
    }

    private fun confirmSubmit() {
        val answered = selectedAnswers.size
        val unanswered = questions.size - answered
        AlertDialog.Builder(requireContext())
            .setTitle("ମକ୍ ପରୀକ୍ଷା ଦାଖଲ କରିବେ?")
            .setMessage("ଉତ୍ତର ଦିଆଯାଇଛି: ${AcademicUtils.toOdiaDigits(answered)}\nଅନୁତ୍ତରିତ: ${AcademicUtils.toOdiaDigits(unanswered)}\nପୁନର୍ବିଚାର ପାଇଁ ଚିହ୍ନିତ: ${AcademicUtils.toOdiaDigits(markedForReview.size)}\n(କୌଣସି ନେଗେଟିଭ୍ ମାର୍କିଂ ନାହିଁ)")
            .setPositiveButton("ଦାଖଲ କରନ୍ତୁ") { _, _ -> finishAndSaveMock() }
            .setNegativeButton("ଫେରନ୍ତୁ", null)
            .show()
    }

    private fun confirmExit() {
        AlertDialog.Builder(requireContext())
            .setTitle("ପରୀକ୍ଷା ବନ୍ଦ କରିବେ?")
            .setMessage("ଏବେ ବାହାରିଲେ ଏହି ମକ୍ ପରୀକ୍ଷାର ଉତ୍ତର ସଂରକ୍ଷିତ ହେବ ନାହିଁ।")
            .setPositiveButton("ବାହାରନ୍ତୁ") { _, _ -> findNavController().navigateUp() }
            .setNegativeButton("ଜାରି ରଖନ୍ତୁ", null)
            .show()
    }

    private fun finishAndSaveMock() {
        if (submitted) return
        submitted = true
        timer?.cancel()

        var correct = 0
        var wrong = 0
        questions.forEachIndexed { idx, q ->
            val ans = selectedAnswers[idx]
            if (ans != null) {
                if (ans == q.correctOptionIndex) correct++ else wrong++
            }
        }
        val attempted = correct + wrong
        val maxMarks = questions.size * 2
        val obtained = correct * 2 // UGC NET Paper 2: +2 correct, 0 negative
        val accuracy = if (questions.isNotEmpty()) (correct * 100f) / questions.size else 0f
        val durationSec = ((System.currentTimeMillis() - startMillis) / 1000L).coerceAtLeast(1L)
        val analytics = AcademicUtils.buildExamAnalytics(questions, selectedAnswers)

        vm.saveExamResult(
            ExaminationResultEntity(
                examTitle = "UGC NET Paper-2 ଓଡ଼ିଆ ମକ୍ ପରୀକ୍ଷା",
                examMode = "UGC_NET_MOCK",
                totalQuestions = questions.size,
                attemptedCount = attempted,
                correctCount = correct,
                incorrectCount = wrong,
                score = obtained,
                maxScore = maxMarks,
                accuracyPercent = accuracy,
                durationSeconds = durationSec,
                subjectBreakdownJson = analytics.subjectBreakdownJson,
                wrongReviewJson = analytics.wrongReviewJson
            )
        ) { savedId ->
            if (isAdded) {
                findNavController().navigate(
                    R.id.resultsAnalyticsFragment,
                    bundleOf("latestResultId" to savedId)
                )
            }
        }
    }

    override fun onDestroyView() {
        timer?.cancel()
        super.onDestroyView()
        _binding = null
    }
}
