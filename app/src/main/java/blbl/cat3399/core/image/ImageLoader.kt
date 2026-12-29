package blbl.cat3399.core.image

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.ColorDrawable
import android.widget.ImageView
import androidx.collection.LruCache
import blbl.cat3399.R
import blbl.cat3399.core.log.AppLog
import blbl.cat3399.core.net.BiliClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.WeakHashMap

object ImageLoader {
    private const val TAG = "ImageLoader"
    private const val FALLBACK_MAX_DECODE_WIDTH = 1280
    private const val FALLBACK_MAX_DECODE_HEIGHT = 720
    private val placeholder = ColorDrawable(0xFF2A2A2A.toInt())
    private val inFlight = WeakHashMap<ImageView, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val cache = object : LruCache<String, Bitmap>(maxCacheBytes()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** Current cache footprint in bytes (LruCache sized by byteCount). Used by MemoryProbe. */
    fun cacheBytes(): Int = cache.size()

    @Suppress("DEPRECATION") // Needed for API 21-33 TV devices.
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> cache.evictAll()

            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(cache.maxSize() / 2)
        }
    }

    fun loadInto(view: ImageView, url: String?) {
        val normalized = ImageUrl.normalizeBiliImageUrl(url)

        if (normalized == null) {
            view.setTag(R.id.tag_image_loader_url, null)
            inFlight.remove(view)?.cancel()
            if (view.drawable !== placeholder) view.setImageDrawable(placeholder)
            return
        }

        val lastUrl = view.getTag(R.id.tag_image_loader_url) as? String
        if (lastUrl == normalized) {
            // If we already have a non-placeholder image for the same URL, keep it to prevent
            // flicker on rebind (e.g. switching tabs triggers notifyItemRangeChanged).
            val drawable = view.drawable
            if (drawable != null && drawable !== placeholder) {
                inFlight.remove(view)?.cancel()
                return
            }
            // If the same URL is already loading, keep the current placeholder.
            val inFlightJob = inFlight[view]
            if (inFlightJob != null && inFlightJob.isActive) return
        } else {
            view.setTag(R.id.tag_image_loader_url, normalized)
            inFlight.remove(view)?.cancel()
        }

        val cached = cache.get(normalized)
        if (cached != null && !cached.isRecycled) {
            view.setImageBitmap(cached)
            return
        }

        if (view.drawable !== placeholder) view.setImageDrawable(placeholder)
        val reqWidth = view.width.takeIf { it > 0 } ?: FALLBACK_MAX_DECODE_WIDTH
        val reqHeight = view.height.takeIf { it > 0 } ?: FALLBACK_MAX_DECODE_HEIGHT
        val viewRef = WeakReference(view)
        lateinit var job: Job
        job = scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { BiliClient.getBytes(normalized) }
                val bmp = withContext(Dispatchers.Default) { decodeSampledBitmap(bytes, reqWidth, reqHeight) }
                if (bmp != null) {
                    cache.put(normalized, bmp)
                    val target = viewRef.get()
                    if (target != null && (target.getTag(R.id.tag_image_loader_url) as? String) == normalized) {
                        target.setImageBitmap(bmp)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AppLog.w(TAG, "load failed url=$normalized", t)
            } finally {
                val target = viewRef.get()
                if (target != null && inFlight[target] === job) {
                    inFlight.remove(target)
                }
            }
        }
        inFlight[view] = job
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) {
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(srcW, srcH, reqWidth, reqHeight)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
        val targetW = reqWidth.coerceAtLeast(1)
        val targetH = reqHeight.coerceAtLeast(1)
        var sampleSize = 1
        while (srcWidth / (sampleSize * 2) >= targetW && srcHeight / (sampleSize * 2) >= targetH) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun maxCacheBytes(): Int {
        val maxMemory = Runtime.getRuntime().maxMemory().coerceAtLeast(64L * 1024L * 1024L)
        return (maxMemory / 16L).coerceIn(4L * 1024L * 1024L, 64L * 1024L * 1024L).toInt()
    }
}
