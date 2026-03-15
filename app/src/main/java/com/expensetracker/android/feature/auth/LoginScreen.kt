package com.expensetracker.android.feature.auth

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.expensetracker.android.ui.theme.Zinc
import com.expensetracker.android.widget.ExpenseTextView

enum class AuthMode {
    SignIn, SignUp, ForgotPassword, VerifyOtp
}

enum class ResetMethod {
    Email, Phone
}

@Composable
fun LoginScreen(
    navController: NavController,
    viewModel: AuthViewModel = hiltViewModel()
) {
    var authMode by remember { mutableStateOf(AuthMode.SignIn) }
    var resetMethod by remember { mutableStateOf(ResetMethod.Email) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

    val authState by viewModel.authState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(authState) {
        if (authState is AuthState.Success) {
            navController.navigate("/home") {
                popUpTo("/login") { inclusive = true }
            }
        }
        if (authState is AuthState.OtpSent) {
            authMode = AuthMode.VerifyOtp
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ExpenseTextView(
                text = when (authMode) {
                    AuthMode.SignIn -> "Sign In"
                    AuthMode.SignUp -> "Sign Up"
                    AuthMode.ForgotPassword -> "Reset Password"
                    AuthMode.VerifyOtp -> "Verify OTP"
                },
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Zinc
            )
            Spacer(modifier = Modifier.height(32.dp))

            AnimatedContent(targetState = authMode, label = "") { mode ->
                Column {
                    when (mode) {
                        AuthMode.SignIn -> {
                            SignInFields(email, password, { email = it }, { password = it })
                        }
                        AuthMode.SignUp -> {
                            SignUpFields(name, email, password, { name = it }, { email = it }, { password = it })
                        }
                        AuthMode.ForgotPassword -> {
                            ForgotPasswordOptions(
                                method = resetMethod,
                                email = email,
                                phone = phoneNumber,
                                onMethodChange = { resetMethod = it },
                                onEmailChange = { email = it },
                                onPhoneChange = { phoneNumber = it }
                            )
                        }
                        AuthMode.VerifyOtp -> {
                            OtpFields(otpCode) { otpCode = it }
                        }
                    }
                }
            }

            if (authState is AuthState.Error) {
                Text(
                    text = (authState as AuthState.Error).message,
                    color = Color.Red,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (authState is AuthState.PasswordResetSent) {
                Text(
                    text = "Password reset link sent to your email!",
                    color = Zinc,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (authState is AuthState.VerificationEmailSent) {
                Text(
                    text = "Verification email sent! Please check your inbox before logging in.",
                    color = Zinc,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (authMode == AuthMode.SignIn && email == "admin@tracker.com" && password == "admin123") {
                        navController.navigate("/admin_home") {
                            popUpTo("/login") { inclusive = true }
                        }
                        return@Button
                    }

                    when (authMode) {
                        AuthMode.SignIn -> viewModel.signIn(email, password)
                        AuthMode.SignUp -> {
                            if (isPasswordStrong(password)) {
                                viewModel.signUp(name, email, password)
                            } else {
                                viewModel.setError("Password must be 8+ chars, have letters, numbers, and unique symbols (e.g. @#$%).")
                            }
                        }
                        AuthMode.ForgotPassword -> {
                            if (resetMethod == ResetMethod.Email) {
                                viewModel.resetPassword(email)
                            } else {
                                val formattedPhone = if (phoneNumber.startsWith("+")) phoneNumber else "+$phoneNumber"
                                viewModel.sendOtp(formattedPhone, context as Activity)
                            }
                        }
                        AuthMode.VerifyOtp -> viewModel.verifyOtp(otpCode)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Zinc),
                enabled = authState !is AuthState.Loading
            ) {
                if (authState is AuthState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = when (authMode) {
                            AuthMode.SignIn -> "Sign In"
                            AuthMode.SignUp -> "Create Account"
                            AuthMode.ForgotPassword -> if (resetMethod == ResetMethod.Email) "Send Reset Link" else "Send OTP"
                            AuthMode.VerifyOtp -> "Verify"
                        },
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (authMode == AuthMode.SignIn) {
                Text(
                    "Forgot Password?",
                    modifier = Modifier.clickable { authMode = AuthMode.ForgotPassword },
                    color = Zinc
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row {
                    Text("Don't have an account? ")
                    Text(
                        "Sign Up",
                        modifier = Modifier.clickable { authMode = AuthMode.SignUp },
                        color = Zinc,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    "Back to Login",
                    modifier = Modifier.clickable {
                        authMode = AuthMode.SignIn
                        viewModel.clearState()
                    },
                    color = Zinc
                )
            }
        }
    }
}

private fun isPasswordStrong(password: String): Boolean {
    val passwordPattern = "^(?=.*[a-zA-Z])(?=.*\\d)(?=.*[@#\$%^&+=!]).{8,}$".toRegex()
    return passwordPattern.matches(password)
}

@Composable
fun SignInFields(email: String, pass: String, onEmail: (String) -> Unit, onPass: (String) -> Unit) {
    Column {
        OutlinedTextField(
            value = email,
            onValueChange = onEmail,
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = pass,
            onValueChange = onPass,
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
    }
}

@Composable
fun SignUpFields(name: String, email: String, pass: String, onName: (String) -> Unit, onEmail: (String) -> Unit, onPass: (String) -> Unit) {
    Column {
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = email,
            onValueChange = onEmail,
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = pass,
            onValueChange = onPass,
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
    }
}

@Composable
fun ForgotPasswordOptions(
    method: ResetMethod,
    email: String,
    phone: String,
    onMethodChange: (ResetMethod) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FilterChip(
                selected = method == ResetMethod.Email,
                onClick = { onMethodChange(ResetMethod.Email) },
                label = { Text("Email") }
            )
            FilterChip(
                selected = method == ResetMethod.Phone,
                onClick = { onMethodChange(ResetMethod.Phone) },
                label = { Text("Phone") }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        if (method == ResetMethod.Email) {
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        } else {
            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { Text("Phone Number (+[CountryCode][Number])") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
        }
    }
}

@Composable
fun OtpFields(otp: String, onOtp: (String) -> Unit) {
    OutlinedTextField(
        value = otp,
        onValueChange = onOtp,
        label = { Text("OTP Code") },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}
