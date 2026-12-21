package com.pocketide.app

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pocketide.app.databinding.ActivityTerminalBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class TerminalActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_WORKDIR = "extra_workdir"
    }

    private lateinit var binding: ActivityTerminalBinding
    private lateinit var workDir: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTerminalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val dirPath = intent.getStringExtra(EXTRA_WORKDIR)
        workDir = if (!dirPath.isNullOrEmpty()) File(dirPath) else filesDir

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnClear.setOnClickListener { binding.tvOutput.text = "" }

        appendOutput("PocketIDE Shell\nWorkdir: ${workDir.absolutePath}\n\n")

        binding.btnRun.setOnClickListener { executeFromInput() }
        binding.etCommand.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                executeFromInput()
                true
            } else false
        }
    }

    private fun executeFromInput() {
        val cmd = binding.etCommand.text.toString().trim()
        if (cmd.isEmpty()) return
        binding.etCommand.setText("")
        appendOutput("$ $cmd\n")

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val process = ProcessBuilder("/system/bin/sh", "-c", cmd)
                        .directory(workDir)
                        .redirectErrorStream(true)
                        .start()
                    val output = process.inputStream.bufferedReader().readText()
                    val exitCode = process.waitFor()
                    if (output.isBlank()) "[exit $exitCode]\n" else "$output\n"
                } catch (e: Exception) {
                    "Error: ${e.message}\n"
                }
            }
            appendOutput(result)
        }
    }

    private fun appendOutput(text: String) {
        binding.tvOutput.append(text)
        binding.scrollOutput.post {
            binding.scrollOutput.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }
}
