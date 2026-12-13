package org.team9410.phoneds.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import org.team9410.phoneds.protocol.AllianceStation
import org.team9410.phoneds.protocol.DsProtocol
import org.team9410.phoneds.protocol.Heartbeat
import org.team9410.phoneds.protocol.JoystickState
import org.team9410.phoneds.protocol.LinkHealth
import org.team9410.phoneds.protocol.LinkPacket
import org.team9410.phoneds.protocol.LinkSnapshot
import org.team9410.phoneds.protocol.RobotRestart
import org.team9410.phoneds.protocol.SafetyController
import org.team9410.phoneds.protocol.SequenceCounter
import org.team9410.phoneds.protocol.StatusPacket
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.time.Instant
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicReference

// Sends a packet to the robot every 20 ms and listens for its replies on port 1150.
// Runs on two background threads so a busy UI never delays packets.
// Robot Wi-Fi has no internet, so sockets are bound to Wi-Fi; otherwise Android would send over cellular.
class DsConnection(
    context: Context,
    // Read on the send thread every tick
    private val joystick: () -> JoystickState?,
    // True on the controller screen. Sent in the heartbeat so demo-mode robots only cap touch driving.
    private val controllerMode: () -> Boolean,
    // Read on the send thread every tick
    private val alliance: () -> AllianceStation,
    // Decides enable and e-stop for every packet
    private val safety: SafetyController,
    // Sets the reboot or restart code request bit for a few packets when asked
    private val restart: RobotRestart,
    // Called on the main thread when what we know about the robot changes
    private val onStatus: (LinkSnapshot) -> Unit,
) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    // Phone Wi-Fi saves power by sleeping between packets, which adds 100+ ms gaps.
    // This lock keeps it awake and low-latency while the link runs (the app is on screen).
    private val wifiLock = context.getSystemService(WifiManager::class.java).createWifiLock(
        if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY
        else @Suppress("DEPRECATION") WifiManager.WIFI_MODE_FULL_HIGH_PERF,
        "phoneds:link",
    ).apply { setReferenceCounted(false) }
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var running = false
    @Volatile private var address: InetAddress? = null
    @Volatile private var wifi: Network? = null
    @Volatile private var reopen = true
    private val socket = AtomicReference<DatagramSocket?>(null)
    private var sendThread: Thread? = null
    private var receiveThread: Thread? = null
    private var tcpThread: Thread? = null
    private val tcpSocket = AtomicReference<Socket?>(null)

    // Replies are handed from the receive thread to the send thread, which owns LinkHealth
    private val lastReply = AtomicReference<Pair<StatusPacket, Long>?>(null)

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            wifi = network
            reopen = true
        }

        override fun onLost(network: Network) {
            if (wifi == network) {
                wifi = null
                reopen = true
            }
        }
    }

    fun start(robotAddress: String) {
        if (running) stop()
        address = try {
            InetAddress.getByName(robotAddress)
        } catch (e: IOException) {
            Log.w(TAG, "Bad address $robotAddress", e)
            null
        }
        running = true
        reopen = true
        wifiLock.acquire()
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            // Robot radios and Systemcore have no internet
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivity.registerNetworkCallback(request, wifiCallback)
        sendThread = Thread(::sendLoop, "ds-send").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
        receiveThread = Thread(::receiveLoop, "ds-receive").apply { start() }
        tcpThread = Thread(::tcpLoop, "ds-tcp").apply { start() }
    }

    fun stop() {
        if (!running) return
        running = false
        safety.linkStopped(System.nanoTime())
        try {
            connectivity.unregisterNetworkCallback(wifiCallback)
        } catch (_: IllegalArgumentException) {
            // Already unregistered
        }
        socket.getAndSet(null)?.close()
        closeTcp()
        wifiLock.release()
        sendThread?.join(200)
        receiveThread?.join(200)
        tcpThread?.join(200)
        sendThread = null
        receiveThread = null
        tcpThread = null
        wifi = null
        lastReply.set(null)
        mainHandler.post { onStatus(LinkSnapshot()) }
    }

    private fun sendLoop() {
        val health = LinkHealth()
        val sequence = SequenceCounter()
        val heartbeat = Heartbeat()
        val timeZone = TimeZone.getDefault().id
        var lastPosted: LinkSnapshot? = null
        var next = System.nanoTime()
        while (running) {
            if (reopen) {
                reopen = false
                openSocket()
                health.reset()
            }
            val now = System.nanoTime()
            lastReply.getAndSet(null)?.let { (packet, at) -> health.onReply(packet, at) }
            val snapshot = health.snapshot(now)
            // Ticks even with no socket, so the watchdogs keep running
            val command = safety.tick(now, snapshot)
            restart.update(now, snapshot)

            val target = address
            val s = socket.get()
            if (target != null && s != null) {
                val bytes = LinkPacket.build(
                    sequence = sequence.next(),
                    command = command,
                    joystick = joystick(),
                    heartbeat = if (Heartbeat.SEND) heartbeat.next(controllerMode()) else null,
                    dateRequested = snapshot.dateRequested,
                    now = Instant.now(),
                    timeZone = timeZone,
                    restart = restart.nextBit(command.enabled),
                    alliance = alliance(),
                ).encode()
                try {
                    s.send(DatagramPacket(bytes, bytes.size, target, DsProtocol.ROBOT_PORT))
                } catch (e: IOException) {
                    // No route yet (Wi-Fi off, wrong network). Keep trying every tick.
                    Log.v(TAG, "send failed: ${e.message}")
                }
            }

            if (snapshot != lastPosted) {
                lastPosted = snapshot
                mainHandler.post { if (running) onStatus(snapshot) }
            }

            // Fixed 20 ms rate. If we fall far behind, start counting again instead of bursting.
            next += DsProtocol.SEND_PERIOD_MS * 1_000_000
            val wait = next - System.nanoTime()
            if (wait > 0) {
                Thread.sleep(wait / 1_000_000, (wait % 1_000_000).toInt())
            } else if (wait < -100_000_000) {
                next = System.nanoTime()
            }
        }
    }

    private fun receiveLoop() {
        val buffer = ByteArray(1500)
        while (running) {
            val s = socket.get()
            if (s == null) {
                Thread.sleep(20)
                continue
            }
            try {
                val packet = DatagramPacket(buffer, buffer.size)
                s.receive(packet)
                // Only listen to the robot we're talking to
                if (packet.address != address) continue
                StatusPacket.decode(buffer, packet.length)?.let { lastReply.set(it to System.nanoTime()) }
            } catch (_: SocketTimeoutException) {
                // Lets the loop notice stop() and socket changes
            } catch (e: IOException) {
                // Socket was closed while switching networks
                if (running) Thread.sleep(20)
            }
        }
    }

    // Keeps a TCP connection to port 1740 open, reconnecting every second if it drops.
    // Nothing is sent; incoming bytes (robot console messages) are read and dropped.
    // Enable and e-stop never depend on this: they only travel in the UDP packets.
    private fun tcpLoop() {
        val buffer = ByteArray(4096)
        while (running) {
            val target = address
            if (target == null) {
                Thread.sleep(1000)
                continue
            }
            val s = Socket()
            try {
                wifi?.bindSocket(s)
                s.connect(InetSocketAddress(target, DsProtocol.TCP_PORT), 1000)
                s.soTimeout = 200
                tcpSocket.set(s)
                while (running && !s.isClosed) {
                    try {
                        if (s.getInputStream().read(buffer) < 0) break
                    } catch (_: SocketTimeoutException) {
                        // Lets the loop notice stop()
                    }
                }
            } catch (e: IOException) {
                Log.v(TAG, "tcp: ${e.message}")
            } finally {
                closeTcp()
                try { s.close() } catch (_: IOException) {}
            }
            if (running) Thread.sleep(1000)
        }
    }

    private fun closeTcp() {
        try {
            tcpSocket.getAndSet(null)?.close()
        } catch (_: IOException) {
            // Already closed
        }
    }

    // One socket on port 1150 for both sending and receiving, bound to Wi-Fi when there is one.
    // With no Wi-Fi network (e.g. the phone is the hotspot) it's left unbound so Android picks the route.
    private fun openSocket() {
        socket.getAndSet(null)?.close()
        val s = try {
            DatagramSocket(null).apply {
                reuseAddress = true
                soTimeout = 100
                bind(InetSocketAddress(DsProtocol.DS_PORT))
            }
        } catch (e: IOException) {
            Log.w(TAG, "Can't open port ${DsProtocol.DS_PORT}", e)
            reopen = true
            return
        }
        wifi?.let { network ->
            try {
                network.bindSocket(s)
            } catch (e: IOException) {
                Log.w(TAG, "Can't bind to Wi-Fi", e)
            }
        }
        socket.set(s)
    }

    private companion object {
        const val TAG = "DsConnection"
    }
}
