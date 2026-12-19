package com.example.ui

import android.app.Application
import android.content.ComponentCallbacks2
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.BatchData
import com.example.data.BibleBookMeta
import com.example.data.BibleTranslationsRepository
import com.example.data.BibleVerseTranslation
import com.example.data.BookCorpus
import com.example.data.CompactVerse
import com.example.data.CorpusRepository
import com.example.data.DataProvenance
import com.example.data.GrammarRuleEntry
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
    val samples: List<SampleMeta> = emptyList(),
    val sampleSourceName: String = "Génesis (CCAT lxxmorph)",
    val uploadedMlxxName: String = "",
    val uploadedMlxxPreview: List<ParsedMlxxVersePreview>? = null,
    val manuscriptImageUri: Uri? = null,
    val manuscriptHotspots: List<ImageHotspot> = emptyList(),
    val otTextEdition: OtTextEdition = OtTextEdition.LXX,
    val ntTextFilterMode: NtTextFilterMode = NtTextFilterMode.HGIB,
    val autoTranslateStepBible: Boolean = true,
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
    // Grammar Library & Glossary Modal (2 tabs: Reglas gramaticales / Glosario completo)
    val showGrammarSheet: Boolean = false,
    val grammarSheetTab: Int = 0,
    val selectedGrammarRuleId: String? = null,
    val grammarRules: List<GrammarRuleEntry> = emptyList(),
    // Philological & Syntactic Inspector State
    val activeVerseSyntaxReport: VerseSyntaxReport? = null,
    val activeWordMorphDetail: WordMorphDetail? = null,
    val activeWordSyntaxDetail: WordSyntaxDetail? = null,
    val activeWordRecommendedRules: List<GrammarRuleEntry> = emptyList(),
    val activeWordLemmaConcordance: LemmaConcordanceEntry? = null,
    val activeWordConcordance: WordConcordanceReport? = null,
    val loadingConcordance: Boolean = false,
    // Quick Note Draft from Interlinear & Lemma Search Jump
    val draftNoteBookId: String? = null,
    val draftNoteVerseRef: String? = null,
    val pendingBookSearchQuery: String? = null,
    // Spanish Bible Translations Comparison
    val loadingTranslations: Boolean = false,
    val batch1TranslationsLoading: Boolean = false,
    val activeVerseTranslations: List<BibleVerseTranslation> = emptyList(),
    val batch1VerseTranslations: Map<String, List<BibleVerseTranslation>> = emptyMap()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private companion object {
        val GENESIS_REF_REGEX = Regex("Gn\\s+(\\d+):(\\d+)")
        val REF_PARSE_REGEX = Regex("(Prolog|\\d+):([0-9]+[a-z]?)(?:\\s*\\(|$)")
    }

    private val repository = CorpusRepository(application.applicationContext)
    private val openStrongsRepo = OpenStrongsRepository(application.applicationContext)
    private val translator = StepBibleTranslator(application.applicationContext)
    private val grammarRepo = GreekGrammarRepository(application.applicationContext)
    private val translationStore = GrammarTranslationStore(application.applicationContext)
    private val translationsRepository = BibleTranslationsRepository(application.applicationContext)
    val studyNotesRepository = StudyNotesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var pendingJump: Triple<String, String, String>? = null
    private var loadBookJob: Job? = null
    private var verseBuildJob: Job? = null
    private var lemmaLoadJob: Job? = null
    private var samplesLoadJob: Job? = null
    private var wordAnalysisJob: Job? = null
    private var tegmcJob: Job? = null
    private var openStrongsJob: Job? = null
    private var concordanceJob: Job? = null
    private var translationsJob: Job? = null
    private var batch1TranslationsJob: Job? = null
    @Volatile
    private var batch1TranslationsLoaded: Boolean = false
    @Volatile
    private var cachedBookOccurrences: Pair<String, Map<String, BookLemmaOccurrence>>? = null
    @Volatile
    private var cachedMaculaBook: Pair<String, Map<String, List<MaculaWordAnnotation>>>? = null
    @Volatile
    private var activeMaculaVerseMap: Map<String, MaculaWordAnnotation> = emptyMap()
    @Volatile
    private var lemmaByStrongs: Map<String, LemmaConcordanceEntry> = emptyMap()
    @Volatile
    private var lemmaByExact: Map<String, LemmaConcordanceEntry> = emptyMap()
    @Volatile
    private var lemmaByStripped: Map<String, LemmaConcordanceEntry> = emptyMap()
    private var indexedLemmaSource: List<LemmaConcordanceEntry>? = null

    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int) {
        repository.trimMemory(level)
        translationsRepository.trimMemory(level)
        openStrongsRepo.trimMemory(level)
        grammarRepo.trimMemory(level)
        translator.trimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            cachedBookOccurrences = null
            cachedMaculaBook = null
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE
        ) {
            indexedLemmaSource = null
            lemmaByStrongs = emptyMap()
            lemmaByExact = emptyMap()
            lemmaByStripped = emptyMap()
        }
    }

    private fun buildLemmaLookupMaps(index: List<LemmaConcordanceEntry>) {
        if (indexedLemmaSource === index && lemmaByExact.isNotEmpty()) return
        val byStrongs = HashMap<String, LemmaConcordanceEntry>(index.size)
        val byExact = HashMap<String, LemmaConcordanceEntry>(index.size)
        val byStripped = HashMap<String, LemmaConcordanceEntry>(index.size)
        for (entry in index) {
            if (entry.s.isNotBlank()) {
                val key = entry.s.uppercase()
                if (!byStrongs.containsKey(key)) byStrongs[key] = entry
            }
            if (!byExact.containsKey(entry.l)) byExact[entry.l] = entry
            val stripped = CcatParser.stripGreekDiacritics(entry.l)
            if (!byStripped.containsKey(stripped)) byStripped[stripped] = entry
        }
        lemmaByStrongs = byStrongs
        lemmaByExact = byExact
        lemmaByStripped = byStripped
        indexedLemmaSource = index
    }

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
                if (_uiState.value.activeTab == AppTab.INTERLINEAR) {
                    ensureBatch1TranslationsLoaded()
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
                    withContext(Dispatchers.Default) { buildLemmaLookupMaps(idx) }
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
                        val m = GENESIS_REF_REGEX.find(s.refGreek)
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
        if (prev == edition) return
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
            loadActiveVerseTranslations(book.id, chObj.c, vsObj.v)
        }
    }

    private fun ensureBatch1TranslationsLoaded() {
        if (batch1TranslationsLoaded || batch1TranslationsJob?.isActive == true) return
        loadBatch1Translations()
    }

    private fun loadBatch1Translations() {
        batch1TranslationsJob?.cancel()
        batch1TranslationsJob = viewModelScope.launch {
            _uiState.update { it.copy(batch1TranslationsLoading = true) }
            val map = runCatching {
                translationsRepository.getChapterVersesTranslations(
                    bookId = "lxx_gen",
                    chapterKey = "1",
                    verseKeys = listOf("1", "2", "3", "4", "5")
                )
            }.getOrDefault(emptyMap())
            batch1TranslationsLoaded = true
            _uiState.update {
                it.copy(
                    batch1VerseTranslations = if (map.isNotEmpty()) map else it.batch1VerseTranslations,
                    batch1TranslationsLoading = false
                )
            }
        }
    }

    private fun loadActiveVerseTranslations(bookId: String, chapterKey: String, verseKey: String) {
        translationsJob?.cancel()
        translationsJob = viewModelScope.launch {
            _uiState.update { it.copy(loadingTranslations = true) }
            val list = runCatching {
                translationsRepository.getVerseTranslations(bookId, chapterKey, verseKey)
            }.getOrDefault(emptyList())
            _uiState.update { state ->
                if (state.activeBookId == bookId &&
                    state.activeChapterKey == chapterKey &&
                    state.activeVerseKey == verseKey
                ) {
                    state.copy(
                        activeVerseTranslations = list,
                        loadingTranslations = false
                    )
                } else {
                    state
                }
            }
        }
    }

    suspend fun loadBatch1JsonText(): String = repository.loadBatch1JsonText()

    fun setActiveTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        when (tab) {
            AppTab.INTERLINEAR -> {
                ensureActiveBookLoaded()
                if (_uiState.value.interlinearMode == InterlinearMode.BATCH1) {
                    ensureBatch1TranslationsLoaded()
                }
            }
            AppTab.SEARCH -> ensureSearchIndexLoaded()
            else -> {}
        }
    }

    fun setInterlinearMode(mode: InterlinearMode) {
        _uiState.update { it.copy(interlinearMode = mode) }
        if (mode == InterlinearMode.CORPUS) {
            ensureActiveBookLoaded()
        } else {
            ensureBatch1TranslationsLoaded()
        }
    }

    fun toggleDarkMode() {
        _uiState.update { it.copy(darkMode = !it.darkMode) }
    }

    fun openGrammarLibrary(tab: Int = 0) {
        viewModelScope.launch {
            if (_uiState.value.grammarRules.isEmpty()) {
                val rules = grammarRepo.loadRules()
                _uiState.update { it.copy(grammarRules = rules) }
            }
            _uiState.update {
                it.copy(
                    showGrammarSheet = true,
                    grammarSheetTab = tab.coerceIn(0, 1),
                    showInspectorSheet = false
                )
            }
        }
    }

    fun openGrammarRule(ruleId: String) {
        viewModelScope.launch {
            if (_uiState.value.grammarRules.isEmpty()) {
                val rules = grammarRepo.loadRules()
                _uiState.update { it.copy(grammarRules = rules) }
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

    fun jumpToBookVerse(
        bookId: String,
        chapterKey: String,
        verseKey: String,
        preferOtEdition: OtTextEdition? = null
    ) {
        val resolvedOtEdition = if (preferOtEdition != null && bookId.startsWith("lxx_")) {
            preferOtEdition
        } else {
            _uiState.value.otTextEdition
        }
        val editionChanged = resolvedOtEdition != _uiState.value.otTextEdition
        val targetMode = if (bookId == "lxx_gen" &&
            resolvedOtEdition != OtTextEdition.HEBREW &&
            chapterKey == "1" &&
            verseKey in listOf("1", "2", "3", "4", "5")
        ) {
            InterlinearMode.BATCH1
        } else {
            InterlinearMode.CORPUS
        }

        if (bookId != _uiState.value.activeBookId || _uiState.value.activeBook == null || editionChanged) {
            pendingJump = Triple(bookId, chapterKey, verseKey)
            _uiState.update {
                it.copy(
                    otTextEdition = resolvedOtEdition,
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
        if (targetMode == InterlinearMode.BATCH1) {
            ensureBatch1TranslationsLoaded()
        }
    }

    fun jumpFromRefString(refString: String) {
        val match = REF_PARSE_REGEX.find(refString) ?: return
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
            prefix == "ap" || prefix == "rev" || prefix.startsWith("revelaci") -> "nt_rev"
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
        val stateNow = _uiState.value
        val sameWord = stateNow.selectedWord?.id == word.id
        val verseWords = stateNow.activeCorpusWords.ifEmpty {
            stateNow.batch1?.verses?.firstOrNull { v ->
                v.words.any { it.id == word.id }
            }?.words ?: emptyList()
        }
        val macula = activeMaculaVerseMap[word.id]
        val lemmaIndexSnap = stateNow.lemmaIndex
        val rulesFallback = stateNow.grammarRules

        _uiState.update {
            it.copy(
                selectedWord = word,
                selectedVerseRef = verseRef,
                showInspectorSheet = openSheet,
                activeWordMorphDetail = if (sameWord) it.activeWordMorphDetail else null,
                activeWordSyntaxDetail = if (sameWord) it.activeWordSyntaxDetail else null,
                activeWordRecommendedRules = if (sameWord) it.activeWordRecommendedRules else emptyList(),
                activeWordLemmaConcordance = if (sameWord) it.activeWordLemmaConcordance else null,
                activeWordConcordance = if (sameWord) it.activeWordConcordance else null,
                loadingConcordance = !sameWord || it.activeWordConcordance == null,
                translatedOpenStrongsDoneKey = if (sameWord) it.translatedOpenStrongsDoneKey else null
            )
        }

        wordAnalysisJob?.cancel()
        wordAnalysisJob = viewModelScope.launch(Dispatchers.Default) {
            val initialMorphDetail = GreekSyntaxAnalyzer.buildWordMorphDetail(word, tegmc = null)
            val syntaxDetail = GreekSyntaxAnalyzer.buildWordSyntaxDetail(word, verseWords, macula)
            val recIds = grammarRepo.recommendRulesForWord(word, verseWords)
            val cachedById = grammarRepo.getCachedRulesById()
            val recRules = if (cachedById.isNotEmpty()) {
                recIds.mapNotNull { cachedById[it] }
            } else {
                val fallbackMap = rulesFallback.associateBy { it.id }
                recIds.mapNotNull { fallbackMap[it] }
            }
            val lemmaHit = findLemmaConcordance(word, lemmaIndexSnap)
            _uiState.update { current ->
                if (current.selectedWord?.id == word.id) {
                    current.copy(
                        activeWordMorphDetail = current.activeWordMorphDetail ?: initialMorphDetail,
                        activeWordSyntaxDetail = syntaxDetail,
                        activeWordRecommendedRules = recRules,
                        activeWordLemmaConcordance = lemmaHit ?: current.activeWordLemmaConcordance
                    )
                } else current
            }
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
        if (indexedLemmaSource !== index || lemmaByExact.isEmpty()) {
            buildLemmaLookupMaps(index)
        }
        val cleanStrong = word.strongsId.takeIf { it.isNotBlank() && it != "sin dato" }
        if (cleanStrong != null) {
            lemmaByStrongs[cleanStrong.uppercase()]?.let { return it }
        }
        lemmaByExact[word.lemma]?.let { return it }
        val stripped = CcatParser.stripGreekDiacritics(word.lemma)
        return lemmaByStripped[stripped]
    }

    private fun resolveTegmcAndLemmaConcordance(word: WordData) {
        val targetWordId = word.id
        tegmcJob?.cancel()
        tegmcJob = viewModelScope.launch {
            val isHebrew = word.corpusSource == "HEB"
            val tegmc = if (isHebrew) null else grammarRepo.lookupTegmc(word.morphCode)
            var morphDetail = withContext(Dispatchers.Default) {
                GreekSyntaxAnalyzer.buildWordMorphDetail(word, tegmc)
            }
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
                    withContext(Dispatchers.Default) { buildLemmaLookupMaps(lemmaIndex) }
                    _uiState.update { it.copy(lemmaIndex = lemmaIndex) }
                }
            }
            val lemmaHit = withContext(Dispatchers.Default) {
                findLemmaConcordance(word, lemmaIndex)
            }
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
        openStrongsJob?.cancel()
        openStrongsJob = viewModelScope.launch {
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
