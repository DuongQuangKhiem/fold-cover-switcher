package com.foldcover.switcher.shizuku

import android.util.Log
import com.foldcover.switcher.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged ADB/shell process (uid=2000 or uid=0).
 * Executes `cmd device_state` commands without requiring root access.
 */
class ShellUserService : IShellService.Stub() {

    override fun destroy() {
        Log.i(TAG, "Destroying ShellUserService")
        exitProcess(0)
    }

    override fun exec(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            val exitCode = process.waitFor()
            buildString {
                append("EXIT:$exitCode\n")
                if (stdout.isNotBlank()) {
                    append(stdout.trim())
                }
                if (stderr.isNotBlank()) {
                    if (stdout.isNotBlank()) append("\n")
                    append("ERR: ").append(stderr.trim())
                }
            }
        } catch (e: Throwable) {
            "EXIT:-1\nERR: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    companion object {
        private const val TAG = "ShellUserService"
    }
}
