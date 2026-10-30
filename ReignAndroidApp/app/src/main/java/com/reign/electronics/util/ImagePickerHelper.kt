package com.reign.electronics.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImagePickerHelper {

    fun saveBitmapToFile(context: Context, bitmap: Bitmap, prefix: String = "photo"): String {
        return try {
            val directory = File(context.filesDir, "uploaded_images").apply {
                if (!exists()) mkdirs()
            }
            val fileName = "${prefix}_${System.currentTimeMillis()}.jpg"
            val file = File(directory, fileName)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    fun copyUriToInternalStorage(context: Context, sourceUri: Uri, prefix: String = "gallery"): String {
        return try {
            val directory = File(context.filesDir, "uploaded_images").apply {
                if (!exists()) mkdirs()
            }
            val fileName = "${prefix}_${System.currentTimeMillis()}.jpg"
            val file = File(directory, fileName)

            val inputStream: InputStream? = context.contentResolver.openInputStream(sourceUri)
            val outputStream = FileOutputStream(file)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            e.printStackTrace()
            sourceUri.toString()
        }
    }
}
