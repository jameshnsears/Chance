package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R

@Composable
internal fun CollectionRowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onClone: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShape(0, 1),
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.collections_screen_clone)) },
                onClick = {
                    onDismissRequest()
                    onClone()
                },
                shape = MenuDefaults.itemShape(0, 2).shape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                    )
                },
            )

            DropdownMenuItem(
                text = { Text(stringResource(R.string.collections_screen_delete)) },
                onClick = {
                    onDismissRequest()
                    onDeleteRequest()
                },
                shape = MenuDefaults.itemShape(1, 2).shape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                    )
                },
                colors =
                    MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error,
                    ),
            )
        }
    }
}
