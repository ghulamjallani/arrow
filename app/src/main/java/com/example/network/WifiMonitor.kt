package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors device Wi-Fi connectivity specifically using Android ConnectivityManager.
 * Rankings strictly require active Wi-Fi transport (TRANSPORT_WIFI).
 */
class WifiMonitor(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isWifiConnected = MutableStateFlow(checkWifiNow())
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isWifiConnected.value = checkWifiNow()
        }

        override fun onLost(network: Network) {
            _isWifiConnected.value = checkWifiNow()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isWifiConnected.value = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, callback)
        }
    }

    fun refresh(): Boolean {
        val connected = checkWifiNow()
        _isWifiConnected.value = connected
        return connected
    }

    private fun checkWifiNow(): Boolean {
        val cm = connectivityManager ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun unregister() {
        runCatching {
            connectivityManager?.unregisterNetworkCallback(callback)
        }
    }
}
