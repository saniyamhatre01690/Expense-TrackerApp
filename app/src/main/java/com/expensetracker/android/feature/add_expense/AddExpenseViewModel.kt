package com.expensetracker.android.feature.add_expense

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.R
import com.expensetracker.android.base.AddExpenseNavigationEvent
import com.expensetracker.android.base.BaseViewModel
import com.expensetracker.android.base.NavigationEvent
import com.expensetracker.android.base.UiEvent
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.data.PreferenceManager
import com.expensetracker.android.utils.Utils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    val dao: ExpenseDao,
    private val preferenceManager: PreferenceManager,
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    val currency = preferenceManager.currency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "USD"
    )

    suspend fun addExpense(expenseEntity: ExpenseEntity): Boolean {
        return try {
            dao.insertExpense(expenseEntity)
            trackUserActivity("Added ${expenseEntity.type}: ${expenseEntity.title}")
            checkBudgetAndNotify()
            true
        } catch (ex: Throwable) {
            false
        }
    }

    private fun trackUserActivity(action: String) {
        val user = auth.currentUser
        user?.let {
            val now = Utils.formatDateToHumanReadableForm(System.currentTimeMillis())
            val updates = mapOf(
                "lastAction" to action,
                "lastLogin" to now, // Keeping them 'online' while they act
                "isOnline" to true
            )
            db.getReference("users_track").child(it.uid).updateChildren(updates)
        }
    }

    private suspend fun checkBudgetAndNotify() {
        val budgetLimit = preferenceManager.monthlyBudget.first()
        if (budgetLimit <= 0) return

        val expenses = dao.getAllExpense().first()
        val today = Calendar.getInstance()
        val currentMonth = today.get(Calendar.MONTH)
        val currentYear = today.get(Calendar.YEAR)

        var monthlyExpense = 0.0
        expenses.forEach {
            val cal = Calendar.getInstance()
            cal.timeInMillis = Utils.getMillisFromDate(it.date)
            if (cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear && it.type != "Income") {
                monthlyExpense += it.amount
            }
        }

        val currencyVal = currency.value
        if (monthlyExpense > budgetLimit) {
            showHighPriorityNotification(
                "Budget Exceeded!",
                "You have spent ${Utils.formatCurrency(monthlyExpense, currencyVal)} which is over your limit of ${Utils.formatCurrency(budgetLimit, currencyVal)}."
            )
        } else if (monthlyExpense > budgetLimit * 0.9) {
            showHighPriorityNotification(
                "Budget Alert (90%)",
                "You have reached 90% of your monthly budget. Remaining: ${Utils.formatCurrency(budgetLimit - monthlyExpense, currencyVal)}"
            )
        } else if (monthlyExpense > budgetLimit * 0.8) {
            showHighPriorityNotification(
                "Near Budget Limit (80%)",
                "You have reached 80% of your monthly budget. Remaining: ${Utils.formatCurrency(budgetLimit - monthlyExpense, currencyVal)}"
            )
        }
    }

    private fun showHighPriorityNotification(title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "budget_alerts_high"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Budget Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Urgent alerts when budget is approaching or exceeded"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onEvent(event: UiEvent) {
        when (event) {
            is AddExpenseUiEvent.OnAddExpenseClicked -> {
                viewModelScope.launch {
                    val result = addExpense(event.expenseEntity)
                    if (result) {
                        _navigationEvent.emit(NavigationEvent.NavigateBack)
                    }
                }
            }

            is AddExpenseUiEvent.OnBackPressed -> {
                viewModelScope.launch {
                    _navigationEvent.emit(NavigationEvent.NavigateBack)
                }
            }

            is AddExpenseUiEvent.OnMenuClicked -> {
                viewModelScope.launch {
                    _navigationEvent.emit(AddExpenseNavigationEvent.MenuOpenedClicked)
                }
            }
        }
    }
}

sealed class AddExpenseUiEvent : UiEvent() {
    data class OnAddExpenseClicked(val expenseEntity: ExpenseEntity) : AddExpenseUiEvent()
    data object OnBackPressed : AddExpenseUiEvent()
    data object OnMenuClicked : AddExpenseUiEvent()
}
