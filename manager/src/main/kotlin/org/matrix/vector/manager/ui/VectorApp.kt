package org.matrix.vector.manager.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.theme.CouiTheme
import org.matrix.vector.manager.data.repository.VectorLogSource
import org.matrix.vector.manager.data.repository.VectorStoreInstallHost
import org.matrix.vector.manager.di.ServiceLocator
import org.matrix.vector.manager.ui.navigation.About
import org.matrix.vector.manager.ui.navigation.Canary
import org.matrix.vector.manager.ui.navigation.CrashTrace
import org.matrix.vector.manager.ui.navigation.DeepLink
import org.matrix.vector.manager.ui.navigation.DetailRootContentKey
import org.matrix.vector.manager.ui.navigation.FrameworkUpdate
import org.matrix.vector.manager.ui.navigation.Logs
import org.matrix.vector.manager.ui.navigation.LogTrace
import org.matrix.vector.manager.ui.navigation.Scope
import org.matrix.vector.manager.ui.navigation.Settings
import org.matrix.vector.manager.ui.navigation.StoreDetail
import org.matrix.vector.manager.ui.navigation.SystemStatus
import org.matrix.vector.manager.ui.navigation.TOP_LEVEL_DESTINATIONS
import org.matrix.vector.manager.ui.navigation.TopLevelRoute
import org.matrix.vector.manager.ui.navigation.detailPop
import org.matrix.vector.manager.ui.navigation.detailPush
import org.matrix.vector.manager.ui.navigation.rememberDetailMotion
import org.matrix.vector.manager.ui.screens.about.AboutScreen
import org.matrix.vector.manager.ui.screens.canary.CanaryScreen
import org.matrix.vector.manager.ui.screens.home.CrashTraceScreen
import org.matrix.vector.manager.ui.screens.home.HomeScreen
import org.matrix.vector.manager.ui.screens.home.SystemStatusScreen
import org.matrix.vector.manager.ui.screens.modules.ModulesScreen
import org.matrix.vector.manager.ui.screens.modules.ScopeScreen
import org.matrix.vector.manager.ui.screens.settings.SettingsScreen
import org.matrix.vector.manager.ui.screens.update.FrameworkUpdateScreen
import org.matrix.vector.manager.ui.screens.web.fetchStoreSubresource
import org.matrix.vector.manager.ui.screens.web.forWebView
import org.matrix.vector.ui.logs.LogTraceScreen
import org.matrix.vector.ui.logs.LogsScreen
import org.matrix.vector.ui.navigation.LocalNavigator
import org.matrix.vector.ui.navigation.LocalPanelNavigationHeight
import org.matrix.vector.ui.navigation.MainPagerState
import org.matrix.vector.ui.navigation.Navigator
import org.matrix.vector.ui.navigation.PanelNavigationBar
import org.matrix.vector.ui.navigation.rememberNavigator
import org.matrix.vector.ui.store.RepoDetailsScreen
import org.matrix.vector.ui.store.RepoScreen
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch

@Composable
fun VectorApp() {
    val destinations = TOP_LEVEL_DESTINATIONS
    val catalogue = remember { destinations }
    // Reset stacks that can contain removed routes or old project URLs.
    val navigator = key("vectorx-project-navigation") { rememberNavigator(catalogue.first().route) }
    val backStack = navigator.backStack
    if (backStack.lastOrNull() == Settings) {
        LaunchedEffect(backStack) {
            Snapshot.withMutableSnapshot { navigator.switchTo(TopLevelRoute.Settings) }
        }
        return
    }
    if (backStack.firstOrNull() == TopLevelRoute.Logs) {
        LaunchedEffect(backStack) {
            Snapshot.withMutableSnapshot {
                backStack[0] = TopLevelRoute.Home
                backStack.add(1, Logs)
            }
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = catalogue.indexOfFirst { it.route == backStack.firstOrNull() }.coerceAtLeast(0),
        pageCount = { catalogue.size },
    )
    val scope = rememberCoroutineScope()
    val pager = remember(pagerState, scope) { MainPagerState(pagerState, scope) }

    // Where the launch intent asked to open. The activity has no back stack to act on, so it leaves
    // the destination here and this is the first place there is one — on a cold start the splash is
    // still playing when the intent arrives.
    val pending by DeepLink.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        val destination = DeepLink.consume() ?: return@LaunchedEffect
        // Already there, so nothing to do — and doing it anyway would not be nothing: switching
        // tabs empties the back stack and builds it again, and the scope editor's draft lives in a
        // ViewModel scoped to the entry that would be thrown away with it. The reader who taps the
        // notification of the module already open in front of them is the case this covers.
        //
        // It is not what keeps a rotation harmless. Whether an offer is a launch or a recreation
        // replaying the intent it was created with is decided in DeepLink, which knows what it last
        // applied; here there is only where the reader is standing.
        val page = catalogue.indexOfFirst { it.route == destination.tab }
        val detail = destination.detail
        if (detail != null && navigator.current == detail) return@LaunchedEffect
        if (detail == null && !navigator.canGoBack && page == pager.selectedPage && !pagerState.isScrollInProgress) {
            return@LaunchedEffect
        }
        // The tab goes down first and the screen on top of it: a notification about a module opens
        // that module's scope editor, and back from there should be the module list rather than the
        // door out of the app it just opened. Switching also discards whatever detail screen was
        // already up, so the reader is not left with a stale one buried underneath.
        Snapshot.withMutableSnapshot {
            navigator.switchTo(destination.tab)
            detail?.let { navigator.go(it) }
        }
        if (page >= 0) pager.snapToPage(page)
    }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        val density = LocalDensity.current
        val atRoot = !navigator.canGoBack
        val showBar = atRoot && WindowInsets.ime.getBottom(density) == 0
        var barHeightPx by remember { mutableIntStateOf(0) }
        val backdrop = rememberCouiBackdrop()
        val background = CouiTheme.colorScheme.background
        val barHeight = if (atRoot && !showBar) 0.dp else with(density) { barHeightPx.toDp() }
        Box(Modifier.fillMaxSize()) {
            val backdropModifier = if (showBar) Modifier.couiBackdrop(backdrop) else Modifier
            Box(Modifier.fillMaxSize().then(backdropModifier).background(background)) {
                CompositionLocalProvider(LocalPanelNavigationHeight provides barHeight) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize().then(
                            if (atRoot) Modifier else Modifier.clearAndSetSemantics {},
                        ),
                        beyondViewportPageCount = catalogue.lastIndex,
                        userScrollEnabled = showBar,
                        key = { catalogue[it].key },
                    ) { page ->
                        val route = catalogue[page].route
                        RootPage(route) open@{ detail ->
                            if (navigator.canGoBack) return@open
                            Snapshot.withMutableSnapshot {
                                navigator.switchTo(route)
                                navigator.go(detail)
                            }
                            pager.snapToPage(page)
                        }
                    }
                }
            }
            val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
            NavDisplay(
                backStack = listOf(TopLevelRoute.Home) + backStack.drop(1),
                onBack = { navigator.back() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                    rememberDetailMotion(),
                ),
                transitionSpec = { detailPush(direction) },
                popTransitionSpec = { detailPop(direction) },
                predictivePopTransitionSpec = { detailPop(direction, predictive = true) },
                entryProvider = entryProvider { registerRoutes(navigator) },
            )
            
            BackHandler(enabled = showBar && pagerState.currentPage != 0) {
                Snapshot.withMutableSnapshot {
                    navigator.switchTo(catalogue.first().route)
                }
                scope.launch { pagerState.animateScrollToPage(0) }
            }
            
            if (showBar) {
                Box(Modifier.align(Alignment.BottomCenter).onSizeChanged { barHeightPx = it.height }) {
                    PanelNavigationBar(
                        panels = catalogue,
                        pager = pager,
                        backdrop = backdrop,
                    )
                }
            }
        }
    }
}

@Composable
private fun RootPage(route: NavKey, open: (NavKey) -> Unit) {
    when (route) {
        TopLevelRoute.Home -> HomeScreen(
            onOpenLogs = { open(Logs) },
            onOpenUpdate = { versionCode -> open(FrameworkUpdate(versionCode)) },
            onOpenStatus = { open(SystemStatus) },
            onOpenAbout = { open(About) },
        )
        TopLevelRoute.Settings -> SettingsScreen(
            onOpenCanary = { open(Canary) },
        )
        TopLevelRoute.Modules -> ModulesScreen(
            onModuleClick = { packageName, userId -> open(Scope(packageName, userId)) },
            onOpenStore = { packageName -> open(StoreDetail(packageName)) },
        )
        TopLevelRoute.Store -> RepoScreen(
            onModuleClick = { packageName -> open(StoreDetail(packageName)) },
            dataSource = ServiceLocator.store,
            settings = ServiceLocator.settings,
        )
    }
}

private fun EntryProviderScope<NavKey>.registerRoutes(navigator: Navigator) {
    entry<TopLevelRoute.Home>(clazzContentKey = { DetailRootContentKey }) {}
    entry<Logs> {
        val logSource = remember { VectorLogSource() }
        LogsScreen(
            source = logSource,
            onNavigateBack = { navigator.back() },
            onOpenTrace = { text -> navigator.go(LogTrace(text)) },
        )
    }

    entry<Scope> { route ->
        ScopeScreen(
            packageName = route.packageName,
            userId = route.userId,
            onNavigateBack = { navigator.back() },
        )
    }
    entry<StoreDetail> { route ->
        val context = LocalContext.current
        RepoDetailsScreen(
            packageName = route.packageName,
            onNavigateBack = { navigator.back() },
            onOpenUrl = { url -> openExternally(context, url) },
            dataSource = ServiceLocator.store,
            settings = ServiceLocator.settings,
            host = remember(route.packageName) { VectorStoreInstallHost(route.packageName) },
            fetchSubresource = { fetchStoreSubresource(ServiceLocator.http, it) },
            contextForWebView = { ctx, dark -> ctx.forWebView(dark) },
        )
    }
    entry<SystemStatus> {
        SystemStatusScreen(
            onNavigateBack = { navigator.back() },
            onOpenCrash = { navigator.go(CrashTrace) },
        )
    }
    entry<About> {
        val context = LocalContext.current
        AboutScreen(
            onNavigateBack = { navigator.back() },
            onOpenUrl = { url -> openExternally(context, url) },
        )
    }
    entry<CrashTrace> { CrashTraceScreen(onNavigateBack = { navigator.back() }) }
    entry<LogTrace> { route ->
        LogTraceScreen(text = route.text, onNavigateBack = { navigator.back() })
    }
    entry<Canary> {
        val context = LocalContext.current
        CanaryScreen(
            onNavigateBack = { navigator.back() },
            onOpenUrl = { url -> openExternally(context, url) },
            onInstall = { versionCode -> navigator.go(FrameworkUpdate(versionCode)) },
            onOpenUpdates = { navigator.go(FrameworkUpdate()) },
        )
    }
    entry<FrameworkUpdate> { route ->
        val context = LocalContext.current
        FrameworkUpdateScreen(
            openOnVersionCode = route.versionCode.takeIf { it > 0 },
            onNavigateBack = { navigator.back() },
            onOpenUrl = { url -> openExternally(context, url) },
        )
    }
}

private fun openExternally(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
