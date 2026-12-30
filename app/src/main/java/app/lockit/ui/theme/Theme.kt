package app.lockit.ui.theme

import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/** Uses the Pixel's own Google Sans faces when the phone has them, Roboto otherwise. */
private object PixelFonts {
    private fun find(names: List<String>, weight: Int): FontFamily? {
        for (name in names) {
            val base = Typeface.create(name, Typeface.NORMAL)
            if (base != Typeface.DEFAULT) return FontFamily(Typeface.create(base, weight, false))
        }
        return null
    }

    private val display = listOf("google-sans-flex", "google-sans")
    private val text = listOf("google-sans-flex", "google-sans-text", "google-sans")

    val display400 = find(display, 400)
    val display500 = find(display, 500)
    val text400 = find(text, 400)
    val text500 = find(text, 500)
}

private fun TextStyle.with(family: FontFamily?) = if (family == null) this else copy(fontFamily = family)

private val LockitTypography: Typography = Typography().let { t ->
    with(PixelFonts) {
        t.copy(
            displayLarge = t.displayLarge.with(display400),
            displayMedium = t.displayMedium.with(display400),
            displaySmall = t.displaySmall.with(display400),
            headlineLarge = t.headlineLarge.with(display400),
            headlineMedium = t.headlineMedium.with(display400),
            headlineSmall = t.headlineSmall.with(display400),
            titleLarge = t.titleLarge.with(display400),
            titleMedium = t.titleMedium.with(text500),
            titleSmall = t.titleSmall.with(text500),
            bodyLarge = t.bodyLarge.with(text400),
            bodyMedium = t.bodyMedium.with(text400),
            bodySmall = t.bodySmall.with(text400),
            labelLarge = t.labelLarge.with(text500),
            labelMedium = t.labelMedium.with(text500),
            labelSmall = t.labelSmall.with(text500),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LockitTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = LockitTypography,
        content = content,
    )
}

/** Pixel settings look: grouped cards sitting on a tinted page. */
object PixelSurfaces {
    val page: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer

    val card: Color
        @Composable get() =
            if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceContainerHighest
            else MaterialTheme.colorScheme.surfaceBright
}
