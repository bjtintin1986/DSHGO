package com.dsh.android

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    @Test
    fun setupScreen() {
        paparazzi.snapshot {
            DshTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SetupScreen(initialUrl = "", onConnect = {})
                }
            }
        }
    }

    @Test
    fun setupScreenWithUrl() {
        paparazzi.snapshot {
            DshTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SetupScreen(initialUrl = "http://192.168.1.2:3080", onConnect = {})
                }
            }
        }
    }
}
