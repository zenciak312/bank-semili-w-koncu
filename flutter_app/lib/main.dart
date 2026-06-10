import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:firebase_core/firebase_core.dart';
import 'services/firebase_service.dart';
import 'screens/login_screen.dart';
import 'screens/dashboard_screen.dart';
import 'screens/admin_dashboard_screen.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  
  // NOTE: In production, configure Firebase Options for Android/iOS.
  // We include a try-catch to allow safe offline prototyping if Firebase is not yet initialized.
  try {
    await Firebase.initializeApp();
  } catch (e) {
    debugPrint("Firebase init warning (using simulated mode): $e");
  }

  runApp(
    MultiProvider(
      providers: [
        ChangeNotifierProvider(create: (_) => FirebaseService()),
      ],
      child: const SemiBankApp(),
    ),
  );
}

class SemiBankApp extends StatelessWidget {
  const SemiBankApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'SEMI Bank',
      debugShowCheckedModeBanner = false,
      // Premium dark mode configuration matching the requested style
      theme: ThemeData(
        brightness: Brightness.dark,
        scaffoldBackgroundColor: const Color(0xFF07080E),
        primaryColor: const Color(0xFF00FF7F), // Neon Emerald Mint
        colorScheme: const ColorScheme.dark(
          primary: Color(0xFF00FF7F),
          secondary: Color(0xFF00F0FF), // Neon Cyan Electric Blue
          tertiary: Color(0xFFFFD700), // Luxury Gold
          background: Color(0xFF07080E),
          surface: Color(0xFF141622),
          error: Color(0xFFFF4D4D), // Accent Red
        ),
        useMaterial3: true,
        fontFamily: 'Roboto',
      ),
      home: const AppRootRouter(),
    );
  }
}

class AppRootRouter extends StatelessWidget {
  const AppRootRouter({super.key});

  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<FirebaseService>(context);

    // Dynamic routing depending on current Firebase login state
    if (authService.currentUser == null) {
      return const LoginScreen();
    } else if (authService.currentUser!.isAdmin) {
      return const AdminDashboardScreen();
    } else {
      return const DashboardScreen();
    }
  }
}
