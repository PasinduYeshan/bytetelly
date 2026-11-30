package com.yeshandev.bytetelly.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.yeshandev.bytetelly.core.Transport
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** The transport of the default network, via callbacks (no polling). */
class NetworkStateMonitor(context: Context) {

    private val cm = context.getSystemService(ConnectivityManager::class.java)

    fun transport(): Flow<Transport> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(caps.toTransport())
            }

            override fun onLost(network: Network) {
                trySend(Transport.NONE)
            }
        }
        trySend(cm.activeNetwork?.let(cm::getNetworkCapabilities)?.toTransport() ?: Transport.NONE)
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    private fun NetworkCapabilities.toTransport(): Transport = when {
        // A VPN is reported first: its traffic also appears on the underlying interface.
        hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> Transport.VPN
        hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Transport.ETHERNET
        hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Transport.WIFI
        hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Transport.CELLULAR
        else -> Transport.OTHER
    }
}
