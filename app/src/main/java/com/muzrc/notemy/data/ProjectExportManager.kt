package com.muzrc.notemy.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.muzrc.notemy.model.FileItem
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportResult(
    val fileName: String,
    val locationLabel: String
)

/**
 * Pengurus eksport arkib projek (.zip) dan fail tunggal terus ke folder Download (MediaStore).
 * - Sanitasi nama entri ZIP bagi mengelakkan kerentanan Zip Slip / path traversal.
 */
object ProjectExportManager {

    fun exportProjectZip(
        context: Context,
        files: List<FileItem>,
        projectBaseName: String = "notemy-project"
    ): Result<ExportResult> {
        val exportableFiles = files.filterNot { it.isFolder }
        if (exportableFiles.isEmpty()) {
            return Result.failure(IllegalStateException("Tiada fail untuk dieksport."))
        }

        return try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val zipFileName = "${projectBaseName}_$stamp.zip"
            val bytes = buildZipBytes(files)

            saveBytesToDownloads(
                context = context,
                fileName = zipFileName,
                mimeType = "application/zip",
                bytes = bytes
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportSingleFile(
        context: Context,
        file: FileItem
    ): Result<ExportResult> {
        if (file.isFolder) {
            return Result.failure(IllegalArgumentException("Folder tidak boleh dimuat turun sebagai fail tunggal."))
        }

        return try {
            val safeName = WorkspaceRepository.sanitizeFileName(file.name).ifBlank { "notemy_file.txt" }
            val bytes = file.content.toByteArray(StandardCharsets.UTF_8)
            saveBytesToDownloads(
                context = context,
                fileName = safeName,
                mimeType = mimeTypeForFile(safeName),
                bytes = bytes
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildZipBytes(files: List<FileItem>): ByteArray {
        val folderById = files.filter { it.isFolder }.associateBy { it.id }
        val usedEntryNames = mutableSetOf<String>()
        val baos = ByteArrayOutputStream()

        ZipOutputStream(baos).use { zos ->
            files.filterNot { it.isFolder }.forEach { item ->
                val rawRelative = resolveSafeRelativePath(item, folderById)
                var entryName = rawRelative
                var suffix = 1
                while (!usedEntryNames.add(entryName.lowercase(Locale.US))) {
                    val base = rawRelative.substringBeforeLast('.', rawRelative)
                    val ext = rawRelative.substringAfterLast('.', "")
                    entryName = if (ext.isNotEmpty() && rawRelative.contains('.')) {
                        "${base}_$suffix.$ext"
                    } else {
                        "${base}_$suffix"
                    }
                    suffix++
                }

                zos.putNextEntry(ZipEntry(entryName))
                zos.write(item.content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }

        return baos.toByteArray()
    }

    private fun resolveSafeRelativePath(
        item: FileItem,
        folderById: Map<String, FileItem>
    ): String {
        val segments = mutableListOf<String>()
        val visited = mutableSetOf<String>()
        var currentParentId = item.parentId

        while (currentParentId != null && visited.add(currentParentId)) {
            val folder = folderById[currentParentId] ?: break
            val cleanFolder = WorkspaceRepository.sanitizeFileName(folder.name)
            if (cleanFolder.isNotBlank()) {
                segments.add(0, cleanFolder)
            }
            currentParentId = folder.parentId
        }

        val cleanName = WorkspaceRepository.sanitizeFileName(item.name).ifBlank { "file.txt" }
        segments.add(cleanName)
        return segments.joinToString("/")
    }

    private fun saveBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<ExportResult> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NoteMy")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("Gagal mencipta fail dalam Download."))

                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: throw IllegalStateException("Strim tulis tidak tersedia.")

                    val complete = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(uri, complete, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }

                Result.success(
                    ExportResult(
                        fileName = fileName,
                        locationLabel = "Download/NoteMy/$fileName"
                    )
                )
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.cacheDir, "exports")
                val targetDir = File(baseDir, "NoteMy").apply { mkdirs() }
                val targetFile = File(targetDir, fileName)
                targetFile.writeBytes(bytes)
                Result.success(
                    ExportResult(
                        fileName = fileName,
                        locationLabel = targetFile.absolutePath
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mimeTypeForFile(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase(Locale.US)) {
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js", "mjs", "cjs" -> "application/javascript"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "md" -> "text/markdown"
            "csv" -> "text/csv"
            else -> "text/plain"
        }
    }
}
