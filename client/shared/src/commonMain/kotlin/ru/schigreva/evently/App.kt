package ru.schigreva.evently

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

internal val Plum = Color(0xFF30223D)
internal val Lilac = Color(0xFFF2EFF7)
internal val Panel = Color(0xFFE9E2F0)
internal val Pistachio = Color(0xFFCBE69E)
internal val Ink = Color(0xFF22172D)

private val eventlyColors = lightColorScheme(
    primary = Plum,
    onPrimary = Color.White,
    secondary = Color(0xFF685578),
    secondaryContainer = Panel,
    onSecondaryContainer = Ink,
    surface = Lilac,
    onSurface = Ink,
    surfaceVariant = Panel,
    onSurfaceVariant = Color(0xFF564660),
    background = Lilac,
)

@Composable
fun App(
    networkRevision: Int = 0,
    requestLocalNetwork: (() -> Unit)? = null,
    openAuthentication: ((String) -> Unit)? = null,
    backHandler: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> },
) {
    val model = viewModel { EventlyViewModel() }
    val screen by model.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var showFilters by remember { mutableStateOf(false) }
    var showConnection by remember { mutableStateOf(false) }

    fun login(event: Event? = null, register: Boolean = false) =
        model.beginLogin(openAuthentication ?: uriHandler::openUri, event, register)
    fun favorite(event: Event) {
        if (screen.signedIn) model.toggleFavorite(event) else login(event)
    }

    backHandler(screen.eventId != null, model::back)
    LaunchedEffect(networkRevision) {
        if (networkRevision > 0) model.reconnect()
    }

    MaterialTheme(colorScheme = eventlyColors) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Lilac,
            bottomBar = {
                if (screen.eventId == null) EventlyNavigation(screen.tab, model::selectTab)
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (screen.eventId != null) {
                    EventDetails(
                        screen = screen,
                        onBack = model::back,
                        retry = { screen.eventId?.let(model::openEvent) },
                        favorite = ::favorite,
                        openSource = { url ->
                            if (url.startsWith("https://") || url.startsWith("http://")) uriHandler.openUri(url)
                        },
                    )
                } else {
                    when (screen.tab) {
                        Tab.EVENTS -> EventsScreen(
                            screen, model::chooseDay, model::applyFilters, model::openEvent, ::favorite,
                            model::reloadEvents, model::loadMore,
                            onFilters = {
                                if (screen.categories.data == null) model.loadCategories()
                                showFilters = true
                            },
                            onConnection = { showConnection = true },
                            onLogout = model::signOut,
                            requestLocalNetwork = requestLocalNetwork,
                        )
                        Tab.FAVORITES -> FavoritesScreen(screen, { login() }, { login(register = true) }, model::openEvent, ::favorite) {
                            model.reloadFavorites()
                        }
                        Tab.RECOMMENDATIONS -> RecommendationsScreen(
                            screen, { login() }, { login(register = true) }, model::loadProfile, model::setInterests,
                            model::getRecommendations, model::openEvent, ::favorite,
                        )
                    }
                }
            }
        }

        if (showFilters) FiltersSheet(
            screen.filters, screen.categories,
            dismiss = { showFilters = false },
            retry = model::loadCategories,
            select = { model.applyFilters(it); showFilters = false },
        )

        if (showConnection) ConnectionDialog(
            screen.settings,
            dismiss = { showConnection = false },
            save = { api, login -> model.changeConnection(api, login); showConnection = false },
        )
    }
}
