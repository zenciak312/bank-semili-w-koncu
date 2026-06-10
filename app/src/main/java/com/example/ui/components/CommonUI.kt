package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NeonCyanSecondary

@Composable
fun PremiumBalanceCard(
    title: String,
    balance: Double,
    currency: String,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier
) {
    // Beautiful layered balance card matching the rich Immersive UI mock card layout
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
    ) {
        // Glowing overlay behind the card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            EmeraldPrimary.copy(alpha = 0.12f),
                            NeonCyanSecondary.copy(alpha = 0.12f)
                        )
                    ),
                    RoundedCornerShape(28.dp)
                )
        )

        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, Color(0x24FFFFFF)), // border-white/10 to 15%
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (currency == "SEMI") {
                                listOf(Color(0xFF1E1E2A), Color(0xFF0F0F1A)) // Immersive dark card profile
                            } else {
                                listOf(Color(0xFF141624), Color(0xFF07080E)) // Sleek secondary card profile
                            }
                        )
                    )
                    .padding(18.dp)
            ) {
                // Main Balance Section
                Column(
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title.uppercase(),
                            color = if (currency == "SEMI") Color(0xFFC7D2FE) else Color(0xFFE2E8F0), // light indigo-200 / slate
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        // "PRO ACCOUNT" Badge on SEMI Card or "PLN CASH" on PLN
                        Box(
                            modifier = Modifier
                                .background(
                                    if (currency == "SEMI") Color(0x336366F1) else Color(0x33A855F7), 
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp, 
                                    if (currency == "SEMI") Color(0x4D6366F1) else Color(0x4DAB55F7), 
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (currency == "SEMI") "PRO ACCOUNT" else "BASE WALLET",
                                color = if (currency == "SEMI") Color(0xFFC7D2FE) else Color(0xFFE9D5FF),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = String.format("%,.2f", balance),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currency,
                            color = if (currency == "SEMI") EmeraldPrimary else NeonCyanSecondary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    if (currency == "SEMI") {
                        val estPln = balance * 0.025
                        Text(
                            text = "≈ ${String.format("%.2f", estPln)} PLN",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                // Decorative card details on bottom row (masked number, credit logo)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (currency == "SEMI") "**** **** **** 4821" else "**** **** **** 5190",
                        color = Color.White.copy(alpha = 0.35f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    // Credit circles (red/orange mockup)
                    Row(
                        modifier = Modifier.height(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(Color(0x33EF4444), RoundedCornerShape(9.dp))
                                .border(1.dp, Color(0x66EF4444), RoundedCornerShape(9.dp))
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .offset(x = (-8).dp)
                                .background(Color(0x33F97316), RoundedCornerShape(9.dp))
                                .border(1.dp, Color(0x66F97316), RoundedCornerShape(9.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveNotificationPopup(
    visible: Boolean,
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Powiadomienie",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                )
            }
        }
    }
}
