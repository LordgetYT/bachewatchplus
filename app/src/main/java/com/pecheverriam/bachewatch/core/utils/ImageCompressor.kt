package com.pecheverriam.bachewatch.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.roundToInt

object ImageCompressor {

    /**
     * Compresses and rescales an image from a Uri, saving the output to a temporary cache file.
     * Scale logic guarantees that the max dimension (width or height) will not exceed [maxDimension] pixels.
     */
    fun compressImage(context: Context, imageUri: Uri, maxDimension: Int = 1080, quality: Int = 80): File? {
        val contentResolver = context.contentResolver
        var inputStream: InputStream? = null
        try {
            inputStream = contentResolver.openInputStream(imageUri)
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream?.close()

            val width = options.outWidth
            val height = options.outHeight
            var inSampleSize = 1
            if (width > maxDimension || height > maxDimension) {
                val halfWidth = width / 2
                val halfHeight = height / 2
                while (halfWidth / inSampleSize >= maxDimension && halfHeight / inSampleSize >= maxDimension) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            inputStream = contentResolver.openInputStream(imageUri)
            val scaledBitmap = BitmapFactory.decodeStream(inputStream, null, decodeOptions) ?: return null
            inputStream?.close()

            val finalBitmap = if (scaledBitmap.width > maxDimension || scaledBitmap.height > maxDimension) {
                val ratio = scaledBitmap.width.toFloat() / scaledBitmap.height.toFloat()
                val targetWidth: Int
                val targetHeight: Int
                if (scaledBitmap.width > scaledBitmap.height) {
                    targetWidth = maxDimension
                    targetHeight = (maxDimension / ratio).roundToInt()
                } else {
                    targetHeight = maxDimension
                    targetWidth = (maxDimension * ratio).roundToInt()
                }
                val resized = Bitmap.createScaledBitmap(scaledBitmap, targetWidth, targetHeight, true)
                if (resized != scaledBitmap) {
                    scaledBitmap.recycle()
                }
                resized
            } else {
                scaledBitmap
            }

            val cacheDir = context.cacheDir
            val compressedFile = File(cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(compressedFile)
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            outputStream.flush()
            outputStream.close()
            finalBitmap.recycle()

            return compressedFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        } finally {
            try {
                inputStream?.close()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
}
