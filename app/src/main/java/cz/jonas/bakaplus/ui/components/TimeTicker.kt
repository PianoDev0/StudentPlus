package cz.jonas.bakaplus.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Vrací aktuální čas zaokrouhlený na minutu a automaticky se aktualizuje
 * přesně na přelomu každé minuty a okamžitě při návratu aplikace do popředí (ON_RESUME).
 */
@Composable
fun rememberCurrentMinute(): Instant {
    var nowMinute by remember {
        mutableStateOf(Instant.now().truncatedTo(ChronoUnit.MINUTES))
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                nowMinute = Instant.now().truncatedTo(ChronoUnit.MINUTES)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val now = Instant.now()
            val truncated = now.truncatedTo(ChronoUnit.MINUTES)
            if (nowMinute != truncated) {
                nowMinute = truncated
            }
            val delayMs = (60_000L - (now.toEpochMilli() % 60_000L) + 150L).coerceAtLeast(500L)
            delay(delayMs)
        }
    }

    return nowMinute
}
