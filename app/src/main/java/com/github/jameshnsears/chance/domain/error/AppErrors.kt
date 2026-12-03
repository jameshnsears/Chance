package com.github.jameshnsears.chance.domain.error

object AppErrors {
    object General {
        val IO_FAILED_OPEN_INPUT_STREAM = ValidationError("io_failed_open_input_stream")
    }

    object Setting {
        val RESIZE_GT_ZERO = ValidationError("error_validation_setting_resize_gt_zero")
    }

    object Set {
        val INVALID_UUID_FORMAT = ValidationError("error_validation_set_invalid_uuid_format")
        val DUPLICATE_UUID = ValidationError("error_validation_set_duplicate_uuid")
        val BLANK_TITLE = ValidationError("error_validation_set_blank_title")
        val DISPLAY_INDEX_GE_ZERO = ValidationError("error_validation_set_display_index_ge_zero")
        val ELEMENT_COUNT_RANGE = ValidationError("error_validation_set_element_count_range")
        val MODIFY_SCORE_VALUE_RANGE = ValidationError("error_validation_set_modify_score_value_range")
        val EXPLODE_VALUE_NOT_ELEMENT_SCORE_VALUE = ValidationError("error_validation_set_explode_value_not_element_score_value")
    }

    object Element {
        val INVALID_UUID_FORMAT = ValidationError("error_validation_element_invalid_uuid_format")
        val INVALID_SET_UUID_FORMAT =
            ValidationError("error_validation_element_invalid_set_uuid_format")
        val INVALID_IMAGE_UUID_FORMAT =
            ValidationError("error_validation_element_invalid_image_uuid_format")
        val DUPLICATE_UUID = ValidationError("error_validation_element_duplicate_uuid")
        val BLANK_SET_UUID = ValidationError("error_validation_element_blank_set_uuid")
        val VALUE_GT_ZERO = ValidationError("error_validation_element_value_gt_zero")
        val VALUE_OVERRIDE_RANGE = ValidationError("error_validation_element_value_override_range")
        val REF_NONEXISTENT_SET = ValidationError("error_validation_element_ref_nonexistent_set")
        val REF_NONEXISTENT_IMAGE =
            ValidationError("error_validation_element_ref_nonexistent_image")
    }

    object Image {
        val INVALID_UUID_FORMAT = ValidationError("error_validation_image_invalid_uuid_format")
        val DUPLICATE_UUID = ValidationError("error_validation_image_duplicate_uuid")
        val INVALID_SVG_FORMAT = ValidationError("error_validation_image_invalid_svg_format")
    }

    object Collection {
        val INVALID_UUID_FORMAT = ValidationError("error_validation_collection_invalid_uuid_format")
        val SET_INVALID_COLLECTION_UUID =
            ValidationError("error_validation_collection_set_invalid_collection_uuid")
        val SET_INVALID_SET_UUID_FORMAT =
            ValidationError("error_validation_collection_set_invalid_set_uuid_format")
        val DUPLICATE_UUID = ValidationError("error_validation_collection_duplicate_uuid")
        val BLANK_NAME = ValidationError("error_validation_collection_blank_name")
        val DISPLAY_INDEX_GE_ZERO =
            ValidationError("error_validation_collection_display_index_ge_zero")
        val SET_INSTANCES_RANGE = ValidationError("error_validation_collection_set_instances_range")
        val REF_ZERO_SETS = ValidationError("error_validation_collection_ref_zero_sets")
        val SET_REF_NONEXISTENT_COLLECTION =
            ValidationError("error_validation_collection_set_ref_nonexistent_collection")
        val SET_REF_NONEXISTENT_SET =
            ValidationError("error_validation_collection_set_ref_nonexistent_set")
        val SET_DUPLICATE_COMPOSITE_KEY =
            ValidationError("error_validation_collection_set_duplicate_composite_key")
    }

    object Play {
        val INVALID_UUID_FORMAT = ValidationError("error_validation_play_invalid_uuid_format")
        val INVALID_ELEMENT_UUID_FORMAT =
            ValidationError("error_validation_play_invalid_element_uuid_format")
        val INVALID_COLLECTION_UUID_FORMAT =
            ValidationError("error_validation_play_invalid_collection_uuid_format")
        val DUPLICATE_UUID = ValidationError("error_validation_play_duplicate_uuid")
        val BLANK_ELEMENT_UUID = ValidationError("error_validation_play_blank_element_uuid")
        val INVALID_EPOCH = ValidationError("error_validation_play_invalid_epoch")
        val FUTURE_EPOCH = ValidationError("error_validation_play_future_epoch")
        val REF_NONEXISTENT_ELEMENT =
            ValidationError("error_validation_play_ref_nonexistent_element")
        val REF_NONEXISTENT_COLLECTION =
            ValidationError("error_validation_play_ref_nonexistent_collection")
        val TURN_INDEX_GE_ZERO =
            ValidationError("error_validation_play_turn_index_ge_zero")
        val EXPLODE_INDEX_GE_ZERO = ValidationError("error_validation_play_explode_index_ge_zero")
    }

    object LockedPlay {
        val INVALID_UUID_FORMAT = ValidationError("error_validation_locked_invalid_uuid_format")
        val BLANK_ENTRY = ValidationError("error_validation_locked_blank_entry")
        val PLAY_NOT_EXIST = ValidationError("error_validation_locked_play_not_exist")
        val DISPLAY_INDEX_GE_ZERO = ValidationError("error_validation_locked_display_index_ge_zero")
    }

    object Log {
        val EXPORT_FAILED = ValidationError("log_export_failed")
        val IMPORT_FAILED = ValidationError("log_import_failed")
        val LOAD_SQL_STATE_FAILED = ValidationError("log_load_sql_state_failed")
    }
}
