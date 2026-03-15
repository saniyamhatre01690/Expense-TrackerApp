package com.expensetracker.android.feature.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.data.PreferenceManager
import com.expensetracker.android.data.dao.FeedbackDao
import com.expensetracker.android.data.model.FeedbackEntity
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.utils.NotificationUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val preferenceManager: PreferenceManager,
    private val feedbackDao: FeedbackDao,
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val userName = preferenceManager.userName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "User"
    )

    private val userEmail = auth.currentUser?.email ?: "Unknown User"

    val userFeedbacks: StateFlow<List<FeedbackEntity>> = feedbackDao.getFeedbackByUser(userEmail)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateUserName(name: String) {
        viewModelScope.launch {
            preferenceManager.setUserName(name)
        }
    }

    fun logout() {
        val user = auth.currentUser
        user?.let {
            val now = Utils.formatDateToHumanReadableForm(System.currentTimeMillis())
            val updates = mapOf(
                "lastLogout" to now,
                "isOnline" to false
            )
            db.getReference("users_track").child(it.uid).updateChildren(updates).addOnCompleteListener {
                auth.signOut()
            }
        } ?: auth.signOut()
    }

    fun submitFeedback(message: String) {
        viewModelScope.launch {
            val date = Utils.formatDateToHumanReadableForm(System.currentTimeMillis())
            feedbackDao.insertFeedback(FeedbackEntity(userEmail = userEmail, message = message, date = date))
            NotificationUtils.showNotification(
                context, 
                "Feedback Sent", 
                "Thank you! Your feedback has been received and sent to the admin."
            )
        }
    }
}
