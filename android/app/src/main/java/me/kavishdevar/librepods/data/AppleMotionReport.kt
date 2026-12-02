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

package me.kavishdevar.librepods.data

/**
 * Motion report sent by the AirPods over the RTBuddy sensor channel
 * (SensorDataWX -> SensorCommand payload). Ported from the android/rewrite branch.
 */
data class AppleMotionReport(
    val version: Int,
    val flags: Int,
    val sensorTimestampUs: ULong,
    val quaternion: List<Float>,
    val rotationRate: List<Float>,
    val biasCovariance: List<Float>,
    val auxiliaryStatus: Int?,
    val gyroBias: List<Float>?,
    val userAcceleration: List<Float>,
    val filteredAcceleration: List<Float>,
    val quiescentNoise: Float,
    val quiescentMode: Int,
    val sequence: Int,
    val pitchDegrees: Float,
    val yawDegrees: Float,
    val dropped: Boolean
) {
    fun toDebugString(): String = buildString {
        append("v=$version seq=$sequence timestamp=${sensorTimestampUs}us ")
        append("flags=0x${flags.toString(16).padStart(4, '0')} dropped=$dropped quiescentMode=$quiescentMode ")
        append("q(x,y,z,w)=${quaternion.fmt()} pitch=${pitchDegrees.fmt()}° yaw=${yawDegrees.fmt()}° ")
        append("rotationRate(x,y,z)=${rotationRate.fmt()} ")
        append("userAcceleration(x,y,z)=${userAcceleration.fmt()}")
    }
}

private fun List<Float>.fmt(): String = joinToString(prefix = "[", postfix = "]") { it.fmt() }
private fun Float.fmt(): String = "%.4f".format(java.util.Locale.US, this)
