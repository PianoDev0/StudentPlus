package cz.jonas.bakaplus.ui.screens.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.navigation.LocalNavigator
import cz.jonas.bakaplus.ui.navigation.Route
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private data class MenuTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val route: Route
)

@Composable
fun MenuPage(
    uiState: AppUiState,
    bottomPadding: PaddingValues
) {
    val navigator = LocalNavigator.current

    val tiles = listOf(
        MenuTile(
            title = "Komens",
            subtitle = if (uiState.unreadMessagesCount > 0) "${uiState.unreadMessagesCount} nepřečtených" else "Zprávy a nástěnka",
            icon = Icons.Rounded.Email,
            tint = Color(0xFF3B82F6),
            route = Route.Komens
        ),
        MenuTile(
            title = "Absence",
            subtitle = "Přehled docházky",
            icon = Icons.Rounded.EventBusy,
            tint = Color(0xFFF59E0B),
            route = Route.Absence
        ),
        MenuTile(
            title = "Vysvědčení",
            subtitle = "${uiState.certificates.size} období",
            icon = Icons.Rounded.School,
            tint = Color(0xFF8B5CF6),
            route = Route.Certificates
        ),
        MenuTile(
            title = "Opatření",
            subtitle = "${uiState.measures.size} záznamů",
            icon = Icons.Rounded.Star,
            tint = Color(0xFF10B981),
            route = Route.Measures
        ),
        MenuTile(
            title = "Jídelna",
            subtitle = if (uiState.stravaSummary.isLinked) "Strava #${uiState.stravaSummary.cislo}" else "Strava.cz / EduPage",
            icon = Icons.Rounded.Restaurant,
            tint = Color(0xFFF97316),
            route = Route.Strava
        ),
        MenuTile(
            title = "Učivo",
            subtitle = "Probrané hodiny a témata",
            icon = Icons.Rounded.History,
            tint = Color(0xFF6366F1),
            route = Route.History
        ),
        MenuTile(
            title = "Omluvenky",
            subtitle = "Odeslat a přehled absencí",
            icon = Icons.Rounded.EditNote,
            tint = Color(0xFFEC4899),
            route = Route.Omluvenky
        ),
        MenuTile(
            title = "Školní účty",
            subtitle = "${uiState.linkedAccounts.size} připojených",
            icon = Icons.Rounded.AccountCircle,
            tint = Color(0xFF06B6D4),
            route = Route.Accounts
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tiles.chunked(2).size) { rowIdx ->
            val pair = tiles.chunked(2)[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { tile ->
                    FastCard(
                        modifier = Modifier.weight(1f),
                        onClick = { navigator.push(tile.route) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tile.tint.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = tile.tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(tile.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Text(
                                    text = tile.subtitle,
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Text(
                text = "Aplikace",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(6.dp))
            FastCard(modifier = Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = "Nastavení",
                    summary = "Vzhled AMOLED, notifikace, widgety, účty a aktualizace",
                    startAction = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    },
                    onClick = { navigator.push(Route.Settings) }
                )
                ArrowPreference(
                    title = "O aplikaci",
                    summary = "Student+ Native • MIUIX UI",
                    startAction = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    },
                    onClick = { navigator.push(Route.About) }
                )
            }
        }

        if (!uiState.hideTips) {
            item(key = "did_you_know_tip") {
                val tips = remember {
                    listOf(
                        "Rozvrh" to ("Rychlé přepnutí na stálý rozvrh" to "Na Přehledu můžeš kdykoli přepnout mezi aktuálním týdnem se suplováním a stálým rozvrhem."),
                        "Ovládání" to ("Okna zavřeš tažením dolů" to "Když otevřeš detail hodiny, známky, zprávy nebo vysvědčení, stačí sheet stáhnout prstem dolů."),
                        "Komunikace" to ("Nástěnka v Komens" to "Školní oznámení z nástěnky najdeš v Menu → Komens na samostatné záložce Nástěnka."),
                        "Známky" to ("Předvídač a vyškrtávání" to "Rozklikni předmět ve Známkách a vyzkoušej si, jak nová nebo vyškrtnutá známka změní průměr."),
                        "Absence" to ("Zameškané hodiny podle předmětů" to "Sekce Absence v Menu ti kromě dnů ukáže i procenta absence rozpočítaná po předmětech.")
                    )
                }
                var tipIndex by remember { mutableIntStateOf(0) }
                val (tag, contentPair) = tips[tipIndex % tips.size]
                FastCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { tipIndex = (tipIndex + 1) % tips.size }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Víš, že…? • $tag",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF59E0B)
                                )
                            }
                            Text(
                                text = "Další tip →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        Text(contentPair.first, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = contentPair.second,
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }
        }
    }
}
