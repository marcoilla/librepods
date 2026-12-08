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

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.material3.ExperimentalMaterial3Api
import me.kavishdevar.librepods.MainActivity
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.data.AirPodsModels
import me.kavishdevar.librepods.utils.BatteryRing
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

        private const val OFFLINE_TEXT_COLOR = 0x73FFFFFF
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val service = ServiceManager.getService()
        if (service != null) {
            service.updateBattery()
        } else {
            // without the service the widget would keep its initial layout (AirPods Pro icons and
            // placeholder labels): show the saved model with unknown levels instead
            appWidgetManager.updateAppWidget(appWidgetIds, buildOfflineViews(context))
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun buildOfflineViews(context: Context): RemoteViews {
        val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val model = AirPodsModels.getModelByModelNumber(
            preferences.getString("airpods_model_number", "") ?: ""
        )
        val showPhoneBattery = preferences.getBoolean("show_phone_battery_in_widget", false)
        val phoneLevel = context.getSystemService(BatteryManager::class.java)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return buildViews(context) { views, compact ->
            val ringSize = if (compact) COMPACT_RING_SIZE_DP else RING_SIZE_DP
            val ringStroke = if (compact) COMPACT_RING_STROKE_DP else RING_STROKE_DP
            views.setOnClickPendingIntent(R.id.battery_widget, openApp)

            if (model != null) {
                views.setImageViewResource(R.id.left_device_icon, model.leftIconRes)
                views.setImageViewResource(R.id.right_device_icon, model.rightIconRes)
                views.setImageViewResource(R.id.case_device_icon, model.caseIconRes)
            }
            listOf(
                Triple(R.id.left_battery_widget, R.id.left_battery_ring, R.id.left_device_icon),
                Triple(R.id.right_battery_widget, R.id.right_battery_ring, R.id.right_device_icon),
                Triple(R.id.case_battery_widget, R.id.case_battery_ring, R.id.case_device_icon)
            ).forEach { (textId, ringId, iconId) ->
                views.setTextViewText(textId, "–")
                views.setTextColor(textId, OFFLINE_TEXT_COLOR)
                views.setImageViewBitmap(ringId, BatteryRing.render(context, 0, ringSize, ringStroke, dimmed = true))
                views.setInt(iconId, "setImageAlpha", 110)
            }

            views.setViewVisibility(R.id.phone_battery_widget_container, if (showPhoneBattery) View.VISIBLE else View.GONE)
            if (showPhoneBattery) {
                views.setTextViewText(R.id.phone_battery_widget, "$phoneLevel%")
                views.setImageViewBitmap(R.id.phone_battery_ring, BatteryRing.render(context, phoneLevel, ringSize, ringStroke))
            }
        }
    }
}
