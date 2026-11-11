package com.sdex.activityrunner.shortcut.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import timber.log.Timber
import java.io.File
import java.util.UUID

/**
 * A shortcut placed on the home screen as a widget.
 * Widgets don't get the launcher badge that pinned shortcuts get.
 */
data class ShortcutWidget(
    val label: String,
    val intent: Intent,
)

/**
 * Stores the label, intent and icon of each shortcut widget.
 *
 * Pinning is asynchronous: [savePending] stores the data under a token before the pin request,
 * and [claimPending] moves it to the widget id when the launcher confirms the pin.
 */
class ShortcutWidgetStore(
    context: Context,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val iconDir = File(context.filesDir, ICON_DIR)

    fun savePending(label: String, intent: Intent, icon: Bitmap?): String {
        prunePending()
        val token = UUID.randomUUID().toString()
        val key = pendingKey(token)
        prefs.edit {
            putString(labelKey(key), label)
            putString(intentKey(key), intent.toUri(Intent.URI_INTENT_SCHEME))
            putLong(createdKey(key), clock())
        }
        icon?.let { writeIcon(key, it) }
        return token
    }

    /** Moves pending data to [widgetId]. Returns false if the token is unknown. */
    fun claimPending(token: String, widgetId: Int): Boolean {
        val from = pendingKey(token)
        val label = prefs.getString(labelKey(from), null) ?: return false
        val intent = prefs.getString(intentKey(from), null) ?: return false
        val to = widgetKey(widgetId)
        prefs.edit {
            putString(labelKey(to), label)
            putString(intentKey(to), intent)
            remove(labelKey(from))
            remove(intentKey(from))
            remove(createdKey(from))
        }
        iconFile(from).takeIf { it.exists() }?.renameTo(iconFile(to))
        return true
    }

    fun get(widgetId: Int): ShortcutWidget? {
        val key = widgetKey(widgetId)
        val label = prefs.getString(labelKey(key), null) ?: return null
        val uri = prefs.getString(intentKey(key), null) ?: return null
        val intent = try {
            Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
        } catch (e: Exception) {
            Timber.w(e)
            return null
        }
        return ShortcutWidget(label, intent)
    }

    fun icon(widgetId: Int): Bitmap? {
        val file = iconFile(widgetKey(widgetId))
        return if (file.exists()) BitmapFactory.decodeFile(file.path) else null
    }

    fun delete(widgetId: Int) {
        val key = widgetKey(widgetId)
        prefs.edit {
            remove(labelKey(key))
            remove(intentKey(key))
        }
        iconFile(key).delete()
    }

    /** Removes pending entries whose pin request was never confirmed. */
    private fun prunePending() {
        val now = clock()
        val stale = prefs.all.keys
            .filter { it.startsWith(PENDING_PREFIX) && it.endsWith(CREATED_SUFFIX) }
            .map { it.removeSuffix(CREATED_SUFFIX) }
            .filter { now - prefs.getLong(createdKey(it), now) > PENDING_TTL_MS }
        if (stale.isEmpty()) return
        prefs.edit {
            stale.forEach {
                remove(labelKey(it))
                remove(intentKey(it))
                remove(createdKey(it))
            }
        }
        stale.forEach { iconFile(it).delete() }
    }

    private fun writeIcon(key: String, icon: Bitmap) {
        try {
            iconDir.mkdirs()
            iconFile(key).outputStream().use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (e: Exception) {
            Timber.w(e)
        }
    }

    private fun iconFile(key: String) = File(iconDir, "$key.png")

    private fun pendingKey(token: String) = "$PENDING_PREFIX$token"
    private fun widgetKey(widgetId: Int) = "$WIDGET_PREFIX$widgetId"
    private fun labelKey(key: String) = "$key$LABEL_SUFFIX"
    private fun intentKey(key: String) = "$key$INTENT_SUFFIX"
    private fun createdKey(key: String) = "$key$CREATED_SUFFIX"

    companion object {
        private const val PREFS_NAME = "shortcut_widgets"
        private const val ICON_DIR = "widget_icons"
        private const val PENDING_PREFIX = "pending_"
        private const val WIDGET_PREFIX = "widget_"
        private const val LABEL_SUFFIX = ".label"
        private const val INTENT_SUFFIX = ".intent"
        private const val CREATED_SUFFIX = ".created"
        private const val PENDING_TTL_MS = 24 * 60 * 60 * 1000L
    }
}
