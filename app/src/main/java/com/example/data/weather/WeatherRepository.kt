package com.example.data.weather

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.CitySuggestion
import com.example.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Privacy-friendly optional weather provider backed by Open-Meteo (no API key, no location
 * permission required — uses manual city search). Never invents placeholder weather data.
 */
class WeatherRepository(private val context: Context) {

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun searchCities(query: String): Result<List<CitySuggestion>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(IllegalStateException("No internet connection."))
        }
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json")
            val body = httpGet(url)
            val json = JSONObject(body)
            val results = json.optJSONArray("results") ?: return@withContext Result.success(emptyList())
            val list = buildList {
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    add(
                        CitySuggestion(
                            name = obj.optString("name"),
                            country = obj.optString("country"),
                            admin1 = obj.optString("admin1"),
                            latitude = obj.optDouble("latitude"),
                            longitude = obj.optDouble("longitude"),
                        )
                    )
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCurrentWeather(
        cityName: String,
        latitude: Double,
        longitude: Double,
    ): WeatherSnapshot = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext WeatherSnapshot(
                cityName = cityName,
                temperatureC = Double.NaN,
                weatherCode = -1,
                conditionLabel = "Offline",
                updatedAtEpochMs = System.currentTimeMillis(),
                isError = true,
                errorMessage = "No internet connection",
            )
        }
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$latitude&longitude=$longitude&current=temperature_2m,weather_code&timezone=auto"
            )
            val body = httpGet(url)
            val current = JSONObject(body).getJSONObject("current")
            val tempC = current.getDouble("temperature_2m")
            val code = current.getInt("weather_code")
            WeatherSnapshot(
                cityName = cityName,
                temperatureC = tempC,
                weatherCode = code,
                conditionLabel = mapWmoCodeToLabel(code),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        } catch (e: Exception) {
            WeatherSnapshot(
                cityName = cityName,
                temperatureC = Double.NaN,
                weatherCode = -1,
                conditionLabel = "Unavailable",
                updatedAtEpochMs = System.currentTimeMillis(),
                isError = true,
                errorMessage = e.message ?: "Weather request failed",
            )
        }
    }

    private fun httpGet(url: URL): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Weather server returned HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        fun mapWmoCodeToLabel(code: Int): String = when (code) {
            0 -> "Clear"
            1 -> "Mostly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75 -> "Snow"
            77 -> "Snow Grains"
            80, 81, 82 -> "Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Storm & Hail"
            else -> "Unknown"
        }
    }
}
