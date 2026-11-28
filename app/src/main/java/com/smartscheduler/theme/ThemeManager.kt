package com.smartscheduler.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ThemeManager {

    /**
     * Holds colors extracted from a user-selected image, mapped to
     * Material 3 color-scheme roles.
     */
    data class ExtractedColors(
        val primary: Color,
        val onPrimary: Color,
        val primaryContainer: Color,
        val secondary: Color,
        val tertiary: Color,
        val background: Color,
        val surface: Color
    )

    /**
     * Extracts a [ExtractedColors] palette from the image at [imageUri].
     *
     * Uses [Palette] to pull vibrant/muted swatches and maps them to
     * Material colour roles. Returns `null` if the image cannot be decoded
     * or no usable swatches are found.
     */
    suspend fun extractColorsFromImage(
        context: Context,
        imageUri: Uri
    ): ExtractedColors? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext null

            val bitmap = inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val palette = Palette.from(bitmap).generate()

            val vibrant = palette.vibrantSwatch
            val darkVibrant = palette.darkVibrantSwatch
            val lightVibrant = palette.lightVibrantSwatch
            val muted = palette.mutedSwatch
            val darkMuted = palette.darkMutedSwatch

            // We need at least one usable swatch to build a theme.
            val primarySwatch = vibrant ?: muted ?: return@withContext null

            val primaryColor = Color(primarySwatch.rgb)
            val onPrimaryColor = Color(primarySwatch.titleTextColor)
            val primaryContainerColor = lightVibrant?.let { Color(it.rgb) }
                ?: primaryColor.copy(alpha = 0.3f)
            val secondaryColor = muted?.let { Color(it.rgb) }
                ?: primaryColor.copy(alpha = 0.7f)
            val tertiaryColor = darkVibrant?.let { Color(it.rgb) }
                ?: secondaryColor.copy(alpha = 0.8f)
            val backgroundColor = darkMuted?.let { Color(it.rgb) }
                ?: Color(0xFF121212)
            val surfaceColor = darkMuted?.let { Color(it.rgb).copy(alpha = 0.95f) }
                ?: Color(0xFF1E1E1E)

            ExtractedColors(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                primaryContainer = primaryContainerColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                background = backgroundColor,
                surface = surfaceColor
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
