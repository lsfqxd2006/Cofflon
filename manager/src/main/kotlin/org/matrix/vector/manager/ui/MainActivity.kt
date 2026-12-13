package org.matrix.vector.manager.ui

import android.app.ActivityManager.TaskDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.matrix.vector.manager.R
import org.matrix.vector.manager.data.repository.LaunchShortcut
import org.matrix.vector.manager.di.ServiceLocator
import org.matrix.vector.manager.ui.navigation.DeepLink
import org.matrix.vector.manager.ui.theme.LocalizedContent
import org.matrix.vector.manager.ui.theme.LocalizedOverlay
import org.matrix.vector.manager.ui.theme.VectorTheme
import org.matrix.vector.ui.LocalDialogLocalizer
import org.matrix.vector.ui.watchSecondaryButton

/**
 * The only activity.
 *
 * Parasitically, every activity has to be tracked by hand by the zygisk hooker: it captures and
 * restores their saved state itself and rewrites every launch intent to this class, because
 * `system_server` does not know these spoofed activities exist. A single activity is what the
 * injection model wants, not a style preference.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        applyTaskDescription()

        // Idempotent, and safe whether or not the daemon already called Constants.setBinder.
        // Configures Coil, among the rest: it used to be done here, which left the debug demo host
        // without it.
        ServiceLocator.attach(this)

        ServiceLocator.prefetch()

        // The launcher copies the label and icon when the shortcut is pinned and keeps its copy, so
        // a pinned shortcut otherwise represents Vector with whatever build pinned it for as long
        // as
        // it lives. A no-op unless one is pinned, and unless this manager is the parasitic one.
        LaunchShortcut.update(this)

        // The launch intent can name where to open — the module a notification was about.
        //
        // Offered on every creation, including a restored one. Parasitically the zygisk hooker
        // saves and restores this activity's state itself, so an activity started by a notification
        // arrives *with* a bundle and cannot tell itself apart from a rotation by looking at one:
        // guarding on `savedInstanceState == null`, which is the obvious reading, skipped the offer
        // on exactly the launch that mattered and left the previous tap's destination to be applied
        // instead — one module's notification opened another module's scope editor.
        //
        // What separates the two is not the bundle but the destination, so that judgement belongs
        // to DeepLink, which remembers the one it last applied; `intent` here is a field the
        // platform keeps answering with the intent this activity was *created* with, so a rotation
        // offers a destination the reader may have left behind hours ago.
        DeepLink.offerFromCreate(intent)

        // What lets a row tell a right click from a tap.
        watchSecondaryButton()

        setContent {
            LocalizedContent {
                // Installed once, around everything. A dialog or a sheet is its own window, and
                // Compose rebuilds the Android composition locals from that window's context on the
                // way in -- which drops the language override at the boundary. The shared surfaces
                // re-apply it through this hook, so it has to be in scope wherever one of them can
                // open, not only where the first one did.
                CompositionLocalProvider(
                    LocalDialogLocalizer provides { content -> LocalizedOverlay(content) }
                ) {
                    VectorTheme { VectorApp() }
                }
            }
        }
    }

    /**
     * A second launch while the manager is already up.
     *
     * Installed normally, `launchMode` is `singleTop`, so tapping a notification reuses this
     * activity instead of starting another one and the new intent arrives here rather than at
     * [onCreate]. Without this the app would stay on whatever it was already showing and the
     * notification would look broken.
     *
     * Parasitically that is not guaranteed and this may never run. `ParasiticManagerSystemHooker`
     * answers the resolution with a copy of the com.android.shell host activity's `ActivityInfo`,
     * overriding only its process name, theme and flags, so the launch mode the system works from
     * is the host's rather than this manifest's, and the daemon's `openManager` adds only
     * `FLAG_ACTIVITY_NEW_TASK`. That is why nothing about the deep link is decided by which of the
     * two callbacks ran: [DeepLink] judges the destination instead, and both paths lead there.
     *
     * [setIntent] is not bookkeeping. The platform leaves `getIntent()` answering the intent this
     * activity was created with — `Activity.onNewIntent`'s own documentation says so and points at
     * this call — so without it every later recreation would re-offer the *first* notification's
     * module, long after a second one moved the reader somewhere else.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLink.offerFromNewIntent(intent)
    }

    /**
     * Ends the deep link's memory along with the screen it was applied to.
     *
     * [DeepLink] is an object, so what it last applied outlives this activity and would go on
     * suppressing a repeat of that destination in a process the platform merely kept cached — so
     * backing out of the manager and then tapping a second notice about the same module would open
     * Home. Once the activity is finishing there is no stack left to protect, which is the only
     * thing that memory is for.
     *
     * Gated on [isFinishing] because a configuration change destroys this activity too, and
     * forgetting there would let the recreation's replayed intent straight through.
     */
    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) DeepLink.forget()
    }

    /**
     * 修复在寄生模式下，最近任务（Recents）中显示为 com.android.shell 的图标和名称。
     *
     * 由于我们注入在 shell 中，系统原本会使用 shell 的默认安卓机器人图标。
     * 通过设置 TaskDescription，强行覆盖最近任务卡片的视觉表现。
     */
    private fun applyTaskDescription() {
        val appName = getString(R.string.app_name)
        
        // 提取图标，并进行适配处理
        val iconDrawable: Drawable? = try {
            val drawable = ContextCompat.getDrawable(this, R.mipmap.ic_launcher)
            if (drawable is AdaptiveIconDrawable) {
                // 如果是自适应图标，将其背景和放大后的前景叠加成一张普通 Bitmap
                val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 108
                val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 108
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                
                drawable.background?.let {
                    it.setBounds(0, 0, canvas.width, canvas.height)
                    it.draw(canvas)
                }
                drawable.foreground?.let {
                    // 放大 1.5 倍，与桌面快捷方式图标保持绝对一致
                    val scale = 1.5f
                    val fgWidth = (canvas.width * scale).toInt()
                    val fgHeight = (canvas.height * scale).toInt()
                    val left = (canvas.width - fgWidth) / 2
                    val top = (canvas.height - fgHeight) / 2
                    it.setBounds(left, top, left + fgWidth, top + fgHeight)
                    it.draw(canvas)
                }
                BitmapDrawable(resources, bitmap)
            } else {
                // 兼容非自适应图标的旧版本或特定设备
                drawable
            }
        } catch (e: Exception) {
            null
        }

        if (iconDrawable != null) {
            val bitmap = if (iconDrawable is BitmapDrawable) {
                iconDrawable.bitmap
            } else {
                val width = iconDrawable.intrinsicWidth.takeIf { it > 0 } ?: 108
                val height = iconDrawable.intrinsicHeight.takeIf { it > 0 } ?: 108
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                iconDrawable.setBounds(0, 0, canvas.width, canvas.height)
                iconDrawable.draw(canvas)
                bmp
            }
            setTaskDescription(TaskDescription(appName, bitmap))
        } else {
            // 极端情况下如果连图标都取不到，至少保证最近任务的名称是正确的
            setTaskDescription(TaskDescription(appName))
        }
    }
}
