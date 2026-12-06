package com.example.data.repository

import com.example.data.model.SportEvent
import com.example.data.model.SportsLeague
import com.example.data.model.VenueWeather
import com.example.data.remote.OpenMeteoGeocodingService
import com.example.data.remote.OpenMeteoWeatherService
import java.util.concurrent.ConcurrentHashMap

class WeatherRepository(
    private val geocodingService: OpenMeteoGeocodingService = OpenMeteoGeocodingService.create(),
    private val weatherService: OpenMeteoWeatherService = OpenMeteoWeatherService.create()
) {
    private data class CachedWeather(val weather: VenueWeather, val timestampMs: Long)
    private val cache = ConcurrentHashMap<String, CachedWeather>()

    suspend fun fetchWeatherForEvent(
        event: SportEvent,
        fallbackDisplayCondition: String? = null,
        fallbackTempF: Double? = null
    ): VenueWeather? {
        val rawQuery = resolveBestCityQuery(event)
        val cacheKey = rawQuery.lowercase()
        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { entry ->
            if (now - entry.timestampMs < 10 * 60 * 1000L) {
                return entry.weather
            }
        }

        val fetched = runCatching {
            val geo = geocodingService.searchCity(name = rawQuery).results?.firstOrNull()
                ?: return@runCatching null
            val lat = geo.latitude ?: return@runCatching null
            val lon = geo.longitude ?: return@runCatching null
            val forecast = weatherService.getCurrentWeather(latitude = lat, longitude = lon).current
                ?: return@runCatching null
            val tempC = forecast.temperatureC ?: return@runCatching null
            val code = forecast.weatherCode ?: 0
            val locationDisplay = listOfNotNull(
                geo.name?.takeIf { it.isNotBlank() },
                geo.admin1?.takeIf { it.isNotBlank() && !it.equals(geo.name, ignoreCase = true) }
                    ?: geo.country?.takeIf { it.isNotBlank() }
            ).joinToString(", ")

            VenueWeather(
                locationName = locationDisplay.ifBlank { rawQuery },
                temperatureC = tempC,
                feelsLikeC = forecast.feelsLikeC ?: tempC,
                windSpeedKmh = forecast.windSpeedKmh ?: 0.0,
                humidityPercent = forecast.humidity ?: 50,
                weatherCode = code,
                conditionLabel = mapWmoWeatherCode(code),
                isDay = (forecast.isDay ?: 1) == 1
            )
        }.getOrNull()

        if (fetched != null) {
            cache[cacheKey] = CachedWeather(fetched, now)
            return fetched
        }

        // Fallback to ESPN embedded gameInfo weather if geocoding returned empty
        if (fallbackTempF != null) {
            val tempC = (fallbackTempF - 32.0) * 5.0 / 9.0
            return VenueWeather(
                locationName = event.venueLocation ?: event.venueName ?: rawQuery,
                temperatureC = tempC,
                feelsLikeC = tempC,
                windSpeedKmh = 10.0,
                humidityPercent = 50,
                weatherCode = 1,
                conditionLabel = fallbackDisplayCondition ?: "Clear",
                isDay = true
            )
        }

        return null
    }

    private fun resolveBestCityQuery(event: SportEvent): String {
        val venueLoc = event.venueLocation?.trim().orEmpty()
        if (venueLoc.isNotBlank()) {
            // Take the city portion before comma for highest Open-Meteo geocoding hit rate
            return venueLoc.substringBefore(",").trim()
        }
        val homeWords = event.homeTeam.name.trim().split(" ")
        if (homeWords.size >= 2) {
            val candidate = homeWords.first()
            if (candidate.length >= 3 && candidate.lowercase() !in setOf("fc", "sc", "cf", "ac", "as", "real", "inter", "royal")) {
                return candidate
            }
        }
        return when (event.league) {
            SportsLeague.IPL, SportsLeague.ICC_CRICKET -> "Mumbai"
            SportsLeague.PREMIER_LEAGUE, SportsLeague.RUGBY -> "London"
            SportsLeague.LA_LIGA -> "Madrid"
            SportsLeague.SERIE_A -> "Milan"
            SportsLeague.BUNDESLIGA -> "Munich"
            SportsLeague.CHAMPIONS_LEAGUE -> "Paris"
            SportsLeague.FORMULA_1 -> "Monaco"
            else -> "New York"
        }
    }

    companion object {
        fun mapWmoWeatherCode(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Light Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 77 -> "Snowfall"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe Storm"
            else -> "Partly Cloudy"
        }
    }
}
