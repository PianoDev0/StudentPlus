package cz.jonas.bakaplus.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(
    val statusCode: Int,
    val code: String?,
    override val message: String
) : IOException(message) {
    val isSessionExpired: Boolean
        get() = code == "SESSION_EXPIRED" || (statusCode == 401 && code != "PROVIDER_AUTH_EXPIRED" && code != "EDUPAGE_SESSION_EXPIRED")

    val isProviderAuthExpired: Boolean
        get() = code == "PROVIDER_AUTH_EXPIRED" || code == "EDUPAGE_SESSION_EXPIRED"
}

class BffApiClient(
    private val httpClient: OkHttpClient,
    val baseUrl: String = DEFAULT_BASE_URL,
    private val networkMonitor: NetworkMonitor? = null
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun getString(
        path: String,
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long? = null
    ): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(buildUrl(path))
            .get()
        applyAuth(builder, token, accountId)
        executeRaw(builder.build(), callTimeoutSeconds)
    }

    suspend fun <T> get(
        path: String,
        deserializer: DeserializationStrategy<T>,
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long? = null
    ): T {
        val body = getString(path, token, accountId, callTimeoutSeconds)
        return withContext(Dispatchers.Default) {
            json.decodeFromString(deserializer, body)
        }
    }

    suspend fun <T> postJson(
        path: String,
        payloadJson: String,
        deserializer: DeserializationStrategy<T>,
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long? = null
    ): T {
        val body = requestWithBody("POST", path, payloadJson, token, accountId, callTimeoutSeconds)
        return withContext(Dispatchers.Default) {
            json.decodeFromString(deserializer, body)
        }
    }

    suspend fun postJsonRaw(
        path: String,
        payloadJson: String,
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long? = null
    ): String = requestWithBody("POST", path, payloadJson, token, accountId, callTimeoutSeconds)

    suspend fun streamLines(
        path: String,
        token: String? = null,
        accountId: String? = null,
        onLine: suspend (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (networkMonitor != null && !networkMonitor.checkOnlineNow()) {
            throw NetworkException(
                isTimeout = false,
                isOffline = true,
                message = "Jsi offline — zkontroluj připojení k internetu."
            )
        }
        val streamClient = httpClient.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
        val builder = Request.Builder()
            .url(buildUrl(path))
            .get()
        applyAuth(builder, token, accountId)
        builder.header("Accept", "application/x-ndjson, text/plain, */*")
        val call = streamClient.newCall(builder.build())
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause -> if (cause != null) call.cancel() }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val rawBody = response.body.string()
                    val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                    val errCode = parsed?.optString("code")?.takeIf { it.isNotBlank() }
                    val errMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Chyba serveru (${response.code})"
                    throw ApiException(response.code, errCode, errMsg)
                }
                response.body.charStream().buffered().use { reader ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = reader.readLine() ?: break
                        if (line.isNotBlank()) onLine(line)
                    }
                }
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            throw NetworkMonitor.mapNetworkException(e, networkMonitor?.checkOnlineNow() ?: true)
        } finally {
            cancelHandle?.dispose()
        }
    }

    suspend fun putJson(
        path: String,
        payloadJson: String = "{}",
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long? = null
    ): String = requestWithBody("PUT", path, payloadJson, token, accountId, callTimeoutSeconds)

    suspend fun patchJson(
        path: String,
        payloadJson: String,
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long? = null
    ): String = requestWithBody("PATCH", path, payloadJson, token, accountId, callTimeoutSeconds)

    suspend fun delete(
        path: String,
        token: String? = null,
        accountId: String? = null,
        payloadJson: String? = null,
        callTimeoutSeconds: Long? = null
    ): String {
        if (payloadJson != null) {
            return requestWithBody("DELETE", path, payloadJson, token, accountId, callTimeoutSeconds)
        }
        return withContext(Dispatchers.IO) {
            val builder = Request.Builder()
                .url(buildUrl(path))
                .delete()
            applyAuth(builder, token, accountId)
            executeRaw(builder.build(), callTimeoutSeconds)
        }
    }

    suspend fun <T> downloadStream(
        path: String,
        token: String? = null,
        accountId: String? = null,
        callTimeoutSeconds: Long = 90L,
        consumer: (contentType: String?, contentDisposition: String?, stream: java.io.InputStream) -> T
    ): T = withContext(Dispatchers.IO) {
        if (networkMonitor != null && !networkMonitor.checkOnlineNow()) {
            throw NetworkException(
                isTimeout = false,
                isOffline = true,
                message = "Jsi offline — zkontroluj připojení k internetu."
            )
        }
        val builder = Request.Builder()
            .url(buildUrl(path))
            .get()
            .header("Accept", "*/*")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
            builder.header("x-session-token", token)
        }
        if (!accountId.isNullOrBlank()) {
            builder.header("x-account-id", accountId)
        }
        val client = httpClient.newBuilder()
            .connectTimeout(minOf(10L, callTimeoutSeconds), TimeUnit.SECONDS)
            .readTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
            .build()
        val call = client.newCall(builder.build())
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause -> if (cause != null) call.cancel() }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val rawBody = runCatching { response.body.string() }.getOrDefault("")
                    val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                    val errCode = parsed?.optString("code")?.takeIf { it.isNotBlank() }
                    val errMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Chyba serveru (${response.code})"
                    throw ApiException(response.code, errCode, errMsg)
                }
                val contentType = response.header("Content-Type")
                val contentDisposition = response.header("Content-Disposition")
                consumer(contentType, contentDisposition, response.body.byteStream())
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw NetworkMonitor.mapNetworkException(e, networkMonitor?.checkOnlineNow() ?: true)
        } finally {
            cancelHandle?.dispose()
        }
    }

    private suspend fun requestWithBody(
        method: String,
        path: String,
        payloadJson: String,
        token: String?,
        accountId: String?,
        callTimeoutSeconds: Long? = null
    ): String = withContext(Dispatchers.IO) {
        val body = payloadJson.toRequestBody(JSON_MEDIA_TYPE)
        val builder = Request.Builder()
            .url(buildUrl(path))
            .method(method, body)
        applyAuth(builder, token, accountId)
        executeRaw(builder.build(), callTimeoutSeconds)
    }

    private fun applyAuth(builder: Request.Builder, token: String?, accountId: String?) {
        builder.header("Accept", "application/json")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
            builder.header("x-session-token", token)
        }
        if (!accountId.isNullOrBlank()) {
            builder.header("x-account-id", accountId)
        }
    }

    private suspend fun executeRaw(request: Request, callTimeoutSeconds: Long? = null): String {
        if (networkMonitor != null && !networkMonitor.checkOnlineNow()) {
            throw NetworkException(
                isTimeout = false,
                isOffline = true,
                message = "Jsi offline — zkontroluj připojení k internetu."
            )
        }
        val client = if (callTimeoutSeconds != null) {
            httpClient.newBuilder()
                .connectTimeout(minOf(5L, callTimeoutSeconds), TimeUnit.SECONDS)
                .readTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
                .writeTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
                .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
                .build()
        } else {
            httpClient
        }
        val call = client.newCall(request)
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause -> if (cause != null) call.cancel() }
        return try {
            call.execute().use { response ->
                val rawBody = response.body.string()
                if (!response.isSuccessful) {
                    val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                    val errCode = parsed?.optString("code")?.takeIf { it.isNotBlank() }
                    val errMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Chyba serveru (${response.code})"
                    throw ApiException(response.code, errCode, errMsg)
                }
                rawBody
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            throw NetworkMonitor.mapNetworkException(e, networkMonitor?.checkOnlineNow() ?: true)
        } finally {
            cancelHandle?.dispose()
        }
    }

    private fun buildUrl(path: String): String =
        if (path.startsWith("http")) path else "$baseUrl${if (path.startsWith("/")) path else "/$path"}"

    companion object {
        const val DEFAULT_BASE_URL = "https://bakaapi.hyperlandia.cz"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
