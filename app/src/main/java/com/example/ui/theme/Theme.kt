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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val FolioLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = SageTint,
    onPrimaryContainer = OnSageTint,
    secondary = BurnishedOchre,
    onSecondary = Color.White,
    secondaryContainer = OchreContainer,
    onSecondaryContainer = OnOchreContainer,
    tertiary = DeepPine,
    onTertiary = Color.White,
    background = IvoryPaper,
    onBackground = EspressoInk,
    surface = IvoryPaper,
    onSurface = EspressoInk,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = MutedUmber,
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = WarmParchment,
    surfaceContainerHigh = SoftLinen,
    outline = HairlineStone,
    outlineVariant = Color(0xFFE7DFD2),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF410E0B),
)

private val FolioDarkColorScheme = darkColorScheme(
    primary = MintSage,
    onPrimary = DeepPine,
    primaryContainer = DarkForestContainer,
    onPrimaryContainer = Color(0xFFCDEEE0),
    secondary = WarmAmber,
    onSecondary = Color(0xFF3A2506),
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = Color(0xFFFDE0B6),
    tertiary = Color(0xFF9AC5B3),
    onTertiary = Color(0xFF0E2B20),
    background = CharcoalNight,
    onBackground = CreamText,
    surface = CharcoalNight,
    onSurface = CreamText,
    surfaceVariant = DarkSlate,
    onSurfaceVariant = StoneSubtle,
    surfaceContainerLowest = Color(0xFF0F0D0B),
    surfaceContainerLow = Color(0xFF191613),
    surfaceContainer = DarkSlate,
    surfaceContainerHigh = ElevatedUmber,
    outline = DarkOutline,
    outlineVariant = Color(0xFF2E2924),
    error = DarkCrimson,
    onError = Color(0xFF601410),
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = Color(0xFFF9DEDC),
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FolioKeepTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FolioDarkColorScheme
        else -> FolioLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FolioTypography,
        shapes = FolioShapes,
        content = content,
    )
}
