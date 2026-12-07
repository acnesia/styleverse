package com.acnesia.styleverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.acnesia.styleverse.ui.StyleVerseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
                StyleVerseApp(this@MainActivity)
        }
    }
}
