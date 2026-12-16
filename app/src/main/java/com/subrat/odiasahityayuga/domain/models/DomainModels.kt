package com.subrat.odiasahityayuga.domain.models

import com.subrat.odiasahityayuga.data.entities.*

data class ArticleSectionBlock(
    val number: Int,
    val heading: String,
    val body: String,
    val quotation: String = "",
    val subPoints: List<String> = emptyList()
)

data class BiographyRow(
    val label: String,
    val value: String
)

data class BibliographyItem(
    val category: String,
    val title: String,
    val year: String,
    val publisher: String,
    val theme: String,
    val importance: String,
    val linkedWorkId: String = ""
)

data class CharacteristicItem(
    val title: String,
    val explanation: String,
    val exampleQuote: String = ""
)

data class WordMeaningEntry(
    val word: String,
    val meaning: String,
    val context: String = ""
)

data class GrammarExercise(
    val question: String,
    val answer: String,
    val explanation: String
)

enum class WriterLearningMode(val labelOdia: String) {
    SHORT_INTRO("ସଂକ୍ଷିପ୍ତ ପରିଚୟ"),
    SIMPLE_DISCUSSION("ସରଳ ଭାଷାରେ ଆଲୋଚନା"),
    DETAILED_DISCUSSION("ବିସ୍ତୃତ ଆଲୋଚନା"),
    RESEARCH_DISCUSSION("ଗବେଷଣାଧର୍ମୀ ଆଲୋଚନା"),
    EXAM_ANSWER("ପରୀକ୍ଷା ଉପଯୋଗୀ ଉତ୍ତର"),
    WORD_BY_WORD("ଶବ୍ଦାନୁଶବ୍ଦ ବ୍ୟାଖ୍ୟା"),
    KEY_FACTS("ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ ତଥ୍ୟ"),
    QUICK_REVISION("ଦ୍ରୁତ ପୁନରାବୃତ୍ତି")
}

data class GlobalSearchResult(
    val periods: List<LiteraryPeriodEntity> = emptyList(),
    val writers: List<WriterEntity> = emptyList(),
    val works: List<LiteraryWorkEntity> = emptyList(),
    val words: List<DictionaryWordEntity> = emptyList(),
    val grammarChapters: List<GrammarChapterEntity> = emptyList(),
    val theories: List<LiteraryTheoryEntity> = emptyList(),
    val awards: List<LiteraryAwardEntity> = emptyList(),
    val recipients: List<AwardRecipientEntity> = emptyList(),
    val syllabi: List<SyllabusEntity> = emptyList(),
    val questions: List<QuestionEntity> = emptyList(),
    val notes: List<PersonalNoteEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val references: List<ReferenceSourceEntity> = emptyList()
) {
    val totalCount: Int
        get() = periods.size + writers.size + works.size + words.size +
            grammarChapters.size + theories.size + awards.size + recipients.size +
            syllabi.size + questions.size + notes.size + bookmarks.size + references.size
}

data class ContentInventorySummary(
    val verifiedWriters: Int,
    val partiallyDocumentedWriters: Int,
    val awaitingVerificationWriters: Int,
    val totalPeriods: Int,
    val totalWorks: Int,
    val totalQuestions: Int,
    val totalDictionaryWords: Int,
    val plannedExpansionsNote: String
)

data class DailyLiteraryFact(
    val titleOdia: String,
    val factOdia: String,
    val sourceOdia: String,
    val linkedWriterId: String? = null
)

sealed class InitStatus {
    data class Loading(val progressPercent: Int, val messageOdia: String) : InitStatus()
    data object Ready : InitStatus()
    data class Error(val messageOdia: String) : InitStatus()
}
