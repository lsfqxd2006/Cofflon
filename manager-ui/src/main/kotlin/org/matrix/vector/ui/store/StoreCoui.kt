package org.matrix.vector.ui.store

import androidx.compose.foundation.layout.PaddingValues

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.topappbar.TopAppBarButton
import org.matrix.vector.ui.components.CouiIconAction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.itos.coui.effect.couiButtonFeedback

@Composable
fun TonalCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CouiShape(18.dp),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(CouiPageDefaults.themeColors().card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
    ) { content() }
}

@Composable
internal fun TonalCardDivider() {
    Divider(startIndent = 0.dp, endIndent = 0.dp)
}

@Composable
internal fun StoreSummary(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    CompositionLocalProvider(LocalCouiContentColor provides CouiTheme.colorScheme.onSurfaceVariant) {
        Text(modifier = modifier, text = text, kind = CouiTextKind.ItemSummary,
            maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun StorePill(text: String, accented: Boolean = false, icon: ImageVector? = null) {
    val colors = CouiTheme.colorScheme
    val foreground = if (accented) colors.accentOnSurface else colors.onSurface
    val background = if (accented) colors.accent.copy(alpha = 0.12f) else colors.container
    CompositionLocalProvider(LocalCouiContentColor provides foreground) {
        Row(
            Modifier.background(background, CouiCapsuleShape).padding(horizontal = 9.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Image(icon, null, Modifier.size(14.dp), colorFilter = ColorFilter.tint(foreground))
            Text(text = text, kind = CouiTextKind.ItemSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun StoreToolbarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val tint = CouiTheme.colorScheme.onSurface
    if (Build.VERSION.SDK_INT >= 34) {
        TopAppBarButton(onClick = onClick) {
            Image(icon, label, Modifier.size(24.dp), colorFilter = ColorFilter.tint(tint))
        }
    } else {
        CouiIconAction(icon, label, tint, onClick = onClick)
    }
}

@Composable
internal fun StoreIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = CouiTheme.colorScheme.onSurface,
    enabled: Boolean = true,
) {
    if (Build.VERSION.SDK_INT >= 34) {
        TopAppBarButton(onClick = onClick, enabled = enabled) {
            Image(
                icon,
                label,
                Modifier.size(CouiPageDefaults.iconSize),
                colorFilter = ColorFilter.tint(tint),
            )
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val colors = CouiPageDefaults.themeColors()
        Box(
            Modifier.size(CouiPageDefaults.rowMinHeight)
                .clip(CouiCapsuleShape)
                .background(colors.card, CouiCapsuleShape)
                .couiButtonFeedback(CouiTheme.isDark, interaction, enabled = enabled)
                .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            val color = if (enabled) tint else colors.disabled
            Image(icon, label, Modifier.size(CouiPageDefaults.iconSize), colorFilter = ColorFilter.tint(color))
        }
    }
}