package com.github.jameshnsears.chance.ui.common.error

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException

@Composable
fun ChanceError.localizedMessage(): String =
    when (code) {
        "validation" -> validationErrors.toFullLocalizedUiMessage()
        "json_parse" -> stringResource(R.string.error_import_json_parse)
        "import_limit" -> importLimitLocalizedMessage()
        else -> stringResource(errorMessageResourceId())
    }

@Composable
fun ChanceError.fullLocalizedMessage(): String =
    when (code) {
        "validation" -> validationErrors.toFullLocalizedUiMessage()
        "json_parse" -> stringResource(R.string.error_import_json_parse)
        "import_limit" -> importLimitLocalizedMessage()
        else -> stringResource(errorMessageResourceId())
    }

@Composable
private fun ChanceError.importLimitLocalizedMessage(): String {
    val limit = throwable as? SnapshotLimitExceededException
    return if (limit == null) {
        stringResource(R.string.error_import_unexpected)
    } else {
        stringResource(
            R.string.error_import_limit,
            limit.collectionName,
            limit.actualCount,
            limit.maximumCount,
        )
    }
}
