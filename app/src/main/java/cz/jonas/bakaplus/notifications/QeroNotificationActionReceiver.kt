package cz.jonas.bakaplus.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.RemoteInput
import cz.jonas.bakaplus.StudentNativeApp
import cz.jonas.bakaplus.data.qero.DEFAULT_QERO_HOST
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Handles direct Quick Reply and Mark-as-Read actions from Qero Chat notifications.
 */
class QeroNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val chatId = intent.getStringExtra(QeroNotificationHelper.EXTRA_CHAT_ID)?.trim().orEmpty()
        if (chatId.isBlank()) return
        val rawTitle = intent.getStringExtra(QeroNotificationHelper.EXTRA_RAW_TITLE).orEmpty()

        when (intent.action) {
            QeroNotificationHelper.ACTION_MARK_READ -> {
                QeroNotificationHelper.cancelForChat(context, chatId)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val (token, _, host) = readQeroCreds(context)
                        if (token.isNotBlank()) {
                            markChatRead(buildClient(context), host, token, chatId)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            QeroNotificationHelper.ACTION_REPLY -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(QeroNotificationHelper.KEY_REPLY_TEXT)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (replyText.isBlank()) {
                    QeroNotificationHelper.resetReplySpinner(context, chatId, rawTitle)
                    return
                }

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val (initialToken, tokenKey, host) = readQeroCreds(context)
                        if (initialToken.isBlank()) {
                            QeroNotificationHelper.resetReplySpinner(context, chatId, rawTitle)
                            showToast(context, "Nejsi přihlášen k Qero — otevři aplikaci.")
                            return@launch
                        }

                        val client = buildClient(context)
                        var statusCode = sendQuickReply(client, host, initialToken, chatId, replyText)
                        var activeToken = initialToken

                        if (statusCode == 401) {
                            val refreshed = tryRefreshToken(client, host, initialToken)
                            if (!refreshed.isNullOrBlank()) {
                                saveRefreshedToken(context, tokenKey, refreshed)
                                activeToken = refreshed
                                statusCode = sendQuickReply(client, host, refreshed, chatId, replyText)
                            }
                        }

                        if (statusCode in 200..299) {
                            QeroNotificationHelper.appendOutgoingReply(
                                context = context,
                                chatId = chatId,
                                fallbackRawTitle = rawTitle,
                                replyText = replyText
                            )
                            markChatRead(client, host, activeToken, chatId)
                        } else {
                            QeroNotificationHelper.resetReplySpinner(context, chatId, rawTitle)
                            val msg = if (statusCode == 401) {
                                "Relace Qero vypršela — otevři aplikaci."
                            } else {
                                "Odpověď se nepodařilo odeslat."
                            }
                            showToast(context, msg)
                        }
                    } catch (_: Exception) {
                        QeroNotificationHelper.resetReplySpinner(context, chatId, rawTitle)
                        showToast(context, "Odpověď se nepodařilo odeslat — zkontroluj připojení.")
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun buildClient(context: Context): OkHttpClient {
        val base = (context.applicationContext as? StudentNativeApp)?.httpClient ?: OkHttpClient()
        return base.newBuilder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun readQeroCreds(context: Context): Triple<String, String, String> {
        val prefs = context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        val uid = prefs.getString("activeUserId", "").orEmpty().trim()
        val scopedTokenKey = if (uid.isNotEmpty()) "qero_token_$uid" else "qero_token"

        var tokenKey = scopedTokenKey
        var token = prefs.getString(scopedTokenKey, "").orEmpty().trim()
        if (token.isBlank() && scopedTokenKey != "qero_token") {
            val fallback = prefs.getString("qero_token", "").orEmpty().trim()
            if (fallback.isNotBlank()) {
                token = fallback
                tokenKey = "qero_token"
            }
        }
        if (token.isBlank()) {
            val candidates = prefs.all.entries
                .filter { it.key.startsWith("qero_token_") && (it.value as? String)?.isNotBlank() == true }
            if (candidates.size == 1) {
                tokenKey = candidates.first().key
                token = (candidates.first().value as String).trim()
            }
        }

        val scopedHostKey = if (uid.isNotEmpty()) "qero_host_$uid" else "qero_host"
        val rawHost = prefs.getString(scopedHostKey, null)
            ?: prefs.getString("qero_host", null)
        return Triple(token, tokenKey, normalizeHost(rawHost))
    }

    private fun normalizeHost(raw: String?): String {
        var valStr = raw.orEmpty().trim().trimEnd('/')
        if (valStr.isBlank()) return DEFAULT_QERO_HOST
        if (valStr.endsWith("/v1")) valStr = valStr.removeSuffix("/v1").trimEnd('/')
        if (!Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(valStr)) {
            val isLocal = Regex("^(localhost|127\\.0\\.0\\.1|192\\.168\\.|10\\.)", RegexOption.IGNORE_CASE)
                .containsMatchIn(valStr)
            valStr = "${if (isLocal) "http" else "https"}://$valStr"
        }
        return valStr
    }

    private fun sendQuickReply(
        client: OkHttpClient,
        host: String,
        token: String,
        chatId: String,
        text: String
    ): Int {
        val jsonBody = JSONObject().put("text", text).toString()
        val req = Request.Builder()
            .url("$host/v1/conversations/$chatId/messages")
            .header("Authorization", "Bearer $token")
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return client.newCall(req).execute().use { it.code }
    }

    private fun tryRefreshToken(client: OkHttpClient, host: String, token: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url("$host/v1/auth/refresh")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                JSONObject(resp.body.string()).optString("token").trim().takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    private fun saveRefreshedToken(context: Context, key: String, token: String) {
        val prefs = context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        prefs.edit().putString(key, token).apply()
    }

    private fun markChatRead(client: OkHttpClient, host: String, token: String, chatId: String) {
        runCatching {
            val req = Request.Builder()
                .url("$host/v1/chats/$chatId/read")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().close()
        }
    }

    private fun showToast(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }
}
