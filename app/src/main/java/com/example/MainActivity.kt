package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.DevicePerformanceProfile
import com.example.domain.HidayatDeepLinkDestination
import com.example.domain.HidayatDeepLinkParser
import com.example.service.AdhanAudioService
import com.example.service.AdhanPlaybackBus
import com.example.ui.*
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.components.sanctuaryEnterTransition
import com.example.ui.components.sanctuaryExitTransition
import com.example.ui.components.sanctuaryMotionMillis
import com.example.ui.theme.HidayatTheme
import com.example.viewmodel.CompanionViewModel
import com.example.viewmodel.RadioViewModel

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
    ADHAN("adhan", "الأذان", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive),
    QURAN("quran", "القرآن", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    LIBRARY("library", "المكتبة", Icons.Filled.LocalLibrary, Icons.Outlined.LocalLibrary),
    AZKAR("azkar", "الأذكار", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement)
}

class MainActivity : ComponentActivity() {
    private var openAdhanSignal by mutableIntStateOf(0)
    private var openTabExtra by mutableStateOf<String?>(null)
    private var openTabCounter by mutableIntStateOf(0)
    private var deepLinkPage by mutableStateOf<Int?>(null)
    private var deepLinkBookId by mutableStateOf<String?>(null)
    private var openSearchSignal by mutableIntStateOf(0)
    private var openKhatmaSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleNavigationIntent(intent)
        }
        val prefs = (application as HidayatApplication).preferences

        setContent {
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = 0)
            HidayatTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HidayatAppShell(
                        openAdhanSignal = openAdhanSignal,
                        openTabTarget = openTabExtra,
                        openTabSignal = openTabCounter,
                        deepLinkPage = deepLinkPage,
                        deepLinkBookId = deepLinkBookId,
                        openSearchSignal = openSearchSignal,
                        openKhatmaSignal = openKhatmaSignal
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: android.content.Intent?) {
        val parsedDeepLink = HidayatDeepLinkParser.parse(intent?.data?.toString())
        if (parsedDeepLink != null) {
            when (parsedDeepLink) {
                HidayatDeepLinkDestination.Home -> {
                    openTabExtra = "home"; openTabCounter++
                }
                HidayatDeepLinkDestination.Adhan -> openAdhanSignal++
                HidayatDeepLinkDestination.Azkar -> {
                    openTabExtra = "azkar"; openTabCounter++
                }
                HidayatDeepLinkDestination.Qibla -> {
                    openTabExtra = "qibla"; openTabCounter++
                }
                HidayatDeepLinkDestination.Radio -> {
                    openTabExtra = "radio"; openTabCounter++
                }
                HidayatDeepLinkDestination.Search -> {
                    openTabExtra = "home"; openTabCounter++; openSearchSignal++
                }
                HidayatDeepLinkDestination.Khatma -> {
                    openTabExtra = "home"; openTabCounter++; openKhatmaSignal++
                }
                is HidayatDeepLinkDestination.Quran -> {
                    deepLinkPage = parsedDeepLink.page
                    openTabExtra = if (parsedDeepLink.muallim) "muallim" else "mushaf"
                    openTabCounter++
                }
                is HidayatDeepLinkDestination.Library -> {
                    deepLinkBookId = parsedDeepLink.bookId
                    openTabExtra = "library"
                    openTabCounter++
                }
                is HidayatDeepLinkDestination.KidsStorybooks -> {
                    deepLinkBookId = parsedDeepLink.bookId
                    openTabExtra = "kids"
                    openTabCounter++
                }
                HidayatDeepLinkDestination.CompanionCenter -> {
                    openTabExtra = "companion_center"
                    openTabCounter++
                }
            }
            return
        }

        val tab = intent?.getStringExtra("open_tab")
        if (!tab.isNullOrBlank()) {
            openTabExtra = tab
            openTabCounter++
        } else if (intent?.getBooleanExtra("open_adhan", false) == true) {
            openAdhanSignal++
        }
    }
}

private val AppTabSaver = Saver<AppTab, String>(
    save = { it.name },
    restore = { name -> AppTab.entries.firstOrNull { it.name == name } ?: AppTab.HOME }
)

private val NullableToolsSectionSaver = Saver<ToolsSection?, String>(
    save = { it?.name ?: "" },
    restore = { name ->
        if (name.isBlank()) null else ToolsSection.entries.firstOrNull { it.name == name }
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HidayatAppShell(
    openAdhanSignal: Int = 0,
    openTabTarget: String? = null,
    openTabSignal: Int = 0,
    deepLinkPage: Int? = null,
    deepLinkBookId: String? = null,
    openSearchSignal: Int = 0,
    openKhatmaSignal: Int = 0,
    radioViewModel: RadioViewModel = viewModel(),
    companionViewModel: CompanionViewModel = viewModel()
) {
    var currentTab by rememberSaveable(stateSaver = AppTabSaver) {
        mutableStateOf(if (openAdhanSignal > 0) AppTab.ADHAN else AppTab.HOME)
    }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showReminderCenter by rememberSaveable { mutableStateOf(false) }
    var returnToSettingsFromReminderCenter by rememberSaveable { mutableStateOf(false) }
    var showQiblaScreen by rememberSaveable { mutableStateOf(false) }
    var showRadioScreen by rememberSaveable { mutableStateOf(false) }
    var activeToolsSection by rememberSaveable(stateSaver = NullableToolsSectionSaver) {
        mutableStateOf<ToolsSection?>(null)
    }
    var pendingSurahId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingMushafPage by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingAzkarCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingOpenMushafDirectly by rememberSaveable { mutableStateOf(false) }
    var pendingOpenMuallimDirectly by rememberSaveable { mutableStateOf(false) }
    var pendingBookId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingOpenKidsSection by rememberSaveable { mutableStateOf(false) }
    var pendingKidsBookId by rememberSaveable { mutableStateOf<String?>(null) }

    var isMushafReaderOpen by rememberSaveable { mutableStateOf(false) }
    var isLibraryReaderOpen by rememberSaveable { mutableStateOf(false) }
    var lastHandledAdhanSignal by rememberSaveable { mutableIntStateOf(0) }
    var lastHandledTabSignal by rememberSaveable { mutableIntStateOf(0) }
    val saveableStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(openAdhanSignal) {
        if (openAdhanSignal > 0 && openAdhanSignal != lastHandledAdhanSignal) {
            lastHandledAdhanSignal = openAdhanSignal
            showSettings = false
            showReminderCenter = false
            returnToSettingsFromReminderCenter = false
            showQiblaScreen = false
            showRadioScreen = false
            activeToolsSection = null
            currentTab = AppTab.ADHAN
        }
    }

    LaunchedEffect(openTabSignal, openTabTarget) {
        if (openTabSignal > 0 && openTabSignal != lastHandledTabSignal && !openTabTarget.isNullOrBlank()) {
            lastHandledTabSignal = openTabSignal
            showSettings = false
            showReminderCenter = false
            returnToSettingsFromReminderCenter = false
            showRadioScreen = false
            activeToolsSection = null
            when (openTabTarget) {
                "home" -> {
                    showQiblaScreen = false
                    currentTab = AppTab.HOME
                }
                "adhan" -> {
                    showQiblaScreen = false
                    currentTab = AppTab.ADHAN
                }
                "mushaf" -> {
                    showQiblaScreen = false
                    pendingSurahId = null
                    pendingMushafPage = deepLinkPage
                    pendingOpenMushafDirectly = true
                    pendingOpenMuallimDirectly = false
                    currentTab = AppTab.QURAN
                }
                "muallim" -> {
                    showQiblaScreen = false
                    pendingSurahId = null
                    pendingMushafPage = deepLinkPage
                    pendingOpenMushafDirectly = true
                    pendingOpenMuallimDirectly = true
                    currentTab = AppTab.QURAN
                }
                "azkar" -> {
                    showQiblaScreen = false
                    currentTab = AppTab.AZKAR
                }
                "library" -> {
                    showQiblaScreen = false
                    pendingOpenKidsSection = false
                    pendingKidsBookId = null
                    pendingBookId = deepLinkBookId
                    currentTab = AppTab.LIBRARY
                }
                "kids" -> {
                    showQiblaScreen = false
                    pendingBookId = null
                    pendingOpenKidsSection = true
                    pendingKidsBookId = deepLinkBookId
                    currentTab = AppTab.LIBRARY
                }
                "radio" -> {
                    showQiblaScreen = false
                    showRadioScreen = true
                }
                "qibla" -> {
                    showQiblaScreen = true
                }
                "companion_center" -> {
                    showQiblaScreen = false
                    showReminderCenter = true
                }
            }
        }
    }

    // Playback state is isolated in SanctuaryAudioOverlayHost inside bottomBar
    // so live audio ticks never recompose HidayatAppShell or TabContent.

    if (showReminderCenter) {
        AudioReminderCenterScreen(
            onNavigateBack = {
                showReminderCenter = false
                if (returnToSettingsFromReminderCenter) {
                    returnToSettingsFromReminderCenter = false
                    showSettings = true
                }
            },
            companionViewModel = companionViewModel
        )
        return
    }

    if (showSettings) {
        SettingsScreen(
            onNavigateBack = { showSettings = false },
            onOpenAdhanStudio = {
                showSettings = false
                currentTab = AppTab.ADHAN
            },
            onOpenReminderCenter = {
                showSettings = false
                returnToSettingsFromReminderCenter = true
                showReminderCenter = true
            }
        )
        return
    }

    if (showQiblaScreen) {
        QiblaScreen(onNavigateBack = { showQiblaScreen = false })
        return
    }

    if (showRadioScreen) {
        RadioScreen(
            onNavigateBack = { showRadioScreen = false },
            radioViewModel = radioViewModel
        )
        return
    }

    if (activeToolsSection != null) {
        IslamicToolsScreen(
            initialSection = activeToolsSection!!,
            onNavigateBack = { activeToolsSection = null }
        )
        return
    }

    val hideChromeForImmersiveReader =
        (currentTab == AppTab.QURAN && isMushafReaderOpen) ||
            (currentTab == AppTab.LIBRARY && isLibraryReaderOpen)

    if (currentTab != AppTab.HOME && !hideChromeForImmersiveReader) {
        BackHandler {
            currentTab = AppTab.HOME
        }
    }

    saveableStateHolder.SaveableStateProvider(key = "main_shell_root") {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp
            val isCompactRailHeight = maxHeight < 460.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen && !hideChromeForImmersiveReader) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                            )
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.height(if (isCompactRailHeight) 6.dp else 14.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    pendingSurahId = null
                                    pendingOpenMushafDirectly = false
                                    pendingOpenMuallimDirectly = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                        Spacer(modifier = Modifier.height(if (isCompactRailHeight) 6.dp else 12.dp))
                    }
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                    )
                }

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentWindowInsets = when {
                        isWideScreen -> WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                        hideChromeForImmersiveReader -> WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal)
                        else -> WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    },
                    bottomBar = {
                        if (!hideChromeForImmersiveReader) {
                            if (isWideScreen) {
                                SanctuaryAudioOverlayHost(
                                    currentTab = currentTab,
                                    radioViewModel = radioViewModel,
                                    onOpenAdhan = { currentTab = AppTab.ADHAN },
                                    onOpenRadio = { showRadioScreen = true }
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.background.copy(alpha = 0.0f),
                                                    MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
                                                    MaterialTheme.colorScheme.background
                                                )
                                            )
                                        )
                                ) {
                                    SanctuaryAudioOverlayHost(
                                        currentTab = currentTab,
                                        radioViewModel = radioViewModel,
                                        onOpenAdhan = { currentTab = AppTab.ADHAN },
                                        onOpenRadio = { showRadioScreen = true }
                                    )

                                    FloatingSanctuaryDock(
                                        currentTab = currentTab,
                                        onSelectTab = { tab ->
                                            pendingSurahId = null
                                            pendingOpenMushafDirectly = false
                                            pendingOpenMuallimDirectly = false
                                            currentTab = tab
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { paddingValues ->
                    Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                        TabContent(
                            tabStateHolder = saveableStateHolder,
                            currentTab = currentTab,
                            pendingSurahId = pendingSurahId,
                            pendingMushafPage = pendingMushafPage,
                            pendingAzkarCategoryId = pendingAzkarCategoryId,
                            pendingOpenMushafDirectly = pendingOpenMushafDirectly,
                            pendingOpenMuallimDirectly = pendingOpenMuallimDirectly,
                            pendingBookId = pendingBookId,
                            pendingOpenKidsSection = pendingOpenKidsSection,
                            pendingKidsBookId = pendingKidsBookId,
                            openSearchSignal = openSearchSignal,
                            openKhatmaSignal = openKhatmaSignal,
                            onConsumedInitialSurah = {
                                pendingSurahId = null
                                pendingMushafPage = null
                                pendingOpenMushafDirectly = false
                                pendingOpenMuallimDirectly = false
                            },
                            onConsumedInitialAzkarCategory = { pendingAzkarCategoryId = null },
                            onConsumedInitialLibraryTarget = {
                                pendingBookId = null
                                pendingOpenKidsSection = false
                                pendingKidsBookId = null
                            },
                            onMushafOpenStateChanged = { isMushafReaderOpen = it },
                            onLibraryReaderOpenChanged = { isLibraryReaderOpen = it },
                            radioViewModel = radioViewModel,
                            companionViewModel = companionViewModel,
                            onNavigateToTab = { tab, surahId ->
                                pendingSurahId = surahId
                                pendingMushafPage = null
                                pendingOpenMushafDirectly = false
                                pendingOpenMuallimDirectly = false
                                currentTab = tab
                            },
                            onNavigateToAzkarCategory = { catId ->
                                pendingAzkarCategoryId = catId
                                currentTab = AppTab.AZKAR
                            },
                            onOpenLastMushaf = {
                                pendingSurahId = null
                                pendingMushafPage = null
                                pendingOpenMushafDirectly = true
                                pendingOpenMuallimDirectly = false
                                currentTab = AppTab.QURAN
                            },
                            onOpenMushafPage = { page ->
                                pendingSurahId = null
                                pendingMushafPage = page
                                pendingOpenMushafDirectly = true
                                pendingOpenMuallimDirectly = false
                                currentTab = AppTab.QURAN
                            },
                            onOpenMuallim = {
                                pendingSurahId = null
                                pendingMushafPage = null
                                pendingOpenMushafDirectly = true
                                pendingOpenMuallimDirectly = true
                                currentTab = AppTab.QURAN
                            },
                            onOpenTools = { activeToolsSection = it },
                            onOpenQibla = { showQiblaScreen = true },
                            onOpenAdhan = { currentTab = AppTab.ADHAN },
                            onOpenLibrary = { currentTab = AppTab.LIBRARY },
                            onOpenBookById = { bookId ->
                                pendingOpenKidsSection = false
                                pendingKidsBookId = null
                                pendingBookId = bookId
                                currentTab = AppTab.LIBRARY
                            },
                            onOpenRadio = { showRadioScreen = true },
                            onOpenSettings = { showSettings = true },
                            onOpenReminderCenter = { showReminderCenter = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingSanctuaryDock(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val context = LocalContext.current
    val isConstrained = remember(context) { DevicePerformanceProfile.current(context).isConstrainedDevice }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
        ),
        tonalElevation = 2.dp,
        shadowElevation = if (isConstrained) 1.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("floating_sanctuary_dock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val pillDurationMs = sanctuaryMotionMillis(if (isConstrained) 70 else 110)
                val pillBg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    animationSpec = tween(pillDurationMs),
                    label = "dockPillBg"
                )
                val contentColor = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val horizontalPad = if (selected) 13.dp else 10.dp

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(horizontal = horizontalPad, vertical = 8.dp)
                        .testTag("nav_${tab.route}")
                ) {
                    Icon(
                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            tab.label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SanctuaryAudioOverlayHost(
    currentTab: AppTab,
    radioViewModel: RadioViewModel,
    onOpenAdhan: () -> Unit,
    onOpenRadio: () -> Unit
) {
    val isRadioPlaying by radioViewModel.isPlaying.collectAsStateWithLifecycle()
    val currentStation by radioViewModel.currentStation.collectAsStateWithLifecycle()
    val adhanPlayback by AdhanPlaybackBus.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    SanctuaryActiveAudioStack(
        adhanPlayback = adhanPlayback,
        showMiniAdhan = adhanPlayback.isPlaying && currentTab != AppTab.ADHAN,
        isRadioPlaying = isRadioPlaying,
        stationName = currentStation.name,
        onStopAdhan = { AdhanAudioService.stopAdhan(context) },
        onOpenAdhan = onOpenAdhan,
        onToggleRadio = { radioViewModel.togglePlayPause() },
        onOpenRadio = onOpenRadio
    )
}

@Composable
private fun SanctuaryActiveAudioStack(
    adhanPlayback: com.example.service.AdhanPlaybackState,
    showMiniAdhan: Boolean,
    isRadioPlaying: Boolean,
    stationName: String,
    onStopAdhan: () -> Unit,
    onOpenAdhan: () -> Unit,
    onToggleRadio: () -> Unit,
    onOpenRadio: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedVisibility(
            visible = showMiniAdhan,
            enter = sanctuaryEnterTransition(),
            exit = sanctuaryExitTransition()
        ) {
            MiniAdhanBar(
                prayerName = if (adhanPlayback.isPlayingDua) "دعاء ما بعد الأذان" else adhanPlayback.prayerName,
                muezzinName = adhanPlayback.muezzinName,
                isPlayingDua = adhanPlayback.isPlayingDua,
                onStop = onStopAdhan,
                onOpenAdhan = onOpenAdhan
            )
        }
        AnimatedVisibility(
            visible = isRadioPlaying,
            enter = sanctuaryEnterTransition(),
            exit = sanctuaryExitTransition()
        ) {
            MiniRadioBar(
                stationName = stationName,
                isPlaying = isRadioPlaying,
                onTogglePlay = onToggleRadio,
                onOpenRadio = onOpenRadio
            )
        }
    }
}

@Composable
private fun TabContent(
    tabStateHolder: SaveableStateHolder,
    currentTab: AppTab,
    pendingSurahId: Int?,
    pendingMushafPage: Int?,
    pendingAzkarCategoryId: Int?,
    pendingOpenMushafDirectly: Boolean,
    pendingOpenMuallimDirectly: Boolean,
    pendingBookId: String?,
    pendingOpenKidsSection: Boolean,
    pendingKidsBookId: String?,
    openSearchSignal: Int,
    openKhatmaSignal: Int,
    onConsumedInitialSurah: () -> Unit,
    onConsumedInitialAzkarCategory: () -> Unit,
    onConsumedInitialLibraryTarget: () -> Unit,
    onMushafOpenStateChanged: (Boolean) -> Unit,
    onLibraryReaderOpenChanged: (Boolean) -> Unit,
    radioViewModel: RadioViewModel,
    companionViewModel: CompanionViewModel,
    onNavigateToTab: (AppTab, Int?) -> Unit,
    onNavigateToAzkarCategory: (Int) -> Unit,
    onOpenLastMushaf: () -> Unit,
    onOpenMushafPage: (Int) -> Unit,
    onOpenMuallim: () -> Unit,
    onOpenTools: (ToolsSection) -> Unit,
    onOpenQibla: () -> Unit,
    onOpenAdhan: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenBookById: (String) -> Unit,
    onOpenRadio: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReminderCenter: () -> Unit
) {
    tabStateHolder.SaveableStateProvider(key = currentTab.name) {
        when (currentTab) {
            AppTab.HOME -> DashboardScreen(
                onNavigateToQuran = { surahId -> onNavigateToTab(AppTab.QURAN, surahId) },
                onOpenLastMushaf = onOpenLastMushaf,
                onOpenMushafPage = onOpenMushafPage,
                onOpenMuallim = onOpenMuallim,
                onNavigateToAzkar = { onNavigateToTab(AppTab.AZKAR, null) },
                onNavigateToAzkarCategory = onNavigateToAzkarCategory,
                onNavigateToQibla = onOpenQibla,
                onNavigateToRadio = onOpenRadio,
                onOpenTools = onOpenTools,
                onOpenAdhan = onOpenAdhan,
                onOpenLibrary = onOpenLibrary,
                onOpenBookById = onOpenBookById,
                onOpenSettings = onOpenSettings,
                onOpenReminderCenter = onOpenReminderCenter,
                openSearchSignal = openSearchSignal,
                openKhatmaSignal = openKhatmaSignal,
                radioViewModel = radioViewModel,
                companionViewModel = companionViewModel
            )
            AppTab.ADHAN -> AdhanScreen(
                onNavigateBack = null,
                onOpenCityPicker = onOpenSettings,
                onOpenQibla = onOpenQibla
            )
            AppTab.QURAN -> QuranScreen(
                initialSurahId = pendingSurahId,
                initialMushafPage = pendingMushafPage,
                openLastMushafDirectly = pendingOpenMushafDirectly,
                openInMuallimDirectly = pendingOpenMuallimDirectly,
                onConsumedInitialSurah = onConsumedInitialSurah,
                onMushafOpenStateChanged = onMushafOpenStateChanged
            )
            AppTab.LIBRARY -> LibraryScreen(
                onNavigateBack = { onNavigateToTab(AppTab.HOME, null) },
                initialBookId = pendingBookId,
                initialOpenKidsSection = pendingOpenKidsSection,
                initialKidsBookId = pendingKidsBookId,
                onConsumedInitialTarget = onConsumedInitialLibraryTarget,
                onImmersiveReaderChanged = onLibraryReaderOpenChanged
            )
            AppTab.AZKAR -> AzkarScreen(
                initialCategoryId = pendingAzkarCategoryId,
                onConsumedInitialCategory = onConsumedInitialAzkarCategory
            )
        }
    }
}

@Composable
private fun MiniAdhanBar(
    prayerName: String,
    muezzinName: String,
    isPlayingDua: Boolean = false,
    onStop: () -> Unit,
    onOpenAdhan: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .luxurySpecularBorder(cornerRadius = 18.dp)
            .clickable(onClick = onOpenAdhan)
            .testTag("mini_adhan_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        if (isPlayingDua) Icons.Default.AutoAwesome else Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        prayerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        muezzinName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onStop) {
                Text("إيقاف", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MiniRadioBar(
    stationName: String,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onOpenRadio: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .luxurySpecularBorder(cornerRadius = 18.dp)
            .clickable(onClick = onOpenRadio)
            .testTag("mini_radio_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        "بث مباشر الآن",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stationName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "إيقاف البث" else "تشغيل البث",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
