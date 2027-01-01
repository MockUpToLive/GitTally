package dev.gitally.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitally.app.R

/** Theme mode setting. */
enum class ThemeMode { System, Light, Dark }

/** GitTally's appearance settings, stored on the phone. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = true,
    val amoled: Boolean = false,
    val palette: ThemePalette = ThemePalette.BonkiGram,
    val contrast: Contrast = Contrast.Standard,
)

/** BonkiGram's shape scale (4 / 8 / 12 / 16 / 28 dp). */
val GitTallyShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/** Extra expressive corners used by cards and headers, from BonkiGram's shape scale. */
val ExtraLargeIncreasedShape = RoundedCornerShape(32.dp)
val ExtraExtraLargeShape = RoundedCornerShape(48.dp)
val FullShape = RoundedCornerShape(999.dp)

private val GoogleSansFlex =
    FontFamily(
        Font(R.font.google_sans_flex, FontWeight.Normal),
        Font(R.font.google_sans_flex, FontWeight.Medium),
        Font(R.font.google_sans_flex, FontWeight.SemiBold),
        Font(R.font.google_sans_flex, FontWeight.Bold),
        Font(R.font.google_sans_flex, FontWeight.ExtraBold),
    )

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    tracking: Float = 0f,
) = TextStyle(
    fontFamily = GoogleSansFlex,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = tracking.sp,
)

/** Material 3 type scale set in Google Sans Flex, as BonkiGram sets it. */
fun gitTallyTypography(): Typography =
    Typography(
        displayLarge = style(57, 64, FontWeight.Normal, -0.25f),
        displayMedium = style(45, 52, FontWeight.Normal),
        displaySmall = style(36, 44, FontWeight.Normal),
        headlineLarge = style(32, 40, FontWeight.Normal),
        headlineMedium = style(28, 36, FontWeight.Normal),
        headlineSmall = style(24, 32, FontWeight.Medium),
        titleLarge = style(22, 28, FontWeight.Medium),
        titleMedium = style(16, 24, FontWeight.SemiBold, 0.15f),
        titleSmall = style(14, 20, FontWeight.SemiBold, 0.1f),
        bodyLarge = style(16, 24, FontWeight.Normal, 0.15f),
        bodyMedium = style(14, 20, FontWeight.Normal, 0.25f),
        bodySmall = style(12, 16, FontWeight.Normal, 0.4f),
        labelLarge = style(14, 20, FontWeight.Medium, 0.1f),
        labelMedium = style(12, 16, FontWeight.Medium, 0.5f),
        labelSmall = style(11, 16, FontWeight.Medium, 0.5f),
    )

/** The BonkiGram palette scheme for [dark] and [contrast]. */
fun gitTallyColorScheme(
    dark: Boolean,
    palette: ThemePalette,
    contrast: Contrast,
): ColorScheme = paletteColorScheme(palette, dark, contrast)

/** AMOLED dark (reused from BonkiGram): true-black surfaces, one step down the container ladder. */
internal fun ColorScheme.withAmoledSurfaces(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = surfaceContainerLowest,
        surfaceContainer = surfaceContainerLow,
        surfaceContainerHigh = surfaceContainer,
        surfaceContainerHighest = surfaceContainerHigh,
    )

private val DefaultSpacing = BonkiGramSpacing()
private val DefaultSizes = BonkiGramSizes()

/** Root theme of GitTally, reusing BonkiGram's colors, type, shapes, spacing and sizes. */
@Composable
fun GitTallyTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit,
) {
    val dark =
        when (settings.themeMode) {
            ThemeMode.System -> isSystemInDarkTheme()
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
    val context = LocalContext.current
    val dynamic =
        remember(context, dark, settings.dynamicColor) {
            if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                null
            }
        }
    val base =
        remember(dark, settings.palette, settings.contrast) {
            gitTallyColorScheme(dark, settings.palette, settings.contrast)
        }
    val scheme = if (dark && settings.amoled) (dynamic ?: base).withAmoledSurfaces() else (dynamic ?: base)
    val typography = remember { gitTallyTypography() }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = GitTallyShapes,
    ) {
        CompositionLocalProvider(
            LocalBonkiGramSpacing provides DefaultSpacing,
            LocalBonkiGramSizes provides DefaultSizes,
            content = content,
        )
    }
}
