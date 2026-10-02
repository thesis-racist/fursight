package com.thesis.fursight.core.ui.media

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

data class CameraCapture(val uri: Uri, val file: File)

fun createCameraCapture(context: Context): CameraCapture {
    val directory = File(context.cacheDir, "captures").apply { mkdirs() }
    val file = File.createTempFile("pet_", ".jpg", directory)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    return CameraCapture(uri, file)
}
