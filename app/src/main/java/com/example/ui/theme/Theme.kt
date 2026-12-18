package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeStyle

private val BotanicalLightScheme = lightColorScheme(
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

private val BotanicalDarkScheme = darkColorScheme(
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

private val CitrusLightScheme = lightColorScheme(
    primary = CitrusPrimaryLight,
    onPrimary = OnCitrusPrimaryLight,
    primaryContainer = CitrusPrimaryContainerLight,
    onPrimaryContainer = OnCitrusPrimaryContainerLight,
    secondary = CitrusSecondaryLight,
    onSecondary = OnCitrusSecondaryLight,
    secondaryContainer = CitrusSecondaryContainerLight,
    onSecondaryContainer = OnCitrusSecondaryContainerLight,
    tertiary = CitrusTertiaryLight,
    onTertiary = OnCitrusTertiaryLight,
    tertiaryContainer = CitrusTertiaryContainerLight,
    onTertiaryContainer = OnCitrusTertiaryContainerLight,
    background = CitrusBackgroundLight,
    onBackground = CitrusOnBackgroundLight,
    surface = CitrusSurfaceLight,
    onSurface = CitrusOnBackgroundLight,
    surfaceVariant = CitrusSurfaceContainerLight,
    onSurfaceVariant = CitrusMutedLight,
    surfaceContainerLowest = CitrusSurfaceLight,
    surfaceContainerLow = CitrusSurfaceLowLight,
    surfaceContainer = CitrusSurfaceContainerLight,
    surfaceContainerHigh = CitrusSurfaceHighLight,
    outline = CitrusOutlineLight,
    outlineVariant = CitrusOutlineVariantLight,
    error = BrickCoralError,
    errorContainer = BrickCoralContainer,
    onErrorContainer = OnBrickCoralContainer
)

private val CitrusDarkScheme = darkColorScheme(
    primary = CitrusPrimaryDark,
    onPrimary = OnCitrusPrimaryDark,
    primaryContainer = CitrusPrimaryContainerDark,
    onPrimaryContainer = OnCitrusPrimaryContainerDark,
    secondary = CitrusSecondaryDark,
    onSecondary = OnCitrusSecondaryDark,
    secondaryContainer = CitrusSecondaryContainerDark,
    onSecondaryContainer = OnCitrusSecondaryContainerDark,
    tertiary = CitrusTertiaryDark,
    onTertiary = OnCitrusTertiaryDark,
    tertiaryContainer = CitrusTertiaryContainerDark,
    onTertiaryContainer = OnCitrusTertiaryContainerDark,
    background = CitrusBackgroundDark,
    onBackground = CitrusOnBackgroundDark,
    surface = CitrusSurfaceDark,
    onSurface = CitrusOnBackgroundDark,
    surfaceVariant = CitrusSurfaceHighDark,
    onSurfaceVariant = CitrusMutedDark,
    surfaceContainerLowest = CitrusBackgroundDark,
    surfaceContainerLow = CitrusSurfaceLowDark,
    surfaceContainer = CitrusSurfaceContainerDark,
    surfaceContainerHigh = CitrusSurfaceHighDark,
    outline = CitrusOutlineDark,
    outlineVariant = CitrusOutlineVariantDark,
    error = SoftCoralErrorDark,
    errorContainer = SoftCoralContainerDark,
    onErrorContainer = OnSoftCoralContainerDark
)

private val DreamscapeLightScheme = lightColorScheme(
    primary = DreamPrimaryLight,
    onPrimary = OnDreamPrimaryLight,
    primaryContainer = DreamPrimaryContainerLight,
    onPrimaryContainer = OnDreamPrimaryContainerLight,
    secondary = DreamSecondaryLight,
    onSecondary = OnDreamSecondaryLight,
    secondaryContainer = DreamSecondaryContainerLight,
    onSecondaryContainer = OnDreamSecondaryContainerLight,
    tertiary = DreamTertiaryLight,
    onTertiary = OnDreamTertiaryLight,
    tertiaryContainer = DreamTertiaryContainerLight,
    onTertiaryContainer = OnDreamTertiaryContainerLight,
    background = DreamBackgroundLight,
    onBackground = DreamOnBackgroundLight,
    surface = DreamSurfaceLight,
    onSurface = DreamOnBackgroundLight,
    surfaceVariant = DreamSurfaceContainerLight,
    onSurfaceVariant = DreamMutedLight,
    surfaceContainerLowest = DreamSurfaceLight,
    surfaceContainerLow = DreamSurfaceLowLight,
    surfaceContainer = DreamSurfaceContainerLight,
    surfaceContainerHigh = DreamSurfaceHighLight,
    outline = DreamOutlineLight,
    outlineVariant = DreamOutlineVariantLight,
    error = BrickCoralError,
    errorContainer = BrickCoralContainer,
    onErrorContainer = OnBrickCoralContainer
)

private val DreamscapeDarkScheme = darkColorScheme(
    primary = DreamPrimaryDark,
    onPrimary = OnDreamPrimaryDark,
    primaryContainer = DreamPrimaryContainerDark,
    onPrimaryContainer = OnDreamPrimaryContainerDark,
    secondary = DreamSecondaryDark,
    onSecondary = OnDreamSecondaryDark,
    secondaryContainer = DreamSecondaryContainerDark,
    onSecondaryContainer = OnDreamSecondaryContainerDark,
    tertiary = DreamTertiaryDark,
    onTertiary = OnDreamTertiaryDark,
    tertiaryContainer = DreamTertiaryContainerDark,
    onTertiaryContainer = OnDreamTertiaryContainerDark,
    background = DreamBackgroundDark,
    onBackground = DreamOnBackgroundDark,
    surface = DreamSurfaceDark,
    onSurface = DreamOnBackgroundDark,
    surfaceVariant = DreamSurfaceHighDark,
    onSurfaceVariant = DreamMutedDark,
    surfaceContainerLowest = DreamBackgroundDark,
    surfaceContainerLow = DreamSurfaceLowDark,
    surfaceContainer = DreamSurfaceContainerDark,
    surfaceContainerHigh = DreamSurfaceHighDark,
    outline = DreamOutlineDark,
    outlineVariant = DreamOutlineVariantDark,
    error = SoftCoralErrorDark,
    errorContainer = SoftCoralContainerDark,
    onErrorContainer = OnSoftCoralContainerDark
)

private val ExecutiveLightScheme = lightColorScheme(
    primary = ExecPrimaryLight,
    onPrimary = OnExecPrimaryLight,
    primaryContainer = ExecPrimaryContainerLight,
    onPrimaryContainer = OnExecPrimaryContainerLight,
    secondary = ExecSecondaryLight,
    onSecondary = OnExecSecondaryLight,
    secondaryContainer = ExecSecondaryContainerLight,
    onSecondaryContainer = OnExecSecondaryContainerLight,
    tertiary = ExecTertiaryLight,
    onTertiary = OnExecTertiaryLight,
    tertiaryContainer = ExecTertiaryContainerLight,
    onTertiaryContainer = OnExecTertiaryContainerLight,
    background = ExecBackgroundLight,
    onBackground = ExecOnBackgroundLight,
    surface = ExecSurfaceLight,
    onSurface = ExecOnBackgroundLight,
    surfaceVariant = ExecSurfaceContainerLight,
    onSurfaceVariant = ExecMutedLight,
    surfaceContainerLowest = ExecSurfaceLight,
    surfaceContainerLow = ExecSurfaceLowLight,
    surfaceContainer = ExecSurfaceContainerLight,
    surfaceContainerHigh = ExecSurfaceHighLight,
    outline = ExecOutlineLight,
    outlineVariant = ExecOutlineVariantLight,
    error = BrickCoralError,
    errorContainer = BrickCoralContainer,
    onErrorContainer = OnBrickCoralContainer
)

private val ExecutiveDarkScheme = darkColorScheme(
    primary = ExecPrimaryDark,
    onPrimary = OnExecPrimaryDark,
    primaryContainer = ExecPrimaryContainerDark,
    onPrimaryContainer = OnExecPrimaryContainerDark,
    secondary = ExecSecondaryDark,
    onSecondary = OnExecSecondaryDark,
    secondaryContainer = ExecSecondaryContainerDark,
    onSecondaryContainer = OnExecSecondaryContainerDark,
    tertiary = ExecTertiaryDark,
    onTertiary = OnExecTertiaryDark,
    tertiaryContainer = ExecTertiaryContainerDark,
    onTertiaryContainer = OnExecTertiaryContainerDark,
    background = ExecBackgroundDark,
    onBackground = ExecOnBackgroundDark,
    surface = ExecSurfaceDark,
    onSurface = ExecOnBackgroundDark,
    surfaceVariant = ExecSurfaceHighDark,
    onSurfaceVariant = ExecMutedDark,
    surfaceContainerLowest = ExecBackgroundDark,
    surfaceContainerLow = ExecSurfaceLowDark,
    surfaceContainer = ExecSurfaceContainerDark,
    surfaceContainerHigh = ExecSurfaceHighDark,
    outline = ExecOutlineDark,
    outlineVariant = ExecOutlineVariantDark,
    error = SoftCoralErrorDark,
    errorContainer = SoftCoralContainerDark,
    onErrorContainer = OnSoftCoralContainerDark
)

val BotanicalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val PlayfulShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val WhimsicalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

val ExecutiveShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

data class ThemeSwatchPreview(
    val canvas: Color,
    val surface: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

fun themeColorSchemeFor(style: AppThemeStyle, darkTheme: Boolean): ColorScheme {
    return when (style) {
        AppThemeStyle.BOTANICAL -> if (darkTheme) BotanicalDarkScheme else BotanicalLightScheme
        AppThemeStyle.CITRUS_POP -> if (darkTheme) CitrusDarkScheme else CitrusLightScheme
        AppThemeStyle.DREAMSCAPE -> if (darkTheme) DreamscapeDarkScheme else DreamscapeLightScheme
        AppThemeStyle.EXECUTIVE -> if (darkTheme) ExecutiveDarkScheme else ExecutiveLightScheme
    }
}

fun themeShapesFor(style: AppThemeStyle): Shapes {
    return when (style) {
        AppThemeStyle.BOTANICAL -> BotanicalShapes
        AppThemeStyle.CITRUS_POP -> PlayfulShapes
        AppThemeStyle.DREAMSCAPE -> WhimsicalShapes
        AppThemeStyle.EXECUTIVE -> ExecutiveShapes
    }
}

fun themeSwatchPreview(style: AppThemeStyle, darkTheme: Boolean): ThemeSwatchPreview {
    val scheme = themeColorSchemeFor(style, darkTheme)
    return ThemeSwatchPreview(
        canvas = scheme.background,
        surface = scheme.surface,
        primary = scheme.primary,
        secondary = scheme.secondary,
        tertiary = scheme.tertiary
    )
}

@Composable
fun ClearTasksTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeStyle: AppThemeStyle = AppThemeStyle.BOTANICAL,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> themeColorSchemeFor(themeStyle, darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClearTasksTypography,
        shapes = themeShapesFor(themeStyle),
        content = content
    )
}
