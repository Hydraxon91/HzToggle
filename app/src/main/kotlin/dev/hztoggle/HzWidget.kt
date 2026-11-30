package dev.hztoggle

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews

/** Home screen widget with the same two controls as the app: 120Hz in power saving and resolution. */
class HzWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        try {
            when (intent.action) {
                ACTION_TOGGLE_HZ -> HzControl.setKeepHighHz(context, !HzControl.isKeepEnabled(context))
                ACTION_TOGGLE_RESOLUTION -> HzControl.setResolution(HzControl.otherResolution())
            }
        } catch (e: Exception) {
            Log.e("HzToggle", "Widget action failed", e)
        }
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_HZ || intent.action == ACTION_TOGGLE_RESOLUTION) {
            updateAll(context)
        }
    }

    companion object {
        private const val ACTION_TOGGLE_HZ = "dev.hztoggle.TOGGLE_HZ"
        private const val ACTION_TOGGLE_RESOLUTION = "dev.hztoggle.TOGGLE_RESOLUTION"

        /** Redraws every placed widget; called whenever the app or a tile changes a setting. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HzWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context))
        }

        private fun views(context: Context): RemoteViews {
            val granted = HzControl.hasPermission(context)
            val hzOn = HzControl.isKeepEnabled(context)
            val resolution = runCatching { HzControl.currentResolution() }.getOrNull()

            return RemoteViews(context.packageName, R.layout.widget).apply {
                setTextViewText(R.id.hz_state, if (hzOn) "120Hz" else "60Hz")
                setInt(R.id.hz_button, "setBackgroundResource", if (hzOn) R.drawable.widget_on else R.drawable.widget_off)
                setTextViewText(R.id.res_state, resolution?.label ?: "Unavailable")
                setInt(
                    R.id.res_button,
                    "setBackgroundResource",
                    if (resolution == HzControl.Resolution.HD_PLUS) R.drawable.widget_on else R.drawable.widget_off,
                )
                // Without the permission nothing can change, so a tap opens the app, which shows the grant command.
                setOnClickPendingIntent(R.id.hz_button, if (granted) action(context, ACTION_TOGGLE_HZ) else openApp(context))
                setOnClickPendingIntent(
                    R.id.res_button,
                    if (granted && resolution != null) action(context, ACTION_TOGGLE_RESOLUTION) else openApp(context),
                )
            }
        }

        private fun action(context: Context, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                action.hashCode(),
                Intent(context, HzWidget::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE,
            )

        private fun openApp(context: Context): PendingIntent =
            PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    }
}
