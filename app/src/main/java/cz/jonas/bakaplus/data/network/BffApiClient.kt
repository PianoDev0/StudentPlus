package cz.jonas.bakaplus.data.network

import kotlinx.coroutines.Dispatchers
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
    val baseUrl: String = DEFAULT_BASE_URL
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun getString(
        path: String,
        token: String? = null,
        accountId: String? = null
    ): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(buildUrl(path))
            .get()
        applyAuth(builder, token, accountId)
        executeRaw(builder.build())
    }

    suspend fun <T> get(
        path: String,
        deserializer: DeserializationStrategy<T>,
        token: String? = null,
        accountId: String? = null
    ): T {
        val body = getString(path, token, accountId)
        return withContext(Dispatchers.Default) {
            json.decodeFromString(deserializer, body)
        }
    }

    suspend fun <T> postJson(
        path: String,
        payloadJson: String,
        deserializer: DeserializationStrategy<T>,
        token: String? = null,
        accountId: String? = null
    ): T {
        val body = requestWithBody("POST", path, payloadJson, token, accountId)
        return withContext(Dispatchers.Default) {
            json.decodeFromString(deserializer, body)
        }
    }

    suspend fun postJsonRaw(
        path: String,
        payloadJson: String,
        token: String? = null,
        accountId: String? = null
    ): String = requestWithBody("POST", path, payloadJson, token, accountId)

    suspend fun streamLines(
        path: String,
        token: String? = null,
        accountId: String? = null,
        onLine: suspend (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val streamClient = httpClient.newBuilder()
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
        val builder = Request.Builder()
            .url(buildUrl(path))
            .get()
        applyAuth(builder, token, accountId)
        builder.header("Accept", "application/x-ndjson, text/plain, */*")
        streamClient.newCall(builder.build()).execute().use { response ->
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
    }

    suspend fun putJson(
        path: String,
        payloadJson: String = "{}",
        token: String? = null,
        accountId: String? = null
    ): String = requestWithBody("PUT", path, payloadJson, token, accountId)

    suspend fun patchJson(
        path: String,
        payloadJson: String,
        token: String? = null,
        accountId: String? = null
    ): String = requestWithBody("PATCH", path, payloadJson, token, accountId)

    suspend fun delete(
        path: String,
        token: String? = null,
        accountId: String? = null,
        payloadJson: String? = null
    ): String {
        if (payloadJson != null) {
            return requestWithBody("DELETE", path, payloadJson, token, accountId)
        }
        return withContext(Dispatchers.IO) {
            val builder = Request.Builder()
                .url(buildUrl(path))
                .delete()
            applyAuth(builder, token, accountId)
            executeRaw(builder.build())
        }
    }

    private suspend fun requestWithBody(
        method: String,
        path: String,
        payloadJson: String,
        token: String?,
        accountId: String?
    ): String = withContext(Dispatchers.IO) {
        val body = payloadJson.toRequestBody(JSON_MEDIA_TYPE)
        val builder = Request.Builder()
            .url(buildUrl(path))
            .method(method, body)
        applyAuth(builder, token, accountId)
        executeRaw(builder.build())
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

    private fun executeRaw(request: Request): String {
        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body.string()
            if (!response.isSuccessful) {
                val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                val errCode = parsed?.optString("code")?.takeIf { it.isNotBlank() }
                val errMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: "Chyba serveru (${response.code})"
                throw ApiException(response.code, errCode, errMsg)
            }
            return rawBody
        }
    }

    private fun buildUrl(path: String): String =
        if (path.startsWith("http")) path else "$baseUrl${if (path.startsWith("/")) path else "/$path"}"

    companion object {
        const val DEFAULT_BASE_URL = "https://bakaapi.hyperlandia.cz"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
