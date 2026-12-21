package com.pocketide.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.pocketide.app.databinding.ActivityEditorBinding
import java.io.File

class EditorActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FILE_PATH = "extra_file_path"
    }

    private lateinit var binding: ActivityEditorBinding
    private lateinit var file: File
    private var isHighlighting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_FILE_PATH)
        if (path.isNullOrEmpty()) {
            finish()
            return
        }

        file = File(path)
        binding.toolbar.title = file.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.etCode.setText(if (file.exists()) file.readText() else "")
        updateLineNumbers()
        highlightNow()

        binding.etCode.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isHighlighting || s == null) return
                updateLineNumbers()
                highlightNow()
            }
        })

        binding.btnSave.setOnClickListener {
            file.writeText(binding.etCode.text.toString())
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        }

        setupSymbolBar()
    }

    private fun updateLineNumbers() {
        val count = binding.etCode.lineCount.coerceAtLeast(1)
        binding.tvLineNumbers.text = (1..count).joinToString("\n")
    }

    private fun highlightNow() {
        isHighlighting = true
        SyntaxHighlighter.highlight(this, binding.etCode.text, file.extension)
        isHighlighting = false
    }

    private fun setupSymbolBar() {
        val symbols = listOf("{", "}", "(", ")", "[", "]", "=", ";", ":", "\"", "'", "<", ">", "/", "    ")
        for (sym in symbols) {
            val btn = Button(this).apply {
                text = if (sym == "    ") "TAB" else sym
                textSize = 13f
                minWidth = 0
                minimumWidth = 0
                setPadding(24, 0, 24, 0)
                setOnClickListener {
                    val start = binding.etCode.selectionStart.coerceAtLeast(0)
                    binding.etCode.text.insert(start, sym)
                }
            }
            binding.symbolBar.addView(btn)
        }
    }
}
