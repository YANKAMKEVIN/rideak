package com.rideak.shared.platform

import androidx.compose.runtime.Composable

/** True when the rider asked the system for less motion: decorative loops (the "GO !" beat) then stay still. */
@Composable
expect fun rememberReducedMotion(): Boolean

/**
 * Status and navigation bar icons follow the sheet under them: dark icons on the Manga White paper,
 * light icons on the night sheet. The last sheet to enter the composition wins; leaving gives the bars
 * back to the paper.
 */
@Composable
expect fun SystemBarsFor(paper: Boolean)
