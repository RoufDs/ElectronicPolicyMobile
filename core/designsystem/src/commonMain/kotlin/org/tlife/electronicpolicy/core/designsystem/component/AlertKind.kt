package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

enum class AlertKind { Error, Warning, Info }

/**
 * V6 alert box: radius 14, padding 10x12, 13.5sp text on a tinted fill, optional 18dp leading icon and an
 * optional [extra] line (link, reference code) under the message. Announces changes politely to screen readers.
 */
@Composable
fun Alert(
    text: String,
    modifier: Modifier = Modifier,
    kind: AlertKind = AlertKind.Info,
    icon: ImageVector? = TLifeIcons.Info,
    extra: (@Composable () -> Unit)? = null,
) {
    val colors = TLifeTheme.colors
    val (background, content) =
        when (kind) {
            AlertKind.Error -> colors.errBackground to colors.bad
            AlertKind.Warning -> colors.warnBackground to colors.warn
            AlertKind.Info -> colors.infoBackground to colors.info
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(background, TLifeTheme.shapes.alert)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (kind == AlertKind.Info) colors.brand else content,
                modifier = Modifier.size(18.dp).padding(top = 2.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = text,
                style = TLifeTheme.typography.label.copy(fontSize = 13.5.sp, lineHeight = 20.sp),
                color = content,
            )
            extra?.invoke()
        }
    }
}
