/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package me.kavishdevar.librepods.presentation.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val ColorScheme.sectionHeader: Color
    get() = onBackground.copy(alpha = 0.6f)

private val AppleDarkColorScheme = darkColorScheme(
    surfaceContainer = Color(0xFF000000), // for some reason background is not used as the background in gmail and settings app, but surfacecontainer, so using that
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceDim = Color(0x40888888),
    primary = Color(0xFF0091FF),
    secondaryContainer = Color(0xFF366AA8),
    onSecondaryContainer = Color(0xFF0091FF),
    onPrimary = Color(0xFFFFFFFF)
)

private val AppleLightColorScheme = lightColorScheme(
    surfaceContainer = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceDim = Color(0x40D9D9D9),
    secondaryContainer = Color(0xFF6BC0FF),
    onSecondaryContainer = Color(0xFF0088FF),
    primary = Color(0xFF0088FF),
    onPrimary = Color(0xFFFFFFFF)
)

/**
 * Accent colors from the system palette (Material You / One UI "Color palette", taken from the
 * wallpaper). On Android 14+ the dynamic color schemes of Compose are built from the
 * system_primary_* tokens, which some vendors (e.g. Samsung) don't derive from the wallpaper
 * palette, so the accent roles are taken directly from the system_accent1/2/3 tonal palettes.
 */
private fun ColorScheme.withSystemAccents(context: Context, darkTheme: Boolean, apple: Boolean): ColorScheme {
    fun c(id: Int) = Color(context.getColor(id))
    if (apple) {
        // Apple design: only the vivid accent changes, the neutral surfaces stay the same
        val accent = c(if (darkTheme) android.R.color.system_accent1_300 else android.R.color.system_accent1_600)
        return copy(
            primary = accent,
            onSecondaryContainer = accent,
            secondaryContainer = c(if (darkTheme) android.R.color.system_accent1_700 else android.R.color.system_accent1_200),
        )
    }
    return if (darkTheme) copy(
        primary = c(android.R.color.system_accent1_200),
        onPrimary = c(android.R.color.system_accent1_800),
        primaryContainer = c(android.R.color.system_accent1_700),
        onPrimaryContainer = c(android.R.color.system_accent1_100),
        inversePrimary = c(android.R.color.system_accent1_600),
        secondary = c(android.R.color.system_accent2_200),
        onSecondary = c(android.R.color.system_accent2_800),
        secondaryContainer = c(android.R.color.system_accent2_700),
        onSecondaryContainer = c(android.R.color.system_accent2_100),
        tertiary = c(android.R.color.system_accent3_200),
        onTertiary = c(android.R.color.system_accent3_800),
        tertiaryContainer = c(android.R.color.system_accent3_700),
        onTertiaryContainer = c(android.R.color.system_accent3_100),
        surfaceTint = c(android.R.color.system_accent1_200),
    ) else copy(
        primary = c(android.R.color.system_accent1_600),
        onPrimary = c(android.R.color.system_accent1_0),
        primaryContainer = c(android.R.color.system_accent1_100),
        onPrimaryContainer = c(android.R.color.system_accent1_900),
        inversePrimary = c(android.R.color.system_accent1_200),
        secondary = c(android.R.color.system_accent2_600),
        onSecondary = c(android.R.color.system_accent2_0),
        secondaryContainer = c(android.R.color.system_accent2_100),
        onSecondaryContainer = c(android.R.color.system_accent2_900),
        tertiary = c(android.R.color.system_accent3_600),
        onTertiary = c(android.R.color.system_accent3_0),
        tertiaryContainer = c(android.R.color.system_accent3_100),
        onTertiaryContainer = c(android.R.color.system_accent3_900),
        surfaceTint = c(android.R.color.system_accent1_600),
    )
}

@Composable
fun LibrePodsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    m3eEnabled: Boolean = false,
    useSystemColors: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseColorScheme = when {
        m3eEnabled -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> AppleDarkColorScheme
        else -> AppleLightColorScheme
    }
    val colorScheme = if (useSystemColors) {
        baseColorScheme.withSystemAccents(context, darkTheme, apple = !m3eEnabled)
    } else {
        baseColorScheme
    }

    CompositionLocalProvider(
        LocalDesignSystem provides
            if (m3eEnabled) DesignSystem.Material
            else DesignSystem.Apple
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = if (m3eEnabled) MaterialTypography else AppleTypography,
            content = content
        )
    }
}
