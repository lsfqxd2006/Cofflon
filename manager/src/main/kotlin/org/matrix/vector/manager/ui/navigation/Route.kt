package org.matrix.vector.manager.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.itos.coui.icons.CouiIcons
import kotlinx.serialization.Serializable
import org.matrix.vector.manager.R
import org.matrix.vector.ui.R as UiR
import org.matrix.vector.ui.navigation.TopLevelDestination

/**
 * Every destination, as a type.
 *
 * Navigation 3 models the back stack as a plain observable list of these rather than a graph of
 * route strings, so an argument like a module's user id is a constructor parameter and cannot be
 * mis-parsed out of a URL-shaped route.
 */
@Serializable sealed interface Route : NavKey

/**
 * Root routes keep their class names for saved stacks.
 */
@Serializable
sealed interface TopLevelRoute : Route {
    @Serializable data object Home : TopLevelRoute

    @Serializable data object Modules : TopLevelRoute

    @Serializable data object Store : TopLevelRoute

    @Serializable data object Settings : TopLevelRoute

    // Saved stacks still resolve this exact class name before migration runs.
    @Serializable data object Logs : TopLevelRoute
}

@Serializable data object Logs : Route

@Serializable data object Settings : Route

@Serializable data class Scope(val packageName: String, val userId: Int) : Route

@Serializable data class StoreDetail(val packageName: String) : Route

@Serializable data object SystemStatus : Route

@Serializable data object About : Route

/**
 * The newest recorded crash, frame by frame.
 *
 * Carries no argument: there is only ever one crash worth opening — the newest — and the screen
 * reads it from disk itself, so the route survives the process death that following a crash report
 * is unusually likely to involve.
 */
@Serializable data object CrashTrace : Route

/**
 * A stack trace found in the log, on a screen of its own.
 *
 * Carries the text rather than a line number, because the log window it came from is paged and
 * filtered and may have moved on by the time this is opened — and because the text is the whole of
 * what the screen needs. A trace is a few kilobytes at worst, which the back stack can hold.
 */
@Serializable data class LogTrace(val text: String) : Route

/** CI builds, as prereleases anyone can download. */
@Serializable data object Canary : Route

/**
 * What is in a build, and the installer's output while it is flashed.
 *
 * [versionCode] names the build to open on, which is how the canary list hands one over; 0 means
 * "whichever is worth offering", the screen's own default.
 */
@Serializable data class FrameworkUpdate(val versionCode: Long = 0) : Route

val TOP_LEVEL_DESTINATIONS: List<TopLevelDestination>
    @Composable get() =
    listOf(
        TopLevelDestination(
            "home",
            TopLevelRoute.Home,
            R.string.nav_home,
            Icons.Outlined.Home,
            selectedIcon = Icons.Rounded.Home,
        ),
        TopLevelDestination(
            "modules",
            TopLevelRoute.Modules,
            R.string.nav_modules,
            Icons.Outlined.Extension,
            selectedIcon = Icons.Rounded.Extension,
        ),
        // A cloud, not a shopfront. Nothing here is sold, and the tab's real subject is "modules
        // that live somewhere else and can be brought here".
        TopLevelDestination(
            "store",
            TopLevelRoute.Store,
            UiR.string.nav_store,
            Icons.Outlined.CloudDownload,
            selectedIcon = Icons.Rounded.CloudDownload,
        ),
        TopLevelDestination(
            "settings",
            TopLevelRoute.Settings,
            R.string.settings_title,
            CouiIcons.Outlined.Setting,
            selectedIcon = CouiIcons.Filled.Setting,
        ),
    )