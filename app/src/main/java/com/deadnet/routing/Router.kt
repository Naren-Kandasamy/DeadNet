package com.deadnet.routing

import com.deadnet.storage.MessageStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

data class MeshMessage(
    val messageId: String = UUID.randomUUID().toString(),
    val senderId: String,
    val payload: String,
    var ttl: Int = 5 // Max 5 hops
)

data class PeerNode(
    val deviceAddress: String,
    var ipAddress: String? = null,
    val batteryLevel: Int = 100, // Dummy battery since hard to get remotely
    val uptimeMillis: Long = System.currentTimeMillis(),
    val rssi: Int = -50 // Dummy RSSI
) {
    fun calculateScore(): Int {
        val batteryWeight = batteryLevel * 2
        val uptimeWeight = if (System.currentTimeMillis() - uptimeMillis > 60000) 50 else ((System.currentTimeMillis() - uptimeMillis) / 1000).toInt()
        val rssiWeight = 100 + rssi
        return batteryWeight + uptimeWeight + rssiWeight
    }
}

class Router(
    private val myDeviceId: String,
    private val onForward: (String, MeshMessage) -> Unit
) {
    val activePeers = mutableMapOf<String, PeerNode>()
    
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs

    fun addOrUpdatePeer(deviceAddress: String, ipAddress: String?) {
        val peer = activePeers.getOrPut(deviceAddress) { PeerNode(deviceAddress) }
        ipAddress?.let { peer.ipAddress = it }
        logDecision("Peer updated: $deviceAddress IP: $ipAddress Score: ${peer.calculateScore()}")
    }

    fun removePeer(deviceAddress: String) {
        activePeers.remove(deviceAddress)
        logDecision("Peer removed: $deviceAddress")
    }

    fun broadcastNewMessage(payload: String) {
        val msg = MeshMessage(senderId = myDeviceId, payload = payload, ttl = 5)
        MessageStore.isNewMessage(msg.messageId) // mark as seen locally
        logDecision("Generated new message: ${msg.messageId} '${msg.payload}'")
        forwardMessage(msg)
    }

    fun onMessageReceived(message: MeshMessage) {
        logDecision("Received message ${message.messageId} from ${message.senderId} (TTL: ${message.ttl})")
        
        if (!MessageStore.isNewMessage(message.messageId)) {
            logDecision("Dropped duplicate message: ${message.messageId}")
            return
        }

        logDecision("+++ MESSAGE ARRIVED: ${message.payload} +++")

        message.ttl -= 1
        if (message.ttl > 0) {
            forwardMessage(message)
        } else {
            logDecision("Dropped message ${message.messageId} due to TTL=0")
        }
    }

    private fun forwardMessage(message: MeshMessage) {
        // Forward to top 2 scoring neighbors with known IP
        val topPeers = activePeers.values
            .filter { it.ipAddress != null }
            .sortedByDescending { it.calculateScore() }
            .take(2)

        if (topPeers.isEmpty()) {
            logDecision("No valid peers to forward message ${message.messageId}")
            return
        }

        topPeers.forEach { peer ->
            logDecision("Forwarding to ${peer.deviceAddress} (IP: ${peer.ipAddress}, Score: ${peer.calculateScore()})")
            peer.ipAddress?.let { onForward(it, message) }
        }
    }

    private fun logDecision(log: String) {
        val currentLogs = _logs.value.toMutableList()
        currentLogs.add(0, log)
        if (currentLogs.size > 50) currentLogs.removeLast()
        _logs.value = currentLogs
    }
}