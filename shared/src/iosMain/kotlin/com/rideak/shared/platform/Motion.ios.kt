package com.rideak.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

@Composable
actual fun rememberReducedMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }

// Info.plist sets UIViewControllerBasedStatusBarAppearance to false: the application owns the style.
@Suppress("DEPRECATION")
@Composable
actual fun SystemBarsFor(paper: Boolean) {
    DisposableEffect(paper) {
        UIApplication.sharedApplication.setStatusBarStyle(if (paper) UIStatusBarStyleDarkContent else UIStatusBarStyleLightContent, animated = true)
        onDispose { UIApplication.sharedApplication.setStatusBarStyle(UIStatusBarStyleDarkContent, animated = true) }
    }
}
