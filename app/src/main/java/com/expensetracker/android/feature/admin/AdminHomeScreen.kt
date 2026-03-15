package com.expensetracker.android.feature.admin

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.expensetracker.android.feature.home.TransactionList
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.data.model.FeedbackEntity
import com.expensetracker.android.data.model.UserTrack
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.feature.stats.PieChartComponent
import com.expensetracker.android.feature.transactionlist.exportToPDF
import com.github.mikephil.charting.data.PieEntry
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    navController: NavController,
    viewModel: AdminViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val transactions by viewModel.allTransactions.collectAsState()
    val feedbacks by viewModel.allFeedback.collectAsState()
    val userTracks by viewModel.userTracks.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val adminEmail = viewModel.adminEmail
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.healthCheckEvent.collectLatest { report ->
            snackbarHostState.showSnackbar(
                message = report,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Admin Dashboard", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Logged in as: ${adminEmail ?: "Admin"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        exportToPDF(context, transactions, currency, true)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export All PDF")
                    }
                    IconButton(onClick = {
                        navController.navigate("/login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0, 
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    text = { Text("Overview") }
                )
                Tab(
                    selected = selectedTab == 1, 
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    text = { Text("Users") }
                )
                Tab(
                    selected = selectedTab == 2, 
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    text = { Text("Log") }
                )
                Tab(
                    selected = selectedTab == 3, 
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Email, contentDescription = null) },
                    text = { Text("Feedback") }
                )
            }

            when (selectedTab) {
                0 -> AdminOverview(transactions, feedbacks, userTracks, currency) { viewModel.performHealthCheck() }
                1 -> AdminUserTrackList(userTracks)
                2 -> AdminActivityLog(transactions, userTracks)
                3 -> AdminFeedbackList(feedbacks) { feedback, reply -> viewModel.replyToFeedback(feedback, reply) }
            }
        }
    }
}

@Composable
fun AdminOverview(
    transactions: List<ExpenseEntity>,
    feedbacks: List<FeedbackEntity>,
    userTracks: List<UserTrack>,
    currency: String,
    onHealthCheck: () -> Unit
) {
    val totalIncome = transactions.filter { it.type == "Income" }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.type != "Income" }.sumOf { it.amount }
    
    val categoryData = transactions
        .filter { it.type != "Income" }
        .groupBy { it.title }
        .map { (title, list) -> 
            PieEntry(list.sumOf { it.amount }.toFloat(), title)
        }

    val pendingFeedback = feedbacks.count { it.adminReply == null }
    val activeUsers = userTracks.count { it.isOnline }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(label = "Registered Users", value = userTracks.size.toString(), modifier = Modifier.weight(1f))
            StatCard(label = "Active Now", value = activeUsers.toString(), modifier = Modifier.weight(1f), color = Color(0xFF4CAF50))
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(label = "Total Feedback", value = feedbacks.size.toString(), modifier = Modifier.weight(1f))
            StatCard(label = "Pending Reply", value = pendingFeedback.toString(), modifier = Modifier.weight(1f), color = if (pendingFeedback > 0) Color.Red else Color.Green)
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(
                label = "Total Income", 
                value = Utils.formatCurrency(totalIncome, currency), 
                color = Color(0xFF4CAF50),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Total Expense", 
                value = Utils.formatCurrency(totalExpense, currency), 
                color = Color.Red,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("System Expense Breakdown", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        
        if (categoryData.isNotEmpty()) {
            PieChartComponent(
                entries = categoryData,
                totalAmount = totalExpense,
                currency = currency,
                onValueSelected = {}
            )
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No data available for chart", color = Color.Gray)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        StatCard(label = "Total Transactions Recorded", value = transactions.size.toString())
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { onHealthCheck() },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Text("System Health Check")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun AdminUserTrackList(userTracks: List<UserTrack>) {
    if (userTracks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No registered users found", color = Color.Gray)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(userTracks) { track ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(if (track.isOnline) Color.Green else Color.Gray, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = track.displayName.ifEmpty { "User" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(text = track.email, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        UserTrackInfoRow("Status:", track.lastAction)
                        UserTrackInfoRow("Registered:", track.registrationDate)
                        UserTrackInfoRow("Last Login:", track.lastLogin)
                        UserTrackInfoRow("Last Logout:", track.lastLogout.ifEmpty { "N/A" })
                    }
                }
            }
        }
    }
}

@Composable
fun AdminActivityLog(transactions: List<ExpenseEntity>, userTracks: List<UserTrack>) {
    val activities = remember(transactions, userTracks) {
        val list = mutableListOf<ActivityItem>()
        transactions.forEach { 
            list.add(ActivityItem(
                timestamp = it.date, 
                title = "New Transaction", 
                description = "${it.type}: ${it.title} - ${it.amount}", 
                icon = null,
                symbol = Utils.getCategorySymbol(it.title)
            ))
        }
        userTracks.forEach {
            list.add(ActivityItem(
                timestamp = it.lastLogin, 
                title = "User Login", 
                description = "${it.displayName} (${it.email})", 
                icon = Icons.Default.Person,
                symbol = null
            ))
            if (it.lastLogout.isNotEmpty()) {
                list.add(ActivityItem(
                    timestamp = it.lastLogout, 
                    title = "User Logout", 
                    description = "${it.displayName}", 
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    symbol = null
                ))
            }
        }
        list.sortedByDescending { it.timestamp }
    }

    if (activities.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No recent activity log", color = Color.Gray)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(activities) { activity ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activity.symbol != null) {
                            Text(text = activity.symbol, fontSize = 20.sp)
                        } else if (activity.icon != null) {
                            Icon(activity.icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(activity.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(activity.description, style = MaterialTheme.typography.bodySmall)
                        Text(activity.timestamp, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
            }
        }
    }
}

data class ActivityItem(
    val timestamp: String, 
    val title: String, 
    val description: String, 
    val icon: androidx.compose.ui.graphics.vector.ImageVector?,
    val symbol: String? = null
)

@Composable
fun UserTrackInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(text = value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatCard(label: String, value: String, color: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AdminTransactionList(
    transactions: List<ExpenseEntity>,
    currency: String,
    onDelete: (ExpenseEntity) -> Unit
) {
    TransactionList(
        modifier = Modifier.fillMaxSize(),
        list = transactions,
        title = "All User Transactions",
        currency = currency,
        onSeeAllClicked = {},
        onDelete = onDelete
    )
}

@Composable
fun AdminFeedbackList(feedbacks: List<FeedbackEntity>, onReply: (FeedbackEntity, String) -> Unit) {
    if (feedbacks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No feedback received yet", color = Color.Gray)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(feedbacks) { feedback ->
                var showReplyDialog by remember { mutableStateOf(false) }
                var replyText by remember { mutableStateOf("") }

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = feedback.userEmail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(text = feedback.date, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = feedback.message, style = MaterialTheme.typography.bodyMedium)
                        
                        if (feedback.adminReply != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Admin Reply (${feedback.replyDate}):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(text = feedback.adminReply, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                        } else {
                            Button(
                                onClick = { showReplyDialog = true },
                                modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text("Reply", fontSize = 12.sp)
                            }
                        }
                    }
                }

                if (showReplyDialog) {
                    AlertDialog(
                        onDismissRequest = { showReplyDialog = false },
                        title = { Text("Reply to Feedback") },
                        text = {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                label = { Text("Enter your reply") },
                                modifier = Modifier.fillMaxWidth().height(120.dp)
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                if (replyText.isNotBlank()) {
                                    onReply(feedback, replyText)
                                    showReplyDialog = false
                                }
                            }) {
                                Text("Send Reply")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReplyDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}
