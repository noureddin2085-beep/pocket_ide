package com.pocketide.app

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipExporter {

    fun exportToUri(context: Context, source: File, destinationUri: Uri): Int {
        var fileCount = 0
        val out = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("Could not open destination stream")

        ZipOutputStream(out.buffered()).use { zos ->
            if (source.isFile) {
                addFile(zos, source, source.name)
                fileCount++
            } else if (source.isDirectory) {
                val baseDir = source.absoluteFile
                baseDir.walkTopDown().forEach { item ->
                    if (item.isFile) {
                        val relPath = item.relativeTo(baseDir).path.replace(File.separatorChar, '/')
                        val entryName = "${baseDir.name}/$relPath"
                        addFile(zos, item, entryName)
                        fileCount++
                    }
                }
            } else {
                Unit
            }
        }
        return fileCount
    }

    private fun addFile(zos: ZipOutputStream, file: File, entryName: String) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        BufferedInputStream(FileInputStream(file)).use { bis ->
            bis.copyTo(zos, bufferSize = 8192)
        }
        zos.closeEntry()
    }
}
