package com.example.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class ConnectivityTransport {
    WIFI,
    CELLULAR,
    OTHER,
    NONE
}

data class NetworkStatus(
    val isOnline: Boolean,
    val transport: ConnectivityTransport
) {
    val labelFr: String
        get() = localizedLabel(LanguagePreferences.currentLanguage)

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when {
        !isOnline -> txt("Hors-ligne · Room", "Offline · Room", "Sin conexión · Room", lang)
        transport == ConnectivityTransport.WIFI -> txt("En ligne (Wi-Fi)", "Online (Wi-Fi)", "En línea (Wi-Fi)", lang)
        transport == ConnectivityTransport.CELLULAR -> txt("En ligne (Mobile)", "Online (Mobile)", "En línea (Móvil)", lang)
        else -> txt("En ligne", "Online", "En línea", lang)
    }
}

object NetworkConnectivityMonitor {

    fun currentStatus(context: Context): NetworkStatus {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE)
        return readCurrentNetworkStatus(cm)
    }

    fun observeStatus(context: Context): Flow<NetworkStatus> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE))
            close()
            return@callbackFlow
        }

        // État initial immédiat
        trySend(readCurrentNetworkStatus(cm))

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(readCurrentNetworkStatus(cm))
            }

            override fun onLost(network: Network) {
                trySend(readCurrentNetworkStatus(cm))
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(readCurrentNetworkStatus(cm))
            }

            override fun onUnavailable() {
                trySend(NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE))
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                cm.registerDefaultNetworkCallback(callback)
            } else {
                cm.registerNetworkCallback(request, callback)
            }
        }.onFailure {
            runCatching { cm.registerNetworkCallback(request, callback) }
        }

        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()

    private fun readCurrentNetworkStatus(cm: ConnectivityManager): NetworkStatus {
        return try {
            val activeNetwork = cm.activeNetwork
                ?: return NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE)
            val caps = cm.getNetworkCapabilities(activeNetwork)
                ?: return NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE)

            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isValidated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            } else {
                true
            }
            val online = hasInternet && isValidated
            val transport = when {
                !online -> ConnectivityTransport.NONE
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectivityTransport.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectivityTransport.CELLULAR
                else -> ConnectivityTransport.OTHER
            }
            NetworkStatus(isOnline = online, transport = transport)
        } catch (_: SecurityException) {
            NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE)
        } catch (_: Exception) {
            NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE)
        }
    }
}
