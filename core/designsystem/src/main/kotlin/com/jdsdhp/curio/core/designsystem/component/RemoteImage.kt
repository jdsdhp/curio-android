package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * An image loaded from [url], with a quiet placeholder while it loads and a fallback glyph when it
 * fails or when there is no image at all. The layout never jumps: size the image with [modifier].
 *
 * @param contentDescription What the image shows, for screen readers. Pass null when the image is
 * decorative, for example when a nearby text already names the object; the image is then hidden
 * from accessibility services in every state.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val painter = rememberAsyncImagePainter(model = url)
    val painterState by painter.state.collectAsState()
    val state =
        when {
            url.isNullOrBlank() -> RemoteImageState.Missing
            painterState is AsyncImagePainter.State.Success -> RemoteImageState.Loaded
            painterState is AsyncImagePainter.State.Error -> RemoteImageState.Failed
            else -> RemoteImageState.Loading
        }
    val unavailable = stringResource(R.string.designsystem_image_unavailable)

    Box(
        modifier =
            modifier
                .background(CurioTheme.extendedColors.imagePlaceholder)
                .then(
                    if (contentDescription == null) {
                        Modifier
                    } else {
                        Modifier.semantics {
                            this.contentDescription = contentDescription
                            role = Role.Image
                            if (state == RemoteImageState.Missing || state == RemoteImageState.Failed) {
                                stateDescription = unavailable
                            }
                        }
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        // Drawn while loading too: Coil resolves the request size from the painter's first draw.
        if (state != RemoteImageState.Missing) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
        state.glyph?.let { glyph ->
            Icon(
                imageVector = glyph,
                contentDescription = null,
                modifier = Modifier.size(RemoteImageDefaults.GlyphSize),
                tint = CurioTheme.extendedColors.onImagePlaceholder,
            )
        }
    }
}

private enum class RemoteImageState(val glyph: ImageVector?) {
    Loading(glyph = null),
    Loaded(glyph = null),
    Failed(glyph = CurioIcons.BrokenImage),
    Missing(glyph = CurioIcons.Image),
}

internal object RemoteImageDefaults {
    val GlyphSize = 32.dp
}
