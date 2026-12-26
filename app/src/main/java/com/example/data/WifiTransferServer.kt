package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.SecureRandom
import java.util.Locale

data class WifiTransferState(
    val isRunning: Boolean = false,
    val url: String = "",
    val pin: String = "",
    val receivedCount: Int = 0,
    val lastStatus: String? = null
)

/**
 * Lightweight, zero-dependency local LAN Wi-Fi transfer server protected by a random 4-digit PIN.
 * Allows any device on the same Wi-Fi network to browse/download Vesper tracks or upload audio
 * files directly into Vesper's app-private Wi-Fi transfer folder.
 */
class WifiTransferServer(
    private val context: Context,
    private val tracksProvider: () -> List<Track>,
    private val onFileReceived: (File) -> Unit
) {
    private val _state = MutableStateFlow(WifiTransferState())
    val state: StateFlow<WifiTransferState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var scope: CoroutineScope? = null
    private var acceptJob: Job? = null

    fun start(): WifiTransferState {
        if (_state.value.isRunning) return _state.value
        val pin = generatePin()
        return runCatching {
            val socket = ServerSocket(0)
            val port = socket.localPort
            val ip = resolveLocalWifiIpv4() ?: "127.0.0.1"
            serverSocket = socket
            val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            scope = serverScope
            val activeState = WifiTransferState(
                isRunning = true,
                url = "http://$ip:$port",
                pin = pin,
                receivedCount = 0,
                lastStatus = null
            )
            _state.value = activeState
            acceptJob = serverScope.launch {
                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch { handleClient(client, pin) }
                }
            }
            activeState
        }.getOrElse { err ->
            val failed = WifiTransferState(
                isRunning = false,
                lastStatus = err.localizedMessage ?: "Unable to start local Wi-Fi server"
            )
            _state.value = failed
            failed
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope?.cancel()
        scope = null
        _state.value = WifiTransferState(isRunning = false)
    }

    private fun handleClient(client: Socket, expectedPin: String) {
        client.use { socket ->
            socket.soTimeout = 15_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val requestLine = readLineAscii(input) ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.US)
            val fullTarget = parts[1]

            val headers = linkedMapOf<String, String>()
            while (true) {
                val line = readLineAscii(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase(Locale.US)] =
                        line.substring(colon + 1).trim()
                }
            }

            val path = fullTarget.substringBefore('?')
            val queryParams = parseQueryParams(fullTarget.substringAfter('?', ""))
            val providedPin = queryParams["pin"].orEmpty()

            when {
                method == "GET" && path == "/" -> {
                    sendResponse(output, 200, "text/html; charset=utf-8", renderPortalHtml().toByteArray(Charsets.UTF_8))
                }
                method == "GET" && path == "/api/tracks" -> {
                    if (!isPinAuthorized(providedPin, expectedPin)) {
                        sendResponse(output, 403, "application/json", """{"error":"Invalid PIN"}""".toByteArray())
                        return
                    }
                    val arr = JSONArray()
                    tracksProvider().forEachIndexed { idx, track ->
                        arr.put(
                            JSONObject().apply {
                                put("index", idx)
                                put("title", track.title)
                                put("artist", track.artistName)
                                put("album", track.albumName)
                            }
                        )
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", arr.toString().toByteArray(Charsets.UTF_8))
                }
                method == "GET" && path.startsWith("/download/") -> {
                    if (!isPinAuthorized(providedPin, expectedPin)) {
                        sendResponse(output, 403, "text/plain", "Invalid PIN".toByteArray())
                        return
                    }
                    val idx = path.removePrefix("/download/").toIntOrNull()
                    val track = idx?.let { tracksProvider().getOrNull(it) }
                    if (track == null) {
                        sendResponse(output, 404, "text/plain", "Track not found".toByteArray())
                        return
                    }
                    streamTrackDownload(output, track)
                }
                method == "POST" && path == "/upload" -> {
                    if (!isPinAuthorized(providedPin, expectedPin)) {
                        sendResponse(output, 403, "text/plain", "Invalid PIN".toByteArray())
                        return
                    }
                    val contentLength = headers["content-length"]?.toLongOrNull() ?: 0L
                    val rawName = queryParams["name"].orEmpty()
                    val safeName = sanitizeAudioFilename(rawName)
                    if (safeName == null || contentLength <= 0L || contentLength > MAX_UPLOAD_BYTES) {
                        sendResponse(output, 400, "text/plain", "Unsupported audio file or size limit exceeded".toByteArray())
                        return
                    }
                    val destDir = File(context.applicationContext.filesDir, "wifi_transfers").apply { mkdirs() }
                    val destFile = File(destDir, safeName)
                    val written = runCatching {
                        destFile.outputStream().use { fos ->
                            val buf = ByteArray(16 * 1024)
                            var remaining = contentLength
                            while (remaining > 0L) {
                                val read = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
                                if (read <= 0) break
                                fos.write(buf, 0, read)
                                remaining -= read
                            }
                        }
                        destFile.length() > 0L
                    }.getOrDefault(false)

                    if (written) {
                        val updatedCount = _state.value.receivedCount + 1
                        _state.value = _state.value.copy(
                            receivedCount = updatedCount,
                            lastStatus = "Received $safeName"
                        )
                        onFileReceived(destFile)
                        sendResponse(output, 200, "application/json", """{"ok":true,"file":"$safeName"}""".toByteArray())
                    } else {
                        runCatching { destFile.delete() }
                        sendResponse(output, 500, "text/plain", "Upload failed".toByteArray())
                    }
                }
                else -> {
                    sendResponse(output, 404, "text/plain", "Not Found".toByteArray())
                }
            }
        }
    }

    private fun streamTrackDownload(output: OutputStream, track: Track) {
        val uri = Uri.parse(track.uriString)
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
        if (bytes == null) {
            sendResponse(output, 404, "text/plain", "File unavailable".toByteArray())
            return
        }
        val safeTitle = track.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "track" }
        val mime = track.mimeType.ifBlank { "audio/mpeg" }
        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $mime\r\n")
            append("Content-Disposition: attachment; filename=\"$safeTitle\"\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.US_ASCII))
        output.write(bytes)
        output.flush()
    }

    private fun sendResponse(output: OutputStream, status: Int, contentType: String, body: ByteArray) {
        val statusText = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            403 -> "Forbidden"
            404 -> "Not Found"
            else -> "Error"
        }
        val header = buildString {
            append("HTTP/1.1 $status $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.US_ASCII))
        output.write(body)
        output.flush()
    }

    private fun readLineAscii(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) return if (out.size() == 0) null else out.toString("US-ASCII")
            if (b == '\n'.code) break
            if (b != '\r'.code) out.write(b)
            if (out.size() > 8_192) break
        }
        return out.toString("US-ASCII")
    }

    private fun renderPortalHtml(): String = """
        <!doctype html>
        <html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>Vesper Wi-Fi Transfer</title>
        <style>
          body{font-family:system-ui,-apple-system,sans-serif;background:#121216;color:#f4f2ee;max-width:640px;margin:24px auto;padding:0 16px}
          .card{background:#1b1b22;border-radius:16px;padding:18px;margin-bottom:16px}
          input,button{padding:10px 14px;border-radius:10px;border:1px solid #32323d;background:#121216;color:#fff;font-size:15px}
          button{background:#d8b986;color:#14110b;border:none;font-weight:700;cursor:pointer}
          .row{display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-bottom:1px solid #262630}
          a{color:#d8b986;text-decoration:none;font-weight:600}
        </style></head>
        <body>
          <h2>Vesper Wi-Fi Transfer</h2>
          <div class="card">
            <label>Enter 4-digit PIN from Vesper:</label><br><br>
            <input id="pin" maxlength="6" placeholder="PIN"> <button onclick="loadTracks()">Connect</button>
          </div>
          <div class="card">
            <h3>Send Audio to Phone</h3>
            <input id="file" type="file" accept="audio/*"> <button onclick="uploadFile()">Upload</button>
            <p id="status"></p>
          </div>
          <div class="card"><h3>Phone Music Library</h3><div id="list">Enter PIN above to view tracks.</div></div>
          <script>
            async function loadTracks(){
              const p=document.getElementById('pin').value.trim();
              const r=await fetch('/api/tracks?pin='+encodeURIComponent(p));
              if(!r.ok){document.getElementById('list').textContent='Invalid PIN';return;}
              const data=await r.json();
              const list=document.getElementById('list');
              list.textContent='';
              if(!data.length){list.textContent='No tracks';return;}
              data.forEach(t=>{
                const row=document.createElement('div');row.className='row';
                const label=document.createElement('span');label.textContent=t.title+' — '+t.artist;
                const link=document.createElement('a');link.href='/download/'+encodeURIComponent(t.index)+'?pin='+encodeURIComponent(p);link.textContent='Download';
                row.appendChild(label);row.appendChild(link);list.appendChild(row);
              });
            }
            async function uploadFile(){
              const p=document.getElementById('pin').value.trim();
              const f=document.getElementById('file').files[0];
              if(!f){return;}
              const r=await fetch('/upload?pin='+encodeURIComponent(p)+'&name='+encodeURIComponent(f.name),{method:'POST',body:f});
              document.getElementById('status').textContent=r.ok?'Uploaded '+f.name:'Upload failed ('+r.status+')';
            }
          </script>
        </body></html>
    """.trimIndent()

    companion object {
        private const val MAX_UPLOAD_BYTES: Long = 100L * 1024L * 1024L
        private val ALLOWED_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus")

        fun generatePin(): String {
            val value = 1000 + SecureRandom().nextInt(9000)
            return value.toString()
        }

        fun isPinAuthorized(providedPin: String, expectedPin: String): Boolean {
            return expectedPin.isNotBlank() && providedPin.trim() == expectedPin.trim()
        }

        fun sanitizeAudioFilename(rawName: String): String? {
            val base = rawName.substringAfterLast('/').substringAfterLast('\\')
                .replace("..", "")
                .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                .trim()
            if (base.isBlank() || !base.contains('.')) return null
            val ext = base.substringAfterLast('.').lowercase(Locale.US)
            return if (ext in ALLOWED_EXTENSIONS) base else null
        }

        fun parseQueryParams(query: String): Map<String, String> {
            if (query.isBlank()) return emptyMap()
            return query.split('&').mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq <= 0) return@mapNotNull null
                val k = runCatching { URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrNull() ?: return@mapNotNull null
                val v = runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrNull().orEmpty()
                k to v
            }.toMap()
        }

        fun resolveLocalWifiIpv4(): String? = runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }
}
