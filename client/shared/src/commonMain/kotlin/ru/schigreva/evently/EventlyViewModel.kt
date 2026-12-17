package ru.schigreva.evently

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

internal enum class Tab(val title: String) {
    EVENTS("Афиша"), FAVORITES("Избранное"), RECOMMENDATIONS("Для вас")
}

internal data class Load<T>(
    val data: T? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

internal data class EventlyState(
    val settings: ServerSettings = loadServerSettings(),
    val calendarStart: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    val day: LocalDate = calendarStart,
    val filters: Filters = Filters(),
    val tab: Tab = Tab.EVENTS,
    val events: Load<EventPage> = Load(busy = true),
    val categories: Load<List<Category>> = Load(),
    val event: Load<Event> = Load(),
    val eventId: String? = null,
    val favorites: Load<List<Event>> = Load(),
    val favoriteChanges: Set<String> = emptySet(),
    val signedIn: Boolean = false,
    val signingIn: Boolean = false,
    val profile: Load<Profile> = Load(),
    val interests: String = "",
    val recommendations: Load<List<Recommendation>> = Load(),
    val authError: String? = null,
    val favoriteErrors: Map<String, String> = emptyMap(),
)

internal class EventlyViewModel : ViewModel() {
    private val api = EventlyApi()
    private val mutable = MutableStateFlow(EventlyState())
    val state = mutable.asStateFlow()
    private val tokensLock = Mutex()
    private val favoritesLock = Mutex()
    private var tokens: Tokens? = null
    private var tokenExpiresAt: Long = 0
    private var pendingLogin: Login? = null
    private var sessionVersion = 0
    private var feedJob: Job? = null
    private var categoriesJob: Job? = null
    private var detailJob: Job? = null

    private data class Login(val verifier: String, val state: String, val favorite: Event?)

    init {
        reloadEvents()
        loadCategories()
        viewModelScope.launch { EventlyRedirect.urls.collect(::completeLogin) }
    }

    fun selectTab(tab: Tab) {
        mutable.update { it.copy(tab = tab, eventId = null, event = Load()) }
        detailJob?.cancel()
        if (!state.value.signedIn) return
        if (tab == Tab.FAVORITES && state.value.favorites.data == null) reloadFavorites()
        if (tab == Tab.RECOMMENDATIONS && state.value.profile.data == null) loadProfile()
    }

    fun chooseDay(day: LocalDate) {
        if (day == state.value.day) return
        loadEvents(append = false, day = day)
    }

    fun applyFilters(filters: Filters) {
        if (filters == state.value.filters) return
        loadEvents(append = false, filters = filters)
    }

    fun reloadEvents() = loadEvents(append = false)

    fun reconnect() {
        categoriesJob?.cancel()
        mutable.update { it.copy(categories = it.categories.copy(busy = false)) }
        reloadEvents()
        loadCategories()
    }

    fun loadMore() {
        val load = state.value.events
        if (!load.busy && load.data?.hasNext == true) loadEvents(append = true)
    }

    private fun loadEvents(
        append: Boolean,
        day: LocalDate = state.value.day,
        filters: Filters = state.value.filters,
    ) {
        feedJob?.cancel()
        val snapshot = state.value
        val previous = snapshot.events.data.takeIf { append }
        mutable.update { it.copy(day = day, filters = filters, events = Load(data = previous, busy = true)) }
        feedJob = viewModelScope.launch {
            val result = fetch { api.events(snapshot.settings, day.toString(), filters, (previous?.page ?: -1) + 1) }
            ensureActive()
            val combined = result.data?.let { page ->
                if (previous == null) page else page.copy(items = (previous.items + page.items).distinctBy(Event::id))
            }
            mutable.update { it.copy(events = result.copy(data = combined ?: previous)) }
        }
    }

    fun loadCategories() {
        if (state.value.categories.busy) return
        val settings = state.value.settings
        mutable.update { it.copy(categories = it.categories.copy(busy = true, error = null)) }
        categoriesJob = viewModelScope.launch {
            val result = fetch { api.categories(settings) }
            if (settings == state.value.settings) mutable.update { it.copy(categories = result) }
        }
    }

    fun openEvent(id: String) {
        detailJob?.cancel()
        val settings = state.value.settings
        mutable.update { it.copy(eventId = id, event = Load(busy = true)) }
        detailJob = viewModelScope.launch {
            val result = fetch { api.event(settings, id) }
            mutable.update { it.copy(event = result) }
        }
    }

    fun back() {
        detailJob?.cancel()
        mutable.update { it.copy(eventId = null, event = Load()) }
    }

    fun beginLogin(openBrowser: (String) -> Unit, favorite: Event? = null, register: Boolean = false) {
        if (state.value.signingIn) return
        val settings = state.value.settings
        val version = sessionVersion
        mutable.update { it.copy(signingIn = true, authError = null) }
        viewModelScope.launch {
            val result = fetch { api.loginEndpoint(settings) }
            if (version != sessionVersion) return@launch
            mutable.update { it.copy(signingIn = false) }
            val endpoint = result.data
            if (endpoint == null) {
                authError("Сервер входа недоступен. Проверьте адрес Keycloak в меню «Подключение».")
                return@launch
            }
            val login = Login(urlSafe(randomBytes(32)), urlSafe(randomBytes(32)), favorite)
            pendingLogin = login
            val challenge = urlSafe(sha256(login.verifier.encodeToByteArray()))
            try {
                openBrowser(api.authorizationUrl(endpoint, login.state, challenge, register))
            } catch (_: Exception) {
                pendingLogin = null
                authError("Не удалось открыть страницу Evently в браузере.")
            }
        }
    }

    private suspend fun completeLogin(url: String) {
        val login = pendingLogin ?: return
        val params = callbackParameters(url)
        if (params["state"] != login.state) return
        pendingLogin = null
        val code = params["code"]
        if (code.isNullOrBlank() || params["error"] != null) {
            authError("Вход не завершён. Попробуйте ещё раз.")
            return
        }
        val version = sessionVersion
        val settings = state.value.settings
        mutable.update { it.copy(signingIn = true, authError = null) }
        val result = fetch { api.exchange(settings, code, login.verifier) }
        if (version != sessionVersion) return
        val session = result.data
        if (session == null) {
            mutable.update { it.copy(signingIn = false, authError = result.error) }
            return
        }
        rememberTokens(session)
        mutable.update { it.copy(signedIn = true, signingIn = false) }
        loadProfile()
        reloadFavorites(login.favorite)
    }

    fun signOut() = clearSession()

    private fun clearSession(authError: String? = null) {
        sessionVersion++
        tokens = null
        pendingLogin = null
        mutable.update {
            it.copy(
                signedIn = false,
                signingIn = false,
                authError = authError,
                favoriteErrors = emptyMap(),
                profile = Load(),
                interests = "",
                favorites = Load(),
                favoriteChanges = emptySet(),
                recommendations = Load(),
            )
        }
    }

    fun changeConnection(apiUrl: String, loginUrl: String) {
        val settings = ServerSettings(apiUrl.trim().trimEnd('/'), loginUrl.trim().trimEnd('/'))
        if (!isServerUrl(settings.api) || !isServerUrl(settings.login)) return
        if (settings == state.value.settings) {
            reloadEvents()
            loadCategories()
            return
        }
        clearSession()
        detailJob?.cancel()
        storeServerSettings(settings)
        mutable.update {
            it.copy(settings = settings, eventId = null, event = Load(), categories = Load(), filters = Filters())
        }
        reconnect()
    }

    fun reloadFavorites(afterLogin: Event? = null) {
        if (!state.value.signedIn || state.value.favorites.busy) return
        val settings = state.value.settings
        val version = sessionVersion
        mutable.update { it.copy(favorites = it.favorites.copy(busy = true, error = null)) }
        viewModelScope.launch {
            val result = favoritesLock.withLock {
                fetch {
                    val token = accessToken(version, settings)
                    val collected = mutableListOf<Event>()
                    var page = 0
                    do {
                        val response = api.favorites(settings, token, page++)
                        collected.addAll(response.items)
                    } while (response.hasNext)
                    collected.distinctBy(Event::id)
                }
            }
            if (version != sessionVersion) return@launch
            mutable.update { it.copy(favorites = result.copy(data = result.data ?: it.favorites.data)) }
            if (afterLogin != null && result.data?.none { it.id == afterLogin.id } == true) toggleFavorite(afterLogin)
        }
    }

    fun toggleFavorite(event: Event) {
        val snapshot = state.value
        if (!snapshot.signedIn || event.id in snapshot.favoriteChanges || snapshot.favorites.busy) return
        val saved = snapshot.favorites.data ?: return reloadFavorites()
        val version = sessionVersion
        val adding = saved.none { it.id == event.id }
        mutable.update {
            it.copy(favoriteChanges = it.favoriteChanges + event.id, favoriteErrors = it.favoriteErrors - event.id)
        }
        viewModelScope.launch {
            val result = favoritesLock.withLock {
                val response = fetch {
                    val token = accessToken(version, snapshot.settings)
                    api.setFavorite(snapshot.settings, token, event.id, adding)
                }
                if (version == sessionVersion && response.error == null) {
                    mutable.update {
                        val items = it.favorites.data.orEmpty().filterNot { saved -> saved.id == event.id }
                        val updated = if (adding) listOf(event) + items else items
                        it.copy(favorites = it.favorites.copy(data = updated))
                    }
                }
                response
            }
            if (version != sessionVersion) return@launch
            mutable.update {
                it.copy(
                    favoriteChanges = it.favoriteChanges - event.id,
                    favoriteErrors = result.error?.let { error -> it.favoriteErrors + (event.id to error) } ?: it.favoriteErrors,
                )
            }
            if (result.error != null) reloadFavorites()
        }
    }

    fun loadProfile() {
        if (!state.value.signedIn || state.value.profile.busy) return
        val settings = state.value.settings
        val version = sessionVersion
        mutable.update { it.copy(profile = Load(busy = true)) }
        viewModelScope.launch {
            val result = fetch { api.profile(settings, accessToken(version, settings)) }
            if (version != sessionVersion) return@launch
            mutable.update { it.copy(profile = result, interests = result.data?.interests ?: it.interests) }
        }
    }

    fun setInterests(value: String) {
        mutable.update { it.copy(interests = value) }
    }

    fun getRecommendations() {
        val snapshot = state.value
        val profile = snapshot.profile.data ?: return
        if (!snapshot.signedIn || snapshot.recommendations.busy || snapshot.interests.isBlank() || snapshot.interests.length > 2000) return
        val version = sessionVersion
        val draft = snapshot.interests.trim()
        mutable.update { it.copy(recommendations = Load(busy = true)) }
        viewModelScope.launch {
            val result = fetch {
                val token = accessToken(version, snapshot.settings)
                if (profile.interests != draft) {
                    val saved = api.saveProfile(snapshot.settings, token, profile.copy(interests = draft))
                    if (version == sessionVersion) mutable.update { it.copy(profile = Load(data = saved)) }
                }
                api.recommendations(snapshot.settings, accessToken(version, snapshot.settings))
            }
            if (version == sessionVersion) mutable.update { it.copy(recommendations = result) }
        }
    }

    private suspend fun accessToken(version: Int, settings: ServerSettings): String = tokensLock.withLock {
        if (version != sessionVersion) throw CancellationException()
        val current = tokens ?: throw ApiFailure(401)
        if (Clock.System.now().epochSeconds < tokenExpiresAt - 15) return@withLock current.accessToken
        try {
            val refresh = current.refreshToken ?: throw ApiFailure(401)
            val refreshed = api.refresh(settings, refresh)
            if (version != sessionVersion) throw CancellationException()
            rememberTokens(refreshed.copy(refreshToken = refreshed.refreshToken ?: refresh))
            refreshed.accessToken
        } catch (failure: ApiFailure) {
            if (version == sessionVersion && failure.status in 400..401) {
                clearSession("Сеанс завершён. Войдите снова.")
                throw CancellationException()
            }
            throw failure
        }
    }

    private fun rememberTokens(session: Tokens) {
        tokens = session
        tokenExpiresAt = Clock.System.now().epochSeconds + session.expiresIn
    }

    private fun authError(text: String) {
        mutable.update { it.copy(authError = text) }
    }

    private suspend fun <T> fetch(action: suspend () -> T): Load<T> = try {
        Load(data = action())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: ApiFailure) {
        val message = when (failure.status) {
            400 -> "Сервер отклонил запрос. Проверьте введённые данные."
            401, 403 -> "Не удалось подтвердить вход. Войдите заново."
            404 -> "Эти данные больше недоступны."
            429 -> "Слишком много запросов. Попробуйте чуть позже."
            503 -> "Сервис временно недоступен. Попробуйте ещё раз."
            else -> "Не удалось выполнить запрос. Попробуйте ещё раз."
        }
        Load(error = message)
    } catch (_: Exception) {
        Load(error = "Сервер не ответил. Проверьте подключение и повторите попытку.")
    }

    override fun onCleared() {
        api.close()
    }
}
