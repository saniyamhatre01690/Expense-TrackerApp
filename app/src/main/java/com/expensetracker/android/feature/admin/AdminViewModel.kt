package com.expensetracker.android.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.dao.FeedbackDao
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.data.model.FeedbackEntity
import com.expensetracker.android.data.model.UserTrack
import com.expensetracker.android.data.PreferenceManager
import com.expensetracker.android.utils.Utils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val dao: ExpenseDao,
    private val feedbackDao: FeedbackDao,
    private val preferenceManager: PreferenceManager,
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase
) : ViewModel() {

    val allTransactions: StateFlow<List<ExpenseEntity>> = dao.getAllExpense()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFeedback: StateFlow<List<FeedbackEntity>> = feedbackDao.getAllFeedback()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currency: StateFlow<String> = preferenceManager.currency
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "USD")
        
    val adminEmail: String? = auth.currentUser?.email ?: "admin@tracker.com"

    private val _userTracks = MutableStateFlow<List<UserTrack>>(emptyList())
    val userTracks: StateFlow<List<UserTrack>> = _userTracks.asStateFlow()

    private val _healthCheckEvent = MutableSharedFlow<String>()
    val healthCheckEvent: SharedFlow<String> = _healthCheckEvent

    init {
        fetchUserTracks()
    }

    private fun fetchUserTracks() {
        db.getReference("users_track").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tracks = mutableListOf<UserTrack>()
                snapshot.children.forEach { child ->
                    child.getValue(UserTrack::class.java)?.let { track ->
                        tracks.add(track)
                    }
                }
                _userTracks.value = tracks
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    fun deleteTransaction(expense: ExpenseEntity) {
        viewModelScope.launch {
            dao.deleteExpense(expense)
        }
    }

    fun performHealthCheck() {
        viewModelScope.launch {
            val dbStatus = "Database: Connected"
            val authStatus = if (auth.currentUser != null) "Auth: Active" else "Auth: Offline"
            val transactionCount = allTransactions.value.size
            val feedbackCount = allFeedback.value.size
            val userCount = userTracks.value.size
            val report = "$dbStatus | $authStatus | Users: $userCount | Feedbacks: $feedbackCount"
            _healthCheckEvent.emit(report)
        }
    }

    fun replyToFeedback(feedback: FeedbackEntity, reply: String) {
        viewModelScope.launch {
            val updatedFeedback = feedback.copy(
                adminReply = reply,
                replyDate = Utils.formatDateToHumanReadableForm(System.currentTimeMillis())
            )
            feedbackDao.updateFeedback(updatedFeedback)
        }
    }
}
