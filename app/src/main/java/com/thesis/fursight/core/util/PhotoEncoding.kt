package com.thesis.fursight.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream

/**
 * Reads a picked photo, scales its longest side to [maxDimension], applies the EXIF rotation
 * and compresses it to a JPEG no larger than [maxBytes]. Stripping EXIF this way also drops
 * location metadata before the file leaves the phone.
 */
fun encodePhotoAsJpeg(context: Context, uri: Uri, maxBytes: Int, maxDimension: Int = 1600): ByteArray {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    (resolver.openInputStream(uri) ?: error("Could not open photo")).use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Could not read photo")
    val sample = generateSequence(1) { it * 2 }.first { maxOf(bounds.outWidth, bounds.outHeight) / it <= maxDimension }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: error("Could not read photo")
    val orientation = resolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val image = if (degrees == 0f) decoded else {
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height,
            Matrix().apply { postRotate(degrees) }, true).also { decoded.recycle() }
    }
    try {
        var quality = 86
        var bytes: ByteArray
        do {
            val output = ByteArrayOutputStream()
            image.compress(Bitmap.CompressFormat.JPEG, quality, output)
            bytes = output.toByteArray()
            quality -= 12
        } while (bytes.size > maxBytes && quality >= 38)
        if (bytes.size > maxBytes) error("Photo is too large. Choose a smaller image.")
        return bytes
    } finally {
        image.recycle()
    }
}
