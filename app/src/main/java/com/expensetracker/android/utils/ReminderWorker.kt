package com.expensetracker.android.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.expensetracker.android.R
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.PreferenceManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.Calendar

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val dao: ExpenseDao,
    private val preferenceManager: PreferenceManager
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): ListenableWorker.Result {
        val expenses = dao.getAllExpense().first()
        val today = Calendar.getInstance()
        val currentMonth = today.get(Calendar.MONTH)
        val currentYear = today.get(Calendar.YEAR)
        val currency = preferenceManager.currency.first()
        
        val hasEntryToday = expenses.any {
            val cal = Calendar.getInstance()
            cal.timeInMillis = Utils.getMillisFromDate(it.date)
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) &&
                    cal.get(Calendar.YEAR) == today.get(Calendar.YEAR)
        }

        if (!hasEntryToday) {
            showNotification("Daily Reminder", "You haven't added today's expenses.")
        }

        // Check monthly limit
        val budgetLimit = preferenceManager.monthlyBudget.first()
        if (budgetLimit > 0) {
            var monthlyExpense = 0.0
            expenses.forEach {
                val cal = Calendar.getInstance()
                cal.timeInMillis = Utils.getMillisFromDate(it.date)
                if (cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear && it.type != "Income") {
                    monthlyExpense += it.amount
                }
            }
            if (monthlyExpense > budgetLimit) {
                showNotification("Budget Exceeded!", "You have spent ${Utils.formatCurrency(monthlyExpense, currency)} which is over your limit of ${Utils.formatCurrency(budgetLimit, currency)}.")
            } else if (monthlyExpense > budgetLimit * 0.9) {
                showNotification("Budget Alert (90%)", "You've used 90% of your budget. Remaining: ${Utils.formatCurrency(budgetLimit - monthlyExpense, currency)}")
            } else if (monthlyExpense > budgetLimit * 0.8) {
                showNotification("Near Budget Limit (80%)", "You've used 80% of your budget. Remaining: ${Utils.formatCurrency(budgetLimit - monthlyExpense, currency)}")
            }
        }

        return ListenableWorker.Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "expense_reminder_high"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "High priority notifications for budget and daily reminders"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
