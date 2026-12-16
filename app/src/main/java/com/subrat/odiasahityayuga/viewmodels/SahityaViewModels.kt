package com.subrat.odiasahityayuga.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.subrat.odiasahityayuga.OdiaSahityaApp
import com.subrat.odiasahityayuga.data.entities.*
import com.subrat.odiasahityayuga.data.importer.PackageImportResult
import com.subrat.odiasahityayuga.data.local.AppThemeMode
import com.subrat.odiasahityayuga.data.local.ReaderFontFamily
import com.subrat.odiasahityayuga.data.local.ReaderPreferences
import com.subrat.odiasahityayuga.data.repository.SahityaRepository
import com.subrat.odiasahityayuga.domain.models.ContentInventorySummary
import com.subrat.odiasahityayuga.domain.models.GlobalSearchResult
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SahityaMainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as OdiaSahityaApp
    val repository: SahityaRepository = app.repository
    val preferences: ReaderPreferences = app.readerPreferences

    val initStatus = repository.initStatus
    val readerSettings = preferences.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        com.subrat.odiasahityayuga.data.local.ReaderSettings()
    )

    private val _inventory = MutableStateFlow<ContentInventorySummary?>(null)
    val inventory: StateFlow<ContentInventorySummary?> = _inventory.asStateFlow()

    private val _searchResult = MutableStateFlow(GlobalSearchResult())
    val searchResult: StateFlow<GlobalSearchResult> = _searchResult.asStateFlow()

    private val _importResult = MutableStateFlow<PackageImportResult?>(null)
    val importResult: StateFlow<PackageImportResult?> = _importResult.asStateFlow()

    fun triggerInitialization() {
        viewModelScope.launch {
            repository.ensureInitialized()
            refreshInventory()
        }
    }

    fun refreshInventory() {
        viewModelScope.launch {
            _inventory.value = repository.getContentInventory()
        }
    }

    fun runGlobalSearch(query: String) {
        viewModelScope.launch {
            _searchResult.value = repository.globalSearch(query)
        }
    }

    fun importOfflinePackage(rawJson: String) {
        viewModelScope.launch {
            val res = repository.importOfflinePackage(rawJson)
            _importResult.value = res
            if (res.success) refreshInventory()
        }
    }

    fun clearImportStatus() {
        _importResult.value = null
    }

    fun toggleBookmark(type: String, id: String, title: String, subtitle: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(type, id, title, subtitle, currentlyBookmarked)
        }
    }

    fun removeBookmark(type: String, id: String) {
        viewModelScope.launch { repository.removeBookmark(type, id) }
    }

    fun recordReading(type: String, id: String, title: String, subtitle: String, scrollY: Int, percent: Int) {
        viewModelScope.launch {
            repository.recordReadingProgress(type, id, title, subtitle, scrollY, percent)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearReadingHistory() }
    }

    fun saveNote(note: PersonalNoteEntity) {
        viewModelScope.launch { repository.saveNote(note) }
    }

    fun deleteNote(note: PersonalNoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun addHighlight(highlight: HighlightEntity) {
        viewModelScope.launch { repository.addHighlight(highlight) }
    }

    fun saveStudyGoal(goal: StudyGoalEntity) {
        viewModelScope.launch { repository.saveStudyGoal(goal) }
    }

    fun deleteStudyGoal(goal: StudyGoalEntity) {
        viewModelScope.launch { repository.deleteStudyGoal(goal) }
    }

    fun saveExamResult(result: ExaminationResultEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveExamResult(result)
            onSaved(id)
        }
    }

    fun addPeriod(period: LiteraryPeriodEntity) {
        viewModelScope.launch {
            repository.addPeriod(period)
            refreshInventory()
        }
    }

    fun addWriter(writer: WriterEntity) {
        viewModelScope.launch {
            repository.addWriter(writer)
            refreshInventory()
        }
    }

    fun addWork(work: LiteraryWorkEntity) {
        viewModelScope.launch {
            repository.addWork(work)
            refreshInventory()
        }
    }

    fun addOriginalTextSection(section: OriginalTextSectionEntity) {
        viewModelScope.launch { repository.addOriginalTextSection(section) }
    }

    fun addDictionaryWord(word: DictionaryWordEntity) {
        viewModelScope.launch {
            repository.addDictionaryWord(word)
            refreshInventory()
        }
    }

    fun addGrammarChapter(chapter: GrammarChapterEntity) {
        viewModelScope.launch { repository.addGrammarChapter(chapter) }
    }

    fun addTheory(theory: LiteraryTheoryEntity) {
        viewModelScope.launch { repository.addTheory(theory) }
    }

    fun addAward(award: LiteraryAwardEntity) {
        viewModelScope.launch { repository.addAward(award) }
    }

    fun addAwardRecipient(recipient: AwardRecipientEntity) {
        viewModelScope.launch { repository.addAwardRecipient(recipient) }
    }

    fun addSyllabus(syllabus: SyllabusEntity) {
        viewModelScope.launch { repository.addSyllabus(syllabus) }
    }

    fun addQuestion(question: QuestionEntity) {
        viewModelScope.launch {
            repository.addQuestion(question)
            refreshInventory()
        }
    }

    fun addBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { repository.addBookmark(bookmark) }
    }

    fun addReference(reference: ReferenceSourceEntity) {
        viewModelScope.launch { repository.addReference(reference) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setFontFamily(font: ReaderFontFamily) {
        viewModelScope.launch { preferences.setFontFamily(font) }
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { preferences.setFontSize(sizeSp) }
    }

    fun setLineSpacing(multiplier: Float) {
        viewModelScope.launch { preferences.setLineSpacing(multiplier) }
    }

    fun setShowEnglishSubtitles(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowEnglishSubtitles(enabled) }
    }
}
