package com.muzrc.notemy.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.muzrc.notemy.model.FileItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets

data class WorkspaceSnapshot(
    val files: List<FileItem>,
    val activeFileId: String?
)

data class ExternalFilePayload(
    val name: String,
    val content: String,
    val sourceUri: String,
    val truncated: Boolean = false
)

/**
 * Pengurus storan tempatan ruang kerja NoteMy & pengendali baca/tulis fail luar (Open With / Import).
 * - Storan dalaman ditulis secara atomik (fail sementara -> pindah) di dalam context.filesDir.
 * - Penapis keselamatan URI & had saiz maksimum (10 MB) melindungi aplikasi daripada OOM & pendedahan fail peribadi.
 */
class WorkspaceRepository(private val context: Context) {

    private val workspaceFile: File
        get() = File(context.filesDir, WORKSPACE_FILENAME)

    fun loadWorkspace(): WorkspaceSnapshot? {
        val target = workspaceFile
        if (!target.exists() || !target.isFile) return null

        return try {
            val raw = target.readText(StandardCharsets.UTF_8)
            if (raw.isBlank()) return null

            val root = JSONObject(raw)
            val arr = root.optJSONArray("files") ?: return null
            val loaded = mutableListOf<FileItem>()

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val path = obj.optString("path").ifBlank { "/$name" }
                val content = obj.optString("content", "")
                val language = obj.optString("language").ifBlank { StarterTemplates.detectLanguage(name) }
                val isFolder = obj.optBoolean("isFolder", false)
                val parentId = obj.optString("parentId").takeIf { it.isNotBlank() && it != "null" }
                val isOpen = obj.optBoolean("isOpen", false)
                val isUnsaved = obj.optBoolean("isUnsaved", false)
                val sourceUri = obj.optString("sourceUri").takeIf { it.isNotBlank() && it != "null" }
                val lastModified = obj.optLong("lastModified", System.currentTimeMillis())

                loaded.add(
                    FileItem(
                        id = id,
                        name = name,
                        path = path,
                        content = content,
                        language = language,
                        isFolder = isFolder,
                        parentId = parentId,
                        isOpen = isOpen,
                        isUnsaved = isUnsaved,
                        sourceUri = sourceUri,
                        lastModified = lastModified
                    )
                )
            }

            if (loaded.isEmpty()) return null
            val activeId = root.optString("activeFileId").takeIf { it.isNotBlank() && it != "null" }
            WorkspaceSnapshot(files = loaded, activeFileId = activeId)
        } catch (_: Exception) {
            null
        }
    }

    fun saveWorkspace(files: List<FileItem>, activeFileId: String?): Boolean {
        return try {
            val arr = JSONArray()
            files.forEach { file ->
                val obj = JSONObject().apply {
                    put("id", file.id)
                    put("name", file.name)
                    put("path", file.path)
                    put("content", file.content)
                    put("language", file.language)
                    put("isFolder", file.isFolder)
                    put("parentId", file.parentId ?: JSONObject.NULL)
                    put("isOpen", file.isOpen)
                    put("isUnsaved", file.isUnsaved)
                    put("sourceUri", file.sourceUri ?: JSONObject.NULL)
                    put("lastModified", file.lastModified)
                }
                arr.put(obj)
            }

            val root = JSONObject().apply {
                put("version", 1)
                put("activeFileId", activeFileId ?: JSONObject.NULL)
                put("files", arr)
            }

            val tempFile = File(context.filesDir, "$WORKSPACE_FILENAME.tmp")
            tempFile.writeText(root.toString(), StandardCharsets.UTF_8)
            val destination = workspaceFile
            if (destination.exists()) {
                destination.delete()
            }
            if (!tempFile.renameTo(destination)) {
                destination.writeText(root.toString(), StandardCharsets.UTF_8)
                tempFile.delete()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isSafeExternalUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "content" && scheme != "file") return false

        if (scheme == "file") {
            val rawPath = uri.path ?: return false
            val canonical = try {
                File(rawPath).canonicalPath
            } catch (_: Exception) {
                return false
            }
            val privateDir = try {
                File(context.applicationInfo.dataDir).canonicalPath
            } catch (_: Exception) {
                context.applicationInfo.dataDir
            }
            if (canonical.startsWith(privateDir) || rawPath.contains("..")) {
                return false
            }
        }
        return true
    }

    fun readExternalUri(uri: Uri): Result<ExternalFilePayload> {
        if (!isSafeExternalUri(uri)) {
            return Result.failure(SecurityException("URI tidak dibenarkan."))
        }

        return try {
            val resolvedName = resolveFileName(uri)
            val inputStream: InputStream = when (uri.scheme?.lowercase()) {
                "content" -> context.contentResolver.openInputStream(uri)
                "file" -> uri.path?.let { File(it).inputStream() }
                else -> null
            } ?: return Result.failure(IllegalStateException("Fail tidak dapat dibuka."))

            val readResult = inputStream.use { stream ->
                readUtf8WithLimit(stream, MAX_EXTERNAL_FILE_BYTES)
            }

            Result.success(
                ExternalFilePayload(
                    name = resolvedName,
                    content = readResult.first,
                    sourceUri = uri.toString(),
                    truncated = readResult.second
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun writeToExternalUri(uriString: String, content: String): Result<Unit> {
        val uri = try {
            Uri.parse(uriString)
        } catch (e: Exception) {
            return Result.failure(e)
        }

        if (!isSafeExternalUri(uri)) {
            return Result.failure(SecurityException("URI tidak dibenarkan."))
        }

        return try {
            when (uri.scheme?.lowercase()) {
                "content" -> {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri, "w")
                        ?: return Result.failure(IllegalStateException("Tiada kebenaran menulis ke fail asal."))
                    out.use { stream ->
                        stream.write(content.toByteArray(StandardCharsets.UTF_8))
                        stream.flush()
                    }
                    Result.success(Unit)
                }
                "file" -> {
                    val path = uri.path ?: return Result.failure(IllegalArgumentException("Laluan fail tidak sah."))
                    File(path).writeText(content, StandardCharsets.UTF_8)
                    Result.success(Unit)
                }
                else -> Result.failure(SecurityException("Skema URI tidak disokong."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveFileName(uri: Uri): String {
        var candidate: String? = null

        if (uri.scheme.equals("content", ignoreCase = true)) {
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val colIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (colIdx >= 0) {
                            candidate = cursor.getString(colIdx)
                        }
                    }
                }
            } catch (_: Exception) {
                // Sandaran ke segmen laluan URI
            }
        }

        if (candidate.isNullOrBlank()) {
            candidate = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
        }

        val cleaned = sanitizeFileName(candidate.orEmpty())
        val baseName = cleaned.ifBlank { "Fail_Luar.txt" }

        if (!baseName.contains('.')) {
            val mime = try {
                context.contentResolver.getType(uri)?.lowercase().orEmpty()
            } catch (_: Exception) {
                ""
            }
            val uriLower = uri.toString().lowercase()
            return if (mime.contains("mp2t") || uriLower.contains("/video/") || uriLower.contains("mp2t")) {
                "$baseName.ts"
            } else {
                "$baseName.txt"
            }
        }

        return baseName
    }

    private fun readUtf8WithLimit(stream: InputStream, maxBytes: Int): Pair<String, Boolean> {
        val buffer = ByteArray(8192)
        val output = java.io.ByteArrayOutputStream()
        var total = 0
        var truncated = false

        while (true) {
            val remaining = maxBytes - total
            if (remaining <= 0) {
                if (stream.read() != -1) {
                    truncated = true
                }
                break
            }
            val bytesRead = stream.read(buffer, 0, minOf(buffer.size, remaining))
            if (bytesRead <= 0) break
            output.write(buffer, 0, bytesRead)
            total += bytesRead
        }

        return String(output.toByteArray(), StandardCharsets.UTF_8) to truncated
    }

    companion object {
        private const val WORKSPACE_FILENAME = "notemy_workspace.json"
        private const val MAX_EXTERNAL_FILE_BYTES = 10 * 1024 * 1024 // 10 MB

        fun sanitizeFileName(raw: String): String {
            return raw
                .trim()
                .replace("\\", "_")
                .replace("/", "_")
                .replace("..", "_")
                .filterNot { it.isISOControl() }
        }
    }
}
