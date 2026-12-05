package com.example.game.net

import android.util.Log
import com.example.game.engine.BuildPieceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

enum class MultiplayerMode {
    OFFLINE,
    HOST,
    CLIENT
}

data class RemotePlayerState(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val yaw: Float,
    val weaponName: String,
    val isInvisible: Boolean,
    val clothingSkin: String = "MEHMET_CLASSIC",
    val gunSkin: String = "FACTORY_STEEL",
    val voicePersona: Int = 0,
    val lastSeenMs: Long = System.currentTimeMillis()
)

data class MultiplayerUiState(
    val mode: MultiplayerMode = MultiplayerMode.OFFLINE,
    val localIp: String = "127.0.0.1",
    val port: Int = 7777,
    val targetIp: String = "127.0.0.1",
    val statusMessage: String = "Offline (Singleplayer)",
    val connectedPlayers: Int = 0,
    val peerNames: List<String> = emptyList(),
    val peerIds: List<String> = emptyList(),
    val errorMessage: String? = null
)

class MultiplayerManager {

    val localPlayerId: String = UUID.randomUUID().toString().take(8)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(
        MultiplayerUiState(localIp = resolveLocalIpv4())
    )
    val uiState: StateFlow<MultiplayerUiState> = _uiState.asStateFlow()

    val remotePlayers = ConcurrentHashMap<String, RemotePlayerState>()
    val faceBase64ById = ConcurrentHashMap<String, String>()
    @Volatile private var localFaceBase64: String = ""

    // Callbacks wired by GameSimulation / GameViewModel
    var onRemoteBuildReceived: ((BuildPieceType, Float, Float, Float, Float) -> Unit)? = null
    var onRemoteTracerReceived: ((Float, Float, Float, Float, Float, Float) -> Unit)? = null
    var onRemoteCalloutReceived: ((String, String, String, Int) -> Unit)? = null
    var onRemoteZombieDamageReceived: ((Int, Float) -> Unit)? = null
    var onRemoteMissionStartReceived: ((Int, Boolean, Int) -> Unit)? = null
    var onRemoteGrenadeReceived: ((Float, Float, Float, Float, Float, Float) -> Unit)? = null
    var localStateProvider: (() -> RemotePlayerState)? = null

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: PrintWriter? = null
    private val hostClientWriters = CopyOnWriteArrayList<Pair<String, PrintWriter>>()
    private var networkJob: Job? = null
    private var syncJob: Job? = null

    val maxPlayers = 4

    fun hostServer(port: Int, playerName: String) {
        disconnect()
        val ip = resolveLocalIpv4()
        _uiState.value = MultiplayerUiState(
            mode = MultiplayerMode.HOST,
            localIp = ip,
            port = port,
            statusMessage = "Hosting 4-Player Co-op on $ip:$port (1/4)",
            connectedPlayers = 1,
            peerNames = listOf("$playerName (Host)")
        )

        networkJob = scope.launch {
            try {
                val srv = ServerSocket(port)
                serverSocket = srv
                while (isActive && !srv.isClosed) {
                    val sock = srv.accept()
                    if (hostClientWriters.size >= maxPlayers - 1) {
                        try {
                            PrintWriter(sock.getOutputStream(), true).println("FULL|Server full (4/4 players)")
                            sock.close()
                        } catch (_: Exception) {
                        }
                        continue
                    }
                    val peerKey = sock.inetAddress?.hostAddress ?: "peer"
                    val writer = PrintWriter(sock.getOutputStream(), true)
                    val entry = peerKey to writer
                    hostClientWriters.add(entry)
                    // Immediately push host and known peer face avatars to the newly joined client
                    scope.launch {
                        if (localFaceBase64.isNotBlank()) {
                            writer.println("A|$localPlayerId|$localFaceBase64")
                        }
                        faceBase64ById.forEach { (pid, b64) ->
                            if (b64.isNotBlank()) {
                                writer.println("A|$pid|$b64")
                            }
                        }
                    }
                    launch { handleIncomingStream(sock, entry, isHost = true) }
                    refreshHostPeers(playerName)
                }
            } catch (e: Exception) {
                if (isActive) {
                    Log.w("Multiplayer", "Server stopped: ${e.message}")
                }
            }
        }

        startStateBroadcastLoop(playerName)
    }

    fun connectToServer(ip: String, port: Int, playerName: String) {
        disconnect()
        _uiState.value = MultiplayerUiState(
            mode = MultiplayerMode.CLIENT,
            localIp = resolveLocalIpv4(),
            targetIp = ip,
            port = port,
            statusMessage = "Connecting to $ip:$port..."
        )

        networkJob = scope.launch {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(ip, port), 5000)
                clientSocket = sock
                clientWriter = PrintWriter(sock.getOutputStream(), true)
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Connected to $ip:$port",
                    connectedPlayers = 1,
                    errorMessage = null
                )
                handleIncomingStream(sock, null, isHost = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    mode = MultiplayerMode.OFFLINE,
                    statusMessage = "Connection failed",
                    errorMessage = "Could not connect to $ip:$port (${e.localizedMessage ?: "timeout"})"
                )
            }
        }

        startStateBroadcastLoop(playerName)
    }

    fun setLocalFaceBase64(base64: String) {
        val clean = base64.replace("|", "").replace("\n", "").replace("\r", "")
        localFaceBase64 = clean
        if (_uiState.value.mode != MultiplayerMode.OFFLINE) {
            sendLine("A|$localPlayerId|$clean")
        }
    }

    private fun startStateBroadcastLoop(playerName: String) {
        syncJob = scope.launch {
            var tick = 0
            while (isActive) {
                val st = localStateProvider?.invoke()
                if (st != null) {
                    val msg = "P|$localPlayerId|$playerName|${st.x}|${st.y}|${st.z}|${st.yaw}|${st.weaponName}|${if (st.isInvisible) 1 else 0}|${st.clothingSkin}|${st.gunSkin}|${st.voicePersona}"
                    sendLine(msg)
                }
                if (tick % 24 == 0 && localFaceBase64.isNotBlank()) {
                    sendLine("A|$localPlayerId|$localFaceBase64")
                }
                tick++
                // Prune stale remote players (>6s silent)
                val now = System.currentTimeMillis()
                val stale = remotePlayers.entries.filter { now - it.value.lastSeenMs > 6000L }.map { it.key }
                stale.forEach { remotePlayers.remove(it) }
                refreshPeerCount()
                delay(65L) // ~15Hz network tick
            }
        }
    }

    fun broadcastBuild(type: BuildPieceType, x: Float, y: Float, z: Float, yawDeg: Float) {
        if (_uiState.value.mode == MultiplayerMode.OFFLINE) return
        sendLine("B|$localPlayerId|${type.name}|$x|$y|$z|$yawDeg")
    }

    fun broadcastTracer(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float) {
        if (_uiState.value.mode == MultiplayerMode.OFFLINE) return
        sendLine("S|$localPlayerId|$x1|$y1|$z1|$x2|$y2|$z2")
    }

    fun broadcastCallout(speaker: String, textEn: String, textTr: String, voicePersona: Int = 0) {
        if (_uiState.value.mode == MultiplayerMode.OFFLINE) return
        val safeEn = textEn.replace("|", "/")
        val safeTr = textTr.replace("|", "/")
        sendLine("C|$localPlayerId|$speaker|$safeEn|$safeTr|$voicePersona")
    }

    fun broadcastZombieHit(zombieId: Int, damage: Float) {
        if (_uiState.value.mode == MultiplayerMode.OFFLINE) return
        sendLine("H|$localPlayerId|$zombieId|$damage")
    }

    fun broadcastMissionStart(chapterNumber: Int, endless: Boolean, playerCount: Int) {
        if (_uiState.value.mode == MultiplayerMode.OFFLINE) return
        sendLine("M|$localPlayerId|$chapterNumber|${if (endless) 1 else 0}|$playerCount")
    }

    fun broadcastGrenade(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float) {
        if (_uiState.value.mode == MultiplayerMode.OFFLINE) return
        sendLine("N|$localPlayerId|$x|$y|$z|$vx|$vy|$vz")
    }

    private fun sendLine(line: String) {
        scope.launch {
            if (_uiState.value.mode == MultiplayerMode.HOST) {
                for ((_, writer) in hostClientWriters) {
                    try {
                        writer.println(line)
                    } catch (_: Exception) {
                    }
                }
            } else {
                try {
                    clientWriter?.println(line)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun handleIncomingStream(
        socket: Socket,
        hostEntry: Pair<String, PrintWriter>?,
        isHost: Boolean
    ) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            while (!socket.isClosed) {
                val line = reader.readLine() ?: break
                parsePacket(line)
                if (isHost) {
                    // Relay packet from one client to all other connected clients
                    for (other in hostClientWriters) {
                        if (other !== hostEntry) {
                            try {
                                other.second.println(line)
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            if (hostEntry != null) hostClientWriters.remove(hostEntry)
            try { socket.close() } catch (_: Exception) {}
            if (!isHost && _uiState.value.mode == MultiplayerMode.CLIENT) {
                _uiState.value = _uiState.value.copy(
                    mode = MultiplayerMode.OFFLINE,
                    statusMessage = "Disconnected from server"
                )
            }
        }
    }

    private fun parsePacket(line: String) {
        val parts = line.split("|")
        if (parts.size < 2) return
        if (parts[0] == "FULL") {
            _uiState.value = _uiState.value.copy(
                mode = MultiplayerMode.OFFLINE,
                errorMessage = parts[1],
                statusMessage = "Server full (4/4)"
            )
            try { clientSocket?.close() } catch (_: Exception) {}
            return
        }
        val senderId = parts[1]
        if (senderId == localPlayerId) return

        when (parts[0]) {
            "P" -> if (parts.size >= 9) {
                val state = RemotePlayerState(
                    id = senderId,
                    name = parts[2],
                    x = parts[3].toFloatOrNull() ?: 0f,
                    y = parts[4].toFloatOrNull() ?: 1.65f,
                    z = parts[5].toFloatOrNull() ?: 0f,
                    yaw = parts[6].toFloatOrNull() ?: 0f,
                    weaponName = parts[7],
                    isInvisible = parts[8] == "1",
                    clothingSkin = parts.getOrNull(9) ?: "MEHMET_CLASSIC",
                    gunSkin = parts.getOrNull(10) ?: "FACTORY_STEEL",
                    voicePersona = parts.getOrNull(11)?.toIntOrNull() ?: 0
                )
                remotePlayers[senderId] = state
            }
            "B" -> if (parts.size >= 7) {
                val type = runCatching { BuildPieceType.valueOf(parts[2]) }.getOrNull() ?: return
                onRemoteBuildReceived?.invoke(
                    type,
                    parts[3].toFloatOrNull() ?: 0f,
                    parts[4].toFloatOrNull() ?: 0f,
                    parts[5].toFloatOrNull() ?: 0f,
                    parts[6].toFloatOrNull() ?: 0f
                )
            }
            "S" -> if (parts.size >= 8) {
                onRemoteTracerReceived?.invoke(
                    parts[2].toFloatOrNull() ?: 0f,
                    parts[3].toFloatOrNull() ?: 1.5f,
                    parts[4].toFloatOrNull() ?: 0f,
                    parts[5].toFloatOrNull() ?: 0f,
                    parts[6].toFloatOrNull() ?: 1.5f,
                    parts[7].toFloatOrNull() ?: 0f
                )
            }
            "C" -> if (parts.size >= 5) {
                val personaId = parts.getOrNull(5)?.toIntOrNull() ?: 0
                onRemoteCalloutReceived?.invoke(parts[2], parts[3], parts[4], personaId)
            }
            "H" -> if (parts.size >= 4) {
                val zId = parts[2].toIntOrNull() ?: return
                val dmg = parts[3].toFloatOrNull() ?: return
                onRemoteZombieDamageReceived?.invoke(zId, dmg)
            }
            "M" -> if (parts.size >= 5) {
                val ch = parts[2].toIntOrNull() ?: 1
                val endless = parts[3] == "1"
                val count = parts[4].toIntOrNull() ?: 2
                onRemoteMissionStartReceived?.invoke(ch, endless, count)
            }
            "N" -> if (parts.size >= 8) {
                onRemoteGrenadeReceived?.invoke(
                    parts[2].toFloatOrNull() ?: 0f,
                    parts[3].toFloatOrNull() ?: 1.4f,
                    parts[4].toFloatOrNull() ?: 0f,
                    parts[5].toFloatOrNull() ?: 0f,
                    parts[6].toFloatOrNull() ?: 4f,
                    parts[7].toFloatOrNull() ?: 0f
                )
            }
            "A" -> if (parts.size >= 3) {
                val face = parts[2]
                if (face.isBlank()) {
                    faceBase64ById.remove(senderId)
                } else {
                    faceBase64ById[senderId] = face
                }
            }
        }
    }

    private fun refreshHostPeers(hostName: String) {
        val names = mutableListOf("$hostName (Host)")
        val ids = mutableListOf(localPlayerId)
        remotePlayers.values.forEach {
            names += it.name
            ids += it.id
        }
        _uiState.value = _uiState.value.copy(
            connectedPlayers = names.size,
            peerNames = names,
            peerIds = ids
        )
    }

    private fun refreshPeerCount() {
        val cur = _uiState.value
        if (cur.mode == MultiplayerMode.OFFLINE) return
        val names = mutableListOf<String>()
        val ids = mutableListOf<String>()
        names += if (cur.mode == MultiplayerMode.HOST) "You (Host)" else "You (Client)"
        ids += localPlayerId
        remotePlayers.values.forEach {
            names += it.name
            ids += it.id
        }
        _uiState.value = cur.copy(
            connectedPlayers = names.size,
            peerNames = names,
            peerIds = ids
        )
    }

    fun disconnect() {
        networkJob?.cancel()
        syncJob?.cancel()
        networkJob = null
        syncJob = null
        remotePlayers.clear()
        faceBase64ById.clear()
        hostClientWriters.clear()
        try { serverSocket?.close() } catch (_: Exception) {}
        try { clientSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        clientSocket = null
        clientWriter = null
        _uiState.value = MultiplayerUiState(
            mode = MultiplayerMode.OFFLINE,
            localIp = resolveLocalIpv4(),
            statusMessage = "Offline (Singleplayer)"
        )
    }

    fun resolveLocalIpv4(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
            "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }
}
