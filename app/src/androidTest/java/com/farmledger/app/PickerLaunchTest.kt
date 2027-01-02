package com.farmledger.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end picker tests on a real (emulated) Android system: tapping
 * Export backup / Restore from backup / Choose photo must actually open
 * the system file picker (a different app's window comes to the front).
 * These exercise the exact startActivityForResult path that silently
 * failed on the user's Samsung phone; Robolectric unit tests cannot.
 * Scrolling is done with raw swipes because Compose LazyColumn nodes are
 * not reliably reported as scrollable to UIAutomator's UiScrollable.
 */
@RunWith(AndroidJUnit4::class)
class PickerLaunchTest {

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val packageName: String
        get() = InstrumentationRegistry.getInstrumentation().targetContext.packageName

    @Before
    fun launchApp() {
        device.pressHome()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        assertNotNull("FarmLedger launch intent must exist", intent)
        context.startActivity(intent)
        assertTrue("app should come to the foreground", waitForPackage(packageName, 20_000L))
        device.waitForIdle()
    }

    private fun waitForPackage(expected: String, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (device.currentPackageName == expected) return true
            Thread.sleep(250)
        }
        return device.currentPackageName == expected
    }

    private fun waitForPicker(timeoutMs: Long = 10_000L): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (device.currentPackageName != packageName) return true
            Thread.sleep(250)
        }
        return false
    }

    private fun findText(text: String): UiObject2? =
        device.findObject(By.text(text)) ?: device.findObject(By.textContains(text))

    private fun scrollUntilVisible(text: String, maxSwipes: Int = 30): UiObject2 {
        for (attempt in 0..maxSwipes) {
            findText(text)?.let { return it }
            val width = device.displayWidth
            val height = device.displayHeight
            // Slow, short swipes: fast flicks can fling a LazyColumn past the target.
            device.swipe(width / 2, (height * 0.70).toInt(), width / 2, (height * 0.38).toInt(), 60)
            device.waitForIdle()
        }
        throw AssertionError(
            "Text not visible after scrolling: '$text' (front package: ${device.currentPackageName})"
        )
    }

    private fun tapText(text: String, scroll: Boolean = false): UiObject2 {
        val obj = if (scroll) scrollUntilVisible(text) else (findText(text) ?: scrollUntilVisible(text))
        obj.click()
        device.waitForIdle()
        return obj
    }

    private fun tapBottomNav(label: String) {
        // The More hub also has a big "More" headline; the bottom-nav tab is
        // the clickable (travelling-last) match, so prefer clickable/last.
        val matches = device.findObjects(By.text(label))
        val target = matches.lastOrNull { it.isClickable } ?: matches.lastOrNull()
        assertNotNull("bottom nav tab not found: $label", target)
        target!!.click()
        device.waitForIdle()
    }

    private fun openSettings() {
        tapBottomNav("More")
        tapText("Settings")
        device.waitForIdle()
    }

    @Test
    fun exportBackupOpensSystemPicker() {
        openSettings()
        tapText("Export backup file", scroll = true)
        assertTrue(
            "Tapping Export backup file must open the system picker (front package was ${device.currentPackageName})",
            waitForPicker()
        )
        device.pressBack()
        device.waitForIdle()
    }

    @Test
    fun restoreOpensSystemPicker() {
        openSettings()
        tapText("Restore from backup", scroll = true)
        assertTrue(
            "Tapping Restore from backup must open the system picker (front package was ${device.currentPackageName})",
            waitForPicker()
        )
        device.pressBack()
        device.waitForIdle()
    }

    @Test
    fun choosePhotoOpensSystemPicker() {
        tapText("Money")
        tapText("Expenses")
        tapText("Record Expense")
        tapText("Choose photo", scroll = true)
        assertTrue(
            "Tapping Choose photo must open the system picker (front package was ${device.currentPackageName})",
            waitForPicker()
        )
        device.pressBack()
        device.waitForIdle()
    }
}
