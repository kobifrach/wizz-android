package com.example.data.repository

import com.example.data.model.Airport
import com.example.data.model.AirportsCatalog
import com.example.data.remote.WizzApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AirportRepository(
    private val apiService: WizzApiService? = null
) {
    private val _airports = MutableStateFlow<List<Airport>>(AirportsCatalog.defaultAirports)
    val airports: StateFlow<List<Airport>> = _airports.asStateFlow()

    private val pairsMap = mutableMapOf<String, MutableSet<String>>()
    private val codeToName = mutableMapOf<String, String>()
    private val codeToCountry = mutableMapOf<String, String>()

    init {
        // Initialize from catalog
        AirportsCatalog.defaultAirports.forEach { airport ->
            codeToName[airport.code] = airport.name
            codeToCountry[airport.code] = airport.country
        }

        // Initialize pairs: each origin has all other destinations by default
        val allCodes = AirportsCatalog.defaultAirports.map { it.code }
        allCodes.forEach { originCode ->
            pairsMap[originCode] = allCodes.filter { it != originCode }.toMutableSet()
        }
    }

    suspend fun refreshAirportsFromServer() {
        if (apiService == null) return
        withContext(Dispatchers.IO) {
            try {
                val pairsResp = apiService.getUpdatedPairs()
                if (pairsResp.isSuccessful) {
                    pairsResp.body()?.let { list ->
                        list.forEach { origin ->
                            val oCode = origin.code
                            if (origin.name != null) codeToName[oCode] = origin.name
                            if (origin.country != null) codeToCountry[oCode] = origin.country
                            val destSet = pairsMap.getOrPut(oCode) { mutableSetOf() }
                            origin.destinations?.forEach { dest ->
                                destSet.add(dest.code)
                                if (dest.name != null) codeToName[dest.code] = dest.name
                                if (dest.country != null) codeToCountry[dest.code] = dest.country
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep default catalog if remote fetch fails
            }
        }
    }

    fun getAirportByCode(code: String): Airport {
        val upper = code.uppercase().trim()
        val name = codeToName[upper] ?: upper
        val country = codeToCountry[upper] ?: "Other"
        return Airport(code = upper, name = name, country = country)
    }

    fun getAllAirports(): List<Airport> {
        return _airports.value.sortedWith(compareBy({ it.country }, { it.name }))
    }

    fun getDestinationsForOrigin(originCode: String): List<Airport> {
        val destCodes = pairsMap[originCode.uppercase()] ?: _airports.value.map { it.code }.toSet()
        return _airports.value.filter { it.code in destCodes && it.code != originCode.uppercase() }
            .sortedWith(compareBy({ it.country }, { it.name }))
    }

    fun groupAirportsByCountry(list: List<Airport>): Map<String, List<Airport>> {
        return list.groupBy { it.country }
            .toSortedMap(compareBy { if (it == "Other" || it == "NOT UPDATED COUNTRY") "zzz" else it })
    }
}
