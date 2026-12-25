package com.example.rescueapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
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

private val DarkColors = darkColorScheme(
    primary = PrimaryDark, onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark, onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark, onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark, onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark, onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark, onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark, onError = OnErrorDark,
    errorContainer = ErrorContainerDark, onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark, onBackground = OnBackgroundDark,
    surface = BackgroundDark, onSurface = OnBackgroundDark,
    surfaceVariant = SurfaceVariantDark, onSurfaceVariant = OnSurfaceVariantDark,
    surfaceTint = PrimaryDark, surfaceBright = SurfaceBrightDark, surfaceDim = SurfaceDimDark,
    surfaceContainerLowest = SurfaceLowestDark, surfaceContainerLow = SurfaceRaisedDark,
    surfaceContainer = SurfaceRaisedDark, surfaceContainerHigh = SurfaceHighDark,
    surfaceContainerHighest = SurfaceSunkenDark,
    inverseSurface = InverseSurfaceDark, inverseOnSurface = InverseOnSurfaceDark, inversePrimary = InversePrimaryDark,
    outline = OutlineDark, outlineVariant = OutlineVariantDark,
)

/**
 * Theme RescueNow — theo chế độ sáng/tối của hệ thống. Không dùng dynamic color (Android 12+) để giữ màu nhận diện
 * cứu hộ trên mọi máy.
 */
@Composable
fun RescueAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStatusPalette provides if (darkTheme) DarkStatusPalette else LightStatusPalette,
        LocalRoadPalette provides if (darkTheme) DarkRoadPalette else LightRoadPalette,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            shapes = RescueShapes,
            content = content,
        )
    }
}
