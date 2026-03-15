package com.expensetracker.android.feature.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.data.PreferenceManager
import com.expensetracker.android.utils.Utils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class ForecastViewModel @Inject constructor(
    private val dao: ExpenseDao,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    val currency = preferenceManager.currency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "USD"
    )

    val forecastData = dao.getAllExpense().map { expenses ->
        calculateWeeklyForecast(expenses)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun calculateWeeklyForecast(expenses: List<ExpenseEntity>): List<ForecastDay> {
        val expenseList = expenses.filter { it.type != "Income" }
        if (expenseList.isEmpty()) return emptyList()

        // Group expenses by day of week to get averages
        val dayOfWeekTotals = mutableMapOf<Int, MutableList<Double>>()
        expenseList.forEach {
            val cal = Calendar.getInstance()
            cal.timeInMillis = Utils.getMillisFromDate(it.date)
            val day = cal.get(Calendar.DAY_OF_WEEK)
            dayOfWeekTotals.getOrPut(day) { mutableListOf() }.add(it.amount)
        }

        val dayAverages = dayOfWeekTotals.mapValues { it.value.average() }
        val overallAverage = expenseList.map { it.amount }.average()

        val forecast = mutableListOf<ForecastDay>()
        val calendar = Calendar.getInstance()
        
        for (i in 1..7) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            val predictedAmount = dayAverages[dayOfWeek] ?: overallAverage
            
            forecast.add(
                ForecastDay(
                    date = Utils.formatDayMonth(calendar.timeInMillis),
                    dayName = getDayName(dayOfWeek),
                    predictedAmount = predictedAmount
                )
            )
        }
        return forecast
    }

    private fun getDayName(day: Int): String {
        return when (day) {
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            Calendar.SATURDAY -> "Saturday"
            else -> ""
        }
    }
}

data class ForecastDay(val date: String, val dayName: String, val predictedAmount: Double)
