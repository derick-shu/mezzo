package com.customizebeat.app.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.IOException

object ImageSaver {

    private fun getMimeType(fileName: String): String {
        return when (fileName.substringAfterLast('.')) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
    }

    fun saveImageToGallery(context:Context,fileName: String, bytes: ByteArray): Uri? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, getMimeType(fileName))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/DownloadedImages")
            }
        }

        return try {
            val uri = resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )
            uri?.let {
                resolver.openOutputStream(it)?.use { os ->
                    os.write(bytes)
                }
            }
            uri
        } catch (e: IOException) {
            null
        }
    }
}