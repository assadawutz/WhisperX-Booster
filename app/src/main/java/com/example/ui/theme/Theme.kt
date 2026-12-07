package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.GtAccentTheme
import com.example.model.GtShapeStyle

@Immutable
data class GtSemanticColors(
    val leftTriggerAccent: Color,
    val leftTriggerContainer: Color,
    val rightTriggerAccent: Color,
    val rightTriggerContainer: Color,
    val telemetrySuccess: Color,
    val telemetrySuccessContainer: Color,
    val telemetryWarning: Color,
    val hairlineBorder: Color,
    val elevatedCard: Color
)

val LocalGtColors = staticCompositionLocalOf {
    GtSemanticColors(
        leftTriggerAccent = CyberCyan,
        leftTriggerContainer = CyberCyanContainer,
        rightTriggerAccent = GtNitroOrange,
        rightTriggerContainer = GtNitroContainer,
        telemetrySuccess = ArenaEmerald,
        telemetrySuccessContainer = ArenaEmeraldContainer,
        telemetryWarning = AlertAmber,
        hairlineBorder = HairlineBorder,
        elevatedCard = CarbonElevated
    )
}

private val GtShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MyApplicationTheme(
    accentTheme: GtAccentTheme = GtAccentTheme.CYBER_NITRO,
    shapeStyle: GtShapeStyle = GtShapeStyle.CYBER_ROUNDED,
    content: @Composable () -> Unit
) {
    val targetPrimary: Color
    val targetOnPrimary: Color
    val targetPrimaryContainer: Color
    val targetSecondary: Color
    val targetSecondaryContainer: Color

    when (accentTheme) {
        GtAccentTheme.CYBER_NITRO -> {
            targetPrimary = CyberCyan
            targetOnPrimary = CyberCyanDark
            targetPrimaryContainer = CyberCyanContainer
            targetSecondary = GtNitroOrange
            targetSecondaryContainer = GtNitroContainer
        }
        GtAccentTheme.IMPERIAL_GOLD -> {
            targetPrimary = ImperialGold
            targetOnPrimary = ImperialGoldDark
            targetPrimaryContainer = ImperialGoldContainer
            targetSecondary = RoyalPlatinum
            targetSecondaryContainer = RoyalPlatinumContainer
        }
        GtAccentTheme.PHANTOM_CRIMSON -> {
            targetPrimary = PhantomCrimson
            targetOnPrimary = PhantomCrimsonDark
            targetPrimaryContainer = PhantomCrimsonContainer
            targetSecondary = IceBlue
            targetSecondaryContainer = IceBlueContainer
        }
        GtAccentTheme.VENOM_EMERALD -> {
            targetPrimary = VenomEmerald
            targetOnPrimary = VenomEmeraldDark
            targetPrimaryContainer = VenomEmeraldContainer
            targetSecondary = VoltLime
            targetSecondaryContainer = VoltLimeContainer
        }
    }

    val primary by animateColorAsState(targetPrimary, tween(350), label = "theme_primary")
    val onPrimary by animateColorAsState(targetOnPrimary, tween(350), label = "theme_on_primary")
    val primaryContainer by animateColorAsState(targetPrimaryContainer, tween(350), label = "theme_primary_c")
    val secondary by animateColorAsState(targetSecondary, tween(350), label = "theme_secondary")
    val secondaryContainer by animateColorAsState(targetSecondaryContainer, tween(350), label = "theme_secondary_c")

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = ObsidianVoid,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = secondary,
        tertiary = ArenaEmerald,
        onTertiary = ObsidianVoid,
        tertiaryContainer = ArenaEmeraldContainer,
        onTertiaryContainer = ArenaEmerald,
        background = ObsidianVoid,
        onBackground = CrispIce,
        surface = ArmoredSurface,
        onSurface = CrispIce,
        surfaceVariant = CarbonContainer,
        onSurfaceVariant = SlateMuted,
        outline = HairlineBorder,
        outlineVariant = CarbonElevated,
        error = AlertRed,
        onError = CrispIce
    )

    val gtColors = GtSemanticColors(
        leftTriggerAccent = primary,
        leftTriggerContainer = primaryContainer,
        rightTriggerAccent = secondary,
        rightTriggerContainer = secondaryContainer,
        telemetrySuccess = ArenaEmerald,
        telemetrySuccessContainer = ArenaEmeraldContainer,
        telemetryWarning = AlertAmber,
        hairlineBorder = HairlineBorder,
        elevatedCard = CarbonElevated
    )

    val dynamicShapes = when (shapeStyle) {
        GtShapeStyle.SHARP_TACTICAL -> Shapes(
            extraSmall = RoundedCornerShape(3.dp),
            small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(12.dp),
            extraLarge = RoundedCornerShape(16.dp)
        )
        GtShapeStyle.CYBER_ROUNDED -> GtShapes
        GtShapeStyle.SOFT_ARENA -> Shapes(
            extraSmall = RoundedCornerShape(10.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
    }

    CompositionLocalProvider(LocalGtColors provides gtColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = dynamicShapes,
            content = content
        )
    }
}
