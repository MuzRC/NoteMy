package com.muzrc.notemy.updater

import androidx.compose.runtime.Immutable

@Immutable
data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val releaseNotes: String
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: ReleaseInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFilePath: String,
        val autoInstallTriggered: Boolean
    ) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}
