package com.visionedit.pro

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.visionedit.pro.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.newProject.setOnClickListener {
            startActivity(Intent(this, EditorActivity::class.java))
        }
        ui.language.setOnClickListener {
            val current = resources.configuration.locales[0].language
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(Languages.next(current))
            )
        }
    }
}
