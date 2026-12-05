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

private val DarkColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkOnForestPrimary,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = DarkOnSageContainer,
    secondary = DarkHarvestAmber,
    onSecondary = DarkOnHarvestAmber,
    secondaryContainer = DarkWheatGoldContainer,
    onSecondaryContainer = DarkOnWheatGoldContainer,
    tertiary = DarkLeafTertiary,
    onTertiary = DarkOnLeafTertiary,
    tertiaryContainer = DarkLeafContainer,
    onTertiaryContainer = DarkOnLeafContainer,
    background = DarkSoilBg,
    onBackground = DarkInk,
    surface = DarkSoilSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSoilSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = DarkSoilSurfaceVariant,
    error = AlertRed,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer
)

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = OnForestPrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = HarvestAmber,
    onSecondary = OnHarvestAmber,
    secondaryContainer = WheatGoldContainer,
    onSecondaryContainer = OnWheatGoldContainer,
    tertiary = KharifLeaf,
    onTertiary = OnKharifLeaf,
    tertiaryContainer = KharifTintContainer,
    onTertiaryContainer = OnKharifTintContainer,
    background = ParchmentBg,
    onBackground = InkCharcoal,
    surface = ParchmentSurface,
    onSurface = InkCharcoal,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = ParchmentSurfaceLow,
    outline = SoilOutline,
    outlineVariant = SoilOutlineVariant,
    error = AlertRed,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer
)

val KrishiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KrishiPlanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KrishiTypography,
        shapes = KrishiShapes,
        content = content
    )
}
