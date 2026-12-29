package blbl.cat3399.core.log

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * DEBUG-only main-thread stall watchdog.
 *
 * A background thread pings the main looper every [SAMPLE_MS]. If the main thread does not service
 * the ping within [THRESHOLD_MS], we assume the UI/main thread is blocked (which freezes video
 * rendering while audio keeps playing) and dump ALL thread stacks to files/main_stall.log so the
 * exact blocking call can be identified. Stacks are captured from the watchdog thread, so they are
 * still available while the main thread is stuck.
 *
 * Intended for diagnosis builds only; it adds ~10 pings/sec and is gated behind BuildConfig.DEBUG.
 */
object MainThreadWatchdog {
    private const val TAG = "MainWatchdog"
    private const val THRESHOLD_MS = 300L
    private const val SAMPLE_MS = 100L
    private const val MIN_DUMP_INTERVAL_MS = 2_000L
    private const val MAX_FRAMES_PER_THREAD = 40
    private const val MAX_LOG_BYTES = 1L * 1024L * 1024L

    @Volatile private var started = false
    @Volatile private var lastRespondedAt = 0L
    @Volatile private var lastDumpedAt = 0L

    private var file: File? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ping = Runnable { lastRespondedAt = SystemClock.uptimeMillis() }
    private val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    @Volatile private var executor: java.util.concurrent.ScheduledExecutorService? = null

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        file = File(context.applicationContext.filesDir, "main_stall.log")
        lastRespondedAt = SystemClock.uptimeMillis()
        mainHandler.post(ping)
        val exec =
            Executors.newSingleThreadScheduledExecutor { r ->
                Thread(r, "MainThreadWatchdog").apply { isDaemon = true }
            }
        executor = exec
        exec.scheduleWithFixedDelay({ tick() }, 0L, SAMPLE_MS, TimeUnit.MILLISECONDS)
        AppLog.i(TAG, "started threshold=${THRESHOLD_MS}ms sample=${SAMPLE_MS}ms")
    }

    @Synchronized
    fun stop() {
        if (!started) return
        started = false
        mainHandler.removeCallbacks(ping)
        executor?.shutdownNow()
        executor = null
    }

    private fun tick() {
        try {
            val now = SystemClock.uptimeMillis()
            val gap = now - lastRespondedAt
            if (gap > THRESHOLD_MS) {
                if (now - lastDumpedAt > MIN_DUMP_INTERVAL_MS) {
                    lastDumpedAt = now
                    dump(gap)
                }
            } else {
                mainHandler.removeCallbacks(ping)
                mainHandler.post(ping)
            }
        } catch (_: Throwable) {
            // never let the watchdog crash the app
        }
    }

    private fun dump(gapMs: Long) {
        val ts = sdf.format(Date())
        val sb = StringBuilder(24 * 1024)
        sb.append("\n================ MAIN STALL ").append(gapMs).append("ms @ ").append(ts)
            .append(" ================\n")
        val stacks = runCatching { Thread.getAllStackTraces() }.getOrDefault(emptyMap())
        val main = Looper.getMainLooper().thread
        appendStack(sb, main, stacks[main])
        for ((t, st) in stacks) {
            if (t === main) continue
            appendStack(sb, t, st)
        }
        sb.append("================ END STALL ================\n")
        runCatching {
            val target = file ?: return@runCatching
            if (target.exists() && target.length() >= MAX_LOG_BYTES) {
                target.writeText("")
            }
            target.appendText(sb.toString())
        }
        runCatching { AppLog.w(TAG, "main stall ${gapMs}ms — stacks written to files/main_stall.log") }
    }

    private fun appendStack(sb: StringBuilder, thread: Thread, st: Array<StackTraceElement>?) {
        sb.append("--- thread: ").append(thread.name).append(" state=")
        sb.append(runCatching { thread.state.name }.getOrDefault("?")).append(" ---\n")
        if (st == null) {
            sb.append("  <no stack>\n")
            return
        }
        val lim = minOf(st.size, MAX_FRAMES_PER_THREAD)
        for (i in 0 until lim) sb.append("  at ").append(st[i]).append('\n')
        if (st.size > lim) sb.append("  ... ").append(st.size - lim).append(" more\n")
    }
}
