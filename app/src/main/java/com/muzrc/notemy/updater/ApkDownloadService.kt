package com.muzrc.notemy.updater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.notemy.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Servis latar belakang (ForegroundService + Partial WakeLock) untuk muat turun kemas kini APK.
 * - Muat turun terus berjalan lancar walaupun skrin dimatikan (screen off).
 * - Mengesahkan semula hos HTTPS pada setiap lencongan (redirect) untuk keselamatan.
 * - Menulis ke fail sementara terlebih dahulu sebelum dipindahkan ke fail APK sasaran.
 * - Selepas muat turun tamat, mencetuskan pemasangan automatik satu-kali tanpa membekukan aplikasi.
 */
class ApkDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_CANCEL) {
            downloadJob?.cancel()
            isRunning.set(false)
            _state.value = UpdateUiState.Idle
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val url = intent?.getStringExtra(EXTRA_URL).orEmpty()
        val versionName = intent?.getStringExtra(EXTRA_VERSION).orEmpty()
        val tagName = intent?.getStringExtra(EXTRA_TAG).orEmpty()
        val fileName = intent?.getStringExtra(EXTRA_FILENAME).orEmpty()
        val expectedSize = intent?.getLongExtra(EXTRA_SIZE, 0L) ?: 0L
        val notes = intent?.getStringExtra(EXTRA_NOTES).orEmpty()

        if (url.isBlank() || !UpdateManager.isTrustedHttpsDownloadUrl(url)) {
            _state.value = UpdateUiState.Error("URL muat turun tidak sah atau tidak dipercayai.")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!isRunning.compareAndSet(false, true)) {
            return START_NOT_STICKY
        }

        val release = ReleaseInfo(
            versionName = versionName.ifBlank { "latest" },
            tagName = tagName.ifBlank { "v$versionName" },
            apkDownloadUrl = url,
            apkFileName = sanitizeApkFileName(fileName, versionName),
            apkSizeBytes = expectedSize,
            releaseNotes = notes
        )

        ensureNotificationChannel()
        startForegroundCompat(buildProgressNotification(release.versionName, 0, indeterminate = true))
        acquireWakeLock()

        downloadJob = serviceScope.launch {
            try {
                performDownload(release)
            } finally {
                releaseWakeLock()
                isRunning.set(false)
                stopForegroundCompat()
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun performDownload(release: ReleaseInfo) {
        val updatesDir = ApkInstaller.getUpdatesDir(applicationContext)
        ApkInstaller.cleanupOldApks(applicationContext)

        val tempFile = File(updatesDir, "${release.apkFileName}.part")
        val finalFile = File(updatesDir, release.apkFileName)

        _state.value = UpdateUiState.Downloading(
            release = release,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )

        var connection: HttpURLConnection? = null
        try {
            connection = openTrustedConnection(release.apkDownloadUrl)
            val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes

            var downloaded = 0L
            var lastReportedPct = -1
            var lastNotifTime = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val pct = if (contentLength > 0L) {
                            ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }

                        val now = System.currentTimeMillis()
                        if (pct != lastReportedPct || (now - lastNotifTime) >= 600L) {
                            lastReportedPct = pct
                            lastNotifTime = now
                            _state.value = UpdateUiState.Downloading(
                                release = release,
                                progressPercent = pct,
                                downloadedBytes = downloaded,
                                totalBytes = contentLength
                            )
                            updateNotification(
                                buildProgressNotification(
                                    versionName = release.versionName,
                                    progress = pct,
                                    indeterminate = contentLength <= 0L
                                )
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            if (!ApkInstaller.isValidCachedApk(applicationContext, finalFile)) {
                finalFile.delete()
                _state.value = UpdateUiState.Error("Fail APK yang dimuat turun tidak sah atau rosak.")
                return
            }

            // Cuba pasang automatik satu-kali sebaik sahaja muat turun selesai
            val launchResult = ApkInstaller.launchInstall(
                context = applicationContext,
                apkFile = finalFile,
                openPermissionSettingsIfNeeded = false
            )
            val autoLaunched = launchResult == InstallLaunchStatus.LAUNCHED

            _state.value = UpdateUiState.ReadyToInstall(
                release = release,
                apkFilePath = finalFile.absolutePath,
                autoInstallTriggered = autoLaunched
            )

            postReadyToInstallNotification(release.versionName, finalFile)
        } catch (_: Exception) {
            tempFile.delete()
            _state.value = UpdateUiState.Error("Muat turun kemas kini gagal atau terputus.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun openTrustedConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            if (!UpdateManager.isTrustedHttpsDownloadUrl(currentUrl)) {
                throw SecurityException("Hos muat turun tidak dibenarkan.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "NoteMy-Android-Updater")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location").orEmpty()
                conn.disconnect()
                if (location.isBlank()) throw IllegalStateException("Lencongan kosong.")
                currentUrl = URL(URL(currentUrl), location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                throw IllegalStateException("HTTP $code")
            }
        }
        throw IllegalStateException("Terlalu banyak lencongan muat turun.")
    }

    private fun sanitizeApkFileName(rawName: String, versionName: String): String {
        val cleaned = rawName.trim()
            .replace("/", "_")
            .replace("\\", "_")
            .replace("..", "_")
            .filter { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
        return if (cleaned.endsWith(".apk", ignoreCase = true) && cleaned.length > 4) {
            cleaned
        } else {
            "NoteMy-v${versionName.ifBlank { "update" }}.apk"
        }
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NoteMy:ApkDownloadWakeLock").apply {
                setReferenceCounted(false)
                acquire(WAKELOCK_TIMEOUT_MS)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Kemas Kini NoteMy",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status muat turun dan pemasangan kemas kini aplikasi NoteMy."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildProgressNotification(
        versionName: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPi = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, ApkDownloadService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPi = PendingIntent.getService(
            this,
            101,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Memuat turun NoteMy v$versionName")
            .setContentText(if (indeterminate) "Menyambung..." else "$progress% • Berjalan walaupun skrin padam")
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, progress, indeterminate)
            .setContentIntent(contentPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Batal", cancelPi)
            .build()
    }

    private fun postReadyToInstallNotification(versionName: String, apkFile: File) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val installIntent = ApkInstaller.buildInstallIntent(applicationContext, apkFile)
            ?: Intent(this, MainActivity::class.java)
        val installPi = PendingIntent.getActivity(
            this,
            102,
            installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("NoteMy v$versionName sedia dipasang")
            .setContentText("Ketik untuk memasang kemas kini sekarang.")
            .setAutoCancel(true)
            .setContentIntent(installPi)
            .build()

        nm.notify(READY_NOTIFICATION_ID, notif)
    }

    private fun updateNotification(notification: Notification) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(PROGRESS_NOTIFICATION_ID, notification)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PROGRESS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(PROGRESS_NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "notemy_app_updater"
        private const val PROGRESS_NOTIFICATION_ID = 4101
        private const val READY_NOTIFICATION_ID = 4102
        private const val MAX_REDIRECTS = 5
        private const val WAKELOCK_TIMEOUT_MS = 15L * 60L * 1000L // 15 minit maksimum

        private const val ACTION_CANCEL = "com.muzrc.notemy.updater.ACTION_CANCEL"
        private const val EXTRA_URL = "extra_url"
        private const val EXTRA_VERSION = "extra_version"
        private const val EXTRA_TAG = "extra_tag"
        private const val EXTRA_FILENAME = "extra_filename"
        private const val EXTRA_SIZE = "extra_size"
        private const val EXTRA_NOTES = "extra_notes"

        private val isRunning = AtomicBoolean(false)
        private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
        val state: StateFlow<UpdateUiState> = _state.asStateFlow()

        fun startDownload(context: Context, release: ReleaseInfo) {
            val intent = Intent(context, ApkDownloadService::class.java).apply {
                putExtra(EXTRA_URL, release.apkDownloadUrl)
                putExtra(EXTRA_VERSION, release.versionName)
                putExtra(EXTRA_TAG, release.tagName)
                putExtra(EXTRA_FILENAME, release.apkFileName)
                putExtra(EXTRA_SIZE, release.apkSizeBytes)
                putExtra(EXTRA_NOTES, release.releaseNotes)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context, ApkDownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }

        fun setState(newState: UpdateUiState) {
            _state.value = newState
        }
    }
}
