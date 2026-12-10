package com.jdsdhp.curio.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The handful of icons Curio needs, drawn on a 24 dp grid from Material Symbols path data
 * (Apache License 2.0). Kept in code so the module does not depend on the frozen
 * material-icons artifacts. Icons that point in a reading direction mirror in right-to-left
 * layouts.
 */
object CurioIcons {
    val Search: ImageVector by lazy {
        icon(
            "Search",
            "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 " +
                "5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14" +
                "C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z",
        )
    }

    val SearchOff: ImageVector by lazy {
        icon(
            "SearchOff",
            "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3 6.08,3 3.28,5.64 " +
                "3.03,9h2.02C5.3,6.75 7.18,5 9.5,5 11.99,5 14,7.01 14,9.5S11.99,14 9.5,14c-0.17,0 -0.33,-0.03 " +
                "-0.5,-0.05v2.02c0.17,0.02 0.33,0.03 0.5,0.03 1.61,0 3.09,-0.59 4.23,-1.57L14,14.71v0.79l5,4.99" +
                "L20.49,19l-4.99,-5zM6.47,10.82L4,13.29l-2.47,-2.47 -0.71,0.71L3.29,14 0.82,16.47l0.71,0.71" +
                "L4,14.71l2.47,2.47 0.71,-0.71L4.71,14l2.47,-2.47z",
        )
    }

    val Clear: ImageVector by lazy {
        icon(
            "Clear",
            "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z",
        )
    }

    val ArrowBack: ImageVector by lazy {
        icon(
            "ArrowBack",
            "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z",
            autoMirror = true,
        )
    }

    val Error: ImageVector by lazy {
        icon(
            "Error",
            "M11,15h2v2h-2zM11,7h2v6h-2zM11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12" +
                "S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8z",
        )
    }

    val Offline: ImageVector by lazy {
        icon(
            "Offline",
            "M19.35,10.04C18.67,6.59 15.64,4 12,4c-1.48,0 -2.85,0.43 -4.01,1.17l1.46,1.46C10.21,6.23 11.08,6 " +
                "12,6c3.04,0 5.5,2.46 5.5,5.5v0.5H19c1.66,0 3,1.34 3,3 0,1.13 -0.64,2.11 -1.56,2.62l1.45,1.45" +
                "C23.16,18.16 24,16.68 24,15c0,-2.64 -2.05,-4.78 -4.65,-4.96zM3,5.27l2.75,2.74C2.56,8.15 0,10.77 " +
                "0,14c0,3.31 2.69,6 6,6h11.73l2,2L21,20.73 4.27,4 3,5.27zM7.73,10l8,8H6c-2.21,0 -4,-1.79 -4,-4" +
                "s1.79,-4 4,-4h1.73z",
        )
    }

    val Image: ImageVector by lazy {
        icon(
            "Image",
            "M19,5v14H5V5h14m0,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 " +
                "-0.9,-2 -2,-2zM14.14,11.86l-3,3.87L9,13.14 6,17h12l-3.86,-5.14z",
        )
    }

    val BrokenImage: ImageVector by lazy {
        icon(
            "BrokenImage",
            "M21,5v6.59l-3,-3.01 -4,4.01 -4,-4 -4,4 -3,-3.01L3,5c0,-1.1 0.9,-2 2,-2h14c1.1,0 2,0.9 2,2z" +
                "M18,11.42l3,3.01L21,19c0,1.1 -0.9,2 -2,2L5,21c-1.1,0 -2,-0.9 -2,-2v-6.58l3,2.99 4,-4 4,4 4,-3.99z",
        )
    }

    private fun icon(name: String, pathData: String, autoMirror: Boolean = false): ImageVector = ImageVector
        .Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black))
        .build()
}
