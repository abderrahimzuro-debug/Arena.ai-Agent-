package com.ilham.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.ilham.app.prayer.AdhanService
import com.ilham.app.ui.IlhamApp
import com.ilham.app.ui.theme.IlhamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdhanService.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            IlhamTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    IlhamApp()
                }
            }
        }
    }
}
