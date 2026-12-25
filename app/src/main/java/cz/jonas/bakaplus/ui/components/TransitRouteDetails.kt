package cz.jonas.bakaplus.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tram
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.TransitLeg
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val detailsZone: ZoneId = ZoneId.of("Europe/Prague")
private val detailsTimeFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())
private val idosDateFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(detailsZone)
private val idosTimeFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(detailsZone)
private val detailsDistrictRegex = Regex(",\\s*(okr\\.|okres)\\s+.*$", RegexOption.IGNORE_CASE)
private val detailsCommaRegex = Regex("\\s*,\\s*")

private val WalkAccent = Color(0xFFF59E0B)
private val RailAccent = Color(0xFF06B6D4)
private val TramAccent = Color(0xFF8B5CF6)
private val WalkCardDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
private val LegendDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

internal fun transitModeLabel(mode: String): String = when {
    mode.contains("RAIL", true) || mode.contains("TRAIN", true) -> "Vlak"
    mode.contains("TRAM", true) -> "Tramvaj"
    mode.contains("SUBWAY", true) || mode.contains("METRO", true) -> "Metro"
    mode.contains("TROLLEY", true) -> "Trolejbus"
    mode.contains("WALK", true) -> "Chůze"
    else -> "Autobus"
}

internal fun transitModeIcon(mode: String, isWalk: Boolean): ImageVector = when {
    isWalk || mode.contains("WALK", true) -> Icons.AutoMirrored.Rounded.DirectionsWalk
    mode.contains("RAIL", true) || mode.contains("TRAIN", true) -> Icons.Rounded.Train
    mode.contains("TRAM", true) -> Icons.Rounded.Tram
    else -> Icons.Rounded.DirectionsBus
}

internal fun transitModeColor(mode: String, isWalk: Boolean, busAccent: Color): Color = when {
    isWalk || mode.contains("WALK", true) -> WalkAccent
    mode.contains("RAIL", true) || mode.contains("TRAIN", true) -> RailAccent
    mode.contains("TRAM", true) -> TramAccent
    else -> busAccent
}

private fun formatDetailsTime(iso: String): String = runCatching {
    detailsTimeFmt.format(Instant.parse(iso))
}.getOrDefault("--:--")

private fun formatDetailsStop(name: String): String {
    val clean = name.trim()
    if (clean.isEmpty()) return ""
    return clean
        .replace(detailsDistrictRegex, "")
        .replace(detailsCommaRegex, ", ")
        .trim()
        .ifBlank { clean }
}

private fun detailsLegMinutes(startIso: String, endIso: String): Int = runCatching {
    ChronoUnit.MINUTES.between(Instant.parse(startIso), Instant.parse(endIso)).toInt().coerceAtLeast(1)
}.getOrDefault(1)

private fun detailsWaitMinutes(endIso: String, nextStartIso: String): Int? = runCatching {
    ChronoUnit.MINUTES.between(Instant.parse(endIso), Instant.parse(nextStartIso)).toInt()
}.getOrNull()

private fun buildConnectionIdosUrl(conn: TransitConnection, isSlovak: Boolean): String? {
    val from = conn.firstStopName.ifBlank { conn.legs.firstOrNull { !it.isWalk }?.from.orEmpty() }.trim()
    val to = conn.lastStopName.ifBlank { conn.legs.lastOrNull { !it.isWalk }?.to.orEmpty() }.trim()
    if (from.isEmpty() || to.isEmpty()) return null
    val boardIso = conn.firstBoardTime.ifBlank { conn.startTime }
    val instant = runCatching { Instant.parse(boardIso) }.getOrNull() ?: Instant.now()
    val fEnc = URLEncoder.encode(from, "UTF-8")
    val tEnc = URLEncoder.encode(to, "UTF-8")
    val dateEnc = URLEncoder.encode(idosDateFmt.format(instant), "UTF-8")
    val timeEnc = URLEncoder.encode(idosTimeFmt.format(instant), "UTF-8")
    val base = if (isSlovak) "https://cp.sk/vlakbusmhd/spojenie/" else "https://idos.cz/vlakyautobusymhdvse/spojeni/"
    return "$base?f=$fEnc&t=$tEnc&date=$dateEnc&time=$timeEnc"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransitRouteDetails(
    legs: List<TransitLeg>,
    connection: TransitConnection? = null,
    isSlovak: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sem = LocalStudentColors.current
    val context = LocalContext.current
    val surfaceBg = if (sem.isDark) Color(0xFF0B0C10) else Color(0xFFF8FAFC)
    val dotRingColor = surfaceBg

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaceBg, RoundedCornerShape(12.dp))
            .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick visual legend/strip distinguishing rides, walks, and transfers
        val nonEmptyLegs = legs.filter { !it.isWalk || detailsLegMinutes(it.startTime, it.endTime) >= 1 }
        if (nonEmptyLegs.any { it.isWalk } || nonEmptyLegs.count { !it.isWalk } > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LegendChip(color = sem.accentBlue, label = "Jízda", dashed = false)
                if (nonEmptyLegs.any { it.isWalk }) {
                    LegendChip(color = WalkAccent, label = "Chůze pěšky", dashed = true)
                }
                if (nonEmptyLegs.count { !it.isWalk } > 1) {
                    LegendChip(color = MiuixTheme.colorScheme.onSurfaceVariantSummary, label = "Přestup", icon = Icons.Rounded.SwapHoriz)
                }
            }
        }

        legs.forEachIndexed { idx, leg ->
            if (leg.isWalk) {
                val mins = remember(leg.startTime, leg.endTime) { detailsLegMinutes(leg.startTime, leg.endTime) }
                val prevTransit = legs.take(idx).lastOrNull { !it.isWalk }
                val nextTransit = legs.drop(idx + 1).firstOrNull { !it.isWalk }
                val isTransferWalk = prevTransit != null && nextTransit != null
                val waitMin = if (isTransferWalk) {
                    detailsWaitMinutes(prevTransit.endTime, nextTransit.startTime)?.coerceAtLeast(mins)
                } else null
                val dashColor = WalkAccent.copy(alpha = 0.55f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WalkAccent.copy(alpha = if (sem.isDark) 0.11f else 0.08f), RoundedCornerShape(10.dp))
                        .drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(10.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = WalkCardDashEffect
                                )
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(WalkAccent.copy(alpha = 0.18f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = WalkAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = buildString {
                                append(if (isTransferWalk) "Přestup · Chůze pěšky" else "Chůze pěšky")
                                append(" · $mins min")
                                leg.distanceM?.takeIf { it > 0 }?.let { append(" · $it m") }
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = WalkAccent
                        )
                        val fromTxt = formatDetailsStop(leg.from)
                        val toTxt = formatDetailsStop(leg.to)
                        val sub = buildString {
                            if (fromTxt.isNotBlank() || toTxt.isNotBlank()) append("$fromTxt → $toTxt")
                            if (waitMin != null && waitMin > mins) {
                                if (isNotEmpty()) append(" · ")
                                append("celkem na přestup $waitMin min")
                            }
                        }
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                val stops = remember(leg.intermediateStops) { leg.intermediateStops.filter { it.name.isNotBlank() } }
                val mins = remember(leg.startTime, leg.endTime) { detailsLegMinutes(leg.startTime, leg.endTime) }
                val legIcon = transitModeIcon(leg.mode, false)
                val accent = transitModeColor(leg.mode, false, sem.accentBlue)
                val modeName = transitModeLabel(leg.mode)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Boarding stop row
                    TimelineRow(
                        showTopLine = false,
                        showBottomLine = true,
                        lineColor = accent.copy(alpha = 0.65f),
                        dot = {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .background(accent, CircleShape)
                                    .border(1.5.dp, dotRingColor, CircleShape)
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDetailsTime(leg.startTime),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                SmallBadge("Nástup", accent.copy(alpha = 0.14f), accent)
                                if (leg.track.isNotBlank()) {
                                    SmallBadge("St. ${leg.track}", MiuixTheme.colorScheme.surfaceContainerHigh, MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                                if (leg.delayMin > 0) {
                                    SmallBadge("+${leg.delayMin} min", sem.warning.copy(alpha = 0.18f), sem.warning)
                                } else if (leg.realTime) {
                                    SmallBadge("živě", sem.positive.copy(alpha = 0.16f), sem.positive)
                                }
                            }
                            Text(
                                text = formatDetailsStop(leg.from).ifBlank { "Výchozí zastávka" },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Line / direction / duration / agency row
                    TimelineRow(
                        showTopLine = true,
                        showBottomLine = true,
                        lineColor = accent.copy(alpha = 0.65f),
                        dot = {
                            Box(modifier = Modifier.size(10.dp))
                        }
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 1.dp, bottom = if (stops.isNotEmpty()) 6.dp else 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = legIcon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$modeName · ${leg.line.ifBlank { modeName }}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accent
                                )
                            }
                            if (leg.headsign.isNotBlank()) {
                                Text(
                                    text = "Směr ${leg.headsign}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            Text(
                                text = buildString {
                                    append("· $mins min")
                                    if (stops.isNotEmpty()) append(" · ${stops.size + 1} zast.")
                                    if (leg.agencyName.isNotBlank()) append(" · ${leg.agencyName}")
                                },
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Intermediate stops
                    stops.forEach { stop ->
                        val stopTime = stop.time.ifBlank { stop.departure.ifBlank { stop.arrival } }
                        TimelineRow(
                            showTopLine = true,
                            showBottomLine = true,
                            lineColor = accent.copy(alpha = 0.65f),
                            dot = {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(accent.copy(alpha = 0.85f), CircleShape)
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (stopTime.isNotBlank()) {
                                    Text(
                                        text = formatDetailsTime(stopTime),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.width(38.dp)
                                    )
                                }
                                Text(
                                    text = formatDetailsStop(stop.name),
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                                    modifier = Modifier.weight(1f)
                                )
                                if (stop.track.isNotBlank()) {
                                    SmallBadge(
                                        "St. ${stop.track}",
                                        MiuixTheme.colorScheme.surfaceContainerHigh,
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                    }

                    // Alighting stop row
                    TimelineRow(
                        showTopLine = true,
                        showBottomLine = false,
                        lineColor = accent.copy(alpha = 0.65f),
                        dot = {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .background(dotRingColor, CircleShape)
                                    .border(2.5.dp, accent, CircleShape)
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDetailsTime(leg.endTime),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                SmallBadge(
                                    "Výstup",
                                    MiuixTheme.colorScheme.surfaceContainerHigh,
                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                if (leg.toTrack.isNotBlank()) {
                                    SmallBadge("St. ${leg.toTrack}", MiuixTheme.colorScheme.surfaceContainerHigh, MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                            }
                            Text(
                                text = formatDetailsStop(leg.to).ifBlank { "Cílová zastávka" },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Explicit transfer indicator between consecutive transit legs (no explicit walk leg)
            val nextLeg = legs.getOrNull(idx + 1)
            if (!leg.isWalk && nextLeg != null && !nextLeg.isWalk) {
                val waitMin = detailsWaitMinutes(leg.endTime, nextLeg.startTime)?.coerceAtLeast(0)
                val tight = waitMin != null && waitMin <= 4
                val waitColor = if (tight) WalkAccent else MiuixTheme.colorScheme.onSurfaceVariantSummary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (tight) WalkAccent.copy(alpha = 0.14f)
                            else MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                            RoundedCornerShape(9.dp)
                        )
                        .border(
                            1.dp,
                            if (tight) WalkAccent.copy(alpha = 0.35f) else MiuixTheme.colorScheme.outline.copy(alpha = 0.12f),
                            RoundedCornerShape(9.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = waitColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            waitMin != null && tight -> "Přestup · čekání $waitMin min (těsný!)"
                            waitMin != null -> "Přestup · čekání $waitMin min"
                            else -> "Přestup"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = waitColor
                    )
                }
            }
        }

        // Exact IDOS / cp.sk fare & ticket link (Transitous does not expose CZ/SK carrier fares)
        val priceUrl = remember(connection, isSlovak) {
            connection?.let { buildConnectionIdosUrl(it, isSlovak) }
        }
        if (priceUrl != null) {
            val portalName = if (isSlovak) "cp.sk" else "IDOS"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(priceUrl)))
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = sem.accentBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Zjistit cenu a jízdenku na $portalName",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
    dashed: Boolean = false,
    icon: ImageVector? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        } else {
            Canvas(modifier = Modifier.width(12.dp).height(4.dp)) {
                drawLine(
                    color = color,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 3.dp.toPx(),
                    pathEffect = if (dashed) LegendDashEffect else null
                )
            }
        }
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
private fun TimelineRow(
    showTopLine: Boolean,
    showBottomLine: Boolean,
    lineColor: Color,
    dot: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(4.dp)
                        .background(if (showTopLine) lineColor else Color.Transparent)
                )
                Box(
                    modifier = Modifier.size(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    dot()
                }
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .weight(1f)
                        .background(if (showBottomLine) lineColor else Color.Transparent)
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

@Composable
private fun SmallBadge(
    text: String,
    bg: Color,
    fg: Color
) {
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}
