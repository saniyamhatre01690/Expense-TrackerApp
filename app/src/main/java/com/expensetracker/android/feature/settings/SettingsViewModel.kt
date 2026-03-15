package com.expensetracker.android.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.android.data.PreferenceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    val isDarkMode = preferenceManager.isDarkMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    val currency = preferenceManager.currency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "USD"
    )

    val monthlyBudget = preferenceManager.monthlyBudget.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0
    )

    val pinLock = preferenceManager.pinLock

    val isBiometricEnabled = preferenceManager.isBiometricEnabled

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferenceManager.setDarkMode(enabled)
        }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch {
            preferenceManager.setCurrency(currency)
        }
    }

    fun setMonthlyBudget(budget: Double) {
        viewModelScope.launch {
            preferenceManager.setMonthlyBudget(budget)
        }
    }

    fun setPinLock(pin: String?) {
        viewModelScope.launch {
            preferenceManager.setPinLock(pin)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferenceManager.setBiometricEnabled(enabled)
        }
    }
}
