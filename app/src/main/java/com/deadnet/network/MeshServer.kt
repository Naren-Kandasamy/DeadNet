package com.deadnet.network

import com.deadnet.routing.MeshMessage
import com.deadnet.routing.Router
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import android.util.Log

class MeshServer(private val router: Router) {
    private var serverSocket: ServerSocket? = null
    val PORT = 8888
    private val gson = Gson()
    private var isRunning = false

    suspend fun start() = withContext(Dispatchers.IO) {
        if (isRunning) return@withContext
        try {
            serverSocket = ServerSocket(PORT)
            isRunning = true
            Log.d("MeshServer", "Server started on port $PORT")
            
            while (isRunning) {
                val client = serverSocket!!.accept()
                val clientIp = client.inetAddress.hostAddress
                Log.d("MeshServer", "Client connected: $clientIp")
                
                // Add the incoming client to the routing table so we can forward back to them later
                if (clientIp != null) {
                    router.addOrUpdatePeer("Peer-${clientIp.takeLast(5)}", clientIp)
                }
                
                // Read once
                val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                val messageJson = reader.readLine()
                if (messageJson != null) {
                    try {
                        val message = gson.fromJson(messageJson, MeshMessage::class.java)
                        router.onMessageReceived(message)
                    } catch (e: Exception) {
                        Log.e("MeshServer", "Error parsing message", e)
                    }
                }
                client.close()
            }
        } catch (e: Exception) {
            Log.e("MeshServer", "Server error", e)
        } finally {
            isRunning = false
            serverSocket?.close()
        }
    }

    fun stop() {
        isRunning = false
        serverSocket?.close()
    }
}