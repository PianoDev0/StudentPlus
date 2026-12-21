package cz.jonas.bakaplus

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import cz.jonas.bakaplus.data.cache.FileRegistryCache
import cz.jonas.bakaplus.notifications.NotificationChannels
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

lateinit var studentApp: StudentNativeApp

class StudentNativeApp : Application(), ViewModelStoreOwner {

    override val viewModelStore: ViewModelStore by lazy { ViewModelStore() }

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "http_cache"), 16L * 1024L * 1024L))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val registryCache: FileRegistryCache by lazy {
        FileRegistryCache(File(filesDir, "registry_cache"))
    }

    override fun onCreate() {
        super.onCreate()
        studentApp = this
        NotificationChannels.ensureCreated(this)
    }
}
