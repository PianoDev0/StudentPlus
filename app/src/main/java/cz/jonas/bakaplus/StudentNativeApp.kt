package cz.jonas.bakaplus

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import cz.jonas.bakaplus.data.cache.FileRegistryCache
import cz.jonas.bakaplus.data.network.NetworkMonitor
import cz.jonas.bakaplus.notifications.NotificationChannels
import okhttp3.Cache
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.io.File
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

lateinit var studentApp: StudentNativeApp

class StudentNativeApp : Application(), ViewModelStoreOwner {

    override val viewModelStore: ViewModelStore by lazy { ViewModelStore() }

    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(this) }

    private val dnsExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "studentplus-dns").apply { isDaemon = true }
    }

    // Fail DNS immediately when offline and bound native getaddrinfo() so calls never hang past 5s on reconnect.
    private val fastDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (!networkMonitor.checkOnlineNow()) {
                throw UnknownHostException("Offline — skipping DNS lookup for $hostname")
            }
            val future = dnsExecutor.submit<List<InetAddress>> { Dns.SYSTEM.lookup(hostname) }
            return try {
                future.get(5, TimeUnit.SECONDS)
            } catch (e: TimeoutException) {
                future.cancel(true)
                throw UnknownHostException("DNS lookup timed out for $hostname")
            } catch (e: Exception) {
                val cause = e.cause
                if (cause is UnknownHostException) throw cause
                throw UnknownHostException(cause?.message ?: "DNS lookup failed for $hostname")
            }
        }
    }

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "http_cache"), 16L * 1024L * 1024L))
            .dns(fastDns)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val registryCache: FileRegistryCache by lazy {
        FileRegistryCache(File(filesDir, "registry_cache"))
    }

    override fun onCreate() {
        super.onCreate()
        studentApp = this
        networkMonitor
        // Abort hanging calls immediately when connectivity is lost instead of waiting for socket timeouts.
        networkMonitor.addOnOfflineListener {
            httpClient.dispatcher.cancelAll()
            httpClient.connectionPool.evictAll()
        }
        // Drop idle keep-alive sockets bound to the previous network so they are never reused after a switch.
        networkMonitor.addOnNetworkChangeListener {
            httpClient.connectionPool.evictAll()
        }
        NotificationChannels.ensureCreated(this)
    }
}
