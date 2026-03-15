@file:OptIn(ExperimentalMaterial3Api::class)

package com.expensetracker.android.feature.add_expense

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.expensetracker.android.R
import com.expensetracker.android.base.AddExpenseNavigationEvent
import com.expensetracker.android.base.NavigationEvent
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.data.model.ExpenseEntity
import com.expensetracker.android.ui.theme.InterFontFamily
import com.expensetracker.android.ui.theme.LightGrey
import com.expensetracker.android.ui.theme.Typography
import com.expensetracker.android.widget.ExpenseTextView
import com.expensetracker.android.ui.theme.Zinc

data class ProductEntry(
    val name: String = "",
    val amount: String = "",
    val category: String = ""
)

@Composable
fun AddExpense(
    navController: NavController,
    isIncome: Boolean,
    viewModel: AddExpenseViewModel = hiltViewModel()
) {
    val menuExpanded = remember { mutableStateOf(false) }
    val currency by viewModel.currency.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                NavigationEvent.NavigateBack -> navController.popBackStack()
                AddExpenseNavigationEvent.MenuOpenedClicked -> {
                    menuExpanded.value = true
                }
                else->{}
            }
        }
    }
    Surface(modifier = Modifier.fillMaxSize()) {
        ConstraintLayout(modifier = Modifier.fillMaxSize()) {
            val (nameRow, card, topBar) = createRefs()
            Image(painter = painterResource(id = R.drawable.ic_topbar),
                contentDescription = null,
                modifier = Modifier.constrainAs(topBar) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                })
            Box(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                .constrainAs(nameRow) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                }) {
                Image(painter = painterResource(id = R.drawable.ic_back), contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable {
                            viewModel.onEvent(AddExpenseUiEvent.OnBackPressed)
                        })
                ExpenseTextView(
                    text = "Add ${if (isIncome) "Income" else "Expense"}",
                    style = Typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.Center)
                )
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    Image(
                        painter = painterResource(id = R.drawable.dots_menu),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clickable {
                                viewModel.onEvent(AddExpenseUiEvent.OnMenuClicked)
                            }
                    )
                    DropdownMenu(
                        expanded = menuExpanded.value,
                        onDismissRequest = { menuExpanded.value = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Profile") },
                            onClick = {
                                menuExpanded.value = false
                                navController.navigate("/profile")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            onClick = {
                                menuExpanded.value = false
                                navController.navigate("/settings")
                            }
                        )
                    }
                }

            }
            DataForm(modifier = Modifier.constrainAs(card) {
                top.linkTo(nameRow.bottom)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
            }, onAddExpenseClick = {
                viewModel.onEvent(AddExpenseUiEvent.OnAddExpenseClicked(it))
            }, isIncome, currency)
        }
    }
}

@Composable
fun DataForm(
    modifier: Modifier,
    onAddExpenseClick: (model: ExpenseEntity) -> Unit,
    isIncome: Boolean,
    currency: String = "USD"
) {
    val products = remember { mutableStateListOf(ProductEntry()) }
    val date = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val dateDialogVisibility = remember { mutableStateOf(false) }
    val type = remember { mutableStateOf(if (isIncome) "Income" else "Expense") }

    Column(
        modifier = modifier
            .padding(16.dp)
            .fillMaxWidth()
            .shadow(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        TitleComponent(title = "Add Items")
        
        products.forEachIndexed { index, product ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = product.name,
                        onValueChange = { name ->
                            val detectedCategory = Utils.getCategoryForItem(name) ?: product.category
                            products[index] = products[index].copy(name = name, category = detectedCategory)
                        },
                        modifier = Modifier.weight(1.5f),
                        placeholder = { Text("Item (e.g. lipstick)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    OutlinedTextField(
                        value = product.amount,
                        onValueChange = { val newAmount = it.filter { c -> c.isDigit() || c == '.' }
                            products[index] = products[index].copy(amount = newAmount)
                        },
                        modifier = Modifier.weight(0.8f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("Amt", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    if (products.size > 1) {
                        IconButton(onClick = { products.removeAt(index) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red)
                        }
                    }
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category: ", style = Typography.labelSmall, color = Color.Gray)
                    Box(modifier = Modifier.weight(1f)) {
                        ExpenseCategoryDropDown(
                            items = if (isIncome) Utils.incomeCategories else Utils.expenseCategories,
                            selectedCategory = product.category,
                            onCategorySelected = { cat ->
                                products[index] = products[index].copy(category = cat)
                            }
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp), thickness = 0.5.dp, color = Color.LightGray)
            }
        }

        TextButton(
            onClick = { products.add(ProductEntry()) },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Another Item")
        }

        Spacer(modifier = Modifier.size(16.dp))
        TitleComponent("date")
        OutlinedTextField(
            value = Utils.formatDateToHumanReadableForm(date.longValue),
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .clickable { dateDialogVisibility.value = true },
            enabled = false,
            colors = OutlinedTextFieldDefaults.colors(
                disabledBorderColor = Color.Black, disabledTextColor = Color.Black,
                disabledPlaceholderColor = Color.Black,
            ),
            placeholder = { ExpenseTextView(text = "Select date") })
        
        Spacer(modifier = Modifier.size(24.dp))
        
        // Group items for display
        val groupedItems = products.filter { it.name.isNotBlank() && it.amount.isNotBlank() }
            .groupBy { it.category.ifEmpty { "Other" } }
        
        if (groupedItems.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFF5F5F5),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Grouped breakdown:", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = Zinc)
                    Spacer(modifier = Modifier.height(8.dp))
                    groupedItems.forEach { (cat, items) ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = Utils.getCategorySymbol(cat), fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = cat, style = Typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 28.dp, top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "• ${item.name}", style = Typography.bodySmall)
                                    val currencySymbol = if (currency == "INR") "₹" else "$"
                                    Text(text = "$currencySymbol${item.amount}", style = Typography.bodySmall, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        val totalAmount = products.sumOf { it.amount.toDoubleOrNull() ?: 0.0 }
        val currencySymbol = if (currency == "INR") "₹" else "$"
        
        Text(
            text = "Total: $currencySymbol${"%.2f".format(totalAmount)}",
            style = Typography.titleMedium,
            modifier = Modifier.align(Alignment.End),
            fontWeight = FontWeight.Bold,
            color = Zinc
        )
        
        Spacer(modifier = Modifier.size(16.dp))
        
        Button(
            onClick = {
                products.forEach { product ->
                    if (product.name.isNotBlank() && product.amount.isNotBlank()) {
                        val model = ExpenseEntity(
                            null,
                            product.name,
                            product.amount.toDoubleOrNull() ?: 0.0,
                            Utils.formatDateToHumanReadableForm(date.longValue),
                            type.value,
                            product.category.ifEmpty { if(isIncome) "Other Income" else "Other Expenses" }
                        )
                        onAddExpenseClick(model)
                    }
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            shape = RoundedCornerShape(8.dp),
            enabled = products.any { it.name.isNotBlank() && it.amount.isNotBlank() }
        ) {
            ExpenseTextView(
                text = "Save All ${if (isIncome) "Income" else "Expenses"}",
                fontSize = 14.sp,
                color = Color.White
            )
        }
    }
    if (dateDialogVisibility.value) {
        ExpenseDatePickerDialog(onDateSelected = {
            date.longValue = it
            dateDialogVisibility.value = false
        }, onDismiss = {
            dateDialogVisibility.value = false
        })
    }
}

@Composable
fun ExpenseCategoryDropDown(
    items: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedCategory.isEmpty()) "Select Category" else "${Utils.getCategorySymbol(selectedCategory)} $selectedCategory",
                style = Typography.bodySmall,
                color = if (selectedCategory.isEmpty()) Color.LightGray else Color.Black
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                painter = painterResource(id = R.drawable.ic_back), // Reuse back icon as dropdown arrow or similar
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = Color.Gray
            )
        }
        
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { 
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = Utils.getCategorySymbol(item), fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = item, fontSize = 14.sp) 
                        }
                    }, 
                    onClick = {
                        onCategorySelected(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDatePickerDialog(
    onDateSelected: (date: Long) -> Unit, onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState()
    val selectedDate = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
    DatePickerDialog(onDismissRequest = { onDismiss() }, confirmButton = {
        TextButton(onClick = { onDateSelected(selectedDate) }) {
            ExpenseTextView(text = "Confirm")
        }
    }, dismissButton = {
        TextButton(onClick = { onDateSelected(selectedDate) }) {
            ExpenseTextView(text = "Cancel")
        }
    }) {
        DatePicker(state = datePickerState)
    }
}

@Composable
fun TitleComponent(title: String) {
    ExpenseTextView(
        text = title.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = LightGrey
    )
    Spacer(modifier = Modifier.size(10.dp))
}

@Preview(showBackground = true)
@Composable
fun PreviewAddExpense() {
    AddExpense(rememberNavController(), true)
}
