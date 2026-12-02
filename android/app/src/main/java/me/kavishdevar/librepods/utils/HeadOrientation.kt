/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package me.kavishdevar.librepods.utils

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.kavishdevar.librepods.bluetooth.AACPManager
import me.kavishdevar.librepods.data.AppleMotionReport
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class Orientation(val pitch: Float = 0f, val yaw: Float = 0f)

/**
 * Head movement shown in the head tracking graph. The values are the head rotation
 * velocities (raw sensor units, 512 = 1 rad/s) on the two axes used for gesture detection.
 */
data class Acceleration(val vertical: Float = 0f, val horizontal: Float = 0f)

/**
 * Parses the motion reports sent by the AirPods over the RTBuddy sensor channel.
 *
 * Packet layout (opcode 0x17):
 *   04 00 04 00 17 00 | descriptor (LE32, 0x00100000 = SensorDataWX) | length (LE16) | protobuf
 * The protobuf is a SensorDataWX message; field 7 (SensorCommand) holds the service type
 * and the raw motion payload (9 byte service header + motion report).
 *
 * Ported from the android/rewrite branch, without pulling in a protobuf dependency.
 */
object HeadTracking {
    private const val TAG = "HeadTracking"

    private const val AACP_HEADER_SIZE = 6
    private const val RTBUDDY_HEADER_SIZE = 6
    private const val SENSOR_DATA_WX_DESCRIPTOR = 0x00100000L

    private const val SERVICE_HEADER_SIZE = 9
    private const val LEGACY_VERSION = 3
    private const val LEGACY_REPORT_SIZE = 49
    private const val COMPACT_REPORT_SIZE = 47
    private const val DROP_FLAG = 0x0080
    private const val GYRO_BIAS_FLAG = 0x0200

    private val _orientation = MutableStateFlow(Orientation())
    val orientation = _orientation.asStateFlow()

    private val _acceleration = MutableStateFlow(Acceleration())
    val acceleration = _acceleration.asStateFlow()

    private val _motionReport = MutableStateFlow<AppleMotionReport?>(null)
    val motionReport = _motionReport.asStateFlow()

    private var referenceQuaternion: List<Float>? = null

    /**
     * Parses a full AACP head tracking packet (opcode 0x17).
     * Returns the motion report, or null if the packet doesn't carry a valid one.
     */
    fun processPacket(packet: ByteArray): AppleMotionReport? {
        val payload = extractMotionPayload(packet) ?: return null
        return updateFromPayload(payload)
    }

    private fun extractMotionPayload(packet: ByteArray): ByteArray? {
        val start = AACP_HEADER_SIZE
        if (packet.size < start + RTBUDDY_HEADER_SIZE) return null

        val descriptor = (packet[start].toLong() and 0xFF) or
            ((packet[start + 1].toLong() and 0xFF) shl 8) or
            ((packet[start + 2].toLong() and 0xFF) shl 16) or
            ((packet[start + 3].toLong() and 0xFF) shl 24)
        if (descriptor != SENSOR_DATA_WX_DESCRIPTOR) return null

        val length = (packet[start + 4].toInt() and 0xFF) or ((packet[start + 5].toInt() and 0xFF) shl 8)
        val protoStart = start + RTBUDDY_HEADER_SIZE
        if (packet.size < protoStart + length) {
            Log.w(TAG, "SensorDataWX truncated: expected $length bytes, got ${packet.size - protoStart}")
            return null
        }

        return try {
            val sensorData = ProtoReader(packet, protoStart, protoStart + length)
            val command = sensorData.findLengthDelimited(7) ?: return null // SensorCommand
            val service = command.copy().findVarint(1)?.toInt() ?: return null
            if (service !in AACPManager.Companion.SensorServiceTypes.MOTION_REPORT_SERVICES) {
                Log.d(TAG, "Ignoring sensor command for service $service")
                return null
            }
            command.copy().findLengthDelimited(3)?.toByteArray()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse SensorDataWX: ${e.message} ${packet.joinToString(" ") { "%02X".format(it) }}")
            null
        }
    }

    fun updateFromPayload(payload: ByteArray): AppleMotionReport? {
        if (payload.size < SERVICE_HEADER_SIZE) {
            Log.w(TAG, "Motion payload too short for service header: ${payload.size} bytes")
            return null
        }

        val report = payload.copyOfRange(SERVICE_HEADER_SIZE, payload.size)
        if (report.isEmpty()) return null
        val version = report[0].toInt() and 0xFF
        val validSize = (version == LEGACY_VERSION && report.size == LEGACY_REPORT_SIZE) ||
            (version >= 4 && report.size == COMPACT_REPORT_SIZE)
        if (!validSize) {
            Log.w(TAG, "Unknown motion report layout: version=$version, size=${report.size}")
            return null
        }

        fun u8(offset: Int) = report[offset].toInt() and 0xFF
        fun u16(offset: Int): Int = u8(offset) or (u8(offset + 1) shl 8)
        fun s16(offset: Int): Int = u16(offset).let { if (it and 0x8000 != 0) it - 0x10000 else it }
        fun u32(offset: Int): UInt = u16(offset).toUInt() or (u16(offset + 2).toUInt() shl 16)
        fun s8(offset: Int): Int = report[offset].toInt()
        fun vector16(offset: Int, scale: Float): List<Float> =
            (0..2).map { s16(offset + it * 2) * scale }

        val flags = u16(1)
        val timestamp = u32(3).toULong() or (u32(7).toULong() shl 32)
        val sequence = u16(45)
        val dropped = flags and DROP_FLAG != 0

        val qx = s16(11) / 32767f
        val qy = s16(13) / 32767f
        val qz = s16(15) / 32767f
        val qw = sqrt((1f - qx * qx - qy * qy - qz * qz).coerceAtLeast(0f))
        val norm = sqrt(qx * qx + qy * qy + qz * qz + qw * qw)
        val q = if (norm == 0f) listOf(0f, 0f, 0f, 1f)
        else listOf(qx / norm, qy / norm, qz / norm, qw / norm)
        val (x, y, z, w) = q

        val pitch = Math.toDegrees(atan2(2.0 * (w * x + y * z), 1.0 - 2.0 * (x * x + y * y))).toFloat()
        val yaw = Math.toDegrees(atan2(2.0 * (w * z + x * y), 1.0 - 2.0 * (y * y + z * z))).toFloat()

        val covariance = if (version < 5) {
            (0..2).map { u16(23 + it * 2) * (1f / 8388608f) }
        } else {
            val value = u16(23) * (1f / 8388608f)
            listOf(value, value, value)
        }
        val auxiliaryStatus = if (version > 5) u8(25) else null
        val rawGyroBias = listOf(s8(26), s8(27), s8(28))
        val hasGyroBias = version >= 5 && rawGyroBias.any { it != 0 } && flags and GYRO_BIAS_FLAG != 0
        val gyroBias = if (hasGyroBias) rawGyroBias.map { it / 127f } else null
        val noise = Float.fromBits(u32(41).toInt())
        val quiescentMode = when {
            flags and 0x4000 != 0 -> 1
            flags and 0x8000 != 0 -> 2
            else -> 0
        }

        val parsed = AppleMotionReport(
            version = version,
            flags = flags,
            sensorTimestampUs = timestamp,
            quaternion = q,
            rotationRate = vector16(17, 1f / 512f),
            biasCovariance = covariance,
            auxiliaryStatus = auxiliaryStatus,
            gyroBias = gyroBias,
            userAcceleration = vector16(29, 1f / 1024f),
            filteredAcceleration = vector16(35, 1f / 1024f),
            quiescentNoise = noise,
            quiescentMode = quiescentMode,
            sequence = sequence,
            pitchDegrees = pitch,
            yawDegrees = yaw,
            dropped = dropped
        )

        if (dropped) return null
        _motionReport.value = parsed

        val isIdentity = q[0] == 0f && q[1] == 0f && q[2] == 0f && q[3] == 1f
        if (!isIdentity) {
            val reference = referenceQuaternion ?: q.also { referenceQuaternion = it }
            _orientation.value = Orientation(
                pitch = normalizeAngle(pitch - reference.pitchDegrees()),
                yaw = normalizeAngle(yaw - reference.yawDegrees())
            )

            val velocity = headRotationVelocity(parsed)
            _acceleration.value = Acceleration(
                vertical = velocity.vertical * 512f,
                horizontal = velocity.horizontal * 512f
            )
        }

        return parsed
    }

    /**
     * Head rotation velocity (rad/s) split into the "yes" (nod) and "no" (shake) components.
     *
     * The sensor axes are oriented differently on each AirPods model (and the fixed axes used on
     * android/rewrite don't match the AirPods 5), so the axes are derived from gravity, which is
     * reported in the sensor frame as the filtered acceleration:
     *  - shaking the head ("no") rotates it around the gravity axis;
     *  - nodding ("yes") rotates it around an axis perpendicular to gravity, taken as the sensor
     *    z axis (the nod axis on android/rewrite) with its gravity component removed.
     * If gravity is not usable the android/rewrite mapping is used.
     */
    fun headRotationVelocity(report: AppleMotionReport): Acceleration {
        val (rx, ry, rz) = report.rotationRate
        val (gx, gy, gz) = report.filteredAcceleration
        val gNorm = sqrt(gx * gx + gy * gy + gz * gz)

        if (gNorm !in 0.7f..1.3f) {
            return Acceleration(vertical = rz, horizontal = rx * 0.78f + ry * 0.62f)
        }

        val ux = gx / gNorm
        val uy = gy / gNorm
        val uz = gz / gNorm

        // reference axis for nodding: z, or x if z is (almost) parallel to gravity
        var (ax, ay, az) = if (abs(uz) < 0.9f) Triple(0f, 0f, 1f) else Triple(1f, 0f, 0f)
        val projection = ax * ux + ay * uy + az * uz
        ax -= projection * ux
        ay -= projection * uy
        az -= projection * uz
        val aNorm = sqrt(ax * ax + ay * ay + az * az)

        return Acceleration(
            vertical = (rx * ax + ry * ay + rz * az) / aNorm,
            horizontal = rx * ux + ry * uy + rz * uz
        )
    }

    fun recenter() {
        _motionReport.value?.quaternion?.let { referenceQuaternion = it }
    }

    fun reset() {
        referenceQuaternion = null
        _motionReport.value = null
        _orientation.value = Orientation()
        _acceleration.value = Acceleration()
    }

    private fun List<Float>.pitchDegrees(): Float {
        val (x, y, z, w) = this
        return Math.toDegrees(atan2(2.0 * (w * x + y * z), 1.0 - 2.0 * (x * x + y * y))).toFloat()
    }

    private fun List<Float>.yawDegrees(): Float {
        val (x, y, z, w) = this
        return Math.toDegrees(atan2(2.0 * (w * z + x * y), 1.0 - 2.0 * (y * y + z * z))).toFloat()
    }

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        while (a > 180f) a -= 360f
        while (a < -180f) a += 360f
        return a
    }
}

/**
 * Minimal protobuf wire-format reader, enough to walk SensorDataWX messages.
 */
private class ProtoReader(private val data: ByteArray, private val start: Int, private val end: Int) {
    private var pos = start

    fun copy() = ProtoReader(data, start, end)

    fun toByteArray(): ByteArray = data.copyOfRange(start, end)

    private fun readVarint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            require(pos < end) { "varint out of bounds" }
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
            require(shift < 64) { "varint too long" }
        }
    }

    /** Iterates over fields; returns the reader positioned after the requested field, or null. */
    private inline fun <T> find(fieldNumber: Int, wantedType: Int, read: () -> T): T? {
        while (pos < end) {
            val key = readVarint()
            val field = (key ushr 3).toInt()
            val type = (key and 0x7).toInt()
            if (field == fieldNumber && type == wantedType) return read()
            when (type) {
                0 -> readVarint()
                1 -> pos += 8
                2 -> {
                    // read the length first: `pos += readVarint()` would use the old pos
                    val length = readVarint().toInt()
                    pos += length
                }
                5 -> pos += 4
                else -> throw IllegalArgumentException("unsupported wire type $type")
            }
            require(pos <= end) { "field out of bounds" }
        }
        return null
    }

    fun findVarint(fieldNumber: Int): Long? = find(fieldNumber, 0) { readVarint() }

    fun findLengthDelimited(fieldNumber: Int): ProtoReader? = find(fieldNumber, 2) {
        val length = readVarint().toInt()
        require(length >= 0 && pos + length <= end) { "length-delimited field out of bounds" }
        val sub = ProtoReader(data, pos, pos + length)
        pos += length
        sub
    }
}
