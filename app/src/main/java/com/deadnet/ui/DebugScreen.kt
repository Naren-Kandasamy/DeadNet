package com.deadnet.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.deadnet.routing.Router
import kotlinx.coroutines.flow.StateFlow

@Composable
fun DebugScreen(
    router: Router,
    connectionStatus: StateFlow<String>,
    onHostClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val logs by router.logs.collectAsState()
    val status by connectionStatus.collectAsState()
    var isDiscovering by remember { mutableStateOf(false) }
    var messageText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "DeadNet Mesh", style = MaterialTheme.typography.headlineMedium)
        Text(text = "Status: $status", style = MaterialTheme.typography.bodyMedium)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onHostClick) {
                Text("1. Host (Middleman)")
            }
            Button(onClick = { 
                isDiscovering = true
                onDiscoverClick() 
            }) {
                Text("2. Join")
            }
        }

        if (isDiscovering && status == "Disconnected") {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = messageText,
            onValueChange = { messageText = it },
            label = { Text("Custom Message") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Button(
            onClick = { 
                if (messageText.isNotBlank()) {
                    onSendMessage(messageText)
                    messageText = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Send Message")
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        Text(text = "Routing Logs", style = MaterialTheme.typography.titleMedium)
        Divider()
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(logs) { log ->
                Text(
                    text = log,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}