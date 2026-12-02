package com.example.rescueapp

import android.os.Bundle
import androidx.activity.ComponentActivity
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
 * Activity duy nhất. Edge-to-edge: màu icon thanh hệ thống theo chế độ sáng/tối của hệ thống — khớp theme vì theme
 * cũng theo hệ thống; từng `Scaffold` tự chừa chỗ bằng `WindowInsets.safeDrawing`.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
