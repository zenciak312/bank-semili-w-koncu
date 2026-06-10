package com.example.data

import java.util.UUID

data class BankAccount(
    var login: String = "",
    var password: String = "", // Treated as string for credentials
    var semiBalance: Double = 0.0,
    var plnBalance: Double = 0.0,
    var isAdmin: Boolean = false,
    var isManagement: Boolean = false,
    var pin: String? = null
) {
    val passwordString: String get() = password
}

data class BankTransaction(
    var id: String = UUID.randomUUID().toString(),
    var senderLogin: String = "",
    var receiverLogin: String = "",
    var amount: Double = 0.0,
    var currency: String = "", // "SEMI" or "PLN"
    var type: String = "",     // "INSTANT" (BLIK), "REGULAR", "EXCHANGE_BUY", "EXCHANGE_SELL"
    var fee: Double = 0.0,
    var timestamp: Long = System.currentTimeMillis()
)

data class AppNotification(
    var id: String = UUID.randomUUID().toString(),
    var targetUserLogin: String = "",
    var title: String = "",
    var description: String = "",
    var timestamp: Long = System.currentTimeMillis()
)

data class BankLoan(
    var id: String = UUID.randomUUID().toString(),
    var userLogin: String = "",
    var amountBorrowed: Double = 0.0,
    var targetRepaymentAmount: Double = 0.0,
    var remainingRepaymentAmount: Double = 0.0,
    var totalInstallments: Int = 0,
    var installmentsPaid: Int = 0,
    var installmentAmount: Double = 0.0,
    var timestamp: Long = System.currentTimeMillis()
)

