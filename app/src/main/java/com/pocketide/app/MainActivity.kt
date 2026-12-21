package com.pocketide.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.pocketide.app.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: FileAdapter
    private lateinit var rootProjectsDir: File
    private var currentDir: File? = null
    private var pendingZipSource: File? = null

    private val importZipLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    ZipImporter.importFromUri(this@MainActivity, uri, rootProjectsDir)
                }
                currentDir = result.targetDir
                refreshFiles()
                Toast.makeText(
                    this@MainActivity,
                    "${getString(R.string.zip_imported)} (${result.fileCount} files)",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "${getString(R.string.zip_import_error)}: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private val createZipLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val source = pendingZipSource ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult

        lifecycleScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    ZipExporter.exportToUri(this@MainActivity, source, uri)
                }
                Toast.makeText(
                    this@MainActivity,
                    "${getString(R.string.zip_saved)} ($count files)",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "${getString(R.string.zip_error)}: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        rootProjectsDir = File(filesDir, "projects").apply { mkdirs() }
        currentDir = rootProjectsDir

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_import_zip -> {
                    startImportZip()
                    true
                }
                R.id.action_export_zip -> {
                    startExportZip(currentDir ?: rootProjectsDir)
                    true
                }
                R.id.action_terminal -> {
                    openTerminal()
                    true
                }
                R.id.action_apk_inspector -> {
                    startActivity(Intent(this, ApkInspectorActivity::class.java))
                    true
                }
                R.id.action_theme -> {
                    val night = AppCompatDelegate.getDefaultNightMode()
                    AppCompatDelegate.setDefaultNightMode(
                        if (night == AppCompatDelegate.MODE_NIGHT_YES)
                            AppCompatDelegate.MODE_NIGHT_NO
                        else
                            AppCompatDelegate.MODE_NIGHT_YES
                    )
                    true
                }
                else -> false
            }
        }

        binding.btnOpenTerminal.setOnClickListener { openTerminal() }
        binding.btnOpenInspector.setOnClickListener {
            startActivity(Intent(this, ApkInspectorActivity::class.java))
        }
        binding.btnImportZip.setOnClickListener { startImportZip() }
        binding.btnExportZip.setOnClickListener {
            startExportZip(currentDir ?: rootProjectsDir)
        }

        adapter = FileAdapter(
            items = emptyList(),
            onClick = { file ->
                if (file.isDirectory) {
                    currentDir = file
                    refreshFiles()
                } else {
                    val intent = Intent(this, EditorActivity::class.java)
                    intent.putExtra(EditorActivity.EXTRA_FILE_PATH, file.absolutePath)
                    startActivity(intent)
                }
            },
            onLongClick = { file ->
                val options = arrayOf(getString(R.string.export_zip), getString(R.string.delete))
                AlertDialog.Builder(this)
                    .setTitle(file.name)
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> startExportZip(file)
                            1 -> {
                                file.deleteRecursively()
                                refreshFiles()
                            }
                        }
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        )

        binding.recyclerFiles.layoutManager = LinearLayoutManager(this)
        binding.recyclerFiles.adapter = adapter

        binding.fabNew.setOnClickListener {
            if (currentDir == rootProjectsDir) {
                showNewProjectDialog()
            } else {
                showNewFileDialog()
            }
        }

        refreshFiles()
    }

    override fun onResume() {
        super.onResume()
        refreshFiles()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val dir = currentDir
        if (dir != null && dir != rootProjectsDir && dir.parentFile != null) {
            currentDir = dir.parentFile
            refreshFiles()
        } else {
            super.onBackPressed()
        }
    }

    private fun startImportZip() {
        importZipLauncher.launch(
            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")
        )
    }

    private fun startExportZip(target: File) {
        val hasFiles = if (target.isFile) true else target.walkTopDown().any { it.isFile }
        if (!hasFiles) {
            Toast.makeText(this, R.string.zip_empty, Toast.LENGTH_SHORT).show()
            return
        }
        pendingZipSource = target
        val suggestedName = if (target == rootProjectsDir) {
            "PocketIDE_All_Projects.zip"
        } else {
            "${target.name}.zip"
        }
        createZipLauncher.launch(suggestedName)
    }

    private fun refreshFiles() {
        val dir = currentDir ?: rootProjectsDir
        val rel = dir.relativeTo(rootProjectsDir).path
        binding.tvPath.text = if (rel.isEmpty()) "/projects" else "/projects/$rel"
        binding.fabNew.text = if (dir == rootProjectsDir)
            getString(R.string.new_project)
        else
            getString(R.string.new_file)

        val list = dir.listFiles()
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?: emptyList()

        binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        adapter.updateData(list)
    }

    private fun showNewProjectDialog() {
        val templates = arrayOf("Kotlin Android Starter", "Java Console", "XML Layout")
        var selected = 0
        val input = EditText(this).apply { hint = "MyApp" }

        AlertDialog.Builder(this)
            .setTitle(R.string.new_project)
            .setSingleChoiceItems(templates, 0) { _, which -> selected = which }
            .setView(input)
            .setPositiveButton(R.string.create) { _, _ ->
                val name = input.text.toString().trim().ifEmpty { "MyApp" }
                val project = ProjectTemplates.createProject(rootProjectsDir, name, selected)
                currentDir = project
                refreshFiles()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showNewFileDialog() {
        val input = EditText(this).apply { hint = "NewFile.kt" }
        AlertDialog.Builder(this)
            .setTitle(R.string.new_file)
            .setView(input)
            .setPositiveButton(R.string.create) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val file = File(currentDir, name)
                    file.createNewFile()
                    refreshFiles()
                    Toast.makeText(this, "Created $name", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun openTerminal() {
        val intent = Intent(this, TerminalActivity::class.java)
        intent.putExtra(TerminalActivity.EXTRA_WORKDIR, (currentDir ?: rootProjectsDir).absolutePath)
        startActivity(intent)
    }
}
