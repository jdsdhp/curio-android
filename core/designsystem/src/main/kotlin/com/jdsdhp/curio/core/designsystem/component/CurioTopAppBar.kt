package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * The top app bar of every Curio screen. Its title is the screen's first heading; the back button
 * appears only when [onBack] is given and mirrors in right-to-left layouts.
 */
@Composable
fun CurioTopAppBar(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    val colors = CurioTheme.colorScheme
    TopAppBar(
        title = {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = CurioIcons.ArrowBack,
                        contentDescription = stringResource(R.string.designsystem_navigate_back),
                    )
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = colors.background,
                scrolledContainerColor = colors.surfaceContainer,
                navigationIconContentColor = colors.onSurface,
                titleContentColor = colors.onSurface,
                actionIconContentColor = colors.onSurfaceVariant,
            ),
    )
}
