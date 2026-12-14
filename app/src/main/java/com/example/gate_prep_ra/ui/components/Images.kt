package com.example.gate_prep_ra.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

private object BitmapCache {
    // Small cache so thumbnails don't re-decode while scrolling.
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

/** Decodes [file] scaled down so its longer side is about [maxSize] px. Honors EXIF rotation. */
fun decodeScaled(file: File, maxSize: Int): Bitmap? = try {
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        val longest = max(info.size.width, info.size.height)
        var sample = 1
        while (longest / (sample * 2) >= maxSize) sample *= 2
        decoder.setTargetSampleSize(sample)
    }
} catch (e: Exception) {
    Log.w("Images", "Cannot decode ${file.name}", e)
    null
} catch (e: OutOfMemoryError) {
    Log.w("Images", "Out of memory decoding ${file.name}", e)
    null
}

sealed interface ImageLoad {
    data object Loading : ImageLoad
    data object Failed : ImageLoad
    data class Ready(val bitmap: ImageBitmap) : ImageLoad
}

/** Loads an image off the main thread, telling "still loading" apart from "can't be read". */
@Composable
fun rememberImage(file: File, maxSize: Int): ImageLoad {
    val key = "${file.path}@$maxSize"
    val initial = BitmapCache.get(key)?.let { ImageLoad.Ready(it.asImageBitmap()) } ?: ImageLoad.Loading
    val image by produceState<ImageLoad>(initialValue = initial, key) {
        if (value is ImageLoad.Loading) {
            val bitmap = withContext(Dispatchers.IO) {
                decodeScaled(file, maxSize)?.also { BitmapCache.put(key, it) }
            }
            value = bitmap?.let { ImageLoad.Ready(it.asImageBitmap()) } ?: ImageLoad.Failed
        }
    }
    return image
}
