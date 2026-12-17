package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val ClearTasksLightScheme = lightColorScheme(
    primary = BotanicalTealPrimary,
    onPrimary = OnBotanicalTeal,
    primaryContainer = EucalyptusContainer,
    onPrimaryContainer = OnEucalyptusContainer,
    secondary = WarmSlateSecondary,
    onSecondary = OnWarmSlateSecondary,
    secondaryContainer = SageMistContainer,
    onSecondaryContainer = OnSageMistContainer,
    tertiary = TerracottaAmberTertiary,
    onTertiary = OnTerracottaAmber,
    tertiaryContainer = WarmApricotContainer,
    onTertiaryContainer = OnWarmApricotContainer,
    background = LinenBackground,
    onBackground = CharcoalInk,
    surface = WarmPaperSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = MutedStoneText,
    surfaceContainerLowest = WarmPaperSurface,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = StoneOutline,
    outlineVariant = StoneOutlineVariant,
    error = BrickCoralError,
    errorContainer = BrickCoralContainer,
    onErrorContainer = OnBrickCoralContainer
)

private val ClearTasksDarkScheme = darkColorScheme(
    primary = SeafoamPrimaryDark,
    onPrimary = OnSeafoamDark,
    primaryContainer = DeepTealContainerDark,
    onPrimaryContainer = OnDeepTealContainerDark,
    secondary = MistSlateSecondaryDark,
    onSecondary = OnMistSlateDark,
    secondaryContainer = MossContainerDark,
    onSecondaryContainer = OnMossContainerDark,
    tertiary = HoneyAmberTertiaryDark,
    onTertiary = OnHoneyAmberDark,
    tertiaryContainer = SpicedAmberContainerDark,
    onTertiaryContainer = OnSpicedAmberContainerDark,
    background = PineNightBackground,
    onBackground = SoftCreamOnDark,
    surface = DarkMossSurface,
    onSurface = SoftCreamOnDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = MutedSageTextDark,
    surfaceContainerLowest = PineNightBackground,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = SoftCoralErrorDark,
    errorContainer = SoftCoralContainerDark,
    onErrorContainer = OnSoftCoralContainerDark
)

val ClearTasksShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClearTasksTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ClearTasksDarkScheme
        else -> ClearTasksLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClearTasksTypography,
        shapes = ClearTasksShapes,
        content = content
    )
}
