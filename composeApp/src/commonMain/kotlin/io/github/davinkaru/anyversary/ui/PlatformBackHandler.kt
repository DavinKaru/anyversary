package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable

/**
 * Platform seam: the system back action. Android: the back button and gesture (including
 * predictive back). iOS has no system back button, so this does nothing there; every screen has its
 * own Back button.
 */
@Composable
internal expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
