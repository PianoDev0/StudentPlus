package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cz.jonas.bakaplus.R

/**
 * Splash loading screen 1:1 matching the original WebView app (activity_main.xml + SplashSpinnerSurfaceView):
 * pure black background, centered 144dp ic_stat_name logo, crisp white 40dp spinner 30dp underneath.
 */
@Composable
fun StudentLoadingScreen(message: String = "") {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_stat_name),
            contentDescription = "Student+",
            modifier = Modifier.size(144.dp)
        )
        CircularProgressIndicator(
            color = Color.White,
            trackColor = Color(0x24FFFFFF),
            strokeWidth = 2.6.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 122.dp)
                .size(40.dp)
        )
    }
}
