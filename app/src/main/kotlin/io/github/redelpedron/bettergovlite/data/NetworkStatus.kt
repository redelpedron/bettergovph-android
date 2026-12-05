package io.github.redelpedron.bettergovlite.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the phone has a working internet connection, following changes.
 * The app shows its offline banner from this, and pages that failed for want
 * of a connection try again when it comes back.
 */
class NetworkStatus(context: Context) {
    private val manager = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val _online = MutableStateFlow(current())
    val online: StateFlow<Boolean> = _online.asStateFlow()

    init {
        try {
            manager?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    _online.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }

                override fun onLost(network: Network) {
                    _online.value = false
                }
            })
        } catch (_: RuntimeException) {
            // Without updates, never claim to be offline.
            _online.value = true
        }
    }

    private fun current(): Boolean {
        val caps = manager?.let { m -> m.activeNetwork?.let(m::getNetworkCapabilities) } ?: return manager == null
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
