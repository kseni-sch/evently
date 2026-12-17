package ru.schigreva.evently

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate

internal enum class Glyph { CALENDAR, BOOKMARK, SPARK, FILTER, BACK, MORE, CONNECTION, LOGOUT, REFRESH }

@Composable
internal fun EventlyIcon(
    icon: Glyph,
    color: Color = Ink,
    filled: Boolean = false,
    description: String? = null,
    iconSize: Dp = 24.dp,
) {
    Canvas(Modifier.size(iconSize).semantics {
        if (description != null) contentDescription = description
    }) {
        val scale = size.width / 24
        fun p(x: Int, y: Int) = Offset(x * scale, y * scale)
        fun line(x1: Int, y1: Int, x2: Int, y2: Int) =
            drawLine(color, p(x1, y1), p(x2, y2), 1.8f * scale, cap = StrokeCap.Round)
        fun outline(points: List<Offset>, fill: Boolean = false) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            if (fill) drawPath(path, color) else drawPath(path, color, style = Stroke(1.7f * scale))
        }
        when (icon) {
            Glyph.CALENDAR -> {
                drawRoundRect(color, p(3, 5), Size(18 * scale, 16 * scale), CornerRadius(3 * scale), style = Stroke(1.7f * scale))
                line(3, 10, 21, 10); line(8, 3, 8, 7); line(16, 3, 16, 7)
            }
            Glyph.BOOKMARK -> outline(listOf(p(6, 4), p(18, 4), p(18, 21), p(12, 17), p(6, 21)), filled)
            Glyph.SPARK -> outline(listOf(p(12, 2), p(15, 9), p(22, 12), p(15, 15), p(12, 22), p(9, 15), p(2, 12), p(9, 9)))
            Glyph.FILTER -> {
                line(3, 7, 21, 7); line(3, 16, 21, 16)
                drawCircle(color, 3.2f * scale, p(8, 7))
                drawCircle(color, 3.2f * scale, p(16, 16))
            }
            Glyph.BACK -> { line(4, 12, 20, 12); line(4, 12, 11, 5); line(4, 12, 11, 19) }
            Glyph.CONNECTION -> {
                drawRoundRect(color, p(4, 4), Size(16 * scale, 7 * scale), CornerRadius(2 * scale), style = Stroke(1.7f * scale))
                drawRoundRect(color, p(4, 13), Size(16 * scale, 7 * scale), CornerRadius(2 * scale), style = Stroke(1.7f * scale))
                drawCircle(color, scale, p(8, 8))
                drawCircle(color, scale, p(8, 17))
            }
            Glyph.LOGOUT -> {
                line(11, 4, 4, 4)
                line(4, 4, 4, 20)
                line(4, 20, 11, 20)
                line(9, 12, 21, 12)
                line(17, 8, 21, 12)
                line(17, 16, 21, 12)
            }
            Glyph.REFRESH -> {
                val path = Path().apply {
                    arcTo(Rect(p(5, 5), p(19, 19)), 45f, 298f, true)
                    lineTo(p(19, 5).x, p(19, 5).y)
                    moveTo(p(19, 10).x, p(19, 10).y)
                    lineTo(p(14, 10).x, p(14, 10).y)
                }
                drawPath(path, color, style = Stroke(1.8f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Glyph.MORE -> listOf(5, 12, 19).forEach { drawCircle(color, 1.5f * scale, p(it, 12)) }
        }
    }
}

@Composable
internal fun EventlyNavigation(current: Tab, select: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Lilac)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .selectableGroup(),
    ) {
        Tab.entries.forEach { tab ->
            val active = current == tab
            Column(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .selectable(
                        selected = active, interactionSource = null, indication = null,
                        role = Role.Tab, onClick = { select(tab) },
                    ).padding(bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Spacer(
                    Modifier.width(22.dp).height(3.dp)
                        .background(if (active) Pistachio else Color.Transparent, RoundedCornerShape(2.dp)),
                )
                EventlyIcon(
                    icon = when (tab) {
                        Tab.EVENTS -> Glyph.CALENDAR
                        Tab.FAVORITES -> Glyph.BOOKMARK
                        Tab.RECOMMENDATIONS -> Glyph.SPARK
                    },
                    color = if (active) Ink else MaterialTheme.colorScheme.onSurfaceVariant,
                    filled = active && tab == Tab.FAVORITES,
                    iconSize = 27.dp,
                )
                Text(
                    tab.title, style = MaterialTheme.typography.labelMedium,
                    color = if (active) Ink else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun PageTitle(title: String, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(Plum, RoundedCornerShape(22.dp))
            .padding(start = 18.dp, end = if (action == null) 18.dp else 8.dp, top = 7.dp, bottom = 7.dp)
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
        action?.invoke()
    }
}

@Composable
internal fun RefreshButton(description: String, busy: Boolean, refresh: () -> Unit, color: Color = Plum) {
    IconButton(onClick = refresh, enabled = !busy) {
        EventlyIcon(Glyph.REFRESH, if (busy) color.copy(alpha = 0.45f) else color, description = description)
    }
}

@Composable
internal fun FavoriteButton(event: Event, screen: EventlyState, toggle: (Event) -> Unit) {
    val saved = screen.favorites.data?.any { it.id == event.id } == true
    val changing = event.id in screen.favoriteChanges
    IconButton(
        onClick = { toggle(event) },
        enabled = !changing && !screen.signingIn && (!screen.signedIn || !screen.favorites.busy),
    ) {
        EventlyIcon(
            Glyph.BOOKMARK,
            color = if (changing) Color(0xFF827D85) else Ink,
            filled = saved,
            description = when {
                changing -> "Обновляем избранное"
                saved -> "Убрать из избранного"
                else -> "В избранное"
            },
        )
    }
}

@Composable
internal fun EventRow(
    event: Event,
    screen: EventlyState,
    open: (String) -> Unit,
    toggle: (Event) -> Unit,
    reason: String? = null,
) {
    Surface(shape = RoundedCornerShape(16.dp), color = Panel, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clickable(onClick = { open(event.id) }).padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (reason == null && event.startTime != null) {
                        Text(event.startTime.take(5), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        val subtitle = reason ?: listOfNotNull(event.location, event.priceLabel().takeIf { it.isNotBlank() }).joinToString(" · ")
                        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                FavoriteButton(event, screen, toggle)
            }
            screen.favoriteErrors[event.id]?.let { InlineError(it, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) }
        }
    }
}

@Composable
internal fun Feedback(
    title: String, description: String? = null, action: String? = null, retry: (() -> Unit)? = null,
    card: Boolean = false,
) {
    val modifier = Modifier.fillMaxWidth()
        .then(if (card) Modifier.background(Panel, RoundedCornerShape(18.dp)) else Modifier)
    Column(
        modifier.padding(vertical = if (card) 16.dp else 22.dp, horizontal = if (card) 18.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (description != null) {
            Text(description, Modifier.padding(top = 5.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        if (action != null && retry != null) TextButton(onClick = retry) { Text(action, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
internal fun InlineError(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
internal fun Progress(label: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        SmallProgress()
        Text(label, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun SmallProgress(color: Color = Plum) {
    CircularProgressIndicator(Modifier.size(17.dp), color = color, strokeWidth = 2.dp)
}

@Composable
internal fun PrimaryAction(label: String, enabled: Boolean, run: () -> Unit, green: Boolean = false) {
    Button(
        onClick = run,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (green) Pistachio else Plum, contentColor = if (green) Ink else Color.White),
        modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

private val monthNames = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
internal val shortDays = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")
private val weekdays = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")

internal fun LocalDate.displayDate(includeWeekday: Boolean = true): String {
    val label = "$day ${monthNames[month.ordinal]}"
    return if (includeWeekday) "${weekdays[dayOfWeek.ordinal]}, $label" else label
}

internal fun Event.priceLabel(): String {
    return priceDescription?.takeIf(String::isNotBlank) ?: when (minPrice) {
        null -> "Цена не указана"
        0.0 -> "Бесплатно"
        else -> "от ${minPrice.toString().removeSuffix(".0")} ₽"
    }
}
