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
import android.util.Log
import android.util.SizeF
import android.widget.RemoteViews
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.bluetooth.AACPManager
import me.kavishdevar.librepods.services.ServiceManager
import kotlin.io.encoding.ExperimentalEncodingApi

class NoiseControlWidget : AppWidgetProvider() {
    companion object {
        /**
         * Builds the widget views for both sizes: the regular layout when the widget is large
         * enough for it, the compact one otherwise (e.g. one row on the Samsung launcher), so the
         * content isn't cut. [configure] applies the current state to each layout.
         */
        fun buildViews(
            context: Context,
            configure: (views: RemoteViews, compact: Boolean) -> Unit = { _, _ -> }
        ): RemoteViews {
            fun build(layoutId: Int, compact: Boolean) =
                RemoteViews(context.packageName, layoutId).also {
                    setClickIntents(context, it)
                    configure(it, compact)
                }
            return RemoteViews(
                mapOf(
                    SizeF(180f, 40f) to build(R.layout.listening_mode_widget_compact, compact = true),
                    SizeF(320f, 125f) to build(R.layout.listening_mode_widget, compact = false)
                )
            )
        }

        private fun setClickIntents(context: Context, views: RemoteViews) {
            listOf(
                R.id.widget_off_button to 1,
                R.id.widget_transparency_button to 3,
                R.id.widget_adaptive_button to 4,
                R.id.widget_anc_button to 2
            ).forEachIndexed { index, (viewId, mode) ->
                val intent = Intent(context, NoiseControlWidget::class.java).apply {
                    action = "ACTION_SET_ANC_MODE"
                    putExtra("ANC_MODE", mode)
                }
                views.setOnClickPendingIntent(
                    viewId,
                    PendingIntent.getBroadcast(
                        context,
                        index,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val service = ServiceManager.getService()
        if (service != null) {
            // the service applies the current listening mode as well
            service.updateNoiseControlWidget()
        } else {
            appWidgetManager.updateAppWidget(appWidgetIds, buildViews(context))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "ACTION_SET_ANC_MODE") {
            val mode = intent.getIntExtra("ANC_MODE", 1)
            Log.d("NoiseControlWidget", "Setting ANC mode to $mode")
            val service = ServiceManager.getService()

            if (service == null) {
                Log.w("NoiseControlWidget", "Service unavailable")
                return
            }

             service.aacpManager
                .sendControlCommand(
                    AACPManager.Companion.ControlCommandIdentifiers.LISTENING_MODE.value,
                    mode.toByte()
                )
        }
    }
}
