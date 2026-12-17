package ru.schigreva.evently

import androidx.compose.ui.window.ComposeUIViewController

interface AuthenticationWindow {
    fun open(url: String): Boolean
}

fun MainViewController(authenticationWindow: AuthenticationWindow) = ComposeUIViewController {
    App(openAuthentication = { url -> check(authenticationWindow.open(url)) })
}
