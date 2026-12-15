package io.github.akrishna87.radio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Vaanalai's colours: calm neutral greys with one accent, the signature pink. Colour comes mostly
 * from the stations' own logos and song covers, not from the app.
 */
object Brand {
    val Background = Color(0xFF0E0E11)
    val Surface = Color(0xFF17171B)
    val Surface2 = Color(0xFF212126)
    val Outline = Color(0xFF2C2C32)
    val Text = Color(0xFFF4F4F5)
    val SubText = Color(0xFFA1A1AA)
    val Faint = Color(0xFF71717A)

    val Pink = Color(0xFFFF4F9A)
    private val PinkDeep = Color(0xFFE0367F)
    // The old neon colours, now all the one accent, so every highlight matches.
    val Violet = PinkDeep
    val Cyan = Color(0xFFFF8FC0)
    val Lime = Pink

    val Gradient = Brush.linearGradient(listOf(Pink, PinkDeep))
    val HorizontalGradient = Brush.horizontalGradient(listOf(Pink, PinkDeep))

    /** Muted tints for the genre tiles: a hint of colour fading into the surface. */
    val TilePalettes = listOf(
        Color(0xFF4A2A3B) to Surface2,
        Color(0xFF2A3550) to Surface2,
        Color(0xFF233F3D) to Surface2,
        Color(0xFF4A3A26) to Surface2,
        Color(0xFF3A2D4C) to Surface2,
        Color(0xFF2F3D2A) to Surface2,
        Color(0xFF4A2C2C) to Surface2,
        Color(0xFF26384A) to Surface2,
    )
}

private val Colors = darkColorScheme(
    primary = Brand.Pink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A1E2C),
    onPrimaryContainer = Color(0xFFFFD6E7),
    secondary = Brand.Cyan,
    onSecondary = Color(0xFF002A33),
    secondaryContainer = Brand.Surface2,
    onSecondaryContainer = Brand.Text,
    tertiary = Brand.Lime,
    onTertiary = Color.Black,
    background = Brand.Background,
    onBackground = Brand.Text,
    surface = Brand.Background,
    onSurface = Brand.Text,
    surfaceVariant = Brand.Surface2,
    onSurfaceVariant = Brand.SubText,
    surfaceContainerLowest = Color(0xFF09090B),
    surfaceContainerLow = Brand.Surface,
    surfaceContainer = Brand.Surface,
    surfaceContainerHigh = Brand.Surface2,
    surfaceContainerHighest = Color(0xFF2A2A30),
    outline = Brand.Outline,
    outlineVariant = Color(0xFF232328),
    error = Color(0xFFFF7A8A),
)

private val Base = Typography()

private val Type = Typography(
    displaySmall = Base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontWeight = FontWeight.Medium),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

/** The wordmark: plain and confident. */
val WordmarkStyle = TextStyle(
    color = Brand.Text,
    fontSize = 32.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.8).sp,
)

/** Always dark, like most music apps: it's easy on the eyes and lets the artwork stand out. */
@Composable
fun RadioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
