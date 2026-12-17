package ru.schigreva.evently

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable

@Composable
internal actual fun PlatformFreeSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    // The Compose row handles taps and switch semantics.
    Switch(checked = checked, onCheckedChange = null)
}
