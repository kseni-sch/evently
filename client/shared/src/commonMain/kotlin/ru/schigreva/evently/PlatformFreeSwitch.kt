package ru.schigreva.evently

import androidx.compose.runtime.Composable

@Composable
internal expect fun PlatformFreeSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit)
