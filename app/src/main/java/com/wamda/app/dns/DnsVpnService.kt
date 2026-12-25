package com.wamda.app.dns

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.wamda.app.MainActivity
import com.wamda.app.R
import com.wamda.app.data.Prefs
import com.wamda.app.data.Resolver
import com.wamda.app.data.Resolvers
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors

/**
 * A local DNS switch, not a tunnel.
 *
 * The only thing that enters the VPN interface is DNS: the phone is told its resolver is [FAKE_DNS],
 * one route points that single address into the interface, and every query that arrives there is
 * answered by asking the resolver the user picked. No other traffic is routed, so nothing leaves the
 * phone and stopping the service removes the route and the DNS setting with it.
 */
class DnsVpnService : VpnService() {

    companion object {
        const val ACTION_CONNECT = "com.wamda.app.action.CONNECT"
        const val ACTION_DISCONNECT = "com.wamda.app.action.DISCONNECT"
        const val EXTRA_RESOLVER = "resolver"

        private const val CHANNEL_ID = "vpn"
        private const val NOTIFICATION_ID = 41
        private const val FAKE_DNS = "10.111.222.2"
        private const val TUN_ADDRESS = "10.111.222.1"
    }

    private var tun: ParcelFileDescriptor? = null
    private var output: FileOutputStream? = null
    private val writeLock = Any()
    private val workers = Executors.newFixedThreadPool(4)

    @Volatile
    private var running = false
    private var resolver: Resolver = Resolvers.all[1]

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            stopVpn()
            return START_NOT_STICKY
        }
        val prefs = Prefs(this)
        resolver = Resolvers.byId(intent?.getStringExtra(EXTRA_RESOLVER) ?: prefs.resolverId)
        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        if (running) stopVpn()

        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .setMtu(1500)
            .addAddress(TUN_ADDRESS, 32)
            .addDnsServer(FAKE_DNS)
            .addRoute(FAKE_DNS, 32)

        val descriptor = try {
            builder.establish()
        } catch (_: Exception) {
            null
        }

        if (descriptor == null) {
            stopSelf()
            return
        }

        tun = descriptor
        output = FileOutputStream(descriptor.fileDescriptor)
        running = true

        startNotification()

        val prefs = Prefs(this)
        prefs.connected = true
        prefs.resolverId = resolver.id
        VpnState.activeResolver.value = resolver.id
        VpnState.connected.value = true

        Thread({ readLoop(descriptor) }, "dns-relay").start()
    }

    private fun readLoop(descriptor: ParcelFileDescriptor) {
        val input = FileInputStream(descriptor.fileDescriptor)
        val buffer = ByteArray(32767)
        try {
            while (running) {
                val read = input.read(buffer)
                if (read <= 0) continue
                val packet = buffer.copyOf(read)
                if (!isDnsQuery(packet)) continue
                workers.execute { relay(packet) }
            }
        } catch (_: Exception) {
        } finally {
            try {
                input.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun isDnsQuery(packet: ByteArray): Boolean {
        if (packet.size < 28) return false
        if ((packet[0].toInt() and 0xF0) != 0x40) return false
        val headerLength = (packet[0].toInt() and 0x0F) * 4
        if (headerLength < 20 || packet.size < headerLength + 8) return false
        if (packet[9].toInt() != 17) return false
        val destination = "${packet[16].toInt() and 0xFF}.${packet[17].toInt() and 0xFF}." +
            "${packet[18].toInt() and 0xFF}.${packet[19].toInt() and 0xFF}"
        if (destination != FAKE_DNS) return false
        val port = ((packet[headerLength + 2].toInt() and 0xFF) shl 8) or (packet[headerLength + 3].toInt() and 0xFF)
        return port == 53
    }

    private fun relay(packet: ByteArray) {
        val headerLength = (packet[0].toInt() and 0x0F) * 4
        val clientAddress = packet.copyOfRange(12, 16)
        val clientPort = ((packet[headerLength].toInt() and 0xFF) shl 8) or (packet[headerLength + 1].toInt() and 0xFF)
        val udpLength = ((packet[headerLength + 4].toInt() and 0xFF) shl 8) or (packet[headerLength + 5].toInt() and 0xFF)
        if (udpLength < 9 || headerLength + udpLength > packet.size) return
        val payload = packet.copyOfRange(headerLength + 8, headerLength + udpLength)

        val answer = ask(resolver.ipv4, payload) ?: ask(resolver.ipv6, payload)
        if (answer != null) writeReply(clientAddress, clientPort, answer)
    }

    /** One DNS query to one address. IPv4 first, then the resolver's IPv6 address if the path has no IPv4. */
    private fun ask(server: String, payload: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            protect(socket)
            socket.soTimeout = 3000
            val target = InetSocketAddress(InetAddress.getByName(server), 53)
            socket.send(DatagramPacket(payload, payload.size, target))
            val buffer = ByteArray(4096)
            val reply = DatagramPacket(buffer, buffer.size)
            socket.receive(reply)
            reply.data.copyOfRange(reply.offset, reply.offset + reply.length)
        } catch (_: Exception) {
            null
        } finally {
            socket?.close()
        }
    }

    private fun writeReply(clientAddress: ByteArray, clientPort: Int, payload: ByteArray) {
        val total = 20 + 8 + payload.size
        val packet = ByteArray(total)

        packet[0] = 0x45
        packet[2] = ((total shr 8) and 0xFF).toByte()
        packet[3] = (total and 0xFF).toByte()
        packet[8] = 64
        packet[9] = 17

        val source = InetAddress.getByName(FAKE_DNS).address
        System.arraycopy(source, 0, packet, 12, 4)
        System.arraycopy(clientAddress, 0, packet, 16, 4)

        var sum = 0
        var index = 0
        while (index < 20) {
            sum += ((packet[index].toInt() and 0xFF) shl 8) or (packet[index + 1].toInt() and 0xFF)
            index += 2
        }
        while (sum shr 16 != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        val checksum = sum.inv() and 0xFFFF
        packet[10] = ((checksum shr 8) and 0xFF).toByte()
        packet[11] = (checksum and 0xFF).toByte()

        packet[20] = 0
        packet[21] = 53
        packet[22] = ((clientPort shr 8) and 0xFF).toByte()
        packet[23] = (clientPort and 0xFF).toByte()
        val length = 8 + payload.size
        packet[24] = ((length shr 8) and 0xFF).toByte()
        packet[25] = (length and 0xFF).toByte()
        packet[26] = 0
        packet[27] = 0

        System.arraycopy(payload, 0, packet, 28, payload.size)

        synchronized(writeLock) {
            try {
                output?.write(packet)
                output?.flush()
            } catch (_: Exception) {
            }
        }
    }

    private fun startNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW)
            channel.setShowBadge(false)
            manager.createNotificationChannel(channel)
        }

        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, DnsVpnService::class.java).setAction(ACTION_DISCONNECT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bolt)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text, resolver.name))
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .addAction(0, getString(R.string.notif_stop), stop)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopVpn() {
        running = false
        VpnState.connected.value = false
        VpnState.activeResolver.value = null
        Prefs(this).connected = false
        try {
            output?.close()
        } catch (_: Exception) {
        }
        try {
            tun?.close()
        } catch (_: Exception) {
        }
        output = null
        tun = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopVpn()
    }

    override fun onDestroy() {
        running = false
        try {
            tun?.close()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
