package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Science
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon

@Immutable
data class SubjectVisual(
    val icon: ImageVector,
    val tint: Color
)

fun getSubjectVisual(subjectName: String): SubjectVisual {
    val n = subjectName.lowercase()
    return when {
        n.contains("mat") || n.contains("fyz") || n.contains("ekonom") || n.contains("účet") ->
            SubjectVisual(Icons.Rounded.Calculate, Color(0xFF3B82F6))
        n.contains("čes") || n.contains("ces") || n.contains("lit") || n.contains("čj") || n.contains("jazyk") ->
            SubjectVisual(Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFF43F5E))
        n.contains("děj") || n.contains("dej") || n.contains("his") ->
            SubjectVisual(Icons.Rounded.HistoryEdu, Color(0xFFF59E0B))
        n.contains("ang") || n.contains("něm") || n.contains("nem") || n.contains("rus") ||
            n.contains("fra") || n.contains("špa") || n.contains("spa") || n.contains("ciz") ->
            SubjectVisual(Icons.Rounded.Language, Color(0xFF10B981))
        n.contains("che") ->
            SubjectVisual(Icons.Rounded.Science, Color(0xFF14B8A6))
        n.contains("bio") || n.contains("přír") || n.contains("prir") || n.contains("pří") || n.contains("pri") || n.contains("eko") ->
            SubjectVisual(Icons.Rounded.Eco, Color(0xFF14B8A6))
        n.contains("inf") || n.contains("výp") || n.contains("vyp") || n.contains("prg") ||
            n.contains("it") || n.contains("ict") || n.contains("dig") || n.contains("web") ->
            SubjectVisual(Icons.Rounded.Code, Color(0xFF8B5CF6))
        n.contains("tě") || n.contains("te") && n.contains("vý") || n == "tv" || n.contains("spor") || n.contains("těl") ->
            SubjectVisual(Icons.Rounded.DirectionsRun, Color(0xFFF97316))
        n.contains("zem") || n.contains("geo") ->
            SubjectVisual(Icons.Rounded.Map, Color(0xFF0EA5E9))
        n.contains("hud") || n.contains("hv") || n.contains("zpěv") ->
            SubjectVisual(Icons.Rounded.MusicNote, Color(0xFFEC4899))
        n.contains("výtv") || n.contains("vytv") || n.contains("vv") || n.contains("uměn") || n.contains("design") ->
            SubjectVisual(Icons.Rounded.Brush, Color(0xFFD946EF))
        n.contains("obč") || n.contains("obc") || n.contains("spol") || n.contains("zsv") || n.contains("práv") ->
            SubjectVisual(Icons.Rounded.Gavel, Color(0xFF6366F1))
        else -> SubjectVisual(Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF3B82F6))
    }
}

@Composable
fun SubjectIconBadge(
    subjectName: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val visual = getSubjectVisual(subjectName)
    Box(
        modifier = modifier
            .size(size)
            .background(visual.tint.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.tint,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}
