package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.ui.InterlinearMode
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.WordDetailBottomSheet
import com.example.ui.components.WordDetailSidebar
import com.example.ui.screens.HomeBrowseScreen
import com.example.ui.screens.InterlinearScreen
import com.example.ui.screens.LearnGreekScreen
import com.example.ui.screens.ManuscriptScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.VerificationScreen
import com.example.ui.theme.GentiumPlusFamily
import com.example.ui.theme.SeptuagintaTheme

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
    NavTabItem(AppTab.LEARN, R.string.nav_learn, drawableRes = R.drawable.ic_school),
    NavTabItem(AppTab.MANUSCRIPT, R.string.nav_manuscript, drawableRes = R.drawable.ic_image),
    NavTabItem(AppTab.SEARCH, R.string.nav_search, selectedVector = Icons.Filled.Search, unselectedVector = Icons.Outlined.Search),
    NavTabItem(AppTab.VERIFICATION, R.string.nav_verification, drawableRes = R.drawable.ic_data_object)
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

    val activeBookMeta = uiState.catalog.find { it.id == uiState.activeBookId }
    val activeBookName = if (uiState.interlinearMode == InterlinearMode.BATCH1) {
        "Génesis"
    } else {
        uiState.activeBook?.nameEs ?: "Génesis"
    }
    val showInspector = uiState.activeTab == AppTab.INTERLINEAR || uiState.activeTab == AppTab.MANUSCRIPT

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ScholarTopBar(
                    darkMode = uiState.darkMode,
                    onBrandClick = { viewModel.setActiveTab(AppTab.HOME) },
                    onToggleDarkMode = { viewModel.toggleDarkMode() }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.activeTab == item.tab
                            NavigationBarItem(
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${item.tab.route}")
                            )
                        }
                    }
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
                        Spacer(modifier = Modifier.height(12.dp))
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
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .widthIn(max = 880.dp)
                            .padding(top = 14.dp)
                    ) {
                        if (uiState.activeTab != AppTab.HOME) {
                            // Scholarly context header
                            val headerTitle = when (uiState.activeTab) {
                                AppTab.HOME -> ""
                                AppTab.INTERLINEAR ->
                                    if (uiState.interlinearMode == InterlinearMode.BATCH1) {
                                        "Génesis 1:1–5 · Interlineal griego–español"
                                    } else {
                                        "${activeBookMeta?.nameEs ?: "Corpus bíblico"} · Interlineal griego–español"
                                    }
                                AppTab.LEARN -> "Aprender griego bíblico desde cero"
                                AppTab.MANUSCRIPT -> "Vista fotografía y transcripción uncial"
                                AppTab.SEARCH -> "Concordancia y búsqueda bíblica (86 libros)"
                                AppTab.VERIFICATION -> "JSON estructurado, discrepancias y muestra"
                            }

                            Text(
                                text = headerTitle,
                                fontFamily = GentiumPlusFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            uiState.corpusError?.let { err ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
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
                                    onSelectBook = { viewModel.selectBook(it) },
                                    onSelectWord = { word, ref ->
                                        viewModel.selectWord(word, ref, openSheet = !isExpanded)
                                    },
                                    onModeChange = { viewModel.setInterlinearMode(it) },
                                    onNtFilterModeChange = { viewModel.setNtFilterMode(it) },
                                    onNavigate = { ch, vs -> viewModel.navigateInBook(ch, vs) },
                                    onOpenLearnModule = { viewModel.openLearnModule(it) }
                                )

                                AppTab.LEARN -> LearnGreekScreen(
                                    activeModule = uiState.learnModule,
                                    onSelectModule = { viewModel.setLearnModule(it) },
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
                                    onJumpToBookVerse = { b, c, v -> viewModel.jumpToBookVerse(b, c, v) }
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
                                    onLoadMlxx = { name, content -> viewModel.loadUploadedMlxx(name, content) }
                                )
                            }
                        }
                    }

                    if (isExpanded && showInspector) {
                        WordDetailSidebar(
                            word = uiState.selectedWord,
                            verseRefDisplay = uiState.selectedVerseRef,
                            activeBookName = activeBookName,
                            resolvedTflsjKey = uiState.resolvedTflsjKey,
                            resolvedTflsjText = uiState.resolvedTflsjText,
                            autoTranslateStepBible = uiState.autoTranslateStepBible,
                            translatedTbesgKey = uiState.translatedTbesgKey,
                            translatedTbesgGloss = uiState.translatedTbesgGloss,
                            translatedTbesgEntry = uiState.translatedTbesgEntry,
                            translatedTbesgFailed = uiState.translatedTbesgFailed,
                            translatedTflsjKey = uiState.translatedTflsjKey,
                            translatedTflsjText = uiState.translatedTflsjText,
                            translatedTflsjFailed = uiState.translatedTflsjFailed,
                            onToggleAutoTranslate = { viewModel.toggleAutoTranslateStepBible() },
                            openStrongsStatus = uiState.openStrongsStatus,
                            resolvedOpenStrongsKey = uiState.resolvedOpenStrongsKey,
                            resolvedOpenStrongsEntry = uiState.resolvedOpenStrongsEntry,
                            translatedOpenStrongsText = uiState.translatedOpenStrongsText,
                            translatedOpenStrongsDoneKey = uiState.translatedOpenStrongsDoneKey,
                            onRetryOpenStrongs = { viewModel.syncOpenStrongsInBackground() },
                            onClose = { viewModel.clearSelectedWord() },
                            onJumpToRef = { viewModel.jumpFromRefString(it) },
                            onOpenLearnModule = { viewModel.openLearnModule(it) },
                            modifier = Modifier
                                .width(400.dp)
                                .fillMaxHeight()
                                .padding(top = 14.dp, bottom = 16.dp)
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
                resolvedTflsjKey = uiState.resolvedTflsjKey,
                resolvedTflsjText = uiState.resolvedTflsjText,
                autoTranslateStepBible = uiState.autoTranslateStepBible,
                translatedTbesgKey = uiState.translatedTbesgKey,
                translatedTbesgGloss = uiState.translatedTbesgGloss,
                translatedTbesgEntry = uiState.translatedTbesgEntry,
                translatedTbesgFailed = uiState.translatedTbesgFailed,
                translatedTflsjKey = uiState.translatedTflsjKey,
                translatedTflsjText = uiState.translatedTflsjText,
                translatedTflsjFailed = uiState.translatedTflsjFailed,
                onToggleAutoTranslate = { viewModel.toggleAutoTranslateStepBible() },
                openStrongsStatus = uiState.openStrongsStatus,
                resolvedOpenStrongsKey = uiState.resolvedOpenStrongsKey,
                resolvedOpenStrongsEntry = uiState.resolvedOpenStrongsEntry,
                translatedOpenStrongsText = uiState.translatedOpenStrongsText,
                translatedOpenStrongsDoneKey = uiState.translatedOpenStrongsDoneKey,
                onRetryOpenStrongs = { viewModel.syncOpenStrongsInBackground() },
                onClose = { viewModel.dismissInspectorSheet() },
                onJumpToRef = { viewModel.jumpFromRefString(it) },
                onOpenLearnModule = { viewModel.openLearnModule(it) }
            )
        }
    }
}

@Composable
private fun ScholarTopBar(
    darkMode: Boolean,
    onBrandClick: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = GentiumPlusFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBrandClick)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("brand_wordmark")
                )

                Surface(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleDarkMode)
                        .testTag("theme_toggle_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(if (darkMode) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
                            contentDescription = if (darkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(if (darkMode) R.string.theme_light else R.string.theme_dark),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}
