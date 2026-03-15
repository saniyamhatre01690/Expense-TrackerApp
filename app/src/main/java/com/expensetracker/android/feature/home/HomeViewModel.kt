package com.expensetracker.android.feature.home

import androidx.lifecycle.viewModelScope
import com.expensetracker.android.base.BaseViewModel
import com.expensetracker.android.base.HomeNavigationEvent
import com.expensetracker.android.base.UiEvent
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.data.PreferenceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    val dao: ExpenseDao,
    private val preferenceManager: PreferenceManager
) : BaseViewModel() {
    val expenses = dao.getAllExpense()
    
    val userName = preferenceManager.userName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "User"
    )
    
    val currency = preferenceManager.currency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "USD"
    )

    val monthlyBudget = preferenceManager.monthlyBudget.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0
    )

    override fun onEvent(event: UiEvent) {
        when (event) {
            is HomeUiEvent.OnAddExpenseClicked -> {
                viewModelScope.launch {
                    _navigationEvent.emit(HomeNavigationEvent.NavigateToAddExpense)
                }
            }

            is HomeUiEvent.OnAddIncomeClicked -> {
                viewModelScope.launch {
                    _navigationEvent.emit(HomeNavigationEvent.NavigateToAddIncome)
                }
            }

            is HomeUiEvent.OnSeeAllClicked -> {
                viewModelScope.launch {
                    _navigationEvent.emit(HomeNavigationEvent.NavigateToSeeAll)
                }
            }
            
            is HomeUiEvent.OnDeleteTransaction -> {
                viewModelScope.launch {
                    dao.deleteExpense(event.expenseEntity)
                }
            }

            is HomeUiEvent.OnSetBudgetLimit -> {
                viewModelScope.launch {
                    preferenceManager.setMonthlyBudget(event.limit)
                }
            }
        }
    }

    fun getBalance(list: List<ExpenseEntity>): String {
        var balance = 0.0
        for (expense in list) {
            if (expense.type == "Income") {
                balance += expense.amount
            } else {
                balance -= expense.amount
            }
        }
        return Utils.formatCurrency(balance, currency.value)
    }

    fun getTotalExpense(list: List<ExpenseEntity>): String {
        var total = 0.0
        for (expense in list) {
            if (expense.type != "Income") {
                total += expense.amount
            }
        }

        return Utils.formatCurrency(total, currency.value)
    }

    fun getTotalIncome(list: List<ExpenseEntity>): String {
        var totalIncome = 0.0
        for (expense in list) {
            if (expense.type == "Income") {
                totalIncome += expense.amount
            }
        }
        return Utils.formatCurrency(totalIncome, currency.value)
    }

    fun getMonthlyForecast(list: List<ExpenseEntity>): String {
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val daysInMonth = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

        var monthlyExpense = 0.0
        for (expense in list) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = Utils.getMillisFromDate(expense.date)
            if (cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear && expense.type != "Income") {
                monthlyExpense += expense.amount
            }
        }

        if (today == 0) return Utils.formatCurrency(0.0, currency.value)
        
        val averageDaily = monthlyExpense / today
        val forecast = averageDaily * daysInMonth
        
        return Utils.formatCurrency(forecast, currency.value)
    }

    fun getBudgetProgress(list: List<ExpenseEntity>): Float {
        val budget = monthlyBudget.value
        if (budget == 0.0) return 0f
        
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        
        var monthlyExpense = 0.0
        for (expense in list) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = Utils.getMillisFromDate(expense.date)
            if (cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear && expense.type != "Income") {
                monthlyExpense += expense.amount
            }
        }
        
        return (monthlyExpense / budget).toFloat().coerceIn(0f, 1f)
    }
}

sealed class HomeUiEvent : UiEvent() {
    data object OnAddExpenseClicked : HomeUiEvent()
    data object OnAddIncomeClicked : HomeUiEvent()
    data object OnSeeAllClicked : HomeUiEvent()
    data class OnDeleteTransaction(val expenseEntity: ExpenseEntity) : HomeUiEvent()
    data class OnSetBudgetLimit(val limit: Double) : HomeUiEvent()
}
