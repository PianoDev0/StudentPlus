package cz.jonas.bakaplus.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.SSLException

class NetworkException(
    val isTimeout: Boolean,
    val isOffline: Boolean,
    override val message: String,
    cause: Throwable? = null
) : IOException(message, cause)

class NetworkMonitor(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkOnlineNow())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var lastActiveNetwork: Network? = runCatching { connectivityManager?.activeNetwork }.getOrNull()
    private val offlineListeners = CopyOnWriteArrayList<() -> Unit>()
    private val networkChangeListeners = CopyOnWriteArrayList<() -> Unit>()

    fun addOnOfflineListener(listener: () -> Unit) {
        offlineListeners.add(listener)
    }

    fun addOnNetworkChangeListener(listener: () -> Unit) {
        networkChangeListeners.add(listener)
    }

    init {
        runCatching {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    update(notifyChange = true)
                }

                override fun onLost(network: Network) {
                    update(excluding = network, notifyChange = true)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    update()
                }

                override fun onUnavailable() {
                    update()
                }
            }
            connectivityManager?.registerDefaultNetworkCallback(callback)
        }
        runCatching {
            // Also watch underlying non-VPN transports so dropping Wi-Fi/data fires immediately even behind an always-on VPN.
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            connectivityManager?.registerNetworkCallback(req, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    update(notifyChange = true)
                }

                override fun onLost(network: Network) {
                    update(excluding = network, notifyChange = true)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    update()
                }
            })
        }
    }

    fun refreshNow() {
        update(excluding = null, notifyChange = false)
    }

    private fun update(excluding: Network? = null, notifyChange: Boolean = false) {
        val currentNet = runCatching { connectivityManager?.activeNetwork }.getOrNull()
        val netChanged = currentNet != null && currentNet != excluding && currentNet != lastActiveNetwork
        val online = checkOnlineNow(excluding)
        val was = _isOnline.value
        _isOnline.value = online
        if (currentNet != excluding) {
            lastActiveNetwork = currentNet
        }
        // Only evict pooled sockets when the actual default network switches or drops, avoiding duplicate evictions on reconnect.
        if ((notifyChange && netChanged) || online != was) {
            networkChangeListeners.forEach { runCatching { it() } }
        }
        if (!online && (was || excluding != null)) {
            offlineListeners.forEach { runCatching { it() } }
        }
    }

    @Suppress("DEPRECATION")
    fun checkOnlineNow(excluding: Network? = null): Boolean {
        val cm = connectivityManager ?: return true
        val net = cm.activeNetwork
        if (net != null && net != excluding) {
            val caps = cm.getNetworkCapabilities(net)
            if (caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
            ) {
                // Always check VPN before returning online because Android can keep VALIDATED cached on a VPN after Wi-Fi/data are turned off.
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                    return hasUsableNonVpnNetwork(cm, excluding, skipNetwork = net)
                }
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED) ||
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ) {
                    return true
                }
            }
        }
        // Fallback across allNetworks so brief activeNetwork=null flickers during Doze/resume or handoffs do not report fake offline.
        return hasUsableNonVpnNetwork(cm, excluding, skipNetwork = null)
    }

    @Suppress("DEPRECATION")
    private fun hasUsableNonVpnNetwork(
        cm: ConnectivityManager,
        excluding: Network?,
        skipNetwork: Network?
    ): Boolean = cm.allNetworks.any { other ->
        other != skipNetwork && other != excluding && runCatching {
            val otherCaps = cm.getNetworkCapabilities(other) ?: return@any false
            !otherCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
                otherCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                !otherCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) &&
                (otherCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED) ||
                    otherCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        }.getOrDefault(false)
    }

    companion object {
        fun mapNetworkException(err: Throwable, isOnlineNow: Boolean): NetworkException {
            if (err is NetworkException) return err
            if (!isOnlineNow) {
                return NetworkException(
                    isTimeout = false,
                    isOffline = true,
                    message = "Jsi offline — zkontroluj připojení k internetu.",
                    cause = err
                )
            }
            if (err is SocketTimeoutException ||
                err is InterruptedIOException ||
                err.message?.contains("timeout", ignoreCase = true) == true
            ) {
                return NetworkException(
                    isTimeout = true,
                    isOffline = false,
                    message = "Server neodpovídá (vypršel časový limit). Školní server nebo Wi-Fi může připojení blokovat.",
                    cause = err
                )
            }
            if (err is SSLException) {
                return NetworkException(
                    isTimeout = false,
                    isOffline = false,
                    message = "Připojení k serveru bylo zablokováno (chyba SSL / školní Wi-Fi).",
                    cause = err
                )
            }
            if (err is UnknownHostException ||
                err is ConnectException ||
                err is NoRouteToHostException
            ) {
                return NetworkException(
                    isTimeout = false,
                    isOffline = false,
                    message = "Nelze se připojit k serveru. Zkontroluj internet nebo školní Wi-Fi.",
                    cause = err
                )
            }
            return NetworkException(
                isTimeout = false,
                isOffline = false,
                message = err.message ?: "Chyba síťového připojení.",
                cause = err
            )
        }
    }
}
