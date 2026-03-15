package com.expensetracker.android.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feedback_table")
data class FeedbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Int? = null,
    val userEmail: String,
    val message: String,
    val date: String,
    val adminReply: String? = null,
    val replyDate: String? = null
)
