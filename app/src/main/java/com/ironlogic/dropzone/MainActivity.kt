package com.ironlogic.dropzone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ironlogic.dropzone.ui.DropzoneApp
import com.ironlogic.dropzone.ui.theme.DropzoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DropzoneTheme {
                DropzoneApp()
            }
        }
    }
}
