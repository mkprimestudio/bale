package app.bale.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// One family look: warm paper, ink text, one accent per app, generous type.
// Every app in the series ships this file with its own accent and package.

object Family {
    val Paper = Color(0xFFF8F4EC)
    val Surface = Color(0xFFFFFDF9)
    val Ink = Color(0xFF14191E)
    val Muted = Color(0xFF6A6F76)
    val Line = Color(0xFFE5DED1)
    val NightPaper = Color(0xFF12161A)
    val NightSurface = Color(0xFF1B2126)
    val NightInk = Color(0xFFF3EFE6)
    val NightMuted = Color(0xFF9BA1A8)
    val NightLine = Color(0xFF2C343B)
}

fun familyTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            lineHeight = 48.sp,
            letterSpacing = (-1.2).sp
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.5).sp
        ),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium, fontSize = 16.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 1.2.sp
        )
    )
}

@Composable
fun FamilyTheme(
    accent: Color,
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0B1013),
            background = Family.NightPaper,
            onBackground = Family.NightInk,
            surface = Family.NightSurface,
            onSurface = Family.NightInk,
            surfaceVariant = Family.NightSurface,
            onSurfaceVariant = Family.NightMuted,
            outline = Family.NightLine
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            background = Family.Paper,
            onBackground = Family.Ink,
            surface = Family.Surface,
            onSurface = Family.Ink,
            surfaceVariant = Family.Surface,
            onSurfaceVariant = Family.Muted,
            outline = Family.Line
        )
    }
    MaterialTheme(
        colorScheme = colors,
        typography = familyTypography(),
        shapes = MaterialTheme.shapes.copy(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp)
        ),
        content = content
    )
}
