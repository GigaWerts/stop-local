package com.gigawerts.stoplocal.net

import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * Guest-side TCP client. One reader thread parses newline-delimited JSON and forwards messages to
 * the controller; writes are serialized so drafts, submissions and the join handshake never mix.
 */
class RoomClient(
    private val host: String,
    private val port: Int,
    private val roomCode: String,
    private val playerId: String,
    private val name: String,
    private val listener: Listener
) {
    interface Listener {
        fun onMessage(message: JSONObject)
        fun onDisconnected(error: Throwable?)
    }

    @Volatile
    private var closed = false

    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private val writeLock = Any()

    // UI callbacks run on the main thread, so all post-join writes go through this ordered worker.
    private val writerExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "stop-client-writer").apply { isDaemon = true }
    }

    fun connect() {
        Thread({ run() }, "stop-client").apply {
            isDaemon = true
            start()
        }
    }

    private fun run() {
        var error: Throwable? = null
        try {
            val newSocket = Socket()
            newSocket.tcpNoDelay = true
            newSocket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            if (closed) {
                runCatching { newSocket.close() }
                return
            }
            socket = newSocket
            synchronized(writeLock) {
                writer = BufferedWriter(OutputStreamWriter(newSocket.getOutputStream(), Charsets.UTF_8))
            }
            val reader = BufferedReader(InputStreamReader(newSocket.getInputStream(), Charsets.UTF_8))
            if (!write(Protocol.joinMessage(playerId, name, roomCode))) {
                throw IOException("Could not send join request")
            }
            while (!closed) {
                val line = reader.readLine() ?: break
                val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                listener.onMessage(json)
                if (closed) return
            }
        } catch (t: Throwable) {
            error = t
        } finally {
            if (!closed) {
                closed = true
                runCatching { socket?.close() }
                writerExecutor.shutdownNow()
                listener.onDisconnected(error)
            }
        }
    }

    private fun write(message: JSONObject): Boolean {
        synchronized(writeLock) {
            if (closed) return false
            val target = writer ?: return false
            return try {
                target.write(message.toString())
                target.newLine()
                target.flush()
                true
            } catch (e: Exception) {
                Log.w("StopLocal", "guest write failed (${message.optString("type")}): $e")
                // Closing the socket wakes the reader thread, which reports the disconnect.
                runCatching { socket?.close() }
                false
            }
        }
    }

    fun sendDraft(answers: List<String>, skipped: List<Boolean>) {
        enqueue(Protocol.draftMessage(answers, skipped))
    }

    fun sendSubmit(answers: List<String>, skipped: List<Boolean>) {
        enqueue(Protocol.submitMessage(answers, skipped))
    }

    /** Confirms this guest's veto; both arguments null means "continue without vetoing". */
    fun sendVeto(targetPlayerId: String?, themeIndex: Int?) {
        enqueue(Protocol.vetoMessage(targetPlayerId, themeIndex))
    }

    /** Queues LEAVE, flushes it on the writer thread, then closes without a disconnect callback. */
    fun sendLeaveAndClose() {
        enqueue(Protocol.leaveMessage(), closeAfter = true)
    }

    private fun enqueue(message: JSONObject, closeAfter: Boolean = false) {
        if (closed) return
        try {
            writerExecutor.execute {
                if (closed) return@execute
                write(message)
                if (closeAfter) close()
            }
        } catch (_: RejectedExecutionException) {
            // Client was closed concurrently; nothing left to send.
        }
    }

    /** Explicit close: no disconnect callback is delivered afterwards. */
    fun close() {
        if (closed) return
        closed = true
        runCatching { socket?.close() }
        writerExecutor.shutdownNow()
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 5_000
    }
}
