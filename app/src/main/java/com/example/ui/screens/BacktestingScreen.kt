package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.BacktestResult
import com.example.ui.viewmodel.TraderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacktestingScreen(
    viewModel: TraderViewModel,
    modifier: Modifier = Modifier
) {
    val backtests by viewModel.backtests.collectAsState()
    val tickers by viewModel.tickers.collectAsState()
    val isRunning by viewModel.backtestRunning.collectAsState()
    val latestResult by viewModel.lastBacktestOutput.collectAsState()
    val auditReview by viewModel.backtestEvaluation.collectAsState()

    // Control parameters
    var selectedSymbol by remember { mutableStateOf("BTC/USDT") }
    var selectedStrategy by remember { mutableStateOf("EMA Cross Trend Explorer") }
    var capitalText by remember { mutableStateOf("10000") }
    var tpPercent by remember { mutableStateOf(5f) }
    var slPercent by remember { mutableStateOf(2f) }
    var selectedRiskLevel by remember { mutableStateOf("MEDIUM") }

    var assetDropdownExpanded by remember { mutableStateOf(false) }
    var strategyDropdownExpanded by remember { mutableStateOf(false) }
    var riskDropdownExpanded by remember { mutableStateOf(false) }

    val strategies = listOf(
        "EMA Cross Trend Explorer",
        "Mean Reversion Breakout",
        "RSI Momentum Scalper",
        "Volatility Grid Arbitrage"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Portfolio Backtester",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Automated risk audits + historic simulations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }

                if (backtests.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.clearAllBacktests() },
                        modifier = Modifier.background(
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                            RoundedCornerShape(12.dp)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear backtests",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Control Board Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Simulation Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Target Asset
                    ExposedDropdownMenuBox(
                        expanded = assetDropdownExpanded,
                        onExpandedChange = { assetDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedSymbol,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Symbol") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = assetDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = assetDropdownExpanded,
                            onDismissRequest = { assetDropdownExpanded = false }
                        ) {
                            val availableSymbols = tickers.map { it.symbol }.ifEmpty { listOf("BTC/USDT", "ETH/USDT", "SOL/USDT", "BNB/USDT", "ADA/USDT") }
                            availableSymbols.forEach { sym ->
                                DropdownMenuItem(
                                    text = { Text(sym) },
                                    onClick = {
                                        selectedSymbol = sym
                                        assetDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Target Strategy
                    ExposedDropdownMenuBox(
                        expanded = strategyDropdownExpanded,
                        onExpandedChange = { strategyDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedStrategy,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Trading Strategy Schema") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = strategyDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = strategyDropdownExpanded,
                            onDismissRequest = { strategyDropdownExpanded = false }
                        ) {
                            strategies.forEach { strat ->
                                DropdownMenuItem(
                                    text = { Text(strat) },
                                    onClick = {
                                        selectedStrategy = strat
                                        strategyDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Initial Capital Input Box
                    OutlinedTextField(
                        value = capitalText,
                        onValueChange = { capitalText = it.filter { c -> c.isDigit() } },
                        label = { Text("Initial Portfolio Balance ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        leadingIcon = { Icon(imageVector = Icons.Default.AttachMoney, contentDescription = null) }
                    )

                    // Sliding limits TP %
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Take Profit Target (TP)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${tpPercent.toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                        }
                        Slider(
                            value = tpPercent,
                            onValueChange = { tpPercent = it },
                            valueRange = 1f..30f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF4CAF50),
                                activeTrackColor = Color(0xFF4CAF50)
                            )
                        )
                    }

                    // Sliding limits SL %
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Stop Loss Margin (SL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${slPercent.toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF44336)
                            )
                        }
                        Slider(
                            value = slPercent,
                            onValueChange = { slPercent = it },
                            valueRange = 1f..15f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFF44336),
                                activeTrackColor = Color(0xFFF44336)
                            )
                        )
                    }

                    // Risk profile selector
                    ExposedDropdownMenuBox(
                        expanded = riskDropdownExpanded,
                        onExpandedChange = { riskDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedRiskLevel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Risk Mitigation Level") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = riskDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = riskDropdownExpanded,
                            onDismissRequest = { riskDropdownExpanded = false }
                        ) {
                            listOf("LOW", "MEDIUM", "HIGH").forEach { lv ->
                                DropdownMenuItem(
                                    text = { Text(lv) },
                                    onClick = {
                                        selectedRiskLevel = lv
                                        riskDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Run simulation button
                    Button(
                        onClick = {
                            viewModel.executeAutomatedBacktest(
                                symbol = selectedSymbol,
                                strategyName = selectedStrategy,
                                initialCapital = capitalText.toDoubleOrNull() ?: 10000.0,
                                tpPercentage = tpPercent.toDouble(),
                                slPercentage = slPercent.toDouble(),
                                riskLevel = selectedRiskLevel
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isRunning
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calculating simulation profiles...")
                        } else {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Execute Backtest Engine")
                        }
                    }
                }
            }
        }

        // Active Backtest Result Board (If and when complete)
        item {
            AnimatedVisibility(
                visible = latestResult != null || isRunning,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Engine Results: ${latestResult?.symbol ?: selectedSymbol}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (isRunning) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "Crunching portfolio historical nodes...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            latestResult?.let { res ->
                                val gain = res.finalCapital - res.initialCapital
                                val isProfit = gain >= 0

                                // Profit breakdown header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Net Profit / Loss", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = "${if (isProfit) "+" else ""}$${String.format("%,.2f", gain)}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Black,
                                            color = if (isProfit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                        )
                                    }

                                    // Margin label
                                    val marginPct = (gain / res.initialCapital) * 100.0
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (isProfit) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${if (isProfit) "+" else ""}${String.format("%.2f", marginPct)}% Margin",
                                            fontWeight = FontWeight.Bold,
                                            color = if (isProfit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }

                                Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

                                // Grid of parameters
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        BacktestMetricBox(title = "Final Capital", value = "$${String.format("%,.2f", res.finalCapital)}", modifier = Modifier.weight(1f))
                                        BacktestMetricBox(title = "Win Rate", value = "${String.format("%.1f", res.winRate)}%", valueColor = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        BacktestMetricBox(title = "Max Drawdown", value = "${String.format("%.1f", res.maxDrawdown)}%", valueColor = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                                        BacktestMetricBox(title = "Total Trades Count", value = "${res.totalTrades} orders", modifier = Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        BacktestMetricBox(title = "Profit Factor", value = String.format("%.2f", res.profitFactor), modifier = Modifier.weight(1f))
                                        BacktestMetricBox(title = "Sharpe Ratio", value = String.format("%.2f", res.sharpeRatio), valueColor = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Gemini audit card box
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Text("Gemini Quantitative Portfolio Review", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(text = auditReview, style = MaterialTheme.typography.bodySmall, lineHeight = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Historic Simulations Title
        item {
            Text(
                text = "Backtest History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (backtests.isEmpty() && !isRunning) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(36.dp))
                        Text("No prior simulations archived", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }

        items(backtests) { history ->
            val win = history.finalCapital - history.initialCapital
            val isWin = win >= 0

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${history.symbol} (${history.strategyName.take(15)}...)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = "Trades: ${history.totalTrades}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(text = "DD: ${String.format("%.1f", history.maxDrawdown)}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(text = "WinR: ${String.format("%.1f", history.winRate)}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${if (isWin) "+" else ""}$${String.format("%,.0f", win)}",
                            fontWeight = FontWeight.Bold,
                            color = if (isWin) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun BacktestMetricBox(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        modifier = modifier.padding(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}
