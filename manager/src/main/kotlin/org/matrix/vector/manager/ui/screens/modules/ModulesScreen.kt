package org.matrix.vector.manager.ui.screens.modules

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import org.matrix.vector.ui.components.PageSegments
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.Item
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.SaveAlt
import org.matrix.vector.ui.components.CircularProgressIndicator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.matrix.vector.ui.components.PullToRefreshBox
import org.matrix.vector.ui.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.matrix.vector.manager.ui.theme.LocalizedOverlay
import android.text.format.Formatter
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.ArrowCircleUp
import androidx.compose.material.icons.rounded.ErrorOutline
import org.matrix.vector.ui.store.ReleaseAsset
import org.matrix.vector.ui.store.RepoVersion
import org.matrix.vector.ui.store.StoreEntry
import org.matrix.vector.manager.data.repository.ModuleUpdateQueue
import org.matrix.vector.ui.store.StoreChannel
import org.matrix.vector.ui.store.releasesOn
import org.matrix.vector.ui.store.TonalCard
import org.matrix.vector.ipc.IManagerService
import org.matrix.vector.manager.R
import org.matrix.vector.ui.R as UiR
import org.matrix.vector.manager.data.model.InstalledModule
import org.matrix.vector.manager.di.ServiceLocator
import org.matrix.vector.ui.AppIcon
import org.matrix.vector.ui.contextClickable
import org.matrix.vector.manager.ui.components.PackageActionSheet
import org.matrix.vector.ui.SnackbarTone
import org.matrix.vector.ui.SharedSnackbarHost
import org.matrix.vector.ui.components.CouiSearchField
import org.matrix.vector.ui.show
import org.matrix.vector.manager.ui.components.PackageActionResult
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import org.matrix.vector.ui.navigation.LocalPanelNavigationHeight

class ModulesViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ModulesViewModel(
            ServiceLocator.daemon,
            ServiceLocator.modules,
            ServiceLocator.context.packageManager,
        )
            as T
}

@Composable
fun ModulesScreen(
    onModuleClick: (packageName: String, userId: Int) -> Unit,
    onOpenStore: (packageName: String) -> Unit,
    viewModel: ModulesViewModel = viewModel(factory = ModulesViewModelFactory()),
) {
    val tabs by viewModel.userModulesTabs.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val facts by viewModel.facts.collectAsStateWithLifecycle()
    val daemonAvailable by viewModel.daemonAvailable.collectAsStateWithLifecycle()
    val scanFailed by viewModel.scanFailed.collectAsStateWithLifecycle()

    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val upgradable by viewModel.upgradable.collectAsStateWithLifecycle()
    val mutedUpgradable by viewModel.mutedUpgradable.collectAsStateWithLifecycle()
    val updateQueue by viewModel.updateQueue.collectAsStateWithLifecycle()
    val storeEntries by viewModel.storeEntries.collectAsStateWithLifecycle()
    val updateChannel by viewModel.updateChannel.collectAsStateWithLifecycle()
    var confirmUninstall by remember { mutableStateOf(false) }
    val showUpdates = remember { mutableStateOf(false) }

    val context = LocalContext.current
    val snackbars = remember { SnackbarHostState() }
    val actionScope = rememberCoroutineScope()

    /**
     * One sentence for a batch: whatever actually happened.
     *
     * The three outcomes stay separate — what changed, what was already so, and what refused — so
     * that a run where nothing needed doing says so rather than claiming work it did not do.
     */
    fun batchResult(
        doneRes: Int,
        alreadyRes: Int,
        allAlreadyRes: Int,
        outcome: ModulesViewModel.BatchOutcome,
    ): Pair<String, SnackbarTone> {
        val (changed, already, failed) = outcome
        if (failed > 0) {
            return context.getString(
                R.string.modules_batch_partial,
                "$changed/${changed + failed}",
            ) to SnackbarTone.Failure
        }
        if (changed == 0 && already > 0) {
            return context.resources.getQuantityString(allAlreadyRes, already, already) to
                SnackbarTone.Neutral
        }
        val done = context.resources.getQuantityString(doneRes, changed, changed)
        if (already == 0) return done to SnackbarTone.Success
        val alreadySaid = context.resources.getQuantityString(alreadyRes, already, already)
        return "$done  ·  $alreadySaid" to SnackbarTone.Success
    }

    fun reportBatch(result: Pair<String, SnackbarTone>) {
        actionScope.launch { snackbars.show(result.first, result.second) }
    }

    // Long-press actions all speak through this one snackbar, and a two-stage action calls it more
    // than once — that it started, and how it ended.
    fun report(result: PackageActionResult) {
        val text =
            result.argument?.let { context.getString(result.messageRes, it) }
                ?: context.getString(result.messageRes)
        actionScope.launch { snackbars.show(text, result.tone) }
    }
    val scope = rememberCoroutineScope()
    val backedUp = stringResource(R.string.modules_backup_done)
    val backupFailed = stringResource(R.string.modules_backup_failed)
    val restored = stringResource(R.string.modules_restore_done)
    val restoreFailed = stringResource(R.string.modules_restore_failed)

    val backupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/gzip")) {
            uri ->
            if (uri != null) {
                viewModel.backupTo(uri) { count ->
                    scope.launch {
                        if (count != null) snackbars.show(String.format(backedUp, count), SnackbarTone.Success)
                        else snackbars.show(backupFailed, SnackbarTone.Failure)
                    }
                }
            }
        }

    val selectionBackupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/gzip")) {
            uri ->
            if (uri != null) {
                viewModel.backupSelectedTo(uri) { count ->
                    scope.launch {
                        if (count != null)
                            snackbars.show(String.format(backedUp, count), SnackbarTone.Success)
                        else snackbars.show(backupFailed, SnackbarTone.Failure)
                    }
                }
            }
        }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                viewModel.restoreFrom(uri) { outcome ->
                    scope.launch {
                        if (outcome != null)
                            snackbars.show(
                                String.format(restored, outcome.restored, outcome.skipped),
                                SnackbarTone.Success,
                            )
                        else snackbars.show(restoreFailed, SnackbarTone.Failure)
                    }
                }
            }
        }

    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val currentPage = pagerState.currentPage.coerceAtMost(tabs.lastIndex.coerceAtLeast(0))
    val listStates = tabs.map { tab -> key(tab.user.id) { rememberLazyListState() } }
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior {
        listStates.getOrNull(currentPage)?.let { it.canScrollBackward || it.canScrollForward } == true
    }
    val density = LocalDensity.current
    val barHeight = LocalPanelNavigationHeight.current
    
     PullToRefreshBox(
        isRefreshing = isLoading,
        onRefresh = { viewModel.loadModules(refresh = true) },
    ) {
        CouiScaffold(
            modifier = Modifier
                .windowInsetsPadding(rememberCouiImeInsets())
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                Column {
                    LargeTopAppBar(
                        title = { BasicText(stringResource(R.string.nav_modules), style = LocalCouiTextStyle.current) },
                        actions = {
                            ModuleFilterButton(filter, viewModel::setFilter, sort, viewModel::setSort)
                            ModuleToolbarButton(Icons.Rounded.SettingsBackupRestore, stringResource(R.string.modules_restore)) {
                                restoreLauncher.launch(arrayOf("*/*"))
                            }
                            ModuleToolbarButton(Icons.Rounded.SaveAlt, stringResource(R.string.modules_backup)) {
                                backupLauncher.launch("vector-modules.bak")
                            }
                        },
                        windowInsets = moduleBarInsets,
                        scrollBehavior = scrollBehavior,
                    )
                    CouiSearchField(query, viewModel::setQuery, stringResource(R.string.modules_search_hint))
                }
            },
            floatingActionButton = { SharedSnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter)) },
        ) { innerPadding ->
            val contentPadding = remember(scrollBehavior.state, innerPadding, density) {
                scrollBehavior.state.contentPadding(innerPadding, density)
            }
            Column(modifier = Modifier.padding(contentPadding).consumeWindowInsets(innerPadding).fillMaxSize()) {
                if (selection.isNotEmpty()) {
                    SelectionBar(
                        count = selection.size,
                        onClose = viewModel::clearSelection,
                        onEnable = {
                            viewModel.setSelectedEnabled(true) { outcome ->
                                reportBatch(
                                    batchResult(
                                        R.plurals.modules_batch_enabled,
                                        R.plurals.modules_batch_already_on,
                                        R.plurals.modules_batch_all_already_on,
                                        outcome,
                                    )
                                )
                            }
                        },
                        onDisable = {
                            viewModel.setSelectedEnabled(false) { outcome ->
                                reportBatch(
                                    batchResult(
                                        R.plurals.modules_batch_disabled,
                                        R.plurals.modules_batch_already_off,
                                        R.plurals.modules_batch_all_already_off,
                                        outcome,
                                    )
                                )
                            }
                        },
                        onBackup = { selectionBackupLauncher.launch("vector-modules.bak") },
                        onUninstall = { confirmUninstall = true },
                    )
                }

                // No blocking spinner: the pull-to-refresh indicator already reports the reload, and
                // a full-screen spinner on every route in made the list flash.
                if (isLoading && tabs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CouiTheme.colorScheme.controlAccent)
                    }
                    return@Column
                }

                if (tabs.isEmpty()) {
                    // Pullable like the list is, because this is the state that most needs a retry:
                    // a scan the daemon could not answer says to pull, and there would otherwise be
                    // nothing here to pull. It costs the other two states nothing.

                    // In a lazy list holding one full-height item, not a plain Box: the pull is
                    // seen through nested scroll, and something that does not scroll dispatches
                    // nothing to see. Measured on the device -- over a Box the indicator never
                    // appeared, however far down the gesture went.
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            // A filter empties the list exactly as a search does, so both count
                            // as narrowing. Otherwise picking "Inactive" on a device where
                            // everything is on would say "you have no modules installed" over a
                            // list the filter had just hidden.
                             EmptyState(
                                daemonAvailable = daemonAvailable,
                                scanFailed = scanFailed,
                                filtered = query.isNotBlank() || filter != ModuleFilter.All,
                                modifier = Modifier.fillParentMaxSize(),
                            )
                        }
                    }
                    return@Column
                }

                if (tabs.size > 1) {
                    ModuleUserSegments(tabs, currentPage) { index ->
                        scope.launch { pagerState.animateScrollToPage(index) }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    key = { tabs[it].user.id },
                    userScrollEnabled = tabs.size > 1,   // 单用户时禁用内层 pager 的手势拦截，让外层 tab pager 独占水平手势
                ) { page ->
                  // Pull to re-read the installed packages and the daemon's enabled set. A module
                  // installed or removed outside the manager is the common case, and the broadcast
                  // that catches it does not fire for every route in.

                    val modules = tabs[page].modules
                    LazyColumn(
                        state = listStates[page],
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 20.dp + barHeight),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (modules.any { it.packageName in upgradable } || updateQueue.total > 0) item(key = "updates") {
                            UpdateLine(
                                // Counted against the modules on *this* page. A profile has its own
                                // set of installed modules, and a count carried over from another one
                                // offers updates for packages that are not there — the sheet would
                                // then be empty, or worse, install into the wrong profile.
                                updates = modules.count { it.packageName in upgradable },
                                queue = updateQueue,
                                onOpen = { showUpdates.value = true },
                                onAcknowledge = viewModel::acknowledgeUpdates,
                            )
                        }
                        if (modules.isEmpty()) {
                            item(key = "empty") {
                                EmptyState(daemonAvailable, scanFailed, query.isNotBlank() || filter != ModuleFilter.All,
                                    Modifier.fillParentMaxSize())
                            }
                        }
                        moduleRows(modules, facts, selection, upgradable, onModuleClick, onOpenStore, viewModel::toggleSelected, ::report)
                    }
                }
            }
        }
    }
    val present = remember(tabs, currentPage) {
        tabs.getOrNull(currentPage)?.modules?.map { it.packageName }?.toSet().orEmpty()
    }
    ModuleUpdatesSheet(
        visible = showUpdates,
        entries = storeEntries,
        upgradable = upgradable intersect present,
        mutedUpgradable = mutedUpgradable intersect present,
        channel = StoreChannel.of(updateChannel),
        onStart = viewModel::startUpdates,
    )

    Dialog(
        visible = confirmUninstall,
        onDismissRequest = { confirmUninstall = false },
        title = stringResource(R.string.modules_uninstall_title),
        message = pluralStringResource(R.plurals.modules_uninstall_body, selection.size, selection.size),
        confirmAction = CouiDialogAction(
            text = stringResource(R.string.action_uninstall),
            colors = CouiButtonDefaults.secondaryColors().copy(content = CouiDialogDefaults.themeColors().destructive),
            onClick = {
                confirmUninstall = false
                viewModel.uninstallSelected { outcome ->
                    reportBatch(
                        batchResult(
                            R.plurals.modules_batch_uninstalled,
                            R.plurals.modules_batch_uninstalled,
                            R.plurals.modules_batch_uninstalled,
                            outcome,
                        )
                    )
                }
            },
        ),
        dismissAction = CouiDialogAction(stringResource(UiR.string.logs_cancel), { confirmUninstall = false }),
    )
}

/**
 * What the selection can be done to.
 *
 * Laid over the header rather than replacing it, and inset so it reads as a panel that has come
 * forward over the screen rather than a coloured slab bolted to the top of it. The count takes the
 * place the title held, the actions take the place the backup and restore icons held, so the eye
 * does not have to find anything twice.
 *
 * Uninstall is last and in the error colour, and asks before it does anything — it is the only
 * irreversible thing on this screen.
 */
@Composable
private fun SelectionBar(
    count: Int,
    onClose: () -> Unit,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onBackup: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TonalCard(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = CouiPageDefaults.shape,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModuleIconButton(Icons.Rounded.Close, stringResource(R.string.modules_selection_clear), onClose)
            CouiText(
                text = pluralStringResource(R.plurals.modules_selected, count, count),
                kind = CouiTextKind.ItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 2.dp),
            )
            ModuleIconButton(Icons.Rounded.CheckCircle, stringResource(R.string.modules_batch_enable), onEnable)
            ModuleIconButton(Icons.Rounded.Block, stringResource(R.string.modules_batch_disable), onDisable)
            ModuleIconButton(Icons.Rounded.SaveAlt, stringResource(R.string.modules_backup), onBackup)
            ModuleIconButton(
                Icons.Rounded.Delete,
                stringResource(R.string.action_uninstall),
                onUninstall,
                tint = CouiDialogDefaults.themeColors().destructive,
            )
        }
    }
}

@Composable
private fun ModuleUserSegments(
    tabs: List<UserModulesState>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    PageSegments(
        labels = tabs.map { it.user.name },
        selected = selectedIndex.coerceIn(tabs.indices),
        onSelected = onSelected,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
    )
}

@Composable
private fun ModuleFilterButton(
    filter: ModuleFilter,
    onFilterChange: (ModuleFilter) -> Unit,
    sort: ModuleSort,
    onSortChange: (ModuleSort) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        ModuleToolbarButton(Icons.Rounded.FilterList, stringResource(R.string.modules_filter)) { menuOpen = true }
        Menu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            items = ModuleFilter.entries.map { option ->
                CouiMenuItem<Any>(option, stringResource(option.labelRes()), selected = option == filter)
            } + ModuleSort.entries.map { option ->
                CouiMenuItem<Any>(option, stringResource(option.labelRes()), selected = option == sort,
                    dividerBefore = option == ModuleSort.entries.first())
            },
            onItemClick = {
                menuOpen = false
                when (val option = it.value) {
                    is ModuleFilter -> onFilterChange(option)
                    is ModuleSort -> onSortChange(option)
                }
            },
            showSelectionCheckmark = true,
        )
    }
}

@Composable
private fun ModuleRow(
    module: InstalledModule,
    facts: ModuleFacts?,
    hasUpdate: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onIconClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenStore: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val incompatible = facts?.incompatible == true
    val loadFailure = facts?.loadFailure
    val enabled = module.isEnabled
    val error = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
    val summaryColor = if (enabled) colors.onSurfaceVariant.copy(alpha = 0.66f) else colors.onSurfaceVariant
    val iconFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

    val nameColor by
        animateColorAsState(
            when {
                incompatible || loadFailure != null -> error
                enabled -> colors.onSurface
                else -> colors.onSurfaceVariant
            },
            label = "moduleNameColor",
        )

    val brokenSince = facts?.apiBrokenSince
    val note: (@Composable () -> Unit)? =
        if (loadFailure != null) {
            {
                CouiText(
                    text =
                        stringResource(
                            when (loadFailure) {
                                IManagerService.MODULE_LOAD_UNSUPPORTED_API ->
                                    R.string.modules_load_unsupported_api
                                IManagerService.MODULE_LOAD_NO_APK -> R.string.modules_load_no_apk
                                IManagerService.MODULE_LOAD_UNUSABLE -> R.string.modules_load_unusable
                                else -> R.string.modules_load_unusable
                            }
                        ),
                    kind = CouiTextKind.ItemSummary,
                    color = error,
                )
            }
        } else if (incompatible) {
            {
                CouiText(
                    text =
                        stringResource(
                            if (module.isLegacy) R.string.modules_incompatible_legacy
                            else R.string.modules_incompatible,
                            module.minVersion,
                        ),
                    kind = CouiTextKind.ItemSummary,
                    color = error,
                )
            }
        } else if (brokenSince != null) {
            {
                CouiText(
                    text = stringResource(R.string.modules_api_behind, module.apiVersion, brokenSince),
                    kind = CouiTextKind.ItemSummary,
                    color = summaryColor,
                )
            }
        } else null

    TonalCard(shape = CouiPageDefaults.shape) {
        Column(
            Modifier.fillMaxWidth().contextClickable(onClick = onClick, onLongClick = onLongClick).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(
                    applicationInfo = module.applicationInfo,
                    contentDescription = null,
                    modifier = Modifier.clip(CouiPageDefaults.shape).combinedClickable(
                        onClick = onIconClick, onLongClick = onLongClick, role = Role.Checkbox,
                        onClickLabel = stringResource(R.string.modules_select_module),
                    ).then(if (enabled) Modifier else Modifier.graphicsLayer {
                        colorFilter = iconFilter
                        alpha = 0.8f
                    }),
                    size = 48.dp,
                )
                Column(Modifier.weight(1f).align(Alignment.CenterVertically)) {
                    CouiText(
                        text = if (module.userId == 0) module.appName else "${module.appName} (${module.userId})",
                        kind = CouiTextKind.ItemTitle,
                        color = nameColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CouiText(
                        modifier = if (hasUpdate) Modifier.clickable(onClick = onOpenStore) else Modifier,
                        text = stringResource(R.string.modules_card_version, module.versionName.ifBlank { "—" }, module.versionCode),
                        kind = CouiTextKind.ItemSummary,
                        color = if (hasUpdate) colors.accentOnSurface else summaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    Image(Icons.Rounded.CheckCircle, null, Modifier.size(CouiPageDefaults.iconSize),
                        colorFilter = ColorFilter.tint(colors.accentOnSurface))
                }
                ModulePill(
                    when {
                        module.isLegacy -> "legacy"
                        module.declaresApiVersion -> "API ${module.apiVersion}"
                        else -> "API ?"
                    },
                    muted = !enabled,
                )
            }
            if (module.description.isNotBlank()) {
                CouiText(text = module.description, kind = CouiTextKind.ItemSummary,
                    color = summaryColor, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            note?.invoke()
        }
    }
}


@Composable
private fun EmptyState(
    daemonAvailable: Boolean,
    scanFailed: Boolean,
    filtered: Boolean,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    Box(modifier = modifier.padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                Icons.Rounded.Extension,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                colorFilter = ColorFilter.tint(CouiTheme.colorScheme.onSurfaceVariant),
            )
            Spacer(Modifier.height(12.dp))
            CouiText(
                text =
                    stringResource(
                        when {
                            !daemonAvailable -> R.string.modules_no_daemon
                            // Before the filter: "no modules match" would invite the reader to
                            // widen it and find nothing.
                            scanFailed -> R.string.modules_scan_failed
                            filtered -> R.string.modules_no_match
                            else -> R.string.modules_empty
                        }
                    ),
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun ModuleFilter.labelRes(): Int =
    when (this) {
        ModuleFilter.All -> R.string.modules_filter_all
        ModuleFilter.Active -> R.string.modules_filter_active
        ModuleFilter.Inactive -> R.string.modules_filter_inactive
    }

private fun ModuleSort.labelRes(): Int =
    when (this) {
        ModuleSort.EnabledFirst -> R.string.modules_sort_enabled
        ModuleSort.Name -> R.string.modules_sort_name
        ModuleSort.RecentlyUpdated -> R.string.modules_sort_recent
        ModuleSort.WidestScope -> R.string.modules_sort_scope
    }

private fun androidx.compose.foundation.lazy.LazyListScope.moduleRows(
    modules: List<InstalledModule>,
    facts: Map<ModuleKey, ModuleFacts>,
    selection: Set<ModuleKey>,
    upgradable: Set<String>,
    onModuleClick: (String, Int) -> Unit,
    onOpenStore: (String) -> Unit,
    onSelect: (InstalledModule) -> Unit,
    onAction: (PackageActionResult) -> Unit,
) {
    items(modules, key = { "${it.packageName}:${it.userId}" }) { module ->
        ModuleListItem(
            module = module,
            facts = facts[ModuleKey(module.packageName, module.userId)],
            hasUpdate = module.packageName in upgradable,
            selected = ModuleKey(module.packageName, module.userId) in selection,
            selectionActive = selection.isNotEmpty(),
            onClick = { onModuleClick(module.packageName, module.userId) },
            onOpenStore = { onOpenStore(module.packageName) },
            onSelect = { onSelect(module) },
            onAction = onAction,
        )
    }
}

/**
 * A module row, with the sheet its long press opens.
 *
 * There is deliberately no swipe-to-toggle: a horizontal drag on a row inside a vertically
 * scrolling list competes with the scroll for every gesture that is not perfectly straight.
 *
 * **The icon is the selection handle.** Tapping it picks the module up; from there the same tap on
 * any other icon adds to the set and the bar at the top acts on all of them at once, which is what
 * makes enabling, removing or backing up eight modules one act rather than eight.
 */
@Composable
private fun ModuleListItem(
    module: InstalledModule,
    facts: ModuleFacts?,
    hasUpdate: Boolean,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onOpenStore: () -> Unit,
    onSelect: () -> Unit,
    onAction: (PackageActionResult) -> Unit,
) {
    val actionSheet = remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    ModuleRow(
        module = module,
        facts = facts,
        hasUpdate = hasUpdate,
        selected = selected,
        onOpenStore = onOpenStore,
        // Once anything is selected the whole row joins the selection, because that is what every
        // other list on the platform does and aiming at a 48dp icon to add the ninth module would
        // be its own small ordeal.
        onClick = if (selectionActive) onSelect else onClick,
        onIconClick = {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onSelect()
        },
        onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            actionSheet.value = true
        },
    )

    PackageActionSheet(
        visible = actionSheet,
        packageName = module.packageName,
        userId = module.userId,
        appName = module.appName,
        applicationInfo = module.applicationInfo,
        isModule = true,
        onResult = onAction,
        onOpenStore = { onOpenStore() },
    )
}


/**
 * The one line in the panel that says how many modules are behind, and how the run is going.
 *
 * A line under the header rather than a badge on a tab or a banner over the list. The panel's own
 * first sentence is already "3 of 11 active"; "4 can be updated" is the same kind of fact about the
 * same set, and it reads as the second half of that sentence rather than as an interruption.
 *
 * It is absent when there is nothing to update. A row that says "everything is current" is a row
 * that has to be read to learn nothing, on every visit, forever.
 *
 * During a run it stops being a button and becomes the report: which module, how far through. That
 * is why it is here and not inside the sheet — updating four modules takes longer than anyone will
 * hold a sheet open, so the progress has to live somewhere they will actually be.
 */
@Composable
private fun UpdateLine(
    updates: Int,
    queue: ModuleUpdateQueue.State,
    onOpen: () -> Unit,
    onAcknowledge: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val running = queue.running
    val settled = !running && queue.total > 0
    if (!running && !settled && updates == 0) return

    val color = if (settled && queue.failed.isNotEmpty()) CouiDialogDefaults.themeColors().destructive else colors.accentOnSurface
    Item(
        modifier = Modifier.fillMaxWidth().clip(CouiPageDefaults.shape)
            .background(CouiPageDefaults.themeColors().card),
        onClick = if (settled) onAcknowledge else onOpen,
        icon = {
            Image(
                imageVector = when {
                    settled && queue.failed.isNotEmpty() -> Icons.Rounded.ErrorOutline
                    settled -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.ArrowCircleUp
                },
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(color),
            )
        },
    ) {
        CouiText(
            text =
                when {
                    running ->
                        stringResource(
                            R.string.modules_updating,
                            queue.current?.title ?: "",
                            queue.finished + 1,
                            queue.total,
                        )
                    settled && queue.failed.isNotEmpty() ->
                        pluralStringResource(
                            R.plurals.modules_update_failed,
                            queue.failed.size,
                            queue.failed.size,
                        )
                    settled ->
                        pluralStringResource(
                            R.plurals.modules_updated,
                            queue.done.size,
                            queue.done.size,
                        )
                    else -> pluralStringResource(R.plurals.modules_updates, updates, updates)
                },
            kind = CouiTextKind.ItemSummary,
            color = color,
        )
    }
}

/**
 * Which of the modules that are behind to bring forward.
 *
 * Checkboxes rather than a single "update everything" button, because these are other people's
 * APKs going onto someone's phone: the reader gets to see the list and say which. Everything that
 * can be installed in one step is ticked to begin with, since that is what someone opening this
 * usually means.
 *
 * Modules whose updates were silenced are listed too, below the rest and unticked. They are
 * genuinely out of date, and this is the one screen where saying so is useful rather than nagging
 * — it is also the only way to find what you muted six months ago without going through the store
 * one module at a time.
 */
@Composable
private fun ModuleUpdatesSheet(
    visible: MutableState<Boolean>,
    entries: Map<String, StoreEntry>,
    upgradable: Set<String>,
    mutedUpgradable: Set<String>,
    channel: StoreChannel,
    onStart: (List<ModuleUpdateQueue.Item>) -> Unit,
) {

    // One APK is installable from here; several is a choice this sheet has no room to make, so
    // those keep their row, uncheckable, pointing at the store page that does.
    data class Row(
        val entry: StoreEntry,
        val release: RepoVersion?,
        val asset: ReleaseAsset?,
        val muted: Boolean,
    )

    val rows =
        remember(entries, upgradable, mutedUpgradable, channel) {
            (upgradable + mutedUpgradable).mapNotNull { name ->
                val entry = entries[name] ?: return@mapNotNull null
                val release = entry.module.releasesOn(channel).firstOrNull()
                val apks = release?.releaseAssets.orEmpty().filter { it.isApk }
                Row(entry, release?.version, apks.singleOrNull(), name in mutedUpgradable)
            }
                .sortedWith(compareBy({ it.muted }, { it.entry.module.title.lowercase() }))
        }

    val title = stringResource(R.string.modules_updates_title)
    BottomSheet(
        visible = visible,
        titleContent = { CouiText(text = title, kind = CouiTextKind.SheetTitle) },
        showDragHandle = true,
        nestedScrollEnabled = true,
        scrollableContent = false,
    ) {
        LocalizedOverlay {
            val context = LocalContext.current
            val colors = CouiPageDefaults.themeColors()
            val initiallyChosen = remember(rows) {
                rows.filter { !it.muted && it.asset != null }.map { it.entry.module.name }.toSet()
            }
            var chosen by remember(rows) { mutableStateOf(initiallyChosen) }
            LaunchedEffect(visible.value) {
                if (visible.value) chosen = initiallyChosen
            }
            Column(Modifier.padding(bottom = 24.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    rows.forEach { row ->
                        val name = row.entry.module.name
                        val selectable = row.asset != null
                        val interaction = key(name) { remember { MutableInteractionSource() } }
                        Item(
                            // Toggleable rather than clickable, for the same reason the checkbox
                            // takes no callback: the row *is* the tick. A plain clickable is
                            // announced as a button carrying the module's name, saying nothing
                            // about whether it is going to be updated.
                            modifier =
                                Modifier.couiButtonFeedback(CouiTheme.isDark, interaction, selectable, list = true).toggleable(
                                    value = name in chosen,
                                    interactionSource = interaction,
                                    indication = null,
                                    enabled = selectable,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        chosen = if (checked) chosen + name else chosen - name
                                    },
                                ),
                            summary = {
                                CouiText(
                                    text =
                                        when {
                                            row.asset == null ->
                                                stringResource(R.string.action_update_choose)
                                            // "1.1.1 → 1.1.1" is not a thing to say to anyone.
                                            row.entry.sameVersion ->
                                                stringResource(
                                                    R.string.modules_update_reinstall,
                                                    row.entry.latest?.versionName.orEmpty(),
                                                    Formatter.formatShortFileSize(
                                                        context,
                                                        row.asset.size,
                                                    ),
                                                )
                                            else ->
                                                stringResource(
                                                    R.string.modules_update_versions,
                                                    row.entry.installed?.versionName.orEmpty(),
                                                    row.entry.latest?.versionName.orEmpty(),
                                                    Formatter.formatShortFileSize(
                                                        context,
                                                        row.asset.size,
                                                    ),
                                                )
                                        },
                                    kind = CouiTextKind.ItemSummary,
                                    color = if (selectable) colors.summary else colors.disabled,
                                )
                            },
                            icon = {
                                Checkbox(
                                    checked = name in chosen,
                                    enabled = selectable,
                                )
                            },
                            trailing = {
                                if (row.muted) {
                                    CouiText(
                                        text = stringResource(R.string.modules_update_ignored),
                                        kind = CouiTextKind.GroupFooter,
                                        color = colors.summary,
                                    )
                                }
                            },
                        ) {
                            CouiText(text = row.entry.module.title, kind = CouiTextKind.ItemTitle,
                                color = if (selectable) colors.title else colors.disabled)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    text = stringResource(R.string.modules_update_selected, chosen.size),
                    enabled = chosen.isNotEmpty(),
                    style = CouiButtonStyle.Primary,
                    onClick = {
                        onStart(
                            rows
                                .filter { it.entry.module.name in chosen && it.asset != null }
                                .map {
                                    ModuleUpdateQueue.Item(
                                        packageName = it.entry.module.name,
                                        title = it.entry.module.title,
                                        asset = it.asset!!,
                                        release = it.release,
                                    )
                                }
                        )
                        visible.value = false
                    },
                )
            }
        }
    }
}
