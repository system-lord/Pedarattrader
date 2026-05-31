package com.example.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "exchange_configs")
data class ExchangeConfig(
    @PrimaryKey val exchangeId: String, // e.g. "binance", "coinbase", "okx", "kraken"
    val exchangeName: String,
    val apiKey: String, // Stored encrypted
    val apiSecret: String, // Stored encrypted
    val isEncrypted: Boolean,
    val isSelected: Boolean,
    val dateUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "trading_signals")
data class TradingSignal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val symbol: String, // e.g. "BTC/USDT"
    val type: String, // "BUY" or "SELL"
    val price: Double,
    val targetPrice: Double,
    val stopLoss: Double,
    val takeProfit: Double,
    val strategyName: String, // "Scalping", "Trend Follower", etc.
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH"
    val reasoning: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRealTime: Boolean = true
)

@Entity(tableName = "backtest_results")
data class BacktestResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val symbol: String,
    val strategyName: String,
    val initialCapital: Double,
    val finalCapital: Double,
    val totalTrades: Int,
    val winningTrades: Int,
    val winRate: Float, // percentage
    val maxDrawdown: Float, // percentage
    val profitFactor: Float,
    val sharpeRatio: Float,
    val timestamp: Long = System.currentTimeMillis()
)

// --- DAOs ---

@Dao
interface ExchangeConfigDao {
    @Query("SELECT * FROM exchange_configs")
    fun getAllConfigsFlow(): Flow<List<ExchangeConfig>>

    @Query("SELECT * FROM exchange_configs WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelectedConfig(): ExchangeConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: ExchangeConfig)

    @Query("UPDATE exchange_configs SET isSelected = 0 WHERE exchangeId != :selectedId")
    suspend fun deselectAllOthers(selectedId: String)

    @Query("DELETE FROM exchange_configs WHERE exchangeId = :exchangeId")
    suspend fun deleteConfig(exchangeId: String)
}

@Dao
interface TradingSignalDao {
    @Query("SELECT * FROM trading_signals ORDER BY timestamp DESC")
    fun getAllSignalsFlow(): Flow<List<TradingSignal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignal(signal: TradingSignal)

    @Query("DELETE FROM trading_signals")
    suspend fun clearAllSignals()
}

@Dao
interface BacktestResultDao {
    @Query("SELECT * FROM backtest_results ORDER BY timestamp DESC")
    fun getAllBacktestResultsFlow(): Flow<List<BacktestResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBacktestResult(result: BacktestResult)

    @Query("DELETE FROM backtest_results")
    suspend fun clearAllBacktestResults()
}

// --- App Database Setup ---

@Database(
    entities = [ExchangeConfig::class, TradingSignal::class, BacktestResult::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exchangeConfigDao(): ExchangeConfigDao
    abstract fun tradingSignalDao(): TradingSignalDao
    abstract fun backtestResultDao(): BacktestResultDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pedarat_ai_trader_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
