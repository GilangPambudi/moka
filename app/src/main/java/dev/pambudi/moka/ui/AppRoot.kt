package dev.pambudi.moka.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.MainTab
import dev.pambudi.moka.data.NavStyle
import dev.pambudi.moka.player.PreviewPlayer
import dev.pambudi.moka.ui.screens.ClipActions
import dev.pambudi.moka.ui.screens.ClipScreen
import dev.pambudi.moka.ui.screens.ClipSession
import dev.pambudi.moka.ui.screens.ClipDetailsScreen
import dev.pambudi.moka.ui.screens.EngineScreen
import dev.pambudi.moka.ui.screens.HistoryActions
import dev.pambudi.moka.ui.screens.HistoryScreen
import dev.pambudi.moka.ui.screens.InstagramScreen
import dev.pambudi.moka.ui.screens.LicensesScreen
import dev.pambudi.moka.ui.screens.OnboardingScreen
import dev.pambudi.moka.ui.screens.SettingsScreen
import dev.pambudi.moka.util.readClipboard
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun AppRoot() {
    val settings by AppStore.settings.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val snack = remember(host, scope) { Snack(host, scope) }
    CompositionLocalProvider(LocalSnack provides snack) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            AnimatedContent(
                targetState = settings.onboarded,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "root",
            ) { onboarded ->
                if (onboarded) MainScreen(host) else OnboardingScreen()
            }
            if (!settings.onboarded) {
                SnackbarHost(host, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp))
            }
        }
    }
}

private const val HIDE_SCROLL_THRESHOLD = 6f

@Composable
private fun MainScreen(host: SnackbarHostState) {
    val context = LocalContext.current
    val snack = LocalSnack.current
    val settings by AppStore.settings.collectAsStateWithLifecycle()
    val tabs = settings.tabOrder.ifEmpty { MainTab.entries.toList() }
    val pager = rememberPagerState(initialPage = 0) { tabs.size }
    val scope = rememberCoroutineScope()

    var engineOpen by rememberSaveable { mutableStateOf(false) }
    val fullscreen by PreviewPlayer.fullscreen.collectAsStateWithLifecycle()
    val clipEditor by ClipSession.editor.collectAsStateWithLifecycle()
    var detailsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var instagramOpen by rememberSaveable { mutableStateOf(false) }
    var licensesOpen by rememberSaveable { mutableStateOf(false) }
    var navHidden by remember { mutableStateOf(false) }
    val autoHide by rememberUpdatedState(settings.autoHide)
    val hideOnScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (autoHide) {
                    if (available.y < -HIDE_SCROLL_THRESHOLD) navHidden = true
                    if (available.y > HIDE_SCROLL_THRESHOLD) navHidden = false
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { navHidden = false } }
    val hide by animateFloatAsState(if (settings.autoHide && navHidden) 1f else 0f, label = "nav_hide")
    var barHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val classic = settings.navStyle == NavStyle.CLASSIC

    val goTo: (MainTab) -> Unit = { tab ->
        val i = tabs.indexOf(tab)
        if (i >= 0) scope.launch { pager.animateScrollToPage(i) }
    }
    val paste: () -> Unit = {
        val text = readClipboard(context)
        if (text.isNullOrBlank()) {
            snack?.show(context.getString(dev.pambudi.moka.R.string.clipboard_empty))
        } else {
            AppStore.share(text)
        }
        goTo(MainTab.CLIP)
    }
    val clipActions = ClipActions(
        openEngine = { engineOpen = true },
        openInstagram = { instagramOpen = true },
        openHistory = { goTo(MainTab.HISTORY) },
        openClip = { detailsId = it },
    )
    val cutAgain: (dev.pambudi.moka.data.ClipRecord) -> Unit = { clip ->
        detailsId = null
        ClipSession.openWithRange(context, clip.sourceUrl, (clip.startMs / 1000).toInt(), (clip.endMs / 1000).toInt())
        goTo(MainTab.CLIP)
    }
    val historyActions = HistoryActions(open = { detailsId = it }, cutAgain = cutAgain, start = { goTo(MainTab.CLIP) })
    val tabRequest by AppStore.tabRequest.collectAsStateWithLifecycle()
    LaunchedEffect(tabRequest) {
        tabRequest?.let { goTo(it); AppStore.requestTab(null) }
    }
    // A shared link always lands on the Clip tab.
    val incoming by AppStore.incoming.collectAsStateWithLifecycle()
    LaunchedEffect(incoming) { if (incoming != null) goTo(MainTab.CLIP) }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalNavBarSpace provides with(density) { barHeight.toDp() }) {
            HorizontalPager(
                state = pager,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(hideOnScroll)
                    .padding(bottom = if (classic) with(density) { (barHeight * (1f - hide)).toDp() } else 0.dp),
                key = { tabs[it] },
            ) { page ->
                when (tabs[page]) {
                    MainTab.CLIP -> ClipScreen(clipActions)
                    MainTab.HISTORY -> HistoryScreen(historyActions)
                    MainTab.SETTINGS -> SettingsScreen(onOpenEngine = { engineOpen = true }, onOpenInstagram = { instagramOpen = true }, onOpenLicenses = { licensesOpen = true })
                }
            }
        }
        SnackbarHost(
            host,
            Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(0, -(barHeight * (1f - hide)).roundToInt()) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
        MainNavBar(
            style = settings.navStyle,
            tabs = tabs,
            position = pager.currentPage + pager.currentPageOffsetFraction,
            onSelect = { i -> scope.launch { pager.animateScrollToPage(i) } },
            onPaste = paste,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { barHeight = it.height }
                .offset { IntOffset(0, (barHeight * hide).roundToInt()) },
        )
        AnimatedVisibility(
            visible = engineOpen,
            enter = slideInHorizontally { it / 3 } + fadeIn(),
            exit = slideOutHorizontally { it / 3 } + fadeOut(),
        ) {
            EngineScreen(onBack = { engineOpen = false })
        }
        AnimatedVisibility(
            visible = detailsId != null,
            enter = slideInHorizontally { it / 3 } + fadeIn(),
            exit = slideOutHorizontally { it / 3 } + fadeOut(),
        ) {
            // Keep the last id while the page slides out.
            val shownId = remember { mutableStateOf(0L) }
            detailsId?.let { shownId.value = it }
            ClipDetailsScreen(shownId.value, onBack = { detailsId = null }, onCutAgain = cutAgain)
        }
        AnimatedVisibility(
            visible = licensesOpen,
            enter = slideInHorizontally { it / 3 } + fadeIn(),
            exit = slideOutHorizontally { it / 3 } + fadeOut(),
        ) {
            LicensesScreen(onBack = { licensesOpen = false })
        }
        val signedInText = stringResource(dev.pambudi.moka.R.string.ig_signed_in_snack)
        AnimatedVisibility(
            visible = instagramOpen,
            enter = slideInHorizontally { it / 3 } + fadeIn(),
            exit = slideOutHorizontally { it / 3 } + fadeOut(),
        ) {
            InstagramScreen(
                onClose = { instagramOpen = false },
                onSignedIn = {
                    instagramOpen = false
                    snack?.show(signedInText)
                    // A link that needed the login loads again by itself.
                    val phase = ClipSession.phase.value
                    if (phase is dev.pambudi.moka.ui.screens.ClipPhase.Failed && phase.code == "E_LOGIN_REQUIRED") ClipSession.retry(context)
                },
            )
        }
        if (fullscreen) {
            FullscreenPlayer(
                PreviewPlayer,
                rangeStartMs = clipEditor.start * 1000L,
                rangeEndMs = clipEditor.end * 1000L,
                onExit = { PreviewPlayer.setFullscreen(false) },
            )
        }
    }
}
