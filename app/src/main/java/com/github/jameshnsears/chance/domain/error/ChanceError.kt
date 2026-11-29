package com.github.jameshnsears.chance.domain.error

import com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import timber.log.Timber
import java.io.IOException
import java.sql.SQLException

data class ValidationError(
    val key: String,
    val args: List<Any?> = emptyList(),
) {
    fun format(vararg arguments: Any?): ValidationError = copy(args = arguments.toList())

    override fun toString(): String =
        if (args.isEmpty()) {
            key
        } else {
            "$key|${args.joinToString("|") { it?.toString() ?: "" }}"
        }
}

data class ChanceError(
    val code: String,
    val details: String? = null,
    val validationErrors: List<ValidationError> = emptyList(),
    val throwable: Throwable = IllegalStateException(details ?: code),
) {
    companion object {
        fun validation(errors: List<ValidationError>): ChanceError {
            val formatted = errors.joinToString { it.key }
            return ChanceError(
                code = "validation",
                details = formatted.ifBlank { null },
                validationErrors = errors,
                throwable = IllegalStateException("Validation failed: $formatted"),
            )
        }

        fun fileOperation(throwable: Throwable): ChanceError =
            ChanceError(
                code = "file_operation",
                details = throwable.message,
                validationErrors = emptyList(),
                throwable = throwable,
            )

        fun dataOperation(throwable: Throwable): ChanceError =
            ChanceError(
                code = "data",
                details = throwable.message,
                validationErrors = emptyList(),
                throwable = throwable,
            )

        fun jsonParse(throwable: Throwable): ChanceError =
            ChanceError(
                code = "json_parse",
                details = throwable.message,
                validationErrors = emptyList(),
                throwable = throwable,
            )

        fun importVersion(throwable: Throwable): ChanceError =
            ChanceError(
                code = "import_version",
                details = throwable.message,
                throwable = throwable,
            )

        fun importLimit(throwable: SnapshotLimitExceededException): ChanceError =
            ChanceError(
                code = "import_limit",
                details = throwable.message,
                throwable = throwable,
            )

        fun importFile(throwable: Throwable): ChanceError =
            ChanceError(
                code = "import_file",
                details = throwable.message,
                throwable = throwable,
            )

        fun importPersistence(throwable: Throwable): ChanceError =
            ChanceError(
                code = "import_persistence",
                details = throwable.message,
                throwable = throwable,
            )

        fun defaultsPersistence(throwable: Throwable): ChanceError =
            ChanceError(
                code = "defaults_persistence",
                details = throwable.message,
                throwable = throwable,
            )

        fun importUnexpected(throwable: Throwable): ChanceError =
            ChanceError(
                code = "import_unexpected",
                details = throwable.message,
                throwable = throwable,
            )

        fun system(throwable: Throwable): ChanceError =
            ChanceError(
                code = "system",
                details = throwable.message,
                validationErrors = emptyList(),
                throwable = throwable,
            )
    }
}

class ChanceErrorException(
    val chanceError: ChanceError,
) : Exception(chanceError.details ?: chanceError.code, chanceError.throwable)

fun Throwable.toChanceError(): ChanceError =
    when {
        this is CancellationException -> throw this
        this is ChanceErrorException -> chanceError
        this is SerializationException -> ChanceError.jsonParse(this)
        this is IOException -> ChanceError.fileOperation(this)
        this is SQLException || this is android.database.SQLException -> ChanceError.dataOperation(this)
        else -> ChanceError.system(this)
    }

fun ChanceError.isDatabaseFailure(): Boolean =
    code == "defaults_persistence" &&
        generateSequence(throwable) { it.cause }
            .any { it is SQLException || it is android.database.SQLException }

fun <T> List<ValidationError>.toValidationFailure(logMessage: String? = null): Result<T>? {
    if (isEmpty()) return null
    logMessage?.let {
        Timber.w("$it: ${joinToString { error -> error.key }}")
    }
    return Result.failure(ChanceErrorException(ChanceError.validation(this)))
}
