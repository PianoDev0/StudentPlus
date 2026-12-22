package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tram
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.TransitLeg
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val detailsTimeFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())
private val detailsDistrictRegex = Regex(",\\s*(okr\\.|okres)\\s+.*$", RegexOption.IGNORE_CASE)
private val detailsCommaRegex = Regex("\\s*,\\s*")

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransitRouteDetails(
    legs: List<TransitLeg>,
    modifier: Modifier = Modifier
) {
    val sem = LocalStudentColors.current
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
        legs.forEachIndexed { idx, leg ->
            if (leg.isWalk) {
                val mins = remember(leg.startTime, leg.endTime) { detailsLegMinutes(leg.startTime, leg.endTime) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (sem.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f),
                            RoundedCornerShape(9.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Přesun pěšky · $mins min${leg.distanceM?.takeIf { it > 0 }?.let { " · $it m" }.orEmpty()}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        val fromTxt = formatDetailsStop(leg.from)
                        val toTxt = formatDetailsStop(leg.to)
                        if (fromTxt.isNotBlank() || toTxt.isNotBlank()) {
                            Text(
                                text = "$fromTxt → $toTxt",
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
                val legIcon = when {
                    leg.mode.contains("RAIL", true) || leg.mode.contains("TRAIN", true) -> Icons.Rounded.Train
                    leg.mode.contains("TRAM", true) -> Icons.Rounded.Tram
                    else -> Icons.Rounded.DirectionsBus
                }
                val accent = sem.accentBlue

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Boarding stop row
                    TimelineRow(
                        showTopLine = false,
                        showBottomLine = true,
                        lineColor = accent.copy(alpha = 0.45f),
                        dot = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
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
                        lineColor = accent.copy(alpha = 0.45f),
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
                                    text = leg.line.ifBlank { leg.mode },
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
                            lineColor = accent.copy(alpha = 0.45f),
                            dot = {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(accent.copy(alpha = 0.78f), CircleShape)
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
                        lineColor = accent.copy(alpha = 0.45f),
                        dot = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(dotRingColor, CircleShape)
                                    .border(2.dp, accent, CircleShape)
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

            // Wait indicator between consecutive transit legs without explicit walk leg
            val nextLeg = legs.getOrNull(idx + 1)
            if (!leg.isWalk && nextLeg != null && !nextLeg.isWalk) {
                val waitMin = detailsWaitMinutes(leg.endTime, nextLeg.startTime)?.coerceAtLeast(0)
                if (waitMin != null) {
                    val tight = waitMin <= 4
                    val waitColor = if (tight) Color(0xFFF59E0B) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (tight) Color(0xFFF59E0B).copy(alpha = 0.12f)
                                else MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = waitColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Přestup · čekání $waitMin min${if (tight) " (těsný)" else ""}",
                            fontSize = 11.sp,
                            fontWeight = if (tight) FontWeight.Bold else FontWeight.SemiBold,
                            color = waitColor
                        )
                    }
                }
            }
        }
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
                        .width(2.dp)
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
                        .width(2.dp)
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
