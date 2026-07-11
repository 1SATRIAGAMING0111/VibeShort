import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

/// Centralized helper to translate exceptions (especially Firebase or network exceptions)
/// into friendly, localized user-facing messages.
String translateFirebaseException(Object error) {
  final message = error.toString().toLowerCase();

  if (message.contains('network') ||
      message.contains('connection') ||
      message.contains('unavailable') ||
      message.contains('offline') ||
      message.contains('socketexception')) {
    return 'Koneksi internet bermasalah. Silakan periksa jaringan Anda.';
  }
  
  if (message.contains('permission') || message.contains('denied')) {
    return 'Akses ditolak. Anda tidak memiliki izin untuk melakukan aksi ini.';
  }
  
  if (message.contains('timeout')) {
    return 'Waktu koneksi habis. Silakan coba lagi nanti.';
  }
  
  if (message.contains('already-in-use') || message.contains('already exists')) {
    return 'Data sudah ada atau akun sudah terdaftar.';
  }
  
  if (message.contains('user-not-found') ||
      message.contains('wrong-password') ||
      message.contains('invalid-credential') ||
      message.contains('auth/invalid-login-credentials')) {
    return 'Email atau kata sandi salah.';
  }
  
  if (message.contains('invalid-email')) {
    return 'Format email tidak valid.';
  }
  
  if (message.contains('weak-password')) {
    return 'Kata sandi terlalu lemah. Gunakan minimal 6 karakter.';
  }

  if (message.contains('too-many-requests')) {
    return 'Terlalu banyak percobaan masuk. Silakan coba lagi nanti.';
  }

  // Fallback to error message
  return error.toString().replaceAll('Exception: ', '');
}

/// A centralized error-handling widget that listens to multiple [AsyncValue] state changes
/// from a list of providers and automatically displays a modern Material 3 SnackBar
/// with translated user-friendly messages for any exceptions.
class AsyncErrorListener extends ConsumerWidget {
  final List<ProviderListenable<AsyncValue<dynamic>>> providers;
  final Widget child;

  const AsyncErrorListener({
    super.key,
    required this.providers,
    required this.child,
  });

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    // Register listeners for each provider dynamically
    for (final provider in providers) {
      ref.listen<AsyncValue<dynamic>>(provider, (previous, next) {
        if (next is AsyncError) {
          final errorMessage = translateFirebaseException(next.error);
          
          // Dismiss current snackbar if any, and show the new one
          ScaffoldMessenger.of(context).hideCurrentSnackBar();
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(
              content: Row(
                children: [
                  const Icon(
                    Icons.error_outline_rounded,
                    color: Colors.white,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      errorMessage,
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
              backgroundColor: Colors.redAccent.shade700,
              behavior: SnackBarBehavior.floating,
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(12),
              ),
              margin: const EdgeInsets.all(16),
              duration: const Duration(seconds: 4),
              action: SnackBarAction(
                label: 'OK',
                textColor: Colors.white,
                onPressed: () {
                  ScaffoldMessenger.of(context).hideCurrentSnackBar();
                },
              ),
            ),
          );
        }
      });
    }

    return child;
  }
}
