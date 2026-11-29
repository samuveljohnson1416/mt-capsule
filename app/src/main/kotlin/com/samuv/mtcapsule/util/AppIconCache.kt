package com.samuv.mtcapsule.util

import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/**
 * In-memory LRU cache for launcher app icons so Shortcut and Notification cards
 * avoid repeated Drawable-to-Bitmap allocations during recomposition.
 */
object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(64)

    fun getIcon(context: Context, packageName: String, sizePx: Int = 72): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        val drawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return null
        val bmp = drawable.toBitmap(sizePx, sizePx).asImageBitmap()
        cache.put(packageName, bmp)
        return bmp
    }
}
