# DeadNet 📡

**DeadNet** is an offline, decentralized mesh communication Android app built as an MVP to prove the viability of infrastructure-free messaging. It utilizes Android's Wi-Fi Direct API to form a dynamic local network, allowing devices to send messages to each other without needing an internet connection, a local router, or cell service.

## Key Features

* **100% Offline Networking:** Bypasses ISPs and routers entirely by establishing direct device-to-device connections.
* **Multi-Hop Routing Logic:** Implements a central "Host" topology where a middleman device routes messages between clients that cannot see each other directly.
* **Gossip Protocol MVP:**
  * Uses unique `messageId`s (UUIDs) to prevent duplicate processing.
  * Implements a Time-To-Live (TTL) counter for messages to prevent infinite routing loops.
* **Adaptive Peer Logic:** Ranks connected peers using a heuristic score (Battery, Uptime, RSSI) and intelligently routes data over raw TCP sockets.
* **Real-time Diagnostics:** A modern Jetpack Compose UI that logs real-time connection status, IP assignments, and every routing decision made by the node.

## Technology Stack

* **Language:** Kotlin
* **Platform:** Android (Min SDK 26, Target SDK 34)
* **UI Framework:** Jetpack Compose (Material 3)
* **Networking:** 
  * `WifiP2pManager` (Wi-Fi Direct with `WpsInfo.PBC` for strict offline negotiation)
  * TCP Sockets (`java.net.ServerSocket` and `Socket`)
* **Serialization:** Gson (JSON payload conversion)
* **Concurrency:** Kotlin Coroutines (`Dispatchers.IO`) & StateFlow

## How to Demo the Mesh (3-Device Setup)

To prove the multi-hop capabilities of DeadNet, you need 3 physical Android phones (Emulators do not support Wi-Fi Direct).

**1. Isolate the Network**
* Put all 3 phones into **Airplane Mode**.
* Turn **Wi-Fi ON** manually, but ensure you are *not* connected to any local network or router.

**2. Form the Topology (A -> B -> C)**
* On **Phone B** (The middleman router), open the app and tap **"1. Host (Middleman)"**. Wait for the status to say `Connected (Group Owner)`.
* On **Phone A** and **Phone C**, open the app and tap **"2. Join"**. 
* On **Phone B**, an Android system prompt will appear asking to accept the incoming Wi-Fi Direct connections. Tap **Accept** for both.
* Phones A and C will now show `Connected to GO: [IP Address]`. 

**3. Test the Routing**
* Type a custom message on **Phone A** and tap **Send Message**.
* Watch the UI on **Phone B**; it will receive the payload, check the TTL, and actively route it forward.
* **Phone C** will instantly receive and log the message! Phone A just talked to Phone C without the internet, routed entirely through Phone B.

## Build Instructions (CLI)

If you don't want to use Android Studio, you can build the APK directly from the terminal using the Gradle Wrapper or local Gradle installation.

```bash
# Clone the repository
git clone https://github.com/YOUR_USERNAME/deadnet.git
cd deadnet

# Make sure you have your Android SDK path set in local.properties
echo "sdk.dir=/path/to/your/Android/Sdk" > local.properties

# Build the debug APK
gradle assembleDebug

# Install via ADB to a connected phone
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Current Constraints & Future Scope

* **Android Wi-Fi Direct Limitations:** Android devices generally cannot act as a Group Owner (Host) and a Client simultaneously. This MVP uses a star topology around a central host to simulate the multi-hop behavior.
* **Continuous Scanning:** Background scanning is throttled by Android OS. Future iterations should implement BLE (Bluetooth Low Energy) for continuous, low-power background discovery, switching to Wi-Fi Direct only during payload transfer.
* **Security:** Payloads are currently sent as plaintext JSON over the local socket. 
