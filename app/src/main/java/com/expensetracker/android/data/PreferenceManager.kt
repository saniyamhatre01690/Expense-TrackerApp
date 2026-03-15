package com.expensetracker.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PreferenceManager @Inject constructor(@ApplicationContext context: Context) {
    private val dataStore = context.dataStore

    val isDarkMode: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[DARK_MODE_KEY] ?: false
    }

    val currency: Flow<String> = dataStore.data.map { preferences ->
        preferences[CURRENCY_KEY] ?: "USD"
    }

    val userName: Flow<String> = dataStore.data.map { preferences ->
        preferences[USER_NAME_KEY] ?: "User"
    }

    val monthlyBudget: Flow<Double> = dataStore.data.map { preferences ->
        preferences[BUDGET_KEY] ?: 0.0
    }

    val pinLock: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PIN_KEY]
    }

    val isBiometricEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[BIOMETRIC_KEY] ?: false
    }

    val isDailyReminderEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[DAILY_REMINDER_KEY] ?: true
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = enabled
        }
    }

    suspend fun setCurrency(currency: String) {
        dataStore.edit { preferences ->
            preferences[CURRENCY_KEY] = currency
        }
    }

    suspend fun setUserName(name: String) {
        dataStore.edit { preferences ->
            preferences[USER_NAME_KEY] = name
        }
    }

    suspend fun setMonthlyBudget(budget: Double) {
        dataStore.edit { preferences ->
            preferences[BUDGET_KEY] = budget
        }
    }

    suspend fun setPinLock(pin: String?) {
        dataStore.edit { preferences ->
            if (pin == null) {
                preferences.remove(PIN_KEY)
            } else {
                preferences[PIN_KEY] = pin
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[BIOMETRIC_KEY] = enabled
        }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DAILY_REMINDER_KEY] = enabled
        }
    }

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val CURRENCY_KEY = stringPreferencesKey("currency")
        private val USER_NAME_KEY = stringPreferencesKey("user_name")
        private val BUDGET_KEY = doublePreferencesKey("monthly_budget")
        private val PIN_KEY = stringPreferencesKey("pin_lock")
        private val BIOMETRIC_KEY = booleanPreferencesKey("biometric_enabled")
        private val DAILY_REMINDER_KEY = booleanPreferencesKey("daily_reminder")
    }
}
