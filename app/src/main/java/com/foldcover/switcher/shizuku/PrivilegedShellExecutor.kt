package com.foldcover.switcher.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.foldcover.switcher.BuildConfig
import com.foldcover.switcher.IShellService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

data class ShellResult(
    val exitCode: Int,
    val output: String,
    val backendUsed: String,
) {
    val isSuccess: Boolean get() = exitCode == 0
}

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY,
}

/**
 * Executes privileged `cmd device_state` commands via Shizuku UserService (preferred, no root)
 * or falls back to Root (`su -c`) when available.
 */
object PrivilegedShellExecutor {

    private val bindMutex = Mutex()

    @Volatile
    private var shellService: IShellService? = null

    @Volatile
    private var pendingConnection: CompletableDeferred<IShellService?>? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(BuildConfig.APPLICATION_ID, ShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shell_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val bound = if (service != null && service.pingBinder()) {
                IShellService.Stub.asInterface(service)
            } else {
                null
            }
            shellService = bound
            pendingConnection?.complete(bound)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
        }
    }

    fun getShizukuStatus(context: Context): ShizukuStatus {
        val installed = try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        if (!installed && !Shizuku.pingBinder()) {
            return ShizukuStatus.NOT_INSTALLED
        }
        if (!Shizuku.pingBinder()) {
            return ShizukuStatus.NOT_RUNNING
        }
        if (Shizuku.isPreV11()) {
            return ShizukuStatus.NOT_RUNNING
        }
        return if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            ShizukuStatus.READY
        } else {
            ShizukuStatus.PERMISSION_REQUIRED
        }
    }

    suspend fun isRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val out = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            process.waitFor() == 0 && out.contains("uid=0")
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun execViaShizuku(command: String): ShellResult = withContext(Dispatchers.IO) {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return@withContext ShellResult(-1, "Shizuku chưa chạy hoặc chưa được cấp quyền.", "Shizuku")
        }
        val service = getOrBindService()
            ?: return@withContext ShellResult(-1, "Không thể kết nối Shizuku UserService.", "Shizuku")

        try {
            val raw = service.exec(command)
            parseRawResponse(raw, "Shizuku")
        } catch (e: Throwable) {
            shellService = null
            ShellResult(-1, "Lỗi Shizuku: ${e.message ?: e.javaClass.simpleName}", "Shizuku")
        }
    }

    suspend fun execViaRoot(command: String): ShellResult = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            val code = process.waitFor()
            val combined = buildString {
                if (stdout.isNotBlank()) append(stdout.trim())
                if (stderr.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append("ERR: ").append(stderr.trim())
                }
            }
            ShellResult(code, combined, "Root")
        } catch (e: Throwable) {
            ShellResult(-1, "Lỗi Root: ${e.message ?: e.javaClass.simpleName}", "Root")
        }
    }

    fun unbind() {
        try {
            if (Shizuku.pingBinder()) {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            }
        } catch (_: Throwable) {
            // Ignore cleanup errors
        } finally {
            shellService = null
        }
    }

    private suspend fun getOrBindService(): IShellService? = bindMutex.withLock {
        val existing = shellService
        if (existing != null && existing.asBinder().pingBinder()) {
            return existing
        }
        val deferred = CompletableDeferred<IShellService?>()
        pendingConnection = deferred
        try {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        } catch (_: Throwable) {
            pendingConnection = null
            return null
        }
        val connected = withTimeoutOrNull(5000L) { deferred.await() }
        pendingConnection = null
        connected
    }

    private fun parseRawResponse(raw: String, backend: String): ShellResult {
        val firstNewline = raw.indexOf('\n')
        if (!raw.startsWith("EXIT:") || firstNewline == -1) {
            return ShellResult(0, raw.trim(), backend)
        }
        val code = raw.substring(5, firstNewline).trim().toIntOrNull() ?: -1
        val body = raw.substring(firstNewline + 1).trim()
        return ShellResult(code, body, backend)
    }
}
