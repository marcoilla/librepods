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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap

/**
 * Draws the circular battery indicator used by the battery widget: a track ring and a progress
 * arc with rounded ends, starting from the top and going clockwise. Widgets can't round the ends
 * of a ring drawable, so the ring is rendered as a bitmap.
 */
object BatteryRing {
    private const val TRACK_COLOR = 0xFF49474E.toInt()
    private const val PROGRESS_COLOR = 0xFF00D85B.toInt()
    private const val DIMMED_ALPHA = 100

    /** [dimmed]: the level is the last known one, not the current one (drawn with lower opacity). */
    fun render(context: Context, level: Int?, sizeDp: Float, strokeDp: Float, dimmed: Boolean = false): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (sizeDp * density).toInt().coerceAtLeast(1)
        val stroke = strokeDp * density

        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val inset = stroke / 2f
        val bounds = RectF(inset, inset, size - inset, size - inset)

        paint.color = TRACK_COLOR
        canvas.drawArc(bounds, 0f, 360f, false, paint)

        val progress = (level ?: 0).coerceIn(0, 100)
        if (progress > 0) {
            paint.color = PROGRESS_COLOR
            if (dimmed) paint.alpha = DIMMED_ALPHA
            canvas.drawArc(bounds, -90f, 360f * progress / 100f, false, paint)
        }
        return bitmap
    }
}
