package com.expensetracker.android

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.expensetracker.android.feature.add_expense.AddExpense
import com.expensetracker.android.feature.auth.LoginScreen
import com.expensetracker.android.feature.chat.ChatScreen
import com.expensetracker.android.feature.home.HomeScreen
import com.expensetracker.android.feature.profile.ProfileScreen
import com.expensetracker.android.feature.profile.AccountScreen
import com.expensetracker.android.feature.profile.NotificationSettingsScreen
import com.expensetracker.android.feature.profile.PrivacyPolicyScreen
import com.expensetracker.android.feature.settings.SettingsScreen
import com.expensetracker.android.feature.stats.StatsScreen
import com.expensetracker.android.feature.transactionlist.TransactionListScreen
import com.expensetracker.android.feature.forecast.ForecastScreen
import com.expensetracker.android.feature.admin.AdminHomeScreen
import com.expensetracker.android.ui.theme.Zinc
import com.expensetracker.android.R

@Composable
fun NavHostScreen() {
    val navController = rememberNavController()
    var bottomBarVisibility by remember {
        mutableStateOf(true)
    }
    Scaffold(bottomBar = {
        AnimatedVisibility(visible = bottomBarVisibility) {
            NavigationBottomBar(
                navController = navController,
                items = listOf(
                    NavItem(route = "/home", icon = R.drawable.ic_home),
                    NavItem(route = "/all_transactions", icon = R.drawable.ic_history),
                    NavItem(route = "/stats", icon = R.drawable.ic_stats),
                    NavItem(route = "/chat", icon = R.drawable.ic_notification)
                )
            )
        }
    }) {
        NavHost(
            navController = navController,
            startDestination = "/login",
            modifier = Modifier.padding(it)
        ) {
            composable(route = "/login") {
                bottomBarVisibility = false
                LoginScreen(navController)
            }
            composable(route = "/home") {
                bottomBarVisibility = true
                HomeScreen(navController)
            }
            composable(route = "/admin_home") {
                bottomBarVisibility = false
                AdminHomeScreen(navController)
            }
            composable(route = "/add_income") {
                bottomBarVisibility = false
                AddExpense(navController, isIncome = true)
            }
            composable(route = "/add_exp") {
                bottomBarVisibility = false
                AddExpense(navController, isIncome = false)
            }
            composable(route = "/stats") {
                bottomBarVisibility = true
                StatsScreen(navController)
            }
            composable(route = "/all_transactions") {
                bottomBarVisibility = true
                TransactionListScreen(navController)
            }
            composable(route = "/profile") {
                bottomBarVisibility = false
                ProfileScreen(navController)
            }
            composable(route = "/settings") {
                bottomBarVisibility = false
                SettingsScreen(navController)
            }
            composable(route = "/chat") {
                bottomBarVisibility = true
                ChatScreen()
            }
            composable(route = "/forecast") {
                bottomBarVisibility = false
                ForecastScreen(navController)
            }
            composable(route = "/account") {
                bottomBarVisibility = false
                AccountScreen(navController)
            }
            composable(route = "/notifications") {
                bottomBarVisibility = false
                NotificationSettingsScreen(navController)
            }
            composable(route = "/privacy") {
                bottomBarVisibility = false
                PrivacyPolicyScreen(navController)
            }
        }
    }
}

data class NavItem(val route: String, val icon: Int)

@Composable
fun NavigationBottomBar(navController: NavController, items: List<NavItem>) {
    val navBackStackEntry = navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry.value?.destination?.route

    BottomAppBar {
        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(painter = painterResource(id = item.icon), contentDescription = null) },
                alwaysShowLabel = false,
                colors = NavigationBarItemDefaults.colors(
                    selectedTextColor = Zinc,
                    selectedIconColor = Zinc,
                    unselectedTextColor = Color.Gray,
                    unselectedIconColor = Color.Gray
                )
            )
        }
    }
}
