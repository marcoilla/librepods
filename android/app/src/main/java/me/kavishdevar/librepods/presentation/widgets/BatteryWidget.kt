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

@file:OptIn(ExperimentalEncodingApi::class)

package me.kavishdevar.librepods.presentation.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.SizeF
import android.widget.RemoteViews
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.services.ServiceManager
import kotlin.io.encoding.ExperimentalEncodingApi

class BatteryWidget : AppWidgetProvider() {
    companion object {
        /**
         * Builds the widget views for both sizes: the regular layout (90dp rings) when the widget
         * is large enough for it, the compact one (60dp rings) otherwise, e.g. one row or three
         * columns on the Samsung launcher, so the content isn't cut.
         */
        fun buildViews(
            context: Context,
            configure: (views: RemoteViews, compact: Boolean) -> Unit
        ): RemoteViews = RemoteViews(
            mapOf(
                SizeF(180f, 40f) to RemoteViews(context.packageName, R.layout.battery_widget_compact)
                    .also { configure(it, true) },
                SizeF(380f, 135f) to RemoteViews(context.packageName, R.layout.battery_widget)
                    .also { configure(it, false) }
            )
        )

        // ring sizes, matching the FrameLayouts in battery_widget(_compact).xml
        const val RING_SIZE_DP = 90f
        const val RING_STROKE_DP = 7f
        const val COMPACT_RING_SIZE_DP = 60f
        const val COMPACT_RING_STROKE_DP = 5f
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        ServiceManager.getService()?.updateBattery()
    }
}
