package com.pocketide.app

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pocketide.app.databinding.ActivityApkInspectorBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

class ApkInspectorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityApkInspectorBinding

    private val pickApk = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) inspectApk(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApkInspectorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnPickApk.setOnClickListener {
            pickApk.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
        }
    }

    private fun inspectApk(uri: Uri) {
        binding.tvReport.text = "Analyzing APK..."
        lifecycleScope.launch {
            val report = withContext(Dispatchers.IO) {
                try {
                    val tempApk = File(cacheDir, "inspect_target.apk")
                    contentResolver.openInputStream(uri)?.use { input ->
                        tempApk.outputStream().use { output -> input.copyTo(output) }
                    }

                    val sizeMb = String.format("%.2f MB", tempApk.length() / (1024.0 * 1024.0))
                    val sha256 = sha256Of(tempApk)
                    val zipEntries = ZipFile(tempApk).use { it.size() }

                    @Suppress("DEPRECATION")
                    val flags = PackageManager.GET_PERMISSIONS or
                        PackageManager.GET_ACTIVITIES or
                        PackageManager.GET_SERVICES or
                        PackageManager.GET_RECEIVERS

                    @Suppress("DEPRECATION")
                    val info = packageManager.getPackageArchiveInfo(tempApk.absolutePath, flags)

                    buildString {
                        appendLine("Package: ${info?.packageName ?: "Unknown"}")
                        appendLine("Version: ${info?.versionName ?: "Unknown"}")
                        appendLine("Size: $sizeMb ($zipEntries zip entries)")
                        appendLine("SHA-256: $sha256")
                        appendLine()
                        appendLine("=== Permissions (${info?.requestedPermissions?.size ?: 0}) ===")
                        info?.requestedPermissions?.forEach { appendLine("• $it") }
                        appendLine()
                        appendLine("=== Activities (${info?.activities?.size ?: 0}) ===")
                        info?.activities?.forEach { appendLine("• ${it.name}") }
                        appendLine()
                        appendLine("=== Services (${info?.services?.size ?: 0}) ===")
                        info?.services?.forEach { appendLine("• ${it.name}") }
                    }
                } catch (e: Exception) {
                    "Failed to inspect APK: ${e.message}"
                }
            }
            binding.tvReport.text = report
        }
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read = input.read(buffer)
            while (read > 0) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
