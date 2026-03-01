package com.deadnet.network

import com.deadnet.routing.MeshMessage
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket
import android.util.Log

class MeshClient {
    private val PORT = 8888
    private val gson = Gson()

    suspend fun sendMessage(ipAddress: String, message: MeshMessage): Boolean = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = Socket()
            socket.bind(null)
            socket.connect(InetSocketAddress(ipAddress, PORT), 5000)
            
            val writer = PrintWriter(socket.getOutputStream(), true)
            val json = gson.toJson(message)
            writer.println(json)
            Log.d("MeshClient", "Sent message to $ipAddress")
            true
        } catch (e: Exception) {
            Log.e("MeshClient", "Failed to send to $ipAddress", e)
            false
        } finally {
            socket?.close()
        }
    }
}