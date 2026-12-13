package com.setoskins.thermal.ui.component

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.setoskins.thermal.data.UpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * 更新弹窗 + 应用内下载的控制器。
 *
 * 点击「立即更新」后在弹窗内显示下载进度；到 100% 后按钮变为「安装」，由用户点击后
 * 调起系统安装器（不自动安装）。若 Release 中没有 .apk 附件或未授予安装权限，
 * 则给出提示或回退到浏览器打开 Release 页。
 */
@Composable
fun UpdateDialogHost(
    show: Boolean,
    info: UpdateManager.UpdateInfo?,
    isZh: Boolean,
    onClose: () -> Unit,
    onCloseStart: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var progress by remember { mutableStateOf<Float?>(null) }
    var detail by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var installReady by remember { mutableStateOf(false) }
    var apkFile by remember { mutableStateOf<File?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    fun resetState() {
        downloadJob?.cancel()
        downloadJob = null
        isDownloading = false
        progress = null
        detail = null
        error = null
        installReady = false
        apkFile = null
    }

    LaunchedEffect(show) {
        if (show) {
            resetState()
        } else {
            downloadJob?.cancel()
            downloadJob = null
            isDownloading = false
        }
    }

    val startDownload: () -> Unit = {
        val apkUrl = info?.apkUrl.orEmpty()
        when {
            apkUrl.isBlank() -> {
                // 没有 APK 附件，退回浏览器打开 Release 页面
                val pageUrl = info?.downloadUrl.orEmpty()
                if (pageUrl.isNotBlank()) {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                } else {
                    Toast.makeText(
                        context,
                        if (isZh) "未找到下载地址" else "No download URL",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                onCloseStart()
                onClose()
            }

            !UpdateManager.canInstallPackages(context) -> {
                UpdateManager.openInstallPermissionSettings(context)
                error = if (isZh) {
                    "请先允许「安装未知应用」，返回后点击重试"
                } else {
                    "Allow \"Install unknown apps\" first, then retry"
                }
            }

            else -> {
                error = null
                installReady = false
                apkFile = null
                progress = 0f
                isDownloading = true
                detail = null
                downloadJob = scope.launch {
                    try {
                        val apk = UpdateManager.downloadApk(
                            context = context,
                            url = apkUrl,
                            expectedSize = info?.apkSize ?: 0L
                        ) { downloaded, total ->
                            progress = if (total > 0) {
                                (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            detail = if (total > 0) {
                                "${formatSize(downloaded)} / ${formatSize(total)}"
                            } else {
                                formatSize(downloaded)
                            }
                        }
                        // 下载完成，停在 100%，等用户手动点「安装」
                        progress = 1f
                        isDownloading = false
                        installReady = true
                        apkFile = apk
                        detail = formatSize(apk.length())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        isDownloading = false
                        progress = null
                        detail = null
                        error = (e.message ?: "").ifBlank {
                            if (isZh) "下载失败，请重试" else "Download failed, please retry"
                        }
                    }
                }
            }
        }
    }

    val installNow: () -> Unit = {
        val apk = apkFile
        if (apk == null || !apk.exists()) {
            resetState()
            error = if (isZh) "安装包已失效，请重新下载" else "Package missing, download again"
        } else if (!UpdateManager.canInstallPackages(context)) {
            UpdateManager.openInstallPermissionSettings(context)
            error = if (isZh) {
                "请先允许「安装未知应用」，返回后点击重试"
            } else {
                "Allow \"Install unknown apps\" first, then retry"
            }
        } else {
            try {
                UpdateManager.installApk(context, apk)
                onCloseStart()
                onClose()
            } catch (e: Exception) {
                error = (e.message ?: "").ifBlank {
                    if (isZh) "无法调起安装器" else "Unable to launch installer"
                }
            }
        }
    }

    UpdateDialog(
        show = show,
        version = info?.latestVersion ?: "",
        releaseNotes = info?.releaseNotes ?: "",
        isZh = isZh,
        downloadProgress = progress,
        isDownloading = isDownloading,
        installReady = installReady,
        downloadDetail = detail,
        errorMessage = error,
        onConfirm = { if (installReady) installNow() else startDownload() },
        onDismissStart = {
            // 关闭动画期间中断下载，但保留当前进度显示，避免画面闪回
            downloadJob?.cancel()
            downloadJob = null
            isDownloading = false
            onCloseStart()
        },
        onDismiss = {
            resetState()
            onClose()
        }
    )
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / 1024f / 1024f)
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024f)
    else -> "$bytes B"
}
