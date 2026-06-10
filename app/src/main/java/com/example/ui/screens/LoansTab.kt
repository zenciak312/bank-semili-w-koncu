package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BankAccount
import com.example.data.BankLoan
import com.example.data.BankingRepository
import kotlinx.coroutines.launch

@Composable
fun LoansTab(user: BankAccount) {
    val isDarkTheme by BankingRepository.isDarkMode.collectAsState()
    val loans by BankingRepository.loans.collectAsState()
    val currentUserLoans = loans.filter { it.userLogin == user.login }
    val activeLoan = currentUserLoans.find { it.remainingRepaymentAmount > 0 }
    
    val backgroundColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    val cardColor = if (isDarkTheme) Color(0xFF0F172A) else Color.White
    val textColor = if (isDarkTheme) Color.White else Color(0xFF0F172A)
    val primaryColor = Color(0xFF10B981) // Emerald Primary

    var showLoanDialog by remember { mutableStateOf(false) }
    var loanAmount by remember { mutableStateOf("") }
    var loanMonths by remember { mutableStateOf(1) } // 1 or 2
    var loanError by remember { mutableStateOf<String?>(null) }
    var loanSuccess by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Kredyty Szybkie",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Weź pożyczkę tylko i wyłącznie w SEMILI na korzystnych warunkach do 10 000 SEMI max 2 miesiące.",
                fontSize = 14.sp,
                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                modifier = Modifier.padding(bottom = 24.dp)
            )

            if (activeLoan != null) {
                // Active Loan Display
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = primaryColor, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Twój aktywny kredyt", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kwota pożyczona:", color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B))
                            Text("${String.format("%.2f", activeLoan.amountBorrowed)} SEMI", fontWeight = FontWeight.Bold, color = textColor)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Do spłaty:", color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B))
                            Text("${String.format("%.2f", activeLoan.remainingRepaymentAmount)} SEMI", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Rata (${activeLoan.installmentsPaid}/${activeLoan.totalInstallments}):", color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B))
                            Text("${String.format("%.2f", activeLoan.installmentAmount)} SEMI", fontWeight = FontWeight.Bold, color = textColor)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        LinearProgressIndicator(
                            progress = { activeLoan.installmentsPaid.toFloat() / activeLoan.totalInstallments.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = primaryColor,
                            trackColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        var isPaying by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                isPaying = true
                                coroutineScope.launch {
                                    val result = BankingRepository.payInstallment(activeLoan.id)
                                    isPaying = false
                                    when (result) {
                                        is BankingRepository.TransactionResult.Success -> {
                                            loanSuccess = "Rata opłacona pomyślnie!"
                                        }
                                        is BankingRepository.TransactionResult.Error -> {
                                            loanError = result.message
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isPaying
                        ) {
                            Text("Opłać kolejną ratę", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // New Loan Offer Display
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = primaryColor, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Brak aktywnego zadłużenia", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "- 1 miesiąc = Oprocentowanie 10%\n- 2 miesiące = Oprocentowanie 15%",
                            fontSize = 14.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { showLoanDialog = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Zawnioskuj o Kredyt", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (loanError != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEF4444))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(loanError!!, color = Color(0xFF991B1B), fontSize = 14.sp)
                    }
                }
            }

            if (loanSuccess != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(loanSuccess!!, color = Color(0xFF065F46), fontSize = 14.sp)
                    }
                }
            }

            // History of loans
            val historicalLoans = currentUserLoans.filter { it.remainingRepaymentAmount <= 0 }.sortedByDescending { it.timestamp }
            if (historicalLoans.isNotEmpty()) {
                Text(
                    text = "Historia Kredytów",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
                )
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(historicalLoans) { hl ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = cardColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Kredyt Spłacony", fontWeight = FontWeight.Bold, color = textColor)
                                    Text("${hl.totalInstallments} mc", fontSize = 12.sp, color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B))
                                }
                                Text("${String.format("%.2f", hl.amountBorrowed)} SEMI", fontWeight = FontWeight.Bold, color = primaryColor)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLoanDialog) {
        val dialogCardBg = if (isDarkTheme) Color(0xFF141624) else Color(0xFFFFFFFF)
        val dialogTextColor = if (isDarkTheme) Color.White else Color(0xFF0F172A)
        
        AlertDialog(
            onDismissRequest = { showLoanDialog = false },
            containerColor = dialogCardBg,
            title = { Text("Złóż wniosek", color = dialogTextColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = loanAmount,
                        onValueChange = { loanAmount = it },
                        label = { Text("Kwota (Max 10 000 SEMI)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = dialogTextColor,
                            unfocusedTextColor = dialogTextColor,
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Okres spłaty:", color = dialogTextColor, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = loanMonths == 1,
                            onClick = { loanMonths = 1 },
                            label = { Text("1 miesiąc (10%)") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = primaryColor.copy(alpha = 0.2f), selectedLabelColor = primaryColor)
                        )
                        FilterChip(
                            selected = loanMonths == 2,
                            onClick = { loanMonths = 2 },
                            label = { Text("2 miesiące (15%)") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = primaryColor.copy(alpha = 0.2f), selectedLabelColor = primaryColor)
                        )
                    }
                    
                    val parsedAmount = loanAmount.toDoubleOrNull() ?: 0.0
                    if (parsedAmount > 0) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val rate = if (loanMonths == 1) 0.10 else 0.15
                        val total = parsedAmount * (1.0 + rate)
                        val installment = total / loanMonths
                        Text("Całkowita spłata: ${String.format("%.2f", total)} SEMI", color = dialogTextColor, fontSize = 14.sp)
                        Text("Rata: ${String.format("%.2f", installment)} SEMI x $loanMonths", color = primaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    loanError = null
                    loanSuccess = null
                    val amount = loanAmount.toDoubleOrNull() ?: 0.0
                    val result = BankingRepository.takeLoan(amount, loanMonths)
                    showLoanDialog = false
                    when (result) {
                        is BankingRepository.TransactionResult.Success -> {
                            loanSuccess = "Kredyt został udzielony i środki dodane do konta!"
                        }
                        is BankingRepository.TransactionResult.Error -> {
                            loanError = result.message
                        }
                    }
                }) {
                    Text("Potwierdź", color = primaryColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLoanDialog = false }) {
                    Text("Anuluj", color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8))
                }
            }
        )
    }
}
