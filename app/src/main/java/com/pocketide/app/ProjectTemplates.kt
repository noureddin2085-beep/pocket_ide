package com.pocketide.app

import java.io.File

object ProjectTemplates {

    fun createProject(rootDir: File, name: String, templateType: Int): File {
        val projectDir = File(rootDir, name)
        projectDir.mkdirs()

        when (templateType) {
            0 -> { // Kotlin Android Starter
                val srcDir = File(projectDir, "src/main/kotlin/com/example/app")
                val resDir = File(projectDir, "src/main/res/layout")
                srcDir.mkdirs()
                resDir.mkdirs()

                File(projectDir, "build.gradle.kts").writeText(
                    """plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.app"
    compileSdk = 34
}
"""
                )

                File(srcDir, "MainActivity.kt").writeText(
                    """package com.example.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

// Entry point for $name
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val greeting = "Hello from PocketIDE!"
        println(greeting)
    }
}
"""
                )

                File(resDir, "activity_main.xml").writeText(
                    """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:gravity="center"
    android:orientation="vertical">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="$name" />
</LinearLayout>
"""
                )
            }

            1 -> { // Java Console Starter
                File(projectDir, "Main.java").writeText(
                    """public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from $name!");
    }
}
"""
                )
                File(projectDir, "README.md").writeText("# $name\n\nJava project created in PocketIDE.")
            }

            else -> { // XML / Web / Empty
                File(projectDir, "layout.xml").writeText(
                    """<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">
</FrameLayout>
"""
                )
            }
        }
        return projectDir
    }
}
