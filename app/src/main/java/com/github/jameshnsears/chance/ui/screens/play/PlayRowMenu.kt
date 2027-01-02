package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R

@Composable
internal fun PlayRowMenu(
    sets: List<Pair<String, String>>,
    playedSetUuids: Set<String>,
    onEditSetRules: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.plays_screen_overflow),
            )
        }

        PlayRowMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            sets = sets,
            playedSetUuids = playedSetUuids,
            onEditSetRules = onEditSetRules,
        )
    }
}

@Composable
internal fun PlayRowMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    sets: List<Pair<String, String>>,
    playedSetUuids: Set<String>,
    onEditSetRules: (String) -> Unit,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        val itemCount = sets.size
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShape(0, 1),
        ) {
            sets.forEachIndexed { index, (setUuid, setTitle) ->
                DropdownMenuItem(
                    modifier = Modifier.testTag("play_row_set_rules_$setUuid"),
                    text = {
                        Text(
                            text = setTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 240.dp),
                        )
                    },
                    onClick = {
                        onDismissRequest()
                        onEditSetRules(setUuid)
                    },
                    shape = MenuDefaults.itemShape(index, itemCount).shape,
                    leadingIcon =
                        if (setUuid in playedSetUuids) {
                            {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier =
                                        Modifier
                                            .size(MenuDefaults.LeadingIconSize)
                                            .testTag("played_set_arrow_$setUuid"),
                                )
                            }
                        } else {
                            null
                        },
                )
            }
        }
    }
}
