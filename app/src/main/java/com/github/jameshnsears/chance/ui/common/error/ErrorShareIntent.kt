package com.github.jameshnsears.chance.ui.common.error

import android.content.Context
import android.content.Intent
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.ChanceError

internal fun ChanceError.toShareableDiagnostic(context: Context): String =
    buildString {
        append(context.getString(R.string.sets_screen_error_import_title))
        append("\n\n")
        append(localizedImportMessage(context))
    }

private fun ChanceError.localizedImportMessage(context: Context): String =
    when (code) {
        "validation" -> context.localizedValidationMessage(validationErrors)
        "json_parse" -> {
            val message = context.getString(R.string.error_import_json_parse)
            details?.takeIf { it.isNotBlank() }?.let { "$message\n\n$it" } ?: message
        }

        "import_limit" -> {
            val limit =
                throwable as? com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException
            if (limit == null) {
                context.getString(R.string.error_import_unexpected)
            } else {
                context.getString(
                    R.string.error_import_limit,
                    limit.collectionName,
                    limit.actualCount,
                    limit.maximumCount,
                )
            }
        }

        else -> context.getString(errorMessageResourceId())
    }

private fun Context.localizedValidationMessage(errors: List<com.github.jameshnsears.chance.domain.error.ValidationError>): String {
    val prefix =
        resources.getQuantityString(
            R.plurals.error_import_validation_prefix,
            errors.size,
            errors.size,
        )
    val errorLines = errors.joinToString("\n") { it.localizedValidationError(this) }
    return buildString {
        append(prefix)
        if (errorLines.isNotEmpty()) {
            if (!prefix.endsWith('\n')) {
                append('\n')
            }
            append(errorLines)
        }
    }
}

internal fun createErrorShareIntent(
    error: ChanceError,
    context: Context,
): Intent =
    Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, error.toShareableDiagnostic(context))
    }

internal fun createErrorShareChooserIntent(
    error: ChanceError,
    context: Context,
    title: String,
): Intent = Intent.createChooser(createErrorShareIntent(error, context), title)
