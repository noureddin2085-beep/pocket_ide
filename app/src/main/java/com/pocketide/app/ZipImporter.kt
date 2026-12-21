package com.pocketide.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.zip.ZipInputStream

object ZipImporter {

    data class ImportResult(val targetDir: File, val fileCount: Int)

    fun importFromUri(context: Context, uri: Uri, projectsRoot: File): ImportResult {
        val rawName = getFileName(context, uri) ?: "ImportedProject.zip"
        val folderName = rawName.removeSuffix(".zip").ifBlank { "ImportedProject" }
        var targetDir = File(projectsRoot, folderName)
        if (targetDir.exists()) {
            targetDir = File(projectsRoot, "${folderName}_${System.currentTimeMillis() / 1000}")
        }
        targetDir.mkdirs()

        val canonicalDest = targetDir.canonicalPath
        var extractedFiles = 0

        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open selected ZIP file")

        ZipInputStream(input.buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                val canonicalOut = outFile.canonicalPath
                if (!canonicalOut.startsWith(canonicalDest + File.separator) && canonicalOut != canonicalDest) {
                    throw SecurityException("Invalid ZIP entry path: ${entry.name}")
                }

                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().buffered().use { out ->
                        zis.copyTo(out, bufferSize = 8192)
                    }
                    extractedFiles++
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        // If ZIP contained a single top-level folder, return that folder directly
        val children = targetDir.listFiles()
        val openDir = if (children != null && children.size == 1 && children[0].isDirectory) {
            children[0]
        } else {
            targetDir
        }

        return ImportResult(openDir, extractedFiles)
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
