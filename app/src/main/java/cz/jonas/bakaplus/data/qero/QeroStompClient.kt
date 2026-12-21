package cz.jonas.bakaplus.data.qero

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class StompFrame(
    val command: String,
    val headers: Map<String, String>,
    val body: String
)

/**
 * Minimal STOMP 1.2 client over OkHttp WebSocket for Qero chat real-time events.
 */
class QeroStompClient(
    private val httpClient: OkHttpClient,
    private val scope: CoroutineScope,
    private val onStateChange: (QeroWsState, String?) -> Unit,
    private val onConnected: () -> Unit,
    private val onMessage: (destination: String, body: String) -> Unit,
    private val onAuthError: () -> Unit
) {
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null
    private val subSeq = AtomicInteger(1)
    private val subscriptions = ConcurrentHashMap<String, String>() // destination -> subId

    @Volatile
    private var shouldRun = false

    @Volatile
    private var connected = false

    @Volatile
    private var currentWsUrl = ""

    @Volatile
    private var tokenProvider: (suspend () -> String?)? = null

    fun connect(wsUrl: String, getValidToken: suspend () -> String?) {
        currentWsUrl = wsUrl
        tokenProvider = getValidToken
        shouldRun = true
        if (webSocket != null && connected) return
        openSocket()
    }

    fun disconnect() {
        shouldRun = false
        connected = false
        reconnectJob?.cancel()
        reconnectJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        subscriptions.clear()
        val ws = webSocket
        webSocket = null
        if (ws != null) {
            runCatching { ws.send("DISCONNECT\n\n\u0000") }
            runCatching { ws.close(1000, "logout") }
        }
        onStateChange(QeroWsState.DISCONNECTED, null)
    }

    fun syncSubscriptions(desiredDestinations: Set<String>) {
        if (!connected) return
        val ws = webSocket ?: return

        val toRemove = subscriptions.keys.filter { it !in desiredDestinations }
        for (dest in toRemove) {
            val id = subscriptions.remove(dest) ?: continue
            ws.send("UNSUBSCRIBE\nid:$id\n\n\u0000")
        }
        for (dest in desiredDestinations) {
            if (!subscriptions.containsKey(dest)) {
                val id = "sub-${subSeq.getAndIncrement()}"
                subscriptions[dest] = id
                ws.send("SUBSCRIBE\nid:$id\ndestination:$dest\n\n\u0000")
            }
        }
    }

    fun publish(destination: String, jsonBody: String) {
        if (!connected) return
        val ws = webSocket ?: return
        val frame = buildString {
            append("SEND\n")
            append("destination:").append(destination).append('\n')
            append("content-type:application/json\n\n")
            append(jsonBody)
            append('\u0000')
        }
        ws.send(frame)
    }

    private fun openSocket() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch(Dispatchers.IO) {
            if (!shouldRun) return@launch
            onStateChange(if (connected) QeroWsState.CONNECTED else QeroWsState.CONNECTING, null)
            val token = runCatching { tokenProvider?.invoke() }.getOrNull()
            if (token.isNullOrBlank() || !shouldRun) {
                onStateChange(QeroWsState.DISCONNECTED, null)
                return@launch
            }

            val req = Request.Builder().url(currentWsUrl).build()
            webSocket?.cancel()
            connected = false
            subscriptions.clear()

            webSocket = httpClient.newWebSocket(req, object : WebSocketListener() {
                private val buffer = StringBuilder()

                override fun onOpen(ws: WebSocket, response: Response) {
                    val connectFrame = buildString {
                        append("CONNECT\n")
                        append("accept-version:1.2,1.1,1.0\n")
                        append("heart-beat:4000,4000\n")
                        append("Authorization:Bearer ").append(token).append('\n')
                        append('\n')
                        append('\u0000')
                    }
                    ws.send(connectFrame)
                }

                override fun onMessage(ws: WebSocket, text: String) {
                    buffer.append(text)
                    drainFrames(ws)
                }

                private fun drainFrames(ws: WebSocket) {
                    while (true) {
                        val raw = buffer.toString()
                        if (raw.startsWith("\n") || raw.startsWith("\r\n")) {
                            val trimCount = if (raw.startsWith("\r\n")) 2 else 1
                            buffer.delete(0, trimCount)
                            continue
                        }
                        val nulIdx = buffer.indexOf('\u0000')
                        if (nulIdx == -1) break
                        val frameText = buffer.substring(0, nulIdx)
                        buffer.delete(0, nulIdx + 1)
                        val frame = parseStompFrame(frameText) ?: continue
                        handleFrame(ws, frame)
                    }
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    if (webSocket !== ws) return
                    handleSocketDropped(t.message)
                }

                override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                    if (webSocket !== ws) return
                    handleSocketDropped(reason.takeIf { it.isNotBlank() })
                }
            })
        }
    }

    private fun handleFrame(ws: WebSocket, frame: StompFrame) {
        when (frame.command) {
            "CONNECTED" -> {
                connected = true
                onStateChange(QeroWsState.CONNECTED, null)
                startHeartbeat(ws)
                onConnected()
            }
            "MESSAGE" -> {
                val dest = frame.headers["destination"].orEmpty()
                onMessage(dest, frame.body)
            }
            "ERROR" -> {
                val msg = frame.headers["message"] ?: "WebSocket STOMP chyba"
                onStateChange(QeroWsState.RECONNECTING, msg)
                if (msg.contains("401") || msg.contains("unauth", true) || msg.contains("token", true)) {
                    onAuthError()
                }
            }
        }
    }

    private fun startHeartbeat(ws: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch(Dispatchers.IO) {
            while (isActive && connected && webSocket === ws) {
                delay(4000)
                if (connected && webSocket === ws) {
                    runCatching { ws.send("\n") }
                }
            }
        }
    }

    private fun handleSocketDropped(reason: String?) {
        connected = false
        heartbeatJob?.cancel()
        subscriptions.clear()
        webSocket = null
        if (!shouldRun) {
            onStateChange(QeroWsState.DISCONNECTED, null)
            return
        }
        onStateChange(QeroWsState.RECONNECTING, reason)
        reconnectJob?.cancel()
        reconnectJob = scope.launch(Dispatchers.IO) {
            delay(5000)
            if (shouldRun) openSocket()
        }
    }

    private fun parseStompFrame(raw: String): StompFrame? {
        val cleaned = raw.trimStart('\r', '\n')
        if (cleaned.isEmpty()) return null
        val lines = cleaned.split('\n')
        val command = lines.first().trimEnd('\r').trim()
        if (command.isEmpty()) return null

        val headers = LinkedHashMap<String, String>()
        var i = 1
        while (i < lines.size) {
            val line = lines[i].trimEnd('\r')
            i++
            if (line.isEmpty()) break
            val colon = line.indexOf(':')
            if (colon > 0) {
                val k = line.substring(0, colon)
                val v = line.substring(colon + 1)
                headers[k] = v
            }
        }
        val body = if (i < lines.size) lines.subList(i, lines.size).joinToString("\n") else ""
        return StompFrame(command, headers, body)
    }
}
