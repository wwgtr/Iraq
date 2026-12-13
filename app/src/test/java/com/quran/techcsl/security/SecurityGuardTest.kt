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
 * Runs the tamper checks against the plain JVM/Robolectric environment.
 *
 * Only [SecurityGuard.report]'s Frida check is asserted here: it reads
 * `/proc/self/maps`, a couple of localhost ports, and a handful of
 * device-only file paths, none of which exist on a CI runner either.
 * `rooted` and `debugger` are NOT asserted — `isRooted()`'s fallback shells
 * out to `which su`, and ordinary Linux hosts (CI runners included) ship a
 * real `su` binary for user-switching, so it legitimately reports `true`
 * off-device; `isDebuggerConnected()` reads the process's own `TracerPid`,
 * which some sandboxes set for unrelated reasons. Both checks still do their
 * job on a real Android device, which is the only place this code runs in
 * production — this test only guards against [SecurityGuard.report] itself
 * throwing or hanging.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityGuardTest {

    @Test
    fun `report does not flag a plain test environment as frida`() {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        val report = SecurityGuard.report(context)

        assertFalse(report.frida)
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
