package com.expensetracker.android.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.expensetracker.android.R
import com.expensetracker.android.ui.theme.Zinc
import com.expensetracker.android.widget.ExpenseTextView
import com.expensetracker.android.data.model.FeedbackEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val userName by viewModel.userName.collectAsState()
    val feedbacks by viewModel.userFeedbacks.collectAsState()
    
    var showEditDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    
    var newName by remember { mutableStateOf(userName) }
    var feedbackMessage by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Color.LightGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_home),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Zinc
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            ExpenseTextView(text = userName, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            
            Spacer(modifier = Modifier.height(32.dp))
            
            ProfileOptionItem(title = "Edit Name") {
                newName = userName
                showEditDialog = true
            }
            ProfileOptionItem(title = "My Account") {
                navController.navigate("/account")
            }
            ProfileOptionItem(title = "Notifications") {
                navController.navigate("/notifications")
            }
            ProfileOptionItem(title = "Submit Feedback") {
                feedbackMessage = ""
                showFeedbackDialog = true
            }
            ProfileOptionItem(title = "Feedback History & Replies") {
                showHistoryDialog = true
            }
            ProfileOptionItem(title = "Privacy Policy") {
                navController.navigate("/privacy")
            }
            ProfileOptionItem(title = "Logout", color = Color.Red) {
                viewModel.logout()
                navController.navigate("/login") {
                    popUpTo(0)
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Name") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Enter your name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateUserName(newName)
                    showEditDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Submit Feedback") },
            text = {
                OutlinedTextField(
                    value = feedbackMessage,
                    onValueChange = { feedbackMessage = it },
                    label = { Text("Enter your feedback") },
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    maxLines = 5
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (feedbackMessage.isNotBlank()) {
                            viewModel.submitFeedback(feedbackMessage)
                            showFeedbackDialog = false
                        }
                    },
                    enabled = feedbackMessage.isNotBlank()
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Feedback History") },
            text = {
                Box(modifier = Modifier.height(400.dp)) {
                    if (feedbacks.isEmpty()) {
                        Text("No feedback history found.", modifier = Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn {
                            items(feedbacks) { feedback ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(text = feedback.date, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                        Text(text = feedback.message, style = MaterialTheme.typography.bodyMedium)
                                        
                                        if (feedback.adminReply != null) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(text = "Admin Reply (${feedback.replyDate}):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(text = feedback.adminReply, style = MaterialTheme.typography.bodySmall)
                                        } else {
                                            Text(text = "Status: Pending Reply", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun ProfileOptionItem(title: String, color: Color = Color.Black, onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, fontSize = 18.sp, color = color)
            Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = null, modifier = Modifier.size(12.dp))
        }
    }
}
