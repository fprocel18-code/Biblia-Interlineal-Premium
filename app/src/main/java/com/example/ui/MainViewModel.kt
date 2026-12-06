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
import com.example.data.LemmaConcordanceEntry
import com.example.data.NtGlossMap
import com.example.data.NtTextFilterMode
import com.example.data.OpenStrongsRepository
import com.example.data.OpenStrongsStatus
import com.example.data.RandomVerseSample
import com.example.data.RawCcatWord
import com.example.data.StrongDictionaryEntry
import com.example.data.StudyNote
import com.example.data.StudyNotesRepository
import com.example.data.TbesgAll
import com.example.data.WordData
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.utils.BookLemmaOccurrence
import com.example.utils.CcatParser
import com.example.utils.ParsedMlxxVersePreview
import com.example.utils.StepBibleTranslator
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
    val learnModule: Int = 1,
    val darkMode: Boolean = false,
    val batch1: BatchData? = null,
    val catalog: List<BibleBookMeta> = emptyList(),
    val activeBook: BookCorpus? = null,
    val activeCorpusWords: List<WordData> = emptyList(),
    val loadingBook: Boolean = true,
    val tbesgAll: TbesgAll? = null,
    val ntGlossMap: NtGlossMap? = null,
    val lemmaIndex: List<LemmaConcordanceEntry>? = null,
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
    val ntTextFilterMode: NtTextFilterMode = NtTextFilterMode.NA28,
    val autoTranslateStepBible: Boolean = true,
    val translatedTbesgKey: String? = null,
    val translatedTbesgGloss: String? = null,
    val translatedTbesgEntry: String? = null,
    val translatedTbesgFailed: Boolean = false,
    val translatedTflsjKey: String? = null,
    val translatedTflsjText: String? = null,
    val translatedTflsjFailed: Boolean = false,
    val translatedGlossMap: Map<String, String> = emptyMap(),
    val openStrongsStatus: OpenStrongsStatus = OpenStrongsStatus(),
    val resolvedOpenStrongsKey: String? = null,
    val resolvedOpenStrongsEntry: StrongDictionaryEntry? = null,
    val translatedOpenStrongsText: String? = null,
    val translatedOpenStrongsDoneKey: String? = null,
    val translatedStrongSearchMap: Map<String, String> = emptyMap(),
    val currentUserId: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CorpusRepository(application.applicationContext)
    private val openStrongsRepo = OpenStrongsRepository(application.applicationContext)
    private val translator = StepBibleTranslator(application.applicationContext)
    val studyNotesRepository = StudyNotesRepository(application.applicationContext)

    private val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
    private val authStateListener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _uiState.update { it.copy(currentUserId = user?.uid) }
    }

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var pendingJump: Triple<String, String, String>? = null
    private var loadBookJob: Job? = null
    private var verseBuildJob: Job? = null
    private var lemmaLoadJob: Job? = null
    private var samplesLoadJob: Job? = null
    private var cachedBookOccurrences: Pair<String, Map<String, BookLemmaOccurrence>>? = null

    init {
        auth.addAuthStateListener(authStateListener)
        _uiState.update { it.copy(currentUserId = auth.currentUser?.uid) }
        loadInitialDataStaged()
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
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

                // Stage 2: Load Batch 1, TBESG lexicon, and NT Spanish gloss index
                val batch1 = repository.loadBatch1()
                val tbesg = repository.loadTbesgAll()
                val ntGlossMap = repository.loadNtGlossMap()
                val firstWord = batch1.verses.firstOrNull()?.words?.firstOrNull()
                val firstRef = batch1.verses.firstOrNull()?.refDisplay ?: "Gn 1:1 (1:1)"

                _uiState.update {
                    it.copy(
                        batch1 = batch1,
                        tbesgAll = tbesg,
                        ntGlossMap = ntGlossMap,
                        selectedWord = it.selectedWord ?: firstWord,
                        selectedVerseRef = if (it.selectedWord == null) firstRef else it.selectedVerseRef
                    )
                }

                // Rebuild current verse if the user already opened a book before Stage 2 completed
                if (_uiState.value.activeBook != null) {
                    rebuildCurrentCorpusWords()
                }

                // Stage 3: Politely warm up ML Kit / Strong dictionary after initial navigation settles
                delay(1200)
                launch { translator.warmUpModel() }
                if (!strongsStatus.isReady || strongsStatus.hebrewCount < 1000) {
                    syncOpenStrongsInBackground()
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
        if (_uiState.value.lemmaIndex != null || lemmaLoadJob?.isActive == true) return
        lemmaLoadJob = viewModelScope.launch {
            runCatching { repository.loadLemmaIndex() }.onSuccess { idx ->
                _uiState.update { it.copy(lemmaIndex = idx) }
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
            val bookData = repository.loadBook(bookId, mode)
            val occIndex = repository.getOrBuildBookOccurrences(bookData)
            cachedBookOccurrences = bookData.id to occIndex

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
        if (currentActive != null && currentActive.id == bookId) {
            return currentActive
        }
        return runCatching {
            repository.loadBook(bookId, _uiState.value.ntTextFilterMode)
        }.getOrNull()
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
                ntGlossMap = ntGlossMap
            )
            _uiState.update { current ->
                if (current.activeBook?.id == book.id &&
                    current.activeChapterKey == chKey &&
                    current.activeVerseKey == vKey
                ) {
                    current.copy(activeCorpusWords = words)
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
            AppTab.VERIFICATION -> ensureVerificationSamplesLoaded()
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

    fun setLearnModule(moduleNum: Int) {
        _uiState.update { it.copy(learnModule = moduleNum) }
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
        val targetMode = if (bookId == "lxx_gen" && chapterKey == "1" && verseKey in listOf("1", "2", "3", "4", "5")) {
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
                    showInspectorSheet = false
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
                    showInspectorSheet = false
                )
            }
            rebuildCurrentCorpusWords()
        }
    }

    fun jumpFromRefString(refString: String) {
        val match = Regex("(Prolog|\\d+):([0-9]+[a-z]?)(?:\\s*\\(|$)").find(refString) ?: return
        val chapterKey = match.groupValues[1]
        val verseKey = match.groupValues[2]
        val targetBook = if (refString.startsWith("Gn ")) "lxx_gen" else _uiState.value.activeBookId
        jumpToBookVerse(targetBook, chapterKey, verseKey)
    }

    fun openLearnModule(moduleNum: Int) {
        _uiState.update {
            it.copy(
                learnModule = moduleNum,
                activeTab = AppTab.LEARN,
                showInspectorSheet = false
            )
        }
    }

    fun selectWord(word: WordData, verseRef: String, openSheet: Boolean = true) {
        val sameWord = _uiState.value.selectedWord?.id == word.id
        _uiState.update {
            it.copy(
                selectedWord = word,
                selectedVerseRef = verseRef,
                showInspectorSheet = openSheet,
                translatedTbesgFailed = if (sameWord) it.translatedTbesgFailed else false,
                translatedTflsjFailed = if (sameWord) it.translatedTflsjFailed else false,
                translatedOpenStrongsDoneKey = if (sameWord) it.translatedOpenStrongsDoneKey else null
            )
        }
        resolveTflsj(word)
        translateTbesgForWord(word)
        resolveOpenStrongs(word)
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
        viewModelScope.launch {
            val (glossEs, entryEs) = coroutineScope {
                val gJob = async { translator.translateEnToEs(brief) }
                val eJob = async { translator.translateEnToEs(entry) }
                gJob.await() to eJob.await()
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
        viewModelScope.launch {
            val esText = translator.translateEnToEs(rawTflsj)
            val failed = rawTflsj.any { it in 'a'..'z' || it in 'A'..'Z' } && esText == null
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId) {
                    state.copy(
                        translatedTflsjKey = targetWordId,
                        translatedTflsjText = esText,
                        translatedTflsjFailed = failed
                    )
                } else state
            }
        }
    }

    private fun resolveTflsj(word: WordData) {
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

    suspend fun searchOpenStrongs(query: String): List<StrongDictionaryEntry> = openStrongsRepo.search(query)

    fun syncOpenStrongsInBackground() {
        if (_uiState.value.openStrongsStatus.isDownloading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(openStrongsStatus = it.openStrongsStatus.copy(isDownloading = true, error = null))
            }
            val res = openStrongsRepo.ensureDownloaded()
            res.onSuccess { status ->
                _uiState.update { it.copy(openStrongsStatus = status) }
                _uiState.value.selectedWord?.let { resolveOpenStrongs(it) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        openStrongsStatus = it.openStrongsStatus.copy(
                            isDownloading = false,
                            error = err.message ?: "No se pudo descargar el diccionario Strong."
                        )
                    )
                }
            }
        }
    }

    fun translateOpenStrongsSearchResults(entries: List<StrongDictionaryEntry>) {
        if (!_uiState.value.autoTranslateStepBible || entries.isEmpty()) return
        val existing = _uiState.value.translatedStrongSearchMap
        val missing = entries.filter { !existing.containsKey(it.code) }.take(20)
        if (missing.isEmpty()) return

        viewModelScope.launch {
            val updates = mutableMapOf<String, String>()
            for (entry in missing) {
                val enText = entry.toFormattedEnglishText()
                val esText = translator.translateEnToEs(enText)
                if (!esText.isNullOrBlank()) {
                    updates[entry.code] = esText
                }
            }
            if (updates.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(translatedStrongSearchMap = state.translatedStrongSearchMap + updates)
                }
            }
        }
    }

    private fun resolveOpenStrongs(word: WordData) {
        if (!_uiState.value.openStrongsStatus.isReady) return
        val targetWordId = word.id
        val strongId = word.strongsId
        if (strongId.isBlank() || strongId == "sin dato") {
            _uiState.update {
                if (it.selectedWord?.id == targetWordId) {
                    it.copy(
                        resolvedOpenStrongsKey = targetWordId,
                        resolvedOpenStrongsEntry = null,
                        translatedOpenStrongsText = null,
                        translatedOpenStrongsDoneKey = targetWordId
                    )
                } else it
            }
            return
        }
        viewModelScope.launch {
            val entry = runCatching { openStrongsRepo.lookup(strongId) }.getOrNull()
            _uiState.update {
                if (it.selectedWord?.id == targetWordId) {
                    it.copy(
                        resolvedOpenStrongsKey = targetWordId,
                        resolvedOpenStrongsEntry = entry,
                        translatedOpenStrongsText = null,
                        translatedOpenStrongsDoneKey = if (entry == null) targetWordId else null
                    )
                } else it
            }
            if (entry != null && _uiState.value.autoTranslateStepBible) {
                translateOpenStrongsForWord(targetWordId, entry)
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
            val esText = translator.translateEnToEs(enText)
            _uiState.update { state ->
                if (state.selectedWord?.id == targetWordId && state.resolvedOpenStrongsEntry?.code == entry.code) {
                    state.copy(
                        translatedOpenStrongsText = esText,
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
