package com.example.rescueapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val LightColors = lightColorScheme(
    primary = PrimaryLight, onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight, onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight, onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight, onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight, onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight, onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight, onError = OnErrorLight,
    errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight, onBackground = OnBackgroundLight,
    surface = BackgroundLight, onSurface = OnBackgroundLight,
    surfaceVariant = SurfaceVariantLight, onSurfaceVariant = OnSurfaceVariantLight,
    surfaceTint = PrimaryLight, surfaceBright = SurfaceBrightLight, surfaceDim = SurfaceDimLight,
    surfaceContainerLowest = SurfaceRaisedLight, surfaceContainerLow = SurfaceRaisedLight,
    surfaceContainer = SurfaceRaisedLight, surfaceContainerHigh = SurfaceRaisedLight,
    surfaceContainerHighest = SurfaceSunkenLight,
    inverseSurface = InverseSurfaceLight, inverseOnSurface = InverseOnSurfaceLight, inversePrimary = InversePrimaryLight,
    outline = OutlineLight, outlineVariant = OutlineVariantLight,
)

/**
 * Theme RescueNow — chỉ có giao diện sáng, kể cả khi hệ thống đang ở chế độ tối. Không dùng dynamic color (Android 12+)
 * để giữ màu nhận diện cứu hộ trên mọi máy.
 */
@Composable
fun RescueAppTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalStatusPalette provides LightStatusPalette,
        LocalRoadPalette provides LightRoadPalette,
    ) {
        MaterialTheme(
            colorScheme = LightColors,
            typography = Typography,
            shapes = RescueShapes,
            content = content,
        )
    }
}
