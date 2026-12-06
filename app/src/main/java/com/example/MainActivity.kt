package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.ui.InterlinearMode
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.GrammarLibrarySheet
import com.example.ui.components.WordDetailBottomSheet
import com.example.ui.components.WordDetailSidebar
import com.example.ui.screens.HomeBrowseScreen
import com.example.ui.screens.InterlinearScreen
import com.example.ui.screens.ManuscriptScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StudyNotesScreen
import com.example.ui.screens.VerificationScreen
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.SeptuagintaTheme

private val ThemeButtonShape = RoundedCornerShape(6.dp)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SeptuagintaTheme(darkTheme = uiState.darkMode) {
                SeptuagintaAppShell(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    @DrawableRes val drawableRes: Int? = null,
    val selectedVector: ImageVector? = null,
    val unselectedVector: ImageVector? = null
)

private val NAV_ITEMS = listOf(
    NavTabItem(AppTab.HOME, R.string.nav_home, drawableRes = R.drawable.ic_book),
    NavTabItem(AppTab.INTERLINEAR, R.string.nav_interlinear, drawableRes = R.drawable.ic_auto_stories),
    NavTabItem(AppTab.MANUSCRIPT, R.string.nav_manuscript, drawableRes = R.drawable.ic_image),
    NavTabItem(AppTab.SEARCH, R.string.nav_search, selectedVector = Icons.Filled.Search, unselectedVector = Icons.Outlined.Search),
    NavTabItem(AppTab.VERIFICATION, R.string.nav_verification, drawableRes = R.drawable.ic_data_object),
    NavTabItem(AppTab.NOTES, R.string.nav_notes, drawableRes = R.drawable.ic_menu_book)
)

@Composable
private fun SeptuagintaAppShell(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    if (uiState.activeTab != AppTab.HOME) {
        BackHandler {
            viewModel.setActiveTab(AppTab.HOME)
        }
    }

    val catalogMap = remember(uiState.catalog) { uiState.catalog.associateBy { it.id } }
    val activeBookMeta = catalogMap[uiState.activeBookId]
    val activeBookName = if (uiState.interlinearMode == InterlinearMode.BATCH1) {
        "Génesis"
    } else {
        uiState.activeBook?.nameEs ?: "Génesis"
    }
    val showInspector = uiState.activeTab == AppTab.INTERLINEAR || uiState.activeTab == AppTab.MANUSCRIPT

    val topTitle = when (uiState.activeTab) {
        AppTab.HOME -> stringResource(R.string.app_name)
        AppTab.INTERLINEAR ->
            if (uiState.interlinearMode == InterlinearMode.BATCH1) {
                "Génesis 1:1–5 · Interlineal"
            } else {
                "${activeBookMeta?.nameEs ?: "Corpus"} · Interlineal"
            }
        AppTab.MANUSCRIPT -> "Manuscrito y uncial"
        AppTab.SEARCH -> "Buscar y concordancia"
        AppTab.VERIFICATION -> "Datos, Strong y muestra"
        AppTab.NOTES -> "Notas de estudio y etiquetas"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                CompactTopBar(
                    title = topTitle,
                    darkMode = uiState.darkMode,
                    onBrandClick = { viewModel.setActiveTab(AppTab.HOME) },
                    onToggleDarkMode = { viewModel.toggleDarkMode() }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    LightweightBottomTabBar(
                        activeTab = uiState.activeTab,
                        onSelectTab = { viewModel.setActiveTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setActiveTab(item.tab) },
                                icon = {
                                    if (item.drawableRes != null) {
                                        Icon(
                                            painter = painterResource(item.drawableRes),
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = (if (selected) item.selectedVector else item.unselectedVector)!!,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("rail_${item.tab.route}")
                            )
                        }
                    }
                }

                // Main Workspace + Optional Expanded Sidebar
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .widthIn(max = 880.dp)
                    ) {
                        uiState.corpusError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (uiState.activeTab) {
                                AppTab.HOME -> HomeBrowseScreen(
                                    catalog = uiState.catalog,
                                    selectedBookId = uiState.activeBookId,
                                    selectedChapterKey = uiState.activeChapterKey,
                                    selectedVerseKey = uiState.activeVerseKey,
                                    activeBook = uiState.activeBook,
                                    ntTextFilterMode = uiState.ntTextFilterMode,
                                    onLoadBookChapters = { bookId -> viewModel.loadBookForBrowse(bookId) },
                                    onSelectBookAndNavigate = { bId, chKey, vKey ->
                                        viewModel.jumpToBookVerse(bId, chKey, vKey)
                                        viewModel.setActiveTab(AppTab.INTERLINEAR)
                                    }
                                )

                                AppTab.INTERLINEAR -> InterlinearScreen(
                                    batchVerses = uiState.batch1?.verses ?: emptyList(),
                                    catalog = uiState.catalog,
                                    activeBook = uiState.activeBook,
                                    activeBookId = uiState.activeBookId,
                                    corpusWords = uiState.activeCorpusWords,
                                    loadingBook = uiState.loadingBook,
                                    selectedWordId = uiState.selectedWord?.id,
                                    mode = uiState.interlinearMode,
                                    activeChapterKey = uiState.activeChapterKey,
                                    activeVerseKey = uiState.activeVerseKey,
                                    ntTextFilterMode = uiState.ntTextFilterMode,
                                    translatedGlossMap = uiState.translatedGlossMap,
                                    autoTranslateStepBible = uiState.autoTranslateStepBible,
                                    verseSyntaxReport = uiState.activeVerseSyntaxReport,
                                    onSelectBook = { viewModel.selectBook(it) },
                                    onSelectWord = { word, ref ->
                                        viewModel.selectWord(word, ref, openSheet = !isExpanded)
                                    },
                                    onModeChange = { viewModel.setInterlinearMode(it) },
                                    onNtFilterModeChange = { viewModel.setNtFilterMode(it) },
                                    onNavigate = { ch, vs -> viewModel.navigateInBook(ch, vs) },
                                    onOpenGrammarLibrary = { viewModel.openGrammarLibrary(0) },
                                    onOpenGrammarRule = { viewModel.openGrammarRule(it) },
                                    onOpenCourseModule = { viewModel.openGrammarCourseModule(it) },
                                    onCreateNoteForVerse = { bId, ref -> viewModel.openNewNoteForVerse(bId, ref) },
                                    onJumpToPassage = { b, c, v -> viewModel.jumpToBookVerse(b, c, v) }
                                )

                                AppTab.MANUSCRIPT -> ManuscriptScreen(
                                    verses = uiState.batch1?.verses ?: emptyList(),
                                    selectedWordId = uiState.selectedWord?.id,
                                    uploadedImageUri = uiState.manuscriptImageUri,
                                    hotspots = uiState.manuscriptHotspots,
                                    onPickImage = { viewModel.setManuscriptImage(it) },
                                    onAddHotspot = { w, ref, x, y -> viewModel.addOrMoveHotspot(w, ref, x, y) },
                                    onSelectWord = { word, ref ->
                                        viewModel.selectWord(word, ref, openSheet = !isExpanded)
                                    }
                                )

                                AppTab.SEARCH -> SearchScreen(
                                    catalog = uiState.catalog,
                                    activeBook = uiState.activeBook,
                                    activeBookId = uiState.activeBookId,
                                    tbesgAll = uiState.tbesgAll,
                                    ntGlossMap = uiState.ntGlossMap,
                                    lemmaIndex = uiState.lemmaIndex,
                                    openStrongsStatus = uiState.openStrongsStatus,
                                    translatedStrongSearchMap = uiState.translatedStrongSearchMap,
                                    onSearchOpenStrongs = { viewModel.searchOpenStrongs(it) },
                                    onTranslateOpenStrongsResults = { viewModel.translateOpenStrongsSearchResults(it) },
                                    onRetryOpenStrongs = { viewModel.syncOpenStrongsInBackground() },
                                    translatedGlossMap = uiState.translatedGlossMap,
                                    autoTranslateStepBible = uiState.autoTranslateStepBible,
                                    onToggleAutoTranslate = { viewModel.toggleAutoTranslateStepBible() },
                                    onTranslateGlosses = { viewModel.translateSearchGlosses(it) },
                                    onSelectBook = { viewModel.selectBook(it) },
                                    onJumpToBookVerse = { b, c, v -> viewModel.jumpToBookVerse(b, c, v) },
                                    pendingBookSearchQuery = uiState.pendingBookSearchQuery,
                                    onConsumePendingBookSearchQuery = { viewModel.consumePendingBookSearchQuery() }
                                )

                                AppTab.VERIFICATION -> VerificationScreen(
                                    batch = uiState.batch1,
                                    samples = uiState.samples,
                                    sampleSourceName = uiState.sampleSourceName,
                                    activeBook = uiState.activeBook,
                                    uploadedMlxxName = uiState.uploadedMlxxName,
                                    uploadedMlxxPreview = uiState.uploadedMlxxPreview,
                                    openStrongsStatus = uiState.openStrongsStatus,
                                    onRetryOpenStrongs = { viewModel.syncOpenStrongsInBackground() },
                                    onLoadBatch1Json = { viewModel.loadBatch1JsonText() },
                                    onResample20 = { viewModel.resample20() },
                                    onJumpToBookVerse = { b, c, v -> viewModel.jumpToBookVerse(b, c, v) },
                                    onLoadMlxx = { name, content -> viewModel.loadUploadedMlxx(name, content) },
                                    onOpenTranslationQa = { viewModel.openGrammarLibrary(2) }
                                )

                                AppTab.NOTES -> StudyNotesScreen(
                                    notesFlow = viewModel.observeNotes(),
                                    repository = viewModel.studyNotesRepository,
                                    currentUserId = uiState.currentUserId,
                                    onAuthSuccess = {},
                                    onJumpToVerse = { b, c, v -> viewModel.jumpToBookVerse(b, c, v) },
                                    draftBookId = uiState.draftNoteBookId,
                                    draftVerseRef = uiState.draftNoteVerseRef,
                                    onConsumeDraft = { viewModel.consumeDraftNote() }
                                )
                            }
                        }
                    }

                    if (isExpanded && showInspector) {
                        WordDetailSidebar(
                            word = uiState.selectedWord,
                            verseRefDisplay = uiState.selectedVerseRef,
                            activeBookName = activeBookName,
                            catalogMap = catalogMap,
                            wordMorphDetail = uiState.activeWordMorphDetail,
                            wordSyntaxDetail = uiState.activeWordSyntaxDetail,
                            recommendedRules = uiState.activeWordRecommendedRules,
                            lemmaConcordance = uiState.activeWordLemmaConcordance,
                            resolvedTflsjKey = uiState.resolvedTflsjKey,
                            resolvedTflsjText = uiState.resolvedTflsjText,
                            autoTranslateStepBible = uiState.autoTranslateStepBible,
                            translatedTbesgKey = uiState.translatedTbesgKey,
                            translatedTbesgGloss = uiState.translatedTbesgGloss,
                            translatedTbesgEntry = uiState.translatedTbesgEntry,
                            translatedTbesgProvenance = uiState.translatedTbesgProvenance,
                            translatedTbesgFailed = uiState.translatedTbesgFailed,
                            translatedTflsjKey = uiState.translatedTflsjKey,
                            translatedTflsjText = uiState.translatedTflsjText,
                            translatedTflsjProvenance = uiState.translatedTflsjProvenance,
                            translatedTflsjFailed = uiState.translatedTflsjFailed,
                            onToggleAutoTranslate = { viewModel.toggleAutoTranslateStepBible() },
                            openStrongsStatus = uiState.openStrongsStatus,
                            resolvedOpenStrongsKey = uiState.resolvedOpenStrongsKey,
                            resolvedOpenStrongsEntry = uiState.resolvedOpenStrongsEntry,
                            translatedOpenStrongsText = uiState.translatedOpenStrongsText,
                            translatedOpenStrongsProvenance = uiState.translatedOpenStrongsProvenance,
                            translatedOpenStrongsDoneKey = uiState.translatedOpenStrongsDoneKey,
                            onRetryOpenStrongs = { viewModel.syncOpenStrongsInBackground() },
                            onClose = { viewModel.clearSelectedWord() },
                            onJumpToRef = { viewModel.jumpFromRefString(it) },
                            onOpenGrammarRule = { viewModel.openGrammarRule(it) },
                            onOpenCourseModule = { viewModel.openGrammarCourseModule(it) },
                            onOpenLemmaInBook = { bId, lemma -> viewModel.openLemmaInBookSearch(bId, lemma) },
                            onSaveManualTranslation = { src, eId, ver, orig, corr ->
                                viewModel.saveManualTranslationCorrection(src, eId, ver, orig, corr)
                            },
                            modifier = Modifier
                                .width(400.dp)
                                .fillMaxHeight()
                                .padding(top = 10.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }

        if (!isExpanded && showInspector && uiState.showInspectorSheet && uiState.selectedWord != null) {
            WordDetailBottomSheet(
                word = uiState.selectedWord,
                verseRefDisplay = uiState.selectedVerseRef,
                activeBookName = activeBookName,
                catalogMap = catalogMap,
                wordMorphDetail = uiState.activeWordMorphDetail,
                wordSyntaxDetail = uiState.activeWordSyntaxDetail,
                recommendedRules = uiState.activeWordRecommendedRules,
                lemmaConcordance = uiState.activeWordLemmaConcordance,
                resolvedTflsjKey = uiState.resolvedTflsjKey,
                resolvedTflsjText = uiState.resolvedTflsjText,
                autoTranslateStepBible = uiState.autoTranslateStepBible,
                translatedTbesgKey = uiState.translatedTbesgKey,
                translatedTbesgGloss = uiState.translatedTbesgGloss,
                translatedTbesgEntry = uiState.translatedTbesgEntry,
                translatedTbesgProvenance = uiState.translatedTbesgProvenance,
                translatedTbesgFailed = uiState.translatedTbesgFailed,
                translatedTflsjKey = uiState.translatedTflsjKey,
                translatedTflsjText = uiState.translatedTflsjText,
                translatedTflsjProvenance = uiState.translatedTflsjProvenance,
                translatedTflsjFailed = uiState.translatedTflsjFailed,
                onToggleAutoTranslate = { viewModel.toggleAutoTranslateStepBible() },
                openStrongsStatus = uiState.openStrongsStatus,
                resolvedOpenStrongsKey = uiState.resolvedOpenStrongsKey,
                resolvedOpenStrongsEntry = uiState.resolvedOpenStrongsEntry,
                translatedOpenStrongsText = uiState.translatedOpenStrongsText,
                translatedOpenStrongsProvenance = uiState.translatedOpenStrongsProvenance,
                translatedOpenStrongsDoneKey = uiState.translatedOpenStrongsDoneKey,
                onRetryOpenStrongs = { viewModel.syncOpenStrongsInBackground() },
                onClose = { viewModel.dismissInspectorSheet() },
                onJumpToRef = { viewModel.jumpFromRefString(it) },
                onOpenGrammarRule = { viewModel.openGrammarRule(it) },
                onOpenCourseModule = { viewModel.openGrammarCourseModule(it) },
                onOpenLemmaInBook = { bId, lemma -> viewModel.openLemmaInBookSearch(bId, lemma) },
                onSaveManualTranslation = { src, eId, ver, orig, corr ->
                    viewModel.saveManualTranslationCorrection(src, eId, ver, orig, corr)
                }
            )
        }

        if (uiState.showGrammarSheet) {
            GrammarLibrarySheet(
                rules = uiState.grammarRules,
                courseModules = uiState.courseModules,
                initialTab = uiState.grammarSheetTab,
                initialRuleId = uiState.selectedGrammarRuleId,
                initialModuleNumber = uiState.selectedCourseModule,
                qaReport = uiState.translationQaReport,
                translationRecords = uiState.translationRecords,
                onGetRevisions = { src, eId -> viewModel.getTranslationRevisions(src, eId) },
                onSaveManualCorrection = { src, eId, ver, orig, corr ->
                    viewModel.saveManualTranslationCorrection(src, eId, ver, orig, corr)
                },
                onRestoreRevision = { viewModel.restoreTranslationRevision(it) },
                onRefreshQa = { viewModel.refreshTranslationQa() },
                onJumpToPassage = { b, c, v -> viewModel.jumpToBookVerse(b, c, v) },
                onDismiss = { viewModel.dismissGrammarLibrary() }
            )
        }
    }
}

@Composable
private fun CompactTopBar(
    title: String,
    darkMode: Boolean,
    onBrandClick: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = GentiumPlusFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onBrandClick)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("brand_wordmark")
            )

            Row(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, ThemeButtonShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, ThemeButtonShape)
                    .clickable(onClick = onToggleDarkMode)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("theme_toggle_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    painter = painterResource(if (darkMode) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
                    contentDescription = if (darkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(if (darkMode) R.string.theme_light else R.string.theme_dark),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun LightweightBottomTabBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.surface
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(54.dp)
        ) {
            NAV_ITEMS.forEach { item ->
                val selected = activeTab == item.tab
                val tint = if (selected) activeColor else inactiveColor
                val label = stringResource(item.labelRes)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectTab(item.tab) }
                        .testTag("nav_${item.tab.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(2.5.dp)
                            .background(if (selected) activeColor else Color.Transparent)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (item.drawableRes != null) {
                            Icon(
                                painter = painterResource(item.drawableRes),
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = (if (selected) item.selectedVector else item.unselectedVector)!!,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
