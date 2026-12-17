package com.example.game

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NetworkStatus {
  ONLINE,
  SLOW,
  OFFLINE,
}

class NetworkMonitor(context: Context) {
  private val cm =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private val _status = MutableStateFlow(evaluateCurrentStatus())
  val status: StateFlow<NetworkStatus> = _status.asStateFlow()

  private val callback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        _status.value = evaluateCurrentStatus()
      }

      override fun onCapabilitiesChanged(
        network: Network,
        networkCapabilities: NetworkCapabilities,
      ) {
        _status.value = evaluateCapabilities(networkCapabilities)
      }

      override fun onLost(network: Network) {
        _status.value = evaluateCurrentStatus()
      }
    }

  init {
    runCatching {
      val req =
        NetworkRequest.Builder()
          .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          .build()
      cm.registerNetworkCallback(req, callback)
    }
  }

  fun refresh(): NetworkStatus {
    val current = evaluateCurrentStatus()
    _status.value = current
    return current
  }

  private fun evaluateCurrentStatus(): NetworkStatus {
    val active = cm.activeNetwork ?: return NetworkStatus.OFFLINE
    val caps = cm.getNetworkCapabilities(active) ?: return NetworkStatus.OFFLINE
    return evaluateCapabilities(caps)
  }

  private fun evaluateCapabilities(caps: NetworkCapabilities): NetworkStatus {
    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    if (!hasInternet) return NetworkStatus.OFFLINE

    val downKbps = caps.linkDownstreamBandwidthKbps
    // Heuristic: < 400 Kbps is noticeably slow for video ads
    return if (downKbps in 1..399) NetworkStatus.SLOW else NetworkStatus.ONLINE
  }
}
