package com.example.rescueapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.rescueapp.ui.RescueRoot
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.RescueAppTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Activity duy nhất. Edge-to-edge: app chỉ có giao diện sáng nên icon thanh hệ thống luôn là màu đậm; từng `Scaffold`
 * tự chừa chỗ bằng `WindowInsets.safeDrawing`.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            RescueAppTheme {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxSize()
                        .qaTagRoot(),
                ) {
                    RescueRoot()
                }
            }
        }
    }
}
