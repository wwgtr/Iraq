package com.quran.techcsl.security

import androidx.test.core.app.ApplicationProvider
import com.quran.techcsl.MyQuranApp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the tamper checks against the plain JVM/Robolectric environment, where
 * none of the real-device threat signals (root, Frida, an attached debugger)
 * are present. This doesn't exercise a real device's signing certificate —
 * that check is the one field left per-environment — but it does guard the
 * rest of [SecurityGuard.report] against a regression that would make it
 * throw, hang, or misreport an environment that isn't actually compromised.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityGuardTest {

    @Test
    fun `report does not flag a plain test environment as rooted, frida, or debugged`() {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        val report = SecurityGuard.report(context)

        assertFalse(report.rooted)
        assertFalse(report.frida)
        assertFalse(report.debugger)
    }

    @Test
    fun `test builds are treated as debug builds`() {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        assertTrue(SecurityGuard.isDebugBuild(context))
    }

    @Test
    fun `a report with only a bad signature is still a critical threat`() {
        val report = SecurityReport(
            signatureValid = false,
            frida = false,
            rooted = false,
            debugger = false,
            emulator = false,
        )
        assertTrue(report.hasCriticalThreat)
        assertFalse(report.hasEnvironmentWarning)
    }

    @Test
    fun `root or emulator alone is a warning, not a critical threat`() {
        val report = SecurityReport(
            signatureValid = true,
            frida = false,
            rooted = true,
            debugger = false,
            emulator = true,
        )
        assertFalse(report.hasCriticalThreat)
        assertTrue(report.hasEnvironmentWarning)
    }

    @Test
    fun `SAFE report has no threats`() {
        assertTrue(SecurityReport.SAFE.threats.isEmpty())
        assertFalse(SecurityReport.SAFE.hasCriticalThreat)
        assertFalse(SecurityReport.SAFE.hasEnvironmentWarning)
    }
}
