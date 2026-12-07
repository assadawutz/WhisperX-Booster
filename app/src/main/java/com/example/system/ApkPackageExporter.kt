package com.example.system

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class InstalledPackageSummary(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val baseApkBytes: Long,
    val splitCount: Int
) {
    val formattedSizeMb: String
        get() = if (baseApkBytes > 0L) {
            "%.1f MB".format(baseApkBytes / (1024.0 * 1024.0))
        } else {
            "Ready"
        }
}

data class PackageExportResult(
    val success: Boolean,
    val bytesWritten: Long,
    val message: String
)

object ApkPackageExporter {

    private val prettyJson = Json { prettyPrint = true }

    fun inspectInstalledPackage(context: Context): InstalledPackageSummary {
        val pkgName = context.packageName
        val appInfo = context.applicationInfo
        val baseFile = appInfo.sourceDir?.let(::File)
        val baseSize = if (baseFile != null && baseFile.exists()) baseFile.length() else 0L
        val splitCount = appInfo.splitSourceDirs?.size ?: 0

        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkgName, 0)
            }
        }.getOrNull()

        val verName = pkgInfo?.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        val verCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
        } else {
            1L
        }

        return InstalledPackageSummary(
            packageName = pkgName,
            versionName = verName,
            versionCode = verCode,
            baseApkBytes = baseSize,
            splitCount = splitCount
        )
    }

    fun buildXapkManifestJson(
        packageName: String,
        appName: String,
        versionCode: Long,
        versionName: String,
        splitApkFileNames: List<String> = emptyList()
    ): String {
        val splits = buildJsonArray {
            addJsonObject {
                put("file", "base.apk")
                put("id", "base")
            }
            splitApkFileNames.forEachIndexed { idx, fileName ->
                addJsonObject {
                    put("file", fileName)
                    put("id", "split_$idx")
                }
            }
        }
        val root = buildJsonObject {
            put("xapk_version", 2)
            put("package_name", packageName)
            put("name", appName)
            put("version_code", versionCode.toString())
            put("version_name", versionName)
            put("min_sdk_version", "24")
            put("target_sdk_version", "36")
            put("split_apks", splits)
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    suspend fun exportApkToUri(context: Context, destinationUri: Uri): PackageExportResult =
        withContext(Dispatchers.IO) {
            val sourcePath = context.applicationInfo.sourceDir
            val sourceFile = sourcePath?.let(::File)
            if (sourceFile == null || !sourceFile.exists() || !sourceFile.canRead()) {
                return@withContext PackageExportResult(
                    success = false,
                    bytesWritten = 0L,
                    message = "Base APK file is unavailable on this runtime."
                )
            }

            runCatching {
                var totalCopied = 0L
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    BufferedInputStream(FileInputStream(sourceFile), 32 * 1024).use { input ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            totalCopied += read
                        }
                        out.flush()
                    }
                } ?: error("Unable to open destination output stream.")

                val mb = "%.2f".format(totalCopied / (1024.0 * 1024.0))
                PackageExportResult(
                    success = true,
                    bytesWritten = totalCopied,
                    message = "Saved GT50 Booster APK ($mb MB) to selected storage."
                )
            }.getOrElse { err ->
                PackageExportResult(
                    success = false,
                    bytesWritten = 0L,
                    message = err.localizedMessage ?: "Failed to export APK."
                )
            }
        }

    suspend fun exportXapkToUri(
        context: Context,
        destinationUri: Uri,
        appName: String,
        loadoutsJson: String
    ): PackageExportResult = withContext(Dispatchers.IO) {
        val summary = inspectInstalledPackage(context)
        val appInfo = context.applicationInfo
        val baseFile = appInfo.sourceDir?.let(::File)
        val splitFiles = appInfo.splitSourceDirs
            ?.map(::File)
            ?.filter { it.exists() && it.canRead() }
            ?: emptyList()

        runCatching {
            context.contentResolver.openOutputStream(destinationUri)?.use { rawOut ->
                ZipOutputStream(rawOut).use { zip ->
                    val manifestJson = buildXapkManifestJson(
                        packageName = summary.packageName,
                        appName = appName,
                        versionCode = summary.versionCode,
                        versionName = summary.versionName,
                        splitApkFileNames = splitFiles.map { it.name }
                    )
                    zip.putNextEntry(ZipEntry("manifest.json"))
                    zip.write(manifestJson.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    zip.putNextEntry(ZipEntry("gt50_loadouts.json"))
                    zip.write(loadoutsJson.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    if (baseFile != null && baseFile.exists() && baseFile.canRead()) {
                        writeFileEntry(zip, "base.apk", baseFile)
                    }
                    splitFiles.forEach { splitFile ->
                        writeFileEntry(zip, splitFile.name, splitFile)
                    }
                    zip.flush()
                }
            } ?: error("Unable to open destination output stream.")

            val sizeBytes = runCatching {
                context.contentResolver.openAssetFileDescriptor(destinationUri, "r")?.use { it.length }
            }.getOrNull() ?: 0L
            val mbLabel = if (sizeBytes > 0L) {
                "%.2f MB".format(sizeBytes / (1024.0 * 1024.0))
            } else {
                "ready"
            }
            PackageExportResult(
                success = true,
                bytesWritten = sizeBytes,
                message = "Saved GT50 Booster XAPK bundle ($mbLabel) with APK + ROV loadouts."
            )
        }.getOrElse { err ->
            PackageExportResult(
                success = false,
                bytesWritten = 0L,
                message = err.localizedMessage ?: "Failed to export XAPK bundle."
            )
        }
    }

    private fun writeFileEntry(zip: ZipOutputStream, entryName: String, file: File) {
        zip.putNextEntry(ZipEntry(entryName))
        BufferedInputStream(FileInputStream(file), 32 * 1024).use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                zip.write(buffer, 0, read)
            }
        }
        zip.closeEntry()
    }
}
