package com.teledrive.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class ThemePreset(
    val id: String,
    val name: String,
    val swatch: Color,
    val light: ColorScheme,
    val dark: ColorScheme
)

val THEME_PRESETS = listOf(
    ThemePreset(
        id = "amethyst",
        name = "Ultra Minimal",
        swatch = Color(0xFF18181B),
        light = lightColorScheme(
            primary = Color(0xFF18181B), onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE8E8EE), onPrimaryContainer = Color(0xFF09090B),
            background = Color(0xFFFAFAFA), onBackground = Color(0xFF09090B),
            surface = Color(0xFFFFFFFF), onSurface = Color(0xFF09090B),
            surfaceVariant = Color(0xFFF2F2F5), onSurfaceVariant = Color(0xFF71717A),
            outline = Color(0xFFE4E4E9), error = Color(0xFFDC2626)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFFAFAFA), onPrimary = Color(0xFF09090B),
            primaryContainer = Color(0xFF27272E), onPrimaryContainer = Color(0xFFFAFAFA),
            background = Color(0xFF09090B), onBackground = Color(0xFFFAFAFA),
            surface = Color(0xFF111114), onSurface = Color(0xFFFAFAFA),
            surfaceVariant = Color(0xFF18181C), onSurfaceVariant = Color(0xFF8A8A93),
            outline = Color(0xFF242429), error = Color(0xFFF87171)
        )
    ),
    ThemePreset(
        id = "emerald",
        name = "Emerald Sage",
        swatch = Color(0xFF059669),
        light = lightColorScheme(
            primary = Color(0xFF059669), onPrimary = Color.White,
            primaryContainer = Color(0xFFD1FAE5), onPrimaryContainer = Color(0xFF064E3B),
            background = Color(0xFFF8FAFC), onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9), onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFE2E8F0), error = Color(0xFFDC2626)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF10B981), onPrimary = Color.White,
            primaryContainer = Color(0xFF064E3B), onPrimaryContainer = Color(0xFFA7F3D0),
            background = Color(0xFF0A0F0E), onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF111918), onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF182422), onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF1E2C29), error = Color(0xFFF87171)
        )
    ),
    ThemePreset(
        id = "cobalt",
        name = "Cobalt Sapphire",
        swatch = Color(0xFF2563EB),
        light = lightColorScheme(
            primary = Color(0xFF2563EB), onPrimary = Color.White,
            primaryContainer = Color(0xFFDBEAFE), onPrimaryContainer = Color(0xFF1E3A8A),
            background = Color(0xFFF8FAFC), onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9), onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFE2E8F0), error = Color(0xFFDC2626)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF3B82F6), onPrimary = Color.White,
            primaryContainer = Color(0xFF1E3A8A), onPrimaryContainer = Color(0xFFBFDBFE),
            background = Color(0xFF0A0E14), onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF111722), onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF192233), onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF1D2638), error = Color(0xFFF87171)
        )
    ),
    ThemePreset(
        id = "coral",
        name = "Sunset Coral",
        swatch = Color(0xFFEA580C),
        light = lightColorScheme(
            primary = Color(0xFFEA580C), onPrimary = Color.White,
            primaryContainer = Color(0xFFFFEDD5), onPrimaryContainer = Color(0xFF7C2D12),
            background = Color(0xFFFFFBF7), onBackground = Color(0xFF1F1A17),
            surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1F1A17),
            surfaceVariant = Color(0xFFFAF2EB), onSurfaceVariant = Color(0xFF5C524B),
            outline = Color(0xFFF2E8DF), error = Color(0xFFDC2626)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFFB923C), onPrimary = Color(0xFF1F1A17),
            primaryContainer = Color(0xFF431407), onPrimaryContainer = Color(0xFFFED7AA),
            background = Color(0xFF120E0D), onBackground = Color(0xFFFAF6F3),
            surface = Color(0xFF1C1614), onSurface = Color(0xFFFAF6F3),
            surfaceVariant = Color(0xFF261D1A), onSurfaceVariant = Color(0xFFA89B94),
            outline = Color(0xFF2E2320), error = Color(0xFFF87171)
        )
    ),
    ThemePreset(
        id = "berry",
        name = "Flamingo Berry",
        swatch = Color(0xFFE11D48),
        light = lightColorScheme(
            primary = Color(0xFFE11D48), onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE4E6), onPrimaryContainer = Color(0xFF881337),
            background = Color(0xFFFFF9FA), onBackground = Color(0xFF1F1418),
            surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1F1418),
            surfaceVariant = Color(0xFFFAEDF0), onSurfaceVariant = Color(0xFF5E4950),
            outline = Color(0xFFF2E2E6), error = Color(0xFFDC2626)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFFB7185), onPrimary = Color(0xFF1F1418),
            primaryContainer = Color(0xFF4C0519), onPrimaryContainer = Color(0xFFFECDD3),
            background = Color(0xFF130B0E), onBackground = Color(0xFFFAF4F6),
            surface = Color(0xFF1D1216), onSurface = Color(0xFFFAF4F6),
            surfaceVariant = Color(0xFF27171D), onSurfaceVariant = Color(0xFFAA959D),
            outline = Color(0xFF301E25), error = Color(0xFFF87171)
        )
    ),
    ThemePreset(
        id = "olive",
        name = "Muji Olive",
        swatch = Color(0xFF4D7C0F),
        light = lightColorScheme(
            primary = Color(0xFF4D7C0F), onPrimary = Color.White,
            primaryContainer = Color(0xFFECFCCB), onPrimaryContainer = Color(0xFF365314),
            background = Color(0xFFF7F5F0), onBackground = Color(0xFF1C1B18),
            surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1C1B18),
            surfaceVariant = Color(0xFFEFECE4), onSurfaceVariant = Color(0xFF5C594F),
            outline = Color(0xFFE5E1D8), error = Color(0xFFDC2626)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF84CC16), onPrimary = Color(0xFF131310),
            primaryContainer = Color(0xFF1A2E05), onPrimaryContainer = Color(0xFFD9F99D),
            background = Color(0xFF131310), onBackground = Color(0xFFF5F4EF),
            surface = Color(0xFF1C1C18), onSurface = Color(0xFFF5F4EF),
            surfaceVariant = Color(0xFF25251F), onSurfaceVariant = Color(0xFFA8A69B),
            outline = Color(0xFF2C2C25), error = Color(0xFFF87171)
        )
    )
)

private val CompactTypography = Typography(
    headlineSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 14.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    bodySmall = TextStyle(fontSize = 11.5.sp),
    labelLarge = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.5.sp)
)

@Composable
fun TeleDriveTheme(
    darkTheme: Boolean,
    presetId: String = "amethyst",
    content: @Composable () -> Unit
) {
    val preset = THEME_PRESETS.firstOrNull { it.id == presetId } ?: THEME_PRESETS.first()
    MaterialTheme(
        colorScheme = if (darkTheme) preset.dark else preset.light,
        typography = CompactTypography,
        content = content
    )
}
