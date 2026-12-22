package com.family.recipefinder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.family.recipefinder.R

@Immutable
data class AppColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val hint: Color,
    val header: Color,
    val headerButton: Color,
    val onHeader: Color,
    /** Green used for links, outlines and good news on the page background. */
    val green: Color,
    val greenButton: Color,
    val saffron: Color,
    val paleGreen: Color,
    val peach: Color,
    /** Text on saffron, pale green and peach. */
    val onBand: Color,
    val terracottaButton: Color,
    /** Terracotta for words and numbers. */
    val terracotta: Color,
    val outline: Color,
    val badge: Color,
    val onBadge: Color,
    val isDark: Boolean,
) {
    val bands: List<Color> get() = listOf(saffron, paleGreen, peach)
}

private val Light = AppColors(
    background = Color(0xFFFFF8EC),
    card = Color.White,
    text = Color(0xFF2B2118),
    hint = Color(0xFF757575),
    header = Color(0xFF1F5C3F),
    headerButton = Color(0xFF317452),
    onHeader = Color.White,
    green = Color(0xFF1F5C3F),
    greenButton = Color(0xFF1F5C3F),
    saffron = Color(0xFFF4A62A),
    paleGreen = Color(0xFFCFE3C6),
    peach = Color(0xFFF6C4AE),
    onBand = Color(0xFF2B2118),
    terracottaButton = Color(0xFFB8441F),
    terracotta = Color(0xFFA33A19),
    outline = Color(0xFFCDCBB9),
    badge = Color(0xFF2B2118),
    onBadge = Color(0xFFFFF8EC),
    isDark = false,
)

private val Dark = AppColors(
    background = Color(0xFF1A1510),
    card = Color(0xFF2B231B),
    text = Color(0xFFF5EADB),
    hint = Color(0xFFB0A494),
    header = Color(0xFF184A33),
    headerButton = Color(0xFF2B6547),
    onHeader = Color(0xFFFFF8EC),
    green = Color(0xFF93D1AC),
    greenButton = Color(0xFF26704C),
    saffron = Color(0xFFE59C2B),
    paleGreen = Color(0xFFA9C5A0),
    peach = Color(0xFFDFA68F),
    onBand = Color(0xFF2B2118),
    terracottaButton = Color(0xFFBC4A25),
    terracotta = Color(0xFFF2997A),
    outline = Color(0xFF5A4D3F),
    badge = Color(0xFFF5EADB),
    onBadge = Color(0xFF2B2118),
    isDark = true,
)

private val LocalAppColors = staticCompositionLocalOf { Light }

val Fraunces = FontFamily(
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_bold, FontWeight.Bold),
)
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

object AppType {
    val recipeTitle = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 42.sp)
    val screenTitle = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 37.sp)
    val cardTitle = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 30.sp)
    val button = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp)
    val section = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp)
    val bodyBold = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp)
    val body = TextStyle(fontFamily = Nunito, fontSize = 16.sp, lineHeight = 22.sp)
    val step = TextStyle(fontFamily = Nunito, fontSize = 16.sp, lineHeight = 23.sp)
    val chip = TextStyle(fontFamily = Nunito, fontSize = 15.sp, lineHeight = 20.sp)
    val small = TextStyle(fontFamily = Nunito, fontSize = 14.sp, lineHeight = 20.sp)
    val badge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp)
}

object AppTheme {
    val colors: AppColors
        @Composable get() = LocalAppColors.current
}

@Composable
fun RecipeFinderTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) Dark else Light
    val base = if (dark) darkColorScheme() else lightColorScheme()
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = base.copy(
                primary = colors.green,
                background = colors.background,
                onBackground = colors.text,
                surface = colors.background,
                onSurface = colors.text,
                surfaceContainer = colors.card,
                surfaceContainerLow = colors.background,
                onSurfaceVariant = colors.hint,
                outline = colors.outline,
            ),
            typography = Typography(bodyLarge = AppType.body, bodyMedium = AppType.small, labelLarge = AppType.bodyBold),
            content = content,
        )
    }
}
