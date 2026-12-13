package com.quran.techcsl.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest

/**
 * Runtime tamper detection — a native Kotlin port of the Flutter app's own
 * `SecurityGuard.kt` (`lib/app/services/security_service.dart` +
 * `android/.../SecurityGuard.kt` in the Flutter project), kept behaviorally
 * identical so this native rewrite keeps the same protection.
 *
 * This is a defence-in-depth deterrent for the owner's own build: it verifies
 * the APK was signed with the expected certificate (so a repackaged and
 * re-signed build is rejected) and it looks for common instrumentation
 * tooling (Frida) and root/debugger/emulator environments.
 *
 * No client-side check is unbreakable; it raises the cost of casual tampering.
 */
object SecurityGuard {

    /** SHA-256 of the release signing certificate this build expects. */
    private const val EXPECTED_SIGNATURE_SHA256 =
        "df1c16f12dd2427bf392a5048fb004173b986c755b31e9e3e7cce8300d32c0d8"

    private val FRIDA_LIBRARY_MARKERS = listOf(
        "frida",
        "gadget",
        "linjector",
        "gum-js-loop",
        "frida-agent",
        "frida-gadget",
    )

    private val FRIDA_PORTS = intArrayOf(27042, 27043)

    private val FRIDA_FILES = listOf(
        "/data/local/tmp/frida-server",
        "/data/local/tmp/re.frida.server",
        "/data/local/tmp/frida",
        "/data/local/tmp/frida-server-16",
        "/sdcard/frida-server",
    )

    private val SU_PATHS = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su",
        "/magisk/.core/bin/su",
    )

    private val MAGISK_PATHS = listOf(
        "/sbin/.magisk",
        "/dev/.magisk.unblock",
        "/data/adb/magisk",
        "/data/adb/modules",
    )

    /** Whether this process is running a debuggable (debug) build. */
    fun isDebugBuild(context: Context): Boolean =
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /** Runs every check and returns the combined report. */
    fun report(context: Context): SecurityReport = SecurityReport(
        signatureValid = verifySignature(context),
        frida = isFridaDetected(),
        rooted = isRooted(),
        debugger = isDebuggerConnected(),
        emulator = isEmulator(),
    )

    /** Whether the installed APK carries the certificate this build shipped with. */
    private fun verifySignature(context: Context): Boolean {
        return try {
            val packageManager = context.packageManager
            val packageName = context.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                info.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                val info = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES,
                )
                @Suppress("DEPRECATION")
                info.signatures
            }
            val certificate = signatures?.firstOrNull() ?: return false
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(certificate.toByteArray())
            val hex = digest.joinToString("") { "%02x".format(it) }
            hex.equals(EXPECTED_SIGNATURE_SHA256, ignoreCase = true)
        } catch (error: Exception) {
            false
        }
    }

    private fun isFridaDetected(): Boolean {
        // 1. Frida libraries mapped into this process.
        try {
            val maps = File("/proc/self/maps")
            if (maps.exists()) {
                val mapped = maps.readLines().any { line ->
                    val lower = line.lowercase()
                    FRIDA_LIBRARY_MARKERS.any { lower.contains(it) }
                }
                if (mapped) return true
            }
        } catch (_: Exception) {
        }

        // 2. Frida's well-known ports listening on localhost.
        for (port in FRIDA_PORTS) {
            if (isPortOpen(port)) return true
        }

        // 3. Frida binaries commonly dropped on the device.
        if (FRIDA_FILES.any { File(it).exists() }) return true

        // 4. Threads spawned by the Frida agent.
        try {
            val threads = File("/proc/self/task").listFiles().orEmpty()
            val agentThread = threads.any { task ->
                val comm = File(task, "comm")
                if (!comm.exists()) {
                    false
                } else {
                    val name = comm.readText().trim().lowercase()
                    name.contains("frida") || name.contains("gum-js-loop")
                }
            }
            if (agentThread) return true
        } catch (_: Exception) {
        }

        return false
    }

    private fun isPortOpen(port: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", port), 200)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isRooted(): Boolean {
        if (SU_PATHS.any { File(it).exists() }) return true
        if (MAGISK_PATHS.any { File(it).exists() }) return true
        if (Build.TAGS?.contains("test-keys") == true) return true
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("which", "su"))
            process.inputStream.read() != -1
        } catch (_: Exception) {
            false
        }
    }

    private fun isDebuggerConnected(): Boolean {
        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return true
        return try {
            File("/proc/self/status").readLines().any { line ->
                line.startsWith("TracerPid:") &&
                    line.substringAfter(':').trim() != "0"
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val product = Build.PRODUCT.lowercase()
        return fingerprint.contains("generic") ||
            fingerprint.contains("vbox") ||
            fingerprint.contains("emulator") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            product.contains("sdk")
    }
}

/** A concrete tamper signal reported by [SecurityGuard]. */
enum class SecurityThreat {
    /** The APK was signed with an unexpected certificate (repackaged build). */
    SIGNATURE,

    /** A Frida instrumentation agent was found. */
    FRIDA,

    /** A debugger is attached to the process. */
    DEBUGGER,

    /** The device is rooted. */
    ROOT,

    /** The app is running on an emulator. */
    EMULATOR,
}

/** The outcome of the native tamper checks. */
data class SecurityReport(
    val signatureValid: Boolean,
    val frida: Boolean,
    val rooted: Boolean,
    val debugger: Boolean,
    val emulator: Boolean,
) {
    /**
     * Threats that make the build unsafe to run: a re-signed/patched APK,
     * active instrumentation, or an attached debugger.
     */
    val hasCriticalThreat: Boolean
        get() = !signatureValid || frida || debugger

    /** Signals that are worth surfacing but do not block a legitimate user. */
    val hasEnvironmentWarning: Boolean
        get() = rooted || emulator

    val threats: List<SecurityThreat>
        get() = buildList {
            if (!signatureValid) add(SecurityThreat.SIGNATURE)
            if (frida) add(SecurityThreat.FRIDA)
            if (debugger) add(SecurityThreat.DEBUGGER)
            if (rooted) add(SecurityThreat.ROOT)
            if (emulator) add(SecurityThreat.EMULATOR)
        }

    companion object {
        /** A neutral report used when the checks could not run. */
        val SAFE = SecurityReport(
            signatureValid = true,
            frida = false,
            rooted = false,
            debugger = false,
            emulator = false,
        )
    }
}
