import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:intl/intl.dart';
import '../services/firebase_service.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  int _currentTab = 0; // 0: Home, 1: History, 2: Kantor

  @override
  Widget build(BuildContext context) {
    final firebaseService = Provider.of<FirebaseService>(context);
    final user = firebaseService.currentUser;

    if (user == null) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }

    final List<Widget> tabs = [
      _HomeTab(user: user),
      const _HistoryTab(),
      _KantorTab(user: user),
    ];

    return Scaffold(
      bottomNavigationBar: BottomNavigationBar(
        currentIndex: _currentTab,
        onTap: (index) => setState(() => _currentTab = index),
        backgroundColor: const Color(0xFF0E101C),
        selectedItemColor: Theme.of(context).colorScheme.primary,
        unselectedItemColor: Colors.white54,
        items: const [
          BottomNavigationBarItem(icon: Icon(Icons.home), label: "Główna"),
          BottomNavigationBarItem(icon: Icon(Icons.history), label: "Historia"),
          BottomNavigationBarItem(icon: Icon(Icons.currency_exchange), label: "Kantor"),
        ],
      ),
      body: SafeArea(
        child: tabs[_currentTab],
      ),
    );
  }
}

// ================== HOME TAB ==================
class _HomeTab extends StatelessWidget {
  final UserSession user;
  const _HomeTab({required this.user});

  void _showTransferDialog(BuildContext context) {
    showDialog(
      context: context,
      builder: (context) => const _TransferDialog(),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final firebaseService = Provider.of<FirebaseService>(context);

    return SingleChildScrollView(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Header Bar
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text("Witaj z powrotem,", style: TextStyle(color: Colors.white54, fontSize: 13)),
                  Text(
                    user.login,
                    style: const TextStyle(color: Colors.white, fontSize: 22, fontWeight: FontWeight.bold),
                  ),
                ],
              ),
              IconButton(
                icon: const Icon(Icons.logout, color: Colors.white),
                style: IconButton.styleFrom(backgroundColor: const Color(0xFF1E2135)),
                onPressed: () => firebaseService.logout(),
              ),
            ],
          ),
          const SizedBox(height: 24),

          const Text(
            "TWOJE SALDA W CZASIE RZECZYWISTYM",
            style: TextStyle(color: Colors.white54, fontSize: 10, fontWeight: FontWeight.bold, letterSpacing: 1),
          ),
          const SizedBox(height: 10),

          // SEMI Balance Card
          _BalanceCard(
            title: "Portfel SEMI",
            balance: user.semiBalance,
            currency: "SEMI",
            colors: const [Color(0xFF0F3E22), Color(0xFF062312)],
          ),
          const SizedBox(height: 12),

          // PLN Balance Card
          _BalanceCard(
            title: "Portfel PLN",
            balance: user.plnBalance,
            currency: "PLN",
            colors: const [Color(0xFF10283E), Color(0xFF071728)],
          ),
          const SizedBox(height: 24),

          // Direct Transfer Trigger button
          ElevatedButton.icon(
            onPressed: () => _showTransferDialog(context),
            icon: const Icon(Icons.send, color: Colors.black),
            label: const Text("Wykonaj szybki przelew", style: TextStyle(fontWeight: FontWeight.bold)),
            style: ElevatedButton.styleFrom(
              backgroundColor: theme.colorScheme.primary,
              foregroundColor: Colors.black,
              minimumSize: const Size.fromHeight(56),
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
            ),
          ),
          const SizedBox(height: 32),

          const Text(
            "OSTATNIE TRANSAKCJE",
            style: TextStyle(color: Colors.white54, fontSize: 10, fontWeight: FontWeight.bold, letterSpacing: 1),
          ),
          const SizedBox(height: 12),

          // Live historic snapshot streams matching Firebase
          StreamBuilder<List<Map<String, dynamic>>>(
            stream: firebaseService.getTransactionsStream(),
            builder: (context, snapshot) {
              if (snapshot.connectionState == ConnectionState.waiting) {
                return const Center(child: CircularProgressIndicator());
              }
              final txs = snapshot.data ?? [];
              if (txs.isEmpty) {
                return Container(
                  height: 120,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(
                    color: const Color(0xFF141622),
                    borderRadius: BorderRadius.circular(16),
                  ),
                  child: const Text("Brak ostatnich transakcji", style: TextStyle(color: Colors.white38)),
                );
              }

              return ListView.separated(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                itemCount: txs.length.clamp(0, 5),
                separatorBuilder: (_, __) => const SizedBox(height: 8),
                itemBuilder: (context, index) {
                  return _TransactionRow(tx: txs[index], activeUserLogin: user.login);
                },
              );
            },
          ),
        ],
      ),
    );
  }
}

// ================== HISTORY TAB ==================
class _HistoryTab extends StatelessWidget {
  const _HistoryTab();

  @override
  Widget build(BuildContext context) {
    final firebaseService = Provider.of<FirebaseService>(context);
    final user = firebaseService.currentUser!;

    return Padding(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            "HISTORIA TRANSAKCJI",
            style: TextStyle(color: Colors.white, fontSize: 20, fontWeight: FontWeight.black),
          ),
          Text(
            "Real-time audit z bazy dokumentowej Firebase Firestore",
            style: TextStyle(color: Colors.white.withOpacity(0.5), fontSize: 11),
          ),
          const SizedBox(height: 16),
          Expanded(
            child: StreamBuilder<List<Map<String, dynamic>>>(
              stream: firebaseService.getTransactionsStream(),
              builder: (context, snapshot) {
                if (snapshot.connectionState == ConnectionState.waiting) {
                  return const Center(child: CircularProgressIndicator());
                }
                final txs = snapshot.data ?? [];
                if (txs.isEmpty) {
                  return const Center(child: Text("Brak historii operacji.", style: TextStyle(color: Colors.white54)));
                }

                return ListView.separated(
                  itemCount: txs.length,
                  separatorBuilder: (_, __) => const SizedBox(height: 8),
                  itemBuilder: (context, index) {
                    return _TransactionRow(tx: txs[index], activeUserLogin: user.login, showDetails: true);
                  },
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}

// ================== KANTOR TAB ==================
class _KantorTab extends StatefulWidget {
  final UserSession user;
  const _KantorTab({required this.user});

  @override
  State<_KantorTab> createState() => _KantorTabState();
}

class _KantorTabState extends State<_KantorTab> {
  final TextEditingController _amountController = TextEditingController();
  bool _isBuying = true;
  String? _feedback;
  bool _feedbackSuccess = false;

  @override
  void dispose() {
    _amountController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final firebaseService = Provider.of<FirebaseService>(context, listen: false);

    final amountRaw = double.tryParse(_amountController.text) ?? 0.0;
    final rate = _isBuying ? 0.05 : 0.025;
    final estimatedPln = amountRaw * rate;

    return SingleChildScrollView(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          const Text("KANTOR INTERNETOWY", style: TextStyle(color: Colors.white, fontSize: 20, fontWeight: FontWeight.bold)),
          const SizedBox(height: 4),
          const Text("Wymiana walut PLN <-> SEMI bez spreadu pośredników", style: TextStyle(color: Colors.white54, fontSize: 11)),
          const SizedBox(height: 20),

          // Rates Summary Cards
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(color: const Color(0xFF141624), borderRadius: BorderRadius.circular(20)),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceAround,
              children: [
                Column(
                  children: [
                    const Text("Kupno SEMI (Płacisz PLN)", style: TextStyle(fontSize: 11, color: Colors.white54)),
                    const SizedBox(height: 4),
                    Text("100 SEMI = 5.00 PLN", style: TextStyle(fontSize: 15, fontWeight: FontWeight.bold, color: theme.colorScheme.primary)),
                  ],
                ),
                Container(width: 1, height: 40, color: Colors.white12),
                Column(
                  children: [
                    const Text("Sprzedaż SEMI (Dostajesz PLN)", style: TextStyle(fontSize: 11, color: Colors.white54)),
                    const SizedBox(height: 4),
                    Text("100 SEMI = 2.50 PLN", style: TextStyle(fontSize: 15, fontWeight: FontWeight.bold, color: theme.colorScheme.tertiary)),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 24),

          // Switch action
          Row(
            children: [
              Expanded(
                child: InkWell(
                  onTap: () => setState(() {
                    _isBuying = true;
                    _feedback = null;
                  }),
                  child: Container(
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    decoration: BoxDecoration(
                      color: _isBuying ? theme.colorScheme.primary : Colors.transparent,
                      borderRadius: BorderRadius.circular(10),
                    ),
                    alignment: Alignment.Center,
                    child: Text("KUP SEMI", style: TextStyle(color: _isBuying ? Colors.black : Colors.white, fontWeight: FontWeight.bold)),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: InkWell(
                  onTap: () => setState(() {
                    _isBuying = false;
                    _feedback = null;
                  }),
                  child: Container(
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    decoration: BoxDecoration(
                      color: !_isBuying ? theme.colorScheme.tertiary : Colors.transparent,
                      borderRadius: BorderRadius.circular(10),
                    ),
                    alignment: Alignment.Center,
                    child: Text("SPRZEDAJ SEMI", style: TextStyle(color: !_isBuying ? Colors.black : Colors.white, fontWeight: FontWeight.bold)),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 24),

          TextField(
            controller: _amountController,
            style: const TextStyle(color: Colors.white),
            keyboardType: const TextInputType.numberWithOptions(decimal: true),
            onChanged: (val) => setState(() {}),
            decoration: InputDecoration(
              labelText: "Kwota w walucie SEMI",
              focusedBorder: OutlineInputBorder(
                borderSide: BorderSide(color: _isBuying ? theme.colorScheme.primary : theme.colorScheme.tertiary),
              ),
              border: const OutlineInputBorder(),
            ),
          ),
          const SizedBox(height: 14),

          if (amountRaw > 0)
            Container(
              padding: const EdgeInsets.all(14),
              color: Colors.white.withOpacity(0.04),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text("Ekwiwalent w PLN:", style: TextStyle(color: Colors.white54)),
                  Text(
                    "${estimatedPln.toStringAsFixed(2)} PLN",
                    style: TextStyle(fontWeight: FontWeight.bold, color: _isBuying ? Colors.red : theme.colorScheme.primary, fontSize: 16),
                  )
                ],
              ),
            ),
          const SizedBox(height: 14),

          if (_feedback != null)
            Text(
              _feedback!,
              style: TextStyle(color: _feedbackSuccess ? theme.colorScheme.primary : theme.colorScheme.error, fontWeight: FontWeight.bold),
              textAlign: TextAlign.center,
            ),

          const SizedBox(height: 32),

          ElevatedButton(
            onPressed: () async {
              if (amountRaw <= 0) {
                setState(() {
                  _feedbackSuccess = false;
                  _feedback = "Wprowadź prawidłową ilość SEMI.";
                });
                return;
              }

              final err = await firebaseService.executeExchange(semiAmount: amountRaw, isBuying: _isBuying);
              setState(() {
                if (err == null) {
                  _feedbackSuccess = true;
                  _feedback = "Zlecenie zrealizowane poprawnie!";
                  _amountController.clear();
                } else {
                  _feedbackSuccess = false;
                  _feedback = err;
                }
              });
            },
            style: ElevatedButton.styleFrom(
              backgroundColor: _isBuying ? theme.colorScheme.primary : theme.colorScheme.tertiary,
              foregroundColor: Colors.black,
              padding: const EdgeInsets.symmetric(vertical: 16),
              shape: RoundedCornerShape(12),
            ),
            child: Text("DOKONAJ WYMIANY", style: const TextStyle(fontWeight: FontWeight.bold)),
          ),
        ],
      ),
    );
  }
}

// ================== SHARED SUBCOMPONENTS ==================
class _BalanceCard extends StatelessWidget {
  final String title;
  final double balance;
  final String currency;
  final List<Color> colors;

  const _BalanceCard({
    required this.title,
    required this.balance,
    required this.currency,
    required this.colors,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: colors),
        borderRadius: BorderRadius.circular(20),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(title.toUpperCase(), style: const TextStyle(color: Colors.white60, fontSize: 10, fontWeight: FontWeight.bold, letterSpacing: 1.5)),
          const SizedBox(height: 6),
          Row(
            crossAxisAlignment: CrossAxisAlignment.baseline,
            textBaseline: TextBaseline.alphabetic,
            children: [
              Text(
                balance.toStringAsFixed(2),
                style: const TextStyle(color: Colors.white, fontSize: 30, fontWeight: FontWeight.black, letterSpacing: -1),
              ),
              const SizedBox(width: 6),
              Text(currency, style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16, color: currency == 'SEMI' ? const Color(0xFF00FF7F) : const Color(0xFF00F0FF))),
            ],
          ),
        ],
      ),
    );
  }
}

class _TransactionRow extends StatelessWidget {
  final Map<String, dynamic> tx;
  final String activeUserLogin;
  final bool showDetails;

  const _TransactionRow({required this.tx, required this.activeUserLogin, this.showDetails = false});

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final isIncoming = (tx['receiverLogin'] ?? '').toString().toLowerCase() == activeUserLogin.toLowerCase();
    final bool isExchange = tx['type'].toString().startsWith("EXCHANGE");
    final bool isSystem = tx['senderLogin'] == 'system' || tx['senderLogin'] == 'ADMIN_CORRECTION';

    String title = "";
    String subtitle = "";
    String balanceStr = "";
    Color valueColor = Colors.white;

    final date = DateTime.fromMillisecondsSinceEpoch(tx['timestamp'] ?? 0);
    final dateStr = DateFormat("dd.MM HH:mm").format(date);

    if (isSystem) {
      title = tx['senderLogin'] == 'ADMIN_CORRECTION' ? "Korekta salda" : "Zasilenie powitalne";
      subtitle = dateStr;
      balanceStr = "+${tx['amount'].toStringAsFixed(2)} SEMI";
      valueColor = theme.colorScheme.primary;
    } else if (isExchange) {
      final isBuy = tx['type'] == 'EXCHANGE_BUY';
      title = isBuy ? "Zakup waluty SEMI" : "Sprzedaż waluty";
      subtitle = dateStr;
      balanceStr = isBuy ? "+${tx['amount'].toStringAsFixed(2)} SEMI" : "+${tx['amount'].toStringAsFixed(2)} PLN";
      valueColor = isBuy ? theme.colorScheme.primary : theme.colorScheme.secondary;
    } else {
      if (isIncoming) {
        title = "Otrzymano od ${tx['senderLogin']}";
        subtitle = tx['type'] == 'INSTANT' ? "BLIK \u2022 $dateStr" : "Konto \u2022 $dateStr";
        balanceStr = "+${tx['amount'].toStringAsFixed(2)} ${tx['currency']}";
        valueColor = theme.colorScheme.primary;
      } else {
        title = "Przelew do ${tx['receiverLogin']}";
        subtitle = tx['type'] == 'INSTANT' ? "BLIK \u2022 $dateStr" : "Konto \u2022 $dateStr";
        final totalDebit = (tx['amount'] ?? 0) + (tx['fee'] ?? 0);
        balanceStr = "-${totalDebit.toStringAsFixed(2)} ${tx['currency']}";
        valueColor = theme.colorScheme.error;
      }
    }

    return Card(
      color: const Color(0xFF141624),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 14)),
                  Text(subtitle, style: const TextStyle(color: Colors.white38, fontSize: 11)),
                  if (showDetails && (tx['fee'] ?? 0.0) > 0.0) ...[
                    const SizedBox(height: 4),
                    Text(
                      isExchange ? "Masa własna: ${(tx['fee'] as double).toStringAsFixed(2)}" : "W tym prowizja banku (3%): ${(tx['fee'] as double).toStringAsFixed(2)} SEMI",
                      style: TextStyle(fontSize: 10, color: theme.colorScheme.tertiary, fontWeight: FontWeight.bold),
                    )
                  ]
                ],
              ),
            ),
            Text(balanceStr, style: TextStyle(color: valueColor, fontWeight: FontWeight.black, fontSize: 15)),
          ],
        ),
      ),
    );
  }
}

// Rapid dialog for making a transfer
class _TransferDialog extends StatefulWidget {
  const _TransferDialog();

  @override
  State<_TransferDialog> createState() => _TransferDialogState();
}

class _TransferDialogState extends State<_TransferDialog> {
  final TextEditingController _receiverController = TextEditingController();
  final TextEditingController _amountController = TextEditingController();
  bool _isInstant = true;
  String? _dialogError;

  @override
  void dispose() {
    _receiverController.dispose();
    _amountController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final firebaseService = Provider.of<FirebaseService>(context, listen: false);

    final amountRaw = double.tryParse(_amountController.text) ?? 0.0;
    final double fee = _isInstant ? 0.0 : amountRaw * 0.03;

    return AlertDialog(
      backgroundColor: const Color(0xFF141624),
      title: const Text("Wykonaj przelew SEMI", style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // Switch BLIK / Regular
            Row(
              children: [
                Expanded(
                  child: ChoiceChip(
                    label: const Text("BLIK (0% fee)", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                    selected: _isInstant,
                    onSelected: (val) => setState(() => _isInstant = true),
                    selectedColor: theme.colorScheme.primary,
                    labelStyle: TextStyle(color: _isInstant ? Colors.black : Colors.white),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: ChoiceChip(
                    label: const Text("Zwykły (3% fee)", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                    selected: !_isInstant,
                    onSelected: (val) => setState(() => _isInstant = false),
                    selectedColor: theme.colorScheme.secondary,
                    labelStyle: TextStyle(color: !_isInstant ? Colors.black : Colors.white),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 16),
            TextField(
              controller: _receiverController,
              style: const TextStyle(color: Colors.white),
              decoration: const InputDecoration(labelText: "Login odbiorcy", border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),
            TextField(
              controller: _amountController,
              style: const TextStyle(color: Colors.white),
              keyboardType: const TextInputType.withSenderDecision(),
              onChanged: (val) => setState(() {}),
              decoration: const InputDecoration(labelText: "Kwota SEMI", border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),

            if (amountRaw > 0)
              Text(
                _isInstant
                    ? (amountRaw > 100
                        ? "BLIK obsługuje tylko kwoty do 100 SEMI! Wybierz przelew zwykły."
                        : "Prowizja BLIK: 0.00 SEMI")
                    : "Prowizja (3%): Zostanie pobrane dodatkowo ${fee.toStringAsFixed(2)} SEMI i przekazane do Zarządu (Account 12)",
                style: TextStyle(
                  fontSize: 11,
                  color: _isInstant && amountRaw > 100 ? theme.colorScheme.error : theme.colorScheme.tertiary,
                  fontWeight: FontWeight.bold,
                ),
              ),

            if (_dialogError != null) ...[
              const SizedBox(height: 12),
              Text(_dialogError!, style: TextStyle(color: theme.colorScheme.error, fontSize: 12, fontWeight: FontWeight.bold)),
            ],
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text("Anuluj", style: TextStyle(color: Colors.white54)),
        ),
        ElevatedButton(
          style: ElevatedButton.styleFrom(backgroundColor: theme.colorScheme.primary, foregroundColor: Colors.black),
          onPressed: () async {
            final dest = _receiverController.text.trim();
            if (dest.isEmpty) {
              setState(() => _dialogError = "Podaj login odbiorcy.");
              return;
            }
            if (amountRaw <= 0) {
              setState(() => _dialogError = "Wprowadź poprawną kwotę.");
              return;
            }

            final error = await firebaseService.executeTransfer(
              receiverLogin: dest,
              amount: amountRaw,
              isInstant: _isInstant,
            );

            if (mounted) {
              if (error == null) {
                Navigator.pop(context);
                ScaffoldMessenger.of(context).showSnackBar(
                  SnackBar(
                    content: Text("Przelew do $dest w kwocie $amountRaw SEMI wysłany pomyślnie!"),
                    backgroundColor: theme.colorScheme.primary,
                  ),
                );
              } else {
                setState(() => _dialogError = error);
              }
            }
          },
          child: const Text("Wyślij", style: TextStyle(fontWeight: FontWeight.bold)),
        ),
      ],
    );
  }
}

extension on TextInputType {
  static withSenderDecision() => const TextInputType.numberWithOptions(decimal: true);
}
