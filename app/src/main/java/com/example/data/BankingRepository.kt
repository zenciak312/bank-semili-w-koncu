package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

object BankingRepository {

    private const val TAG = "BankingRepository"
    private const val PREFS_NAME = "SEMI_BANK_PREFS"

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var sharedPreferences: SharedPreferences? = null

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val accountsType = Types.newParameterizedType(List::class.java, BankAccount::class.java)
    private val accountsAdapter = moshi.adapter<List<BankAccount>>(accountsType)

    private val txsType = Types.newParameterizedType(List::class.java, BankTransaction::class.java)
    private val txsAdapter = moshi.adapter<List<BankTransaction>>(txsType)

    private val notifsType = Types.newParameterizedType(List::class.java, AppNotification::class.java)
    private val notifsAdapter = moshi.adapter<List<AppNotification>>(notifsType)

    private val loansType = Types.newParameterizedType(List::class.java, BankLoan::class.java)
    private val loansAdapter = moshi.adapter<List<BankLoan>>(loansType)

    // Default core accounts asked by user
    private val defaultAccounts = listOf(
        BankAccount(login = "jakub", password = "papajka1", semiBalance = 3000.0, plnBalance = 100.0),
        BankAccount(login = "jan", password = "SEMILI", semiBalance = 3000.0, plnBalance = 100.0),
        BankAccount(login = "kacper", password = "SEMILI", semiBalance = 1000.0, plnBalance = 50.0),
        BankAccount(login = "fabian", password = "SEMILI", semiBalance = 1000.0, plnBalance = 50.0),
        BankAccount(login = "admin", password = "SEMILIa", semiBalance = 1000.0, plnBalance = 50.0, isAdmin = true),
        BankAccount(login = "zarzad", password = "SEMILIa", semiBalance = 0.0, plnBalance = 0.0, isManagement = true)
    )

    private val defaultTransactions = listOf(
        BankTransaction(
            senderLogin = "system",
            receiverLogin = "jakub",
            amount = 3000.0,
            currency = "SEMI",
            type = "INSTANT",
            fee = 0.0,
            timestamp = System.currentTimeMillis() - 3600000
        ),
        BankTransaction(
            senderLogin = "system",
            receiverLogin = "jakub",
            amount = 1000.0,
            currency = "PLN",
            type = "INSTANT",
            fee = 0.0,
            timestamp = System.currentTimeMillis() - 3600000
        )
    )

    // State Flows
    private val _accounts = MutableStateFlow<List<BankAccount>>(defaultAccounts)
    val accounts: StateFlow<List<BankAccount>> = _accounts.asStateFlow()

    private val _transactions = MutableStateFlow<List<BankTransaction>>(defaultTransactions)
    val transactions: StateFlow<List<BankTransaction>> = _transactions.asStateFlow()

    private val _currentLoggedInUser = MutableStateFlow<BankAccount?>(null)
    val currentLoggedInUser: StateFlow<BankAccount?> = _currentLoggedInUser.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _notifyOnIncoming = MutableStateFlow(true)
    val notifyOnIncoming: StateFlow<Boolean> = _notifyOnIncoming.asStateFlow()

    private val _notifyOnOutgoing = MutableStateFlow(true)
    val notifyOnOutgoing: StateFlow<Boolean> = _notifyOnOutgoing.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _loans = MutableStateFlow<List<BankLoan>>(emptyList())
    val loans: StateFlow<List<BankLoan>> = _loans.asStateFlow()

    private val _liveNotificationEvent = MutableSharedFlow<AppNotification>(extraBufferCapacity = 64)
    val liveNotificationEvent: SharedFlow<AppNotification> = _liveNotificationEvent.asSharedFlow()

    // Keep track of latest seen notification time to avoid triggering duplicates on sync
    private var lastSeenNotificationTime: Long = 0

    // Initialize SharedPreferences and start synchronization loop
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences = prefs

        // Load local variables
        _isDarkMode.value = prefs.getBoolean("is_dark_mode", true)
        _notifyOnIncoming.value = prefs.getBoolean("notify_on_incoming", true)
        _notifyOnOutgoing.value = prefs.getBoolean("notify_on_outgoing", true)
        lastSeenNotificationTime = prefs.getLong("last_seen_notification_time", System.currentTimeMillis())

        // Load cached offline assets
        try {
            val cachedAccounts = prefs.getString("cached_accounts", null)
            if (!cachedAccounts.isNullOrBlank()) {
                val list = accountsAdapter.fromJson(cachedAccounts)
                if (list != null && list.isNotEmpty()) {
                    _accounts.value = list
                }
            }
            val cachedTxs = prefs.getString("cached_txs", null)
            if (!cachedTxs.isNullOrBlank()) {
                val list = txsAdapter.fromJson(cachedTxs)
                if (list != null && list.isNotEmpty()) {
                    _transactions.value = list
                }
            }
            val cachedNotifs = prefs.getString("cached_notifs", null)
            if (!cachedNotifs.isNullOrBlank()) {
                val list = notifsAdapter.fromJson(cachedNotifs)
                if (list != null && list.isNotEmpty()) {
                    _notifications.value = list
                }
            }
            val cachedLoans = prefs.getString("cached_loans", null)
            if (!cachedLoans.isNullOrBlank()) {
                val list = loansAdapter.fromJson(cachedLoans)
                if (list != null && list.isNotEmpty()) {
                    _loans.value = list
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed loading offline cache", e)
        }

        // Restore logged in user session if present
        val savedLogin = prefs.getString("logged_in_user_login", null)
        if (!savedLogin.isNullOrBlank()) {
            val matchedUser = _accounts.value.find { it.login.equals(savedLogin, ignoreCase = true) }
            if (matchedUser != null) {
                _currentLoggedInUser.value = matchedUser
            }
        }

        // Initialize database online if empty, then start background sync dispatcher loop!
        repositoryScope.launch {
            // First delay to ensure app UI initializes smoothly
            delay(1000)
            
            // Push active offline structure ONLY if database was successfully fetched but is completely empty (first time ever)
            var onlineMaster: BankingSyncService.MasterPayload? = null
            var fetchAttempts = 0
            while (onlineMaster == null && fetchAttempts < 3) {
                onlineMaster = BankingSyncService.fetchMaster()
                if (onlineMaster == null) {
                    delay(2000) // retry on network failure
                }
                fetchAttempts++
            }

            if (onlineMaster != null && onlineMaster.accounts.isEmpty()) {
                Log.d(TAG, "Hydrating empty online database with pre-seeded accounts...")
                BankingSyncService.saveAccounts(_accounts.value)
                BankingSyncService.saveTransactions(_transactions.value)
                BankingSyncService.saveNotifications(_notifications.value)
                BankingSyncService.saveLoans(_loans.value)
            } else if (onlineMaster != null) {
                Log.d(TAG, "Fetched online state successfully!")
            } else {
                Log.e(TAG, "Could not fetch online database. Operating offline until sync resumes.")
            }

            // Real-time Firestore sync listener
            BankingSyncService.observeMaster().collect { masterPayload ->
                if (masterPayload != null) {
                    processIncomingMasterPayload(masterPayload)
                }
            }
        }
    }

    private suspend fun processIncomingMasterPayload(payload: BankingSyncService.MasterPayload) {
        withContext(Dispatchers.IO) {
            try {
                // 1. Sync accounts
                val fetchedAccs = payload.accounts
                if (fetchedAccs.isNotEmpty()) {
                    _accounts.value = fetchedAccs
                    saveLocalCache("cached_accounts", accountsAdapter.toJson(fetchedAccs))

                    // Keep currently logged-in user balance matching the sync
                    val currentVal = _currentLoggedInUser.value
                    if (currentVal != null) {
                        val matchingOnline = fetchedAccs.find { it.login.equals(currentVal.login, ignoreCase = true) }
                        if (matchingOnline != null) {
                            _currentLoggedInUser.value = matchingOnline
                        }
                    }
                }

                // 2. Sync transactions
                val fetchedTxs = payload.transactions
                if (fetchedTxs.isNotEmpty()) {
                    _transactions.value = fetchedTxs
                    saveLocalCache("cached_txs", txsAdapter.toJson(fetchedTxs))
                }

                // Sync loans
                val fetchedLoans = payload.loans
                // Always sync loans because there might be none locally or online, 
                // but we need to accept down-sync even if empty? Wait, if we accept empty, 
                // we might erase valid local. But master is master.
                if (fetchedLoans.isNotEmpty()) {
                    _loans.value = fetchedLoans
                    saveLocalCache("cached_loans", loansAdapter.toJson(fetchedLoans))
                }

                // 3. Sync notifications & notify dynamically (for already logged-in devices)
                val fetchedNotifs = payload.notifications
                if (fetchedNotifs.isNotEmpty()) {
                    _notifications.value = fetchedNotifs
                    saveLocalCache("cached_notifs", notifsAdapter.toJson(fetchedNotifs))

                    // Inspect new notifications
                    val newNotifs = fetchedNotifs.filter { it.timestamp > lastSeenNotificationTime }
                    if (newNotifs.isNotEmpty()) {
                        val currentUsr = _currentLoggedInUser.value
                        newNotifs.sortedBy { it.timestamp }.forEach { notif ->
                            if (currentUsr != null && notif.targetUserLogin.equals(currentUsr.login, ignoreCase = true)) {
                                _liveNotificationEvent.emit(notif)
                            }
                        }
                        val maxTime = newNotifs.maxOf { it.timestamp }
                        if (maxTime > lastSeenNotificationTime) {
                            lastSeenNotificationTime = maxTime
                            sharedPreferences?.edit()?.putLong("last_seen_notification_time", lastSeenNotificationTime)?.apply()
                        }
                    }
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error in background sync with online server", e)
            }
        }
    }

    private fun saveLocalCache(key: String, json: String) {
        sharedPreferences?.edit()?.putString(key, json)?.apply()
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        sharedPreferences?.edit()?.putBoolean("is_dark_mode", enabled)?.apply()
    }

    fun setNotifyOnIncoming(enabled: Boolean) {
        _notifyOnIncoming.value = enabled
        sharedPreferences?.edit()?.putBoolean("notify_on_incoming", enabled)?.apply()
    }

    fun setNotifyOnOutgoing(enabled: Boolean) {
        _notifyOnOutgoing.value = enabled
        sharedPreferences?.edit()?.putBoolean("notify_on_outgoing", enabled)?.apply()
    }

    fun setPin(username: String, pinString: String) {
        val updatedList = _accounts.value.map {
            if (it.login.equals(username, ignoreCase = true)) {
                it.copy(pin = pinString)
            } else it
        }
        _accounts.value = updatedList
        
        // Save current user session pin
        val current = _currentLoggedInUser.value
        if (current != null && current.login.equals(username, ignoreCase = true)) {
            _currentLoggedInUser.value = current.copy(pin = pinString)
        }

        // Save locally and online
        saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedList))
        repositoryScope.launch(Dispatchers.IO) {
            BankingSyncService.saveAccounts(updatedList)
        }
    }

    fun sendNotification(targetUserLogin: String, title: String, description: String) {
        val newNotification = AppNotification(
            targetUserLogin = targetUserLogin,
            title = title,
            description = description,
            timestamp = System.currentTimeMillis()
        )
        val updatedNotifs = listOf(newNotification) + _notifications.value
        _notifications.value = updatedNotifs
        saveLocalCache("cached_notifs", notifsAdapter.toJson(updatedNotifs))

        // Trigger locally instantly
        _liveNotificationEvent.tryEmit(newNotification)

        // Save online
        repositoryScope.launch(Dispatchers.IO) {
            BankingSyncService.saveNotifications(updatedNotifs)
        }
    }

    fun loginWithPin(pin: String): Boolean {
        // Find if there is a saved logged in user
        val savedLogin = sharedPreferences?.getString("logged_in_user_login", null) ?: return false
        val matchedUser = _accounts.value.find { 
            it.login.equals(savedLogin, ignoreCase = true) && 
            it.pin == pin 
        }
        if (matchedUser != null) {
            _currentLoggedInUser.value = matchedUser
            return true
        }
        return false
    }

    fun login(login: String, passwordString: String): Boolean {
        val user = _accounts.value.find { 
            it.login.trim().equals(login.trim(), ignoreCase = true) && 
            it.passwordString == passwordString 
        }
        if (user != null) {
            _currentLoggedInUser.value = user
            // Keep persistent session login for PIN lock
            sharedPreferences?.edit()?.putString("logged_in_user_login", user.login)?.apply()
            return true
        }
        return false
    }

    fun logout() {
        _currentLoggedInUser.value = null
        sharedPreferences?.edit()?.remove("logged_in_user_login")?.apply()
    }

    fun hasSavedPin(username: String): Boolean {
        val matchedUser = _accounts.value.find { it.login.equals(username, ignoreCase = true) }
        return matchedUser != null && !matchedUser.pin.isNullOrBlank()
    }

    fun getSavedLoginUsername(): String? {
        return sharedPreferences?.getString("logged_in_user_login", null)
    }

    sealed class TransactionResult {
        object Success : TransactionResult()
        data class Error(val message: String) : TransactionResult()
    }

    // Execute transfer
    @Synchronized
    fun executeTransfer(receiverLogin: String, amount: Double, isInstant: Boolean): TransactionResult {
        val currentUser = _currentLoggedInUser.value ?: return TransactionResult.Error("Błąd sesji: brak zalogowanego użytkownika")
        
        if (currentUser.login.equals(receiverLogin, ignoreCase = true)) {
            return TransactionResult.Error("Nie możesz przelać środków na własne konto")
        }

        val targetReceiver = _accounts.value.find { it.login.equals(receiverLogin.trim(), ignoreCase = true) }
            ?: return TransactionResult.Error("Odbiorca '$receiverLogin' nie istnieje")

        if (amount <= 0.0) {
            return TransactionResult.Error("Kwota musi być większa od zera")
        }

        // Determine fee
        val fee = if (isInstant) {
            if (amount > 100.0) {
                return TransactionResult.Error("Przelew ekspresowy (BLIK) jest dozwolony tylko do 100 SEMI")
            }
            0.0
        } else {
            // Regular transfer has a strict 3% fee
            amount * 0.03
        }

        val totalDebit = amount + fee
        if (currentUser.semiBalance < totalDebit) {
            return TransactionResult.Error("Niewystarczające środki (Wymagane: ${String.format("%.2f", totalDebit)} SEMI, Posiadasz: ${String.format("%.2f", currentUser.semiBalance)} SEMI)")
        }

        // Apply changes
        val updatedAccounts = _accounts.value.map { account ->
            when {
                // Sender
                account.login == currentUser.login -> {
                    account.copy(semiBalance = account.semiBalance - totalDebit)
                }
                // Receiver
                account.login == targetReceiver.login -> {
                    account.copy(semiBalance = account.semiBalance + amount)
                }
                // Management (Zarząd receives the fee)
                account.isManagement -> {
                    account.copy(semiBalance = account.semiBalance + fee)
                }
                else -> account
            }
        }

        _accounts.value = updatedAccounts
        // Update current user session data
        _currentLoggedInUser.value = updatedAccounts.find { it.login == currentUser.login }

        // Core transfer transaction
        val mainTx = BankTransaction(
            senderLogin = currentUser.login,
            receiverLogin = targetReceiver.login,
            amount = amount,
            currency = "SEMI",
            type = if (isInstant) "INSTANT" else "REGULAR",
            fee = fee,
            timestamp = System.currentTimeMillis()
        )

        val updatedTxs = listOf(mainTx) + _transactions.value
        _transactions.value = updatedTxs

        // Save local cache
        saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
        saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

        // Save online in background tasks
        repositoryScope.launch(Dispatchers.IO) {
            val ok1 = BankingSyncService.saveAccounts(updatedAccounts)
            val ok2 = BankingSyncService.saveTransactions(updatedTxs)
            Log.d(TAG, "Save transfer online status: accounts=$ok1, txs=$ok2")
        }

        // Send notification to sender
        sendNotification(
            targetUserLogin = currentUser.login,
            title = "Powiadomienie o wypłacie",
            description = "Wysłano ${String.format("%.2f", amount)} SEMI do ${targetReceiver.login}"
        )

        // Send notification to receiver
        sendNotification(
            targetUserLogin = targetReceiver.login,
            title = "Powiadomienie o wpłacie",
            description = "Otrzymano ${String.format("%.2f", amount)} SEMI od ${currentUser.login}"
        )

        return TransactionResult.Success
    }

    // Currency exchange Kantor
    @Synchronized
    fun executeExchange(semiAmount: Double, isBuying: Boolean): TransactionResult {
        val currentUser = _currentLoggedInUser.value ?: return TransactionResult.Error("Błąd sesji")
        
        if (semiAmount <= 0.0) {
            return TransactionResult.Error("Kwota musi być większa od zera")
        }

        if (isBuying) {
            // Buy SEMI: 5 PLN = 100 SEMI (1 SEMI = 0.05 PLN)
            val plnCost = semiAmount * 0.05
            if (currentUser.plnBalance < plnCost) {
                return TransactionResult.Error("Niewystarczające środki PLN (Potrzebujesz: ${String.format("%.2f", plnCost)} PLN, Posiadasz: ${String.format("%.2f", currentUser.plnBalance)} PLN)")
            }

            val updatedAccounts = _accounts.value.map { account ->
                if (account.login == currentUser.login) {
                    account.copy(
                        plnBalance = account.plnBalance - plnCost,
                        semiBalance = account.semiBalance + semiAmount
                    )
                } else account
            }
            _accounts.value = updatedAccounts
            _currentLoggedInUser.value = updatedAccounts.find { it.login == currentUser.login }

            val tx = BankTransaction(
                senderLogin = currentUser.login,
                receiverLogin = "KANTOR",
                amount = semiAmount,
                currency = "SEMI",
                type = "EXCHANGE_BUY",
                fee = plnCost,
                timestamp = System.currentTimeMillis()
            )
            val updatedTxs = listOf(tx) + _transactions.value
            _transactions.value = updatedTxs

            // Cache locally
            saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
            saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

            // Save online
            repositoryScope.launch(Dispatchers.IO) {
                BankingSyncService.saveAccounts(updatedAccounts)
                BankingSyncService.saveTransactions(updatedTxs)
            }

        } else {
            // Sell SEMI: 100 SEMI = 2.50 PLN (1 SEMI = 0.025 PLN)
            if (currentUser.semiBalance < semiAmount) {
                return TransactionResult.Error("Niewystarczające środki SEMI (Potrzebujesz: ${String.format("%.2f", semiAmount)} SEMI, Posiadasz: ${String.format("%.2f", currentUser.semiBalance)} SEMI)")
            }

            val plnIncome = semiAmount * 0.025
            val updatedAccounts = _accounts.value.map { account ->
                if (account.login == currentUser.login) {
                    account.copy(
                        semiBalance = account.semiBalance - semiAmount,
                        plnBalance = account.plnBalance + plnIncome
                    )
                } else account
            }
            _accounts.value = updatedAccounts
            _currentLoggedInUser.value = updatedAccounts.find { it.login == currentUser.login }

            val tx = BankTransaction(
                senderLogin = "KANTOR",
                receiverLogin = currentUser.login,
                amount = plnIncome,
                currency = "PLN",
                type = "EXCHANGE_SELL",
                fee = semiAmount,
                timestamp = System.currentTimeMillis()
            )
            val updatedTxs = listOf(tx) + _transactions.value
            _transactions.value = updatedTxs

            // Cache locally
            saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
            saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

            // Save online
            repositoryScope.launch(Dispatchers.IO) {
                BankingSyncService.saveAccounts(updatedAccounts)
                BankingSyncService.saveTransactions(updatedTxs)
            }
        }

        return TransactionResult.Success
    }

    // Admin direct updates
    @Synchronized
    fun adminUpdateBalance(
        targetLogin: String, 
        newSemi: Double, 
        newPln: Double, 
        title: String, 
        description: String
    ): TransactionResult {
        val target = _accounts.value.find { it.login.equals(targetLogin.trim(), ignoreCase = true) }
            ?: return TransactionResult.Error("Użytkownik '$targetLogin' nie istnieje")

        if (newSemi < 0.0 || newPln < 0.0) {
            return TransactionResult.Error("Salda nie mogą być ujemne")
        }

        val updatedAccounts = _accounts.value.map { account ->
            if (account.login.equals(targetLogin.trim(), ignoreCase = true)) {
                account.copy(semiBalance = newSemi, plnBalance = newPln)
            } else account
        }

        _accounts.value = updatedAccounts

        // Also update if editing current logged in user (e.g. editing admin balance)
        val currentSession = _currentLoggedInUser.value
        if (currentSession != null && currentSession.login.equals(targetLogin.trim(), ignoreCase = true)) {
            _currentLoggedInUser.value = updatedAccounts.find { it.login == currentSession.login }
        }

        // Register transaction
        val adminTx = BankTransaction(
            senderLogin = "ADMIN_MODIFICATION",
            receiverLogin = target.login,
            amount = newSemi,
            currency = "SEMI",
            type = "ADMIN_UPDATE",
            fee = newPln,
            timestamp = System.currentTimeMillis()
        )
        val updatedTxs = listOf(adminTx) + _transactions.value
        _transactions.value = updatedTxs

        // Cache locally
        saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
        saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

        // Save online
        repositoryScope.launch(Dispatchers.IO) {
            BankingSyncService.saveAccounts(updatedAccounts)
            BankingSyncService.saveTransactions(updatedTxs)
        }

        // Send instant notification!
        sendNotification(target.login, title, description)

        return TransactionResult.Success
    }

    // Real-time Background Action Sim (Push-type interaction)
    @Synchronized
    fun triggerSimulatedInboundTx(): BankTransaction? {
        val current = _currentLoggedInUser.value ?: return null
        if (current.isAdmin) return null // Don't disrupt admin view

        // Pick a random regular user from default keys
        val validSources = listOf("jakub", "jan", "kacper", "fabian").filter { it != current.login }
        val sourceLogin = if (validSources.isNotEmpty()) validSources.random() else "jakub"
        val transferAmount = (10..50).random().toDouble()

        // Apply credit
        val updatedAccounts = _accounts.value.map { account ->
            if (account.login == current.login) {
                account.copy(semiBalance = account.semiBalance + transferAmount)
            } else if (account.login == sourceLogin) {
                account.copy(semiBalance = (account.semiBalance - transferAmount).coerceAtLeast(0.0))
            } else account
        }

        _accounts.value = updatedAccounts
        _currentLoggedInUser.value = updatedAccounts.find { it.login == current.login }

        val simTx = BankTransaction(
            senderLogin = sourceLogin,
            receiverLogin = current.login,
            amount = transferAmount,
            currency = "SEMI",
            type = "INSTANT",
            fee = 0.0,
            timestamp = System.currentTimeMillis()
        )

        val updatedTxs = listOf(simTx) + _transactions.value
        _transactions.value = updatedTxs

        // Cache locally
        saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
        saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

        // Save online
        repositoryScope.launch(Dispatchers.IO) {
            BankingSyncService.saveAccounts(updatedAccounts)
            BankingSyncService.saveTransactions(updatedTxs)
        }

        // Trigger incoming transaction notification
        sendNotification(
            targetUserLogin = current.login,
            title = "Powiadomienie o wpłacie",
            description = "Otrzymano szybką wpłatę: ${String.format("%.2f", transferAmount)} SEMI od $sourceLogin"
        )

        return simTx
    }

    @Synchronized
    fun takeLoan(amount: Double, months: Int): TransactionResult {
        val currentUser = _currentLoggedInUser.value ?: return TransactionResult.Error("Błąd sesji")

        if (amount <= 0.0 || amount > 10000.0) {
            return TransactionResult.Error("Kwota kredytu musi być między 1 a 10 000 SEMI")
        }
        if (months !in 1..2) {
            return TransactionResult.Error("Okres kredytowania musi wynosić 1 lub 2 miesiące")
        }

        // Active loans check (max 1 loan?) Let's allow only 1 active loan at a time per user
        val activeLoan = _loans.value.find { it.userLogin == currentUser.login && it.remainingRepaymentAmount > 0 }
        if (activeLoan != null) {
            return TransactionResult.Error("Masz już aktywny kredyt. Spłać go, zanim weźmiesz kolejny.")
        }

        val interestRate = if (months == 1) 0.10 else 0.15
        val targetRepayment = amount * (1.0 + interestRate)
        val installmentAmount = targetRepayment / months

        val newLoan = BankLoan(
            userLogin = currentUser.login,
            amountBorrowed = amount,
            targetRepaymentAmount = targetRepayment,
            remainingRepaymentAmount = targetRepayment,
            totalInstallments = months,
            installmentsPaid = 0,
            installmentAmount = installmentAmount,
            timestamp = System.currentTimeMillis()
        )

        // Apply credit to user semiBalance
        val updatedAccounts = _accounts.value.map { account ->
            if (account.login == currentUser.login) {
                account.copy(semiBalance = account.semiBalance + amount)
            } else account
        }

        // Register transaction for loan received
        val tx = BankTransaction(
            senderLogin = "BANK_KREDYT",
            receiverLogin = currentUser.login,
            amount = amount,
            currency = "SEMI",
            type = "LOAN_RECEIVE",
            fee = 0.0,
            timestamp = System.currentTimeMillis()
        )

        val updatedLoans = listOf(newLoan) + _loans.value
        val updatedTxs = listOf(tx) + _transactions.value

        _accounts.value = updatedAccounts
        _loans.value = updatedLoans
        _transactions.value = updatedTxs
        _currentLoggedInUser.value = updatedAccounts.find { it.login == currentUser.login }

        // Cache locally
        saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
        saveLocalCache("cached_loans", loansAdapter.toJson(updatedLoans))
        saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

        // Save online
        repositoryScope.launch(Dispatchers.IO) {
            BankingSyncService.saveAccounts(updatedAccounts)
            BankingSyncService.saveLoans(updatedLoans)
            BankingSyncService.saveTransactions(updatedTxs)
        }

        sendNotification(currentUser.login, "Kredyt przyznany", "Otrzymano kredyt w wysokości ${String.format("%.2f", amount)} SEMI na $months mc")

        return TransactionResult.Success
    }

    @Synchronized
    fun payInstallment(loanId: String): TransactionResult {
        val currentUser = _currentLoggedInUser.value ?: return TransactionResult.Error("Błąd sesji")
        val loan = _loans.value.find { it.id == loanId } ?: return TransactionResult.Error("Kredyt nie istnieje")

        if (loan.remainingRepaymentAmount <= 0) {
            return TransactionResult.Error("Kredyt został już w pełni spłacony")
        }

        val amountToPay = if (loan.installmentsPaid + 1 == loan.totalInstallments) {
            // Last installment handles any rounding issues
            loan.remainingRepaymentAmount
        } else {
            loan.installmentAmount
        }

        if (currentUser.semiBalance < amountToPay) {
            return TransactionResult.Error("Niewystarczające środki na spłatę raty (Potrzebujesz: ${String.format("%.2f", amountToPay)} SEMI)")
        }

        val updatedAccounts = _accounts.value.map { account ->
            if (account.login == currentUser.login) {
                account.copy(semiBalance = account.semiBalance - amountToPay)
            } else account
        }

        val updatedLoan = loan.copy(
            remainingRepaymentAmount = (loan.remainingRepaymentAmount - amountToPay).coerceAtLeast(0.0),
            installmentsPaid = loan.installmentsPaid + 1
        )

        val updatedLoans = _loans.value.map { if (it.id == loanId) updatedLoan else it }

        val tx = BankTransaction(
            senderLogin = currentUser.login,
            receiverLogin = "BANK_KREDYT",
            amount = amountToPay,
            currency = "SEMI",
            type = "LOAN_PAYMENT",
            fee = 0.0,
            timestamp = System.currentTimeMillis()
        )

        val updatedTxs = listOf(tx) + _transactions.value

        _accounts.value = updatedAccounts
        _loans.value = updatedLoans
        _transactions.value = updatedTxs
        _currentLoggedInUser.value = updatedAccounts.find { it.login == currentUser.login }

        // Cache locally
        saveLocalCache("cached_accounts", accountsAdapter.toJson(updatedAccounts))
        saveLocalCache("cached_loans", loansAdapter.toJson(updatedLoans))
        saveLocalCache("cached_txs", txsAdapter.toJson(updatedTxs))

        // Save online
        repositoryScope.launch(Dispatchers.IO) {
            BankingSyncService.saveAccounts(updatedAccounts)
            BankingSyncService.saveLoans(updatedLoans)
            BankingSyncService.saveTransactions(updatedTxs)
        }

        sendNotification(currentUser.login, "Rata spłacona", "Pomyślnie spłacono ratę kredytu: ${String.format("%.2f", amountToPay)} SEMI")

        return TransactionResult.Success
    }
}
