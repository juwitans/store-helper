package com.storehelper.ui.list

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.storehelper.R
import java.io.File

/**
 * Writes the exported CSV into the app-private cache dir and opens the
 * Android share sheet (spec section 10 - the share sheet lets the user save
 * to Drive, send via WhatsApp, etc. without any storage permission).
 *
 * The file is shared read-only via the FileProvider declared in the manifest
 * (see res/xml/file_paths.xml - only cache/backup/ is exposed).
 */
object BackupShare {

    private const val PROVIDER_AUTHORITY = "com.storehelper.fileprovider"
    private const val BACKUP_DIR = "backup"
    private const val CSV_MIME = "text/csv"

    /**
     * Writes [csvText] to cache/backup/[fileName] and launches the share sheet.
     * Returns the file on success. Throws [java.io.IOException] on failure -
     * callers catch it and show the friendly error message.
     */
    fun shareCsv(context: Context, fileName: String, csvText: String): File {
        val dir = File(context.cacheDir, BACKUP_DIR).apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(csvText, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, PROVIDER_AUTHORITY, file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = CSV_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            context.getString(R.string.backup_share_action),
        )
        context.startActivity(chooser)
        return file
    }
}
