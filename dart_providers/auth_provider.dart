import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_models/user_model.dart';
import '../dart_services/auth_service.dart';
import 'repository_interface.dart';
import 'user_provider.dart';

/// Provide the FirebaseAuthService instance
final firebaseAuthServiceProvider = Provider<FirebaseAuthService>((ref) {
  return FirebaseAuthService();
});

/// Expose a reactive stream of the Firebase Auth User
final authStateProvider = StreamProvider<User?>((ref) {
  final authService = ref.watch(firebaseAuthServiceProvider);
  return authService.authStateChanges;
});

/// Expose a provider that manages the fully logged-in UserModel profile
class AuthNotifier extends StateNotifier<AsyncValue<UserModel?>> {
  final FirebaseAuthService _authService;
  final IVibeRepository _repository;

  AuthNotifier(this._authService, this._repository) : super(const AsyncValue.data(null)) {
    // Monitor auth changes to load/clear user details automatically
    _authService.authStateChanges.listen((firebaseUser) async {
      if (firebaseUser != null) {
        await fetchUserProfile(firebaseUser.uid);
      } else {
        state = const AsyncValue.data(null);
      }
    });
  }

  /// Fetch user profile from Repository
  Future<void> fetchUserProfile(String uid) async {
    state = const AsyncValue.loading();
    try {
      final userModel = await _repository.fetchUser(uid);
      state = AsyncValue.data(userModel);
    } catch (e, stack) {
      // If user profile is not found in database, we can create a default one
      if (e.toString().contains('not found') || e.toString().contains('tidak ditemukan')) {
        final currentUser = _authService.currentUser;
        if (currentUser != null) {
          final newUser = UserModel(
            id: currentUser.uid,
            username: currentUser.email?.split('@').first ?? 'user_${currentUser.uid.substring(0, 5)}',
            displayName: currentUser.displayName ?? 'New Vibe User',
            bio: 'Hello, I am new here!',
            avatarUrl: currentUser.photoURL ?? 'https://api.dicebear.com/7.x/adventurer/svg?seed=${currentUser.uid}',
          );
          await _repository.updateUser(newUser);
          state = AsyncValue.data(newUser);
        } else {
          state = AsyncValue.error(e, stack);
        }
      } else {
        state = AsyncValue.error(e, stack);
      }
    }
  }

  /// Log in with email & password
  Future<void> loginWithEmail(String email, String password) async {
    state = const AsyncValue.loading();
    try {
      final credential = await _authService.signInWithEmailAndPassword(email, password);
      if (credential.user != null) {
        await fetchUserProfile(credential.user!.uid);
      }
    } catch (e, stack) {
      state = AsyncValue.error(e, stack);
      rethrow;
    }
  }

  /// Register new email, password, and save custom profile details
  Future<void> registerWithEmail({
    required String email,
    required String password,
    required String username,
    required String displayName,
  }) async {
    state = const AsyncValue.loading();
    try {
      final credential = await _authService.registerWithEmailAndPassword(
        email: email,
        password: password,
        username: username,
        displayName: displayName,
      );

      if (credential.user != null) {
        final newUser = UserModel(
          id: credential.user!.uid,
          username: username.replaceAll(' ', '').toLowerCase(),
          displayName: displayName,
          bio: 'Mari berbagi vibe positif di VibeShort!',
          avatarUrl: 'https://api.dicebear.com/7.x/adventurer/svg?seed=$username',
          coins: 1000,
        );

        // Save to Database (Clean Architecture repository boundary)
        await _repository.updateUser(newUser);
        state = AsyncValue.data(newUser);
      }
    } catch (e, stack) {
      state = AsyncValue.error(e, stack);
      rethrow;
    }
  }

  /// Sign In with Google OAuth and synchronize profile
  Future<void> loginWithGoogle() async {
    state = const AsyncValue.loading();
    try {
      final credential = await _authService.signInWithGoogle();
      if (credential != null && credential.user != null) {
        await fetchUserProfile(credential.user!.uid);
      } else {
        state = const AsyncValue.data(null);
      }
    } catch (e, stack) {
      state = AsyncValue.error(e, stack);
      rethrow;
    }
  }

  /// Sign Out
  Future<void> logout() async {
    state = const AsyncValue.loading();
    try {
      await _authService.signOut();
      state = const AsyncValue.data(null);
    } catch (e, stack) {
      state = AsyncValue.error(e, stack);
    }
  }
}

/// Expose the AuthNotifier globally
final authProvider = StateNotifierProvider<AuthNotifier, AsyncValue<UserModel?>>((ref) {
  final authService = ref.watch(firebaseAuthServiceProvider);
  final repository = ref.watch(repositoryProvider);
  return AuthNotifier(authService, repository);
});
