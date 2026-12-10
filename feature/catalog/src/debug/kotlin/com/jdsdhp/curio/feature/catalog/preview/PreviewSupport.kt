package com.jdsdhp.curio.feature.catalog.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import coil3.ColorImage
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.Dimension
import com.jdsdhp.curio.core.domain.model.Maker

/**
 * Wraps a screen preview in [CurioTheme], with every image served by a stand-in so previews and
 * screenshot tests never touch the network. Coil only consults the preview handler in inspection
 * mode, which Android Studio sets and the screenshot tests set explicitly. Debug code only.
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun CatalogPreviewTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides StandInImages) {
        CurioTheme(content = content)
    }
}

/** Every image loads instantly as a flat stand-in for a photographed object. */
@OptIn(ExperimentalCoilApi::class)
private val StandInImages = AsyncImagePreviewHandler { _: ImageLoader, request: ImageRequest ->
    AsyncImagePainter.State.Success(
        painter = ColorPainter(StandInColor),
        result = SuccessResult(image = ColorImage(), request = request),
    )
}

private val StandInColor = Color(0xFF2E3B55)

/** Search results shaped like real collection records, for previews and screenshots. */
internal object PreviewObjects {
    const val QUERY = "dragon"

    /** Matches reported for [QUERY] when only some of them are loaded. */
    const val PAGED_TOTAL = 120

    val results = listOf(
        ArtObjectSummary(
            id = "O94917",
            title = "Dragon robe",
            objectType = "Robe",
            maker = Maker(name = "Unknown maker", role = null),
            date = "1875-1908",
            place = "China",
            thumbnailUrl = "preview://robe",
        ),
        ArtObjectSummary(
            id = "O1281443",
            title = null,
            objectType = "Teapot",
            maker = Maker(name = "Wedgwood", role = "manufacturer"),
            date = "about 1775",
            place = "Staffordshire",
            thumbnailUrl = "preview://teapot",
        ),
        ArtObjectSummary(
            id = "O72592",
            title = "Tea bowl with hare's-fur glaze and a silver rim",
            objectType = "Tea bowl",
            maker = null,
            date = "1127-1279",
            place = "Fujian province",
            thumbnailUrl = null,
        ),
    )

    /** A fully described object, every row filled. */
    val dragonRobe = ArtObjectDetail(
        id = "O94917",
        title = "Dragon robe",
        objectType = "Robe",
        makers = listOf(
            Maker(name = "Unknown maker", role = null),
            Maker(name = "Imperial workshops", role = "workshop"),
        ),
        productionDate = "1862-1874",
        placeOfOrigin = "China",
        materialsAndTechniques = "Silk, embroidered with silk and gold thread",
        dimensions = listOf(
            Dimension(label = "Length", value = "142", unit = "cm"),
            Dimension(label = "Width", value = "190", unit = "cm"),
        ),
        description = "A court robe embroidered with nine dragons among clouds above waves breaking on rocks.",
        categories = listOf("Textiles", "Clothing", "Chinese art"),
        creditLine = "Given by Mrs Example",
        imageUrl = "preview://robe/full",
        collectionPageUrl = "https://collections.vam.ac.uk/item/O94917/",
    )

    /** A sparse record: no title, no image, most rows missing. */
    val sparseTeapot = ArtObjectDetail(
        id = "O1281443",
        title = null,
        objectType = "Teapot",
        makers = emptyList(),
        productionDate = "about 1775",
        placeOfOrigin = null,
        materialsAndTechniques = null,
        dimensions = emptyList(),
        description = null,
        categories = emptyList(),
        creditLine = null,
        imageUrl = null,
        collectionPageUrl = "https://collections.vam.ac.uk/item/O1281443/",
    )
}
