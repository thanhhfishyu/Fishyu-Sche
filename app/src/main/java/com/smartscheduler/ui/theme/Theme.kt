package com.smartscheduler.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.smartscheduler.theme.ThemeManager.ExtractedColors

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    inversePrimary = InversePrimaryLight,
    surfaceTint = SurfaceTintLight,
    scrim = ScrimLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceDark,
    inversePrimary = InversePrimaryDark,
    surfaceTint = SurfaceTintDark,
    scrim = ScrimDark
)

@Composable
fun SmartSchedulerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    customColors: ExtractedColors? = null,
    accent: androidx.compose.ui.graphics.Color? = null,
    imageAsBackground: Boolean = true,
    content: @Composable () -> Unit
) {
    val base = when {
        customColors != null && imageAsBackground -> imageColorScheme(customColors)
        customColors != null -> if (customColors.isDark) DarkColorScheme else LightColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    // Màu nhấn: chọn tay > lấy từ ảnh (khi ảnh chỉ ở header) > màu của bảng màu.
    val pick = accent ?: if (customColors != null && !imageAsBackground) customColors.primary else null
    val colorScheme = if (pick != null) withAccent(base, pick) else base
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

/** Ảnh đang dùng làm theme (null nếu không dùng). Các màn hình dùng để vẽ ảnh làm nền / header. */
val LocalThemeImage = androidx.compose.runtime.staticCompositionLocalOf<android.net.Uri?> { null }

private fun mix(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color, t: Float) =
    androidx.compose.ui.graphics.lerp(a, b, t)

private fun onColor(c: androidx.compose.ui.graphics.Color) =
    if (c.luminance() > 0.5f) androidx.compose.ui.graphics.Color(0xFF0B1D2E) else androidx.compose.ui.graphics.Color.White

/**
 * Bảng màu cho theme từ ảnh: lấy màu nhấn từ ảnh, nền trong suốt để thấy ảnh phía sau,
 * thẻ và thanh điều hướng mờ một phần để chữ vẫn rõ.
 */
private fun imageColorScheme(c: ExtractedColors): androidx.compose.material3.ColorScheme {
    val base = if (c.isDark) DarkColorScheme else LightColorScheme
    val glass = if (c.isDark) androidx.compose.ui.graphics.Color(0xFF0A1628) else androidx.compose.ui.graphics.Color(0xFFF7FBFD)
    val primary = if (c.isDark) mix(c.primary, androidx.compose.ui.graphics.Color.White, 0.25f) else mix(c.primary, androidx.compose.ui.graphics.Color.Black, 0.15f)
    val container = mix(c.primary, glass, 0.65f)
    val secondary = mix(c.secondary, primary, 0.3f)
    val tertiary = c.tertiary
    return base.copy(
        primary = primary, onPrimary = onColor(primary),
        primaryContainer = container, onPrimaryContainer = onColor(container),
        secondary = secondary, onSecondary = onColor(secondary),
        secondaryContainer = mix(secondary, glass, 0.7f), onSecondaryContainer = onColor(mix(secondary, glass, 0.7f)),
        tertiary = tertiary, onTertiary = onColor(tertiary),
        tertiaryContainer = mix(tertiary, glass, 0.7f), onTertiaryContainer = onColor(mix(tertiary, glass, 0.7f)),
        background = androidx.compose.ui.graphics.Color.Transparent,
        surface = glass.copy(alpha = 0.80f),
        surfaceVariant = mix(c.primary, glass, 0.85f).copy(alpha = 0.85f),
        surfaceTint = primary,
        surfaceContainer = glass.copy(alpha = 0.85f),
        surfaceContainerLow = glass.copy(alpha = 0.78f),
        surfaceContainerHigh = glass.copy(alpha = 0.88f),
        outline = mix(primary, glass, 0.4f)
    )
}

/** Thay màu nhấn của một bảng màu, giữ nguyên nền và chữ. */
private fun withAccent(
    base: androidx.compose.material3.ColorScheme,
    accent: androidx.compose.ui.graphics.Color
): androidx.compose.material3.ColorScheme {
    val dark = base.surface.luminance() < 0.5f
    val glass = if (dark) androidx.compose.ui.graphics.Color(0xFF0A1628) else androidx.compose.ui.graphics.Color(0xFFF7FBFD)
    val primary = if (dark) mix(accent, androidx.compose.ui.graphics.Color.White, 0.15f) else accent
    val container = mix(accent, glass, 0.65f)
    return base.copy(
        primary = primary, onPrimary = onColor(primary),
        primaryContainer = container, onPrimaryContainer = onColor(container),
        secondaryContainer = mix(accent, glass, 0.75f), onSecondaryContainer = onColor(mix(accent, glass, 0.75f)),
        surfaceTint = primary, inversePrimary = mix(accent, glass, 0.4f)
    )
}
