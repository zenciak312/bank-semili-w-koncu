package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BankingRepository
import com.example.ui.components.ObsLogo
import com.example.ui.theme.*

enum class LoginStage {
    PASSWORD_LOGIN,
    PIN_ENTRY,
    PIN_SETUP
}

@Composable
fun LoginScreen(
    onLoginSuccess: (isAdmin: Boolean) -> Unit
) {
    // Current Active login phase
    var loginStage by remember {
        val savedUser = BankingRepository.getSavedLoginUsername()
        val initialStage = if (savedUser != null && BankingRepository.hasSavedPin(savedUser)) {
            LoginStage.PIN_ENTRY
        } else {
            LoginStage.PASSWORD_LOGIN
        }
        mutableStateOf(initialStage)
    }

    // PASSWORD LOGIN variables
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var passwordLoginError by remember { mutableStateOf<String?>(null) }
    var isPasswordLoading by remember { mutableStateOf(false) }

    // PIN LOCK & SETUP variables
    var activeUsernameForPin by remember {
        mutableStateOf(BankingRepository.getSavedLoginUsername() ?: "")
    }
    var pinState by remember { mutableStateOf("") }
    var pinSetupStep by remember { mutableStateOf(1) } // 1: Enter, 2: Confirm
    var firstPinAttempt by remember { mutableStateOf("") }
    var pinErrorText by remember { mutableStateOf<String?>(null) }

    val isDark by BankingRepository.isDarkMode.collectAsState()
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0x0FFF_FFFF) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FF_FFFF) else Color(0xFFE2E8F0)
    val tfUnfocusedLabel = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.5f)
    val disclaimerColor = if (isDark) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Glowing ambient lighting backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                EmeraldPrimary.copy(alpha = 0.14f),
                                NeonCyanSecondary.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                EmeraldPrimary.copy(alpha = 0.07f),
                                NeonCyanSecondary.copy(alpha = 0.03f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Premium Corporate OBS Logo Component
            ObsLogo(
                isDark = isDark,
                modifier = Modifier
                    .size(width = 160.dp, height = 180.dp)
                    .padding(bottom = 16.dp)
            )

            // Global title branding
            Text(
                text = "OBS",
                color = Color(0xFF1D4ED8),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.5.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Text(
                text = "Ogólny Bank Semili",
                color = textColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // State Machine Visualizer Routing
            AnimatedContent(
                targetState = loginStage,
                transitionSpec = {
                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> -width } + fadeOut()
                },
                label = "LoginTransition"
            ) { stage ->
                when (stage) {
                    LoginStage.PASSWORD_LOGIN -> {
                        // Classical Username & Password entering
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "LOGOWANIE KONTEM",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 18.dp)
                                )

                                if (passwordLoginError != null) {
                                    Text(
                                        text = passwordLoginError ?: "",
                                        color = Color.Red,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                }

                                // Login Input
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = {
                                        username = it
                                        passwordLoginError = null
                                    },
                                    label = { Text("Nazwa użytkownika") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textColor,
                                        unfocusedTextColor = textColor,
                                        focusedBorderColor = EmeraldPrimary,
                                        unfocusedBorderColor = cardBorder,
                                        focusedLabelColor = EmeraldPrimary,
                                        unfocusedLabelColor = tfUnfocusedLabel
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                )

                                // Password Input
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        passwordLoginError = null
                                    },
                                    label = { Text("Hasło dostępowe") },
                                    singleLine = true,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldPrimary) },
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = null,
                                                tint = tfUnfocusedLabel
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textColor,
                                        unfocusedTextColor = textColor,
                                        focusedBorderColor = EmeraldPrimary,
                                        unfocusedBorderColor = cardBorder,
                                        focusedLabelColor = EmeraldPrimary,
                                        unfocusedLabelColor = tfUnfocusedLabel
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
                                )

                                // Login Button
                                Button(
                                    onClick = {
                                        if (username.trim().isBlank() || password.trim().isBlank()) {
                                            passwordLoginError = "Nazwa użytkownika i hasło są wymagane!"
                                            return@Button
                                        }

                                        isPasswordLoading = true
                                        val ok = BankingRepository.login(username, password)
                                        isPasswordLoading = false

                                        if (ok) {
                                            activeUsernameForPin = username.trim()
                                            // Check if has pin
                                            if (BankingRepository.hasSavedPin(username)) {
                                                // Logged in immediately!
                                                onLoginSuccess(username.trim().equals("admin", ignoreCase = true))
                                            } else {
                                                // Needs to configure PIN code!
                                                pinState = ""
                                                pinSetupStep = 1
                                                firstPinAttempt = ""
                                                pinErrorText = null
                                                loginStage = LoginStage.PIN_SETUP
                                            }
                                        } else {
                                            passwordLoginError = "Błędny login lub hasło!"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(52.dp)
                                ) {
                                    if (isPasswordLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                                    } else {
                                        Text("Zaloguj się", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                }
                            }
                        }
                    }

                    LoginStage.PIN_ENTRY -> {
                        // Lock screen 4 digit Pin Entry Keyboard pad
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "BLOKADA URZĄDZENIA",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                Text(
                                    text = "Zaloguj z kodem PIN",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor
                                )

                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Użytkownik: ${activeUsernameForPin.uppercase()}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor.copy(alpha = 0.6f)
                                    )
                                }

                                if (pinErrorText != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = pinErrorText ?: "",
                                        color = Color.Red,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Circles for progress
                                PinDots(pinLength = pinState.length, isDark = isDark)

                                Spacer(modifier = Modifier.height(8.dp))

                                // Pin Pad
                                PinKeyboard(
                                    onDigitClick = { digit ->
                                        if (pinState.length < 4) {
                                            pinState += digit
                                            pinErrorText = null
                                            
                                            // Auto-submit when reaches 4 digits
                                            if (pinState.length == 4) {
                                                val verified = BankingRepository.loginWithPin(pinState)
                                                if (verified) {
                                                    onLoginSuccess(activeUsernameForPin.trim().equals("admin", ignoreCase = true))
                                                } else {
                                                    pinErrorText = "Błędny PIN! Spróbuj ponownie."
                                                    pinState = ""
                                                }
                                            }
                                        }
                                    },
                                    onDeleteClick = {
                                        if (pinState.isNotEmpty()) {
                                            pinState = pinState.dropLast(1)
                                        }
                                    }
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                // Switch account button
                                TextButton(
                                    onClick = {
                                        BankingRepository.logout()
                                        username = ""
                                        password = ""
                                        pinState = ""
                                        pinErrorText = null
                                        loginStage = LoginStage.PASSWORD_LOGIN
                                    }
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = EmeraldPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Zmień użytkownika",
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }

                    LoginStage.PIN_SETUP -> {
                        // Safe 2-step setup of Pin code
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "KONFIGURACJA OCHRONY",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                Text(
                                    text = if (pinSetupStep == 1) "Ustaw 4-cyfrowy kod PIN" else "Potwierdź swój kod PIN",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = if (pinSetupStep == 1) {
                                        "Wpisz 4 cyfry, aby zabezpieczyć szybkie ponowne odblokowanie portfela."
                                    } else {
                                        "Wpisz kod ponownie, aby upewnić się, że nie popełniłeś błędu."
                                    },
                                    fontSize = 12.sp,
                                    color = textColor.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                                )

                                if (pinErrorText != null) {
                                    Text(
                                        text = pinErrorText ?: "",
                                        color = Color.Red,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }

                                // Code circles
                                PinDots(pinLength = pinState.length, isDark = isDark)

                                Spacer(modifier = Modifier.height(8.dp))

                                // Keyboard pad
                                PinKeyboard(
                                    onDigitClick = { digit ->
                                        if (pinState.length < 4) {
                                            pinState += digit
                                            pinErrorText = null

                                            if (pinState.length == 4) {
                                                if (pinSetupStep == 1) {
                                                    // Move to confirmation step
                                                    firstPinAttempt = pinState
                                                    pinState = ""
                                                    pinSetupStep = 2
                                                } else {
                                                    // Verify match
                                                    if (pinState == firstPinAttempt) {
                                                        // Pin saved successfully both local & web!
                                                        BankingRepository.setPin(activeUsernameForPin, pinState)
                                                        onLoginSuccess(activeUsernameForPin.trim().equals("admin", ignoreCase = true))
                                                    } else {
                                                        // Failed matching, reset!
                                                        pinErrorText = "Wprowadzone kody PIN różnią się! Spróbuj ponownie od początku."
                                                        firstPinAttempt = ""
                                                        pinState = ""
                                                        pinSetupStep = 1
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onDeleteClick = {
                                        if (pinState.isNotEmpty()) {
                                            pinState = pinState.dropLast(1)
                                        }
                                    }
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                // Cancel button to restart password flow
                                TextButton(
                                    onClick = {
                                        BankingRepository.logout()
                                        loginStage = LoginStage.PASSWORD_LOGIN
                                    }
                                ) {
                                    Text("Anuluj i wróć", color = textColor.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Disclaimer notice lines
            Text(
                text = "© 2026 OBS (Ogólny Bank Semili). Wszystkie transakcje są bezpiecznie autoryzowane w chmurze w trybie rzeczywistym.",
                color = disclaimerColor,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            )
        }
    }
}

// Visual pin dotted field helper
@Composable
fun PinDots(pinLength: Int, maxLen: Int = 4, isDark: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(vertical = 16.dp)
    ) {
        val filledColor = EmeraldPrimary
        val unfilledColor = if (isDark) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.2f)
        for (i in 0 until maxLen) {
            val filled = i < pinLength
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(2.dp, if (filled) filledColor else unfilledColor, RoundedCornerShape(8.dp))
                    .background(if (filled) filledColor else Color.Transparent, RoundedCornerShape(8.dp))
            )
        }
    }
}

// Numerical pin entry keyboard layout
@Composable
fun PinKeyboard(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit
) {
    val items = listOf(
        "1", "2", "3",
        "4", "5", "6",
        "7", "8", "9",
        "", "0", "DEL"
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        items.chunked(3).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { digit ->
                    if (digit.isEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val isDel = digit == "DEL"
                        val isDark = BankingRepository.isDarkMode.value
                        val keyBg = if (isDel) Color.Red.copy(alpha = 0.1f) else {
                            if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f)
                        }
                        val keyBorder = if (isDel) Color.Red.copy(alpha = 0.25f) else {
                            if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.08f)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .border(1.dp, keyBorder, RoundedCornerShape(26.dp))
                                .background(keyBg, RoundedCornerShape(26.dp))
                                .clickable {
                                    if (isDel) onDeleteClick() else onDigitClick(digit)
                                }
                        ) {
                            if (isDel) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Usuń",
                                    tint = Color.Red,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = digit,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) Color.White else Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
