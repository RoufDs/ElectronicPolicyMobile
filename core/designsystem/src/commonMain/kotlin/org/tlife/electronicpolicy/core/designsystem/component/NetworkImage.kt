package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.image_load_failed

private val ERROR_ICON_SIZE = 28.dp

/**
 * Image from a URL (Coil). Shows a [Skeleton] while loading and a peach tile with an icon if it fails,
 * so a broken banner never leaves a hole in the layout. [contentDescription] null = decorative.
 */
@Composable
fun NetworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = TLifeTheme.shapes.card,
    contentScale: ContentScale = ContentScale.Crop,
    iconSize: Dp = ERROR_ICON_SIZE,
) {
    val colors = TLifeTheme.colors
    val failed = stringResource(Res.string.image_load_failed)
    SubcomposeAsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.clip(shape),
        loading = { Skeleton(Modifier.fillMaxSize(), shape = shape) },
        error = {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(colors.peach)
                        .semantics { this.contentDescription = failed },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    TLifeIcons.Globe,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(iconSize),
                )
            }
        },
    )
}
