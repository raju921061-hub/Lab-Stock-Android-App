package com.example.utils

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream

object ExportStorageHelper {
  const val MIME_PDF = "application/pdf"
  const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

  data class SavedExportResult(
    val uri: Uri,
    val displayLocation: String,
    val shareFile: File,
    val mimeType: String,
    val fileName: String,
  )

  fun saveToDownloads(
    context: Context,
    fileName: String,
    mimeType: String,
    writeContent: (OutputStream) -> Unit,
  ): Result<SavedExportResult> =
    runCatching {
      val buffer = java.io.ByteArrayOutputStream()
      writeContent(buffer)
      buffer.flush()
      val payload = buffer.toByteArray()
      check(payload.isNotEmpty()) { "Generated report file is empty." }

      val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
      pruneOldExports(exportsDir)

      val internalFile = File(exportsDir, fileName)
      try {
        internalFile.outputStream().use { out ->
          out.write(payload)
          out.flush()
        }
      } catch (e: Exception) {
        runCatching { internalFile.delete() }
        throw e
      }
      check(internalFile.exists() && internalFile.length() > 0L) {
        "Generated report file is empty."
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values =
          ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/LabStock")
            put(MediaStore.Downloads.IS_PENDING, 1)
          }
        val resolver = context.contentResolver
        val collectionUri =
          MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val insertedUri =
          runCatching { resolver.insert(collectionUri, values) }.getOrNull()
            ?: runCatching {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
              }
              .getOrNull()

        if (insertedUri != null) {
          val copyResult =
            runCatching {
              resolver.openOutputStream(insertedUri)?.use { out ->
                out.write(payload)
                out.flush()
              } ?: error("Unable to open Downloads output stream.")
              val doneValues =
                ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
              resolver.update(insertedUri, doneValues, null, null)
            }
          if (copyResult.isSuccess) {
            return@runCatching SavedExportResult(
              uri = insertedUri,
              displayLocation = "Downloads/LabStock/$fileName",
              shareFile = internalFile,
              mimeType = mimeType,
              fileName = fileName,
            )
          } else {
            runCatching { resolver.delete(insertedUri, null, null) }
          }
        }
      }

      val externalDownloadDir =
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { dir ->
          File(dir, "LabStock").apply { mkdirs() }
        }
      val shareTarget =
        if (externalDownloadDir != null && externalDownloadDir.exists()) {
          runCatching {
              File(externalDownloadDir, fileName).apply {
                outputStream().use { out ->
                  out.write(payload)
                  out.flush()
                }
              }
            }
            .getOrNull()
            ?.takeIf { it.exists() && it.length() > 0L } ?: internalFile
        } else {
          internalFile
        }

      val providerUri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareTarget)
      SavedExportResult(
        uri = providerUri,
        displayLocation =
          if (shareTarget != internalFile) "Download/LabStock/$fileName" else fileName,
        shareFile = shareTarget,
        mimeType = mimeType,
        fileName = fileName,
      )
    }

  fun openExportedFile(
    context: Context,
    file: File?,
    uri: Uri?,
    mimeType: String,
    noViewerMessage: String,
  ): Result<Unit> =
    runCatching {
      val resolvedUri =
        when {
          file != null && file.exists() ->
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
          uri != null -> uri
          else -> error("Exported file is missing.")
        }
      val intent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(resolvedUri, mimeType)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          clipData = ClipData.newRawUri(null, resolvedUri)
        }
      try {
        context.startActivity(intent)
      } catch (_: ActivityNotFoundException) {
        throw IllegalStateException(noViewerMessage)
      }
    }

  fun shareExportedFile(
    context: Context,
    file: File,
    mimeType: String,
    chooserTitle: String,
  ): Result<Unit> =
    runCatching {
      val contentUri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent =
        Intent(Intent.ACTION_SEND).apply {
          type = mimeType
          putExtra(Intent.EXTRA_STREAM, contentUri)
          clipData = ClipData.newRawUri(null, contentUri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser =
        Intent.createChooser(intent, chooserTitle).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(chooser)
    }

  private fun pruneOldExports(dir: File) {
    val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
    if (files.size > 24) {
      files.drop(24).forEach { runCatching { it.delete() } }
    }
  }
}
