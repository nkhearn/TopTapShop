package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.StoreThemePreset

@Immutable
data class ShopExtraColors(
    val payCta: Color,
    val onPayCta: Color,
    val lcdSurface: Color,
    val lcdText: Color,
    val lcdSubtext: Color,
    val receiptPaper: Color,
    val success: Color,
    val successContainer: Color
)

private val DefaultLightExtras = ShopExtraColors(
    payCta = PayAmber,
    onPayCta = OnPayAmber,
    lcdSurface = LcdBackgroundLight,
    lcdText = LcdTextLight,
    lcdSubtext = LcdSubtextLight,
    receiptPaper = ReceiptPaperLight,
    success = SuccessGreen,
    successContainer = SuccessGreenContainer
)

private val DefaultDarkExtras = ShopExtraColors(
    payCta = PayAmberDark,
    onPayCta = OnPayAmberDark,
    lcdSurface = Color(0xFF07120F),
    lcdText = Color(0xFF7FFFD4),
    lcdSubtext = Color(0xFF8FBDB0),
    receiptPaper = ReceiptPaperDark,
    success = SuccessGreenDark,
    successContainer = Color(0xFF143C22)
)

val LocalShopExtraColors = staticCompositionLocalOf { DefaultLightExtras }

private val EmeraldLight = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = EmeraldSecondary,
    onSecondary = Color.White,
    tertiary = PayAmber,
    onTertiary = OnPayAmber,
    background = EmeraldBgLight,
    onBackground = EmeraldInkLight,
    surface = ReceiptPaperLight,
    onSurface = EmeraldInkLight,
    surfaceVariant = EmeraldSurfaceVariantLight,
    onSurfaceVariant = EmeraldInkMutedLight,
    error = SignalCrimson,
    onError = OnSignalCrimson,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFBBD0C9),
    outlineVariant = Color(0xFFD9E6E1)
)

private val EmeraldDark = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = EmeraldPrimaryContainer,
    secondary = Color(0xFF9AC9B8),
    onSecondary = Color(0xFF0D372B),
    tertiary = PayAmberDark,
    onTertiary = OnPayAmberDark,
    background = EmeraldBgDark,
    onBackground = EmeraldInkDark,
    surface = ReceiptPaperDark,
    onSurface = EmeraldInkDark,
    surfaceVariant = EmeraldSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFABC4BC),
    error = SignalCrimsonDark,
    onError = Color(0xFF490006),
    errorContainer = SignalCrimsonContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF3E5750),
    outlineVariant = Color(0xFF283A35)
)

private val BerryLight = lightColorScheme(
    primary = BerryPrimary,
    onPrimary = Color.White,
    primaryContainer = BerryPrimaryContainer,
    onPrimaryContainer = BerryOnPrimaryContainer,
    secondary = BerrySecondary,
    onSecondary = Color.White,
    tertiary = PayAmber,
    onTertiary = OnPayAmber,
    background = BerryBgLight,
    onBackground = BerryInkLight,
    surface = ReceiptPaperLight,
    onSurface = BerryInkLight,
    surfaceVariant = BerrySurfaceVariantLight,
    onSurfaceVariant = Color(0xFF6B4B55),
    error = SignalCrimson,
    onError = OnSignalCrimson,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFDCC0C8),
    outlineVariant = Color(0xFFECDAE0)
)

private val BerryDark = darkColorScheme(
    primary = BerryPrimaryDark,
    onPrimary = BerryOnPrimaryDark,
    primaryContainer = BerryPrimaryContainerDark,
    onPrimaryContainer = BerryPrimaryContainer,
    secondary = Color(0xFFE0B8C3),
    onSecondary = Color(0xFF4A1A28),
    tertiary = PayAmberDark,
    onTertiary = OnPayAmberDark,
    background = BerryBgDark,
    onBackground = BerryInkDark,
    surface = Color(0xFF24181B),
    onSurface = BerryInkDark,
    surfaceVariant = BerrySurfaceVariantDark,
    onSurfaceVariant = Color(0xFFD6B4BD),
    error = SignalCrimsonDark,
    onError = Color(0xFF490006),
    errorContainer = SignalCrimsonContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF5B3F47),
    outlineVariant = Color(0xFF3D2A30)
)

private val CitrusLight = lightColorScheme(
    primary = CitrusPrimary,
    onPrimary = Color.White,
    primaryContainer = CitrusPrimaryContainer,
    onPrimaryContainer = CitrusOnPrimaryContainer,
    secondary = CitrusSecondary,
    onSecondary = Color.White,
    tertiary = EmeraldPrimary,
    onTertiary = Color.White,
    background = CitrusBgLight,
    onBackground = CitrusInkLight,
    surface = ReceiptPaperLight,
    onSurface = CitrusInkLight,
    surfaceVariant = CitrusSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF6E5740),
    error = SignalCrimson,
    onError = OnSignalCrimson,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFDCC9B0),
    outlineVariant = Color(0xFFEDE0CE)
)

private val CitrusDark = darkColorScheme(
    primary = CitrusPrimaryDark,
    onPrimary = CitrusOnPrimaryDark,
    primaryContainer = CitrusPrimaryContainerDark,
    onPrimaryContainer = CitrusPrimaryContainer,
    secondary = Color(0xFFE3C8A0),
    onSecondary = Color(0xFF423117),
    tertiary = EmeraldPrimaryDark,
    onTertiary = EmeraldOnPrimaryDark,
    background = CitrusBgDark,
    onBackground = CitrusInkDark,
    surface = Color(0xFF241D15),
    onSurface = CitrusInkDark,
    surfaceVariant = CitrusSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFD7C2AA),
    error = SignalCrimsonDark,
    onError = Color(0xFF490006),
    errorContainer = SignalCrimsonContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF5A4834),
    outlineVariant = Color(0xFF3E3021)
)

private val OceanLight = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = OceanPrimaryContainer,
    onPrimaryContainer = OceanOnPrimaryContainer,
    secondary = OceanSecondary,
    onSecondary = Color.White,
    tertiary = PayAmber,
    onTertiary = OnPayAmber,
    background = OceanBgLight,
    onBackground = OceanInkLight,
    surface = ReceiptPaperLight,
    onSurface = OceanInkLight,
    surfaceVariant = OceanSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF476072),
    error = SignalCrimson,
    onError = OnSignalCrimson,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFFBACFDA),
    outlineVariant = Color(0xFFD9E6EE)
)

private val OceanDark = darkColorScheme(
    primary = OceanPrimaryDark,
    onPrimary = OceanOnPrimaryDark,
    primaryContainer = OceanPrimaryContainerDark,
    onPrimaryContainer = OceanPrimaryContainer,
    secondary = Color(0xFFACC9DD),
    onSecondary = Color(0xFF14354B),
    tertiary = PayAmberDark,
    onTertiary = OnPayAmberDark,
    background = OceanBgDark,
    onBackground = OceanInkDark,
    surface = Color(0xFF17222B),
    onSurface = OceanInkDark,
    surfaceVariant = OceanSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFAEC5D6),
    error = SignalCrimsonDark,
    onError = Color(0xFF490006),
    errorContainer = SignalCrimsonContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF3A5264),
    outlineVariant = Color(0xFF263642)
)

private val ShopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TopTapShopTheme(
    preset: StoreThemePreset = StoreThemePreset.EMERALD,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme: ColorScheme = when (preset) {
        StoreThemePreset.EMERALD -> if (darkTheme) EmeraldDark else EmeraldLight
        StoreThemePreset.BERRY -> if (darkTheme) BerryDark else BerryLight
        StoreThemePreset.CITRUS -> if (darkTheme) CitrusDark else CitrusLight
        StoreThemePreset.OCEAN -> if (darkTheme) OceanDark else OceanLight
    }

    val extras = if (darkTheme) {
        DefaultDarkExtras.copy(
            receiptPaper = colorScheme.surface,
            lcdSurface = when (preset) {
                StoreThemePreset.EMERALD -> Color(0xFF07120F)
                StoreThemePreset.BERRY -> Color(0xFF1B0A10)
                StoreThemePreset.CITRUS -> Color(0xFF1B1006)
                StoreThemePreset.OCEAN -> Color(0xFF07131D)
            }
        )
    } else {
        DefaultLightExtras.copy(
            payCta = if (preset == StoreThemePreset.CITRUS) EmeraldPrimary else PayAmber,
            lcdSurface = when (preset) {
                StoreThemePreset.EMERALD -> LcdBackgroundLight
                StoreThemePreset.BERRY -> Color(0xFF260D15)
                StoreThemePreset.CITRUS -> Color(0xFF261708)
                StoreThemePreset.OCEAN -> Color(0xFF0B1E2C)
            }
        )
    }

    CompositionLocalProvider(LocalShopExtraColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ShopShapes,
            content = content
        )
    }
}

object ShopTheme {
    val extras: ShopExtraColors
        @Composable get() = LocalShopExtraColors.current
}
