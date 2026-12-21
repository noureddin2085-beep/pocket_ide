package com.pocketide.app

import android.content.Context
import android.text.Editable
import android.text.Spannable
import android.text.style.ForegroundColorSpan
import androidx.core.content.ContextCompat
import java.util.regex.Pattern

object SyntaxHighlighter {

    private val KEYWORDS_KT_JAVA = Pattern.compile(
        "\\b(package|import|class|object|interface|fun|val|var|if|else|when|for|while|return|override|private|public|protected|static|void|final|new|try|catch|true|false|null|super|this)\\b"
    )
    private val STRINGS = Pattern.compile("\"(\\\\.|[^\"\\\\])*\"")
    private val COMMENTS = Pattern.compile("(//[^\\n]*|/\\*[\\s\\S]*?\\*/)")
    private val NUMBERS = Pattern.compile("\\b\\d+(\\.\\d+)?\\b")
    private val ANNOTATIONS = Pattern.compile("@[A-Za-z_][A-Za-z0-9_]*")
    private val XML_TAGS = Pattern.compile("</?[A-Za-z0-9_.:-]+|/?>")

    fun highlight(context: Context, editable: Editable, extension: String) {
        val oldSpans = editable.getSpans(0, editable.length, ForegroundColorSpan::class.java)
        for (span in oldSpans) editable.removeSpan(span)

        val kwColor = ContextCompat.getColor(context, R.color.syntax_keyword)
        val strColor = ContextCompat.getColor(context, R.color.syntax_string)
        val cmtColor = ContextCompat.getColor(context, R.color.syntax_comment)
        val numColor = ContextCompat.getColor(context, R.color.syntax_number)
        val annColor = ContextCompat.getColor(context, R.color.syntax_annotation)
        val tagColor = ContextCompat.getColor(context, R.color.syntax_tag)

        when (extension.lowercase()) {
            "xml", "html" -> {
                applyPattern(editable, XML_TAGS, tagColor)
                applyPattern(editable, STRINGS, strColor)
            }
            else -> {
                applyPattern(editable, KEYWORDS_KT_JAVA, kwColor)
                applyPattern(editable, NUMBERS, numColor)
                applyPattern(editable, ANNOTATIONS, annColor)
                applyPattern(editable, STRINGS, strColor)
                applyPattern(editable, COMMENTS, cmtColor)
            }
        }
    }

    private fun applyPattern(editable: Editable, pattern: Pattern, color: Int) {
        val matcher = pattern.matcher(editable)
        while (matcher.find()) {
            editable.setSpan(
                ForegroundColorSpan(color),
                matcher.start(),
                matcher.end(),
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }
}
