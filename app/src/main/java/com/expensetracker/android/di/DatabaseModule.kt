package com.expensetracker.android.di

import android.content.Context
import com.expensetracker.android.data.ExpenseDatabase
import com.expensetracker.android.data.dao.ExpenseDao
import com.expensetracker.android.data.dao.FeedbackDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ExpenseDatabase {
        return ExpenseDatabase.getInstance(context)
    }

    @Provides
    fun provideExpenseDao(database: ExpenseDatabase): ExpenseDao {
        return database.expenseDao()
    }

    @Provides
    fun provideFeedbackDao(database: ExpenseDatabase): FeedbackDao {
        return database.feedbackDao()
    }
}
