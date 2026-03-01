package com.deadnet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.deadnet.discovery.WifiDirectManager
import com.deadnet.network.MeshClient
import com.deadnet.network.MeshServer
import com.deadnet.routing.Router
import com.deadnet.ui.DebugScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {

    private val myDeviceId = UUID.randomUUID().toString().take(8)
    private val client = MeshClient()
    private val router = Router(myDeviceId) { targetIp, message ->
        lifecycleScope.launch {
            val success = client.sendMessage(targetIp, message)
            if (!success) {
                // Handle failure if needed
            }
        }
    }
    private val server = MeshServer(router)
    private lateinit var wifiDirectManager: WifiDirectManager
    
    private val connectionStatus = MutableStateFlow("Disconnected")

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.all { it }) {
            // Permissions granted, we wait for user to click Host or Join
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        lifecycleScope.launch {
            server.start()
        }

        wifiDirectManager = WifiDirectManager(
            context = this,
            onPeersUpdated = { peers ->
                if (peers.isNotEmpty() && connectionStatus.value == "Disconnected") {
                    // Automatically connect to the first found peer to form the star topology
                    wifiDirectManager.connectToPeer(peers.first())
                }
            },
            onConnectionInfoAvailable = { info ->
                if (info.groupFormed) {
                    val goIp = info.groupOwnerAddress?.hostAddress
                    val isGO = info.isGroupOwner
                    
                    if (isGO) {
                        connectionStatus.value = "Connected (Group Owner)"
                    } else if (goIp != null && connectionStatus.value != "Connected to GO: $goIp") {
                        connectionStatus.value = "Connected to GO: $goIp"
                        // Add GO as a peer to the router with known IP
                        router.addOrUpdatePeer("GroupOwner", goIp)
                        
                        // IMPORTANT: Send a dummy heartbeat to the GO so it can register our IP!
                        lifecycleScope.launch {
                            val heartbeat = com.deadnet.routing.MeshMessage(
                                senderId = myDeviceId, 
                                payload = "HEARTBEAT", 
                                ttl = 1
                            )
                            client.sendMessage(goIp, heartbeat)
                        }
                    }
                } else {
                    connectionStatus.value = "Disconnected"
                }
            }
        )

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DebugScreen(
                        router = router,
                        connectionStatus = connectionStatus,
                        onHostClick = { checkPermissions { wifiDirectManager.createGroup() } },
                        onDiscoverClick = { checkPermissions { wifiDirectManager.discoverPeers() } },
                        onSendMessage = { msg -> router.broadcastNewMessage(msg) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        wifiDirectManager.startRegistration()
    }

    override fun onPause() {
        super.onPause()
        wifiDirectManager.stopRegistration()
    }

    override fun onDestroy() {
        super.onDestroy()
        server.stop()
    }

    private fun checkPermissions(onGranted: () -> Unit) {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_WIFI_STATE,
            Manifest.permission.CHANGE_WIFI_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }

        val missing = permissions.filter { 
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED 
        }

        if (missing.isEmpty()) {
            onGranted()
        } else {
            requestPermissionLauncher.launch(missing.toTypedArray())
        }
    }
}