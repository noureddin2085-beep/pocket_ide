package com.pocketide.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import com.pocketide.app.databinding.ActivityMainBinding
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: FileAdapter
    private lateinit var rootProjectsDir: File
    private var currentDir: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        rootProjectsDir = File(filesDir, "projects").apply { mkdirs() }
        currentDir = rootProjectsDir

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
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
                AlertDialog.Builder(this)
                    .setTitle(file.name)
                    .setMessage("Delete this item?")
                    .setPositiveButton("Delete") { _, _ ->
                        file.deleteRecursively()
                        refreshFiles()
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
