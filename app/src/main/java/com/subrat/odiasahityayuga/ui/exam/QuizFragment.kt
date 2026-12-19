package com.subrat.odiasahityayuga.ui.exam

import android.os.Bundle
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

class QuizFragment : Fragment() {

    private var _binding: FragmentQuizExamBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private var questions: List<QuestionEntity> = emptyList()
    private val selectedAnswers = mutableMapOf<Int, Int>()
    private val markedForReview = mutableSetOf<Int>()
    private var currentIndex = 0
    private var startMillis = 0L

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQuizExamBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_quiz)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.tvTimer.text = "ଅଭ୍ୟାସ ମୋଡ୍"
        startMillis = System.currentTimeMillis()

        setupControls()
        loadQuestions()
    }

    private fun setupControls() {
        attachOptionListener()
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
        binding.btnSubmitExam.setOnClickListener { submitQuiz() }
    }

    private fun loadQuestions() {
        val filter = arguments?.getString("subjectFilter")?.trim().orEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            val allObjective = vm.repository.getObjectiveQuestionsSync()
            val filtered = if (filter.isNotBlank()) {
                val matched = allObjective.filter {
                    it.subjectTagOdia.contains(filter, ignoreCase = true) ||
                        it.examName.contains(filter, ignoreCase = true) ||
                        it.linkedType.equals(filter, ignoreCase = true)
                }
                if (matched.size >= 3) {
                    binding.toolbar.title = "${getString(R.string.title_quiz)}: $filter"
                    matched
                } else {
                    allObjective
                }
            } else {
                allObjective
            }
            questions = filtered.shuffled().take(15)
            if (questions.isNotEmpty()) {
                renderCurrentQuestion()
            } else {
                binding.tvQuestionCounter.text = "୦ / ୦"
                binding.tvQuestionTag.text = "ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"
                binding.tvQuestionText.text = "ବର୍ତ୍ତମାନ କୌଣସି କ୍ୱିଜ୍ ପ୍ରଶ୍ନ ଉପଲବ୍ଧ ନାହିଁ।"
                binding.rgOptions.visibility = View.GONE
                binding.btnPrevQuestion.isEnabled = false
                binding.btnNextQuestion.isEnabled = false
                binding.btnSubmitExam.isEnabled = false
                binding.btnQuestionPalette.isEnabled = false
            }
        }
    }

    private fun renderCurrentQuestion() {
        val q = questions.getOrNull(currentIndex) ?: return
        binding.tvQuestionCounter.text =
            "ପ୍ରଶ୍ନ ${AcademicUtils.toOdiaDigits(currentIndex + 1)} / ${AcademicUtils.toOdiaDigits(questions.size)}"
        binding.progressExam.max = questions.size
        binding.progressExam.progress = currentIndex + 1
        binding.tvQuestionTag.text = "${q.subjectTagOdia} • ${q.examName}"
        binding.tvQuestionText.text = q.questionText
        binding.rbOptionA.text = "(କ) ${q.optionA}"
        binding.rbOptionB.text = "(ଖ) ${q.optionB}"
        binding.rbOptionC.text = "(ଗ) ${q.optionC}"
        binding.rbOptionD.text = "(ଘ) ${q.optionD}"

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
            showInstantFeedback(q, saved)
        } else {
            binding.rgOptions.clearCheck()
            binding.cardExplanation.visibility = View.GONE
        }
        attachOptionListener()

        binding.btnPrevQuestion.isEnabled = currentIndex > 0
        binding.btnNextQuestion.isEnabled = currentIndex < questions.lastIndex
    }

    private fun attachOptionListener() {
        binding.rgOptions.setOnCheckedChangeListener { _, checkedId ->
            if (questions.isEmpty()) return@setOnCheckedChangeListener
            val chosen = when (checkedId) {
                R.id.rbOptionA -> 0
                R.id.rbOptionB -> 1
                R.id.rbOptionC -> 2
                R.id.rbOptionD -> 3
                else -> -1
            }
            if (chosen >= 0) {
                selectedAnswers[currentIndex] = chosen
                showInstantFeedback(questions[currentIndex], chosen)
            }
        }
    }

    private fun showInstantFeedback(q: QuestionEntity, chosen: Int) {
        binding.cardExplanation.visibility = View.VISIBLE
        val isCorrect = chosen == q.correctOptionIndex
        binding.tvAnswerVerdict.text = if (isCorrect) "ସଠିକ୍ ଉତ୍ତର! (+୨ ନମ୍ବର)" else "ଭୁଲ୍ ଉତ୍ତର!"
        binding.tvAnswerVerdict.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isCorrect) R.color.status_correct else R.color.status_wrong
            )
        )
        val correctText = listOf(q.optionA, q.optionB, q.optionC, q.optionD).getOrElse(q.correctOptionIndex) { "" }
        binding.tvAnswerExplanation.text =
            "ସଠିକ୍ ଉତ୍ତର: $correctText\n\nବ୍ୟାଖ୍ୟା: ${q.explanation}\nସନ୍ଦର୍ଭ: ${q.sourceCitation}"
    }

    private fun togglePalette(show: Boolean) {
        if (show) {
            binding.tvPaletteSummary.text =
                "ପ୍ରଶ୍ନ ପ୍ୟାଲେଟ୍ (${AcademicUtils.toOdiaDigits(selectedAnswers.size)}/${AcademicUtils.toOdiaDigits(questions.size)})"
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

    private fun submitQuiz() {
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
        val obtained = correct * 2
        val accuracy = if (questions.isNotEmpty()) (correct * 100f) / questions.size else 0f
        val durationSec = ((System.currentTimeMillis() - startMillis) / 1000L).coerceAtLeast(1L)
        val analytics = AcademicUtils.buildExamAnalytics(questions, selectedAnswers)
        val filter = arguments?.getString("subjectFilter")?.trim().orEmpty()
        val quizTitle = if (filter.isNotBlank()) "ବିଷୟଭିତ୍ତିକ କ୍ୱିଜ୍ ($filter)" else "ବିଷୟଭିତ୍ତିକ ଅଭ୍ୟାସ କ୍ୱିଜ୍"

        vm.saveExamResult(
            ExaminationResultEntity(
                examTitle = quizTitle,
                examMode = "PRACTICE_QUIZ",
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
        super.onDestroyView()
        _binding = null
    }
}
