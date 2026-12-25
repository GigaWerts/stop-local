package com.gigawerts.stoplocal.net

import android.content.Context
import android.os.SystemClock
import com.gigawerts.stoplocal.game.DEFAULT_PORT
import com.gigawerts.stoplocal.game.DISCOVERY_PORT
import com.gigawerts.stoplocal.game.DiscoveredRoom
import com.gigawerts.stoplocal.game.MAX_PLAYERS
import com.gigawerts.stoplocal.game.PROTOCOL_VERSION
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.SocketException
import java.net.SocketTimeoutException

/**
 * Guest-side UDP scanner. Sends DISCOVER broadcasts on the local network and turns ROOM_INFO
 * replies into a live list of joinable rooms. No internet connection is used.
 */
class RoomDiscovery(
    context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onRooms(rooms: List<DiscoveredRoom>)
    }

    private val appContext = context.applicationContext

    @Volatile
    private var generation = 0

    private var thread: Thread? = null

    fun start() {
        if (thread?.isAlive == true) return
        val myGeneration = ++generation
        thread = Thread({ runLoop(myGeneration) }, "stop-discovery").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        generation += 1
        thread?.interrupt()
        thread = null
    }

    private fun runLoop(myGeneration: Int) {
        val lock = LanUtils.acquireMulticastLock(appContext, "stop-local-guest-discovery")
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 250
            }
            val discover = Protocol.discoverMessage().toString().toByteArray(Charsets.UTF_8)
            val rooms = LinkedHashMap<String, DiscoveredRoom>()
            var lastBroadcast = 0L
            var lastPublish = 0L
            val buffer = ByteArray(2048)

            while (generation == myGeneration && !Thread.currentThread().isInterrupted) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBroadcast >= BROADCAST_INTERVAL_MS) {
                    lastBroadcast = now
                    for (address in LanUtils.broadcastAddresses()) {
                        runCatching {
                            socket.send(DatagramPacket(discover, discover.size, address, DISCOVERY_PORT))
                        }
                    }
                }
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                    val json = runCatching { JSONObject(text) }.getOrNull()
                    if (json != null &&
                        json.optString("type") == Protocol.TYPE_ROOM_INFO &&
                        json.optInt("protocol", -1) == PROTOCOL_VERSION
                    ) {
                        val code = json.optString("code").trim()
                        val hostName = json.optString("hostName").trim()
                        val port = json.optInt("port", DEFAULT_PORT)
                        val address = packet.address.hostAddress
                        if (code.length == 4 && hostName.isNotEmpty() && address != null && port in 1..65535) {
                            val room = DiscoveredRoom(
                                code = code,
                                hostName = hostName,
                                address = address,
                                port = port,
                                playerCount = json.optInt("players", 1),
                                maxPlayers = json.optInt("maxPlayers", MAX_PLAYERS),
                                lastSeen = now
                            )
                            val key = "$code|$address|$port"
                            val previous = rooms[key]
                            val changed = previous == null || previous.playerCount != room.playerCount ||
                                previous.hostName != room.hostName || previous.code != room.code
                            rooms[key] = room
                            if (changed || now - lastPublish >= 1000) {
                                publish(rooms, now, myGeneration)
                                lastPublish = now
                            }
                        }
                    }
                } catch (_: SocketTimeoutException) {
                    // Normal: keep waiting for replies and rebroadcast when due.
                } catch (_: SocketException) {
                    if (generation != myGeneration) break
                } catch (_: Exception) {
                    // Ignore malformed packets from unrelated apps on the network.
                }

                val staleKeys = rooms.filterValues { now - it.lastSeen > ROOM_TTL_MS }.keys
                if (staleKeys.isNotEmpty()) {
                    rooms.keys.removeAll(staleKeys)
                    publish(rooms, now, myGeneration)
                    lastPublish = now
                }
            }
        } catch (_: Exception) {
            // Socket setup failed; the join screen still offers manual IP entry.
        } finally {
            runCatching { socket?.close() }
            LanUtils.releaseMulticastLock(lock)
        }
    }

    private fun publish(rooms: Map<String, DiscoveredRoom>, now: Long, myGeneration: Int) {
        if (generation != myGeneration) return
        val sorted = rooms.values
            .map { it.copy(lastSeen = now) }
            .sortedWith(compareBy<DiscoveredRoom> { it.hostName.lowercase() }.thenBy { it.code })
        listener.onRooms(sorted)
    }

    companion object {
        private const val BROADCAST_INTERVAL_MS = 1_000L
        private const val ROOM_TTL_MS = 4_500L
    }
}
