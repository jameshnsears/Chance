package com.github.jameshnsears.chance.ui.screens.set.edit.element

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.RepeatableIconButton
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState
import kotlinx.coroutines.launch

@Composable
fun EditElement(
    state: SetEditState,
    images: List<Image>,
    modifier: Modifier = Modifier,
    initialImageUuid: String? = null,
    imageLoader: ImageLoader? = null,
    imageRepository: ImageRepository? = null,
    onImageLoaded: (Image) -> Unit,
) {
    val totalElements = maxOf(1, state.elementCountInt)
    val initialPage =
        remember(initialImageUuid, state.elementStates, totalElements) {
            if (initialImageUuid != null) {
                state.elementStates
                    .indexOfFirst { it.uuid == initialImageUuid || it.imageUuid == initialImageUuid }
                    .takeIf { it >= 0 } ?: 0
            } else {
                0
            }
        }
    val pagerState = rememberPagerState(initialPage = initialPage) { totalElements }

    val coroutineScope = rememberCoroutineScope()

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
        ) {
            RepeatableIconButton(
                onClick = {
                    if (pagerState.currentPage > 0) {
                        coroutineScope.launch {
                            pagerState.scrollToPage(pagerState.currentPage - 1)
                        }
                    }
                },
                enabled = pagerState.currentPage > 0,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.element_edit_previous),
                    modifier = Modifier.size(32.dp),
                )
            }

            val currentElementIndex = pagerState.currentPage
            Text(
                text = stringResource(R.string.element_edit_counter, currentElementIndex + 1, totalElements),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            RepeatableIconButton(
                onClick = {
                    if (pagerState.currentPage < (totalElements - 1)) {
                        coroutineScope.launch {
                            pagerState.scrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                enabled = pagerState.currentPage < (totalElements - 1),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.element_edit_next),
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Column(
            modifier =
                modifier
                    .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 16.dp,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
            ) { page ->
                val elementState = state.elementStates.getOrNull(page)
                if (elementState != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        EditElementValue(elementState)

                        EditElementImage(
                            images = images,
                            elementState = elementState,
                            imageLoader = imageLoader,
                            imageRepository = imageRepository,
                            onApplyToAll = { state.applyImageToAll(it) },
                            onImageLoaded = onImageLoaded,
                        )

                        EditElementDescription(
                            elementState = elementState,
                            onApplyToAll = { state.applyDescriptionToAll(it) },
                        )
                    }
                }
            }
        }
    }
}
