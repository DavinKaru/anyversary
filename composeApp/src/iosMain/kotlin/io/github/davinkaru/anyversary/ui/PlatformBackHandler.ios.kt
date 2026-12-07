package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable

/** iOS has no system back button; every screen has its own Back button. */
@Composable
internal actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
