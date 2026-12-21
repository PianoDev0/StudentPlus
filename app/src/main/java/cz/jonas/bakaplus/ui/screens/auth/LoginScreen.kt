package cz.jonas.bakaplus.ui.screens.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.SchoolInfo
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LoginScreen(
    uiState: AppUiState,
    initialMode: Int = 0,
    onLoadSchools: () -> Unit,
    onLoginCentral: (String, String) -> Unit,
    onRegisterCentral: (String, String, String, String) -> Unit,
    onLoginOneTime: (baseUrl: String, username: String, password: String, provider: String) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) { onLoadSchools() }

    var mode by remember(initialMode) { mutableIntStateOf(initialMode) } // 0 = Student+, 1 = Registrace, 2 = Jednorázově
    var identifier by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var schoolSearch by remember { mutableStateOf("") }
    var selectedSchool by remember { mutableStateOf<SchoolInfo?>(null) }
    var provider by remember { mutableStateOf("bakalari") }

    val filteredSchools = remember(uiState.schools, schoolSearch) {
        val q = schoolSearch.trim().lowercase()
        if (q.length < 2) emptyList()
        else uiState.schools.filter {
            it.name.lowercase().contains(q) || it.city.lowercase().contains(q) || it.url.lowercase().contains(q)
        }.take(25)
    }

    Scaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            if (onCancel != null) {
                Text(
                    text = "← Zpět do aplikace",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3B82F6),
                    modifier = Modifier.clickable { onCancel() }.padding(vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Student+",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MiuixTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2563EB)
                ) {
                    Text(
                        text = "NATIVE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Nativní rozvrh, známky, úkoly a Komens bez WebView",
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Účet Student+", "Registrace", "Jednorázově").forEachIndexed { idx, label ->
                    val active = mode == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { mode = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (mode) {
                        0 -> {
                            TextField(
                                value = identifier,
                                onValueChange = { identifier = it },
                                label = "E-mail nebo uživatelské jméno",
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Heslo",
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        1 -> {
                            TextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = "Zobrazované jméno",
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = username,
                                onValueChange = { username = it },
                                label = "Uživatelské jméno",
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = email,
                                onValueChange = { email = it },
                                label = "E-mail",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Heslo",
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("bakalari" to "Bakaláři", "edupage" to "EduPage").forEach { (id, title) ->
                                    val selected = provider == id
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { provider = id },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                                        )
                                    }
                                }
                            }
                            if (provider == "bakalari") {
                                TextField(
                                    value = selectedSchool?.name ?: schoolSearch,
                                    onValueChange = {
                                        selectedSchool = null
                                        schoolSearch = it
                                    },
                                    label = "Vyhledej školu nebo město",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (filteredSchools.isNotEmpty() && selectedSchool == null) {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 180.dp)
                                    ) {
                                        items(filteredSchools, key = { it.url + it.name }) { school ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedSchool = school
                                                        schoolSearch = school.name
                                                    }
                                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                            ) {
                                                Text(school.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                if (school.city.isNotBlank()) {
                                                    Text(
                                                        school.city,
                                                        fontSize = 11.sp,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            TextField(
                                value = username,
                                onValueChange = { username = it },
                                label = if (provider == "edupage") "E-mail / jméno EduPage" else "Školní login",
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Školní heslo",
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (!uiState.authError.isNullOrBlank()) {
                        Text(
                            text = uiState.authError,
                            color = Color(0xFFEF4444),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            when (mode) {
                                0 -> onLoginCentral(identifier, password)
                                1 -> onRegisterCentral(email, username, password, displayName)
                                else -> onLoginOneTime(
                                    selectedSchool?.url ?: schoolSearch,
                                    username,
                                    password,
                                    provider
                                )
                            }
                        },
                        enabled = !uiState.authLoading,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                uiState.authLoading -> "Přihlašování…"
                                mode == 0 -> "Přihlásit se"
                                mode == 1 -> "Vytvořit účet"
                                else -> "Přihlásit se ke škole"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
