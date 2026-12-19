package com.github.jameshnsears.chance.ui.screens.set.edit.element

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import com.github.jameshnsears.chance.domain.model.SvgConverter
import java.io.File
import java.io.FileNotFoundException

class SvgPickerDocumentsProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor =
        cursor(
            projection,
            ROOT_COLUMNS,
            listOf(
                mapOf(
                    Root.COLUMN_ROOT_ID to ROOT_ID,
                    Root.COLUMN_DOCUMENT_ID to ROOT_DOCUMENT_ID,
                    Root.COLUMN_TITLE to ROOT_TITLE,
                    Root.COLUMN_SUMMARY to "Deterministic SVG fixtures for UI tests",
                    Root.COLUMN_FLAGS to Root.FLAG_SUPPORTS_IS_CHILD,
                    Root.COLUMN_MIME_TYPES to "image/svg+xml",
                    Root.COLUMN_ICON to android.R.drawable.ic_menu_gallery,
                    Root.COLUMN_AVAILABLE_BYTES to 0L,
                ),
            ),
        )

    override fun queryDocument(
        documentId: String,
        projection: Array<out String>?,
    ): Cursor {
        if (documentId == ROOT_DOCUMENT_ID) {
            return cursor(projection, DOCUMENT_COLUMNS, listOf(rootDocument()))
        }
        val fixture = fixtures.firstOrNull { it.documentId == documentId } ?: throw FileNotFoundException(documentId)
        return cursor(projection, DOCUMENT_COLUMNS, listOf(fixture.documentRow()))
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        if (parentDocumentId != ROOT_DOCUMENT_ID) throw FileNotFoundException(parentDocumentId)
        return cursor(projection, DOCUMENT_COLUMNS, fixtures.map { it.documentRow() })
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("SVG fixtures are read-only")
        val fixture = fixtures.firstOrNull { it.documentId == documentId } ?: throw FileNotFoundException(documentId)
        val file = File(requireNotNull(context).cacheDir, "${fixture.documentId}.svg")
        file.writeBytes(fixture.content.toByteArray(Charsets.UTF_8))
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun cursor(
        projection: Array<out String>?,
        defaultColumns: Array<String>,
        rows: List<Map<String, Any?>>,
    ): MatrixCursor =
        MatrixCursor(projection ?: defaultColumns).apply {
            rows.forEach { values ->
                newRow().apply {
                    columnNames.forEach { column -> add(column, values[column]) }
                }
            }
        }

    private fun rootDocument(): Map<String, Any?> =
        mapOf(
            Document.COLUMN_DOCUMENT_ID to ROOT_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME to ROOT_TITLE,
            Document.COLUMN_MIME_TYPE to Document.MIME_TYPE_DIR,
            Document.COLUMN_FLAGS to 0,
            Document.COLUMN_SIZE to 0L,
            Document.COLUMN_LAST_MODIFIED to 0L,
        )

    private fun Fixture.documentRow(): Map<String, Any?> =
        mapOf(
            Document.COLUMN_DOCUMENT_ID to documentId,
            Document.COLUMN_DISPLAY_NAME to displayName,
            Document.COLUMN_MIME_TYPE to "image/svg+xml",
            Document.COLUMN_FLAGS to 0,
            Document.COLUMN_SIZE to content.toByteArray(Charsets.UTF_8).size.toLong(),
            Document.COLUMN_LAST_MODIFIED to 0L,
        )

    private data class Fixture(
        val documentId: String,
        val displayName: String,
        val content: String,
    )

    companion object {
        const val ROOT_TITLE = "Chance SVG test fixtures"
        const val VALID_SVG =
            """<svg xmlns="http://www.w3.org/2000/svg" width="1" height="1"><circle cx="0.5" cy="0.5" r="0.5"/></svg>"""

        private const val ROOT_ID = "svg-fixture-root"
        private const val ROOT_DOCUMENT_ID = "svg-fixture-directory"

        private val fixtures =
            listOf(
                Fixture(
                    documentId = "valid-svg",
                    displayName = "valid-image.svg",
                    content = VALID_SVG,
                ),
                Fixture(
                    documentId = "malformed-svg",
                    displayName = "malformed-image.svg",
                    content = "<html>not an SVG</html>",
                ),
                Fixture(
                    documentId = "oversized-svg",
                    displayName = "over-limit-image.svg",
                    content = "<svg>" + "x".repeat(SvgConverter.MAX_SVG_LENGTH + 1) + "</svg>",
                ),
            )

        private val ROOT_COLUMNS =
            arrayOf(
                Root.COLUMN_ROOT_ID,
                Root.COLUMN_DOCUMENT_ID,
                Root.COLUMN_TITLE,
                Root.COLUMN_SUMMARY,
                Root.COLUMN_FLAGS,
                Root.COLUMN_MIME_TYPES,
                Root.COLUMN_ICON,
                Root.COLUMN_AVAILABLE_BYTES,
            )
        private val DOCUMENT_COLUMNS =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_FLAGS,
                Document.COLUMN_SIZE,
                Document.COLUMN_LAST_MODIFIED,
            )
    }
}
