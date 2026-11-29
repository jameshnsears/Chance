package com.github.jameshnsears.chance.ui.common.error

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.ValidationError

@Composable
fun List<ValidationError>.toFullLocalizedUiMessage(): String {
    val prefix = pluralStringResource(R.plurals.error_import_validation_prefix, size, size)
    val errorLines =
        buildString {
            for ((index, error) in this@toFullLocalizedUiMessage.withIndex()) {
                if (index > 0) {
                    append("\n")
                }
                append(error.localizedValidationError())
            }
        }

    return buildString {
        append(prefix)
        if (errorLines.isNotEmpty()) {
            append("\n")
            append(errorLines)
        }
    }
}
