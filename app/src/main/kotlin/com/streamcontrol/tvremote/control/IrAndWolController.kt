package com.streamcontrol.tvremote.control

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Hardware Infrared (IR) Blaster + Ethernet Wake-on-LAN controller.
 * - Uses exact factory IR tables read from /vendor/tvconfig/config/ir_config.ini on Toshiba M550NP (lushan):
 *   1. Header 0x22DD, Keymap KIR_ChinaMobile / PIR_ChinaMobile (Power = 0xDC)
 *   2. Header 0x807F, Keymap PIR_Mstar (Power = 0x46)
 *   3. Toshiba REGZA NEC (Header 0x40BF, Power = 0x12) + Hisense/Toshiba (Header 0x00FD, Power = 0x0D)
 * - True NEC 38 kHz LSB-first byte pulse encoding.
 */
class IrAndWolController(context: Context) {

    private val irManager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    val hasIrEmitter: Boolean
        get() = irManager?.hasIrEmitter() == true

    /**
     * Builds a standard 38 kHz NEC frame transmitting 4 bytes [addr1, addr2, cmd, ~cmd] LSB-first per byte.
     */
    private fun buildNecLsbFrame(header16: Int, cmd8: Int): IntArray {
        val b0 = (header16 ushr 8) and 0xFF
        val b1 = header16 and 0xFF
        val b2 = cmd8 and 0xFF
        val b3 = (cmd8.inv()) and 0xFF
        val bytes = intArrayOf(b0, b1, b2, b3)

        val pulses = ArrayList<Int>(68)
        pulses.add(9000)
        pulses.add(4500)
        for (byteVal in bytes) {
            for (bit in 0..7) {
                val isOne = ((byteVal ushr bit) and 1) == 1
                pulses.add(560)
                pulses.add(if (isOne) 1690 else 560)
            }
        }
        pulses.add(560)
        pulses.add(42000)
        return pulses.toIntArray()
    }

    suspend fun transmitIrCommand(cmd: IrCommand): Boolean = withContext(Dispatchers.IO) {
        val ir = irManager ?: return@withContext false
        if (!ir.hasIrEmitter()) return@withContext false
        try {
            // Primary factory table from /vendor/tvconfig/config/ir_config.ini (Header 0x22DD)
            ir.transmit(38000, buildNecLsbFrame(0x22DD, cmd.factory22dd))

            if (cmd == IrCommand.POWER) {
                // Also fire PM51 MStar standby wake code (0x807F : 0x46) + Toshiba REGZA (0x40BF : 0x12) + Hisense/Toshiba (0x00FD : 0x0D)
                Thread.sleep(75)
                ir.transmit(38000, buildNecLsbFrame(0x807F, 0x46))
                Thread.sleep(75)
                ir.transmit(38000, buildNecLsbFrame(0x40BF, 0x12))
                Thread.sleep(75)
                ir.transmit(38000, buildNecLsbFrame(0x00FD, 0x0D))
            } else if (cmd.toshiba40bf != null) {
                Thread.sleep(65)
                ir.transmit(38000, buildNecLsbFrame(0x40BF, cmd.toshiba40bf))
            }
            Log.i(TAG, "IR Blasted (LSB NEC): ${cmd.name}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "IR transmit error: ${e.message}")
            false
        }
    }

    suspend fun sendWakeOnLan(macAddress: String, subnetBroadcast: String = "192.168.10.255", directIp: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val cleanHex = macAddress.replace(":", "").replace("-", "").trim()
                if (cleanHex.length != 12) return@withContext false
                val macBytes = ByteArray(6) { i ->
                    cleanHex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                val packetBytes = ByteArray(6 + 16 * 6)
                for (i in 0 until 6) packetBytes[i] = 0xFF.toByte()
                for (rep in 0 until 16) {
                    System.arraycopy(macBytes, 0, packetBytes, 6 + rep * 6, 6)
                }

                DatagramSocket().use { sock ->
                    sock.broadcast = true
                    val targets = buildList {
                        add(InetAddress.getByName("255.255.255.255"))
                        runCatching { add(InetAddress.getByName(subnetBroadcast)) }
                        if (!directIp.isNullOrBlank()) {
                            runCatching { add(InetAddress.getByName(directIp)) }
                        }
                    }
                    for (addr in targets) {
                        sock.send(DatagramPacket(packetBytes, packetBytes.size, addr, 9))
                        sock.send(DatagramPacket(packetBytes, packetBytes.size, addr, 7))
                    }
                }
                Log.i(TAG, "Sent Wake-on-LAN Magic Packet to $macAddress")
                true
            } catch (e: Exception) {
                Log.e(TAG, "WoL failed: ${e.message}")
                false
            }
        }

    // Exact codes from Toshiba M550NP /vendor/tvconfig/config/ir_config.ini [KIR_ChinaMobile_Keymap] + Toshiba REGZA 0x40BF
    enum class IrCommand(val factory22dd: Int, val toshiba40bf: Int? = null) {
        POWER(0xDC, 0x12),
        MUTE(0x9C, 0x10),
        VOL_UP(0x80, 0x1A),
        VOL_DOWN(0x81, 0x1E),
        CH_UP(0x85, 0x1B),
        CH_DOWN(0x86, 0x1F),
        UP(0xCA, 0x19),
        DOWN(0xD2, 0x1D),
        LEFT(0x99, 0x42),
        RIGHT(0xC1, 0x40),
        OK(0xCE, 0x21),
        BACK(0x95, 0x43),
        HOME(0x88, 0x7E),
        MENU(0x82, 0x16),
        INPUT(0x82, 0x0F),
        PLAY_PAUSE(0xD9, 0x51),
        REWIND(0x99, null),
        FAST_FORWARD(0xC1, null),
        DIGIT_0(0x87, 0x00),
        DIGIT_1(0x92, 0x01),
        DIGIT_2(0x93, 0x02),
        DIGIT_3(0xCC, 0x03),
        DIGIT_4(0x8E, 0x04),
        DIGIT_5(0x8F, 0x05),
        DIGIT_6(0xC8, 0x06),
        DIGIT_7(0x8A, 0x07),
        DIGIT_8(0x8B, 0x08),
        DIGIT_9(0xC4, 0x09)
    }

    companion object {
        private const val TAG = "IrAndWol"
    }
}
