import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_providers/auth_provider.dart';
import '../dart_providers/theme_provider.dart';
import 'main_navigation.dart';
import 'login_register_screen.dart';

class SplashScreen extends ConsumerStatefulWidget {
  const SplashScreen({super.key});

  @override
  ConsumerState<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends ConsumerState<SplashScreen> with SingleTickerProviderStateMixin {
  late AnimationController _animationController;
  late Animation<double> _scaleAnimation;

  @override
  void initState() {
    super.initState();
    _animationController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 2),
    );

    _scaleAnimation = CurvedAnimation(
      parent: _animationController,
      curve: Curves.elasticOut,
    );

    _animationController.forward();
    _checkAuthentication();
  }

  @override
  void dispose() {
    _animationController.dispose();
    super.dispose();
  }

  Future<void> _checkAuthentication() async {
    // Artificial 2.5 seconds splash delay to ensure fluid visual transition
    await Future.delayed(const Duration(milliseconds: 2500));

    if (!mounted) return;

    // Listen to Firebase Auth state
    final authState = ref.read(authStateProvider);

    authState.when(
      data: (user) {
        if (user != null) {
          // User is authenticated, navigate to Home Navigation Feed
          Navigator.pushReplacement(
            context,
            MaterialPageRoute(builder: (context) => const MainNavigation()),
          );
        } else {
          // User is not authenticated, navigate to Login / Register Screen
          Navigator.pushReplacement(
            context,
            MaterialPageRoute(builder: (context) => const LoginRegisterScreen()),
          );
        }
      },
      error: (error, stackTrace) {
        // Fallback to Login in case of error
        Navigator.pushReplacement(
          context,
          MaterialPageRoute(builder: (context) => const LoginRegisterScreen()),
        );
      },
      loading: () {
        // If still loading, wait a bit and recheck
        _checkAuthentication();
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppTheme.darkBackground,
      body: Stack(
        fit: StackFit.expand,
        children: [
          // Background Aesthetic Grid/Glow
          Positioned(
            top: -100,
            left: -100,
            child: Container(
              width: 300,
              height: 300,
              decoration: BoxDecoration(
                color: AppTheme.darkPrimary.withOpacity(0.15),
                shape: BoxShape.circle,
                blurRadius: 100,
              ) as Decoration,
            ),
          ),
          Positioned(
            bottom: -100,
            right: -100,
            child: Container(
              width: 300,
              height: 300,
              decoration: BoxDecoration(
                color: AppTheme.darkSecondary.withOpacity(0.15),
                shape: BoxShape.circle,
                blurRadius: 100,
              ) as Decoration,
            ),
          ),

          // Centralizing Logo & Animation
          Center(
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                ScaleTransition(
                  scale: _scaleAnimation,
                  child: Container(
                    padding: const EdgeInsets.all(24),
                    decoration: BoxDecoration(
                      color: AppTheme.darkSurface,
                      shape: BoxShape.circle,
                      boxShadow: [
                        BoxShadow(
                          color: AppTheme.darkPrimary.withOpacity(0.3),
                          blurRadius: 20,
                          spreadRadius: 2,
                        ),
                      ],
                    ),
                    child: const Icon(
                      Icons.play_circle_fill_rounded,
                      size: 80,
                      color: AppTheme.darkPrimary,
                    ),
                  ),
                ),
                const SizedBox(height: 24),
                const Text(
                  'VibeShort',
                  style: TextStyle(
                    fontSize: 36,
                    fontWeight: FontWeight.bold,
                    color: Colors.white,
                    letterSpacing: 2.0,
                    shadows: [
                      Shadow(
                        color: AppTheme.darkPrimary,
                        blurRadius: 10,
                        offset: Offset(2, 2),
                      ),
                      Shadow(
                        color: AppTheme.darkSecondary,
                        blurRadius: 10,
                        offset: Offset(-2, -2),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 8),
                const Text(
                  'Bagikan Vibe Positifmu Instan',
                  style: TextStyle(
                    fontSize: 14,
                    color: AppTheme.darkTextSecondary,
                    letterSpacing: 0.5,
                  ),
                ),
                const SizedBox(height: 48),
                const SizedBox(
                  width: 40,
                  height: 40,
                  child: CircularProgressIndicator(
                    strokeWidth: 3,
                    valueColor: AlwaysStoppedAnimation<Color>(AppTheme.darkPrimary),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
