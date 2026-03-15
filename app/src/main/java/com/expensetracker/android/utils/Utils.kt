package com.expensetracker.android.utils

import com.expensetracker.android.R
import com.expensetracker.android.data.model.ExpenseEntity
import java.text.NumberFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale


object Utils {

    fun formatDateToHumanReadableForm(dateInMillis: Long): String {
        val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return dateFormatter.format(dateInMillis)
    }

    fun formatDateForChart(dateInMillis: Long): String {
        val dateFormatter = SimpleDateFormat("dd-MMM", Locale.getDefault())
        return dateFormatter.format(dateInMillis)
    }

    fun formatCurrency(amount: Double, currencyCode: String = "USD"): String {
        val format = NumberFormat.getCurrencyInstance(Locale.getDefault())
        try {
            format.currency = Currency.getInstance(currencyCode)
        } catch (e: Exception) {
            format.currency = Currency.getInstance("USD")
        }
        return format.format(amount)
    }

    fun formatDayMonthYear(dateInMillis: Long): String {
        val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return dateFormatter.format(dateInMillis)
    }

    fun formatDayMonth(dateInMillis: Long): String {
        val dateFormatter = SimpleDateFormat("dd/MMM", Locale.getDefault())
        return dateFormatter.format(dateInMillis)
    }

    fun formatToDecimalValue(d: Double): String {
        return String.format(Locale.getDefault(), "%.2f", d)
    }

    fun formatStringDateToMonthDayYear(date: String): String {
        val millis = getMillisFromDate(date)
        return formatDayMonthYear(millis)
    }

    fun getMillisFromDate(date: String): Long {
        return getMilliFromDate(date)
    }

    fun getMilliFromDate(dateFormat: String?): Long {
        var date = Date()
        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        try {
            dateFormat?.let {
                formatter.parse(it)?.let { parsedDate ->
                    date = parsedDate
                }
            }
        } catch (e: ParseException) {
            e.printStackTrace()
        }
        return date.time
    }

    fun getItemIcon(item: ExpenseEntity): Int {
        return getCategoryIcon(item.category.ifEmpty { item.title }, item.type)
    }

    fun getCategoryIcon(category: String, type: String): Int {
        return when (category) {
            "Paypal" -> R.drawable.ic_paypal
            "Netflix" -> R.drawable.ic_netflix
            "Starbucks" -> R.drawable.ic_starbucks
            "Salary" -> R.drawable.ic_income
            "Freelance" -> R.drawable.ic_upwork
            "YouTube" -> R.drawable.ic_youtube
            "Grocery" -> R.drawable.ic_expense
            "Shopping" -> R.drawable.ic_expense
            "Transport" -> R.drawable.ic_expense
            "Rent" -> R.drawable.ic_expense
            "Utilities" -> R.drawable.ic_expense
            "Dining Out" -> R.drawable.ic_starbucks
            "Entertainment" -> R.drawable.ic_youtube
            "Healthcare" -> R.drawable.ic_expense
            "Insurance" -> R.drawable.ic_expense
            "Subscriptions" -> R.drawable.ic_netflix
            "Education" -> R.drawable.ic_expense
            "Debt Payments" -> R.drawable.ic_expense
            "Gifts & Donations" -> R.drawable.ic_income
            "Travel" -> R.drawable.ic_expense
            "Investments" -> R.drawable.ic_income
            "Bonus" -> R.drawable.ic_income
            "Rental Income" -> R.drawable.ic_income
            "Cosmetics" -> R.drawable.ic_expense
            "Clothing" -> R.drawable.ic_expense
            "Electronics" -> R.drawable.ic_expense
            else -> {
                if (type == "Income") R.drawable.ic_income else R.drawable.ic_expense
            }
        }
    }

    fun getCategorySymbol(category: String): String {
        return when (category) {
            "Paypal" -> "💳"
            "Netflix" -> "🎬"
            "Starbucks" -> "☕"
            "Salary" -> "💰"
            "Freelance" -> "💻"
            "YouTube" -> "📺"
            "Grocery" -> "🛒"
            "Shopping" -> "🛍️"
            "Transport" -> "🚗"
            "Rent" -> "🏠"
            "Utilities" -> "🔌"
            "Dining Out" -> "🍽️"
            "Entertainment" -> "🎭"
            "Healthcare" -> "🏥"
            "Insurance" -> "🛡️"
            "Subscriptions" -> "📅"
            "Education" -> "📚"
            "Debt Payments" -> "💸"
            "Gifts & Donations" -> "🎁"
            "Travel" -> "✈️"
            "Investments" -> "📈"
            "Bonus" -> "🌟"
            "Rental Income" -> "🏘️"
            "Other Income" -> "💵"
            "Other Expenses" -> "🧾"
            "Cosmetics" -> "💄"
            "Clothing" -> "👕"
            "Electronics" -> "📱"
            else -> "🔹"
        }
    }

    val incomeCategories = listOf(
        "Salary", "Paypal", "Freelance", "Investments", "Bonus", "Rental Income", "Other Income"
    )

    val expenseCategories = listOf(
        "Grocery", "Cosmetics", "Clothing", "Electronics", "Netflix", "Rent", "Starbucks", "Shopping", "Transport", "Utilities", 
        "Dining Out", "Entertainment", "Healthcare", "Insurance", "Subscriptions", 
        "Education", "Debt Payments", "Gifts & Donations", "Travel", "Other Expenses"
    )

    private val itemToCategoryMap = mapOf(
        "lipstick" to "Cosmetics",
        "kajal" to "Cosmetics",
        "foundation" to "Cosmetics",
        "mascara" to "Cosmetics",
        "eyeliner" to "Cosmetics",
        "perfume" to "Cosmetics",
        "cream" to "Cosmetics",
        "shampoo" to "Cosmetics",
        "soap" to "Cosmetics",
        "shirt" to "Clothing",
        "t-shirt" to "Clothing",
        "jeans" to "Clothing",
        "pants" to "Clothing",
        "shoes" to "Clothing",
        "socks" to "Clothing",
        "jacket" to "Clothing",
        "dress" to "Clothing",
        "mobile" to "Electronics",
        "laptop" to "Electronics",
        "charger" to "Electronics",
        "headphones" to "Electronics",
        "watch" to "Electronics",
        "tablet" to "Electronics",
        "camera" to "Electronics",
        "milk" to "Grocery",
        "bread" to "Grocery",
        "eggs" to "Grocery",
        "butter" to "Grocery",
        "cheese" to "Grocery",
        "apple" to "Grocery",
        "banana" to "Grocery",
        "rice" to "Grocery",
        "dal" to "Grocery",
        "flour" to "Grocery",
        "burger" to "Dining Out",
        "pizza" to "Dining Out",
        "coffee" to "Dining Out",
        "tea" to "Dining Out",
        "dinner" to "Dining Out",
        "lunch" to "Dining Out",
        "breakfast" to "Dining Out",
        "petrol" to "Transport",
        "diesel" to "Transport",
        "uber" to "Transport",
        "taxi" to "Transport",
        "bus" to "Transport",
        "train" to "Transport",
        "parking" to "Transport",
        "medicine" to "Healthcare",
        "doctor" to "Healthcare",
        "pharmacy" to "Healthcare",
        "checkup" to "Healthcare"
    )

    fun getCategoryForItem(itemName: String): String? {
        val lowerItem = itemName.lowercase().trim()
        return itemToCategoryMap[lowerItem] ?: itemToCategoryMap.entries.find { lowerItem.contains(it.key) }?.value
    }
}
