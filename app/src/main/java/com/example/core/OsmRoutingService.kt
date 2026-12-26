package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class OsmRouteStep(
    val instruction: String,
    val distanceMeters: Double
)

data class OsmRouteResult(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMinutes: Int,
    val steps: List<OsmRouteStep>,
    val isFallback: Boolean = false
)

data class NominatimPlace(
    val title: String,
    val subtitle: String,
    val streetLine: String,
    val city: String,
    val state: String = "",
    val pincode: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Free, API-key-free multi-service mapping toolkit:
 * - OSRM public demo server for real driving road polylines, distance, ETA, and turn-by-turn steps
 * - OpenStreetMap Nominatim for forward address autocomplete and reverse geocoding
 * - External turn-by-turn navigation handoff (geo: / Google Maps / OSM web fallback)
 *
 * Gracefully falls back to deterministic curved routing if offline or rate-limited.
 */
object OsmRoutingService {
    private const val USER_AGENT = "QuikiApp/1.0 (Android; com.aistudio.quicki.mkrvqp)"
    private const val CONNECT_TIMEOUT_MS = 5500
    private const val READ_TIMEOUT_MS = 6500

    suspend fun fetchDrivingRoute(
        origin: GeoPoint,
        destination: GeoPoint
    ): OsmRouteResult = withContext(Dispatchers.IO) {
        val urlString = StringBuilder("https://router.project-osrm.org/route/v1/driving/")
            .append(origin.longitude).append(",").append(origin.latitude)
            .append(";")
            .append(destination.longitude).append(",").append(destination.latitude)
            .append("?overview=full&geometries=geojson&steps=true")
            .toString()

        val raw = runCatching { httpGet(urlString) }.getOrNull()
        if (raw.isNullOrBlank()) {
            return@withContext buildFallbackRoute(origin, destination)
        }

        runCatching {
            val root = JSONObject(raw)
            if (root.optString("code") != "Ok") return@withContext buildFallbackRoute(origin, destination)
            val routes = root.optJSONArray("routes") ?: return@withContext buildFallbackRoute(origin, destination)
            if (routes.length() == 0) return@withContext buildFallbackRoute(origin, destination)

            val route = routes.getJSONObject(0)
            val distanceKm = (route.optDouble("distance", 0.0) / 1000.0).coerceAtLeast(0.1)
            val durationMin = (route.optDouble("duration", 0.0) / 60.0).roundToInt().coerceAtLeast(1)

            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val points = ArrayList<GeoPoint>(coords.length())
            for (i in 0 until coords.length()) {
                val pair = coords.getJSONArray(i)
                val lon = pair.getDouble(0)
                val lat = pair.getDouble(1)
                if (lat.isFinite() && lon.isFinite() && lat in -85.0..85.0 && lon in -180.0..180.0) {
                    points.add(GeoPoint(lat, lon))
                }
            }

            val parsedSteps = mutableListOf<OsmRouteStep>()
            val legs = route.optJSONArray("legs")
            if (legs != null && legs.length() > 0) {
                val stepsArr = legs.getJSONObject(0).optJSONArray("steps")
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length().coerceAtMost(12)) {
                        val s = stepsArr.getJSONObject(i)
                        val distM = s.optDouble("distance", 0.0)
                        val roadName = s.optString("name").trim()
                        val maneuver = s.optJSONObject("maneuver")
                        val type = maneuver?.optString("type").orEmpty()
                        val modifier = maneuver?.optString("modifier").orEmpty()
                        val instruction = formatStepInstruction(type, modifier, roadName)
                        if (instruction.isNotBlank()) {
                            parsedSteps.add(OsmRouteStep(instruction = instruction, distanceMeters = distM))
                        }
                    }
                }
            }

            if (points.size < 2) {
                buildFallbackRoute(origin, destination)
            } else {
                OsmRouteResult(
                    points = points,
                    distanceKm = distanceKm,
                    durationMinutes = durationMin,
                    steps = parsedSteps,
                    isFallback = false
                )
            }
        }.getOrElse {
            buildFallbackRoute(origin, destination)
        }
    }

    suspend fun searchPlacesNominatim(
        query: String,
        limit: Int = 5
    ): List<NominatimPlace> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 3) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val urlString = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=in&limit=$limit&q=$encoded"
        val raw = runCatching { httpGet(urlString) }.getOrNull() ?: return@withContext emptyList()

        runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val displayName = obj.optString("display_name")
                    val addr = obj.optJSONObject("address")
                    val city = addr?.let {
                        it.optString("city").ifBlank {
                            it.optString("town").ifBlank {
                                it.optString("village").ifBlank {
                                    it.optString("state_district").ifBlank {
                                        it.optString("county")
                                    }
                                }
                            }
                        }
                    }.orEmpty()
                    val state = addr?.let {
                        it.optString("state").ifBlank { it.optString("state_district") }
                    }.orEmpty()
                    val pincode = addr?.optString("postcode").orEmpty().filter(Char::isDigit).take(6)
                    val road = addr?.let {
                        listOf(
                            it.optString("house_number"),
                            it.optString("road"),
                            it.optString("suburb"),
                            it.optString("neighbourhood")
                        ).filter { part -> part.isNotBlank() }.joinToString(", ")
                    }.orEmpty()
                    val title = obj.optString("name").ifBlank {
                        road.split(",").firstOrNull()?.trim().orEmpty()
                    }.ifBlank {
                        displayName.split(",").firstOrNull()?.trim().orEmpty()
                    }.ifBlank { "Selected Area" }
                    add(
                        NominatimPlace(
                            title = title,
                            subtitle = displayName.ifBlank { listOf(road, city, pincode).filter { it.isNotBlank() }.joinToString(", ") },
                            streetLine = road.ifBlank { title },
                            city = city,
                            state = state,
                            pincode = pincode,
                            latitude = lat,
                            longitude = lon
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun reverseGeocodeNominatim(
        lat: Double,
        lon: Double
    ): NominatimPlace? = withContext(Dispatchers.IO) {
        val urlString = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&lat=$lat&lon=$lon"
        val raw = runCatching { httpGet(urlString) }.getOrNull() ?: return@withContext null

        runCatching {
            val obj = JSONObject(raw)
            val displayName = obj.optString("display_name")
            val addr = obj.optJSONObject("address")
            val city = addr?.let {
                it.optString("city").ifBlank {
                    it.optString("town").ifBlank {
                        it.optString("village").ifBlank {
                            it.optString("state_district").ifBlank {
                                it.optString("county")
                            }
                        }
                    }
                }
            }.orEmpty()
            val state = addr?.let {
                it.optString("state").ifBlank { it.optString("state_district") }
            }.orEmpty()
            val pincode = addr?.optString("postcode").orEmpty().filter(Char::isDigit).take(6)
            val road = addr?.let {
                listOf(
                    it.optString("house_number"),
                    it.optString("road"),
                    it.optString("suburb"),
                    it.optString("neighbourhood")
                ).filter { part -> part.isNotBlank() }.joinToString(", ")
            }.orEmpty()
            val title = obj.optString("name").ifBlank {
                addr?.optString("suburb").orEmpty()
            }.ifBlank {
                addr?.optString("neighbourhood").orEmpty()
            }.ifBlank {
                city
            }.ifBlank { "Selected Location" }

            NominatimPlace(
                title = title,
                subtitle = displayName.ifBlank { listOf(road, city, pincode).filter { it.isNotBlank() }.joinToString(", ") },
                streetLine = road.ifBlank { title },
                city = city,
                state = state,
                pincode = pincode,
                latitude = lat,
                longitude = lon
            )
        }.getOrNull()
    }

    fun openExternalNavigation(
        context: Context,
        destLat: Double,
        destLon: Double,
        label: String
    ) {
        val encodedLabel = URLEncoder.encode(label.ifBlank { "Destination" }, "UTF-8")
        val geoUri = Uri.parse("geo:$destLat,$destLon?q=$destLat,$destLon($encodedLabel)")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (geoIntent.resolveActivity(context.packageManager) != null) {
            runCatching { context.startActivity(geoIntent) }
            return
        }
        val osmWeb = Uri.parse("https://www.openstreetmap.org/directions?to=$destLat%2C$destLon")
        val webIntent = Intent(Intent.ACTION_VIEW, osmWeb).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(webIntent) }
    }

    fun haversineKm(a: GeoPoint, b: GeoPoint): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val sinDLat = sin(dLat / 2.0)
        val sinDLon = sin(dLon / 2.0)
        val h = sinDLat.pow(2) + cos(lat1) * cos(lat2) * sinDLon.pow(2)
        return 2.0 * r * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    private fun buildFallbackRoute(origin: GeoPoint, dest: GeoPoint): OsmRouteResult {
        val dLat = dest.latitude - origin.latitude
        val dLon = dest.longitude - origin.longitude
        val pts = listOf(
            origin,
            GeoPoint(origin.latitude + dLat * 0.2, origin.longitude + dLon * 0.08),
            GeoPoint(origin.latitude + dLat * 0.45, origin.longitude + dLon * 0.36),
            GeoPoint(origin.latitude + dLat * 0.72, origin.longitude + dLon * 0.62),
            GeoPoint(origin.latitude + dLat * 0.88, origin.longitude + dLon * 0.86),
            dest
        )
        val distKm = (haversineKm(origin, dest) * 1.25).coerceAtLeast(0.4)
        val etaMin = ((distKm / 22.0) * 60.0).roundToInt().coerceAtLeast(4)
        return OsmRouteResult(
            points = pts,
            distanceKm = distKm,
            durationMinutes = etaMin,
            steps = listOf(
                OsmRouteStep("Head toward destination road", distKm * 350.0),
                OsmRouteStep("Continue along main avenue", distKm * 450.0),
                OsmRouteStep("Arrive at delivery drop-off", distKm * 200.0)
            ),
            isFallback = true
        )
    }

    private fun formatStepInstruction(type: String, modifier: String, roadName: String): String {
        val cleanRoad = roadName.ifBlank { "the road" }
        val mod = modifier.replace("-", " ").trim()
        return when (type) {
            "depart" -> "Head ${if (mod.isNotBlank()) mod else "out"} on $cleanRoad"
            "arrive" -> "Arrive at destination"
            "turn" -> "Turn ${if (mod.isNotBlank()) mod else "ahead"} onto $cleanRoad"
            "roundabout", "rotary" -> "Take roundabout onto $cleanRoad"
            "merge" -> "Merge onto $cleanRoad"
            "fork" -> "Keep ${if (mod.isNotBlank()) mod else "right"} toward $cleanRoad"
            "continue", "new name" -> "Continue on $cleanRoad"
            else -> if (roadName.isNotBlank()) "Proceed along $roadName" else "Continue ahead"
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
