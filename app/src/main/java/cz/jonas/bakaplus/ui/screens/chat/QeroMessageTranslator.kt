package cz.jonas.bakaplus.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Immutable
sealed interface QeroTranslationState {
    data class Loading(val label: String, val targetCode: String) : QeroTranslationState
    data class Success(
        val translatedText: String,
        val sourceCode: String,
        val targetCode: String
    ) : QeroTranslationState
    data class Error(val message: String, val targetCode: String) : QeroTranslationState
}

/**
 * 100% on-device message translator powered by Google ML Kit.
 * Private chat messages never leave the user's phone.
 */
object QeroMessageTranslator {

    val QUICK_TARGETS: List<Pair<String, String>> = listOf(
        "cs" to "CS",
        "en" to "EN",
        "sk" to "SK",
        "de" to "DE",
        "pl" to "PL",
        "es" to "ES",
        "fr" to "FR",
        "uk" to "UK",
        "ru" to "RU"
    )

    suspend fun translate(
        rawText: String,
        forcedTargetCode: String? = null,
        onProgress: (String, String) -> Unit
    ): QeroTranslationState {
        val text = rawText.trim()
        if (text.isBlank()) {
            return QeroTranslationState.Error("Zpráva nemá text k přeložení.", forcedTargetCode ?: "cs")
        }

        val initialTarget = forcedTargetCode?.lowercase() ?: "cs"
        onProgress("Rozpoznávám jazyk…", initialTarget)

        val detectedBcp = runCatching { identifyLanguage(text) }.getOrDefault("und")
        val sourceMlKit = TranslateLanguage.fromLanguageTag(detectedBcp)
            ?: if (detectedBcp == "und") TranslateLanguage.ENGLISH else null
        val sourceCode = sourceMlKit ?: detectedBcp.take(2).lowercase()

        if (sourceMlKit == null) {
            return QeroTranslationState.Error(
                "Jazyk „${detectedBcp.uppercase()}“ zatím není podporován.",
                initialTarget
            )
        }

        val targetCode = forcedTargetCode?.lowercase()
            ?: if (sourceMlKit == TranslateLanguage.CZECH) TranslateLanguage.ENGLISH else TranslateLanguage.CZECH
        val targetMlKit = TranslateLanguage.fromLanguageTag(targetCode)
            ?: return QeroTranslationState.Error("Cílový jazyk není podporován.", targetCode)

        if (sourceMlKit == targetMlKit) {
            return QeroTranslationState.Success(
                translatedText = text,
                sourceCode = sourceCode.uppercase(),
                targetCode = targetCode.uppercase()
            )
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceMlKit)
            .setTargetLanguage(targetMlKit)
            .build()
        val translator = Translation.getClient(options)

        return try {
            onProgress(
                "Stahuji překlad (${sourceCode.uppercase()} → ${targetCode.uppercase()})…",
                targetCode
            )
            downloadModel(translator)
            onProgress("Překládám…", targetCode)
            val result = executeTranslate(translator, text)
            QeroTranslationState.Success(
                translatedText = result,
                sourceCode = sourceCode.uppercase(),
                targetCode = targetCode.uppercase()
            )
        } catch (t: Throwable) {
            QeroTranslationState.Error(
                message = "Překlad se nezdařil. Zkontroluj připojení pro stažení modelu.",
                targetCode = targetCode
            )
        } finally {
            runCatching { translator.close() }
        }
    }

    private suspend fun identifyLanguage(text: String): String = suspendCancellableCoroutine { cont ->
        val client = LanguageIdentification.getClient()
        client.identifyLanguage(text)
            .addOnSuccessListener { code ->
                runCatching { client.close() }
                if (cont.isActive) cont.resume(code ?: "und")
            }
            .addOnFailureListener { err ->
                runCatching { client.close() }
                if (cont.isActive) cont.resumeWithException(err)
            }
    }

    private suspend fun downloadModel(translator: com.google.mlkit.nl.translate.Translator) =
        suspendCancellableCoroutine<Unit> { cont ->
            val conditions = DownloadConditions.Builder().build()
            translator.downloadModelIfNeeded(conditions)
                .addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
                .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
        }

    private suspend fun executeTranslate(
        translator: com.google.mlkit.nl.translate.Translator,
        text: String
    ): String = suspendCancellableCoroutine { cont ->
        translator.translate(text)
            .addOnSuccessListener { translated -> if (cont.isActive) cont.resume(translated) }
            .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
    }
}

@Composable
fun QeroInlineTranslationCard(
    state: QeroTranslationState,
    isDark: Boolean,
    isMine: Boolean,
    onSelectTarget: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surface = MiuixTheme.colorScheme.surfaceContainerHigh
    val border = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)
    val onSurface = MiuixTheme.colorScheme.onSurface
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 160.dp, max = 276.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(surface, RoundedCornerShape(12.dp))
                .border(1.dp, border, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = muted,
                        modifier = Modifier.size(13.dp)
                    )
                    val headerText = when (state) {
                        is QeroTranslationState.Loading -> state.label
                        is QeroTranslationState.Success -> "${state.sourceCode} → ${state.targetCode} · v zařízení"
                        is QeroTranslationState.Error -> "Překlad"
                    }
                    Text(
                        text = headerText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = muted
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state is QeroTranslationState.Success) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onCopy(state.translatedText) }
                                .padding(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Kopírovat překlad",
                                tint = muted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onDismiss() }
                            .padding(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Skrýt překlad",
                            tint = muted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            when (state) {
                is QeroTranslationState.Loading -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 1.6.dp,
                            color = onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = state.label,
                            fontSize = 12.sp,
                            color = muted
                        )
                    }
                }
                is QeroTranslationState.Success -> {
                    Text(
                        text = state.translatedText,
                        fontSize = 12.5.sp,
                        color = onSurface
                    )
                }
                is QeroTranslationState.Error -> {
                    Text(
                        text = state.message,
                        fontSize = 11.5.sp,
                        color = muted
                    )
                }
            }

            val activeTarget = when (state) {
                is QeroTranslationState.Loading -> state.targetCode.lowercase()
                is QeroTranslationState.Success -> state.targetCode.lowercase()
                is QeroTranslationState.Error -> state.targetCode.lowercase()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QeroMessageTranslator.QUICK_TARGETS.forEach { (code, label) ->
                    val selected = code == activeTarget
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (selected) onSurface.copy(alpha = if (isDark) 0.16f else 0.10f)
                                else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) onSurface.copy(alpha = 0.35f) else border,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectTarget(code) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) onSurface else muted
                        )
                    }
                }
            }
        }
    }
}
