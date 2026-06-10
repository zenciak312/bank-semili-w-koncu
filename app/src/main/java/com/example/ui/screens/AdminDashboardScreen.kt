package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.BankAccount
import com.example.data.BankingRepository
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldTertiary
import com.example.ui.theme.NeonCyanSecondary

@Composable
fun AdminDashboardScreen(
    onLogout: () -> Unit
) {
    val accountsState by BankingRepository.accounts.collectAsState()
    var selectedAccountForEdit by remember { mutableStateOf<BankAccount?>(null) }
    val isDark by BankingRepository.isDarkMode.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var logoutPasswordConfirm by remember { mutableStateOf("") }
    var logoutPasswordError by remember { mutableStateOf<String?>(null) }

    val bgColor = if (isDark) Color(0xFF090A0F) else Color(0xFFF1F5F9)
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBgColor = if (isDark) Color(0xFF141624) else Color(0xFFFFFFFF)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = GoldTertiary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "KONSOLA ADMINISTRATORSKA",
                            color = GoldTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Zarządzanie Systemem",
                            color = textColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                IconButton(
                    onClick = {
                        logoutPasswordConfirm = ""
                        logoutPasswordError = null
                        showLogoutDialog = true
                    },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = if (isDark) Color(0xFF221111) else Color(0xFFFEE2E2))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Wyloguj",
                        tint = Color.Red
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Warning Banner
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF221A10) else Color(0xFFFEF3C7)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jesteś zalogowany jako administrator bazodanowy (Konto 11). Masz prawo bezpośredniego edytowania sald, podglądu poświadczeń oraz natychmiastowego powiadamiania użytkowników.",
                        color = if (isDark) Color(0xFFFFB300) else Color(0xFFB45309),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Account Listing Grid (Adaptive representation)
            Text(
                text = "WYKAZ WSZYSTKICH KONT KLIENTÓW (12):",
                color = subTextColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(accountsState) { account ->
                    AdminAccountCard(
                        account = account,
                        isDark = isDark,
                        textColor = textColor,
                        cardBgColor = cardBgColor,
                        subTextColor = subTextColor,
                        onEditClicked = { selectedAccountForEdit = account }
                    )
                }
            }
        }

        // Selected edit state
        if (selectedAccountForEdit != null) {
            AdminEditBalanceDialog(
                account = selectedAccountForEdit!!,
                isDark = isDark,
                dialogBgColor = cardBgColor,
                textColor = textColor,
                onDismiss = { selectedAccountForEdit = null },
                onSave = { semi, pln, title, description ->
                    BankingRepository.adminUpdateBalance(selectedAccountForEdit!!.login, semi, pln, title, description)
                    selectedAccountForEdit = null
                }
            )
        }

        // Admin Logout Password Confirmation dialog
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = {
                    Text(
                        text = "POTWIERDŹ HASŁO",
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        fontSize = 16.sp
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "Wprowadź swoje hasło dostępowe ('SEMILIa'), aby potwierdzić pełne wylogowanie z panelu administracyjnego.",
                            fontSize = 12.sp,
                            color = subTextColor,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        OutlinedTextField(
                            value = logoutPasswordConfirm,
                            onValueChange = {
                                logoutPasswordConfirm = it
                                logoutPasswordError = null
                            },
                            label = { Text("Hasło Administratora") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (logoutPasswordError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = logoutPasswordError ?: "",
                                color = Color.Red,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (logoutPasswordConfirm == "SEMILIa") {
                                showLogoutDialog = false
                                onLogout()
                            } else {
                                logoutPasswordError = "Niepoprawne hasło administratora!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Potwierdź i wyloguj", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Anuluj", color = subTextColor)
                    }
                },
                containerColor = cardBgColor
            )
        }
    }
}

@Composable
fun AdminAccountCard(
    account: BankAccount,
    isDark: Boolean,
    textColor: Color,
    cardBgColor: Color,
    subTextColor: Color,
    onEditClicked: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        shape = RoundedCornerShape(14.dp),
        border = if (!isDark) BorderStroke(1.dp, Color(0xFFE2E8F0)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = account.login.uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (account.isAdmin) GoldTertiary else if (account.isManagement) NeonCyanSecondary else textColor,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Hasło: ${account.passwordString}",
                        fontSize = 11.sp,
                        color = subTextColor
                    )
                }

                IconButton(
                    onClick = onEditClicked,
                    modifier = Modifier.size(32.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = if (isDark) Color(0xFF1E2135) else Color(0xFFF1F5F9))
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edytuj",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // SEMI Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("SEMI:", fontSize = 11.sp, color = subTextColor)
                Text(
                    text = String.format("%.2f", account.semiBalance),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary
                )
            }

            // PLN Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("PLN:", fontSize = 11.sp, color = subTextColor)
                Text(
                    text = String.format("%.2f", account.plnBalance),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyanSecondary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Role Badge
            if (account.isAdmin) {
                Box(
                    modifier = Modifier
                        .background(GoldTertiary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("ADMINISTRATOR", color = GoldTertiary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            } else if (account.isManagement) {
                Box(
                    modifier = Modifier
                        .background(NeonCyanSecondary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("ZARZĄD", color = NeonCyanSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
				}
            } else {
                Box(
                    modifier = Modifier
                        .background(if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("UZYTKOWNIK", color = subTextColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AdminEditBalanceDialog(
    account: BankAccount,
    isDark: Boolean,
    dialogBgColor: Color,
    textColor: Color,
    onDismiss: () -> Unit,
    onSave: (Double, Double, String, String) -> Unit
) {
    var editSemiString by remember { mutableStateOf(account.semiBalance.toString()) }
    var editPlnString by remember { mutableStateOf(account.plnBalance.toString()) }
    var editTitle by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    val userSemi = editSemiString.toDoubleOrNull() ?: -1.0
    val userPln = editPlnString.toDoubleOrNull() ?: -1.0

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (userSemi < 0.0 || userPln < 0.0) {
                        inputError = "Wartości sald muszą być nieujemnymi liczbami!"
                        return@Button
                    }
                    if (editTitle.trim().isBlank()) {
                        inputError = "Musisz uzupełnić 'Tytuł' dla powiadomienia odbiorcy!"
                        return@Button
                    }
                    if (editDescription.trim().isBlank()) {
                        inputError = "Musisz uzupełnić 'Opis' dla powiadomienia odbiorcy!"
                        return@Button
                    }
                    onSave(userSemi, userPln, editTitle.trim(), editDescription.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldTertiary)
            ) {
                Text("Zapisz korektę", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = if (isDark) Color.White.copy(alpha = 0.6f) else Color(0xFF64748B))
            }
        },
        title = {
            Text("KOREKTA PORTFELA: ${account.login.uppercase()}", fontWeight = FontWeight.Bold, color = textColor)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Możesz bezpośrednio nadpisać saldo SEMI oraz PLN tego użytkownika. Każda korekta automatycznie wyśle powiadomienie push na urządzenie klienta.",
                    fontSize = 12.sp,
                    color = if (isDark) Color.White.copy(alpha = 0.6f) else Color(0xFF64748B)
                )

                OutlinedTextField(
                    value = editSemiString,
                    onValueChange = {
                        editSemiString = it
                        inputError = null
                    },
                    label = { Text("Nowe saldo SEMI") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = GoldTertiary,
                        unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = editPlnString,
                    onValueChange = {
                        editPlnString = it
                        inputError = null
                    },
                    label = { Text("Nowe saldo PLN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = GoldTertiary,
                        unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(
                    color = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0), 
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Text(
                    text = "KOMUNIKAT POWIADOMIENIA PUSH:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary
                )

                OutlinedTextField(
                    value = editTitle,
                    onValueChange = {
                        editTitle = it
                        inputError = null
                    },
                    label = { Text("Tytuł powiadomienia") },
                    placeholder = { Text("np. Dodatkowa premia") },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = editDescription,
                    onValueChange = {
                        editDescription = it
                        inputError = null
                    },
                    label = { Text("Opis powiadomienia") },
                    placeholder = { Text("np. Wypłata dodatkowe 300 SEMI") },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = inputError != null) {
                    Text(text = inputError ?: "", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        containerColor = dialogBgColor,
        titleContentColor = textColor,
        textContentColor = textColor
    )
}
