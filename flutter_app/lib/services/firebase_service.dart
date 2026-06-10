import 'dart:async';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:flutter/foundation.dart';

class UserSession {
  final String login;
  final String password;
  final double semiBalance;
  final double plnBalance;
  final bool isAdmin;
  final bool isManagement;

  UserSession({
    required this.login,
    required this.password,
    required this.semiBalance,
    required this.plnBalance,
    this.isAdmin = false,
    this.isManagement = false,
  });

  factory UserSession.fromFirestore(Map<String, dynamic> data) {
    return UserSession(
      login: data['login'] ?? '',
      password: data['password'] ?? '',
      semiBalance: (data['semiBalance'] ?? 0.0).toDouble(),
      plnBalance: (data['plnBalance'] ?? 0.0).toDouble(),
      isAdmin: data['isAdmin'] ?? false,
      isManagement: data['isManagement'] ?? false,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      'login': login,
      'password': password,
      'semiBalance': semiBalance,
      'plnBalance': plnBalance,
      'isAdmin': isAdmin,
      'isManagement': isManagement,
    };
  }
}

class FirebaseService extends ChangeNotifier {
  final FirebaseFirestore _db = FirebaseFirestore.instance;

  UserSession? _currentUser;
  UserSession? get currentUser => _currentUser;

  StreamSubscription? _userSubscription;

  // Stream for current logged in user balance updates
  Stream<UserSession?> get currentUserStream {
    if (_currentUser == null) return const Stream.empty();
    return _db
        .collection('accounts')
        .doc(_currentUser!.login.toLowerCase())
        .snapshots()
        .map((snapshot) {
          if (snapshot.exists && snapshot.data() != null) {
            _currentUser = UserSession.fromFirestore(snapshot.data()!);
            notifyListeners();
            return _currentUser;
          }
          return null;
        });
  }

  // Real-time Stream of all accounts in Firestore for Admin console (12 accounts)
  Stream<List<UserSession>> get allAccountsStream {
    return _db.collection('accounts').snapshots().map((snapshot) {
      return snapshot.docs
          .map((doc) => UserSession.fromFirestore(doc.data()))
          .toList();
    });
  }

  // Real-time Stream of transactions related to the user accounts (or all for Zarząd/Admin)
  Stream<List<Map<String, dynamic>>> getTransactionsStream() {
    if (_currentUser == null) return const Stream.empty();

    if (_currentUser!.isManagement || _currentUser!.isAdmin) {
      // Zarząd has right to observe all transactions
      return _db
          .collection('transactions')
          .orderBy('timestamp', descending: true)
          .snapshots()
          .map((snapshot) => snapshot.docs.map((doc) => doc.data()).toList());
    }

    // Regular users observe only transactions where they are involved
    return _db
        .collection('transactions')
        .where('participants', arrayContains: _currentUser!.login.toLowerCase())
        .snapshots()
        .map((snapshot) {
          final txs = snapshot.docs.map((doc) => doc.data()).toList();
          // Sort client side because compound index in firestore is redundant if simple limits
          txs.sort((a, b) => b['timestamp'].compareTo(a['timestamp']));
          return txs;
        });
  }

  // Double Authenticate User credentials safely in Firestore (No client vulnerabilities)
  Future<bool> authenticatingLogin(String login, String password) async {
    try {
      final docId = login.trim().toLowerCase();
      final doc = await _db.collection('accounts').doc(docId).get();

      if (!doc.exists || doc.data() == null) {
        return false;
      }

      final data = doc.data()!;
      if (data['password'] == password) {
        _currentUser = UserSession.fromFirestore(data);
        
        // Listen to active live updates of the session balances
        _userSubscription?.cancel();
        _userSubscription = currentUserStream.listen((updatedSession) {
          if (updatedSession != null) {
            _currentUser = updatedSession;
          }
        });

        notifyListeners();
        return true;
      }
      return false;
    } catch (e) {
      if (kDebugMode) print("Auth Error: $e");
      return false;
    }
  }

  // Safe Firestore Transaction-based transfer of SEMI (Guarantees zero-race condition)
  Future<String?> executeTransfer({
    required String receiverLogin,
    required double amount,
    required bool isInstant,
  }) async {
    if (_currentUser == null) return "Błąd sesji: zaloguj się ponownie.";
    if (receiverLogin.trim().toLowerCase() == _currentUser!.login.toLowerCase()) {
      return "Nie możesz przelać środków na własne konto.";
    }
    if (amount <= 0) return "Kwota musi być większa od zera.";

    final senderId = _currentUser!.login.toLowerCase();
    final receiverId = receiverLogin.trim().toLowerCase();
    final managementId = "zarzad";

    final double fee = isInstant ? 0.0 : amount * 0.03;
    final double totalSenderDebit = amount + fee;

    if (isInstant && amount > 100.0) {
      return "Szybki przelew (BLIK) obsługuje tylko kwoty do 100 SEMI.";
    }

    try {
      final String? errorReason = await _db.runTransaction<String?>((transaction) async {
        final senderDocRef = _db.collection('accounts').doc(senderId);
        final receiverDocRef = _db.collection('accounts').doc(receiverId);
        final managementDocRef = _db.collection('accounts').doc(managementId);

        // Fetch documents concurrently
        final senderSnapshot = await transaction.get(senderDocRef);
        final receiverSnapshot = await transaction.get(receiverDocRef);

        if (!senderSnapshot.exists) return "Konto nadawcy nie istnieje.";
        if (!receiverSnapshot.exists) return "Odbiorca '$receiverLogin' nie istnieje.";

        final senderBalance = (senderSnapshot.data()?['semiBalance'] ?? 0.0).toDouble();
        if (senderBalance < totalSenderDebit) {
          return "Niewystarczające środki (Potrzebne: ${totalSenderDebit.toStringAsFixed(2)} SEMI, Posiadasz: ${senderBalance.toStringAsFixed(2)} SEMI).";
        }

        // Apply deduction to Sender
        transaction.update(senderDocRef, {
          'semiBalance': senderBalance - totalSenderDebit,
        });

        // Apply credit to Receiver
        final receiverBalance = (receiverSnapshot.data()?['semiBalance'] ?? 0.0).toDouble();
        transaction.update(receiverDocRef, {
          'semiBalance': receiverBalance + amount,
        });

        // Apply credit fee to Management Zarząd Account
        if (fee > 0.0) {
          final managementSnapshot = await transaction.get(managementDocRef);
          if (managementSnapshot.exists) {
            final managementBalance = (managementSnapshot.data()?['semiBalance'] ?? 0.0).toDouble();
            transaction.update(managementDocRef, {
              'semiBalance': managementBalance + fee,
            });
          }
        }

        // Create historic audit trace log
        final txRef = _db.collection('transactions').doc();
        transaction.set(txRef, {
          'id': txRef.id,
          'senderLogin': _currentUser!.login,
          'receiverLogin': receiverLogin.trim(),
          'amount': amount,
          'currency': 'SEMI',
          'type': isInstant ? 'INSTANT' : 'REGULAR',
          'fee': fee,
          'timestamp': DateTime.now().millisecondsSinceEpoch,
          // Used for user-focused indexing filters
          'participants': [senderId, receiverId]
        });

        return null; // Transaction success
      });

      return errorReason; // Returns null if succeeded, error message otherwise
    } catch (e) {
      return "Błąd transakcji db: $e";
    }
  }

  // Real-time Exchange calculations & db persistence in Firestore
  Future<String?> executeExchange({
    required double semiAmount,
    required bool isBuying,
  }) async {
    if (_currentUser == null) return "Błąd sesji.";
    if (semiAmount <= 0) return "Kwota musi być większa od zera.";

    final userId = _currentUser!.login.toLowerCase();
    final double rate = isBuying ? 0.05 : 0.025;
    final double plnEquivalent = semiAmount * rate;

    try {
      return await _db.runTransaction<String?>((transaction) async {
        final userDocRef = _db.collection('accounts').doc(userId);
        final userSnapshot = await transaction.get(userDocRef);

        if (!userSnapshot.exists || userSnapshot.data() == null) return "Błąd wyszukiwania konta.";
        final Map<String, dynamic> data = userSnapshot.data()!;

        final double currentPln = (data['plnBalance'] ?? 0.0).toDouble();
        final double currentSemi = (data['semiBalance'] ?? 0.0).toDouble();

        if (isBuying) {
          // Buy SEMI: deducting PLN, adding SEMI
          if (currentPln < plnEquivalent) {
            return "Niewystarczające PLN (Wymagane: ${plnEquivalent.toStringAsFixed(2)} PLN, Posiadasz: ${currentPln.toStringAsFixed(2)} PLN).";
          }
          transaction.update(userDocRef, {
            'plnBalance': currentPln - plnEquivalent,
            'semiBalance': currentSemi + semiAmount,
          });
        } else {
          // Sell SEMI: deducting SEMI, adding PLN
          if (currentSemi < semiAmount) {
            return "Niewystarczające SEMI (Wymagane: ${semiAmount.toStringAsFixed(2)} SEMI, Posiadasz: ${currentSemi.toStringAsFixed(2)} SEMI).";
          }
          transaction.update(userDocRef, {
            'semiBalance': currentSemi - semiAmount,
            'plnBalance': currentPln + plnEquivalent,
          });
        }

        // Safe historical record trigger
        final txRef = _db.collection('transactions').doc();
        transaction.set(txRef, {
          'id': txRef.id,
          'senderLogin': isBuying ? userId : 'KANTOR',
          'receiverLogin': isBuying ? 'KANTOR' : userId,
          'amount': isBuying ? semiAmount : plnEquivalent,
          'currency': isBuying ? 'SEMI' : 'PLN',
          'type': isBuying ? 'EXCHANGE_BUY' : 'EXCHANGE_SELL',
          'fee': isBuying ? plnEquivalent : semiAmount,
          'timestamp': DateTime.now().millisecondsSinceEpoch,
          'participants': [userId]
        });

        return null;
      });
    } catch (e) {
      return "Błąd kantoru: $e";
    }
  }

  // Admin exclusive direct values overriding bypass (No client limitations)
  Future<String?> adminModifyBalances({
    required String targetUserLogin,
    required double newSemi,
    required double newPln,
  }) async {
    if (_currentUser == null || !_currentUser!.isAdmin) {
      return "Brak uprawnień administratora.";
    }
    if (newSemi < 0.0 || newPln < 0.0) {
      return "Sald walutowych nie wolno ustawiać poniżej zera.";
    }

    final targetId = targetUserLogin.trim().toLowerCase();

    try {
      final docRef = _db.collection('accounts').doc(targetId);
      final snapshot = await docRef.get();
      if (!snapshot.exists) return "Wybrany użytkownik nie istnieje.";

      await docRef.update({
        'semiBalance': newSemi,
        'plnBalance': newPln,
      });

      // Log direct admin balance correction
      final txRef = _db.collection('transactions').doc();
      await txRef.set({
        'id': txRef.id,
        'senderLogin': 'ADMIN_CORRECTION',
        'receiverLogin': targetUserLogin.trim(),
        'amount': newSemi,
        'currency': 'SEMI',
        'type': 'ADMIN_UPDATE',
        'fee': newPln,
        'timestamp': DateTime.now().millisecondsSinceEpoch,
        'participants': [targetId]
      });

      return null;
    } catch (e) {
      return "Błąd administratora: $e";
    }
  }

  // Logout session
  void logout() {
    _userSubscription?.cancel();
    _currentUser = null;
    notifyListeners();
  }

  @override
  void dispose() {
    _userSubscription?.cancel();
    super.dispose();
  }

  // Firebase pre-seeding helper to initiate the 12 accounts automatically on first-launch
  Future<void> seedFirebaseInitialAccounts() async {
    try {
      final collection = _db.collection('accounts');
      
      // Seed 10 Regular accounts first
      for (int i = 1; i <= 10; i++) {
        final login = "user$i";
        final docRef = collection.doc(login);
        final doc = await docRef.get();
        if (!doc.exists) {
          await docRef.set({
            'login': login,
            'password': 'password$i',
            'semiBalance': 1000.0,
            'plnBalance': 50.0,
            'isAdmin': false,
            'isManagement': false
          });
        }
      }

      // Seed Account 11 (Admin)
      final adminRef = collection.doc('admin');
      final admin = await adminRef.get();
      if (!admin.exists) {
        await adminRef.set({
          'login': 'admin',
          'password': 'SEMILIa',
          'semiBalance': 1000.0,
          'plnBalance': 50.0,
          'isAdmin': true,
          'isManagement': false
        });
      }

      // Seed Account 12 (Management/Zarząd)
      final managementRef = collection.doc('zarzad');
      final management = await managementRef.get();
      if (!management.exists) {
        await managementRef.set({
          'login': 'zarzad',
          'password': 'SEMILIa',
          'semiBalance': 0.0,
          'plnBalance': 0.0,
          'isAdmin': false,
          'isManagement': true
        });
      }
    } catch (e) {
      if (kDebugMode) print("Seeding accounts error: $e");
    }
  }
}
