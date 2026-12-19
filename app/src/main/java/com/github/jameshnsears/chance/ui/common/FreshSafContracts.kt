package com.github.jameshnsears.chance.ui.common

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

private const val FRESH_SAF_FLAGS = Intent.FLAG_ACTIVITY_NO_HISTORY

class FreshOpenDocumentContract : ActivityResultContract<Array<String>, Uri?>() {
    override fun createIntent(
        context: Context,
        input: Array<String>,
    ): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            val mimeTypes = input.ifEmpty { arrayOf("*/*") }
            type = if (mimeTypes.size == 1 && mimeTypes.first() != "*/*") mimeTypes.first() else "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
            flags = FRESH_SAF_FLAGS
        }

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): Uri? =
        if (resultCode == Activity.RESULT_OK) {
            intent?.data
        } else {
            null
        }
}

class FreshCreateDocumentContract(
    private val mimeType: String,
) : ActivityResultContract<String, Uri?>() {
    override fun createIntent(
        context: Context,
        input: String,
    ): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, input)
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(mimeType))
            flags = FRESH_SAF_FLAGS
        }

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): Uri? =
        if (resultCode == Activity.RESULT_OK) {
            intent?.data
        } else {
            null
        }
}
