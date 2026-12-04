package com.rideak.shared.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class RideakSpacing(
    val xs: Dp = 4.dp,
    val s: Dp = 8.dp,
    val m: Dp = 16.dp,
    val l: Dp = 24.dp,
    val xl: Dp = 32.dp,
    /** Minimum touch target everywhere (accessibility). */
    val touchTarget: Dp = 48.dp,
    /** Minimum touch target in Ride mode: gloves, vibrations, quick glances. */
    val rideTouchTarget: Dp = 72.dp,
    /** Ink border of a manga panel. */
    val panelBorder: Dp = 3.dp,
    /** Hard offset of a panel's shadow (no blur: printed ink). */
    val panelShadow: Dp = 4.dp,
    /** White gutter between two panels of a strip. */
    val gutter: Dp = 10.dp,
)

/** Manga panels have square corners; only round controls (ride buttons, toggles) keep the pill. */
@Immutable
data class RideakShapes(
    val small: Shape = RectangleShape,
    val medium: Shape = RectangleShape,
    val large: Shape = RectangleShape,
    val pill: Shape = CircleShape,
)
