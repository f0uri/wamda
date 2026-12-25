package com.wamda.app.dns

import android.content.Context
import android.net.ConnectivityManager
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URL

/**
 * Two honest measurements.
 *
 * [dnsMs] is the round trip of a real DNS query to one resolver.
 * [siteStartMs] is the time to the first byte of a real page, so it covers DNS, the connection and TLS:
 * how long a site takes to start answering.
 */
object Probe {

    private fun query(id: Int, name: String): ByteArray {
        val out = ByteArrayOutputStream()
        out.write((id shr 8) and 0xFF)
        out.write(id and 0xFF)
        out.write(0x01); out.write(0x00)
        out.write(0x00); out.write(0x01)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        for (label in name.split('.')) {
            val bytes = label.toByteArray()
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        out.write(0x00); out.write(0x01)
        out.write(0x00); out.write(0x01)
        return out.toByteArray()
    }

    fun dnsMs(server: String, name: String = "www.google.com", timeoutMs: Int = 1500, tries: Int = 3): Long? {
        var best: Long? = null
        repeat(tries) {
            val id = (System.nanoTime() and 0xFFFF).toInt()
            val payload = query(id, name)
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket()
                socket.soTimeout = timeoutMs
                val target = InetSocketAddress(InetAddress.getByName(server), 53)
                val started = System.nanoTime()
                socket.send(DatagramPacket(payload, payload.size, target))
                val buffer = ByteArray(1500)
                val reply = DatagramPacket(buffer, buffer.size)
                socket.receive(reply)
                val elapsed = (System.nanoTime() - started) / 1_000_000
                if (reply.length >= 12 && elapsed in 1 until timeoutMs.toLong()) {
                    best = best?.let { minOf(it, elapsed) } ?: elapsed
                }
            } catch (_: Exception) {
            } finally {
                socket?.close()
            }
        }
        return best
    }

    fun siteStartMs(url: String = "https://www.gstatic.com/generate_204", timeoutMs: Int = 6000, tries: Int = 2): Long? {
        var best: Long? = null
        repeat(tries) {
            var connection: HttpURLConnection? = null
            try {
                val started = System.nanoTime()
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = timeoutMs
                    readTimeout = timeoutMs
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("Connection", "close")
                    setRequestProperty("User-Agent", "Wamda")
                }
                connection.connect()
                val code = connection.responseCode
                val stream = if (code in 200..399) connection.inputStream else connection.errorStream
                stream?.read()
                val elapsed = (System.nanoTime() - started) / 1_000_000
                if (code in 200..399 && elapsed > 0) {
                    best = best?.let { minOf(it, elapsed) } ?: elapsed
                }
                stream?.close()
            } catch (_: Exception) {
            } finally {
                connection?.disconnect()
            }
        }
        return best
    }

    /** The DNS servers the phone is using right now, in the order the system reports them. */
    fun systemDns(context: Context): List<String> = try {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork
        val properties = network?.let { manager.getLinkProperties(it) }
        properties?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}
