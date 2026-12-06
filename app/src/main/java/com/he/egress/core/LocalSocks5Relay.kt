package com.he.egress.core

import java.io.EOFException
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

class LocalSocks5Relay(private val upstream: ProxyConfig) {
    private var server: ServerSocket? = null
    var port: Int = 0
        private set

    fun start() {
        val ss = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        server = ss
        port = ss.localPort
        Thread {
            while (!ss.isClosed) {
                try {
                    val client = ss.accept()
                    Thread { handle(client) }.apply { isDaemon = true; start() }
                } catch (_: Exception) { }
            }
        }.apply { isDaemon = true; name = "socks5-relay"; start() }
    }

    fun stop() {
        runCatching { server?.close() }
        server = null
    }

    private fun handle(client: Socket) {
        var upstreamSocket: Socket? = null
        try {
            client.soTimeout = 15_000
            val cin = client.getInputStream().buffered()
            val cout = client.getOutputStream()

            if (cin.read() != 5) return
            val n = cin.read()
            cin.readFully(ByteArray(n))
            cout.write(byteArrayOf(5, 0)); cout.flush()

            val hdr = ByteArray(4)
            cin.readFully(hdr)
            if (hdr[0].toInt() != 5 || hdr[1].toInt() != 1) return
            val atyp = hdr[3].toInt() and 0xff
            val addrLen = when (atyp) {
                1 -> 4; 4 -> 16
                3 -> cin.read().also { if (it < 0) throw EOFException() }
                else -> return
            }
            val addr = ByteArray(addrLen); cin.readFully(addr)
            val portBytes = ByteArray(2); cin.readFully(portBytes)

            val up = Socket()
            up.connect(InetSocketAddress(upstream.host, upstream.port), 10_000)
            up.soTimeout = 15_000
            upstreamSocket = up
            val uin = up.getInputStream().buffered()
            val uout = up.getOutputStream()

            uout.write(byteArrayOf(5, 1, 2)); uout.flush()
            val greet = ByteArray(2); uin.readFully(greet)
            if (greet[0].toInt() != 5 || greet[1].toInt() != 2) { fail(cout); return }

            val uB = upstream.username.toByteArray(Charsets.UTF_8)
            val pB = upstream.password.toByteArray(Charsets.UTF_8)
            val auth = ByteArray(3 + uB.size + pB.size)
            auth[0] = 1
            auth[1] = uB.size.toByte()
            System.arraycopy(uB, 0, auth, 2, uB.size)
            auth[2 + uB.size] = pB.size.toByte()
            System.arraycopy(pB, 0, auth, 3 + uB.size, pB.size)
            uout.write(auth); uout.flush()
            val aResp = ByteArray(2); uin.readFully(aResp)
            if (aResp[1].toInt() != 0) { fail(cout); return }

            val req = ByteArray(4 + (if (atyp == 3) 1 else 0) + addrLen + 2)
            req[0] = 5; req[1] = 1; req[2] = 0; req[3] = atyp.toByte()
            var off = 4
            if (atyp == 3) req[off++] = addrLen.toByte()
            System.arraycopy(addr, 0, req, off, addrLen); off += addrLen
            req[off++] = portBytes[0]; req[off] = portBytes[1]
            uout.write(req); uout.flush()

            val resp = ByteArray(4); uin.readFully(resp)
            val repAtyp = resp[3].toInt() and 0xff
            val repLen = when (repAtyp) {
                1 -> 4; 4 -> 16; 3 -> uin.read().also { if (it < 0) throw EOFException() }; else -> 0
            }
            uin.readFully(ByteArray(repLen))
            uin.readFully(ByteArray(2))
            if (resp[1].toInt() != 0) { fail(cout); return }

            cout.write(byteArrayOf(5, 0, 0, 1, 0, 0, 0, 0, 0, 0)); cout.flush()

            Thread {
                runCatching { cin.copyTo(uout) }
                runCatching { up.shutdownOutput() }
            }.apply { isDaemon = true; start() }

            runCatching { uin.copyTo(cout); cout.flush() }
            runCatching { client.shutdownOutput() }
        } catch (_: Exception) {
            runCatching { client.close() }
        } finally {
            runCatching { upstreamSocket?.close() }
        }
    }

    private fun fail(cout: java.io.OutputStream) {
        runCatching { cout.write(byteArrayOf(5, 4, 0, 1, 0, 0, 0, 0, 0, 0)); cout.flush() }
    }

    private fun InputStream.readFully(b: ByteArray) {
        var off = 0
        while (off < b.size) {
            val r = read(b, off, b.size - off)
            if (r < 0) throw EOFException()
            off += r
        }
    }
}
