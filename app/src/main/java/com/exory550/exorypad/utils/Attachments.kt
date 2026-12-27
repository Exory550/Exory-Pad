package com.exory550.exorypad.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.util.UUID

/** Images and recordings live in app-private storage; the database only keeps their file names. */
object Attachments {
    private const val MAX_IMAGE_SIZE = 2048

    fun file(context: Context, name: String): File {
        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        return File(dir, File(name).name)
    }

    fun newName(extension: String) = "${UUID.randomUUID()}.$extension"

    fun delete(context: Context, names: List<String>) =
        names.filter { it.isNotEmpty() }.forEach { file(context, it).delete() }

    /**
     * Copies a picked image as an upright, downscaled JPEG. Re-encoding also drops
     * EXIF metadata such as the location where a photo was taken.
     */
    fun importImage(context: Context, uri: Uri): String? = try {
        val temp = File.createTempFile("import", null, context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)!!.use { input ->
                temp.outputStream().use { input.copyTo(it) }
            }

            val rotation = when (
                ExifInterface(temp.path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            decodeImage(temp, MAX_IMAGE_SIZE)?.let { source ->
                val matrix = Matrix().apply { postRotate(rotation) }
                val upright = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
                val opaque = Bitmap.createBitmap(upright.width, upright.height, Bitmap.Config.ARGB_8888)
                Canvas(opaque).apply {
                    drawColor(Color.WHITE)
                    drawBitmap(upright, 0f, 0f, null)
                }

                val name = newName("jpg")
                file(context, name).outputStream().use {
                    opaque.compress(Bitmap.CompressFormat.JPEG, 90, it)
                }
                name
            }
        } finally {
            temp.delete()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }

    fun decodeImage(file: File, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSize) sample *= 2

        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
