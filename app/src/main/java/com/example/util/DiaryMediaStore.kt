package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Permanent local media storage for Meu Diário photos and videos.
 * Copies selected gallery files into private app storage (filesDir/diary_media) so media never
 * disappears after reboot or temporary URI revocation, provides FileProvider URIs for camera photo
 * and video capture, and renders cropped/framed JPEGs before saving.
 */
object DiaryMediaStore {

    private const val MEDIA_DIR = "diary_media"

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, MEDIA_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun createCameraPhotoTarget(context: Context): Pair<File, Uri> {
        val file = File(mediaDir(context), "cam_img_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun createCameraVideoTarget(context: Context): Pair<File, Uri> {
        val file = File(mediaDir(context), "cam_vid_${UUID.randomUUID()}.mp4")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun toFileUriString(file: File): String = Uri.fromFile(file).toString()

    suspend fun copyMediaToPermanentStorage(
        context: Context,
        sourceUri: Uri,
        isVideo: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            // If already stored inside our permanent diary_media directory, reuse directly without duplicating
            if (sourceUri.scheme == "file") {
                val existing = File(sourceUri.path ?: "")
                if (existing.exists() && existing.parentFile?.name == MEDIA_DIR) {
                    return@runCatching Uri.fromFile(existing).toString()
                }
            }

            val mime = context.contentResolver.getType(sourceUri)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: if (isVideo) "mp4" else "jpg"
            val prefix = if (isVideo) "vid_" else "img_"
            val destFile = File(mediaDir(context), "${prefix}${UUID.randomUUID()}.$ext")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: error("Não foi possível ler o arquivo selecionado.")

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                error("O arquivo salvo está vazio.")
            }

            Uri.fromFile(destFile).toString()
        }
    }

    /**
     * Renders a user-framed & zoomed photo (from the interactive crop dialog) into a crisp
     * permanent JPEG in filesDir/diary_media so framing is preserved everywhere in the app.
     */
    suspend fun saveFramedPhoto(
        context: Context,
        sourceUri: Uri,
        scale: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        aspectRatio: Float = 1f
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampledBitmap(context, sourceUri, maxDimension = 1600)
                ?: error("Não foi possível carregar a imagem para enquadramento.")

            val outWidth = 1080
            val outHeight = (outWidth / aspectRatio).toInt().coerceIn(640, 1440)
            val resultBitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(resultBitmap)

            // Center-crop base scale so image always fills frame at scale = 1.0f
            val baseScale = maxOf(
                outWidth.toFloat() / bitmap.width.toFloat(),
                outHeight.toFloat() / bitmap.height.toFloat()
            )
            val finalScale = baseScale * scale.coerceIn(1f, 3.5f)
            val scaledW = bitmap.width * finalScale
            val scaledH = bitmap.height * finalScale

            val dx = (outWidth - scaledW) / 2f + offsetXFraction * outWidth
            val dy = (outHeight - scaledH) / 2f + offsetYFraction * outHeight

            val matrix = Matrix().apply {
                postScale(finalScale, finalScale)
                postTranslate(dx, dy)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bitmap, matrix, paint)
            bitmap.recycle()

            val destFile = File(mediaDir(context), "framed_${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { fos ->
                resultBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            resultBitmap.recycle()

            Uri.fromFile(destFile).toString()
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, optsBounds) }
        val w = optsBounds.outWidth
        val h = optsBounds.outHeight
        if (w <= 0 || h <= 0) return null

        var inSampleSize = 1
        while (w / inSampleSize > maxDimension * 2 || h / inSampleSize > maxDimension * 2) {
            inSampleSize *= 2
        }
        val optsDecode = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return openUriStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, optsDecode) }
    }

    private fun openUriStream(context: Context, uri: Uri) = when (uri.scheme) {
        "file" -> File(uri.path ?: "").takeIf { it.exists() }?.inputStream()
        else -> context.contentResolver.openInputStream(uri)
    }

    fun parseExtraUris(encoded: String): List<String> =
        encoded.split("|").map { it.trim() }.filter { it.isNotBlank() }

    fun encodeExtraUris(list: List<String>): String =
        list.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString("|")
}
