package com.customizebeat.app.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

object FileUtils {
    fun compressToTargetSize(bitmap: Bitmap, maxSizeKB: Int): Bitmap {
        val output = ByteArrayOutputStream()
        var quality = 100
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
        while (output.toByteArray().size / 1024 > maxSizeKB && quality > 10) {
            output.reset()
            quality -= 5
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
        }
        return BitmapFactory.decodeStream(ByteArrayInputStream(output.toByteArray()))
    }

    /**
     * Convert a Bitmap to an InputStream
     * @param format Image format (JPEG by default)
     * @param quality Compression quality (0-100)
     */
    fun Bitmap.toInputStream(
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 90
    ): InputStream {
        return try {
            val byteArrayOutputStream = ByteArrayOutputStream()
            this.compress(format, quality, byteArrayOutputStream)
            val result = ByteArrayInputStream(byteArrayOutputStream.toByteArray())
            byteArrayOutputStream.reset()
            result
        } finally {
            this.recycle()
        }
    }
}


