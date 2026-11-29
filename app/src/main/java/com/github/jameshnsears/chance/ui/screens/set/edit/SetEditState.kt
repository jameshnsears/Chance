package com.github.jameshnsears.chance.ui.screens.set.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import java.util.UUID

@Composable
fun rememberSetsEditState(
    set: ChanceSet,
    elements: List<Element>,
    discardedElementUuids: Set<String> = emptySet(),
): SetEditState =
    remember(set, elements) {
        SetEditState(set, elements, discardedElementUuids)
    }

class ElementEditState(
    val uuid: String,
    val value: Int,
    initialValueOverride: String,
    initialDescription: String,
    initialImageUuid: String,
) {
    var valueOverride by mutableStateOf(initialValueOverride)
    var valueOverrideTouched by mutableStateOf(false)
    var description by mutableStateOf(initialDescription)
    var imageUuid by mutableStateOf(initialImageUuid)
    var useDescriptionForAll by mutableStateOf(false)
    var useImageForAll by mutableStateOf(false)
}

class SetEditState(
    val set: ChanceSet,
    val initialElements: List<Element> = emptyList(),
    discardedElementUuids: Set<String> = emptySet(),
) {
    var discardedElementUuids by mutableStateOf(discardedElementUuids)

    private val initialElementScoreValues =
        if (initialElements.isEmpty()) {
            (1..maxOf(1, set.turns)).toSet()
        } else {
            initialElements.map { it.valueOverride }.toSet()
        }

    var title by mutableStateOf(set.title)
    var titleTouched by mutableStateOf(false)
    private var turnsBeforeDecommission: Int? =
        set.turnsBeforeDecommission.takeIf { it > 0 } ?: set.turns.takeIf { it > 0 }

    private var discardState = mutableStateOf(set.discard)
    var discard: Boolean
        get() = discardState.value
        set(value) {
            if (value && !recycleState.value) rememberTurnsBeforeDecommission()
            discardState.value = value
        }
    private var recycleState = mutableStateOf(set.recycle)
    var recycle: Boolean
        get() = recycleState.value
        set(value) {
            if (discardState.value && !value) rememberTurnsBeforeDecommission()
            recycleState.value = value
        }

    val availableElementCount: Int
        get() {
            if (initialElements.isEmpty()) return set.turns
            if (!discard) return initialElements.size
            val availableCount = initialElements.count { it.uuid !in discardedElementUuids }
            return if (availableCount == 0 && recycle) initialElements.size else availableCount
        }
    val isSetDecommissioned
        get() =
            discard &&
                !recycle &&
                initialElements.isNotEmpty() &&
                availableElementCount == 0
    val turnsWhenRestored
        get() = (turnsBeforeDecommission ?: availableElementCount).coerceAtLeast(1)
    private var turnsState = mutableStateOf(if (isSetDecommissioned) "0" else set.turns.toString())
    var turns: String
        get() = turnsState.value
        set(value) {
            value.toIntOrNull()?.takeIf { it > 0 }?.let { turnsBeforeDecommission = it }
            turnsState.value = value
        }
    val turnsInt get() = turns.toIntOrNull() ?: 0
    val isTurnsValid
        get() =
            if (isSetDecommissioned) {
                turnsInt == 0
            } else {
                turnsInt in AppConfig.MIN_SET_TURNS..availableElementCount
            }

    private val initialElementCount =
        if (initialElements.isNotEmpty()) {
            initialElements.size.toString()
        } else {
            set.turns.toString()
        }

    private var _elementCount by mutableStateOf(initialElementCount)
    var elementCount: String
        get() = _elementCount
        set(value) {
            _elementCount = value
            ensureElementStatesSize()
        }

    val elementCountInt get() = elementCount.toIntOrNull() ?: 0
    val isElementCountValid get() = elementCountInt in AppConfig.MIN_SET_ELEMENT_COUNT..AppConfig.MAX_SET_ELEMENT_COUNT

    var explode by mutableStateOf(set.explode)
    var explodeWhen by mutableStateOf(set.explodeWhen ?: "=")
    var explodeValue by
        mutableStateOf(
            set.explodeValue
                ?.takeIf { it in initialElementScoreValues }
                ?.toString()
                ?: initialElements.minByOrNull { it.value }?.valueOverride?.toString()
                ?: "1",
        )
    val explodeValueInt get() = explodeValue.toIntOrNull() ?: 1
    val elementScoreValues get() = elementStates.map { it.valueOverride.toIntOrNull() ?: it.value }.distinct().sorted()

    var modifyScoreValue by mutableStateOf(set.modifyScoreValue?.toString() ?: "0")
    val modifyScoreValueInt get() = modifyScoreValue.toIntOrNull() ?: 0
    val isModifyScoreValueValid
        get() =
            modifyScoreValue.toIntOrNull()?.let {
                it in AppConfig.MIN_MODIFY_SCORE_VALUE..AppConfig.MAX_MODIFY_SCORE_VALUE
            } == true

    val isTitleValid get() = title.isNotBlank()

    val elementStates: SnapshotStateList<ElementEditState> =
        mutableStateListOf<ElementEditState>().apply {
            val sortedElements = initialElements.sortedBy { it.value }
            val initialCount = maxOf(1, if (sortedElements.isNotEmpty()) sortedElements.size else set.turns)
            for (index in 0 until initialCount) {
                val existing = sortedElements.getOrNull(index)
                val value = index + 1
                add(
                    ElementEditState(
                        uuid = existing?.uuid ?: "",
                        value = value,
                        initialValueOverride = existing?.valueOverride?.toString() ?: value.toString(),
                        initialDescription = existing?.description ?: "",
                        initialImageUuid = existing?.imageUuid ?: "",
                    ),
                )
            }
        }

    val newImages = mutableStateListOf<Image>()

    fun addNewImage(image: Image) {
        newImages.add(image)
    }

    private fun ensureElementStatesSize() {
        val targetSize = maxOf(1, elementCountInt)
        val sortedElements = initialElements.sortedBy { it.value }
        while (elementStates.size < targetSize) {
            val index = elementStates.size
            val value = index + 1
            val existing = sortedElements.getOrNull(index)
            elementStates.add(
                ElementEditState(
                    uuid = existing?.uuid ?: "",
                    value = value,
                    initialValueOverride = existing?.valueOverride?.toString() ?: value.toString(),
                    initialDescription = existing?.description ?: "",
                    initialImageUuid = existing?.imageUuid ?: "",
                ),
            )
        }
    }

    fun applyDescriptionToAll(description: String) {
        elementStates.forEach { it.description = description }
    }

    fun applyImageToAll(imageUuid: String) {
        elementStates.forEach { it.imageUuid = imageUuid }
    }

    fun restoreDiscardedElements() {
        discardedElementUuids = emptySet()
        turns = turnsWhenRestored.toString()
    }

    private fun rememberTurnsBeforeDecommission() {
        if (turnsInt > 0) {
            turnsBeforeDecommission = turnsInt
        }
    }

    val isFormValid: Boolean
        get() = isTitleValid && isTurnsValid && isElementCountValid && isModifyScoreValueValid

    private val hasSetChanges: Boolean
        get() =
            title != set.title ||
                turns != set.turns.toString() ||
                elementCount != initialElementCount ||
                explode != set.explode ||
                explodeWhen != (set.explodeWhen ?: "=") ||
                explodeValue != (set.explodeValue?.toString() ?: "1") ||
                modifyScoreValue != (set.modifyScoreValue?.toString() ?: "0") ||
                discard != set.discard ||
                recycle != set.recycle ||
                hasElementChanges()

    fun canSave(isSaving: Boolean): Boolean = isFormValid && !isSaving && hasSetChanges

    private fun hasElementChanges(): Boolean {
        val sortedElements = initialElements.sortedBy { it.value }
        if (elementCountInt != sortedElements.size) return true
        ensureElementStatesSize()
        return elementStates.take(elementCountInt).indices.any { i ->
            val state = elementStates[i]
            val original = sortedElements.getOrNull(i)
            original == null ||
                state.valueOverride != original.valueOverride.toString() ||
                state.description != (original.description ?: "") ||
                state.imageUuid != (original.imageUuid ?: "")
        }
    }

    fun toChanceSet(): ChanceSet =
        set.copy(
            title = title,
            turns = turnsInt,
            turnsBeforeDecommission =
                if (turnsInt == 0) turnsBeforeDecommission ?: 0 else 0,
            explode = explode,
            explodeWhen = explodeWhen,
            explodeValue = explodeValueInt,
            modifyScoreValue = modifyScoreValueInt,
            discard = discard,
            recycle = recycle,
        )

    fun toElements(): List<Element> {
        val count = elementCountInt
        ensureElementStatesSize()
        val sortedElements = initialElements.sortedBy { it.value }
        return (0 until count).map { index ->
            val value = index + 1
            val state = elementStates.getOrNull(index)
            val original = sortedElements.getOrNull(index)
            Element(
                uuid = original?.uuid ?: UUID.randomUUID().toString(),
                setUuid = set.uuid,
                value = value,
                imageUuid = state?.imageUuid?.takeIf { it.isNotBlank() },
                description = state?.description?.takeIf { it.isNotBlank() },
                valueOverride = state?.valueOverride?.toIntOrNull() ?: value,
            )
        }
    }
}
