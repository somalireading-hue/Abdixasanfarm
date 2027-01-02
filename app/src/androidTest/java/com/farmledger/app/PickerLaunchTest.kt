package com.farmledger.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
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
        device.waitForIdle(5_000)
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
            val current = device.currentPackageName
            if (current != packageName) return true
            Thread.sleep(250)
        }
        return false
    }

    private fun tapText(text: String): UiObject2 {
        device.waitForIdle(5_000)
        val obj = device.findObject(By.text(text))
            ?: UiScrollable(UiSelector().scrollable(true)).scrollTextIntoView(text).let { device.findObject(By.text(text)) }
        assertNotNull("expected UI element with text: $text", obj)
        obj!!.click()
        device.waitForIdle(3_000)
        return obj
    }

    private fun openSettings() {
        tapText("More")
        tapText("Settings")
        device.waitForIdle(5_000)
    }

    @Test
    fun exportBackupOpensSystemPicker() {
        openSettings()
        UiScrollable(UiSelector().scrollable(true)).scrollTextIntoView("Export backup file")
        tapText("Export backup file")
        assertTrue(
            "Tapping Export backup file must open the system picker (front package was ${device.currentPackageName})",
            waitForPicker()
        )
        device.pressBack()
        device.waitForIdle(3_000)
    }

    @Test
    fun restoreOpensSystemPicker() {
        openSettings()
        UiScrollable(UiSelector().scrollable(true)).scrollTextIntoView("Restore from backup")
        tapText("Restore from backup")
        assertTrue(
            "Tapping Restore from backup must open the system picker (front package was ${device.currentPackageName})",
            waitForPicker()
        )
        device.pressBack()
        device.waitForIdle(3_000)
    }

    @Test
    fun choosePhotoOpensSystemPicker() {
        tapText("Money")
        tapText("Expenses")
        tapText("Record Expense")
        UiScrollable(UiSelector().scrollable(true)).scrollTextIntoView("Choose photo")
        tapText("Choose photo")
        assertTrue(
            "Tapping Choose photo must open the system picker (front package was ${device.currentPackageName})",
            waitForPicker()
        )
        device.pressBack()
        device.waitForIdle(3_000)
    }
}
