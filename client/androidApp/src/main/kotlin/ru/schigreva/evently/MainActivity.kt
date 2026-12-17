package ru.schigreva.evently

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.auth.AuthTabIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    private val authentication = AuthTabIntent.registerActivityResultLauncher(this) { result ->
        if (result.resultCode == AuthTabIntent.RESULT_OK) {
            result.resultUri?.toString()?.let(EventlyRedirect::accept)
        }
    }

    private var localNetworkGranted by mutableStateOf(true)
    private var networkRevision by mutableIntStateOf(0)
    private val requestLocalNetwork = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        updateLocalNetworkPermission()
    }

    private fun updateLocalNetworkPermission() {
        val granted = Build.VERSION.SDK_INT < 37 ||
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED
        if (granted && !localNetworkGranted) networkRevision++
        localNetworkGranted = granted
    }

    private fun askForLocalNetwork() {
        requestLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidConnection.initialize(this)
        intent.dataString?.let(EventlyRedirect::accept)

        updateLocalNetworkPermission()
        setContent {
            App(
                networkRevision = networkRevision,
                requestLocalNetwork = if (localNetworkGranted) null else ::askForLocalNetwork,
                openAuthentication = { url ->
                    AuthTabIntent.Builder().build()
                        .launch(authentication, Uri.parse(url), EventlyRedirect.scheme)
                },
            ) { enabled, goBack -> BackHandler(enabled, goBack) }
        }
        if (!localNetworkGranted && savedInstanceState == null) askForLocalNetwork()
    }

    override fun onResume() {
        super.onResume()
        updateLocalNetworkPermission()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.let(EventlyRedirect::accept)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
