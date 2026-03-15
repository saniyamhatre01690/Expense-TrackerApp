package com.expensetracker.android.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.expensetracker.android.data.model.FeedbackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedbackDao {
    @Query("SELECT * FROM feedback_table ORDER BY id DESC")
    fun getAllFeedback(): Flow<List<FeedbackEntity>>

    @Query("SELECT * FROM feedback_table WHERE userEmail = :email ORDER BY id DESC")
    fun getFeedbackByUser(email: String): Flow<List<FeedbackEntity>>

    @Insert
    suspend fun insertFeedback(feedback: FeedbackEntity)

    @Update
    suspend fun updateFeedback(feedback: FeedbackEntity)
}
