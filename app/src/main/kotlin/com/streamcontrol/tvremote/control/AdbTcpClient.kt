package com.streamcontrol.tvremote.control

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/**
 * Lightweight pure-Kotlin ADB over TCP (port 5555) client.
 * Sends instant `input keyevent` and `input text` commands to Bedroom TV over LAN.
 */
class AdbTcpClient(private val context: Context) {

    private val mutex = Mutex()
    private var socket: Socket? = null
    private var input: DataInputStream? = null
    private var output: OutputStream? = null
    private var nextLocalId = 10

    @Volatile var isConnected: Boolean = false
        private set

    private val keyPair: KeyPair by lazy { loadOrGenerateRsaKeyPair() }

    suspend fun ensureConnected(host: String, port: Int = 5555): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isConnected && socket?.isConnected == true && socket?.isClosed == false) {
                return@withLock true
            }
            closeQuietly()
            try {
                val s = Socket()
                s.tcpNoDelay = true
                s.soTimeout = 6000
                s.connect(InetSocketAddress(host, port), 2500)
                val din = DataInputStream(s.getInputStream())
                val out = s.getOutputStream()

                // Send CNXN
                val banner = "host::features=shell_v2,cmd\u0000".toByteArray(Charsets.UTF_8)
                writePacket(out, CMD_CNXN, A_VERSION, MAX_PAYLOAD, banner)

                var pkt = readPacket(din)
                if (pkt.command == CMD_AUTH && pkt.arg0 == ADB_AUTH_TOKEN) {
                    // Sign 20-byte SHA-1 token using raw RSA PKCS#1 v1.5 DigestInfo prefix
                    val sig = signAdbToken(keyPair.private, pkt.payload)
                    writePacket(out, CMD_AUTH, ADB_AUTH_SIGNATURE, 0, sig)
                    pkt = readPacket(din)

                    if (pkt.command == CMD_AUTH && pkt.arg0 == ADB_AUTH_TOKEN) {
                        // First time: send our 524-byte Android RSAPublicKey so TV shows "Allow USB debugging?" once
                        val pubKeyPayload = encodeAndroidRsaPublicKey(keyPair.public as RSAPublicKey)
                        s.soTimeout = 25_000 // give user time to click Allow on TV if first time
                        writePacket(out, CMD_AUTH, ADB_AUTH_RSAPUBLICKEY, 0, pubKeyPayload)
                        pkt = readPacket(din)
                        s.soTimeout = 5000
                    }
                }

                if (pkt.command == CMD_CNXN) {
                    socket = s
                    input = din
                    output = out
                    isConnected = true
                    Log.i(TAG, "ADB TCP connected to $host:$port")
                    true
                } else {
                    closeQuietly()
                    false
                }
            } catch (e: Exception) {
                Log.w(TAG, "ADB TCP connect ($host:$port): ${e.message}")
                closeQuietly()
                false
            }
        }
    }

    suspend fun sendShellCommand(host: String, shellCmd: String): Boolean = withContext(Dispatchers.IO) {
        if (!ensureConnected(host)) return@withContext false
        mutex.withLock {
            val din = input ?: return@withLock false
            val out = output ?: return@withLock false
            try {
                val localId = nextLocalId++
                val openData = "shell:$shellCmd\u0000".toByteArray(Charsets.UTF_8)
                writePacket(out, CMD_OPEN, localId, 0, openData)

                // Read until CLSE
                var remoteId = 0
                var guard = 0
                while (guard++ < 12) {
                    val p = readPacket(din)
                    when (p.command) {
                        CMD_OKAY -> remoteId = p.arg0
                        CMD_WRTE -> {
                            remoteId = p.arg0
                            writePacket(out, CMD_OKAY, localId, remoteId, ByteArray(0))
                        }
                        CMD_CLSE -> {
                            writePacket(out, CMD_CLSE, localId, p.arg0, ByteArray(0))
                            break
                        }
                    }
                }
                true
            } catch (e: Exception) {
                Log.w(TAG, "ADB shell error: ${e.message}")
                closeQuietly()
                false
            }
        }
    }

    suspend fun sendKeyEvent(host: String, keyCode: Int): Boolean =
        sendShellCommand(host, "input keyevent $keyCode")

    suspend fun sendText(host: String, rawText: String): Boolean {
        val escaped = rawText.replace(" ", "%s").replace("'", "").replace("\"", "").replace("&", "").replace(";", "")
        return sendShellCommand(host, "input text \"$escaped\"")
    }

    private fun closeQuietly() {
        isConnected = false
        runCatching { socket?.close() }
        socket = null
        input = null
        output = null
    }

    private data class AdbPacket(val command: Int, val arg0: Int, val arg1: Int, val payload: ByteArray)

    private fun writePacket(out: OutputStream, command: Int, arg0: Int, arg1: Int, payload: ByteArray) {
        var sum = 0
        for (b in payload) sum += (b.toInt() and 0xFF)
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(command)
            putInt(arg0)
            putInt(arg1)
            putInt(payload.size)
            putInt(sum)
            putInt(command.inv())
        }.array()
        out.write(header)
        if (payload.isNotEmpty()) out.write(payload)
        out.flush()
    }

    private fun readPacket(din: DataInputStream): AdbPacket {
        val hdr = ByteArray(24)
        din.readFully(hdr)
        val bb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = bb.int
        val arg0 = bb.int
        val arg1 = bb.int
        val len = bb.int
        bb.int // crc
        bb.int // magic
        val body = if (len > 0) ByteArray(len).also { din.readFully(it) } else ByteArray(0)
        return AdbPacket(cmd, arg0, arg1, body)
    }

    private fun signAdbToken(privateKey: PrivateKey, token20: ByteArray): ByteArray {
        // SHA-1 DigestInfo ASN.1 prefix + 20-byte token encrypted with raw PKCS#1 block type 1
        val sha1Prefix = byteArrayOf(
            0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
            0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
        )
        val toEncrypt = sha1Prefix + token20
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, privateKey)
        return cipher.doFinal(toEncrypt)
    }

    private fun encodeAndroidRsaPublicKey(pub: RSAPublicKey): ByteArray {
        val wordCount = 64 // 2048-bit RSA = 64 uint32 words
        val b32 = BigInteger.ONE.shiftLeft(32)
        val n = pub.modulus
        val r = BigInteger.ONE.shiftLeft(2048)
        val rr = r.multiply(r).mod(n)
        val n0inv = n.mod(b32).modInverse(b32).negate().mod(b32)

        val struct = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        struct.putInt(wordCount)
        struct.putInt(n0inv.toLong().toInt())

        var remN = n
        for (i in 0 until wordCount) {
            val qr = remN.divideAndRemainder(b32)
            struct.putInt(qr[1].toLong().toInt())
            remN = qr[0]
        }

        var remRR = rr
        for (i in 0 until wordCount) {
            val qr = remRR.divideAndRemainder(b32)
            struct.putInt(qr[1].toLong().toInt())
            remRR = qr[0]
        }

        struct.putInt(pub.publicExponent.toInt())
        val b64 = Base64.encodeToString(struct.array(), Base64.NO_WRAP)
        return "$b64 StreamControl@RedmiNote7\u0000".toByteArray(Charsets.UTF_8)
    }

    private fun loadOrGenerateRsaKeyPair(): KeyPair {
        val prefs = context.getSharedPreferences("adb_keys", Context.MODE_PRIVATE)
        val pubB64 = prefs.getString("pub", null)
        val privB64 = prefs.getString("priv", null)
        if (pubB64 != null && privB64 != null) {
            runCatching {
                val kf = KeyFactory.getInstance("RSA")
                val pub = kf.generatePublic(X509EncodedKeySpec(Base64.decode(pubB64, Base64.DEFAULT)))
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(Base64.decode(privB64, Base64.DEFAULT)))
                return KeyPair(pub, priv)
            }
        }
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp = kpg.generateKeyPair()
        prefs.edit()
            .putString("pub", Base64.encodeToString(kp.public.encoded, Base64.NO_WRAP))
            .putString("priv", Base64.encodeToString(kp.private.encoded, Base64.NO_WRAP))
            .apply()
        return kp
    }

    companion object {
        private const val TAG = "AdbTcpClient"
        private const val A_VERSION = 0x01000000
        private const val MAX_PAYLOAD = 4096
        private const val CMD_CNXN = 0x4e584e43
        private const val CMD_OPEN = 0x4e45504f
        private const val CMD_OKAY = 0x59414b4f
        private const val CMD_WRTE = 0x45545257
        private const val CMD_CLSE = 0x45534c43
        private const val CMD_AUTH = 0x48545541
        private const val ADB_AUTH_TOKEN = 1
        private const val ADB_AUTH_SIGNATURE = 2
        private const val ADB_AUTH_RSAPUBLICKEY = 3
    }
}
