package blbl.cat3399.core.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build

/**
 * Best-effort check for whether the device currently has a usable network connection.
 *
 * Used to show a clear "no network" message when the user taps a video, instead of silently
 * doing nothing / leaving the detail or player on a blank screen.
 */
fun Context.hasUsableNetwork(): Boolean {
    val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            val info = cm.activeNetworkInfo
            @Suppress("DEPRECATION")
            info != null && info.isConnected
        }
    } catch (_: Throwable) {
        // Be permissive on unexpected errors so we never block playback spuriously.
        true
    }
}
