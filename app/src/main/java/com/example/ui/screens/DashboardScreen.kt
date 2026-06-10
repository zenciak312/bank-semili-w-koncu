package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.BankAccount
import com.example.data.BankTransaction
import com.example.data.BankingRepository
import com.example.ui.components.LiveNotificationPopup
import com.example.ui.components.ObsLogo
import com.example.ui.components.PremiumBalanceCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(
    onLogout: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(0) } // 0: Home, 1: History, 2: Kantor, 3: Ustawienia

    // Observe flows from state
    val currentUserState by BankingRepository.currentLoggedInUser.collectAsState()
    val transactionsState by BankingRepository.transactions.collectAsState()

    val isDarkTheme by BankingRepository.isDarkMode.collectAsState()
    val notifyOnIncoming by BankingRepository.notifyOnIncoming.collectAsState()
    val notifyOnOutgoing by BankingRepository.notifyOnOutgoing.collectAsState()

    // Notification State for Simulated live trigger & general push sync
    var notificationVisible by remember { mutableStateOf(false) }
    var notificationTitle by remember { mutableStateOf("") }
    var notificationMessage by remember { mutableStateOf("") }

    // Direct Transfer Dialog State
    var showTransferDialog by remember { mutableStateOf(false) }
    var transferIsInstantInitial by remember { mutableStateOf(true) }

    // Logout Password Dialog state
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var logoutPasswordString by remember { mutableStateOf("") }
    var logoutPasswordError by remember { mutableStateOf<String?>(null) }

    val user = currentUserState ?: return // Safeguard

    LaunchedEffect(user.login) {
        BankingRepository.liveNotificationEvent.collect { notification ->
            if (notification.targetUserLogin.equals(user.login, ignoreCase = true)) {
                val isIncoming = notification.title.contains("wpłat", ignoreCase = true) || 
                                 notification.title.contains("otrzymany", ignoreCase = true) ||
                                 notification.title.contains("wpłata", ignoreCase = true)
                val isOutgoing = notification.title.contains("wypłat", ignoreCase = true) || 
                                 notification.title.contains("wysłany", ignoreCase = true) ||
                                 notification.title.contains("wypłata", ignoreCase = true)
                
                val shouldNotify = when {
                    isIncoming -> notifyOnIncoming
                    isOutgoing -> notifyOnOutgoing
                    else -> true // Admin balance edits are always notified
                }

                if (shouldNotify) {
                    notificationTitle = notification.title
                    notificationMessage = notification.description
                    notificationVisible = true
                    coroutineScope.launch {
                        delay(6000)
                        notificationVisible = false
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = if (isDarkTheme) Color(0xFF121212) else Color(0xFFFFFFFF),
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = currentTab == 0,
                        onClick = { currentTab = 0 },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Główna") },
                        label = { Text("Główna", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldPrimary,
                            selectedTextColor = EmeraldPrimary,
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B),
                            indicatorColor = EmeraldPrimary.copy(alpha = 0.12f)
                        )
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { currentTab = 1 },
                        icon = { Icon(Icons.Default.History, contentDescription = "Historia") },
                        label = { Text("Historia", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldPrimary,
                            selectedTextColor = EmeraldPrimary,
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B),
                            indicatorColor = EmeraldPrimary.copy(alpha = 0.12f)
                        )
                    )
                    NavigationBarItem(
                        selected = currentTab == 2,
                        onClick = { currentTab = 2 },
                        icon = { Icon(Icons.Default.CurrencyExchange, contentDescription = "Kantor") },
                        label = { Text("Kantor", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldPrimary,
                            selectedTextColor = EmeraldPrimary,
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B),
                            indicatorColor = EmeraldPrimary.copy(alpha = 0.12f)
                        )
                    )
                    NavigationBarItem(
                        selected = currentTab == 3,
                        onClick = { currentTab = 3 },
                        icon = { Icon(Icons.Default.AccountBalance, contentDescription = "Kredyty") },
                        label = { Text("Kredyty", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldPrimary,
                            selectedTextColor = EmeraldPrimary,
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B),
                            indicatorColor = EmeraldPrimary.copy(alpha = 0.12f)
                        )
                    )
                    NavigationBarItem(
                        selected = currentTab == 4,
                        onClick = { currentTab = 4 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Ustawienia") },
                        label = { Text("Ustawienia", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldPrimary,
                            selectedTextColor = EmeraldPrimary,
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B),
                            indicatorColor = EmeraldPrimary.copy(alpha = 0.12f)
                        )
                    )
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    0 -> HomeTab(
                        user = user,
                        transactions = transactionsState.filter { it.senderLogin == user.login || it.receiverLogin == user.login },
                        onTransferRequested = { isInstant ->
                            transferIsInstantInitial = isInstant
                            showTransferDialog = true
                        },
                        onTriggerLiveSyncSim = {
                            val simTx = BankingRepository.triggerSimulatedInboundTx()
                            if (simTx != null && notifyOnIncoming) {
                                notificationTitle = "Powiadomienie o wpłacie"
                                notificationMessage = "Otrzymano szybką wpłatę: ${String.format("%.2f", simTx.amount)} SEMI od ${simTx.senderLogin}!"
                                notificationVisible = true
                                coroutineScope.launch {
                                    delay(5000)
                                    notificationVisible = false
                                }
                            }
                        },
                        onLogout = {
                            logoutPasswordString = ""
                            logoutPasswordError = null
                            showLogoutConfirmDialog = true
                        }
                    )
                    1 -> HistoryTab(
                        user = user,
                        transactions = transactionsState.filter { it.senderLogin == user.login || it.receiverLogin == user.login || user.isManagement }
                    )
                    2 -> KantorTab(
                        user = user
                    )
                    3 -> LoansTab(
                        user = user
                    )
                    4 -> SettingsTab(
                        onLogout = {
                            logoutPasswordString = ""
                            logoutPasswordError = null
                            showLogoutConfirmDialog = true
                        }
                    )
                }
            }
        }

        // Live Push Synchronization notification banner
        LiveNotificationPopup(
            visible = notificationVisible,
            title = notificationTitle,
            message = notificationMessage,
            onDismiss = { notificationVisible = false }
        )

        // Transfer Bottom Sheet / Modal Dialog
        if (showTransferDialog) {
            TransferModal(
                initialIsInstant = transferIsInstantInitial,
                onDismiss = { showTransferDialog = false },
                onSuccess = { msg ->
                    // Notify transfer complete locally
                    notificationTitle = "Transakcja pomyślna"
                    notificationMessage = msg
                    notificationVisible = true
                    coroutineScope.launch {
                        delay(5000)
                        notificationVisible = false
                    }
                }
            )
        }

        // Logout Password Confirmation Dialog
        if (showLogoutConfirmDialog) {
            val dialogTextColor = if (isDarkTheme) Color.White else Color(0xFF0F172A)
            val dialogCardBg = if (isDarkTheme) Color(0xFF141624) else Color(0xFFFFFFFF)
            val dialogCardBorder = if (isDarkTheme) Color(0x15FFFFFF) else Color(0xFFCBD5E1)

            AlertDialog(
                onDismissRequest = { showLogoutConfirmDialog = false },
                title = {
                    Text(
                        text = "POTWIERDŹ HASŁO",
                        fontWeight = FontWeight.ExtraBold,
                        color = dialogTextColor
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "Wprowadź swoje hasło dostępowe, aby potwierdzić wylogowanie z konta.",
                            fontSize = 13.sp,
                            color = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color(0xFF64748B),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        OutlinedTextField(
                            value = logoutPasswordString,
                            onValueChange = {
                                logoutPasswordString = it
                                logoutPasswordError = null
                            },
                            label = { Text("Hasło") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = dialogTextColor,
                                unfocusedTextColor = dialogTextColor,
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = dialogCardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (logoutPasswordError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = logoutPasswordError ?: "",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (logoutPasswordString == user.passwordString) {
                                showLogoutConfirmDialog = false
                                onLogout()
                            } else {
                                logoutPasswordError = "Niepoprawne hasło!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Potwierdź i wyloguj", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showLogoutConfirmDialog = false }
                    ) {
                        Text("Anuluj", color = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color(0xFF64748B))
                    }
                },
                containerColor = dialogCardBg
            )
        }
    }
}

@Composable
fun HomeTab(
    user: BankAccount,
    transactions: List<BankTransaction>,
    onTransferRequested: (Boolean) -> Unit,
    onTriggerLiveSyncSim: () -> Unit,
    onLogout: () -> Unit
) {
    val isDark by BankingRepository.isDarkMode.collectAsState()
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0x0DFFFFFF) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FFFFFF) else Color(0xFFCBD5E1)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        // Centered App Logo at the top of the home screen per Requirement 2
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            ObsLogo(
                isDark = isDark,
                modifier = Modifier
                    .size(width = 110.dp, height = 100.dp)
            )
        }

        // App header bar with Circular Gradient Avatar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular Avatar with Indigo-Purple Gradient
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            Brush.linearGradient(listOf(EmeraldPrimary, NeonCyanSecondary)),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.login.take(2).uppercase(),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column {
                    Text(
                        text = "Witaj z powrotem,",
                        color = subTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = user.login,
                        color = textColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onLogout,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = if (isDark) Color(0xFF1E1E2A) else Color(0xFFE2E8F0))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Wyloguj",
                        tint = textColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Balance Cards (Polish display)
        Text(
            text = "TWOJE SALDA",
            color = subTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        PremiumBalanceCard(
            title = "Konto Główne SEMI",
            balance = user.semiBalance,
            currency = "SEMI",
            gradientColors = listOf(Color(0xFF1E1E2A), Color(0xFF0F0F1A))
        )

        Spacer(modifier = Modifier.height(14.dp))

        PremiumBalanceCard(
            title = "Konto PLN",
            balance = user.plnBalance,
            currency = "PLN",
            gradientColors = listOf(Color(0xFF141624), Color(0xFF07080E))
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Quick Actions Grid (BLIK and Standard) matching Immersive UI 3xl curves and borders
        Text(
            text = "SZYBKIE SKRÓTY",
            color = subTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // BLIK Card
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(96.dp)
                    .clickable { onTransferRequested(true) }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(EmeraldPrimary.copy(alpha = 0.15f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Przelew BLIK",
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Ordinary Transfer Card
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(96.dp)
                    .clickable { onTransferRequested(false) }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(NeonCyanSecondary.copy(alpha = 0.15f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = NeonCyanSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Szybki Zwykły",
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Recent transaction panel preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "OSTATNIE TRANSAKCJE",
                color = subTextColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(cardBg, RoundedCornerShape(16.dp))
                    .border(BorderStroke(1.dp, cardBorder), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = subTextColor.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Brak niedawnych transakcji",
                        color = subTextColor,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions.take(5)) { tx ->
                    TransactionItemRow(tx = tx, activeUserLogin = user.login)
                }
            }
        }
    }
}

@Composable
fun HistoryTab(
    user: BankAccount,
    transactions: List<BankTransaction>
) {
    val isDark by BankingRepository.isDarkMode.collectAsState()
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0x0DFFFFFF) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FFFFFF) else Color(0xFFCBD5E1)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            text = "HISTORIA KSZTAŁTOWANIA SALDA",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = textColor,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Wszystkie transakcje powiązane z kontem",
            fontSize = 12.sp,
            color = subTextColor,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardBg, RoundedCornerShape(20.dp))
                    .border(BorderStroke(1.dp, cardBorder), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Historia operacji jest pusta.",
                    color = subTextColor,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(transactions) { tx ->
                    TransactionItemRow(tx = tx, activeUserLogin = user.login, showFullDetail = true)
                }
            }
        }
    }
}

@Composable
fun KantorTab(
    user: BankAccount
) {
    val isDark by BankingRepository.isDarkMode.collectAsState()
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0xFF141624) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FFFFFF) else Color(0xFFCBD5E1)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    var exchangeAmountString by remember { mutableStateOf("") }
    var actionIsBuying by remember { mutableStateOf(true) } // Buying SEMI vs Selling SEMI
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf(true) }

    val exchangeAmount = exchangeAmountString.toDoubleOrNull() ?: 0.0

    // Buy Price: 5 PLN = 100 SEMI (1 SEMI = 0.05 PLN)
    // Sell Price: 100 SEMI = 2.50 PLN (1 SEMI = 0.025 PLN)
    val conversionRate = if (actionIsBuying) 0.05 else 0.025
    val equivalentValue = exchangeAmount * conversionRate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            text = "KANTOR INTERNETOWY",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = textColor,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Wymieniaj PLN i SEMI po konkurencyjnych stawkach w czasie rzeczywistym.",
            fontSize = 12.sp,
            color = subTextColor,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Custom ticker rates
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = if (!isDark) BorderStroke(1.dp, cardBorder) else null,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "AKTUALNY KURS WALUTOWY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyanSecondary,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Kupno SEMI (Chcę Kupić)", fontSize = 12.sp, color = subTextColor)
                        Text("100 SEMI = 5.00 PLN", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    }
                    VerticalDivider(
                        modifier = Modifier
                            .height(40.dp)
                            .width(1.dp)
                            .background(if (isDark) Color.White.copy(alpha = 0.1f) else cardBorder)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Sprzedaż SEMI (Chcę Sprzedać)", fontSize = 12.sp, color = subTextColor)
                        Text("100 SEMI = 2.50 PLN", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GoldTertiary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Balance widgets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF0F1A25) else Color(0xFFEFF6FF)),
                border = if (!isDark) BorderStroke(1.dp, Color(0xFFDBEAFE)) else null,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Portfel PLN", fontSize = 10.sp, color = subTextColor)
                    Text("${String.format("%.2f", user.plnBalance)} PLN", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NeonCyanSecondary)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF0C2417) else Color(0xFFECFDF5)),
                border = if (!isDark) BorderStroke(1.dp, Color(0xFFD1FAE5)) else null,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Portfel SEMI", fontSize = 10.sp, color = subTextColor)
                    Text("${String.format("%.2f", user.semiBalance)} SEMI", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Toggle transaction direction
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) Color(0xFF141624) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (actionIsBuying) EmeraldPrimary else Color.Transparent)
                    .clickable {
                        actionIsBuying = true
                        feedbackMessage = null
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "KUP SEMI",
                    color = if (actionIsBuying) Color.White else textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!actionIsBuying) GoldTertiary else Color.Transparent)
                    .clickable {
                        actionIsBuying = false
                        feedbackMessage = null
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SPRZEDAJ SEMI",
                    color = if (!actionIsBuying) Color.White else textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Calculations forms
        OutlinedTextField(
            value = exchangeAmountString,
            onValueChange = {
                exchangeAmountString = it
                feedbackMessage = null
            },
            label = { Text("Ilość SEMI do wymiany") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                focusedBorderColor = if (actionIsBuying) EmeraldPrimary else GoldTertiary,
                unfocusedBorderColor = cardBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live calculation indicator
        if (exchangeAmount > 0.0) {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = if (!isDark) BorderStroke(1.dp, cardBorder) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Szacowany koszt/zysk:", fontSize = 13.sp, color = subTextColor)
                    Text(
                        text = "${String.format("%.2f", equivalentValue)} PLN",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (actionIsBuying) Color.Red else EmeraldPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Feedback message
        AnimatedVisibility(visible = feedbackMessage != null) {
            Text(
                text = feedbackMessage ?: "",
                color = if (feedbackSuccess) EmeraldPrimary else AccentRed,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Execution button
        Button(
            onClick = {
                if (exchangeAmount <= 0) {
                    feedbackSuccess = false
                    feedbackMessage = "Przeliczona ilość musi być większa od zera."
                    return@Button
                }
                val result = BankingRepository.executeExchange(exchangeAmount, actionIsBuying)
                when (result) {
                    is BankingRepository.TransactionResult.Success -> {
                        feedbackSuccess = true
                        feedbackMessage = if (actionIsBuying) {
                            "Zakończono sukcesem! Zakupiono $exchangeAmount SEMI za ${String.format("%.2f", equivalentValue)} PLN."
                        } else {
                            "Zakończono sukcesem! Sprzedano $exchangeAmount SEMI za ${String.format("%.2f", equivalentValue)} PLN."
                        }
                        exchangeAmountString = ""
                    }
                    is BankingRepository.TransactionResult.Error -> {
                        feedbackSuccess = false
                        feedbackMessage = result.message
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (actionIsBuying) EmeraldPrimary else GoldTertiary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = if (actionIsBuying) "POTWIERDŹ ZAKUP SEMI" else "POTWIERDŹ SPRZEDAŻ SEMI",
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TransactionItemRow(
    tx: BankTransaction,
    activeUserLogin: String,
    showFullDetail: Boolean = false
) {
    val df = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
    val formattedDate = df.format(Date(tx.timestamp))

    val isDark by BankingRepository.isDarkMode.collectAsState()
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0xFF141624) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FFFFFF) else Color(0xFFCBD5E1)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    val isIncoming = tx.receiverLogin.equals(activeUserLogin, ignoreCase = true)
    val isSystem = tx.senderLogin == "system" || tx.senderLogin == "ADMIN_MODIFICATION"
    val isKantor = tx.senderLogin == "KANTOR" || tx.receiverLogin == "KANTOR"
    val isLoan = tx.senderLogin == "BANK_KREDYT" || tx.receiverLogin == "BANK_KREDYT"

    var title = ""
    var subtitle = ""
    var valueStr = ""
    var valueColor = textColor

    when {
        isSystem -> {
            title = if (tx.senderLogin == "ADMIN_MODIFICATION") "Korekta Administratora" else "Zasilenie powitalne"
            subtitle = formattedDate
            valueStr = "+${String.format("%.2f", tx.amount)} ${tx.currency}"
            valueColor = EmeraldPrimary
        }
        isKantor -> {
            val isBuy = tx.type == "EXCHANGE_BUY"
            title = if (isBuy) "Wymiana (Zakup SEMI)" else "Wymiana (Sprzedaż SEMI)"
            subtitle = formattedDate
            if (isBuy) {
                valueStr = "+${String.format("%.2f", tx.amount)} SEMI"
                valueColor = EmeraldPrimary
            } else {
                valueStr = "+${String.format("%.2f", tx.amount)} PLN"
                valueColor = NeonCyanSecondary
            }
        }
        isLoan -> {
            val isReceive = tx.type == "LOAN_RECEIVE"
            title = if (isReceive) "Wypłata Kredytu" else "Spłata Raty Kredytu"
            subtitle = formattedDate
            if (isReceive) {
                valueStr = "+${String.format("%.2f", tx.amount)} SEMI"
                valueColor = EmeraldPrimary
            } else {
                valueStr = "-${String.format("%.2f", tx.amount)} SEMI"
                valueColor = AccentRed
            }
        }
        else -> {
            if (isIncoming) {
                title = "Otrzymano od ${tx.senderLogin}"
                subtitle = if (tx.type == "INSTANT") "Błyskawiczny BLIK • $formattedDate" else "Standard • $formattedDate"
                valueStr = "+${String.format("%.2f", tx.amount)} ${tx.currency}"
                valueColor = EmeraldPrimary
            } else {
                title = "Przelew do ${tx.receiverLogin}"
                subtitle = if (tx.type == "INSTANT") "Błyskawiczny BLIK • $formattedDate" else "Standard (Reg.) • $formattedDate"
                val totalCost = tx.amount + tx.fee
                valueStr = "-${String.format("%.2f", totalCost)} ${tx.currency}"
                valueColor = AccentRed
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = if (!isDark) BorderStroke(1.dp, cardBorder) else null,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textColor)
                Text(text = subtitle, fontSize = 11.sp, color = subTextColor)

                if (showFullDetail && tx.fee > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isKantor) {
                            "Koszt własny: ${String.format("%.2f", tx.fee)} " + (if (tx.type == "EXCHANGE_BUY") "PLN" else "SEMI")
                        } else {
                            "Prowizja partnera (3%): ${String.format("%.2f", tx.fee)} SEMI"
                        },
                        fontSize = 11.sp,
                        color = GoldTertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = valueStr,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
        }
    }
}

@Composable
fun TransferModal(
    initialIsInstant: Boolean = true,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    var receiverInput by remember { mutableStateOf("") }
    var amountString by remember { mutableStateOf("") }
    var isInstant by remember { mutableStateOf(initialIsInstant) } // Default BLIK Instant
    var dialogError by remember { mutableStateOf<String?>(null) }

    val isDark by BankingRepository.isDarkMode.collectAsState()
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0xFF141624) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FFFFFF) else Color(0xFFCBD5E1)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    val amount = amountString.toDoubleOrNull() ?: 0.0

    // Auto calculate fee indicator
    val isAmountOverLimit = isInstant && amount > 100.0
    val calculatedFee = if (isInstant) 0.0 else amount * 0.03

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (receiverInput.isBlank()) {
                        dialogError = "Wprowadź login odbiorcy!"
                        return@Button
                    }
                    if (amount <= 0.0) {
                        dialogError = "Kwota musi być większa od zera!"
                        return@Button
                    }
                    if (isInstant && amount > 100.0) {
                        dialogError = "Przelewy ekspresowe BLIK są ograniczone do 100 SEMI!"
                        return@Button
                    }

                    val res = BankingRepository.executeTransfer(
                        receiverLogin = receiverInput.trim(),
                        amount = amount,
                        isInstant = isInstant
                    )

                    when (res) {
                        is BankingRepository.TransactionResult.Success -> {
                            onSuccess("Przelałeś $amount SEMI do $receiverInput")
                            onDismiss()
                        }
                        is BankingRepository.TransactionResult.Error -> {
                            dialogError = res.message
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Wyślij przelew", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = subTextColor)
            }
        },
        title = {
            Text("SZYBKI PRZELEW SEMI", fontWeight = FontWeight.ExtraBold, color = textColor)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Środki zostaną wysłane natychmiast na konto odbiorcy.",
                    fontSize = 12.sp,
                    color = subTextColor
                )

                // Select transfer type
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDark) Color(0xFF07080D) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isInstant) EmeraldPrimary else Color.Transparent)
                            .clickable { isInstant = true }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "BLIK (Limit 100 \u2022 0% fee)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isInstant) Color.White else textColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (!isInstant) NeonCyanSecondary else Color.Transparent)
                            .clickable { isInstant = false }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Standard (3% fee)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isInstant) Color.White else textColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = receiverInput,
                    onValueChange = {
                        receiverInput = it
                        dialogError = null
                    },
                    label = { Text("Login odbiorcy (np. user2)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountString,
                    onValueChange = {
                        amountString = it
                        dialogError = null
                    },
                    label = { Text("Kwota przelewu (SEMI)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Dynamic fee estimation labels
                if (amount > 0.0) {
                    if (isInstant) {
                        if (isAmountOverLimit) {
                            Text(
                                text = "Przelew BLIK obsługuje tylko kwoty do 100 SEMI! Wybierz przelew Standard.",
                                color = AccentRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Prowizja BLIK: 0.00 SEMI (Darmowy)",
                                color = EmeraldPrimary,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        Text(
                            text = "Prowizja transferowa (3%): Zostanie pobrane dodatkowo ${String.format("%.2f", calculatedFee)} SEMI i przekazane do Zarządu (Account 12)",
                            color = GoldTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                AnimatedVisibility(visible = dialogError != null) {
                    Text(
                        text = dialogError ?: "",
                        color = AccentRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        containerColor = cardBg
    )
}

@Composable
fun SettingsTab(
    onLogout: () -> Unit
) {
    val isDark by BankingRepository.isDarkMode.collectAsState()
    val notifyOnIncoming by BankingRepository.notifyOnIncoming.collectAsState()
    val notifyOnOutgoing by BankingRepository.notifyOnOutgoing.collectAsState()

    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val cardBg = if (isDark) Color(0xFF1E2135) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x15FFFFFF) else Color(0xFFE2E8F0)
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Settings Header
        Text(
            text = "USTAWIENIA PORTFELA",
            color = EmeraldPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        Text(
            text = "Konfiguracja Systemu",
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Theme selection card
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "MOTYW APLIKACJI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jasny motyw",
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Aktywuj jasną szatę graficzną interfejsu",
                            color = subTextColor,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = !isDark,
                        onCheckedChange = { BankingRepository.setDarkMode(!it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldPrimary,
                            checkedTrackColor = EmeraldPrimary.copy(alpha = 0.32f)
                        )
                    )
                }
            }
        }

        // Notifications toggles card
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "USTAWIENIA POWIADOMIEŃ PUSH",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Incoming Toggles
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Powiadomienia o wpłatach",
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gdy otrzymasz przelew SEMI na konto",
                            color = subTextColor,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = notifyOnIncoming,
                        onCheckedChange = { BankingRepository.setNotifyOnIncoming(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldPrimary,
                            checkedTrackColor = EmeraldPrimary.copy(alpha = 0.32f)
                        )
                    )
                }

                HorizontalDivider(color = cardBorder, modifier = Modifier.padding(vertical = 4.dp))

                // Outgoing Toggles
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Powiadomienia o wypłatach",
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gdy wykonasz przelew BLIK lub standardowy",
                            color = subTextColor,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = notifyOnOutgoing,
                        onCheckedChange = { BankingRepository.setNotifyOnOutgoing(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldPrimary,
                            checkedTrackColor = EmeraldPrimary.copy(alpha = 0.32f)
                        )
                    )
                }
            }
        }

        // O aplikacji (About section with OBS branding and logo)
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "O APLIKACJI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                ObsLogo(
                    isDark = isDark,
                    modifier = Modifier.size(width = 170.dp, height = 150.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "OBS - Ogólny Bank Semili",
                    color = textColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Wersja systemu: v3.1.2 Build-Premium\nStatus: Certyfikowany & Szyfrowany",
                    color = subTextColor,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)
                )

                Text(
                    text = "Ogólny Bank Semili systematyzuje przepływy finansowe, oferując zaawansowane rozliczenia ratalne, transakcje standardowe oraz bezpieczne przelewy ekspresowe. System funkcjonuje w oparciu o fundamentalną lojalność, bogactwo i oddanie idei zrównoważonego obrotu kapitałem.",
                    color = textColor.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 15.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Security session card
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "AKTYWNA SESJA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Text(
                    text = "Jesteś chroniony przez bezpieczne połączenie.",
                    color = subTextColor,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Wyloguj się", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

