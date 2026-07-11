import 'package:firebase_auth/firebase_auth.dart';
import 'package:google_sign_in/google_sign_in.dart';

/// Clean Architecture Service to handle Firebase Authentication operations
class FirebaseAuthService {
  final FirebaseAuth _firebaseAuth = FirebaseAuth.instance;
  final GoogleSignIn _googleSignIn = GoogleSignIn();

  /// Stream of Auth State changes to reactively update UI
  Stream<User?> get authStateChanges => _firebaseAuth.authStateChanges();

  /// Get current authenticated firebase user
  User? get currentUser => _firebaseAuth.currentUser;

  /// Sign In with Email and Password
  Future<UserCredential> signInWithEmailAndPassword(String email, String password) async {
    try {
      final credential = await _firebaseAuth.signInWithEmailAndPassword(
        email: email.trim(),
        password: password,
      );
      return credential;
    } on FirebaseAuthException catch (e) {
      throw Exception(e.message ?? 'Gagal masuk akun. Silakan coba lagi.');
    } catch (e) {
      throw Exception('Terjadi kesalahan tidak terduga: ${e.toString()}');
    }
  }

  /// Create Account with Email, Password, and custom details
  Future<UserCredential> registerWithEmailAndPassword({
    required String email,
    required String password,
    required String username,
    required String displayName,
  }) async {
    try {
      final credential = await _firebaseAuth.createUserWithEmailAndPassword(
        email: email.trim(),
        password: password,
      );

      // Update Firebase Auth Display Name
      if (credential.user != null) {
        await credential.user!.updateDisplayName(displayName);
      }

      return credential;
    } on FirebaseAuthException catch (e) {
      throw Exception(e.message ?? 'Gagal membuat akun. Silakan coba lagi.');
    } catch (e) {
      throw Exception('Terjadi kesalahan tidak terduga: ${e.toString()}');
    }
  }

  /// Sign In with Google OAuth Flow
  Future<UserCredential?> signInWithGoogle() async {
    try {
      // Trigger the Google Authentication flow
      final GoogleSignInAccount? googleUser = await _googleSignIn.signIn();
      if (googleUser == null) {
        return null; // User cancelled the sign-in
      }

      // Obtain the auth details from the request
      final GoogleSignInAuthentication googleAuth = await googleUser.authentication;

      // Create a new credential
      final OAuthCredential credential = GoogleAuthProvider.credential(
        accessToken: googleAuth.accessToken,
        idToken: googleAuth.idToken,
      );

      // Once signed in, return the UserCredential
      return await _firebaseAuth.signInWithCredential(credential);
    } on FirebaseAuthException catch (e) {
      throw Exception(e.message ?? 'Gagal masuk menggunakan Google.');
    } catch (e) {
      throw Exception('Autentikasi Google dibatalkan atau gagal: ${e.toString()}');
    }
  }

  /// Sign Out current user from both Firebase and Google
  Future<void> signOut() async {
    try {
      await _googleSignIn.signOut();
      await _firebaseAuth.signOut();
    } catch (e) {
      throw Exception('Gagal keluar akun: ${e.toString()}');
    }
  }
}
