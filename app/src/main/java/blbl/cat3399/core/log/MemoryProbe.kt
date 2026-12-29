package blbl.cat3399.core.log

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.Process
import blbl.cat3399.core.emote.EmoteBitmapLoader
import blbl.cat3399.core.image.ImageLoader
import blbl.cat3399.feature.player.PlayerPlaylistStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * DEBUG-only periodic memory health probe.
 *
 * Logs process memory breakdown (native vs dalvik vs other vs total PSS), system availability,
 * and the sizes of the main image/emote caches every 60s to the app log. Together with
 * MainThreadWatchdog this lets us see WHICH memory grows during a long playback session and
 * whether main-thread stalls coincide with memory pressure.
 */
object MemoryProbe {
    private const val TAG = "MemWatch"
    private const val INTERVAL_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var job: Job? = null

    @Synchronized
    fun start(context: Context) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        job =
            scope.launch {
                while (true) {
                    report(app)
                    delay(INTERVAL_MS)
                }
            }
        AppLog.i(TAG, "started interval=${INTERVAL_MS}ms")
    }

    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
    }

    private fun report(context: Context) {
        runCatching {
            val rt = Runtime.getRuntime()
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val pmi = am.getProcessMemoryInfo(intArrayOf(Process.myPid()))?.firstOrNull()
            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            val nativeAlloc = Debug.getNativeHeapAllocatedSize()
            val javaUsed = (rt.totalMemory() - rt.freeMemory())
            AppLog.i(
                TAG,
                buildString(200) {
                    append("nativePss=").append((pmi?.nativePss ?: -1)).append("kB")
                    append(" dalvikPss=").append((pmi?.dalvikPss ?: -1)).append("kB")
                    append(" otherPss=").append((pmi?.otherPss ?: -1)).append("kB")
                    append(" totalPss=").append((pmi?.totalPss ?: -1) / 1024).append("MB")
                    append(" nativeHeap=").append(nativeAlloc / 1024 / 1024).append("MB")
                    append(" javaUsed=").append(javaUsed / 1024 / 1024).append("MB")
                    append(" javaMax=").append(rt.maxMemory() / 1024 / 1024).append("MB")
                    append(" sysAvail=").append(mi.availMem / 1024 / 1024).append("MB")
                    append(" low=").append(mi.lowMemory)
                    append(" imgCache=").append(runCatching { ImageLoader.cacheBytes() }.getOrDefault(-1) / 1024 / 1024).append("MB")
                    append(" emoteCache=").append(runCatching { EmoteBitmapLoader.cacheBytes() }.getOrDefault(-1) / 1024 / 1024).append("MB")
                    append(" playlists=").append(runCatching { PlayerPlaylistStore.count() }.getOrDefault(-1))
                    append(" threads=").append(Thread.activeCount())
                },
            )
        }.onFailure { AppLog.w(TAG, "probe failed", it) }
    }
}
