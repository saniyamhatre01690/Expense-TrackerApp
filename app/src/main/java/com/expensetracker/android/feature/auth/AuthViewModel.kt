package com.expensetracker.android.feature.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.data.PreferenceManager
import com.expensetracker.android.data.model.UserTrack
import com.expensetracker.android.utils.Utils
import com.google.firebase.FirebaseException
import com.google.firebase.auth.*
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState = _authState.asStateFlow()

    private var verificationId: String? = null

    fun signUp(name: String, email: String, pass: String) {
        _authState.value = AuthState.Loading
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val profileUpdates = userProfileChangeRequest {
                        displayName = name
                    }
                    user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                        trackRegistration(user, name)
                        user.sendEmailVerification().addOnCompleteListener { verifyTask ->
                            viewModelScope.launch {
                                preferenceManager.setUserName(name)
                                if (verifyTask.isSuccessful) {
                                    _authState.value = AuthState.VerificationEmailSent
                                } else {
                                    _authState.value = AuthState.Error("Account created, but failed to send verification email.")
                                }
                            }
                        }
                    } ?: run {
                        trackRegistration(user, name)
                        user?.sendEmailVerification()
                        viewModelScope.launch {
                            preferenceManager.setUserName(name)
                            _authState.value = AuthState.VerificationEmailSent
                        }
                    }
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Sign up failed")
                }
            }
    }

    private fun trackRegistration(user: FirebaseUser?, name: String) {
        user?.let {
            val now = Utils.formatDateToHumanReadableForm(System.currentTimeMillis())
            val userTrack = UserTrack(
                uid = it.uid,
                email = it.email ?: "",
                displayName = name,
                registrationDate = now,
                lastLogin = now,
                isOnline = true,
                lastAction = "Account Created"
            )
            db.getReference("users_track").child(it.uid).setValue(userTrack)
        }
    }

    private fun updateLoginStatus(user: FirebaseUser?) {
        user?.let {
            val now = Utils.formatDateToHumanReadableForm(System.currentTimeMillis())
            val updates = mapOf(
                "lastLogin" to now,
                "isOnline" to true,
                "lastAction" to "Logged In"
            )
            db.getReference("users_track").child(it.uid).updateChildren(updates)
        }
    }

    fun signIn(email: String, pass: String) {
        _authState.value = AuthState.Loading
        auth.signInWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user?.isEmailVerified == true) {
                        updateLoginStatus(user)
                        viewModelScope.launch {
                            preferenceManager.setUserName(user.displayName ?: "User")
                            _authState.value = AuthState.Success
                        }
                    } else {
                        _authState.value = AuthState.Error("Please verify your email address first.")
                        auth.signOut()
                    }
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Sign in failed")
                }
            }
    }

    fun resetPassword(email: String) {
        _authState.value = AuthState.Loading
        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _authState.value = AuthState.PasswordResetSent
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Failed to send reset email")
                }
            }
    }

    fun sendOtp(phoneNumber: String, activity: Activity) {
        _authState.value = AuthState.Loading
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    signInWithCredential(credential)
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    _authState.value = AuthState.Error(e.message ?: "Verification failed")
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    this@AuthViewModel.verificationId = verificationId
                    _authState.value = AuthState.OtpSent
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyOtp(otp: String) {
        val id = verificationId ?: run {
            _authState.value = AuthState.Error("Verification ID is null. Try sending OTP again.")
            return
        }
        val credential = PhoneAuthProvider.getCredential(id, otp)
        signInWithCredential(credential)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        _authState.value = AuthState.Loading
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    updateLoginStatus(user)
                    viewModelScope.launch {
                        preferenceManager.setUserName(user?.displayName ?: "User")
                        _authState.value = AuthState.Success
                    }
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Sign in failed")
                }
            }
    }

    fun setError(message: String) {
        _authState.value = AuthState.Error(message)
    }

    fun clearState() {
        _authState.value = AuthState.Idle
    }
}

sealed class AuthState {
    data object Idle : AuthState()
    data object Loading : AuthState()
    data object OtpSent : AuthState()
    data object PasswordResetSent : AuthState()
    data object VerificationEmailSent : AuthState()
    data object Success : AuthState()
    data class Error(val message: String) : AuthState()
}
