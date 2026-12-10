package com.jdsdhp.curio.core.designsystem.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import coil3.ColorImage
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme
import java.io.IOException

/** Image URLs understood by [PreviewImageHandler]. None of them touch the network. */
internal object PreviewImages {
    const val LANDSCAPE = "preview://artwork/landscape"
    const val PORTRAIT = "preview://artwork/portrait"
    const val LOADING = "preview://loading"
    const val ERROR = "preview://error"
}

/**
 * Wraps a preview in [CurioTheme] on the background color, with images served by
 * [PreviewImageHandler]. Coil only consults the handler in inspection mode, which Android
 * Studio previews set and screenshot tests set explicitly. The preview handler API is still
 * experimental in Coil; it is used here only, in debug code that never ships.
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun CurioPreviewSurface(padded: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides PreviewImageHandler) {
        CurioTheme {
            Surface(color = CurioTheme.colorScheme.background) {
                Box(modifier = if (padded) Modifier.padding(CurioTheme.spacing.m) else Modifier) {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalCoilApi::class)
internal val PreviewImageHandler =
    object : AsyncImagePreviewHandler {
        override suspend fun handle(imageLoader: ImageLoader, request: ImageRequest): AsyncImagePainter.State =
            when (val data = request.data) {
                PreviewImages.LOADING -> AsyncImagePainter.State.Loading(painter = null)

                PreviewImages.LANDSCAPE, PreviewImages.PORTRAIT ->
                    AsyncImagePainter.State.Success(
                        painter = ArtworkPainter(portrait = data == PreviewImages.PORTRAIT),
                        result = SuccessResult(image = ColorImage(), request = request),
                    )

                // Anything else fails, as a request without data does in Coil.
                else ->
                    AsyncImagePainter.State.Error(
                        painter = null,
                        result = ErrorResult(image = null, request = request, throwable = IOException("Preview")),
                    )
            }
    }

/** A stand-in for a photographed object: a gilded roundel on a striped silk ground. */
internal class ArtworkPainter(portrait: Boolean) : Painter() {
    override val intrinsicSize: Size = if (portrait) Size(300f, 400f) else Size(400f, 300f)

    override fun DrawScope.onDraw() {
        drawRect(Brush.verticalGradient(listOf(Silk, SilkShadow)))
        val stripe = size.width / STRIPES
        repeat(STRIPES) { index ->
            if (index % 2 == 0) {
                drawRect(
                    color = Thread,
                    topLeft = Offset(index * stripe, 0f),
                    size = Size(stripe / 3, size.height),
                )
            }
        }
        val radius = size.minDimension * 0.28f
        drawCircle(color = Gold, radius = radius, center = center)
        drawCircle(color = Oxblood, radius = radius * 0.62f, center = center)
    }

    private companion object {
        const val STRIPES = 12
        val Silk = Color(0xFF2E3B55)
        val SilkShadow = Color(0xFF1B2335)
        val Thread = Color(0xFF3E4C6B)
        val Gold = Color(0xFFC9A44C)
        val Oxblood = Color(0xFF8A2B1F)
    }
}
