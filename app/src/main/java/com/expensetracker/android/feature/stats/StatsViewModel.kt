package com.expensetracker.android.feature.stats

import androidx.lifecycle.viewModelScope
import com.expensetracker.android.base.BaseViewModel
import com.expensetracker.android.base.UiEvent
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.model.ExpenseSummary
import com.expensetracker.android.data.PreferenceManager
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.PieEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val dao: ExpenseDao,
    private val preferenceManager: PreferenceManager
) : BaseViewModel() {
    
    val entries = dao.getAllExpenseByDate("Expense")
    val topEntries = dao.getTopExpenses()
    val categoryEntries = dao.getExpenseByCategory()
    
    val allExpenses = dao.getAllExpense()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currency: StateFlow<String> = preferenceManager.currency
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "USD")

    fun getEntriesForChart(entries: List<ExpenseSummary>): List<Entry> {
        val list = mutableListOf<Entry>()
        for (entry in entries) {
            val formattedDate = Utils.getMillisFromDate(entry.date)
            list.add(Entry(formattedDate.toFloat(), entry.total_amount.toFloat()))
        }
        return list
    }

    fun getPieEntriesForChart(entries: List<ExpenseSummary>): List<PieEntry> {
        val list = mutableListOf<PieEntry>()
        for (entry in entries) {
            list.add(PieEntry(entry.total_amount.toFloat(), entry.type))
        }
        return list
    }

    override fun onEvent(event: UiEvent) {
    }
}
