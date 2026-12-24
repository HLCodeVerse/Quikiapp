package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.Vertical

/**
 * 8dp spacing grid & shape tokens defined once for the entire app.
 */
object QuickiSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val screenHorizontal = 16.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val buttonHeight = 52.dp
}

object QuickiRadius {
    val card = 18.dp
    val image = 14.dp
    val input = 14.dp
    val sheetTop = 28.dp
    val pill = 50
}

@Immutable
data class QuickiAccentPalette(
    val vertical: Vertical = Vertical.FOOD,
    val primary: Color = FoodPrimary,
    val tint: Color = FoodTint,
    val dark: Color = FoodDark,
    val gradientStart: Color = FoodGradientStart,
    val gradientEnd: Color = FoodGradientEnd,
    val foodPrimary: Color = FoodPrimary,
    val foodTint: Color = FoodTint,
    val groceryPrimary: Color = GroceryPrimary,
    val groceryTint: Color = GroceryTint,
    val servicesPrimary: Color = ServicesPrimary,
    val servicesTint: Color = ServicesTint,
    val ratingGreen: Color = SuccessGreen,
    val success: Color = SuccessGreen,
    val danger: Color = DangerRed,
    val onPrimary: Color = Color.White,
    val offer: Color = DealAmber,
    val offerTint: Color = DealAmberTint,
    val offerText: Color = DealAmberText,
    val textPrimary: Color = TextPrimary,
    val textMuted: Color = TextMuted,
    val card: Color = CardWhite,
    val surfaceSoft: Color = SurfaceSoft,
    val background: Color = BackgroundLight,
    val border: Color = DividerColor,
    val divider: Color = DividerColor,
    val error: Color = DangerRed,
    val shadowColor: Color = SoftShadowColor
) {
    val primaryGradient: Brush
        get() = Brush.horizontalGradient(listOf(gradientStart, gradientEnd))
}

val LocalQuickiAccent = staticCompositionLocalOf { QuickiAccentPalette() }

val QuickiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QuickiTheme(
    vertical: Vertical = Vertical.FOOD,
    useLightStatusBarIcons: Boolean = false,
    content: @Composable () -> Unit
) {
    val targetPrimary = when (vertical) {
        Vertical.FOOD -> FoodPrimary
        Vertical.GROCERY -> GroceryPrimary
        Vertical.SERVICES -> ServicesPrimary
    }
    val targetTint = when (vertical) {
        Vertical.FOOD -> FoodTint
        Vertical.GROCERY -> GroceryTint
        Vertical.SERVICES -> ServicesTint
    }
    val targetDark = when (vertical) {
        Vertical.FOOD -> FoodDark
        Vertical.GROCERY -> GroceryDark
        Vertical.SERVICES -> ServicesDark
    }
    val targetGradStart = when (vertical) {
        Vertical.FOOD -> FoodGradientStart
        Vertical.GROCERY -> Color(0xFF19A957)
        Vertical.SERVICES -> Color(0xFF6366F1)
    }
    val targetGradEnd = when (vertical) {
        Vertical.FOOD -> FoodGradientEnd
        Vertical.GROCERY -> GroceryDark
        Vertical.SERVICES -> ServicesDark
    }

    val animSpec = tween<Color>(durationMillis = 200)
    val animatedPrimary by animateColorAsState(targetPrimary, animSpec, label = "quicki_primary")
    val animatedTint by animateColorAsState(targetTint, animSpec, label = "quicki_tint")
    val animatedDark by animateColorAsState(targetDark, animSpec, label = "quicki_dark")
    val animatedGradStart by animateColorAsState(targetGradStart, animSpec, label = "quicki_grad_start")
    val animatedGradEnd by animateColorAsState(targetGradEnd, animSpec, label = "quicki_grad_end")

    val colorScheme = lightColorScheme(
        primary = animatedPrimary,
        onPrimary = Color.White,
        primaryContainer = animatedTint,
        onPrimaryContainer = animatedDark,
        secondary = GroceryPrimary,
        onSecondary = Color.White,
        secondaryContainer = GroceryTint,
        onSecondaryContainer = GroceryDark,
        tertiary = ServicesPrimary,
        onTertiary = Color.White,
        tertiaryContainer = ServicesTint,
        onTertiaryContainer = ServicesDark,
        background = BackgroundLight,
        onBackground = TextPrimary,
        surface = CardWhite,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceSoft,
        onSurfaceVariant = TextMuted,
        outline = DividerColor,
        outlineVariant = DividerColor,
        error = DangerRed,
        onError = Color.White,
        errorContainer = ErrorTint,
        onErrorContainer = DangerRed
    )

    val accent = remember(vertical, animatedPrimary, animatedTint, animatedDark, animatedGradStart, animatedGradEnd) {
        QuickiAccentPalette(
            vertical = vertical,
            primary = animatedPrimary,
            tint = animatedTint,
            dark = animatedDark,
            gradientStart = animatedGradStart,
            gradientEnd = animatedGradEnd
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findThemeActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useLightStatusBarIcons
                controller.isAppearanceLightNavigationBars = true
            }
        }
    }

    CompositionLocalProvider(LocalQuickiAccent provides accent) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuickiTypography,
            shapes = QuickiShapes,
            content = content
        )
    }
}

private tailrec fun Context.findThemeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findThemeActivity()
    else -> null
}
