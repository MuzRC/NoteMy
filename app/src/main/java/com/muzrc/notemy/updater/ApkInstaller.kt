package com.muzrc.notemy.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.RandomAccessFile

enum class InstallLaunchStatus {
    LAUNCHED,
    PERMISSION_REQUIRED,
    INVALID_APK,
    FAILED
}

/**
 * Pengendali pemasangan APK natif bebas install freeze.
 * - Mengesahkan lokasi fail berada dalam cache/updates/ dan mempunyai kepala arkib ZIP/APK ('P','K').
 * - Menggunakan FileProvider berizin sementara (FLAG_GRANT_READ_URI_PERMISSION) serta Handler
 *   pada Main Looper supaya skrin UI tidak tersekat semasa melancarkan pemasang sistem Android.
 */
object ApkInstaller {

    private const val UPDATES_SUBDIR = "updates"
    private const val APK_MIME = "application/vnd.android.package-archive"

    fun getUpdatesDir(context: Context): File {
        return File(context.cacheDir, UPDATES_SUBDIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun cleanupOldApks(context: Context, keepFileName: String? = null) {
        val dir = getUpdatesDir(context)
        dir.listFiles()?.forEach { f ->
            if (f.isFile && (keepFileName == null || f.name != keepFileName)) {
                f.delete()
            }
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent? {
        if (!isValidCachedApk(context, apkFile)) return null

        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, apkFile)

        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun launchInstall(
        context: Context,
        apkFile: File,
        openPermissionSettingsIfNeeded: Boolean = false
    ): InstallLaunchStatus {
        if (!isValidCachedApk(context, apkFile)) {
            return InstallLaunchStatus.INVALID_APK
        }

        if (!canRequestPackageInstalls(context)) {
            if (openPermissionSettingsIfNeeded) {
                Handler(Looper.getMainLooper()).post {
                    try {
                        context.startActivity(buildUnknownSourcesSettingsIntent(context))
                    } catch (_: Exception) {
                    }
                }
            }
            return InstallLaunchStatus.PERMISSION_REQUIRED
        }

        val installIntent = buildInstallIntent(context, apkFile)
            ?: return InstallLaunchStatus.INVALID_APK

        return try {
            Handler(Looper.getMainLooper()).post {
                try {
                    context.startActivity(installIntent)
                } catch (_: Exception) {
                }
            }
            InstallLaunchStatus.LAUNCHED
        } catch (_: Exception) {
            InstallLaunchStatus.FAILED
        }
    }

    fun isValidCachedApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() < 1024L) {
            return false
        }

        // Pastikan fail berada di dalam cache/updates/ sahaja
        val canonicalDir = try {
            getUpdatesDir(context).canonicalPath
        } catch (_: Exception) {
            return false
        }
        val canonicalFile = try {
            apkFile.canonicalPath
        } catch (_: Exception) {
            return false
        }
        if (!canonicalFile.startsWith(canonicalDir)) {
            return false
        }

        // Sahkan kepala magic ZIP/APK (0x50 0x4B = "PK")
        return try {
            RandomAccessFile(apkFile, "r").use { raf ->
                val b0 = raf.read()
                val b1 = raf.read()
                b0 == 0x50 && b1 == 0x4B
            }
        } catch (_: Exception) {
            false
        }
    }
}
