package uz.neopulsar.qarzbook.ui

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

/** Emulator-only review artifacts survive the Gradle runner uninstalling the test APK. */
internal fun captureReviewScreenshot(name: String) {
    // Compose idling does not include platform window/IME transition animations.
    android.os.SystemClock.sleep(500)
    require(name.matches(Regex("[a-z0-9-]+")))
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    automation.executeShellCommand("mkdir -p /data/local/tmp/qarzbook-review").use { descriptor ->
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
    }
    automation.executeShellCommand("screencap -p /data/local/tmp/qarzbook-review/$name.png").use { descriptor ->
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
    }
}
