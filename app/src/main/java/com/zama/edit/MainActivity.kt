package com.zama.edit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.zama.edit.ui.ZamaEditApp
import com.zama.edit.ui.theme.ZamaTheme

/** Bottom system-bar height in px, reported by the window on every API level. */
val LocalBottomInset = compositionLocalOf { 0 }

class MainActivity : ComponentActivity() {

    private val bottomInset = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZamaTheme {
                CompositionLocalProvider(LocalBottomInset provides bottomInset.value) {
                    ZamaEditApp()
                }
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            bottomInset.value = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            ViewCompat.onApplyWindowInsets(view, insets)
        }
    }
}
