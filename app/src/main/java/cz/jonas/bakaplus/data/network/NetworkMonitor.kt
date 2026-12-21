package cz.jonas.bakaplus.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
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

    init {
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnline.value = checkOnlineNow()
                }

                override fun onLost(network: Network) {
                    _isOnline.value = checkOnlineNow()
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    _isOnline.value = checkOnlineNow()
                }

                override fun onUnavailable() {
                    _isOnline.value = checkOnlineNow()
                }
            })
        }
    }

    fun checkOnlineNow(): Boolean {
        val cm = connectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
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
