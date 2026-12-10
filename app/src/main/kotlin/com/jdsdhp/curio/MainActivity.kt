package com.jdsdhp.curio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme
import com.jdsdhp.curio.navigation.CurioNavDisplay

/** The single activity. Draws edge to edge; screens handle the system bar and keyboard insets. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CurioTheme {
                CurioNavDisplay()
            }
        }
    }
}
