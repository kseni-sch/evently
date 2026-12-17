package ru.schigreva.evently

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import evently.shared.generated.resources.Res
import evently.shared.generated.resources.category_photos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.imageResource

private val shortcuts = listOf(
    Category("EXHIBITION", "Выставки"),
    Category("CONCERT", "Концерты"),
    Category("FESTIVAL_FAIR", "Ярмарки"),
)

@Composable
internal fun EventsScreen(
    state: EventlyState,
    chooseDay: (LocalDate) -> Unit,
    apply: (Filters) -> Unit,
    open: (String) -> Unit,
    toggle: (Event) -> Unit,
    reload: () -> Unit,
    loadMore: () -> Unit,
    onFilters: () -> Unit,
    onConnection: () -> Unit,
    onLogout: () -> Unit,
    requestLocalNetwork: (() -> Unit)?,
) {
    val result = state.events
    val list = rememberLazyListState()
    val dateHeaderIndex = 2
    LaunchedEffect(state.day, state.filters) {
        if (list.firstVisibleItemIndex >= dateHeaderIndex) list.requestScrollToItem(dateHeaderIndex)
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 15.dp),
        state = list,
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item { EventsHeader(state, chooseDay, onFilters, onConnection, onLogout) }
        item {
            CategoryShortcuts(state.filters.category) {
                apply(state.filters.copy(category = if (it == state.filters.category) null else it))
            }
        }
        stickyHeader(key = "catalog-date") {
            Row(
                Modifier.fillMaxWidth().background(Lilac),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    state.day.displayDate(), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                )
                RefreshButton("Обновить афишу", result.busy, {
                    if (list.firstVisibleItemIndex >= dateHeaderIndex) list.requestScrollToItem(dateHeaderIndex)
                    reload()
                })
            }
        }
        state.authError?.let { error -> item { InlineError(error) } }
        if (state.filters != Filters()) item {
            TextButton(onClick = { apply(Filters()) }) { Text("Сбросить фильтры") }
        }
        val events = result.data?.items.orEmpty()
        val (timed, untimed) = events.partition { it.startTime != null }
        if (result.busy && events.isEmpty()) items(4) { index -> EventSkeleton(index == 0) }
        if (result.error != null && events.isEmpty()) item {
            Feedback("Афиша недоступна", result.error, "Повторить", reload)
            if (requestLocalNetwork != null) {
                TextButton(onClick = requestLocalNetwork) { Text("Разрешить доступ к локальной сети") }
            }
            TextButton(onClick = onConnection) { Text("Настройки подключения") }
        }
        if (result.data != null && events.isEmpty() && result.error == null) item {
            Feedback("Событий пока нет", "Выберите другую дату или измените фильтры.")
        }
        items(timed.sortedBy(Event::startTime), key = Event::id) { EventRow(it, state, open, toggle) }
        if (timed.isNotEmpty() && untimed.isNotEmpty()) item(key = "catalog-unscheduled") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Время не указано",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        items(untimed, key = Event::id) { EventRow(it, state, open, toggle) }
        if (events.isNotEmpty()) item {
            when {
                result.busy -> Progress("Загружаем события…")
                result.error != null -> Feedback("События не загрузились", result.error, "Повторить", loadMore)
                result.data?.hasNext == true -> TextButton(onClick = loadMore) { Text("Показать ещё") }
            }
        }
    }
}

@Composable
private fun EventSkeleton(announceLoading: Boolean) {
    val placeholder = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.17f)
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp))
            .semantics {
                if (announceLoading) {
                    contentDescription = "Загружаем афишу"
                    liveRegion = LiveRegionMode.Polite
                }
            }.padding(horizontal = 12.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(42.dp).height(13.dp).background(placeholder, RoundedCornerShape(4.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Spacer(Modifier.fillMaxWidth(0.9f).height(15.dp).background(placeholder, RoundedCornerShape(4.dp)))
            Spacer(Modifier.fillMaxWidth(0.64f).height(12.dp).background(placeholder, RoundedCornerShape(4.dp)))
        }
        EventlyIcon(Glyph.BOOKMARK, color = placeholder)
    }
}

@Composable
private fun EventsHeader(
    state: EventlyState,
    chooseDay: (LocalDate) -> Unit,
    onFilters: () -> Unit,
    onConnection: () -> Unit,
    onLogout: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val start = state.calendarStart
    Column(Modifier.fillMaxWidth().background(Plum, RoundedCornerShape(24.dp)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Evently", Modifier.weight(1f).padding(start = 4.dp), color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = onFilters) { EventlyIcon(Glyph.FILTER, Color.White, description = "Фильтры") }
            Box {
                IconButton(onClick = { menuOpen = true }) { EventlyIcon(Glyph.MORE, Color.White, description = "Настройки") }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = Panel,
                    tonalElevation = 0.dp,
                ) {
                    DropdownMenuItem(
                        text = { Text("Подключение") },
                        leadingIcon = { EventlyIcon(Glyph.CONNECTION) },
                        onClick = { menuOpen = false; onConnection() },
                    )
                    if (state.signedIn) {
                        HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = Lilac)
                        DropdownMenuItem(
                            text = { Text("Выйти из аккаунта", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { EventlyIcon(Glyph.LOGOUT, MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onLogout() },
                        )
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = (maxWidth - 16.dp) / 5
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(60) { index ->
                    val date = start + DatePeriod(days = index)
                    val selected = state.day == date
                    val text = if (selected) Ink else Color.White
                    Column(
                        Modifier.width(width).clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Pistachio else Plum)
                            .clickable(role = Role.Button, onClick = { chooseDay(date) })
                            .semantics { this.selected = selected; contentDescription = date.displayDate() }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(shortDays[date.dayOfWeek.ordinal], color = text, style = MaterialTheme.typography.labelMedium)
                        Text(date.day.toString(), color = text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryShortcuts(selected: String?, tap: (String) -> Unit) {
    val sprite = imageResource(Res.drawable.category_photos)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.forEachIndexed { index, category ->
            val active = category.code == selected
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier.weight(1f).clip(shape).background(if (active) Pistachio else Panel)
                    .border(1.dp, if (active) Plum.copy(alpha = 0.32f) else Plum.copy(alpha = 0.12f), shape)
                    .clickable(role = Role.Button, onClick = { tap(category.code) })
                    .semantics { this.selected = active },
            ) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(1.7f)) {
                    val tile = sprite.width / 3
                    val targetAspect = size.width / size.height
                    val width = min(tile, (sprite.height * targetAspect).roundToInt()).coerceAtLeast(1)
                    val height = min(sprite.height, (width / targetAspect).roundToInt()).coerceAtLeast(1)
                    drawImage(
                        sprite,
                        srcOffset = IntOffset(index * tile + (tile - width) / 2, (sprite.height - height) / 2),
                        srcSize = IntSize(width, height),
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    )
                }
                Text(
                    category.title, Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 7.dp),
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun EventDetails(
    screen: EventlyState,
    onBack: () -> Unit,
    retry: () -> Unit,
    favorite: (Event) -> Unit,
    openSource: (String) -> Unit,
) {
    val event = screen.event.data
    Column(Modifier.fillMaxSize().padding(horizontal = 15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth().background(Plum, RoundedCornerShape(22.dp))
                .padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IconButton(onClick = onBack) { EventlyIcon(Glyph.BACK, Color.White, description = "Назад") }
            if (event != null) {
                val category = screen.categories.data?.firstOrNull { it.code == event.category }?.title
                    ?: shortcuts.firstOrNull { it.code == event.category }?.title
                Column(Modifier.weight(1f).padding(start = 4.dp, top = 4.dp, bottom = 4.dp)) {
                    if (category != null) Text(category, color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Text(event.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (screen.event.busy) Progress("Загружаем событие…")
        if (screen.event.error != null) Feedback("Событие недоступно", screen.event.error, "Повторить", retry)
        if (event != null) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val date = event.startDate?.let { runCatching { LocalDate.parse(it).displayDate(false) }.getOrNull() }
                val time = event.startTime?.take(5)
                val details = listOfNotNull(
                    listOfNotNull(date, time).joinToString(", ").ifBlank { null },
                    event.location,
                    event.priceLabel().ifBlank { null },
                )
                if (details.isNotEmpty()) Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        details.forEach { Text(it, fontWeight = FontWeight.SemiBold) }
                    }
                }
                if (event.description.isNotBlank()) {
                    Text("О событии", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(event.description, style = MaterialTheme.typography.bodyLarge)
                }
                TextButton(onClick = { openSource(event.sourceUrl) }) { Text("Открыть источник") }
            }
            val saved = screen.favorites.data?.any { it.id == event.id } == true
            val busy = event.id in screen.favoriteChanges || screen.signingIn
            (screen.favoriteErrors[event.id] ?: screen.authError)?.let { InlineError(it) }
            PrimaryAction(
                when {
                    busy -> "Подождите…"
                    saved -> "Убрать из избранного"
                    else -> "В избранное"
                },
                enabled = !busy && (!screen.signedIn || !screen.favorites.busy),
                run = { favorite(event) },
            )
        }
    }
}

@Composable
internal fun FavoritesScreen(
    screen: EventlyState, login: () -> Unit, register: () -> Unit, open: (String) -> Unit, toggle: (Event) -> Unit, reload: () -> Unit,
) {
    val result = screen.favorites
    Column(
        Modifier.fillMaxSize().padding(horizontal = 15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        PageTitle("Избранное", action = if (screen.signedIn) {
            { RefreshButton("Обновить избранное", result.busy, reload, Color.White) }
        } else null)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (!screen.signedIn) item {
                SignInPrompt("Войдите, чтобы сохранять события", Glyph.BOOKMARK, screen.signingIn, screen.authError, login, register)
            } else {
                val events = result.data.orEmpty()
                if (result.busy) item { Progress("Загружаем избранное…") }
                if (result.error != null) item { Feedback("Избранное недоступно", result.error, "Повторить", reload) }
                if (result.data != null && events.isEmpty() && !result.busy && result.error == null) {
                    item { Feedback("Пока ничего не сохранено", "Нажмите на закладку рядом с событием в афише.") }
                }
                items(events, key = Event::id) { EventRow(it, screen, open, toggle) }
            }
        }
    }
}

@Composable
internal fun RecommendationsScreen(
    screen: EventlyState, login: () -> Unit, register: () -> Unit, loadProfile: () -> Unit,
    change: (String) -> Unit, submit: () -> Unit, open: (String) -> Unit, toggle: (Event) -> Unit,
) {
    val result = screen.recommendations
    var attempted by rememberSaveable { mutableStateOf(false) }
    val inputError = when {
        attempted && screen.interests.isBlank() -> "Опишите, какие события вам интересны."
        screen.interests.length > 2000 -> "Можно ввести до 2000 символов."
        else -> null
    }
    LazyColumn(Modifier.fillMaxSize().imePadding().padding(horizontal = 15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PageTitle("Для вас") }
        if (!screen.signedIn) {
            item {
                SignInPrompt("Войдите, чтобы получить рекомендации", Glyph.SPARK, screen.signingIn, screen.authError, login, register)
            }
        } else if (screen.profile.busy) {
            item { Progress("Загружаем интересы…") }
        } else if (screen.profile.error != null) {
            item { Feedback("Профиль недоступен", screen.profile.error, "Повторить", loadProfile) }
        } else if (screen.profile.data != null) {
            item {
                OutlinedTextField(
                    value = screen.interests,
                    onValueChange = change,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    label = { Text("Твои интересы") },
                    placeholder = { Text("Люблю дизайн, джаз и небольшие выставки") },
                    enabled = !result.busy,
                    isError = inputError != null,
                    supportingText = inputError?.let { text -> { Text(text) } },
                    shape = RoundedCornerShape(16.dp),
                )
            }
            item {
                PrimaryAction("Подобрать события", !result.busy, {
                    attempted = true
                    if (screen.interests.isNotBlank() && screen.interests.length <= 2000) submit()
                }, green = true)
            }
            if (result.busy) item { Progress("Подбираем события…") }
            if (result.error != null) item {
                Feedback("Рекомендации недоступны", result.error, "Повторить", submit, card = true)
            }
            if (result.data != null) {
                item { Text("Рекомендации", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                if (result.data.isEmpty()) item { Feedback("Подходящих событий пока нет", "Попробуйте описать интересы по-другому.") }
                items(result.data, key = { it.event.id }) { EventRow(it.event, screen, open, toggle, it.reason) }
            }
        }
    }
}

@Composable
private fun SignInPrompt(title: String, icon: Glyph, busy: Boolean, error: String?, login: () -> Unit, register: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        EventlyIcon(icon)
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (error != null) InlineError(error)
        PrimaryAction(if (busy) "Открываем страницу…" else "Войти", !busy, login)
        TextButton(onClick = register, enabled = !busy) { Text("Создать аккаунт") }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FiltersSheet(
    current: Filters, categories: Load<List<Category>>, dismiss: () -> Unit,
    retry: () -> Unit, select: (Filters) -> Unit,
) {
    var category by rememberSaveable { mutableStateOf(current.category) }
    var price by rememberSaveable { mutableStateOf(current.maxPrice) }
    var free by rememberSaveable { mutableStateOf(current.freeOnly) }
    val normalized = price.trim().replace(',', '.')
    val invalid = !free && normalized.isNotEmpty() && !Regex("""\d{1,9}(\.\d{1,2})?""").matches(normalized)
    val options = categories.data.orEmpty()
    ModalBottomSheet(
        onDismissRequest = dismiss,
        containerColor = Lilac,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Фильтры", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Категории", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (categories.busy) Progress("Загружаем категории…")
            if (categories.error != null) Feedback("Категории недоступны", null, "Повторить", retry)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryChip("Все категории", category == null) { category = null }
                options.forEach { option ->
                    CategoryChip(option.title, category == option.code) { category = option.code }
                }
            }

            Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(value = free, role = Role.Switch, onValueChange = { free = it }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Только бесплатные", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        PlatformFreeSwitch(checked = free, onCheckedChange = { free = it })
                    }
                    if (!free) {
                        OutlinedTextField(
                            value = price, onValueChange = { price = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            singleLine = true, label = { Text("Максимальная цена, ₽") },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = invalid,
                            supportingText = if (invalid) {{ Text("Введите положительное число или 0.") }} else null,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PrimaryAction("Показать события", !invalid, { select(Filters(category, normalized, free)) })
                TextButton(onClick = { select(Filters()) }) { Text("Сбросить") }
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, click: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = click,
        label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Panel,
            labelColor = Ink,
            selectedContainerColor = Pistachio,
            selectedLabelColor = Ink,
        ),
        border = null,
    )
}

@Composable
internal fun ConnectionDialog(settings: ServerSettings, dismiss: () -> Unit, save: (String, String) -> Unit) {
    var api by rememberSaveable { mutableStateOf(settings.api) }
    var login by rememberSaveable { mutableStateOf(settings.login) }
    AlertDialog(
        onDismissRequest = dismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Panel,
        tonalElevation = 0.dp,
        title = { Text("Подключение", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(api, { api = it }, label = { Text("Адрес API") }, singleLine = true, shape = RoundedCornerShape(12.dp))
                OutlinedTextField(login, { login = it }, label = { Text("Адрес Keycloak") }, singleLine = true, shape = RoundedCornerShape(12.dp))
                Text("На iPhone укажите адрес Mac в локальной сети.", style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Отмена") } },
        confirmButton = {
            Button(
                onClick = { save(api, login) },
                enabled = isServerUrl(api.trim().trimEnd('/')) && isServerUrl(login.trim().trimEnd('/')),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Сохранить") }
        },
    )
}
