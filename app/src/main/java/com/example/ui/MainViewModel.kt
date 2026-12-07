package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.BatchData
import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.CompactVerse
import com.example.data.CorpusRepository
import com.example.data.CourseModule
import com.example.data.DataProvenance
import com.example.data.GrammarRuleEntry
import com.example.data.GrammarTranslationRecord
import com.example.data.GrammarTranslationRevision
import com.example.data.GrammarTranslationStore
import com.example.data.GreekGrammarRepository
import com.example.data.HebrewConcordanceEntry
import com.example.data.LemmaConcordanceEntry
import com.example.data.MaculaWordAnnotation
import com.example.data.NtGlossMap
import com.example.data.NtTextFilterMode
import com.example.data.OpenStrongsRepository
import com.example.data.OpenStrongsStatus
import com.example.data.OtTextEdition
import com.example.data.RandomVerseSample
import com.example.data.RawCcatWord
import com.example.data.ReviewStatus
import com.example.data.StrongDictionaryEntry
import com.example.data.StudyNote
import com.example.data.StudyNotesRepository
import com.example.data.TbesgAll
import com.example.data.TranslationQaReport
import com.example.data.WordConcordanceReport
import com.example.data.WordData
import com.example.utils.BookLemmaOccurrence
import com.example.utils.CcatParser
import com.example.utils.GreekSyntaxAnalyzer
import com.example.utils.ParsedMlxxVersePreview
import com.example.utils.StepBibleTranslator
import com.example.utils.VerseSyntaxReport
import com.example.utils.WordMorphDetail
import com.example.utils.WordSyntaxDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class InterlinearMode {
    BATCH1,
    CORPUS
}

data class SampleMeta(
    val bookId: String,
    val chapterKey: String,
    val verseKey: String,
    val sample: RandomVerseSample
)

data class ImageHotspot(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val wordId: String,
    val greekForm: String,
    val verseRef: String
)

data class MainUiState(
    val activeTab: AppTab = AppTab.HOME,
    val interlinearMode: InterlinearMode = InterlinearMode.BATCH1,
    val activeBookId: String = "lxx_gen",
    val activeChapterKey: String = "1",
    val activeVerseKey: String = "1",
    val darkMode: Boolean = false,
    val batch1: BatchData? = null,
    val catalog: List<BibleBookMeta> = emptyList(),
    val activeBook: BookCorpus? = null,
    val activeCorpusWords: List<WordData> = emptyList(),
    val loadingBook: Boolean = true,
    val tbesgAll: TbesgAll? = null,
    val ntGlossMap: NtGlossMap? = null,
    val lemmaIndex: List<LemmaConcordanceEntry>? = null,
    val hebrewLemmaIndex: List<HebrewConcordanceEntry>? = null,
    val corpusError: String? = null,
    val selectedWord: WordData? = null,
    val selectedVerseRef: String = "Gn 1:1 (1:1)",
    val showInspectorSheet: Boolean = false,
    val resolvedTflsjKey: String? = null,
    val resolvedTflsjText: String? = null,
    val samples: List<SampleMeta> = emptyList(),
    val sampleSourceName: String = "Génesis (CCAT lxxmorph)",
    val uploadedMlxxName: String = "",
    val uploadedMlxxPreview: List<ParsedMlxxVersePreview>? = null,
    val manuscriptImageUri: Uri? = null,
    val manuscriptHotspots: List<ImageHotspot> = emptyList(),
    val otTextEdition: OtTextEdition = OtTextEdition.LXX,
    val ntTextFilterMode: NtTextFilterMode = NtTextFilterMode.HGIB,
    val autoTranslateStepBible: Boolean = true,
    val translatedTbesgKey: String? = null,
    val translatedTbesgGloss: String? = null,
    val translatedTbesgEntry: String? = null,
    val translatedTbesgProvenance: DataProvenance = DataProvenance.ORIGINAL_LINGUISTIC_DATA,
    val translatedTbesgFailed: Boolean = false,
    val translatedTflsjKey: String? = null,
    val translatedTflsjText: String? = null,
    val translatedTflsjProvenance: DataProvenance = DataProvenance.ORIGINAL_LINGUISTIC_DATA,
    val translatedTflsjFailed: Boolean = false,
    val translatedGlossMap: Map<String, String> = emptyMap(),
    val openStrongsStatus: OpenStrongsStatus = OpenStrongsStatus(),
    val resolvedOpenStrongsKey: String? = null,
    val resolvedOpenStrongsEntry: StrongDictionaryEntry? = null,
    val translatedOpenStrongsText: String? = null,
    val translatedOpenStrongsProvenance: DataProvenance = DataProvenance.ORIGINAL_LINGUISTIC_DATA,
    val translatedOpenStrongsDoneKey: String? = null,
    val translatedStrongSearchMap: Map<String, String> = emptyMap(),
    val greekStrongGlosses: Map<String, String> = emptyMap(),
    val greekLemmaToStrongs: Map<String, String> = emptyMap(),
    // Integrated Grammar Library & Course Modal (no redundant AppTab.LEARN)
    val showGrammarSheet: Boolean = false,
    val grammarSheetTab: Int = 0,
    val selectedGrammarRuleId: String? = null,
    val selectedCourseModule: Int = 1,
    val grammarRules: List<GrammarRuleEntry> = emptyList(),
    val courseModules: List<CourseModule> = emptyList(),
    // Philological & Syntactic Inspector State
    val activeVerseSyntaxReport: VerseSyntaxReport? = null,
    val activeWordMorphDetail: WordMorphDetail? = null,
    val activeWordSyntaxDetail: WordSyntaxDetail? = null,
    val activeWordRecommendedRules: List<GrammarRuleEntry> = emptyList(),
    val activeWordLemmaConcordance: LemmaConcordanceEntry? = null,
    val activeWordConcordance: WordConcordanceReport? = null,
    val loadingConcordance: Boolean = false,
    // Translation Memory & QA State
    val translationQaReport: TranslationQaReport? = null,
    val translationRecords: List<GrammarTranslationRecord> = emptyList(),
    // Quick Note Draft from Interlinear & Lemma Search Jump
    val draftNoteBookId: String? = null,
    val draftNoteVerseRef: String? = null,
    val pendingBookSearchQuery: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CorpusRepository(application.applicationContext)
    private val openStrongsRepo = OpenStrongsRepository(application.applicationContext)
    private val translator = StepBibleTranslator(application.applicationContext)
    private val grammarRepo = GreekGrammarRepository(application.applicationContext)
    private val translationStore = GrammarTranslationStore(application.applicationContext)
    val studyNotesRepository = StudyNotesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var pendingJump: Triple<String, String, String>? = null
    private var loadBookJob: Job? = null
    private var verseBuildJob: Job? = null
    private var lemmaLoadJob: Job? = null
    private var samplesLoadJob: Job? = null
    private var concordanceJob: Job? = null
    private var cachedBookOccurrences: Pair<String, Map<String, BookLemmaOccurrence>>? = null
    @Volatile
    private var cachedMaculaBook: Pair<String, Map<String, List<MaculaWordAnnotation>>>? = null
    @Volatile
    private var activeMaculaVerseMap: Map<String, MaculaWordAnnotation> = emptyMap()

    init {
        loadInitialDataStaged()
    }

    fun observeNotes(): kotlinx.coroutines.flow.Flow<List<StudyNote>> {
        return studyNotesRepository.observeNotes()
    }

    private fun loadInitialDataStaged() {
        // Lightweight cold start: render Home catalog immediately with zero heavy JSON GC pressure on Samsung A03.
        viewModelScope.launch {
            try {
                val catalog = repository.loadCatalog()
                val strongsStatus = withContext(Dispatchers.IO) { openStrongsRepo.getStatus() }
                _uiState.update {
                    it.copy(
                        catalog = catalog,
                        openStrongsStatus = strongsStatus
                    )
                }

                // Yield briefly so the first Home UI frames draw cleanly at full speed
                delay(180)

                // Stage 2: Load Batch 1, TBESG index, NT Spanish gloss index, grammar rules, and bundled Spanish Strong dictionaries
                val batch1 = repository.loadBatch1()
                val tbesg = repository.loadTbesgAll()
                val ntGlossMap = repository.loadNtGlossMap()
                val rules = grammarRepo.loadRules()
                val modules = grammarRepo.loadCourseModules()
                val ensuredStrongs = if (!strongsStatus.isReady) {
                    openStrongsRepo.ensureLoaded().getOrDefault(strongsStatus)
                } else strongsStatus
                val (greekGlosses, greekLemmaMap) = if (ensuredStrongs.isReady) {
                    openStrongsRepo.loadGreekGlossAndLemmaMaps()
                } else {
                    emptyMap<String, String>() to emptyMap()
                }
                val firstWord = batch1.verses.firstOrNull()?.words?.firstOrNull()
                val firstRef = batch1.verses.firstOrNull()?.refDisplay ?: "Gn 1:1 (1:1)"

                _uiState.update {
                    it.copy(
                        batch1 = batch1,
                        tbesgAll = tbesg,
                        ntGlossMap = ntGlossMap,
                        grammarRules = rules,
                        courseModules = modules,
                        openStrongsStatus = ensuredStrongs,
                        greekStrongGlosses = greekGlosses,
                        greekLemmaToStrongs = greekLemmaMap,
                        selectedWord = it.selectedWord ?: firstWord,
                        selectedVerseRef = if (it.selectedWord == null) firstRef else it.selectedVerseRef
                    )
                }

                // Rebuild current verse if the user already opened a book before Stage 2 completed
                if (_uiState.value.activeBook != null) {
                    rebuildCurrentCorpusWords()
                }
                _uiState.value.selectedWord?.let {
                    resolveOpenStrongs(it)
                    resolveWordConcordance(it)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(corpusError = e.message ?: "Error al cargar los índices del corpus.")
                }
            }
        }
    }

    private fun ensureActiveBookLoaded() {
        val state = _uiState.value
        if (state.activeBook == null && loadBookJob?.isActive != true) {
            loadBook(state.activeBookId)
        }
    }

    private fun ensureSearchIndexLoaded() {
        ensureActiveBookLoaded()
        if ((_uiState.value.lemmaIndex != null && _uiState.value.hebrewLemmaIndex != null) || lemmaLoadJob?.isActive == true) return
        lemmaLoadJob = viewModelScope.launch {
            if (_uiState.value.lemmaIndex == null) {
                runCatching { repository.loadLemmaIndex() }.onSuccess { idx ->
                    _uiState.update { it.copy(lemmaIndex = idx) }
                }
            }
            if (_uiState.value.hebrewLemmaIndex == null) {
                runCatching { repository.loadHebrewLemmaIndex() }.onSuccess { hIdx ->
                    _uiState.update { it.copy(hebrewLemmaIndex = hIdx) }
                }
            }
        }
    }

    private fun ensureVerificationSamplesLoaded() {
        ensureActiveBookLoaded()
        if (_uiState.value.samples.isNotEmpty() || samplesLoadJob?.isActive == true) return
        samplesLoadJob = viewModelScope.launch {
            runCatching {
                val random20 = repository.loadInitialRandom20()
                withContext(Dispatchers.Default) {
                    random20.map { s ->
                        val m = Regex("Gn\\s+(\\d+):(\\d+)").find(s.refGreek)
                        SampleMeta(
                            bookId = "lxx_gen",
                            chapterKey = m?.groupValues?.getOrNull(1) ?: "1",
                            verseKey = m?.groupValues?.getOrNull(2) ?: "1",
                            sample = s
                        )
                    }
                }
            }.onSuccess { initialSamples ->
                _uiState.update { state ->
                    if (state.samples.isEmpty()) state.copy(samples = initialSamples) else state
                }
            }
        }
    }

    private fun loadBook(bookId: String) {
        loadBookJob?.cancel()
        loadBookJob = viewModelScope.launch {
            loadBookInternal(bookId)
        }
    }

    private suspend fun loadBookInternal(bookId: String) {
        _uiState.update { it.copy(loadingBook = true) }
        try {
            val mode = _uiState.value.ntTextFilterMode
            val otEdition = _uiState.value.otTextEdition
            val bookData = repository.loadBook(bookId, mode, otEdition)
            val occIndex = repository.getOrBuildBookOccurrences(bookData)
            cachedBookOccurrences = bookData.id to occIndex
            if (bookData.testament == "NT") {
                val maculaBook = grammarRepo.loadMaculaBookAnnotations(bookData.id)
                cachedMaculaBook = bookData.id to maculaBook
            } else {
                cachedMaculaBook = null
            }

            val pending = pendingJump?.takeIf { it.first == bookId }
            val newChapter: String
            val newVerse: String
            if (pending != null) {
                newChapter = pending.second
                newVerse = pending.third
                pendingJump = null
            } else {
                val currentCh = _uiState.value.activeChapterKey
                val currentV = _uiState.value.activeVerseKey
                val firstCh = bookData.chapters.firstOrNull()
                val matchedCh = bookData.chapters.firstOrNull { it.c == currentCh }
                if (matchedCh != null && bookId == _uiState.value.activeBookId) {
                    newChapter = matchedCh.c
                    newVerse = if (matchedCh.vs.any { it.v == currentV }) {
                        currentV
                    } else {
                        matchedCh.vs.firstOrNull()?.v ?: "1"
                    }
                } else {
                    newChapter = firstCh?.c ?: "1"
                    newVerse = firstCh?.vs?.firstOrNull()?.v ?: "1"
                }
            }
            _uiState.update {
                it.copy(
                    activeBook = bookData,
                    activeBookId = bookId,
                    activeChapterKey = newChapter,
                    activeVerseKey = newVerse,
                    loadingBook = false,
                    corpusError = null
                )
            }
            rebuildCurrentCorpusWords()
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    loadingBook = false,
                    corpusError = e.message ?: "Error al cargar el libro seleccionado."
                )
            }
        }
    }

    suspend fun loadBookForBrowse(bookId: String): BookCorpus? {
        val currentActive = _uiState.value.activeBook
        val expectedTestament = when {
            bookId.startsWith("lxx_") && _uiState.value.otTextEdition == OtTextEdition.HEBREW -> "HEB"
            bookId.startsWith("lxx_") -> "LXX"
            else -> "NT"
        }
        if (currentActive != null && currentActive.id == bookId && currentActive.testament == expectedTestament) {
            return currentActive
        }
        return runCatching {
            repository.loadBook(bookId, _uiState.value.ntTextFilterMode, _uiState.value.otTextEdition)
        }.getOrNull()
    }

    fun setOtEdition(edition: OtTextEdition) {
        val prev = _uiState.value.otTextEdition
        val shouldSwitchOutOfBatch = edition == OtTextEdition.HEBREW
        _uiState.update {
            it.copy(
                otTextEdition = edition,
                interlinearMode = if (shouldSwitchOutOfBatch) InterlinearMode.CORPUS else it.interlinearMode
            )
        }
        if (_uiState.value.activeBookId.startsWith("lxx_")) {
            loadBook(_uiState.value.activeBookId)
        }
    }

    fun setNtFilterMode(mode: NtTextFilterMode) {
        _uiState.update { it.copy(ntTextFilterMode = mode) }
        loadBook(_uiState.value.activeBookId)
    }

    private fun rebuildCurrentCorpusWords() {
        val stateSnapshot = _uiState.value
        val book = stateSnapshot.activeBook ?: return
        val chKey = stateSnapshot.activeChapterKey
        val vKey = stateSnapshot.activeVerseKey
        val tbesg = stateSnapshot.tbesgAll
        val ntGlossMap = stateSnapshot.ntGlossMap

        verseBuildJob?.cancel()
        verseBuildJob = viewModelScope.launch(Dispatchers.Default) {
            val chapters = book.chapters
            val chObj = chapters.firstOrNull { it.c == chKey } ?: chapters.firstOrNull() ?: return@launch
            val vsObj = chObj.vs.firstOrNull { it.v == vKey } ?: chObj.vs.firstOrNull() ?: return@launch
            val occ = cachedBookOccurrences?.takeIf { it.first == book.id }?.second
                ?: repository.getOrBuildBookOccurrences(book).also { cachedBookOccurrences = book.id to it }

            val words = CcatParser.buildVerseWordDataList(
                book = book,
                chapterKey = chObj.c,
                verse = vsObj,
                tbesgAll = tbesg,
                occurrenceIndex = occ,
                ntGlossMap = ntGlossMap,
                greekStrongGlosses = stateSnapshot.greekStrongGlosses,
                greekLemmaToStrongs = stateSnapshot.greekLemmaToStrongs
            )

            val maculaBook = if (book.testament == "NT") {
                cachedMaculaBook?.takeIf { it.first == book.id }?.second
                    ?: grammarRepo.loadMaculaBookAnnotations(book.id).also { cachedMaculaBook = book.id to it }
            } else {
                emptyMap()
            }
            val maculaVerse = if (maculaBook.isNotEmpty()) {
                grammarRepo.matchMaculaForVerse(maculaBook, chObj.c, vsObj.v, words)
            } else {
                emptyMap()
            }
            activeMaculaVerseMap = maculaVerse
            val syntaxReport = GreekSyntaxAnalyzer.analyzeVerseSyntax(words, maculaVerse)

            _uiState.update { current ->
                if (current.activeBook?.id == book.id &&
                    current.activeChapterKey == chKey &&
                    current.activeVerseKey == vKey
                ) {
                    current.copy(
                        activeCorpusWords = words,
                        activeVerseSyntaxReport = syntaxReport
                    )
                } else {
                    current
                }
            }
            if (_uiState.value.autoTranslateStepBible) {
                val glossesToTranslate = words
                    .filter { it.glossNeedsTranslation }
                    .map { it.glossEs }
                translateSearchGlosses(glossesToTranslate)
            }
        }
    }

    suspend fun loadBatch1JsonText(): String = repository.loadBatch1JsonText()

    fun setActiveTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        when (tab) {
            AppTab.INTERLINEAR -> ensureActiveBookLoaded()
            AppTab.SEARCH -> ensureSearchIndexLoaded()
            else -> {}
        }
    }

    fun setInterlinearMode(mode: InterlinearMode) {
        _uiState.update { it.copy(interlinearMode = mode) }
        if (mode == InterlinearMode.CORPUS) {
            ensureActiveBookLoaded()
        }
    }

    fun toggleDarkMode() {
        _uiState.update { it.copy(darkMode = !it.darkMode) }
    }

    fun openGrammarLibrary(tab: Int = 0) {
        viewModelScope.launch {
            if (_uiState.value.grammarRules.isEmpty() || _uiState.value.courseModules.isEmpty()) {
                val rules = grammarRepo.loadRules()
                val modules = grammarRepo.loadCourseModules()
                _uiState.update { it.copy(grammarRules = rules, courseModules = modules) }
            }
            if (tab == 2) refreshTranslationQa()
            _uiState.update { it.copy(showGrammarSheet = true, grammarSheetTab = tab, showInspectorSheet = false) }
        }
    }

    fun openGrammarRule(ruleId: String) {
        viewModelScope.launch {
            if (_uiState.value.grammarRules.isEmpty()) {
                val rules = grammarRepo.loadRules()
                val modules = grammarRepo.loadCourseModules()
                _uiState.update { it.copy(grammarRules = rules, courseModules = modules) }
            }
            _uiState.update {
                it.copy(
                    showGrammarSheet = true,
                    grammarSheetTab = 0,
                    selectedGrammarRuleId = ruleId,
                    showInspectorSheet = false
                )
            }
        }
    }

    fun openGrammarCourseModule(moduleNumber: Int) {
        viewModelScope.launch {
            if (_uiState.value.courseModules.isEmpty()) {
                val rules = grammarRepo.loadRules()
                val modules = grammarRepo.loadCourseModules()
                _uiState.update { it.copy(grammarRules = rules, courseModules = modules) }
            }
            _uiState.update {
                it.copy(
                    showGrammarSheet = true,
                    grammarSheetTab = 1,
                    selectedCourseModule = moduleNumber.coerceIn(1, 6),
                    showInspectorSheet = false
                )
            }
        }
    }

    fun dismissGrammarLibrary() {
        _uiState.update { it.copy(showGrammarSheet = false) }
    }

    fun openNewNoteForVerse(bookId: String, verseRef: String) {
        _uiState.update {
            it.copy(
                activeTab = AppTab.NOTES,
                draftNoteBookId = bookId,
                draftNoteVerseRef = verseRef,
                showInspectorSheet = false,
                showGrammarSheet = false
            )
        }
    }

    fun consumeDraftNote() {
        _uiState.update { it.copy(draftNoteBookId = null, draftNoteVerseRef = null) }
    }

    fun refreshTranslationQa() {
        viewModelScope.launch(Dispatchers.IO) {
            val report = translationStore.runQaAudit()
            val records = translationStore.getAllRecords(120)
            _uiState.update { it.copy(translationQaReport = report, translationRecords = records) }
        }
    }

    fun getTranslationRevisions(sourceId: String, entryId: String): List<GrammarTranslationRevision> {
        return translationStore.getRevisionHistory(sourceId, entryId)
    }

    fun saveManualTranslationCorrection(
        sourceId: String,
        entryId: String,
        sourceVersion: String,
        originalText: String,
        correctedSpanishText: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = translationStore.saveManualCorrection(
                sourceId = sourceId,
                entryId = entryId,
                sourceVersion = sourceVersion,
                originalText = originalText,
                correctedSpanishText = correctedSpanishText
            )
            val report = translationStore.runQaAudit()
            val records = translationStore.getAllRecords(120)
            _uiState.update { state ->
                val sel = state.selectedWord
                var next = state.copy(translationQaReport = report, translationRecords = records)
                if (sel != null) {
                    if (sourceId == "STEPBible-TBESG" && entryId == sel.strongsId) {
                        next = next.copy(
                            translatedTbesgKey = sel.id,
                            translatedTbesgEntry = saved.translatedText,
                            translatedTbesgProvenance = DataProvenance.REVIEWED_TRANSLATION
                        )
                    } else if (sourceId == "STEPBible-TFLSJ" && entryId == sel.strongsId) {
                        next = next.copy(
                            translatedTflsjKey = sel.id,
                            translatedTflsjText = saved.translatedText,
                            translatedTflsjProvenance = DataProvenance.REVIEWED_TRANSLATION
                        )
                    } else if (sourceId == "OpenScriptures-Strong" && entryId == state.resolvedOpenStrongsEntry?.code) {
                        next = next.copy(
                            translatedOpenStrongsText = saved.translatedText,
                            translatedOpenStrongsProvenance = DataProvenance.REVIEWED_TRANSLATION,
                            translatedOpenStrongsDoneKey = sel.id
                        )
                    }
                }
                next
            }
        }
    }

    fun restoreTranslationRevision(revisionId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            translationStore.restoreRevision(revisionId)
            val report = translationStore.runQaAudit()
            val records = translationStore.getAllRecords(120)
            _uiState.update { it.copy(translationQaReport = report, translationRecords = records) }
        }
    }

    fun selectBook(bookId: String) {
        pendingJump = null
        if (bookId == _uiState.value.activeBookId && _uiState.value.activeBook != null) return
        _uiState.update { it.copy(activeBookId = bookId, activeCorpusWords = emptyList()) }
        loadBook(bookId)
    }

    fun navigateInBook(chapterKey: String, verseKey: String) {
        val currentBookId = _uiState.value.activeBookId
        val loadedBook = _uiState.value.activeBook
        _uiState.update { it.copy(activeChapterKey = chapterKey, activeVerseKey = verseKey) }
        if (loadedBook != null && loadedBook.id == currentBookId) {
            rebuildCurrentCorpusWords()
        } else {
            pendingJump = Triple(currentBookId, chapterKey, verseKey)
        }
    }

    fun jumpToBookVerse(bookId: String, chapterKey: String, verseKey: String) {
        val targetMode = if (bookId == "lxx_gen" &&
            _uiState.value.otTextEdition != OtTextEdition.HEBREW &&
            chapterKey == "1" &&
            verseKey in listOf("1", "2", "3", "4", "5")
        ) {
            InterlinearMode.BATCH1
        } else {
            InterlinearMode.CORPUS
        }

        if (bookId != _uiState.value.activeBookId || _uiState.value.activeBook == null) {
            pendingJump = Triple(bookId, chapterKey, verseKey)
            _uiState.update {
                it.copy(
                    activeBookId = bookId,
                    activeCorpusWords = emptyList(),
                    interlinearMode = targetMode,
                    activeTab = AppTab.INTERLINEAR,
                    showInspectorSheet = false,
                    showGrammarSheet = false
                )
            }
            loadBook(bookId)
        } else {
            _uiState.update {
                it.copy(
                    activeChapterKey = chapterKey,
                    activeVerseKey = verseKey,
                    interlinearMode = targetMode,
                    activeTab = AppTab.INTERLINEAR,
                    showInspectorSheet = false,
                    showGrammarSheet = false
                )
            }
            rebuildCurrentCorpusWords()
        }
    }

    fun jumpFromRefString(refString: String) {
        val match = Regex("(Prolog|\\d+):([0-9]+[a-z]?)(?:\\s*\\(|$)").find(refString) ?: return
        val chapterKey = match.groupValues[1]
        val verseKey = match.groupValues[2]
        val prefix = refString.substringBefore(match.value).trim().lowercase()
        val matchedBook = when {
            prefix.isEmpty() -> null
            prefix == "gn" || prefix == "gén" || prefix == "gen" -> "lxx_gen"
            prefix == "jn" -> "nt_jhn"
            prefix == "1 jn" -> "nt_1jn"
            prefix == "ef" -> "nt_eph"
            prefix == "rom" || prefix == "ro" -> "nt_rom"
            prefix == "mt" -> "nt_mat"
            prefix == "hch" -> "nt_act"
            prefix == "ap" -> "nt_rev"
            prefix == "sal" -> "lxx_ps"
            else -> _uiState.value.catalog.firstOrNull {
                it.nameEs.lowercase() == prefix || it.nameEs.lowercase().startsWith(prefix)
            }?.id
        }
        val targetBook = matchedBook ?: _uiState.value.activeBookId
        jumpToBookVerse(targetBook, chapterKey, verseKey)
    }

    fun openLemmaInBookSearch(bookId: String, lemma: String) {
        _uiState.update {
            it.copy(
                activeBookId = bookId,
                activeTab = AppTab.SEARCH,
                pendingBookSearchQuery = lemma,
                showInspectorSheet = false,
                showGrammarSheet = false
            )
        }
        loadBook(bookId)
        ensureSearchIndexLoaded()
    }

    fun consumePendingBookSearchQuery() {
        _uiState.update { it.copy(pendingBookSearchQuery = null) }
    }

    fun selectWord(word: WordData, verseRef: String, openSheet: Boolean = true) {
        val sameWord = _uiState.value.selectedWord?.id == word.id
        val stateNow = _uiState.value
        val verseWords = stateNow.activeCorpusWords.ifEmpty {
            stateNow.batch1?.verses?.firstOrNull { v ->
                v.words.any { it.id == word.id }
            }?.words ?: emptyList()
        }
        val macula = activeMaculaVerseMap[word.id]
        val initialMorphDetail = GreekSyntaxAnalyzer.buildWordMorphDetail(word, tegmc = null)
        val syntaxDetail = GreekSyntaxAnalyzer.buildWordSyntaxDetail(word, verseWords, macula)
        val recIds = grammarRepo.recommendRulesForWord(word, verseWords)
        val rulesById = stateNow.grammarRules.associateBy { it.id }
        val recRules = recIds.mapNotNull { rulesById[it] }
        val lemmaHit = findLemmaConcordance(word, stateNow.lemmaIndex)

        _uiState.update {
            it.copy(
                selectedWord = word,
                selectedVerseRef = verseRef,
                showInspectorSheet = openSheet,
                activeWordMorphDetail = initialMorphDetail,
                activeWordSyntaxDetail = syntaxDetail,
                activeWordRecommendedRules = recRules,
                activeWordLemmaConcordance = lemmaHit,
                activeWordConcordance = if (sameWord) it.activeWordConcordance else null,
                loadingConcordance = !sameWord || it.activeWordConcordance == null,
                translatedTbesgFailed = if (sameWord) it.translatedTbesgFailed else false,
                translatedTflsjFailed = if (sameWord) it.translatedTflsjFailed else false,
                translatedOpenStrongsDoneKey = if (sameWord) it.translatedOpenStrongsDoneKey else null
            )
        }
        resolveTegmcAndLemmaConcordance(word)
        resolveOpenStrongs(word)
        resolveWordConcordance(word)
    }

    private fun resolveWordConcordance(word: WordData) {
        val targetWordId = word.id
        concordanceJob?.cancel()
        concordanceJob = viewModelScope.launch {
            val catalog = _uiState.value.catalog.ifEmpty {
                runCatching { repository.loadCatalog() }.getOrDefault(emptyList())
            }
            val report = runCatching {
                repository.loadWordConcordance(word, catalog)
            }.getOrNull()
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId) {
                    state.copy(
                        activeWordConcordance = report,
                        loadingConcordance = false
                    )
                } else state
            }
        }
    }

    private fun findLemmaConcordance(
        word: WordData,
        index: List<LemmaConcordanceEntry>?
    ): LemmaConcordanceEntry? {
        if (index.isNullOrEmpty()) return null
        val cleanStrong = word.strongsId.takeIf { it.isNotBlank() && it != "sin dato" }
        if (cleanStrong != null) {
            index.firstOrNull { it.s.equals(cleanStrong, ignoreCase = true) }?.let { return it }
        }
        val stripped = CcatParser.stripGreekDiacritics(word.lemma)
        return index.firstOrNull { it.l == word.lemma }
            ?: index.firstOrNull { CcatParser.stripGreekDiacritics(it.l) == stripped }
    }

    private fun resolveTegmcAndLemmaConcordance(word: WordData) {
        val targetWordId = word.id
        viewModelScope.launch {
            val isHebrew = word.corpusSource == "HEB"
            val tegmc = if (isHebrew) null else grammarRepo.lookupTegmc(word.morphCode)
            var morphDetail = GreekSyntaxAnalyzer.buildWordMorphDetail(word, tegmc)
            if (tegmc != null && tegmc.d.isNotBlank() && _uiState.value.autoTranslateStepBible) {
                val rec = translator.translateSourcedEntry(
                    store = translationStore,
                    sourceId = "STEPBible-TEGMC",
                    entryId = word.morphCode,
                    sourceVersion = "TEGMC-1.0",
                    originalText = tegmc.d
                )
                if (rec != null && rec.translatedText.isNotBlank()) {
                    morphDetail = morphDetail.copy(tegmcDescriptionEs = rec.translatedText)
                }
            }
            var lemmaIndex = _uiState.value.lemmaIndex
            if (lemmaIndex == null && lemmaLoadJob?.isActive != true) {
                lemmaIndex = runCatching { repository.loadLemmaIndex() }.getOrNull()
                if (lemmaIndex != null) {
                    _uiState.update { it.copy(lemmaIndex = lemmaIndex) }
                }
            }
            val lemmaHit = findLemmaConcordance(word, lemmaIndex)
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId) {
                    state.copy(
                        activeWordMorphDetail = morphDetail,
                        activeWordLemmaConcordance = lemmaHit ?: state.activeWordLemmaConcordance
                    )
                } else state
            }
        }
    }

    fun dismissInspectorSheet() {
        _uiState.update { it.copy(showInspectorSheet = false) }
    }

    fun clearSelectedWord() {
        _uiState.update { it.copy(selectedWord = null, showInspectorSheet = false) }
    }

    fun toggleAutoTranslateStepBible() {
        val next = !_uiState.value.autoTranslateStepBible
        _uiState.update { it.copy(autoTranslateStepBible = next) }
        if (next) {
            _uiState.value.selectedWord?.let { word ->
                translateTbesgForWord(word)
                val rawTflsj = _uiState.value.resolvedTflsjText
                if (_uiState.value.resolvedTflsjKey == word.id && rawTflsj != null) {
                    translateTflsjTextForWord(word.id, rawTflsj)
                }
                val openEntry = _uiState.value.resolvedOpenStrongsEntry
                if (_uiState.value.resolvedOpenStrongsKey == word.id && openEntry != null) {
                    translateOpenStrongsForWord(word.id, openEntry)
                }
            }
            val verseGlosses = _uiState.value.activeCorpusWords
                .filter { it.glossNeedsTranslation }
                .map { it.glossEs }
            translateSearchGlosses(verseGlosses)
        }
    }

    fun translateSearchGlosses(englishGlosses: List<String>) {
        if (!_uiState.value.autoTranslateStepBible || englishGlosses.isEmpty()) return
        val existing = _uiState.value.translatedGlossMap
        val missing = englishGlosses.map { it.trim() }.filter { it.isNotBlank() && !existing.containsKey(it) }.distinct()
        if (missing.isEmpty()) return

        viewModelScope.launch {
            val translated = translator.translateBatchGlosses(missing)
            if (translated.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(translatedGlossMap = state.translatedGlossMap + translated)
                }
            }
        }
    }

    private fun translateTbesgForWord(word: WordData) {
        if (!_uiState.value.autoTranslateStepBible) return
        val targetWordId = word.id
        val brief = word.lexiconTBESG.briefEnglishGloss
        val entry = word.lexiconTBESG.entry
        val entryKey = word.strongsId.takeIf { it.isNotBlank() && it != "sin dato" } ?: word.lemma
        viewModelScope.launch {
            val (glossEs, entryRecord) = coroutineScope {
                val gJob = async { translator.translateEnToEs(brief) }
                val eJob = async {
                    translator.translateSourcedEntry(
                        store = translationStore,
                        sourceId = "STEPBible-TBESG",
                        entryId = entryKey,
                        sourceVersion = "TBESG-1.0",
                        originalText = entry
                    )
                }
                gJob.await() to eJob.await()
            }
            val entryEs = entryRecord?.translatedText
            val provenance = when {
                entryRecord == null -> DataProvenance.ORIGINAL_LINGUISTIC_DATA
                entryRecord.reviewStatus == ReviewStatus.APPROVED -> DataProvenance.REVIEWED_TRANSLATION
                else -> DataProvenance.AUTO_TRANSLATION
            }
            val failed = entry.isNotBlank() &&
                entry.lowercase() != "sin dato" &&
                entry.any { it in 'a'..'z' || it in 'A'..'Z' } &&
                entryEs == null
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId) {
                    state.copy(
                        translatedTbesgKey = targetWordId,
                        translatedTbesgGloss = glossEs ?: brief,
                        translatedTbesgEntry = entryEs,
                        translatedTbesgProvenance = provenance,
                        translatedTbesgFailed = failed,
                        translatedGlossMap = if (!glossEs.isNullOrBlank()) {
                            state.translatedGlossMap + (brief.trim() to glossEs)
                        } else state.translatedGlossMap
                    )
                } else state
            }
        }
    }

    private fun translateTflsjTextForWord(targetWordId: String, rawTflsj: String) {
        if (!_uiState.value.autoTranslateStepBible) return
        val strongKey = _uiState.value.selectedWord?.strongsId?.takeIf { it.isNotBlank() && it != "sin dato" }
            ?: targetWordId
        viewModelScope.launch {
            val rec = translator.translateSourcedEntry(
                store = translationStore,
                sourceId = "STEPBible-TFLSJ",
                entryId = strongKey,
                sourceVersion = "TFLSJ-1.0",
                originalText = rawTflsj
            )
            val esText = rec?.translatedText
            val provenance = when {
                rec == null -> DataProvenance.ORIGINAL_LINGUISTIC_DATA
                rec.reviewStatus == ReviewStatus.APPROVED -> DataProvenance.REVIEWED_TRANSLATION
                else -> DataProvenance.AUTO_TRANSLATION
            }
            val failed = rawTflsj.any { it in 'a'..'z' || it in 'A'..'Z' } && esText == null
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId) {
                    state.copy(
                        translatedTflsjKey = targetWordId,
                        translatedTflsjText = esText,
                        translatedTflsjProvenance = provenance,
                        translatedTflsjFailed = failed
                    )
                } else state
            }
        }
    }

    private fun resolveTflsj(word: WordData) {
        if (word.corpusSource == "HEB") {
            _uiState.update {
                it.copy(resolvedTflsjKey = word.id, resolvedTflsjText = word.lexiconTFLSJ.entry)
            }
            return
        }
        if (!word.lexiconTFLSJ.entry.startsWith("Cargando")) {
            _uiState.update {
                it.copy(resolvedTflsjKey = word.id, resolvedTflsjText = word.lexiconTFLSJ.entry)
            }
            translateTflsjTextForWord(word.id, word.lexiconTFLSJ.entry)
            return
        }

        val match = Regex("^G0*(\\d+)", RegexOption.IGNORE_CASE).find(word.strongsId)
        if (match == null) {
            _uiState.update {
                it.copy(
                    resolvedTflsjKey = word.id,
                    resolvedTflsjText = "sin dato en TFLSJ (código Strong no disponible para este lema)"
                )
            }
            return
        }

        val num = match.groupValues[1].toIntOrNull() ?: 0
        val shardId = num % 20
        val cleanStrongs = "G${num.toString().padStart(4, '0')}"
        val exactId = word.strongsId
        val targetWordId = word.id

        viewModelScope.launch {
            try {
                val shard = repository.loadTflsjShard(shardId)
                val hit = shard[exactId] ?: shard[cleanStrongs]
                val text = if (hit != null) {
                    buildString {
                        if (hit.g.isNotEmpty()) append("${hit.g} — ")
                        if (hit.gl.isNotEmpty()) append("[${hit.gl}]\n\n")
                        append(hit.d)
                    }
                } else {
                    "sin dato en TFLSJ para $exactId"
                }
                _uiState.update {
                    if (it.selectedWord?.id == targetWordId) {
                        it.copy(resolvedTflsjKey = targetWordId, resolvedTflsjText = text)
                    } else it
                }
                if (hit != null) {
                    translateTflsjTextForWord(targetWordId, text)
                }
            } catch (_: Exception) {
                _uiState.update {
                    if (it.selectedWord?.id == targetWordId) {
                        it.copy(resolvedTflsjKey = targetWordId, resolvedTflsjText = "sin dato (error de carga TFLSJ)")
                    } else it
                }
            }
        }
    }

    suspend fun searchOpenStrongs(query: String): List<StrongDictionaryEntry> {
        if (!_uiState.value.openStrongsStatus.isReady) {
            openStrongsRepo.ensureLoaded().onSuccess { status ->
                _uiState.update { it.copy(openStrongsStatus = status) }
            }
        }
        return openStrongsRepo.search(query)
    }

    fun syncOpenStrongsInBackground() {
        if (_uiState.value.openStrongsStatus.isDownloading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(openStrongsStatus = it.openStrongsStatus.copy(isDownloading = true, error = null))
            }
            val res = openStrongsRepo.ensureLoaded()
            res.onSuccess { status ->
                val (greekGlosses, greekLemmaMap) = openStrongsRepo.loadGreekGlossAndLemmaMaps()
                _uiState.update {
                    it.copy(
                        openStrongsStatus = status,
                        greekStrongGlosses = greekGlosses,
                        greekLemmaToStrongs = greekLemmaMap
                    )
                }
                if (_uiState.value.activeBook != null) {
                    rebuildCurrentCorpusWords()
                }
                _uiState.value.selectedWord?.let { resolveOpenStrongs(it) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        openStrongsStatus = it.openStrongsStatus.copy(
                            isDownloading = false,
                            error = err.message ?: "No se pudieron indexar los diccionarios Strong."
                        )
                    )
                }
            }
        }
    }

    fun translateOpenStrongsSearchResults(entries: List<StrongDictionaryEntry>) {
        // Los diccionarios Strong integrados ya están en español nativo.
    }

    private fun resolveOpenStrongs(word: WordData) {
        val targetWordId = word.id
        val strongId = word.strongsId
        val isHebrew = word.corpusSource == "HEB"
        viewModelScope.launch {
            if (!_uiState.value.openStrongsStatus.isReady) {
                openStrongsRepo.ensureLoaded().onSuccess { status ->
                    _uiState.update { it.copy(openStrongsStatus = status) }
                }
            }
            val entry = runCatching {
                openStrongsRepo.lookup(
                    strongCode = strongId,
                    fallbackLemma = word.lemma,
                    isHebrew = isHebrew
                )
            }.getOrNull()
            val formatted = entry?.toFormattedSpanishText()
            _uiState.update {
                if (it.selectedWord?.id == targetWordId) {
                    it.copy(
                        resolvedOpenStrongsKey = targetWordId,
                        resolvedOpenStrongsEntry = entry,
                        translatedOpenStrongsText = formatted,
                        translatedOpenStrongsProvenance = DataProvenance.ORIGINAL_LINGUISTIC_DATA,
                        translatedOpenStrongsDoneKey = targetWordId
                    )
                } else it
            }
        }
    }

    private fun translateOpenStrongsForWord(targetWordId: String, entry: StrongDictionaryEntry) {
        val enText = entry.toFormattedEnglishText()
        if (enText.isBlank()) {
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId && state.resolvedOpenStrongsEntry?.code == entry.code) {
                    state.copy(translatedOpenStrongsDoneKey = targetWordId)
                } else state
            }
            return
        }
        viewModelScope.launch {
            val rec = translator.translateSourcedEntry(
                store = translationStore,
                sourceId = "OpenScriptures-Strong",
                entryId = entry.code,
                sourceVersion = "OpenScriptures-1.0",
                originalText = enText
            )
            val provenance = when {
                rec == null -> DataProvenance.ORIGINAL_LINGUISTIC_DATA
                rec.reviewStatus == ReviewStatus.APPROVED -> DataProvenance.REVIEWED_TRANSLATION
                else -> DataProvenance.AUTO_TRANSLATION
            }
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId && state.resolvedOpenStrongsEntry?.code == entry.code) {
                    state.copy(
                        translatedOpenStrongsText = rec?.translatedText,
                        translatedOpenStrongsProvenance = provenance,
                        translatedOpenStrongsDoneKey = targetWordId
                    )
                } else state
            }
        }
    }

    fun resample20() {
        val book = _uiState.value.activeBook ?: return
        viewModelScope.launch(Dispatchers.Default) {
            val pool = mutableListOf<Triple<Int, Int, Pair<String, CompactVerse>>>()
            book.chapters.forEachIndexed { cIdx, ch ->
                ch.vs.forEachIndexed { vIdx, vs ->
                    if (book.id == "lxx_gen" && ch.c == "1" && vs.v in listOf("1", "2", "3", "4", "5")) {
                        return@forEachIndexed
                    }
                    pool.add(Triple(cIdx, vIdx, ch.c to vs))
                }
            }
            val picked = pool.shuffled().take(20).sortedWith(compareBy({ it.first }, { it.second }))
            val newSamples = picked.map { (_, _, chAndVs) ->
                val (c, vs) = chAndVs
                SampleMeta(
                    bookId = book.id,
                    chapterKey = c,
                    verseKey = vs.v,
                    sample = RandomVerseSample(
                        refGreek = "${book.nameEs} ${vs.gr}",
                        refSpanish = "${book.nameEs} ${vs.sp}",
                        tvtmsNote = vs.tv,
                        greekText = vs.w.joinToString(" ") { it.f },
                        wordCount = vs.w.size,
                        words = vs.w.map { w ->
                            RawCcatWord(
                                form = w.f,
                                beta = w.b ?: "",
                                translit = w.t,
                                lemma = w.l,
                                ccatRoot = w.r ?: w.l,
                                ccatPrefix = w.p ?: "",
                                prefixReconstructed = !w.p.isNullOrEmpty(),
                                morph = w.m
                            )
                        }
                    )
                )
            }
            _uiState.update {
                it.copy(
                    sampleSourceName = "${book.nameEs} (${book.source})",
                    samples = newSamples
                )
            }
        }
    }

    fun loadUploadedMlxx(fileName: String, content: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val preview = CcatParser.parseUploadedMlxxPreview(content, 25)
            _uiState.update {
                it.copy(
                    uploadedMlxxName = fileName,
                    uploadedMlxxPreview = preview
                )
            }
        }
    }

    fun setManuscriptImage(uri: Uri?) {
        _uiState.update {
            it.copy(
                manuscriptImageUri = uri,
                manuscriptHotspots = emptyList()
            )
        }
    }

    fun addOrMoveHotspot(word: WordData, verseRef: String, xFraction: Float, yFraction: Float) {
        val clampedX = xFraction.coerceIn(0.05f, 0.95f)
        val clampedY = yFraction.coerceIn(0.05f, 0.95f)
        _uiState.update { state ->
            val filtered = state.manuscriptHotspots.filterNot { it.wordId == word.id }
            state.copy(
                manuscriptHotspots = filtered + ImageHotspot(
                    id = "hs-${word.id}",
                    xFraction = clampedX,
                    yFraction = clampedY,
                    wordId = word.id,
                    greekForm = word.greekForm,
                    verseRef = verseRef
                )
            )
        }
    }
}
