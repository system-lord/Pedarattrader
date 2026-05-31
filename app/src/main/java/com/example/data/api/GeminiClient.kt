package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.db.TradingSignal
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Call direct Gemini REST API to analyze crypto asset details and generate an automated Signal.
     */
    suspend fun generateTradingSignal(
        symbol: String,
        currentPrice: Double,
        rsi: Double,
        trend: String,
        exchange: String
    ): TradingSignal = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured or using default placeholder.")
            return@withContext getFallbackSignal(symbol, currentPrice, rsi, trend, "Demo Key Mode")
        }

        // We construct a technical prompt asking Gemini to respond with a concise, well-structured list
        val prompt = """
            You are a professional quantitative financial researcher and AI trading model.
            Analyze the following market status for $symbol on exchange $exchange:
            - Current Spot Price: $$currentPrice
            - Relative Strength Index (RSI): $rsi
            - General Trend Status: $trend
            
            Synthesize an ABSOLUTE trading strategy signal. You must respond strictly with a valid JSON block containing:
            1. "type": "BUY", "SELL", or "HOLD"
            2. "targetPrice": target price double
            3. "stopLoss": stop loss double
            4. "takeProfit": take profit double
            5. "strategyName": a professional strategy title (e.g. "Mean Reversion Breakout", "RSI Momentum Spike", "EMA Cross Trend")
            6. "riskLevel": "LOW", "MEDIUM", or "HIGH"
            7. "reasoning": a concise 1-sentence analytical reason on technical drivers
            
            Return ONLY the raw JSON object inside a single line. Do not include markdown or backticks in the response.
        """.trimIndent()

        try {
            // Build the JSON request payload manually for maximum reliability without extra annotation issues
            val requestBodyJson = JSONObject()
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", prompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestBodyJson.put("contents", contentsArray)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = requestBodyJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                Log.e(TAG, "Request failed with code: ${response.code}")
                return@withContext getFallbackSignal(symbol, currentPrice, rsi, trend, "Network Error")
            }

            val responseBody = response.body?.string() ?: ""
            Log.d(TAG, "Response: $responseBody")
            
            val jsonResponse = JSONObject(responseBody)
            val text = jsonResponse.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            // Parse clean text, stripping common markdown backticks if any
            val cleanJson = text.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsedSignal = JSONObject(cleanJson)
            TradingSignal(
                symbol = symbol,
                type = parsedSignal.optString("type", "HOLD"),
                price = currentPrice,
                targetPrice = parsedSignal.optDouble("targetPrice", currentPrice * 1.05),
                stopLoss = parsedSignal.optDouble("stopLoss", currentPrice * 0.97),
                takeProfit = parsedSignal.optDouble("takeProfit", currentPrice * 1.10),
                strategyName = parsedSignal.optString("strategyName", "Dynamic Momentum"),
                riskLevel = parsedSignal.optString("riskLevel", "MEDIUM"),
                reasoning = parsedSignal.optString("reasoning", "Supported by technical momentum and RSI indicators."),
                isRealTime = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling Gemini API, fallback used.", e)
            getFallbackSignal(symbol, currentPrice, rsi, trend, "Local Dynamic Model")
        }
    }

    /**
     * Synthesize backtest strategy evaluation summary with recommendations.
     */
    suspend fun getBacktestReview(
        strategy: String,
        symbol: String,
        winRate: Float,
        maxDrawdown: Float,
        profitMargin: Float
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API Key not configured. [Static Advice]: This $strategy strategy shows a Win Rate of $winRate% on $symbol. Maintaining strict stop-losses at a 3:1 reward-to-risk ratio is advised to mitigate a maximum drawdown of $maxDrawdown%."
        }

        val prompt = """
            As a quantum risk officer, review this trading strategy:
            - Strategy: $strategy
            - Asset: $symbol
            - Sim Win Rate: $winRate%
            - Max Drawdown: $maxDrawdown%
            - Net Profit Factor: $profitMargin
            
            Provide a short, elegant bullet-point summary (maximum 3 bullet points, 40 words total) outlining its volatility risks and specific recommendations for maximizing margin. No markdown headings.
        """.trimIndent()

        try {
            val requestBodyJson = JSONObject()
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", prompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestBodyJson.put("contents", contentsArray)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = requestBodyJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string() ?: ""
                val jsonResponse = JSONObject(responseBody)
                jsonResponse.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text").trim()
            } else {
                "Standard Risk Advice: Ensure strict Stop-Loss guidelines. Current max drawdown is $maxDrawdown%."
            }
        } catch (e: Exception) {
            "Dynamic Strategy Summary: Strategy $strategy matches favorable trend structures. Implement dynamic stop-trail triggers to safeguard profit margins."
        }
    }

    private fun getFallbackSignal(
        symbol: String,
        currentPrice: Double,
        rsi: Double,
        trend: String,
        source: String
    ): TradingSignal {
        val params = when {
            rsi > 70 -> {
                listOf(
                    "SELL",
                    "RSI Exhaustion Strategy",
                    currentPrice * 0.93,
                    currentPrice * 1.03,
                    "MEDIUM",
                    "Asset is heavily overbought ($rsi) on $source. Expect short-term mean reversion."
                )
            }
            rsi < 30 -> {
                listOf(
                    "BUY",
                    "Relative Undervalued Entry",
                    currentPrice * 1.08,
                    currentPrice * 0.96,
                    "LOW",
                    "Strong oversold breakout signal on $source, forming historical support."
                )
            }
            trend == "STRONG_BULLISH" -> {
                listOf(
                    "BUY",
                    "Trend Velocity Follower",
                    currentPrice * 1.07,
                    currentPrice * 0.97,
                    "HIGH",
                    "Strong local upward velocity on $source. Ride trend with tight visual trail."
                )
            }
            else -> {
                listOf(
                    "BUY",
                    "Standard Grid Continuation",
                    currentPrice * 1.04,
                    currentPrice * 0.98,
                    "LOW",
                    "Balanced market range. Channel trading strategies recommended on $source."
                )
            }
        }

        val type = params[0] as String
        val strategy = params[1] as String
        val tp = params[2] as Double
        val sl = params[3] as Double
        val risk = params[4] as String
        val reason = params[5] as String

        return TradingSignal(
            symbol = symbol,
            type = type,
            price = currentPrice,
            targetPrice = tp,
            stopLoss = sl,
            takeProfit = tp,
            strategyName = strategy,
            riskLevel = risk,
            reasoning = reason,
            isRealTime = false
        )
    }
}
