package com.github.jameshnsears.chance.ui.screens.set.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.plus
import com.github.jameshnsears.chance.ui.screens.set.edit.element.EditElement
import com.github.jameshnsears.chance.ui.screens.set.edit.rule.EditRule
import com.github.jameshnsears.chance.ui.screens.set.edit.set.EditSet
import kotlinx.coroutines.launch

@Composable
fun SetEditDialogContent(
    set: ChanceSet,
    elements: List<Element>,
    images: List<Image>,
    onDismiss: () -> Unit,
    onSave: (ChanceSet, List<Element>, List<Image>) -> Unit,
    onRestoreSet: (String) -> Unit,
    isSaving: Boolean,
    initialTabIndex: Int = 0,
    initialImageUuid: String? = null,
    imageLoader: ImageLoader? = null,
    imageRepository: ImageRepository? = null,
    discardedElementUuids: Set<String> = emptySet(),
) {
    val state = rememberSetsEditState(set, elements, discardedElementUuids)
    LaunchedEffect(discardedElementUuids) {
        if (state.discardedElementUuids != discardedElementUuids) {
            if (discardedElementUuids.isEmpty()) {
                state.restoreDiscardedElements()
            } else {
                state.discardedElementUuids = discardedElementUuids
            }
        }
    }
    val allImages = remember(images, state.newImages.toList()) { images + state.newImages }

    val tabs =
        listOf(
            R.string.set_edit_tab_set,
            R.string.set_edit_tab_element,
            R.string.set_edit_tab_rules,
        )
    val pagerState = rememberPagerState(initialPage = initialTabIndex) { tabs.size }

    val coroutineScope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Scaffold(
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.set_edit_set),
                                style = MaterialTheme.typography.titleLargeEmphasized,
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.set_edit_close),
                                )
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = {
                                    onSave(state.toChanceSet(), state.toElements(), state.newImages)
                                },
                                modifier = Modifier.testTag("set_edit_save_button"),
                                enabled = state.canSave(isSaving),
                            ) {
                                Text(stringResource(R.string.sets_add_save))
                            }
                        },
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                    )
                    SecondaryTabRow(
                        selectedTabIndex = pagerState.currentPage,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEachIndexed { index, titleRes ->
                            Tab(
                                selected = pagerState.currentPage == index,
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                },
                                text = { Text(stringResource(titleRes)) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                pageSpacing = 16.dp,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding.plus(PaddingValues(16.dp)))
                        .consumeWindowInsets(innerPadding)
                        .imePadding(),
            ) { page ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (page) {
                        0 ->
                            EditSet(
                                state = state,
                                modifier = Modifier.fillMaxWidth(),
                            )

                        1 ->
                            EditElement(
                                state = state,
                                images = allImages,
                                modifier = Modifier.fillMaxWidth(),
                                initialImageUuid = initialImageUuid,
                                imageLoader = imageLoader,
                                imageRepository = imageRepository,
                                onImageLoaded = { state.addNewImage(it) },
                            )

                        2 ->
                            EditRule(
                                state = state,
                                onRestoreSet = { onRestoreSet(set.uuid) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                    }
                }
            }
        }
    }
}
