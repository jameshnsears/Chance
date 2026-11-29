package com.github.jameshnsears.chance.ui.common.error

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ValidationError
import java.io.IOException

object ValidationErrorResources {
    private val resourceIds: Map<String, Int> =
        mapOf(
            "error_validation_setting_resize_gt_zero" to R.string.error_validation_setting_resize_gt_zero,
            "error_validation_set_invalid_uuid_format" to R.string.error_validation_set_invalid_uuid_format,
            "error_validation_set_duplicate_uuid" to R.string.error_validation_set_duplicate_uuid,
            "error_validation_set_blank_title" to R.string.error_validation_set_blank_title,
            "error_validation_set_element_count_range" to R.string.error_validation_set_element_count_range,
            "error_validation_set_multiplier_gt_zero" to R.string.error_validation_set_multiplier_gt_zero,
            "error_validation_set_display_index_ge_zero" to R.string.error_validation_set_display_index_ge_zero,
            "error_validation_set_explode_value_not_element_score_value" to R.string.error_validation_set_explode_value_not_element_score_value,
            "error_validation_element_invalid_uuid_format" to R.string.error_validation_element_invalid_uuid_format,
            "error_validation_element_invalid_set_uuid_format" to R.string.error_validation_element_invalid_set_uuid_format,
            "error_validation_element_invalid_image_uuid_format" to R.string.error_validation_element_invalid_image_uuid_format,
            "error_validation_element_duplicate_uuid" to R.string.error_validation_element_duplicate_uuid,
            "error_validation_element_blank_set_uuid" to R.string.error_validation_element_blank_set_uuid,
            "error_validation_element_value_gt_zero" to R.string.error_validation_element_value_gt_zero,
            "error_validation_element_ref_nonexistent_set" to R.string.error_validation_element_ref_nonexistent_set,
            "error_validation_element_ref_nonexistent_image" to R.string.error_validation_element_ref_nonexistent_image,
            "error_validation_image_invalid_uuid_format" to R.string.error_validation_image_invalid_uuid_format,
            "error_validation_image_duplicate_uuid" to R.string.error_validation_image_duplicate_uuid,
            "error_validation_image_invalid_svg_format" to R.string.error_validation_image_invalid_svg_format,
            "error_validation_collection_invalid_uuid_format" to R.string.error_validation_collection_invalid_uuid_format,
            "error_validation_collection_set_invalid_collection_uuid" to R.string.error_validation_collection_set_invalid_collection_uuid,
            "error_validation_collection_set_invalid_set_uuid_format" to R.string.error_validation_collection_set_invalid_set_uuid_format,
            "error_validation_collection_duplicate_uuid" to R.string.error_validation_collection_duplicate_uuid,
            "error_validation_collection_blank_name" to R.string.error_validation_collection_blank_name,
            "error_validation_collection_display_index_ge_zero" to R.string.error_validation_collection_display_index_ge_zero,
            "error_validation_collection_set_instances_range" to R.string.error_validation_collection_set_instances_range,
            "error_validation_collection_ref_zero_sets" to R.string.error_validation_collection_ref_zero_sets,
            "error_validation_collection_set_ref_nonexistent_collection" to R.string.error_validation_collection_set_ref_nonexistent_collection,
            "error_validation_collection_set_ref_nonexistent_set" to R.string.error_validation_collection_set_ref_nonexistent_set,
            "error_validation_collection_set_duplicate_composite_key" to R.string.error_validation_collection_set_duplicate_composite_key,
            "error_validation_play_invalid_uuid_format" to R.string.error_validation_play_invalid_uuid_format,
            "error_validation_play_invalid_element_uuid_format" to R.string.error_validation_play_invalid_element_uuid_format,
            "error_validation_play_invalid_collection_uuid_format" to R.string.error_validation_play_invalid_collection_uuid_format,
            "error_validation_play_duplicate_uuid" to R.string.error_validation_play_duplicate_uuid,
            "error_validation_play_blank_element_uuid" to R.string.error_validation_play_blank_element_uuid,
            "error_validation_play_invalid_epoch" to R.string.error_validation_play_invalid_epoch,
            "error_validation_play_future_epoch" to R.string.error_validation_play_future_epoch,
            "error_validation_play_ref_nonexistent_element" to R.string.error_validation_play_ref_nonexistent_element,
            "error_validation_play_ref_nonexistent_collection" to R.string.error_validation_play_ref_nonexistent_collection,
            "error_validation_play_turn_index_ge_zero" to R.string.error_validation_play_turn_index_ge_zero,
            "error_validation_play_explode_index_ge_zero" to R.string.error_validation_play_explode_index_ge_zero,
            "error_validation_locked_invalid_uuid_format" to R.string.error_validation_locked_invalid_uuid_format,
            "error_validation_locked_blank_entry" to R.string.error_validation_locked_blank_entry,
            "error_validation_locked_play_not_exist" to R.string.error_validation_locked_play_not_exist,
        )

    fun resourceIdFor(errorKey: String): Int? = resourceIds[errorKey]
}

fun ValidationError.errorMessageResourceId(): Int? = ValidationErrorResources.resourceIdFor(key)

@Composable
@Suppress("SpreadOperator")
fun ValidationError.localizedValidationError(): String {
    val resourceId = errorMessageResourceId() ?: return key
    val argsList = args.map { it?.toString() ?: "" }
    return if (argsList.isEmpty()) {
        stringResource(resourceId)
    } else {
        stringResource(resourceId, *argsList.toTypedArray())
    }
}

@Suppress("SpreadOperator")
fun ValidationError.localizedValidationError(context: Context): String {
    val resourceId = errorMessageResourceId() ?: return key
    val argsList = args.toTypedArray()
    return if (argsList.isEmpty()) {
        context.getString(resourceId)
    } else {
        context.getString(resourceId, *argsList)
    }
}

fun Throwable.errorMessageResourceId(): Int =
    when (this) {
        is IOException ->
            if (message?.startsWith("File version ") == true) {
                R.string.error_import_version
            } else {
                R.string.error_file_operation
            }

        is IllegalStateException ->
            if (message?.startsWith("Initialization failed after ") == true) {
                R.string.error_startup_max_retries
            } else {
                R.string.error_generic
            }

        else -> R.string.error_generic
    }

fun ChanceError.errorMessageResourceId(): Int =
    when (code) {
        "file_operation" -> throwable.errorMessageResourceId()
        "import_version" -> R.string.error_import_version
        "import_file" -> R.string.error_import_file
        "import_persistence" -> R.string.error_import_persistence
        "defaults_persistence" -> R.string.error_defaults_persistence
        "import_unexpected" -> R.string.error_import_unexpected
        "import_limit" -> R.string.error_import_unexpected
        "json_parse" -> R.string.error_import_json_parse
        "data" -> R.string.error_persistence
        else -> throwable.errorMessageResourceId()
    }
