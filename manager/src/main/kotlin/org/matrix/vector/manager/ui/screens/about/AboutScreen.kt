package org.matrix.vector.manager.ui.screens.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import org.matrix.vector.manager.BuildConfig
import org.matrix.vector.manager.R
import org.matrix.vector.manager.data.github.GitHubRepository
import org.matrix.vector.manager.ui.screens.home.DiagnosticPage
import org.matrix.vector.ui.store.TonalCard


private const val LICENSE_URL = "https://www.gnu.org/copyleft/gpl.html"
private const val RELEASE_CHANNEL_URL = "https://t.me/Cofflon"

@Composable
internal fun AboutScreen(onNavigateBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    DiagnosticPage(title = stringResource(R.string.about_title), onNavigateBack = onNavigateBack) {
        item(key = "header") { AboutHeader() }
        item(key = "build") {
            AboutSection(R.string.about_section_build) {
                AboutBuildRow(R.string.update_build_stamp, BuildConfig.VERSION_HASH)
                Divider()
                AboutBuildRow(R.string.info_manager_package, LocalContext.current.packageName)
            }
        }
        item(key = "links") {
            val projectUrl = GitHubRepository.REPO_URL
            AboutSection(R.string.about_section_links) {
                AboutLinkRow(stringResource(R.string.about_project_home)) { onOpenUrl(projectUrl) }
                Divider()
                AboutLinkRow(stringResource(R.string.about_report_issue)) { onOpenUrl("$projectUrl/issues") }
                Divider()
                AboutLinkRow(stringResource(R.string.about_license)) { onOpenUrl(LICENSE_URL) }
                Divider()
                AboutLinkRow(stringResource(R.string.about_release_channel)) { onOpenUrl(RELEASE_CHANNEL_URL) }
            }
        }
        item(key = "credits") {
            AboutSection(R.string.about_section_credits) {
                AboutCredits.forEachIndexed { index, (name, url) ->
                    if (index > 0) Divider()
                    AboutLinkRow(name) { onOpenUrl(url) }
                }
            }
        }
    }
}

@Composable
private fun AboutHeader() {
    val colors = CouiTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CouiShape(20.dp))
                .background(colorResource(R.color.ic_launcher_bg)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_monochrome),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.6f), // 放大前景标志；可调 1.5f ~ 1.8f
            )
        }
        BasicText(
            text = stringResource(R.string.app_name),
            modifier = Modifier.padding(top = 12.dp),
            style = LocalCouiTextStyle.current.copy(
                color = colors.onSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
        Text(
            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            kind = CouiTextKind.ItemSummary,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AboutSection(title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(title),
            kind = CouiTextKind.GroupTitle,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
        TonalCard(content = content)
    }
}

@Composable
private fun AboutBuildRow(title: Int, value: String) {
    Item(
        title = { Text(text = stringResource(title), kind = CouiTextKind.ItemTitle) },
        summary = {
            Text(
                text = value,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                maxLines = Int.MAX_VALUE,
            )
        },
    )
}

@Composable
private fun AboutLinkRow(title: String, onClick: () -> Unit) {
    Item(
        title = { Text(text = title, kind = CouiTextKind.ItemTitle) },
        onClick = onClick,
        trailing = {
            Image(
                imageVector = CouiIcons.Outlined.Next,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                colorFilter = ColorFilter.tint(CouiTheme.colorScheme.onSurfaceVariant),
            )
        },
    )
}
