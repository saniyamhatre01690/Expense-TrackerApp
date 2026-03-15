package com.expensetracker.android.feature.stats

import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.expensetracker.android.R
import com.expensetracker.android.utils.Utils
import com.expensetracker.android.feature.home.TransactionItem
import com.expensetracker.android.ui.theme.Red
import com.expensetracker.android.ui.theme.Zinc
import com.expensetracker.android.ui.theme.Typography
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(navController: NavController, viewModel: StatsViewModel = hiltViewModel()) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Line Chart", "Pie Chart")
    var timeFilter by remember { mutableStateOf("Month") } // "Week" or "Month"
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currency by viewModel.currency.collectAsState()

    var selectedInfo by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Statistics") },
            navigationIcon = {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = null)
                }
            },
            actions = {
                IconButton(onClick = {
                    timeFilter = if (timeFilter == "Month") "Week" else "Month"
                }) {
                    Icon(Icons.Default.DateRange, contentDescription = "Toggle Week/Month")
                }
                IconButton(onClick = {
                    scope.launch {
                        isRefreshing = true
                        delay(800)
                        isRefreshing = false
                        selectedInfo = null
                    }
                }) {
                    Icon(painter = painterResource(id = R.drawable.ic_history), contentDescription = "Refresh", modifier = Modifier.size(24.dp))
                }
            }
        )
    }) { padding ->
        val allExpenses = viewModel.topEntries.collectAsState(initial = emptyList())
        val currencyVal = currency

        val filteredExpenses = remember(allExpenses.value, timeFilter) {
            val cal = Calendar.getInstance()
            val now = cal.timeInMillis
            if (timeFilter == "Week") {
                cal.add(Calendar.DAY_OF_YEAR, -7)
            } else {
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
            val startTime = cal.timeInMillis
            allExpenses.value.filter { Utils.getMillisFromDate(it.date) in startTime..now }
        }

        val categorySummaries = remember(filteredExpenses) {
            filteredExpenses.groupBy { it.title }.map { (title, list) ->
                title to list.sumOf { it.amount }
            }.sortedByDescending { it.second }
        }

        if (isRefreshing) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { 
                                selectedTab = index
                                selectedInfo = null 
                            },
                            text = { Text(title) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        Text(
                            text = "Showing data for: $timeFilter",
                            style = Typography.labelSmall,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                            color = Zinc
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (selectedTab == 0) {
                            // Basic conversion for line chart if needed, otherwise use full list
                            val lineEntries = filteredExpenses.groupBy { it.date }.map { (date, list) ->
                                Entry(Utils.getMillisFromDate(date).toFloat(), list.sumOf { it.amount }.toFloat())
                            }.sortedBy { it.x }
                            
                            if (lineEntries.isNotEmpty()) {
                                LineChartComponent(
                                    entries = lineEntries, 
                                    currency = currencyVal,
                                    onValueSelected = { selectedInfo = it }
                                )
                            } else {
                                EmptyStateMessage("No expense data found for this $timeFilter")
                            }
                        } else {
                            val pieEntries = categorySummaries.map { (title, amount) ->
                                PieEntry(amount.toFloat(), title)
                            }
                            if (pieEntries.isNotEmpty()) {
                                val total = pieEntries.sumOf { it.value.toDouble() }
                                PieChartComponent(
                                    entries = pieEntries,
                                    totalAmount = total,
                                    currency = currencyVal,
                                    onValueSelected = { selectedInfo = it }
                                )
                            } else {
                                EmptyStateMessage("No category data found for this $timeFilter")
                            }
                        }
                    }

                    if (selectedInfo != null) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(painter = painterResource(id = R.drawable.ic_stats), contentDescription = null, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = selectedInfo!!,
                                        style = Typography.bodyLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Category Summary ($timeFilter)",
                            style = Typography.titleLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    items(categorySummaries) { (title, amount) ->
                        CategorySummaryItem(title, amount, currencyVal)
                    }

                    item {
                        Text(
                            text = "Recent Transactions",
                            style = Typography.titleLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    items(filteredExpenses.take(10)) { item ->
                        val icon = Utils.getItemIcon(item)
                        val symbol = Utils.getCategorySymbol(item.title)
                        TransactionItem(
                            title = item.title,
                            amount = Utils.formatCurrency(item.amount, currencyVal),
                            icon = icon,
                            symbol = symbol,
                            date = Utils.formatStringDateToMonthDayYear(item.date),
                            color = Red,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    
                    if (filteredExpenses.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No expenses found for this $timeFilter", color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategorySummaryItem(title: String, amount: Double, currency: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Zinc.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = Utils.getCategorySymbol(title), fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = title, style = Typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            Text(
                text = Utils.formatCurrency(amount, currency),
                style = Typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Red
            )
        }
    }
}

@Composable
fun EmptyStateMessage(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().height(250.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painter = painterResource(R.drawable.ic_stats), contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        }
    }
}

@Composable
fun LineChartComponent(entries: List<Entry>, currency: String, onValueSelected: (String) -> Unit) {
    val context = LocalContext.current
    AndroidView(
        factory = {
            val view = LayoutInflater.from(context).inflate(R.layout.stats_line_chart, null)
            view
        }, modifier = Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 8.dp)
    ) { view ->
        val lineChart = view.findViewById<LineChart>(R.id.lineChart)

        val dataSet = LineDataSet(entries, "Daily Spending").apply {
            color = android.graphics.Color.parseColor("#FF2F7E79")
            valueTextColor = android.graphics.Color.BLACK
            lineWidth = 3f
            axisDependency = YAxis.AxisDependency.LEFT
            setDrawFilled(true)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            valueTextSize = 0f
            val drawable = ContextCompat.getDrawable(context, R.drawable.char_gradient)
            drawable?.let { fillDrawable = it }
            setDrawCircles(true)
            setCircleColor(android.graphics.Color.parseColor("#FF2F7E79"))
            circleRadius = 5f
            setDrawCircleHole(true)
            circleHoleRadius = 2f
            setHighlightEnabled(true)
            highLightColor = android.graphics.Color.RED
            setDrawHorizontalHighlightIndicator(false)
        }

        lineChart.apply {
            xAxis.apply {
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String = Utils.formatDateForChart(value.toLong())
                }
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                labelRotationAngle = -45f
            }
            axisLeft.apply {
                isEnabled = true
                setDrawGridLines(true)
                gridColor = android.graphics.Color.LTGRAY
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String = Utils.formatCurrency(value.toDouble(), currency)
                }
            }
            axisRight.isEnabled = false
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            setPinchZoom(true)
            legend.isEnabled = false
            
            setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                override fun onValueSelected(e: Entry?, h: Highlight?) {
                    e?.let {
                        val date = Utils.formatDateForChart(it.x.toLong())
                        val amount = Utils.formatCurrency(it.y.toDouble(), currency)
                        onValueSelected("$date: $amount")
                    }
                }
                override fun onNothingSelected() {}
            })

            data = com.github.mikephil.charting.data.LineData(dataSet)
            animateX(800)
            invalidate()
        }
    }
}

@Composable
fun PieChartComponent(entries: List<PieEntry>, totalAmount: Double, currency: String, onValueSelected: (String) -> Unit) {
    AndroidView(
        factory = { context ->
            PieChart(context).apply {
                description.isEnabled = false
                isDrawHoleEnabled = true
                setHoleColor(android.graphics.Color.WHITE)
                holeRadius = 52f
                transparentCircleRadius = 57f
                setDrawCenterText(true)
                centerText = "Category\nBreakdown"
                setCenterTextSize(14f)
                setEntryLabelColor(android.graphics.Color.BLACK)
                setEntryLabelTextSize(11f)
                setUsePercentValues(true)
                setExtraOffsets(5f, 10f, 5f, 5f)
                
                legend.apply {
                    isEnabled = true
                    verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                    horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                    orientation = Legend.LegendOrientation.HORIZONTAL
                    setDrawInside(false)
                    isWordWrapEnabled = true
                }

                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) {
                        if (e is PieEntry) {
                            val amount = Utils.formatCurrency(e.value.toDouble(), currency)
                            val percent = if (totalAmount > 0) (e.value.toDouble() / totalAmount * 100).toInt() else 0
                            onValueSelected("${e.label}: $amount ($percent%)")
                        }
                    }
                    override fun onNothingSelected() {}
                })
            }
        },
        modifier = Modifier.fillMaxWidth().height(380.dp).padding(8.dp)
    ) { pieChart ->
        val dataSet = PieDataSet(entries, "").apply {
            colors = ColorTemplate.COLORFUL_COLORS.toList() + ColorTemplate.MATERIAL_COLORS.toList()
            yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
            xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
            valueLinePart1OffsetPercentage = 80f
            valueLinePart1Length = 0.4f
            valueLinePart2Length = 0.4f
            valueLineColor = android.graphics.Color.GRAY
            valueTextSize = 11f
            sliceSpace = 3f
            setHighlightEnabled(true)
        }
        pieChart.data = PieData(dataSet).apply {
            setValueFormatter(object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.1f%%".format(value)
            })
        }
        pieChart.animateY(800)
        pieChart.invalidate()
    }
}
