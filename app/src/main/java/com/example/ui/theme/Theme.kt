package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.Vertical

@Immutable
data class QuickiAccentPalette(
    val primary: Color = FoodPrimary,
    val tint: Color = FoodTint,
    val dark: Color = FoodDark,
    val foodPrimary: Color = FoodPrimary,
    val foodTint: Color = FoodTint,
    val groceryPrimary: Color = GroceryPrimary,
    val groceryTint: Color = GroceryTint,
    val servicesPrimary: Color = ServicesPrimary,
    val servicesTint: Color = ServicesTint,
    val ratingGreen: Color = RatingGreen,
    val onPrimary: Color = Color.White,
    val offer: Color = OfferGold,
    val offerTint: Color = OfferGoldTint,
    val offerText: Color = OfferGoldText,
    val textPrimary: Color = TextPrimary,
    val textMuted: Color = TextMuted,
    val card: Color = CardWhite,
    val background: Color = BackgroundLight,
    val border: Color = BorderSubtle,
    val error: Color = ErrorRed
)

val LocalQuickiAccent = staticCompositionLocalOf { QuickiAccentPalette() }

val QuickiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QuickiTheme(
    vertical: Vertical = Vertical.FOOD,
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

    val animSpec = tween<Color>(durationMillis = 320)
    val animatedPrimary by animateColorAsState(targetPrimary, animSpec, label = "quicki_primary")
    val animatedTint by animateColorAsState(targetTint, animSpec, label = "quicki_tint")
    val animatedDark by animateColorAsState(targetDark, animSpec, label = "quicki_dark")

    val colorScheme = lightColorScheme(
        primary = animatedPrimary,
        onPrimary = Color.White,
        primaryContainer = animatedTint,
        onPrimaryContainer = animatedDark,
        secondary = GroceryPrimary,
        onSecondary = Color.White,
        secondaryContainer = GroceryTint,
        onSecondaryContainer = GroceryDark,
        tertiary = OfferGold,
        onTertiary = OfferGoldText,
        tertiaryContainer = OfferGoldTint,
        onTertiaryContainer = OfferGoldText,
        background = BackgroundLight,
        onBackground = TextPrimary,
        surface = CardWhite,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceVariantSoft,
        onSurfaceVariant = TextMuted,
        outline = BorderSubtle,
        outlineVariant = BorderSubtle,
        error = ErrorRed,
        onError = Color.White,
        errorContainer = ErrorTint,
        onErrorContainer = ErrorRed
    )

    val accent = QuickiAccentPalette(
        primary = animatedPrimary,
        tint = animatedTint,
        dark = animatedDark
    )

    CompositionLocalProvider(LocalQuickiAccent provides accent) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuickiTypography,
            shapes = QuickiShapes,
            content = content
        )
    }
}
