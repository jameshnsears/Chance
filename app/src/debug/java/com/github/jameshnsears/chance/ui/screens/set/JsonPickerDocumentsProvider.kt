package com.github.jameshnsears.chance.ui.screens.set

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import com.github.jameshnsears.chance.data.importexport.JsonConfig
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Settings
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

class JsonPickerDocumentsProvider : DocumentsProvider() {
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
                    Root.COLUMN_SUMMARY to "Deterministic JSON fixtures for UI tests",
                    Root.COLUMN_FLAGS to (Root.FLAG_SUPPORTS_IS_CHILD or Root.FLAG_SUPPORTS_CREATE),
                    Root.COLUMN_MIME_TYPES to "application/json",
                    Root.COLUMN_ICON to android.R.drawable.ic_menu_agenda,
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
        if (documentId == EXPORT_DOCUMENT_ID) {
            return cursor(projection, DOCUMENT_COLUMNS, listOf(exportDocument()))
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
        val documents = fixtures.map { it.documentRow() }.toMutableList()
        if (exportFile().exists()) documents += exportDocument()
        return cursor(projection, DOCUMENT_COLUMNS, documents)
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String,
    ): String {
        if (parentDocumentId != ROOT_DOCUMENT_ID || mimeType != "application/json") {
            throw FileNotFoundException(displayName)
        }
        val file = exportFile()
        if (file.exists() && !file.delete()) throw IOException("Could not replace test export file")
        if (!file.createNewFile()) throw IOException("Could not create test export file")
        return EXPORT_DOCUMENT_ID
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        if (documentId == EXPORT_DOCUMENT_ID) {
            return ParcelFileDescriptor.open(exportFile(), ParcelFileDescriptor.parseMode(mode))
        }
        if (mode != "r") throw FileNotFoundException("JSON fixtures are read-only")
        val fixture = fixtures.firstOrNull { it.documentId == documentId } ?: throw FileNotFoundException(documentId)
        val file = File(requireNotNull(context).cacheDir, "${fixture.documentId}.json")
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
            Document.COLUMN_FLAGS to Document.FLAG_DIR_SUPPORTS_CREATE,
            Document.COLUMN_SIZE to 0L,
            Document.COLUMN_LAST_MODIFIED to 0L,
        )

    private fun exportDocument(): Map<String, Any?> =
        mapOf(
            Document.COLUMN_DOCUMENT_ID to EXPORT_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME to EXPORT_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE to "application/json",
            Document.COLUMN_FLAGS to 0,
            Document.COLUMN_SIZE to exportFile().length(),
            Document.COLUMN_LAST_MODIFIED to 0L,
        )

    private fun exportFile(): File = File(requireNotNull(context).cacheDir, EXPORT_FILE_NAME)

    private fun Fixture.documentRow(): Map<String, Any?> =
        mapOf(
            Document.COLUMN_DOCUMENT_ID to documentId,
            Document.COLUMN_DISPLAY_NAME to displayName,
            Document.COLUMN_MIME_TYPE to "application/json",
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
        const val ROOT_TITLE = "Chance JSON test fixtures"
        const val VALID_IMPORT_NAME = "valid-import.json"
        const val INVALID_IMPORT_NAME = "invalid-import.json"
        const val EXPORT_DISPLAY_NAME = "chance.json"
        const val EXPORT_FILE_NAME = "test-export-chance.json"

        const val IMPORTED_SET_TITLE = "Imported fixture set"
        const val IMPORTED_SET_UUID = "22222222-2222-4222-8222-222222222222"

        private const val ROOT_ID = "json-fixture-root"
        private const val ROOT_DOCUMENT_ID = "json-fixture-directory"
        private const val EXPORT_DOCUMENT_ID = "test-export"

        private val validJsonContent =
            JsonConfig.json.encodeToString(
                RepositoryStateSnapshot.serializer(),
                RepositoryStateSnapshot(
                    version = RepositoryStateSnapshot.CURRENT_VERSION,
                    settings = Settings(),
                    sets =
                        listOf(
                            ChanceSet(
                                uuid = IMPORTED_SET_UUID,
                                title = IMPORTED_SET_TITLE,
                            ),
                        ),
                ),
            )

        private val fixtures =
            listOf(
                Fixture(
                    documentId = "valid-import",
                    displayName = VALID_IMPORT_NAME,
                    content = validJsonContent,
                ),
                Fixture(
                    documentId = "invalid-import",
                    displayName = INVALID_IMPORT_NAME,
                    content = "{ invalid json",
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
