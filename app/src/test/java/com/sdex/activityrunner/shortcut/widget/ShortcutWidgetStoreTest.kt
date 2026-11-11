package com.sdex.activityrunner.shortcut.widget

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShortcutWidgetStoreTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private var now = 1_000_000L
    private val store = ShortcutWidgetStore(context) { now }

    private val intent = Intent(Intent.ACTION_VIEW)
        .setComponent(ComponentName("com.example", "com.example.Main"))
        .putExtra("arg_use_root", true)
        .addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)

    @Test
    fun `claimed widget returns label and intent`() {
        val token = store.savePending("Usage stats", intent, null)

        assertTrue(store.claimPending(token, 7))

        val widget = store.get(7)
        assertNotNull(widget)
        assertEquals("Usage stats", widget!!.label)
        assertEquals(intent.component, widget.intent.component)
        assertEquals(intent.action, widget.intent.action)
        assertTrue(widget.intent.getBooleanExtra("arg_use_root", false))
        assertEquals(intent.flags, widget.intent.flags)
    }

    @Test
    fun `unknown token is not claimed`() {
        assertFalse(store.claimPending("missing", 7))
        assertNull(store.get(7))
    }

    @Test
    fun `token can be claimed only once`() {
        val token = store.savePending("Usage stats", intent, null)

        assertTrue(store.claimPending(token, 7))
        assertFalse(store.claimPending(token, 8))
    }

    @Test
    fun `icon moves with the claim`() {
        val icon = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
        val token = store.savePending("Usage stats", intent, icon)

        store.claimPending(token, 7)

        assertNotNull(store.icon(7))
    }

    @Test
    fun `delete removes widget data`() {
        val token = store.savePending("Usage stats", intent, null)
        store.claimPending(token, 7)

        store.delete(7)

        assertNull(store.get(7))
        assertNull(store.icon(7))
    }

    @Test
    fun `stale pending entries are pruned on the next save`() {
        val old = store.savePending("Old", intent, null)
        now += 25 * 60 * 60 * 1000L

        store.savePending("New", intent, null)

        assertFalse(store.claimPending(old, 7))
    }
}
