package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

object AppExporter {

    suspend fun saveApkToMediaStoreDownloads(context: Context): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apkFile = File(context.applicationInfo.sourceDir)
                require(apkFile.exists()) { "Installed APK source not found." }
                val fileName = "MirzaHub_OmniVision3D_${System.currentTimeMillis() % 10000}.apk"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("Tidak dapat membuat file di folder Downloads.")
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(apkFile).use { input ->
                            input.copyTo(out)
                        }
                    } ?: error("Gagal menulis APK ke Downloads.")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Download/$fileName"
                } else {
                    error("Gunakan tombol 'Pilih Lokasi Simpan APK' pada Android versi ini.")
                }
            }
        }

    suspend fun copyInstalledApkToUri(context: Context, destinationUri: Uri): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apkPath = context.applicationInfo.sourceDir
                val sourceFile = File(apkPath)
                require(sourceFile.exists()) { "Installed APK source not found." }
                var bytesCopied = 0L
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        bytesCopied = input.copyTo(out)
                    }
                } ?: error("Unable to open destination file.")
                bytesCopied
            }
        }

    suspend fun writeTextToUri(context: Context, destinationUri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to write to destination file.")
            }
        }

    suspend fun createShareApkIntent(context: Context): Result<Intent> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apkFile = File(context.applicationInfo.sourceDir)
                require(apkFile.exists()) { "APK file unavailable." }
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val stagedApk = File(exportDir, "MirzaHub_OmniVision3D.apk")
                apkFile.copyTo(stagedApk, overwrite = true)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    stagedApk
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Mirza Hub OmniVision 3D (APK)")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }

    fun getAppPackageInfoSummary(context: Context): Pair<String, Long> {
        val apkFile = File(context.applicationInfo.sourceDir)
        val sizeBytes = if (apkFile.exists()) apkFile.length() else 0L
        val versionName = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
        return versionName to sizeBytes
    }
}
