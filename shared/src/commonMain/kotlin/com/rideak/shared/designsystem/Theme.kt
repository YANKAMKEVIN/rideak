package com.rideak.shared.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.rideak.shared.platform.SystemBarsFor

private val LocalRideakColors = staticCompositionLocalOf { RideakColors() }
private val LocalRideakTypography = staticCompositionLocalOf<RideakTypography> { error("RideakTheme missing") }
private val LocalRideakSpacing = staticCompositionLocalOf { RideakSpacing() }
private val LocalRideakShapes = staticCompositionLocalOf { RideakShapes() }

/**
 * The manga page: menu screens are drawn in Night ink on Manga White paper. Ride mode switches to
 * the night sheet with [NightSheet].
 */
@Composable
fun RideakTheme(content: @Composable () -> Unit) {
    val colors = RideakColors()
    val typography = rideakTypography()
    CompositionLocalProvider(
        LocalRideakColors provides colors,
        LocalRideakTypography provides typography,
        LocalRideakSpacing provides RideakSpacing(),
        LocalRideakShapes provides RideakShapes(),
    ) {
        SystemBarsFor(paper = true)
        MaterialTheme(
            colorScheme = colors.toMaterialScheme(),
            typography = typography.ui,
            content = content,
        )
    }
}

object RideakTheme {
    val colors: RideakColors
        @Composable @ReadOnlyComposable get() = LocalRideakColors.current
    val typography: RideakTypography
        @Composable @ReadOnlyComposable get() = LocalRideakTypography.current
    val spacing: RideakSpacing
        @Composable @ReadOnlyComposable get() = LocalRideakSpacing.current
    val shapes: RideakShapes
        @Composable @ReadOnlyComposable get() = LocalRideakShapes.current
}

/**
 * The night sheet, for ride mode: Manga White on Night (big values read at a glance, no glare at
 * dusk). Same palette, same fonts, same panels: only the paper changes.
 */
@Composable
fun NightSheet(content: @Composable () -> Unit) {
    val colors = LocalRideakColors.current.copy(paper = false)
    CompositionLocalProvider(LocalRideakColors provides colors) {
        SystemBarsFor(paper = false)
        MaterialTheme(
            colorScheme = colors.toMaterialScheme(),
            typography = MaterialTheme.typography,
            content = content,
        )
    }
}
