package com.expensetracker.android.feature.transactionlist

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.expensetracker.android.R
import com.expensetracker.android.feature.home.HomeUiEvent
import com.expensetracker.android.feature.home.HomeViewModel
import com.expensetracker.android.feature.home.TransactionList
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.data.model.ExpenseEntity
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Calendar
import java.text.DateFormatSymbols

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val currency by viewModel.currency.collectAsState()
    var searchText by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }
    var selectedMonth by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var selectedYear by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var showMonthPicker by remember { mutableStateOf(false) }
    
    var isSearchExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val state = viewModel.expenses.collectAsState(initial = emptyList())
    
    val filteredList = remember(state.value, searchText, filterMode, selectedMonth, selectedYear) {
        state.value.filter { expense ->
            val matchesSearch = expense.title.contains(searchText, ignoreCase = true) || 
                               expense.category.contains(searchText, ignoreCase = true)
            
            val expenseCal = Calendar.getInstance()
            expenseCal.timeInMillis = Utils.getMillisFromDate(expense.date)
            
            val matchesFilter = when (filterMode) {
                "7Days" -> {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, -7)
                    Utils.getMillisFromDate(expense.date) >= cal.timeInMillis
                }
                "Month" -> {
                    expenseCal.get(Calendar.MONTH) == selectedMonth && 
                    expenseCal.get(Calendar.YEAR) == selectedYear
                }
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                if (isSearchExpanded) {
                    TextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text("Search category or item...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        trailingIcon = {
                            IconButton(onClick = { 
                                searchText = ""
                                isSearchExpanded = false
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Close Search")
                            }
                        }
                    )
                } else {
                    Text(if (filterMode == "Month") "${DateFormatSymbols().months[selectedMonth]} $selectedYear" else "Transactions")
                }
            },
            navigationIcon = {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = null)
                }
            },
            actions = {
                if (!isSearchExpanded) {
                    IconButton(onClick = { isSearchExpanded = true }) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                    if (filterMode == "Month") {
                        IconButton(onClick = { showMonthPicker = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = "Select Month")
                        }
                    }
                }
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Filter: All") }, onClick = { filterMode = "All"; menuExpanded = false })
                    DropdownMenuItem(text = { Text("Filter: Last 7 Days") }, onClick = { filterMode = "7Days"; menuExpanded = false })
                    DropdownMenuItem(text = { Text("Filter: Month-wise Analysis") }, onClick = { filterMode = "Month"; menuExpanded = false })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Share PDF") }, onClick = { 
                        menuExpanded = false
                        exportToPDF(context, filteredList, currency, true)
                    })
                    DropdownMenuItem(text = { Text("Download PDF") }, onClick = { 
                        menuExpanded = false
                        exportToPDF(context, filteredList, currency, false)
                    })
                    DropdownMenuItem(text = { Text("Export CSV (Excel)") }, onClick = { 
                        menuExpanded = false
                        exportToCSV(context, filteredList)
                    })
                }
            }
        )
    }) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (filterMode == "Month") {
                val totalIncome = filteredList.filter { it.type == "Income" }.sumOf { it.amount }
                val totalExpense = filteredList.filter { it.type != "Income" }.sumOf { it.amount }
                
                Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Monthly Analysis", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Income:", style = MaterialTheme.typography.bodyMedium)
                            Text(Utils.formatCurrency(totalIncome, currency), color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Expense:", style = MaterialTheme.typography.bodyMedium)
                            Text(Utils.formatCurrency(totalExpense, currency), color = Color.Red, fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net Savings:", style = MaterialTheme.typography.bodyMedium)
                            Text(Utils.formatCurrency(totalIncome - totalExpense, currency), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            
            TransactionList(
                modifier = Modifier.fillMaxSize(), 
                list = filteredList, 
                currency = currency,
                onSeeAllClicked = {},
                onDelete = {
                    viewModel.onEvent(HomeUiEvent.OnDeleteTransaction(it))
                }
            )
        }
    }

    if (showMonthPicker) {
        AlertDialog(
            onDismissRequest = { showMonthPicker = false },
            title = { Text("Select Month & Year") },
            text = {
                Column {
                    val months = DateFormatSymbols().months
                    var tempMonth by remember { mutableIntStateOf(selectedMonth) }
                    var tempYear by remember { mutableIntStateOf(selectedYear) }
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { tempMonth = (tempMonth + 11) % 12 }) { Text("<") }
                        Text("${months[tempMonth]} $tempYear", modifier = Modifier.padding(top = 12.dp))
                        TextButton(onClick = { tempMonth = (tempMonth + 1) % 12 }) { Text(">") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { tempYear-- }) { Text("Year -") }
                        TextButton(onClick = { tempYear++ }) { Text("Year +") }
                    }
                    
                    Button(onClick = { 
                        selectedMonth = tempMonth
                        selectedYear = tempYear
                        showMonthPicker = false
                    }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Text("Apply")
                    }
                }
            },
            confirmButton = {}
        )
    }
}

fun exportToCSV(context: Context, expenses: List<ExpenseEntity>) {
    try {
        val fileName = "Expenses_${System.currentTimeMillis()}.csv"
        val file = File(context.cacheDir, fileName)
        val out = FileOutputStream(file)
        out.write("ID,Title,Category,Amount,Date,Type\n".toByteArray())
        expenses.forEach {
            val line = "${it.id},${it.title},${it.category},${it.amount},${it.date},${it.type}\n"
            out.write(line.toByteArray())
        }
        out.close()
        shareFile(context, file, "text/csv")
    } catch (e: Exception) {
        Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun exportToPDF(context: Context, expenses: List<ExpenseEntity>, currency: String, share: Boolean) {
    try {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val titlePaint = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            textSize = 12f
            isFakeBoldText = true
        }
        val textPaint = Paint().apply {
            textSize = 12f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        canvas.drawText("Expense Report", 20f, 40f, titlePaint)
        
        var y = 80f
        canvas.drawText("Title (Cat)", 20f, y, headerPaint)
        canvas.drawText("Amount", 200f, y, headerPaint)
        canvas.drawText("Date", 350f, y, headerPaint)
        canvas.drawText("Type", 500f, y, headerPaint)
        
        y += 10f
        canvas.drawLine(20f, y, 575f, y, textPaint)
        y += 25f
        
        expenses.forEach { expense ->
            if (y > 800f) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = 40f
            }
            
            val symbol = Utils.getCategorySymbol(expense.category.ifEmpty { expense.title })
            val displayTitle = if (expense.category.isNotEmpty()) "${expense.title} (${expense.category})" else expense.title
            canvas.drawText("$symbol $displayTitle", 20f, y, textPaint)
            val amountText = Utils.formatCurrency(expense.amount, currency)
            canvas.drawText(amountText, 200f, y, textPaint)
            canvas.drawText(expense.date, 350f, y, textPaint)
            canvas.drawText(expense.type, 500f, y, textPaint)
            y += 25f
        }
        
        pdfDocument.finishPage(page)
        
        val fileName = "Expenses_${System.currentTimeMillis()}.pdf"
        
        if (share) {
            val file = File(context.cacheDir, fileName)
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()
            shareFile(context, file, "application/pdf")
        } else {
            savePdfToDownloads(context, pdfDocument, fileName)
        }
    } catch (e: Exception) {
        Toast.makeText(context, "PDF Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun savePdfToDownloads(context: Context, pdfDocument: PdfDocument, fileName: String) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            uri?.let {
                val outputStream: OutputStream? = context.contentResolver.openOutputStream(it)
                outputStream?.let { os ->
                    pdfDocument.writeTo(os)
                    os.close()
                    Toast.makeText(context, "PDF downloaded to Downloads folder", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(context, "PDF downloaded to ${file.absolutePath}", Toast.LENGTH_LONG).show()
        }
        pdfDocument.close()
    } catch (e: Exception) {
        Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun shareFile(context: Context, file: File, mimeType: String) {
    try {
        val uri: Uri = FileProvider.getUriForFile(context, "com.expensetracker.android.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Report"))
    } catch (e: Exception) {
        Toast.makeText(context, "Sharing failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
