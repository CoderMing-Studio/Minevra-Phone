package com.coderming.minevraphone.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ContactPhotoLoader {

    private val cache = LruCache<String, ImageBitmap>(64)

    suspend fun loadPhoto(context: Context, photoUri: String?): ImageBitmap? {
        if (photoUri.isNullOrBlank()) return null
        cache.get(photoUri)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(photoUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()?.also { bmp ->
                cache.put(photoUri, bmp)
            }
        }
    }

    suspend fun uriToJpegBytes(context: Context, uri: Uri, maxSizePx: Int = 512): ByteArray? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@runCatching null

                val scale = minOf(
                    1f,
                    maxSizePx.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1)
                )
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * scale).toInt().coerceAtLeast(1),
                        (raw.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    raw
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                if (scaled !== raw) scaled.recycle()
                raw.recycle()
                out.toByteArray()
            }.getOrNull()
        }
    }

    fun clearCacheFor(photoUri: String?) {
        if (!photoUri.isNullOrBlank()) cache.remove(photoUri)
    }
}
