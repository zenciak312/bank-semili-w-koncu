import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../services/firebase_service.dart';

class AdminDashboardScreen extends StatelessWidget {
  const AdminDashboardScreen({super.key});

  void _showEditBalanceDialog(BuildContext context, UserSession account) {
    showDialog(
      context: context,
      builder: (context) => _AdminEditBalanceDialog(account: account),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final firebaseService = Provider.of<FirebaseService>(context, listen: false);

    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            Icon(Icons.security, color: theme.colorScheme.tertiary),
            const SizedBox(width: 10),
            const Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text("KONSOLA ADMIN", style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, letterSpacing: 1.5, color: Colors.amber)),
                Text("Zarządzanie kontami", style: TextStyle(fontSize: 16, fontWeight: FontWeight.black)),
              ],
            )
          ],
        ),
        backgroundColor: const Color(0xFF0E101C),
        actions: [
          IconButton(
            icon: const Icon(Icons.logout, color: Colors.redAccent),
            onPressed: () => firebaseService.logout(),
          )
        ],
      ),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              // Security Warning Box
              Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: const Color(0xFF221A10),
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: Colors.amber.withOpacity(0.3)),
                ),
                child: const Row(
                  children: [
                    Icon(Icons.warning_amber, color: Colors.amber, size: 24),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Text(
                        "Uprawnienia administratora bazodanowego (Konto 11). Masz prawo podglądu loginów/haseł oraz bezpośredniej modyfikacji sald w Firebase Firestore.",
                        style: TextStyle(color: Colors.amber, fontSize: 11, fontWeight: FontWeight.bold, height: 1.3),
                      ),
                    )
                  ],
                ),
              ),
              const SizedBox(height: 16),

              const Text(
                "WYKAZ KONT KLIENTÓW W FIRESTORE (12):",
                style: TextStyle(color: Colors.white54, fontSize: 10, fontWeight: FontWeight.bold, letterSpacing: 1),
              ),
              const SizedBox(height: 10),

              // Live stream grid of all accounts
              Expanded(
                child: StreamBuilder<List<UserSession>>(
                  stream: firebaseService.allAccountsStream,
                  builder: (context, snapshot) {
                    if (snapshot.connectionState == ConnectionState.waiting) {
                      return const Center(child: CircularProgressIndicator());
                    }
                    final accounts = snapshot.data ?? [];
                    if (accounts.isEmpty) {
                      return const Center(child: Text("Brak kont w bazie danych."));
                    }

                    return GridView.builder(
                      gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                        crossAxisCount: 2,
                        crossAxisSpacing: 10,
                        mainAxisSpacing: 10,
                        childAspectRatio: 0.85,
                      ),
                      itemCount: accounts.length,
                      itemBuilder: (context, index) {
                        final account = accounts[index];
                        final isActAdmin = account.isAdmin;
                        final isActMgt = account.isManagement;

                        return Card(
                          color: const Color(0xFF141624),
                          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                          child: Padding(
                            padding: const EdgeInsets.all(12),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                  children: [
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment: CrossAxisAlignment.start,
                                        children: [
                                          Text(
                                            account.login.toUpperCase(),
                                            style: TextStyle(
                                              fontWeight: FontWeight.black,
                                              fontSize: 14,
                                              color: isActAdmin
                                                  ? theme.colorScheme.tertiary
                                                  : (isActMgt ? theme.colorScheme.secondary : Colors.white),
                                            ),
                                          ),
                                          Text("Haslo: ${account.password}", style: const TextStyle(fontSize: 10, color: Colors.white38)),
                                        ],
                                      ),
                                    ),
                                    IconButton(
                                      icon: const Icon(Icons.edit, size: 14, color: Color(0xFF00FF7F)),
                                      style: IconButton.styleFrom(
                                        backgroundColor: const Color(0xFF1E2135),
                                        minimumSize: const Size(28, 28),
                                        padding: EdgeInsets.zero,
                                      ),
                                      onPressed: () => _showEditBalanceDialog(context, account),
                                    )
                                  ],
                                ),
                                const Divider(color: Colors.white10),
                                Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Row(
                                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                      children: [
                                        const Text("SEMI:", style: TextStyle(fontSize: 10, color: Colors.white38)),
                                        Text(account.semiBalance.toStringAsFixed(2), style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: theme.colorScheme.primary)),
                                      ],
                                    ),
                                    Row(
                                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                      children: [
                                        const Text("PLN:", style: TextStyle(fontSize: 10, color: Colors.white38)),
                                        Text(account.plnBalance.toStringAsFixed(2), style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: theme.colorScheme.secondary)),
                                      ],
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 4),
                                Container(
                                  padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                                  decoration: BoxDecoration(
                                    color: isActAdmin
                                        ? Colors.amber.withOpacity(0.12)
                                        : (isActMgt ? Colors.cyan.withOpacity(0.12) : Colors.white.withOpacity(0.05)),
                                    borderRadius: BorderRadius.circular(4),
                                  ),
                                  child: Text(
                                    isActAdmin ? "ADMINISTRATOR" : (isActMgt ? "ZARZĄD" : "KLIENT"),
                                    style: TextStyle(
                                      fontSize: 8,
                                      fontWeight: FontWeight.bold,
                                      color: isActAdmin ? Colors.amber : (isActMgt ? Colors.cyan : Colors.white70),
                                    ),
                                  ),
                                )
                              ],
                            ),
                          ),
                        );
                      },
                    );
                  },
                ),
              )
            ],
          ),
        ),
      ),
    );
  }
}

// Balance Override Dialog for Firestore database correction
class _AdminEditBalanceDialog extends StatefulWidget {
  final UserSession account;
  const _AdminEditBalanceDialog({required this.account});

  @override
  State<_AdminEditBalanceDialog> createState() => _AdminEditBalanceDialogState();
}

class _AdminEditBalanceDialogState extends State<_AdminEditBalanceDialog> {
  late TextEditingController _semiEditController;
  late TextEditingController _plnEditController;
  String? _dialogError;

  @override
  void initState() {
    super.initState();
    _semiEditController = TextEditingController(text: widget.account.semiBalance.toString());
    _plnEditController = TextEditingController(text: widget.account.plnBalance.toString());
  }

  @override
  void dispose() {
    _semiEditController.dispose();
    _plnEditController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final firebaseService = Provider.of<FirebaseService>(context, listen: false);

    return AlertDialog(
      backgroundColor: const Color(0xFF141624),
      title: Text("Korekta: ${widget.account.login.toUpperCase()}", style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          TextField(
            controller: _semiEditController,
            style: const TextStyle(color: Colors.white),
            keyboardType: const TextInputType.numberWithOptions(decimal: true),
            decoration: const InputDecoration(labelText: "Nowe Saldo SEMI", border: OutlineInputBorder()),
          ),
          const SizedBox(height: 12),
          TextField(
            controller: _plnEditController,
            style: const TextStyle(color: Colors.white),
            keyboardType: const TextInputType.numberWithOptions(decimal: true),
            decoration: const InputDecoration(labelText: "Nowe Saldo PLN", border: OutlineInputBorder()),
          ),
          if (_dialogError != null) ...[
            const SizedBox(height: 10),
            Text(_dialogError!, style: TextStyle(color: theme.colorScheme.error, fontSize: 12, fontWeight: FontWeight.bold)),
          ]
        ],
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text("Anuluj", style: TextStyle(color: Colors.white54)),
        ),
        ElevatedButton(
          style: ElevatedButton.styleFrom(backgroundColor: theme.colorScheme.tertiary, foregroundColor: Colors.black),
          onPressed: () async {
            final newSemiVal = double.tryParse(_semiEditController.text) ?? -1.0;
            final newPlnVal = double.tryParse(_plnEditController.text) ?? -1.0;

            if (newSemiVal < 0 || newPlnVal < 0) {
              setState(() => _dialogError = "Salda nie mogą być ujemne.");
              return;
            }

            final err = await firebaseService.adminModifyBalances(
              targetUserLogin: widget.account.login,
              newSemi: newSemiVal,
              newPln: newPlnVal,
            );

            if (mounted) {
              if (err == null) {
                Navigator.pop(context);
              } else {
                setState(() => _dialogError = err);
              }
            }
          },
          child: const Text("Zapisz", style: TextStyle(fontWeight: FontWeight.bold)),
        )
      ],
    );
  }
}
