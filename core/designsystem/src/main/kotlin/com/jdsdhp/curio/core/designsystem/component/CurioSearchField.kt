package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * The collection search field. The keyboard shows a search key that calls [onSearch] and hides
 * the keyboard; a clear button appears as soon as there is text.
 *
 * @param placeholder Hint shown while the field is empty.
 * @param interactionSource Hoisted interactions, for callers that observe focus.
 */
@Composable
fun CurioSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = stringResource(R.string.designsystem_search_placeholder),
    interactionSource: MutableInteractionSource? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = CurioTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        textStyle = CurioTheme.typography.bodyLarge,
        placeholder = { Text(text = placeholder) },
        leadingIcon = { Icon(imageVector = CurioIcons.Search, contentDescription = null) },
        trailingIcon =
            if (query.isNotEmpty() && enabled) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = CurioIcons.Clear,
                            contentDescription = stringResource(R.string.designsystem_search_clear),
                        )
                    }
                }
            } else {
                null
            },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(
                onSearch = {
                    onSearch(query)
                    keyboard?.hide()
                },
            ),
        singleLine = true,
        interactionSource = interactionSource,
        shape = CurioTheme.shapes.medium,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest,
                disabledContainerColor = Color.Transparent,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                focusedLeadingIconColor = colors.onSurfaceVariant,
                unfocusedLeadingIconColor = colors.onSurfaceVariant,
                focusedTrailingIconColor = colors.onSurfaceVariant,
                unfocusedTrailingIconColor = colors.onSurfaceVariant,
                focusedPlaceholderColor = colors.onSurfaceVariant,
                unfocusedPlaceholderColor = colors.onSurfaceVariant,
                cursorColor = colors.primary,
            ),
    )
}
