package com.example.myapplication.core.common

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.ResponseBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class SavedExportFile(
    val fileName: String,
    val uri: Uri,
    val mimeType: String = AppConstants.EXCEL_MIME_TYPE
)

@Singleton
class ExportFileSaver @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun extractFileName(contentDisposition: String?, fallbackName: String): String {
        if (contentDisposition.isNullOrBlank()) return fallbackName
        val utf8Match = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE)
            .find(contentDisposition)
            ?.groupValues?.getOrNull(1)
        if (!utf8Match.isNullOrBlank()) {
            return Uri.decode(utf8Match).trim('"')
        }
        val plainMatch = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
            .find(contentDisposition)
            ?.groupValues?.getOrNull(1)
        return plainMatch?.trim('"')?.takeIf { it.isNotBlank() } ?: fallbackName
    }

    fun saveExportStream(
        body: ResponseBody,
        fileName: String
    ): SavedExportFile {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(body, safeName)
        } else {
            saveViaAppDownloads(body, safeName)
        }
    }

    private fun saveViaMediaStore(
        body: ResponseBody,
        fileName: String
    ): SavedExportFile {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, AppConstants.EXCEL_MIME_TYPE)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return saveViaCache(body, fileName)

        return try {
            resolver.openOutputStream(uri)?.use { out ->
                body.byteStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SavedExportFile(fileName = fileName, uri = uri)
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }

    private fun saveViaAppDownloads(
        body: ResponseBody,
        fileName: String
    ): SavedExportFile {
        val targetDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.cacheDir, "exports")
        if (!targetDir.exists()) targetDir.mkdirs()
        val targetFile = File(targetDir, fileName)
        body.byteStream().use { input ->
            targetFile.outputStream().use { output -> input.copyTo(output) }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )
        return SavedExportFile(fileName = fileName, uri = uri)
    }

    private fun saveViaCache(
        body: ResponseBody,
        fileName: String
    ): SavedExportFile {
        val cacheExports = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(cacheExports, fileName)
        body.byteStream().use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return SavedExportFile(fileName = fileName, uri = uri)
    }
}