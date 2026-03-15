package com.expensetracker.android.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.data.PreferenceManager
import com.expensetracker.android.utils.Utils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val dao: ExpenseDao,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    private val _messages = MutableStateFlow(listOf(ChatMessage("Hello! I'm your Smart Expense Assistant. 🤖 How can I help you manage your money today?", false)))
    val messages = _messages.asStateFlow()

    fun sendMessage(text: String) {
        val userMessage = ChatMessage(text, true)
        _messages.value = _messages.value + userMessage
        
        processQuery(text.lowercase())
    }

    private fun processQuery(query: String) {
        viewModelScope.launch {
            val currency = preferenceManager.currency.first()
            val budget = preferenceManager.monthlyBudget.first()
            val expenses = dao.getAllExpense().first()

            val response = when {
                // 1. Expense Queries
                query.contains("highest") -> {
                    val monthExpenses = filterByCurrentMonth(expenses)
                    val highest = monthExpenses.filter { it.type == "Expense" }.maxByOrNull { it.amount }
                    if (highest != null) {
                        val symbol = Utils.getCategorySymbol(highest.title)
                        "Your highest spending this month is $symbol '${highest.title}' for ${Utils.formatCurrency(highest.amount, currency)}."
                    } else "I couldn't find any expenses for this month."
                }
                query.contains("least") || query.contains("lowest") -> {
                    val categorySpending = expenses.filter { it.type == "Expense" }
                        .groupBy { it.title }
                        .mapValues { entry -> entry.value.sumOf { it.amount } }
                    val lowest = categorySpending.minByOrNull { it.value }
                    if (lowest != null) {
                        val symbol = Utils.getCategorySymbol(lowest.key)
                        "You spent the least on $symbol ${lowest.key}, totaling ${Utils.formatCurrency(lowest.value, currency)}."
                    } else "No expense data available."
                }
                query.contains("spend on") || query.contains("spent on") || query.contains("how much for") -> {
                    val category = extractCategory(query)
                    val total = expenses.filter { it.title.lowercase() == category.lowercase() }.sumOf { it.amount }
                    if (total > 0) {
                        val symbol = Utils.getCategorySymbol(category)
                        "You have spent a total of $symbol ${Utils.formatCurrency(total, currency)} on $category."
                    } else "I couldn't find any records for '$category'. Make sure the name matches your entries!"
                }
                query.contains("last 5") || query.contains("recent") -> {
                    val recent = expenses.takeLast(5).reversed()
                    if (recent.isNotEmpty()) {
                        val list = recent.joinToString("\n") { 
                            val s = Utils.getCategorySymbol(it.title)
                            "$s ${it.title}: ${Utils.formatCurrency(it.amount, currency)}" 
                        }
                        "Here are your last 5 transactions:\n$list"
                    } else "You don't have any transactions yet."
                }

                // 2. Balance & Budget Queries
                query.contains("balance") || query.contains("wallet") || query.contains("bank") -> {
                    val balance = calculateBalance(expenses)
                    "💰 Your current balance is ${Utils.formatCurrency(balance, currency)}."
                }
                query.contains("left") || query.contains("remaining") || query.contains("available budget") -> {
                    if (budget > 0) {
                        val currentMonthExpense = calculateCurrentMonthExpense(expenses)
                        val remaining = budget - currentMonthExpense
                        if (remaining <= 0) "⚠️ You have exceeded your budget by ${Utils.formatCurrency(-remaining, currency)}!"
                        else "You have ${Utils.formatCurrency(remaining, currency)} left in your monthly budget."
                    } else "You haven't set a budget yet. Tap on Settings to set one! ⚙️"
                }
                query.contains("bill") || query.contains("due") -> {
                    val bills = listOf("Rent", "Electricity", "Water", "Internet", "Insurance", "Subscription", "Netflix", "Youtube")
                    val currentMonthTitles = filterByCurrentMonth(expenses).map { it.title.lowercase() }
                    val upcoming = bills.filter { bill -> !currentMonthTitles.contains(bill.lowercase()) }
                    if (upcoming.isNotEmpty()) {
                        "Based on your categories, you haven't recorded these 'bills' yet this month:\n" + 
                        upcoming.joinToString(", ") { "${Utils.getCategorySymbol(it)} $it" }
                    } else "All your regular bills seem to be recorded for this month!"
                }

                // 3. Trends & Insights
                query.contains("trend") || query.contains("increasing") -> {
                    val trend = calculateSpendingTrend(expenses)
                    "Your spending trend is $trend."
                }
                query.contains("compare") || query.contains("than last month") -> {
                    compareMonths(expenses, currency)
                }
                query.contains("save") || query.contains("advice") || query.contains("suggest") -> {
                    getSavingsAdvice(expenses, budget, currency)
                }

                // AI / Smart Features
                query.contains("hi") || query.contains("hello") || query.contains("hey") -> {
                    "Hello! 👋 I'm here to help. You can ask things like:\n• 'Show my highest expense'\n• 'How much is left in my budget?'\n• 'Suggest how I can save'"
                }
                else -> {
                    val balance = calculateBalance(expenses)
                    if (balance < 500 && currency == "INR") {
                        "I'm not sure about that, but I noticed your balance is very low (${Utils.formatCurrency(balance, currency)}). Try to limit your spending for the rest of the week! ⚠️"
                    } else {
                        "I'm still learning! 🧠 Try asking about your balance, budget, highest expense, or for savings advice."
                    }
                }
            }
            _messages.value = _messages.value + ChatMessage(response, false)
        }
    }

    private fun extractCategory(query: String): String {
        // Simple extraction logic
        val commonCategories = Utils.incomeCategories + Utils.expenseCategories
        for (cat in commonCategories) {
            if (query.contains(cat.lowercase())) return cat
        }
        val words = query.split(" ")
        val index = words.indexOfFirst { it == "on" || it == "for" }
        return if (index != -1 && index + 1 < words.size) words[index + 1].replace("?", "") else "unknown"
    }

    private fun filterByCurrentMonth(list: List<ExpenseEntity>): List<ExpenseEntity> {
        val cal = Calendar.getInstance()
        val m = cal.get(Calendar.MONTH)
        val y = cal.get(Calendar.YEAR)
        return list.filter { 
            val d = Calendar.getInstance().apply { timeInMillis = Utils.getMillisFromDate(it.date) }
            d.get(Calendar.MONTH) == m && d.get(Calendar.YEAR) == y
        }
    }

    private fun calculateBalance(list: List<ExpenseEntity>): Double {
        var balance = 0.0
        for (expense in list) {
            if (expense.type == "Income") balance += expense.amount
            else balance -= expense.amount
        }
        return balance
    }

    private fun calculateCurrentMonthExpense(list: List<ExpenseEntity>): Double {
        return filterByCurrentMonth(list).filter { it.type != "Income" }.sumOf { it.amount }
    }

    private fun calculateSpendingTrend(list: List<ExpenseEntity>): String {
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -7)
        val lastWeekStart = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -7)
        val twoWeeksAgoStart = cal.timeInMillis

        val thisWeekSum = list.filter { it.type == "Expense" && Utils.getMillisFromDate(it.date) in lastWeekStart..now }.sumOf { it.amount }
        val lastWeekSum = list.filter { it.type == "Expense" && Utils.getMillisFromDate(it.date) in twoWeeksAgoStart..lastWeekStart }.sumOf { it.amount }

        return when {
            thisWeekSum > lastWeekSum && lastWeekSum > 0 -> {
                val inc = ((thisWeekSum - lastWeekSum) / lastWeekSum * 100).toInt()
                "📈 increasing! You've spent $inc% more than last week."
            }
            thisWeekSum < lastWeekSum && lastWeekSum > 0 -> "📉 decreasing. Good job keeping it down!"
            else -> "stable."
        }
    }

    private fun compareMonths(list: List<ExpenseEntity>, currency: String): String {
        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)
        cal.add(Calendar.MONTH, -1)
        val lastMonth = cal.get(Calendar.MONTH)
        val lastYear = cal.get(Calendar.YEAR)

        val currentSum = list.filter { 
            val d = Calendar.getInstance().apply { timeInMillis = Utils.getMillisFromDate(it.date) }
            it.type == "Expense" && d.get(Calendar.MONTH) == currentMonth && d.get(Calendar.YEAR) == currentYear
        }.sumOf { it.amount }

        val lastSum = list.filter { 
            val d = Calendar.getInstance().apply { timeInMillis = Utils.getMillisFromDate(it.date) }
            it.type == "Expense" && d.get(Calendar.MONTH) == lastMonth && d.get(Calendar.YEAR) == lastYear
        }.sumOf { it.amount }

        return when {
            currentSum > lastSum -> "You have spent ${Utils.formatCurrency(currentSum - lastSum, currency)} more than last month. 💸"
            currentSum < lastSum -> "Awesome! You have spent ${Utils.formatCurrency(lastSum - currentSum, currency)} less than last month. 👏"
            else -> "Your spending is exactly the same as last month."
        }
    }

    private fun getSavingsAdvice(list: List<ExpenseEntity>, budget: Double, currency: String): String {
        if (budget <= 0) return "Please set a monthly budget in Settings first so I can give you personalized advice! 💡"
        
        val currentMonthExpense = calculateCurrentMonthExpense(list)
        val percent = (currentMonthExpense / budget) * 100
        
        val topCategories = filterByCurrentMonth(list)
            .filter { it.type == "Expense" }
            .groupBy { it.title }
            .mapValues { it.value.sumOf { exp -> exp.amount } }
            .toList()
            .sortedByDescending { it.second }
            .take(2)

        var advice = "💡 Savings Advice:\n"
        if (percent > 80) {
            advice += "• You've used ${percent.toInt()}% of your budget. High alert! Stop unnecessary purchases.\n"
        } else if (percent > 50) {
            advice += "• You've used ${percent.toInt()}% of your budget. You're past the halfway mark.\n"
        } else {
            advice += "• You're doing great! Only ${percent.toInt()}% of budget used.\n"
        }

        if (topCategories.isNotEmpty()) {
            val mostSpent = topCategories[0]
            val catPercent = (mostSpent.second / currentMonthExpense * 100).toInt()
            advice += "• Your '${mostSpent.first}' expense is $catPercent% of your total spending. Try reducing it next week! ${Utils.getCategorySymbol(mostSpent.first)}"
        }

        return advice
    }
}

data class ChatMessage(val text: String, val isUser: Boolean)
