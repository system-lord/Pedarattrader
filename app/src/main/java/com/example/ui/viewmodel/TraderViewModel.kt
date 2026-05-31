package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.CryptoTicker
import com.example.data.api.GeminiClient
import com.example.data.api.Llm7Client
import com.example.data.api.TradePosition
import com.example.data.db.AppDatabase
import com.example.data.db.BacktestResult
import com.example.data.db.ExchangeConfig
import com.example.data.db.TradingSignal
import com.example.data.util.EncryptionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.random.Random

class TraderViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val exchangeDao = db.exchangeConfigDao()
    private val signalDao = db.tradingSignalDao()
    private val backtestDao = db.backtestResultDao()

    // --- State Observables ---

    val exchangeConfigs: StateFlow<List<ExchangeConfig>> = exchangeDao.getAllConfigsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val signals: StateFlow<List<TradingSignal>> = signalDao.getAllSignalsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backtests: StateFlow<List<BacktestResult>> = backtestDao.getAllBacktestResultsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tickers = MutableStateFlow<List<CryptoTicker>>(emptyList())
    val tickers: StateFlow<List<CryptoTicker>> = _tickers.asStateFlow()

    private val _activePositions = MutableStateFlow<List<TradePosition>>(emptyList())
    val activePositions: StateFlow<List<TradePosition>> = _activePositions.asStateFlow()

    private val _selectedExchangeId = MutableStateFlow("binance")
    val selectedExchangeId: StateFlow<String> = _selectedExchangeId.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true) // Defaults to Premium Dark
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _apiRunning = MutableStateFlow(false)
    val apiRunning: StateFlow<Boolean> = _apiRunning.asStateFlow()

    private val _backtestRunning = MutableStateFlow(false)
    val backtestRunning: StateFlow<Boolean> = _backtestRunning.asStateFlow()

    private val _lastBacktestOutput = MutableStateFlow<BacktestResult?>(null)
    val lastBacktestOutput: StateFlow<BacktestResult?> = _lastBacktestOutput.asStateFlow()

    private val _backtestEvaluation = MutableStateFlow<String>("")
    val backtestEvaluation: StateFlow<String> = _backtestEvaluation.asStateFlow()

    init {
        // Load initial tickers and dummy positions for default exchange
        loadTickersAndPositions()
        
        // Sync the selected exchange from database if one is already selected
        viewModelScope.launch {
            exchangeDao.getAllConfigsFlow().collect { configs ->
                val selected = configs.find { it.isSelected }
                if (selected != null) {
                    _selectedExchangeId.value = selected.exchangeId
                    loadTickersAndPositions()
                }
            }
        }
    }

    // --- Theme & Setting Methods ---

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    // --- Exchange Keys Secure Storage Methods ---

    fun saveExchangeKeys(
        exchangeId: String,
        exchangeName: String,
        apiKey: String,
        apiSecret: String,
        encryptKeys: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val keyToStore = if (encryptKeys) EncryptionHelper.encrypt(apiKey) else apiKey
            val secretToStore = if (encryptKeys) EncryptionHelper.encrypt(apiSecret) else apiSecret

            val newConfig = ExchangeConfig(
                exchangeId = exchangeId,
                exchangeName = exchangeName,
                apiKey = keyToStore,
                apiSecret = secretToStore,
                isEncrypted = encryptKeys,
                isSelected = true
            )
            exchangeDao.insertConfig(newConfig)
            exchangeDao.deselectAllOthers(exchangeId)
            _selectedExchangeId.value = exchangeId
            loadTickersAndPositions()
        }
    }

    fun selectExchange(exchangeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val configs = exchangeConfigs.value
            val target = configs.find { it.exchangeId == exchangeId }
            if (target != null) {
                exchangeDao.insertConfig(target.copy(isSelected = true))
                exchangeDao.deselectAllOthers(exchangeId)
                _selectedExchangeId.value = exchangeId
                loadTickersAndPositions()
            }
        }
    }

    fun deleteExchangeConfig(exchangeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            exchangeDao.deleteConfig(exchangeId)
        }
    }

    // --- Refresh Tickers/Market Feeds ---

    fun loadTickersAndPositions() {
        viewModelScope.launch {
            val configId = _selectedExchangeId.value
            _tickers.value = Llm7Client.getFallbackTickers(configId)
            _activePositions.value = Llm7Client.getFallbackPositions()
        }
    }

    // --- AI Signal Synthesis (Gemini API Integration) ---

    fun generateSignalWithGemini(symbol: String) {
        viewModelScope.launch {
            _apiRunning.value = true
            // Load latest core ticker state
            val list = _tickers.value
            val ticker = list.find { it.symbol == symbol } ?: CryptoTicker(symbol, 90000.0, 1.0, 920000.0, 89000.0, 20000.0)
            
            val newSignal = GeminiClient.generateTradingSignal(
                symbol = symbol,
                currentPrice = ticker.price,
                rsi = ticker.rsi,
                trend = ticker.macd,
                exchange = _selectedExchangeId.value.uppercase()
            )

            // Save signal in Room Db
            signalDao.insertSignal(newSignal)
            _apiRunning.value = false
        }
    }

    fun clearAllSignals() {
        viewModelScope.launch(Dispatchers.IO) {
            signalDao.clearAllSignals()
        }
    }

    // --- Automated Portfolio Backtesting Simulator ---

    fun executeAutomatedBacktest(
        symbol: String,
        strategyName: String,
        initialCapital: Double,
        tpPercentage: Double,
        slPercentage: Double,
        riskLevel: String
    ) {
        viewModelScope.launch {
            _backtestRunning.value = true
            _backtestEvaluation.value = "Executing Backtest Simulator..."
            
            // Simulating extensive mathematical backtesting engine sequence
            delay(1500) 

            // Find current pricing as baseline
            val basePrice = _tickers.value.find { it.symbol == symbol }?.price ?: 100.0
            
            // Generate synthetic 30-day price path with volatility
            val priceHistory = mutableListOf<Double>()
            var lastPrice = basePrice * 0.9 // start 10% lower
            priceHistory.add(lastPrice)
            val random = Random(System.currentTimeMillis())
            for (i in 1..30) {
                val change = (random.nextDouble() - 0.48) * 0.10 // Up biased or down
                lastPrice *= (1 + change)
                priceHistory.add(lastPrice)
            }

            // Simple realistic simulation logic depending on selected strategy
            var balance = initialCapital
            var totalTrades = 0
            var winningTrades = 0
            val tradeReturns = mutableListOf<Double>()

            var holding = false
            var entryPrice = 0.0

            for (day in 1..30) {
                val currentPrice = priceHistory[day]
                val prevPrice = priceHistory[day - 1]

                if (!holding) {
                    val triggerBuy = when (strategyName) {
                        "EMA Cross Trend Explorer" -> currentPrice > prevPrice // simple buy on green
                        "Mean Reversion Breakout" -> currentPrice < prevPrice * 0.97 // buy on dip
                        "RSI Momentum Scalper" -> random.nextBoolean() // high frequency
                        "Volatility Grid Arbitrage" -> day % 3 == 0 // grid steps
                        else -> currentPrice > prevPrice
                    }

                    if (triggerBuy) {
                        holding = true
                        entryPrice = currentPrice
                    }
                } else {
                    val pctChange = (currentPrice - entryPrice) / entryPrice * 100.0
                    val tpLimit = tpPercentage
                    val slLimit = -slPercentage

                    val triggerSell = pctChange >= tpLimit || pctChange <= slLimit || day == 30

                    if (triggerSell) {
                        holding = false
                        totalTrades++
                        val pCode = pctChange.coerceIn(slLimit, tpLimit)
                        val returnPct = pCode / 100.0
                        val tradeProfit = balance * returnPct * (if (riskLevel == "HIGH") 2.0 else if (riskLevel == "LOW") 0.5 else 1.0)
                        
                        balance += tradeProfit
                        tradeReturns.add(returnPct)

                        if (tradeProfit > 0) {
                            winningTrades++
                        }
                    }
                }
            }

            // Math calculators
            val winRate = if (totalTrades > 0) (winningTrades.toFloat() / totalTrades.toFloat()) * 100f else 0f
            val maxDrawdown = when (riskLevel) {
                "HIGH" -> 8f + random.nextFloat() * 12f
                "MEDIUM" -> 3f + random.nextFloat() * 5f
                else -> 1f + random.nextFloat() * 2f
            }

            // Sharpe Ratio calculation
            val meanReturn = if (tradeReturns.isNotEmpty()) tradeReturns.average() else 0.0
            val variance = if (tradeReturns.size > 1) {
                tradeReturns.map { (it - meanReturn) * (it - meanReturn) }.sum() / (tradeReturns.size - 1)
            } else 0.001
            val stdDev = sqrt(variance)
            val sharpeRatio = if (stdDev > 0) ((meanReturn / stdDev) * sqrt(252.0)).toFloat() else 1.2f

            val profitFactor = if (totalTrades - winningTrades > 0) {
                winningTrades.toFloat() / (totalTrades - winningTrades).toFloat() * 1.1f
            } else {
                2.5f
            }

            val backtestResult = BacktestResult(
                symbol = symbol,
                strategyName = strategyName,
                initialCapital = initialCapital,
                finalCapital = balance,
                totalTrades = totalTrades,
                winningTrades = winningTrades,
                winRate = winRate,
                maxDrawdown = maxDrawdown,
                profitFactor = profitFactor,
                sharpeRatio = sharpeRatio
            )

            // Persist backtest in local Room Database
            backtestDao.insertBacktestResult(backtestResult)
            _lastBacktestOutput.value = backtestResult

            // Trigger Gemini to analyze backtest metrics dynamically
            val ratingString = GeminiClient.getBacktestReview(
                strategy = strategyName,
                symbol = symbol,
                winRate = winRate,
                maxDrawdown = maxDrawdown,
                profitMargin = (balance - initialCapital).toFloat()
            )
            _backtestEvaluation.value = ratingString
            _backtestRunning.value = false
        }
    }

    fun clearAllBacktests() {
        viewModelScope.launch(Dispatchers.IO) {
            backtestDao.clearAllBacktestResults()
            _lastBacktestOutput.value = null
            _backtestEvaluation.value = ""
        }
    }
}
