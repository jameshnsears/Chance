package com.github.jameshnsears.chance.ui.screens.play

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.util.fisherYatesShuffle
import com.github.jameshnsears.chance.ui.common.LocalChanceImageLoader
import com.github.jameshnsears.chance.ui.common.rememberRepositoryImage
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val playRowSecureRandom = SecureRandom()

@Composable
fun PlayRow(
    collections: PlayRowCollections,
    settings: Settings = Settings(),
    playIndex: Int = 1,
    isLatestPlayRow: Boolean = true,
    isLockablePlayRow: Boolean = isLatestPlayRow,
    onTogglePlayLocked: (String, Int) -> Unit = { _, _ -> },
    onInversePlayLocked: (Map<String, Int>) -> Unit = {},
    imageLoader: ImageLoader? = null,
    resize: Float = 2.0f,
    imageRepository: ImageRepository? = null,
    onEditSetRules: (String) -> Unit = {},
    secureRandom: SecureRandom = playRowSecureRandom,
) {
    val context =
        PlayRowRenderContext(
            plays = collections.plays,
            settings = settings,
            collections = collections,
            displayState =
                rememberPlayRowDisplayState(
                    collections = collections,
                    settings = settings,
                    isLatestPlayRow = isLatestPlayRow,
                    isLockablePlayRow = isLockablePlayRow,
                    secureRandom = secureRandom,
                ),
            isLockablePlayRow = isLockablePlayRow,
            onTogglePlayLocked = onTogglePlayLocked,
            onInversePlayLocked = onInversePlayLocked,
            imageLoader = imageLoader,
            resize = resize,
            imageRepository = imageRepository,
            onEditSetRules = onEditSetRules,
        )

    PlayRowCard(context, playIndex, isLatestPlayRow)
}

@Composable
private fun PlayRowCard(
    context: PlayRowRenderContext,
    playIndex: Int,
    isLatestPlayRow: Boolean,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("play_result_${context.plays.first().uuid}"),
        shape =
            if (isLatestPlayRow) {
                MaterialTheme.shapes.extraLargeIncreased
            } else {
                MaterialTheme.shapes.extraLarge
            },
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (isLatestPlayRow) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
            ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (context.settings.playIndexTime) {
                PlayRowPlayIndexHeader(context, playIndex, isLatestPlayRow)
            }
            if (isLandscape) {
                PlayRowLandscapeContent(context)
            } else {
                PlayRowPortraitContent(context)
            }
        }
    }
}

@Composable
private fun rememberPlayRowDisplayState(
    collections: PlayRowCollections,
    settings: Settings,
    isLatestPlayRow: Boolean,
    isLockablePlayRow: Boolean,
    secureRandom: SecureRandom,
): PlayRowDisplayState {
    val plays = collections.plays
    val elements = collections.elements
    val lockedPlays = collections.lockedPlays
    val (sortedElements, displayedLockedPlayUuids) =
        rememberPlayRowOrdering(
            plays = plays,
            elements = elements,
            lockedPlays = lockedPlays,
            shuffleSets = settings.shuffleSets,
            secureRandom = secureRandom,
        )
    val compositionKeys = remember(sortedElements) { playRowCompositionKeys(sortedElements) }
    val editableSets = remember(sortedElements) { editablePlayRowSets(sortedElements) }
    val menuSets = resolvePlayRowMenuSets(collections.availableSets, editableSets)
    val setsPlayed = resolvePlayedSetUuids(collections.availableSets, collections.playedSetUuids, editableSets)
    val displayIndexByPlayUuid = remember(sortedElements) { playRowDisplayIndices(sortedElements) }
    val hasCollection = hasPlayRowCollection(settings, plays, sortedElements)
    val hasElementDisplaySetting = hasPlayRowElementDisplaySetting(settings)
    val showLockSlots =
        remember(
            sortedElements,
            displayedLockedPlayUuids,
            lockedPlays,
            isLatestPlayRow,
            hasElementDisplaySetting,
        ) {
            shouldShowLockSlots(
                isLatestPlayRow = isLatestPlayRow,
                hasElementDisplaySetting = hasElementDisplaySetting,
                lockedPlays = lockedPlays,
                sortedElements = sortedElements,
                displayedLockedPlayUuids = displayedLockedPlayUuids,
            )
        }
    val canLockElements = canLockPlayRowElements(hasElementDisplaySetting, isLockablePlayRow, sortedElements)
    val hasElementImages = hasPlayRowElementImages(settings, sortedElements)
    return PlayRowDisplayState(
        sortedElements = sortedElements,
        displayedLockedPlayUuids = displayedLockedPlayUuids,
        compositionKeys = compositionKeys,
        menuSets = menuSets,
        setsPlayed = setsPlayed,
        displayIndexByPlayUuid = displayIndexByPlayUuid,
        hasCollection = hasCollection,
        hasElementDisplaySetting = hasElementDisplaySetting,
        showLockSlots = showLockSlots,
        canLockElements = canLockElements,
        hasElementImages = hasElementImages,
        horizontalElementSpacing = playRowHorizontalSpacing(hasElementImages),
        showEditRulesMenu = shouldShowEditRulesMenu(settings, isLatestPlayRow, menuSets),
    )
}

@Composable
private fun rememberPlayRowOrdering(
    plays: List<Play>,
    elements: List<PlayRowElement>,
    lockedPlays: List<LockedPlay>,
    shuffleSets: Boolean,
    secureRandom: SecureRandom,
): Pair<List<PlayRowElement>, Set<String>> {
    val playUuids = remember(plays) { plays.map { it.uuid } }
    val shuffleForPlay = remember(playUuids) { shuffleSets }
    val baseSortedElements =
        remember(elements, shuffleForPlay) {
            sortPlayRowElements(elements, shuffleForPlay, secureRandom)
        }
    var previousInputElements by remember { mutableStateOf<List<PlayRowElement>?>(null) }
    var previousDisplayedElements by remember { mutableStateOf<List<PlayRowElement>?>(null) }
    var previousLockedPlays by remember { mutableStateOf<List<LockedPlay>?>(null) }
    var previousShuffle by remember { mutableStateOf<Boolean?>(null) }
    val result =
        remember(baseSortedElements, lockedPlays) {
            resolvePlayRowOrdering(
                PlayRowOrderInputs(
                    baseSortedElements = baseSortedElements,
                    elements = elements,
                    lockedPlays = lockedPlays,
                    shuffleSets = shuffleSets,
                    previousInputElements = previousInputElements,
                    previousDisplayedElements = previousDisplayedElements,
                    previousLockedPlays = previousLockedPlays,
                    previousShuffle = previousShuffle,
                ),
            )
        }
    SideEffect {
        previousInputElements = elements
        previousDisplayedElements = result.first
        previousLockedPlays = lockedPlays
        previousShuffle = shuffleSets
    }
    return result
}

private fun resolvePlayRowOrdering(inputs: PlayRowOrderInputs): Pair<List<PlayRowElement>, Set<String>> {
    val currentLockedPlayUuids = inputs.lockedPlays.mapTo(mutableSetOf()) { it.playUuid }
    val currentPlayUuids = inputs.baseSortedElements.mapNotNullTo(mutableSetOf()) { it.playUuid }
    val hasLockForUnrenderedPlay = currentLockedPlayUuids.any { it !in currentPlayUuids }
    val carriedLockedPositions =
        if (
            shouldCarryForwardLockedPositions(
                shuffleSets = inputs.shuffleSets,
                elements = inputs.elements,
                previousInputElements = inputs.previousInputElements,
                previousLockedPlays = inputs.previousLockedPlays,
                hasLockForUnrenderedPlay = hasLockForUnrenderedPlay,
            )
        ) {
            carryForwardDisplayedLockedPositions(
                inputs.baseSortedElements,
                inputs.previousInputElements,
                inputs.previousLockedPlays,
                currentLockedPlayUuids,
            )
        } else {
            emptyList()
        }
    val lockAdjustedElements =
        if (inputs.shuffleSets || hasTiedCollectionPlayOrder(inputs.baseSortedElements)) {
            preserveLockedPlayPositions(inputs.baseSortedElements, inputs.lockedPlays + carriedLockedPositions)
        } else {
            inputs.baseSortedElements
        }
    val previousLockedPlayUuids = inputs.previousLockedPlays?.mapTo(mutableSetOf()) { it.playUuid }
    val onlyLocksRemoved =
        previousLockedPlayUuids != null &&
            previousLockedPlayUuids != currentLockedPlayUuids &&
            previousLockedPlayUuids.containsAll(currentLockedPlayUuids)
    val displayedElements =
        if (
            shouldPreserveDisplayedOrder(
                shuffleSets = inputs.shuffleSets,
                onlyLocksRemoved = onlyLocksRemoved,
                elements = inputs.elements,
                previousInputElements = inputs.previousInputElements,
                previousShuffle = inputs.previousShuffle,
            )
        ) {
            preserveDisplayedPlayRowOrder(lockAdjustedElements, inputs.previousDisplayedElements)
        } else {
            lockAdjustedElements
        }
    return displayedElements to (currentLockedPlayUuids + carriedLockedPositions.map { it.playUuid })
}

private fun editablePlayRowSets(sortedElements: List<PlayRowElement>): List<Pair<String, String>> =
    sortedElements
        .mapNotNull { rowElement ->
            val setUuid = rowElement.setUuid
            val setTitle = rowElement.setTitle
            if (setUuid != null && setTitle != null) setUuid to setTitle else null
        }.distinctBy { it.first }

private fun resolvePlayRowMenuSets(
    availableSets: List<ChanceSet>?,
    editableSets: List<Pair<String, String>>,
): List<Pair<String, String>> = availableSets?.map { it.uuid to it.title } ?: editableSets

private fun resolvePlayedSetUuids(
    availableSets: List<ChanceSet>?,
    playedSetUuids: Set<String>,
    editableSets: List<Pair<String, String>>,
): Set<String> =
    if (availableSets == null) {
        playedSetUuids + editableSets.map { it.first }
    } else {
        playedSetUuids
    }

private fun playRowDisplayIndices(sortedElements: List<PlayRowElement>): Map<String, Int> {
    var displayIndex = 0
    return sortedElements
        .mapNotNull { rowElement ->
            val rowElementIndex = displayIndex
            if (rowElement.element != null) displayIndex++
            rowElement.playUuid?.let { it to rowElementIndex }
        }.toMap()
}

private fun hasPlayRowCollection(
    settings: Settings,
    plays: List<Play>,
    sortedElements: List<PlayRowElement>,
): Boolean =
    settings.collectionTitle &&
        plays.any { it.collectionUuid != null } &&
        sortedElements.any { it.collectionTitle != null }

private fun hasPlayRowElementDisplaySetting(settings: Settings): Boolean =
    settings.collectionTitle ||
        settings.setTitle ||
        settings.elementScore ||
        settings.elementSVG ||
        settings.elementDescription ||
        settings.rules

private fun shouldShowLockSlots(
    isLatestPlayRow: Boolean,
    hasElementDisplaySetting: Boolean,
    lockedPlays: List<LockedPlay>,
    sortedElements: List<PlayRowElement>,
    displayedLockedPlayUuids: Set<String>,
): Boolean =
    isLatestPlayRow &&
        hasElementDisplaySetting &&
        (
            // Keep slots stable while replayed plays and their lock IDs update separately.
            lockedPlays.isNotEmpty() ||
                sortedElements.any { rowElement ->
                    rowElement.playUuid != null && rowElement.playUuid in displayedLockedPlayUuids
                }
        )

private fun canLockPlayRowElements(
    hasElementDisplaySetting: Boolean,
    isLockablePlayRow: Boolean,
    sortedElements: List<PlayRowElement>,
): Boolean =
    hasElementDisplaySetting &&
        isLockablePlayRow &&
        sortedElements.count { it.element != null } > 1

private fun hasPlayRowElementImages(
    settings: Settings,
    sortedElements: List<PlayRowElement>,
): Boolean = settings.elementSVG && sortedElements.any { it.image != null }

private fun playRowHorizontalSpacing(hasElementImages: Boolean): Dp = if (hasElementImages) 8.dp else 24.dp

private fun shouldShowEditRulesMenu(
    settings: Settings,
    isLatestPlayRow: Boolean,
    menuSets: List<Pair<String, String>>,
): Boolean = settings.total && isLatestPlayRow && menuSets.isNotEmpty()

@Composable
private fun PlayRowPlayIndexHeader(
    context: PlayRowRenderContext,
    playIndex: Int,
    isLatestPlayRow: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$playIndex: ${epochFormatter.format(Instant.ofEpochMilli(context.plays.first().epoch))}",
            style =
                if (isLatestPlayRow) {
                    MaterialTheme.typography.titleMediumEmphasized
                } else {
                    MaterialTheme.typography.titleSmall
                },
            color =
                if (isLatestPlayRow) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier =
                Modifier
                    .weight(1f)
                    .padding(bottom = 6.dp),
        )

        if (context.displayState.showEditRulesMenu) {
            PlayRowMenu(
                sets = context.displayState.menuSets,
                playedSetUuids = context.displayState.setsPlayed,
                onEditSetRules = context.onEditSetRules,
            )
        }
    }
}

@Composable
private fun PlayRowLandscapeContent(context: PlayRowRenderContext) {
    val displayState = context.displayState
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (context.settings.total) {
            PlayRowScore(context.plays)
        }

        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(displayState.horizontalElementSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(
                displayState.sortedElements,
                key = { index, _ -> displayState.compositionKeys[index] },
            ) { index, rowElement ->
                if (rowElement.element != null) {
                    PlayRowElementCell(rowElement, index, context)
                }
            }
            if (!context.settings.playIndexTime && displayState.showEditRulesMenu) {
                item {
                    PlayRowMenu(
                        sets = displayState.menuSets,
                        playedSetUuids = displayState.setsPlayed,
                        onEditSetRules = context.onEditSetRules,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayRowPortraitContent(context: PlayRowRenderContext) {
    val displayState = context.displayState
    if (context.settings.total || (!context.settings.playIndexTime && displayState.showEditRulesMenu)) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
        ) {
            if (context.settings.total) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayRowScore(context.plays)
                }
            }
            if (!context.settings.playIndexTime && displayState.showEditRulesMenu) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    PlayRowMenu(
                        sets = displayState.menuSets,
                        playedSetUuids = displayState.setsPlayed,
                        onEditSetRules = context.onEditSetRules,
                    )
                }
            }
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            Arrangement.spacedBy(
                if (displayState.hasElementImages) 0.dp else 24.dp,
                Alignment.CenterHorizontally,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        displayState.sortedElements.forEachIndexed { index, rowElement ->
            key(displayState.compositionKeys[index]) {
                if (rowElement.element != null) {
                    PlayRowElementCell(rowElement, index, context)
                }
            }
        }
    }
}

@Composable
private fun PlayRowElementCell(
    rowElement: PlayRowElement,
    index: Int,
    context: PlayRowRenderContext,
) {
    val element = rowElement.element ?: return
    val displayState = context.displayState
    val isLocked =
        displayState.hasElementDisplaySetting &&
            rowElement.playUuid != null &&
            rowElement.playUuid in displayState.displayedLockedPlayUuids
    Column(
        modifier =
            Modifier.playRowElementClick(
                rowElement,
                isLocked,
                context.isLockablePlayRow,
                displayState.canLockElements,
                rowElement.setUuid in context.collections.nonLockableSetUuids,
                rowElement.playUuid?.let(displayState.displayIndexByPlayUuid::get) ?: index,
                context.onTogglePlayLocked,
                displayState.displayIndexByPlayUuid,
                context.onInversePlayLocked,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PlayRowTitles(
            context.settings,
            rowElement.withCollectionTitlePlaceholder(displayState.hasCollection),
            displayState.hasCollection,
        )
        PlayRowElementValue(
            element,
            context.settings,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
        ) {
            PlayRowElementImage(
                rowElement.image,
                element,
                context.settings,
                context.imageLoader,
                context.resize,
                context.imageRepository,
            )
        }
        PlayRowElementDescription(element, context.settings)
        if (context.settings.rules) {
            PlayRowElementIndicators(rowElement)
        }
        if (displayState.showLockSlots) {
            PlayRowElementLock(rowElement, isLocked)
        }
    }
}

@Immutable
private data class PlayRowDisplayState(
    val sortedElements: List<PlayRowElement>,
    val displayedLockedPlayUuids: Set<String>,
    val compositionKeys: List<String>,
    val menuSets: List<Pair<String, String>>,
    val setsPlayed: Set<String>,
    val displayIndexByPlayUuid: Map<String, Int>,
    val hasCollection: Boolean,
    val hasElementDisplaySetting: Boolean,
    val showLockSlots: Boolean,
    val canLockElements: Boolean,
    val hasElementImages: Boolean,
    val horizontalElementSpacing: Dp,
    val showEditRulesMenu: Boolean,
)

private data class PlayRowOrderInputs(
    val baseSortedElements: List<PlayRowElement>,
    val elements: List<PlayRowElement>,
    val lockedPlays: List<LockedPlay>,
    val shuffleSets: Boolean,
    val previousInputElements: List<PlayRowElement>?,
    val previousDisplayedElements: List<PlayRowElement>?,
    val previousLockedPlays: List<LockedPlay>?,
    val previousShuffle: Boolean?,
)

private data class PlayRowRenderContext(
    val plays: List<Play>,
    val settings: Settings,
    val collections: PlayRowCollections,
    val displayState: PlayRowDisplayState,
    val isLockablePlayRow: Boolean,
    val onTogglePlayLocked: (String, Int) -> Unit,
    val onInversePlayLocked: (Map<String, Int>) -> Unit,
    val imageLoader: ImageLoader?,
    val resize: Float,
    val imageRepository: ImageRepository?,
    val onEditSetRules: (String) -> Unit,
)

@Composable
fun PlayRow(
    play: Play,
    element: Element? = null,
    image: Image? = null,
    plays: List<Play> = listOf(play),
    elements: List<PlayRowElement> = createDefaultPlayRowElements(play, element, image, plays),
    availableSets: List<ChanceSet>? = null,
    playedSetUuids: Set<String> = emptySet(),
    settings: Settings = Settings(),
    playIndex: Int = 1,
    lockedPlays: List<LockedPlay> = emptyList(),
    isLatestPlayRow: Boolean = true,
    isLockablePlayRow: Boolean = isLatestPlayRow,
    nonLockableSetUuids: Set<String> = emptySet(),
    onTogglePlayLocked: (String, Int) -> Unit = { _, _ -> },
    onInversePlayLocked: (Map<String, Int>) -> Unit = {},
    imageLoader: ImageLoader? = null,
    resize: Float = 2.0f,
    imageRepository: ImageRepository? = null,
    onEditSetRules: (String) -> Unit = {},
    secureRandom: SecureRandom = playRowSecureRandom,
) {
    PlayRow(
        collections =
            PlayRowCollections(
                plays = plays,
                elements = elements,
                availableSets = availableSets,
                playedSetUuids = playedSetUuids,
                lockedPlays = lockedPlays,
                nonLockableSetUuids = nonLockableSetUuids,
            ),
        settings = settings,
        playIndex = playIndex,
        isLatestPlayRow = isLatestPlayRow,
        isLockablePlayRow = isLockablePlayRow,
        onTogglePlayLocked = onTogglePlayLocked,
        onInversePlayLocked = onInversePlayLocked,
        imageLoader = imageLoader,
        resize = resize,
        imageRepository = imageRepository,
        onEditSetRules = onEditSetRules,
        secureRandom = secureRandom,
    )
}

@Composable
private fun PlayRowMenu(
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

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
        ) {
            sets.forEach { (setUuid, setTitle) ->
                DropdownMenuItem(
                    modifier = Modifier.testTag("play_row_set_rules_$setUuid"),
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (setUuid in playedSetUuids) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier =
                                        Modifier
                                            .size(24.dp)
                                            .testTag("played_set_arrow_$setUuid"),
                                )
                            }
                            Text(
                                text = setTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 240.dp),
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onEditSetRules(setUuid)
                    },
                )
            }
        }
    }
}

@Composable
private fun PlayRowElementLock(
    rowElement: PlayRowElement,
    isLocked: Boolean,
) {
    Box(
        modifier =
            Modifier
                .size(20.dp)
                .testTag("play_row_lock_slot"),
        contentAlignment = Alignment.Center,
    ) {
        if (rowElement.playUuid != null && isLocked) {
            Icon(
                painter = painterResource(R.drawable.play_lock),
                contentDescription = stringResource(R.string.plays_locked_status),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Modifier.playRowElementClick(
    rowElement: PlayRowElement,
    isLocked: Boolean,
    isLockablePlayRow: Boolean,
    canLockElements: Boolean,
    isSetDecommissioned: Boolean,
    displayIndex: Int,
    onTogglePlayLocked: (String, Int) -> Unit,
    displayIndexByPlayUuid: Map<String, Int>,
    onInversePlayLocked: (Map<String, Int>) -> Unit,
): Modifier {
    val playUuid = rowElement.playUuid
    val canToggleLock =
        isLockablePlayRow &&
            !isSetDecommissioned &&
            (isLocked || canLockElements)
    if (playUuid == null || !canToggleLock) {
        return this
    }

    val contentDescription =
        stringResource(if (isLocked) R.string.plays_unlock_play else R.string.plays_lock_play)
    val currentOnTogglePlayLocked = rememberUpdatedState(onTogglePlayLocked)
    val currentOnInversePlayLocked = rememberUpdatedState(onInversePlayLocked)
    return pointerInput(playUuid, displayIndex) {
        detectTapGestures(
            onTap = { currentOnTogglePlayLocked.value(playUuid, displayIndex) },
            onLongPress = { currentOnInversePlayLocked.value(displayIndexByPlayUuid) },
        )
    }.semantics {
        this.contentDescription = contentDescription
        role = Role.Button
        onClick {
            onTogglePlayLocked(playUuid, displayIndex)
            true
        }
        onLongClick {
            onInversePlayLocked(displayIndexByPlayUuid)
            true
        }
    }
}

@Composable
private fun PlayRowScore(plays: List<Play>) {
    val score = plays.sumOf { it.score.toLong() }
    val scoreText = score.toString()
    val motionScheme = MaterialTheme.motionScheme
    var textSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val targetDiameter =
        with(density) {
            maxOf(44.dp, maxOf(textSize.width.toDp(), textSize.height.toDp()) + 16.dp)
        }
    val diameter by animateDpAsState(
        targetValue = targetDiameter,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "playRowScoreDiameter",
    )
    val scale = remember { Animatable(1f) }
    var previousScore by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(score) {
        if (previousScore != null) {
            scale.snapTo(SCORE_PULSE_START_SCALE)
            scale.animateTo(SCORE_PULSE_PEAK_SCALE, animationSpec = motionScheme.defaultSpatialSpec())
            scale.animateTo(1f, animationSpec = motionScheme.slowSpatialSpec())
        }
        previousScore = score
    }

    Layout(
        content = {
            Text(
                text = scoreText,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                onTextLayout = { layoutResult ->
                    if (textSize != layoutResult.size) textSize = layoutResult.size
                },
            )
        },
        modifier =
            Modifier
                .size(diameter)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .testTag("play-row-score")
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
    ) { measurables, constraints ->
        val text = measurables.single().measure(Constraints())
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        layout(width, height) {
            text.placeRelative((width - text.width) / 2, (height - text.height) / 2)
        }
    }
}

@Composable
private fun PlayRowElementValue(
    element: Element,
    settings: Settings,
) {
    if (settings.elementScore) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier =
                Modifier
                    .height(20.dp)
                    .padding(start = 8.dp, end = 8.dp),
        ) {
            Text(
                text = element.value.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (element.value != element.valueOverride) {
                Icon(
                    painter = painterResource(R.drawable.element_value_override),
                    contentDescription = stringResource(R.string.element_value_overridden),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = element.valueOverride.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun PlayRowElementIndicators(rowElement: PlayRowElement) {
    if (!rowElement.isDiscarded && rowElement.scoreAdjustment == 0 && !rowElement.isExplosion) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.height(20.dp),
    ) {
        if (rowElement.isDiscarded) {
            Icon(
                painter = painterResource(R.drawable.rule_discard),
                contentDescription = stringResource(R.string.set_edit_rules_discard),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (rowElement.scoreAdjustment != 0) {
            Icon(
                painter = painterResource(R.drawable.rule_score_modifier),
                contentDescription = stringResource(R.string.set_edit_rules_modify_score_value),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text =
                    if (rowElement.scoreAdjustment > 0) {
                        "+${rowElement.scoreAdjustment}"
                    } else {
                        rowElement.scoreAdjustment.toString()
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (rowElement.isExplosion) {
            Icon(
                painter = painterResource(R.drawable.rule_explode),
                contentDescription = stringResource(R.string.set_edit_rules_explosions),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlayRowElementImage(
    image: Image?,
    element: Element,
    settings: Settings,
    imageLoader: ImageLoader?,
    resize: Float,
    imageRepository: ImageRepository?,
) {
    if (settings.elementSVG) {
        val context = LocalPlatformContext.current
        val localImageLoader = LocalChanceImageLoader.current
        val isInspectionMode = LocalInspectionMode.current
        val displayImage = rememberRepositoryImage(image, imageRepository)
        val model =
            remember(image?.uuid, displayImage?.uuid, displayImage?.svg, context, isInspectionMode) {
                (displayImage ?: image)?.let { img ->
                    ImageRequest
                        .Builder(context)
                        .data(
                            if (isInspectionMode) {
                                R.drawable.image_smile
                            } else {
                                img.bytes
                            },
                        ).apply {
                            if (!isInspectionMode) {
                                memoryCacheKey("${img.uuid}_${img.svg?.hashCode()}")
                            }
                        }.build()
                }
            }

        val imageSize = 128.dp * (resize / 2f)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription =
                    if (settings.elementDescription && !element.description.isNullOrBlank()) {
                        null
                    } else {
                        stringResource(R.string.element_image_for_value, element.value)
                    },
                contentScale = ContentScale.Fit,
                imageLoader = imageLoader ?: localImageLoader,
                modifier =
                    Modifier
                        .size(imageSize)
                        .padding(start = 6.dp, end = 6.dp),
            )
        } else if (image != null) {
            Box(modifier = Modifier.size(imageSize))
        }
    }
}

@Composable
private fun PlayRowElementDescription(
    element: Element,
    settings: Settings,
) {
    if (settings.elementDescription && !element.description.isNullOrBlank()) {
        Text(
            text = element.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
        )
    }
}

private fun PlayRowElement.withCollectionTitlePlaceholder(hasCollection: Boolean): PlayRowElement =
    if (hasCollection && collectionTitle == null) {
        copy(collectionTitle = " ")
    } else {
        this
    }

@Composable
private fun PlayRowTitles(
    settings: Settings,
    element: PlayRowElement,
    hasCollection: Boolean,
) {
    if (hasCollection && element.collectionTitle != null) {
        Text(
            text = element.collectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
        )
    }

    if (settings.setTitle && element.setTitle != null) {
        Text(
            text = element.setTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
        )
    }
}

private val playRowSetComparator =
    compareBy<PlayRowElement>(
        { it.setDisplayIndex },
        { it.setUuid ?: it.setTitle ?: it.element?.uuid ?: it.playUuid.orEmpty() },
    )

private val playRowElementComparator =
    playRowSetComparator
        .thenBy { it.turnIndex }
        .thenBy { it.explodeIndex }

private val playRowElementSetKey: (PlayRowElement) -> String =
    { it.setUuid ?: it.setTitle ?: it.element?.uuid ?: it.playUuid.orEmpty() }

private data class PlayRowOrderingKey(
    val setDisplayIndex: Int,
    val setKey: String,
    val turnIndex: Int,
    val explodeIndex: Int,
)

private fun hasTiedCollectionPlayOrder(elements: List<PlayRowElement>): Boolean =
    elements
        .groupBy { element ->
            PlayRowOrderingKey(
                setDisplayIndex = element.setDisplayIndex,
                setKey = element.setUuid ?: element.setTitle ?: element.element?.uuid ?: element.playUuid.orEmpty(),
                turnIndex = element.turnIndex,
                explodeIndex = element.explodeIndex,
            )
        }.values
        .any { tiedElements -> tiedElements.size > 1 && tiedElements.any { it.collectionUuid != null } }

internal fun sortPlayRowElements(
    elements: List<PlayRowElement>,
    shuffle: Boolean,
    secureRandom: SecureRandom = playRowSecureRandom,
): List<PlayRowElement> {
    val groupedSets =
        elements
            .groupBy(playRowElementSetKey)
            .values
            .map { setElements -> setElements.sortedWith(playRowElementComparator) }
    val setComparator =
        Comparator<List<PlayRowElement>> { first, second ->
            playRowSetComparator.compare(first.first(), second.first())
        }

    if (shuffle) {
        return fisherYatesShuffle(groupedSets.sortedWith(setComparator), secureRandom).flatten()
    }

    return elements.sortedWith(playRowElementComparator)
}

internal fun preserveLockedPlayPositions(
    sortedElements: List<PlayRowElement>,
    lockedPlays: List<LockedPlay>,
): List<PlayRowElement> {
    val displayedElementIndices = sortedElements.indices.filter { sortedElements[it].element != null }
    val lockedElementsByIndex =
        lockedPlays
            .mapNotNull { lockedPlay ->
                val displayIndex = lockedPlay.displayIndex
                val sortedIndex = displayIndex?.let(displayedElementIndices::getOrNull)
                val element =
                    sortedElements.firstOrNull { it.playUuid == lockedPlay.playUuid }
                if (sortedIndex != null && element != null) {
                    sortedIndex to element
                } else {
                    null
                }
            }.toMap()
    if (lockedElementsByIndex.isEmpty()) return sortedElements

    val lockedUuids = lockedElementsByIndex.values.mapTo(mutableSetOf()) { it.playUuid }
    val unlockedElements = sortedElements.filterNot { it.playUuid in lockedUuids }.iterator()
    return sortedElements.indices.map { index ->
        lockedElementsByIndex[index] ?: unlockedElements.next()
    }
}

internal fun preserveDisplayedPlayRowOrder(
    sortedElements: List<PlayRowElement>,
    previousDisplayedElements: List<PlayRowElement>?,
): List<PlayRowElement> {
    if (previousDisplayedElements == null) return sortedElements

    val elementsByPlayUuid =
        sortedElements
            .mapNotNull { element -> element.playUuid?.let { it to element } }
            .toMap()
    val previousPlayUuids = previousDisplayedElements.mapNotNull { it.playUuid }
    return if (
        canRestoreDisplayedOrder(
            sortedElements = sortedElements,
            previousDisplayedElements = previousDisplayedElements,
            elementsByPlayUuid = elementsByPlayUuid,
            previousPlayUuids = previousPlayUuids,
        )
    ) {
        previousPlayUuids.map(elementsByPlayUuid::getValue)
    } else {
        sortedElements
    }
}

private fun canRestoreDisplayedOrder(
    sortedElements: List<PlayRowElement>,
    previousDisplayedElements: List<PlayRowElement>,
    elementsByPlayUuid: Map<String, PlayRowElement>,
    previousPlayUuids: List<String>,
): Boolean {
    val everyCurrentElementHasPlayUuid = elementsByPlayUuid.size == sortedElements.size
    val everyPreviousElementHasPlayUuid = previousPlayUuids.size == previousDisplayedElements.size
    val sameElementCount = previousPlayUuids.size == sortedElements.size
    val samePlayUuids = previousPlayUuids.toSet() == elementsByPlayUuid.keys
    return everyCurrentElementHasPlayUuid &&
        everyPreviousElementHasPlayUuid &&
        sameElementCount &&
        samePlayUuids
}

private fun shouldCarryForwardLockedPositions(
    shuffleSets: Boolean,
    elements: List<PlayRowElement>,
    previousInputElements: List<PlayRowElement>?,
    previousLockedPlays: List<LockedPlay>?,
    hasLockForUnrenderedPlay: Boolean,
): Boolean {
    val hasNewInput = elements != previousInputElements
    val hadUnrenderedLock = previousLockedPlays != null && hasLockForUnrenderedPlay
    return shuffleSets && (hasNewInput || hadUnrenderedLock)
}

private fun shouldPreserveDisplayedOrder(
    shuffleSets: Boolean,
    onlyLocksRemoved: Boolean,
    elements: List<PlayRowElement>,
    previousInputElements: List<PlayRowElement>?,
    previousShuffle: Boolean?,
): Boolean {
    val selectionUnchanged = shuffleSets && onlyLocksRemoved
    val sameInput = elements == previousInputElements
    val sameShuffle = shuffleSets == previousShuffle
    return selectionUnchanged && sameInput && sameShuffle
}

internal fun carryForwardDisplayedLockedPositions(
    currentElements: List<PlayRowElement>,
    previousElements: List<PlayRowElement>?,
    previousLockedPlays: List<LockedPlay>?,
    currentLockedPlayUuids: Set<String>,
): List<LockedPlay> {
    if (previousElements == null || previousLockedPlays.isNullOrEmpty()) return emptyList()

    val reservedPlayUuids = currentLockedPlayUuids.toMutableSet()
    return previousLockedPlays.mapNotNull { previousLock ->
        val lockMatchesCurrentElement = currentElements.any { it.playUuid == previousLock.playUuid }
        val previousElement = previousElements.firstOrNull { it.playUuid == previousLock.playUuid } ?: return@mapNotNull null
        if (
            shouldSkipCarriedLock(
                previousLock = previousLock,
                previousElement = previousElement,
                currentElements = currentElements,
                currentLockedPlayUuids = currentLockedPlayUuids,
                lockMatchesCurrentElement = lockMatchesCurrentElement,
            )
        ) {
            return@mapNotNull null
        }
        val currentElement =
            currentElements.firstOrNull { element ->
                val playUuid = element.playUuid
                playUuid != null &&
                    playUuid !in reservedPlayUuids &&
                    element.matchesReplayPosition(previousElement)
            } ?: return@mapNotNull null
        val playUuid = currentElement.playUuid ?: return@mapNotNull null
        reservedPlayUuids.add(playUuid)
        LockedPlay(playUuid, previousLock.displayIndex)
    }
}

private fun shouldSkipCarriedLock(
    previousLock: LockedPlay,
    previousElement: PlayRowElement,
    currentElements: List<PlayRowElement>,
    currentLockedPlayUuids: Set<String>,
    lockMatchesCurrentElement: Boolean,
): Boolean {
    val hasNoDisplayedPosition = previousLock.displayIndex == null
    val lockStillMatchesCurrentElement =
        previousLock.playUuid in currentLockedPlayUuids && lockMatchesCurrentElement
    val lockedElementStillOccupiesReplayPosition =
        currentElements.any { element ->
            element.playUuid in currentLockedPlayUuids &&
                element.matchesReplayPosition(previousElement)
        }
    return hasNoDisplayedPosition ||
        lockStillMatchesCurrentElement ||
        lockedElementStillOccupiesReplayPosition
}

private fun PlayRowElement.matchesReplayPosition(other: PlayRowElement): Boolean {
    val elementUuid = element?.uuid ?: return false
    return elementUuid == other.element?.uuid &&
        collectionUuid == other.collectionUuid &&
        turnIndex == other.turnIndex &&
        explodeIndex == other.explodeIndex
}

internal fun PlayRowElement.compositionKey(index: Int): String =
    element?.let { "element:${it.uuid}:${collectionUuid.orEmpty()}:$turnIndex:$explodeIndex" }
        ?: playUuid?.let { "play:$it" }
        ?: "index:$index"

internal fun playRowCompositionKeys(elements: List<PlayRowElement>): List<String> {
    val baseKeys = elements.mapIndexed { index, element -> element.compositionKey(index) }
    val keyCounts = baseKeys.groupingBy { it }.eachCount()
    return baseKeys.mapIndexed { index, key ->
        if (keyCounts.getValue(key) == 1) {
            key
        } else {
            "$key:${elements[index].playUuid?.let { "play:$it" } ?: "index:$index"}"
        }
    }
}

@Immutable
data class PlayRowElement(
    val element: Element?,
    val image: Image?,
    val scoreAdjustment: Int = 0,
    val score: Int = (element?.valueOverride ?: 0) + scoreAdjustment,
    val explodeIndex: Int = 0,
    val isExplosion: Boolean = false,
    val turnIndex: Int = 0,
    val setUuid: String? = element?.setUuid,
    val collectionUuid: String? = null,
    val setTitle: String? = null,
    val collectionTitle: String? = null,
    val setDisplayIndex: Int = 0,
    val collectionDisplayIndex: Int = 0,
    val isDiscarded: Boolean = false,
    val playUuid: String? = null,
)

@Immutable
data class PlayRowCollections(
    val plays: List<Play>,
    val elements: List<PlayRowElement>,
    val availableSets: List<ChanceSet>? = null,
    val playedSetUuids: Set<String> = emptySet(),
    val lockedPlays: List<LockedPlay> = emptyList(),
    val nonLockableSetUuids: Set<String> = emptySet(),
)

private fun createDefaultPlayRowElements(
    play: Play,
    element: Element?,
    image: Image?,
    plays: List<Play>,
): List<PlayRowElement> =
    if (plays.size > 1) {
        plays.map { p ->
            PlayRowElement(
                element = element,
                image = image,
                scoreAdjustment = p.scoreAdjustment,
                score = p.score,
                explodeIndex = p.explodeIndex,
                isExplosion = p.explodeIndex > 0,
                isDiscarded = p.isDiscarded,
                turnIndex = p.turnIndex,
                setUuid = element?.setUuid,
                collectionUuid = p.collectionUuid,
            )
        }
    } else {
        listOf(
            PlayRowElement(
                element = element,
                image = image,
                scoreAdjustment = play.scoreAdjustment,
                score = play.score,
                explodeIndex = play.explodeIndex,
                isExplosion = play.explodeIndex > 0,
                isDiscarded = play.isDiscarded,
                turnIndex = play.turnIndex,
                setUuid = element?.setUuid,
                collectionUuid = play.collectionUuid,
            ),
        )
    }

val epochFormatter: DateTimeFormatter =
    DateTimeFormatter
        .ofPattern("EEEE, ww - HH:mm:ss.SS")
        .withZone(ZoneOffset.UTC)

private const val SCORE_PULSE_START_SCALE = 0.62f
private const val SCORE_PULSE_PEAK_SCALE = 1.16f
