package org.matrix.vector.ui.store

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import org.matrix.vector.ui.components.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import org.matrix.vector.ui.navigation.LocalPanelNavigationHeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.itos.coui.button.Button
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import org.matrix.vector.ui.components.CouiSearchField
import java.time.Instant
import java.util.Locale
import org.matrix.vector.ui.R

@Composable
fun RepoScreen(
    onModuleClick: (packageName: String) -> Unit,
    dataSource: StoreDataSource,
    settings: StoreSettings,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val viewModel: RepoViewModel =
        viewModel(factory = viewModelFactory { initializer { RepoViewModel(dataSource, settings) } })
    val entries by viewModel.entries.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    val query by viewModel.query.collectAsState()
    val refreshing by viewModel.isRefreshing.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val priorities by viewModel.priorities.collectAsState()
    val channel by viewModel.channel.collectAsState()
    val installedTimes by dataSource.installedTimes.collectAsState()
    val list = rememberLazyListState()
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior {
        list.canScrollBackward || list.canScrollForward
    }
    val density = LocalDensity.current
    val barHeight = LocalPanelNavigationHeight.current
    LaunchedEffect(query, sort, priorities) { list.requestScrollToItem(0) }
    val firstModule = entries.firstOrNull()?.module?.name
    SideEffect {
        if (firstModule != null && !list.canScrollBackward) list.requestScrollToItem(0)
    }

    Scaffold(
        modifier = Modifier.windowInsetsPadding(rememberCouiImeInsets())
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                LargeTopAppBar(
                    title = { BasicText(stringResource(R.string.nav_store), style = LocalCouiTextStyle.current) },
                    actions = {
                        actions?.invoke(this)
                        StoreSortMenu(viewModel, sort, priorities, installedTimes.isNotEmpty())
                        StoreOptionsMenu(viewModel, channel, refreshing)
                    },
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    scrollBehavior = scrollBehavior,
                )
                CouiSearchField(
                    query = query,
                    onQueryChange = viewModel::setQuery,
                    placeholder = stringResource(R.string.store_search_hint),
                )
            }
        },
    ) { padding ->
        val listInsets = remember(scrollBehavior.state, density, padding, barHeight) {
            val base = scrollBehavior.state.contentPadding(padding, density)
            object : PaddingValues by base {
                override fun calculateTopPadding() = base.calculateTopPadding() + 8.dp
                override fun calculateBottomPadding() = base.calculateBottomPadding() + 16.dp + barHeight
            }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding).padding(horizontal = 12.dp),
            contentPadding = listInsets,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
                if (catalog.fromCache && !catalog.isEmpty) {
                item(key = "cache") {
                    StoreSummary(stringResource(R.string.store_cached_catalog), Modifier.padding(horizontal = 4.dp))
                }
            }
            if (entries.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillParentMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        when {
                            !catalog.loaded || (refreshing && catalog.isEmpty) -> CircularProgressIndicator()
                            else -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                StoreSummary(stringResource(when {
                                    catalog.isEmpty && catalog.loadedAtMillis == 0L -> R.string.store_unreachable
                                    catalog.isEmpty -> R.string.store_empty
                                    query.isNotBlank() -> R.string.store_no_match
                                    else -> R.string.store_empty
                                }))
                                if (catalog.isEmpty) {
                                    Button(text = stringResource(R.string.retry), onClick = viewModel::refresh)
                                }
                            }
                        }
                    }
                }
            }
            items(entries, key = { it.module.name }) { entry ->
                StoreRow(entry, onClick = { onModuleClick(entry.module.name) })
            }
        }
    }
}

@Composable
private fun StoreSortMenu(
    viewModel: RepoViewModel,
    sort: StoreSort,
    priorities: List<StorePriority>,
    hasInstallTimes: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.store_filter)
    val selectedIcon = CouiTheme.colorScheme.accentOnSurface
    Box {
        StoreIconButton(
            Icons.AutoMirrored.Rounded.Sort,
            label,
            onClick = { expanded = true },
            )
        Menu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 4.dp),
            items = StorePriority.entries.map { priority ->
                CouiMenuItem<Any>(
                    priority,
                    stringResource(when (priority) {
                        StorePriority.Updates -> R.string.store_updates_first
                        StorePriority.Installed -> R.string.store_installed_first
                    }),
                    icon = Icons.Rounded.Check.takeIf { priority in priorities },
                    selected = priority in priorities,
                    iconTint = selectedIcon,
                )
            } + StoreSort.entries
                .filter { it != StoreSort.RecentlyInstalled || hasInstallTimes }
                .map { option ->
                    CouiMenuItem<Any>(
                        option,
                        stringResource(when (option) {
                            StoreSort.RecentlyUpdated -> R.string.store_sort_recent
                            StoreSort.RecentlyInstalled -> R.string.store_sort_install_time
                            StoreSort.Name -> R.string.store_sort_name
                            StoreSort.MostStarred -> R.string.store_sort_stars
                        }),
                        icon = Icons.Rounded.Check.takeIf { sort == option },
                        selected = sort == option,
                        iconTint = selectedIcon,
                        dividerBefore = option == StoreSort.RecentlyUpdated,
                    )
                },
            onItemClick = {
                expanded = false
                when (val value = it.value) {
                    is StorePriority -> viewModel.togglePriority(value)
                    is StoreSort -> viewModel.setSort(value)
                }
            },
        )
    }
}

@Composable
private fun StoreOptionsMenu(
    viewModel: RepoViewModel,
    channel: StoreChannel,
    refreshing: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.store_options)
    Box {
        StoreIconButton(
            Icons.Rounded.Tune,
            label,
            onClick = { expanded = true },
            )
        Menu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 4.dp),
            items = listOf(
                CouiMenuItem<Any>(
                    StoreChannel.Stable,
                    stringResource(R.string.store_channel_stable),
                    selected = channel == StoreChannel.Stable,
                ),
                CouiMenuItem<Any>(
                    StoreChannel.Prerelease,
                    stringResource(R.string.store_channel_prerelease),
                    selected = channel == StoreChannel.Prerelease,
                ),
                CouiMenuItem<Any>(
                    Unit,
                    stringResource(R.string.store_refresh),
                    enabled = !refreshing,
                    dividerBefore = true,
                ),
            ),
            onItemClick = {
                expanded = false
                when (val value = it.value) {
                    is StoreChannel -> viewModel.setChannel(value)
                    Unit -> viewModel.refresh()
                }
            },
        )
    }
}

@Composable
private fun StoreRow(entry: StoreEntry, onClick: () -> Unit) {
    val module = entry.module
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(module.latestReleaseTime, locale) { module.latestReleaseTime.asListDate(locale) }
    val secondary = CouiTheme.colorScheme.onSurfaceVariant
    TonalCard(onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = module.title, kind = CouiTextKind.ItemTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            StoreSummary(module.name, maxLines = 1)
            module.summary?.takeIf { it.isNotBlank() }?.let {
                StoreSummary(it, Modifier.padding(top = 3.dp), maxLines = 3)
            }
            if (module.stargazerCount != null || date != null || entry.installed != null) {
                Box(Modifier.padding(vertical = 4.dp)) { TonalCardDivider() }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    module.stargazerCount?.let {
                        Image(Icons.Outlined.FavoriteBorder, stringResource(R.string.store_info_stars),
                            Modifier.size(14.dp), colorFilter = ColorFilter.tint(secondary))
                        StoreSummary(it.toString())
                    }
                    Box(Modifier.weight(1f)) {
                        if (entry.upgradable) {
                            val badge = if (entry.sameVersion) stringResource(R.string.store_reinstall)
                                else stringResource(R.string.store_update_required)
                            StorePill(badge, accented = true)
                        } else if (entry.installed != null) {
                            StorePill(stringResource(R.string.store_badge_installed), icon = Icons.Rounded.Check)
                        }
                    }
                    if (date != null) {
                        Image(Icons.Rounded.Schedule, null, Modifier.size(14.dp), colorFilter = ColorFilter.tint(secondary))
                        StoreSummary(date, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun String?.asListDate(locale: Locale): String? {
    val time = runCatching { Instant.parse(this).toEpochMilli() }.getOrNull() ?: return null
    val now = System.currentTimeMillis()
    return if (now - time in 0 until 14 * DateUtils.DAY_IN_MILLIS) {
        DateUtils.getRelativeTimeSpanString(time, now, DateUtils.DAY_IN_MILLIS).toString()
    } else asRepositoryDate(locale)
}
