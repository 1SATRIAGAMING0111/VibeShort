package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.VibeViewModel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: VibeViewModel,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authError by viewModel.authError.collectAsState()
    var isSignUp by remember { mutableStateOf(false) }

    // Form states
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }

    // Alternative sign-in forms
    var showPhoneAuth by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var showForgotPassword by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // Aesthetic upper neon ambient light
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.45f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryNeon.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Branding Logo
            Text(
                text = "VibeShort",
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                color = White,
                letterSpacing = 1.sp
            )

            Text(
                text = "Tempatnya Video Pendek Kekinian 🚀",
                color = SecondaryNeon,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 32.dp)
            )

            if (showPhoneAuth) {
                // PHONE LOGIN SIMULATOR
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Masuk via Nomor HP", fontWeight = FontWeight.Bold, color = White, fontSize = 16.sp)

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it },
                            placeholder = { Text("+62 812-3456-7890", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                viewModel.login(email = "user_me@vibeshort.com", onSuccess = onAuthSuccess)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kirim OTP & Masuk", color = White, fontWeight = FontWeight.Bold)
                        }

                        TextButton(onClick = { showPhoneAuth = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Kembali ke Email", color = Color.Gray)
                        }
                    }
                }
            } else {
                // EMAIL & PASSWORD FORM (Login / Register Toggle)
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Toggle bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!isSignUp) PrimaryNeon else Color.Transparent)
                                    .clickable { isSignUp = false }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Masuk", color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSignUp) PrimaryNeon else Color.Transparent)
                                    .clickable { isSignUp = true }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Daftar Baru", color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        if (isSignUp) {
                            // REGISTER INPUT FIELDS
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                placeholder = { Text("Username unik (cth: ahmad_99)") },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                placeholder = { Text("Nama Tampilan (cth: Ahmad Fauzi)") },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                placeholder = { Text("Bio singkat profilmu") },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // EMAIL FIELD
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = { Text("Alamat Email") },
                            leadingIcon = { Icon(imageVector = Icons.Default.Email, contentDescription = "Email", tint = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_input")
                        )

                        // PASSWORD FIELD
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = { Text("Kata Sandi") },
                            leadingIcon = { Icon(imageVector = Icons.Default.Lock, contentDescription = "Password", tint = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_input")
                        )

                        // Auth Error Displays
                        if (authError != null) {
                            Text(text = authError!!, color = Color.Red, fontSize = 12.sp)
                        }

                        // Password assistance
                        if (!isSignUp) {
                            Text(
                                text = "Lupa kata sandi?",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clickable { showForgotPassword = true }
                            )
                        }

                        // Submit
                        Button(
                            onClick = {
                                if (isSignUp) {
                                    viewModel.register(
                                        email = email,
                                        username = if (username.isEmpty()) "user_" + System.currentTimeMillis().toString().takeLast(4) else username,
                                        displayName = if (displayName.isEmpty()) "Kreator Baru" else displayName,
                                        bio = bio,
                                        onSuccess = onAuthSuccess
                                    )
                                } else {
                                    viewModel.login(
                                        email = if (email.isEmpty()) "user_me@vibeshort.com" else email,
                                        onSuccess = onAuthSuccess
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("submit_auth_button")
                        ) {
                            Text(text = if (isSignUp) "Buat Akun VibeShort" else "Masuk Aplikasi", color = White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // SOCIAL SIGN-IN PROVIDERS
                Text("atau masuk menggunakan:", color = Color.Gray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Google SignIn
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(DarkSurface)
                            .clickable {
                                // Simulate OAuth login
                                viewModel.login(email = "satria_google@gmail.com", onSuccess = onAuthSuccess)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("G", color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }

                    // Phone SignIn
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(DarkSurface)
                            .clickable { showPhoneAuth = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = "Nomor HP", tint = White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Forgot Password Dialog
        if (showForgotPassword) {
            var recoverEmail by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showForgotPassword = false },
                title = { Text("Atur Ulang Kata Sandi", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Masukkan alamat email Anda untuk menerima tautan pemulihan kata sandi:", color = Color.Gray, fontSize = 13.sp)
                        OutlinedTextField(
                            value = recoverEmail,
                            onValueChange = { recoverEmail = it },
                            placeholder = { Text("Email Anda") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = PrimaryNeon),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showForgotPassword = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                    ) {
                        Text("Kirim Tautan", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForgotPassword = false }) {
                        Text("Batal", color = Color.Gray)
                    }
                },
                containerColor = Color(0xFF1E1E1E)
            )
        }
    }
}
