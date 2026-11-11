package com.sdex.activityrunner.shortcut.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import com.sdex.activityrunner.R
import timber.log.Timber

/**
 * A 1x1 home screen widget that looks like a shortcut but has no launcher badge.
 */
class ShortcutWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_PIN_COMPLETE) {
            val token = intent.getStringExtra(EXTRA_TOKEN)
            val widgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            if (token != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                ShortcutWidgetStore(context).claimPending(token, widgetId)
                update(context, AppWidgetManager.getInstance(context), widgetId)
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { update(context, appWidgetManager, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = ShortcutWidgetStore(context)
        appWidgetIds.forEach { store.delete(it) }
    }

    private fun update(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int) {
        val store = ShortcutWidgetStore(context)
        val widget = store.get(widgetId)
        val views = buildViews(
            context = context,
            label = widget?.label ?: context.getString(R.string.app_name),
            icon = store.icon(widgetId),
            clickIntent = widget?.intent?.let { pendingLaunchIntent(context, widgetId, it) },
        )
        appWidgetManager.updateAppWidget(widgetId, views)
    }

    companion object {

        private const val ACTION_PIN_COMPLETE =
            "com.sdex.activityrunner.shortcut.widget.ACTION_PIN_COMPLETE"
        private const val EXTRA_TOKEN = "token"

        fun isPinSupported(context: Context): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

        /**
         * Asks the launcher to add a shortcut widget. [icon] is an adaptive icon bitmap
         * (the same one used for pinned shortcuts).
         */
        fun requestPin(context: Context, label: String, intent: Intent, icon: Bitmap?): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false

            val displayIcon = icon?.let { toDisplayIcon(context, it) }
            val token = ShortcutWidgetStore(context).savePending(label, intent, displayIcon)
            val callback = PendingIntent.getBroadcast(
                context,
                token.hashCode(),
                Intent(context, ShortcutWidgetProvider::class.java)
                    .setAction(ACTION_PIN_COMPLETE)
                    .putExtra(EXTRA_TOKEN, token),
                // mutable: the system adds EXTRA_APPWIDGET_ID to it
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            val extras = Bundle().apply {
                putParcelable(
                    AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                    buildViews(context, label, displayIcon, null),
                )
            }
            return try {
                appWidgetManager.requestPinAppWidget(
                    ComponentName(context, ShortcutWidgetProvider::class.java),
                    extras,
                    callback,
                )
            } catch (e: Exception) {
                Timber.e(e)
                false
            }
        }

        /** Masks the adaptive icon with the system icon shape, like a launcher does. */
        private fun toDisplayIcon(context: Context, adaptiveIcon: Bitmap): Bitmap {
            val activityManager =
                context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val size = activityManager.launcherLargeIconSize
            return IconCompat.createWithAdaptiveBitmap(adaptiveIcon)
                .loadDrawable(context)
                ?.toBitmap(size, size)
                ?: adaptiveIcon
        }

        private fun pendingLaunchIntent(context: Context, widgetId: Int, intent: Intent) =
            PendingIntent.getActivity(
                context,
                widgetId,
                Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun buildViews(
            context: Context,
            label: String,
            icon: Bitmap?,
            clickIntent: PendingIntent?,
        ) = RemoteViews(context.packageName, R.layout.widget_shortcut).apply {
            setTextViewText(R.id.widget_label, label)
            if (icon != null) {
                setImageViewBitmap(R.id.widget_icon, icon)
            } else {
                setImageViewResource(R.id.widget_icon, R.mipmap.ic_launcher)
            }
            clickIntent?.let { setOnClickPendingIntent(R.id.widget_root, it) }
        }
    }
}
