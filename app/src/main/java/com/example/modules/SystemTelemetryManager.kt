package com.example.modules

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private const val TELEMETRY_TAG = "SystemTelemetryManager"

/**
 * Monitora telemetria real e verídica do dispositivo:
 * - Nível de bateria real (%) e status de carregamento
 * - Status de conexão Wi-Fi / Internet
 * - Volume de mídia/voz real do Android
 * - Localização real (GPS / Rede + Geocoder + fallback aproximado por IP)
 * - Clima ao vivo preciso para a localização atual via Open-Meteo (0 chaves de API)
 */
class SystemTelemetryManager(private val context: Context) {

    private val _batteryLevel = MutableStateFlow(85)
    val batteryLevel: StateFlow<Int> = _batteryLevel.asStateFlow()

    private val _isCharging = MutableStateFlow(false)
    val isCharging: StateFlow<Boolean> = _isCharging.asStateFlow()

    private val _isWifiConnected = MutableStateFlow(true)
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    private val _weatherSummary = MutableStateFlow("--°C")
    val weatherSummary: StateFlow<String> = _weatherSummary.asStateFlow()

    private val _weatherDetails = MutableStateFlow("Aguardando leitura do clima local...")
    val weatherDetails: StateFlow<String> = _weatherDetails.asStateFlow()

    private val _locationName = MutableStateFlow("Obtendo localização...")
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    @Volatile
    private var lastCoords: Pair<Double, Double>? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            intent?.let {
                val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    _batteryLevel.value = ((level.toFloat() / scale.toFloat()) * 100).toInt()
                }
                val status = it.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                _isCharging.value = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
    }

    init {
        atualizarBateriaInicial()
        atualizarWifi()
        try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            context.registerReceiver(batteryReceiver, filter)
        } catch (_: Exception) {}
    }

    private fun atualizarBateriaInicial() {
        try {
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (pct in 0..100) {
                _batteryLevel.value = pct
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                _isCharging.value = batteryManager?.isCharging == true
            }
        } catch (_: Exception) {}
    }

    fun atualizarWifi(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val capabilities = cm?.getNetworkCapabilities(network)
            val isConnected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true ||
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            _isWifiConnected.value = isConnected
            isConnected
        } catch (_: Exception) {
            _isWifiConnected.value = true
            true
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun getMediaVolumeNormalized(): Float {
        return try {
            val am = audioManager ?: return 0.8f
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0.8f
        }
    }

    fun setMediaVolumeNormalized(fraction: Float) {
        try {
            val am = audioManager ?: return
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (fraction.coerceIn(0f, 1f) * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {}
    }

    /**
     * Consulta previsão do tempo ao vivo usando a localização real do aparelho (GPS/Rede)
     * ou geolocalização aproximada por IP caso o usuário ainda não tenha concedido GPS.
     */
    suspend fun atualizarClimaGratuito(): String = withContext(Dispatchers.IO) {
        atualizarWifi()
        var resolvedLat: Double? = null
        var resolvedLon: Double? = null
        var resolvedPlace = ""
        var usedIpFallback = false

        if (hasLocationPermission()) {
            val deviceLocation = fetchBestDeviceLocation()
            if (deviceLocation != null) {
                resolvedLat = deviceLocation.latitude
                resolvedLon = deviceLocation.longitude
                resolvedPlace = reverseGeocodeCity(resolvedLat, resolvedLon)
            }
        }

        if (resolvedLat == null || resolvedLon == null) {
            val ipGeo = fetchIpGeolocation()
            if (ipGeo != null) {
                resolvedLat = ipGeo.first
                resolvedLon = ipGeo.second
                resolvedPlace = ipGeo.third
                usedIpFallback = true
            }
        }

        if (resolvedLat == null || resolvedLon == null) {
            val existing = lastCoords
            if (existing != null) {
                resolvedLat = existing.first
                resolvedLon = existing.second
                resolvedPlace = _locationName.value
            } else {
                val noPerm = !hasLocationPermission()
                _locationName.value = if (noPerm) {
                    "Permissão de localização necessária"
                } else {
                    "Localização indisponível"
                }
                return@withContext if (noPerm) {
                    "Preciso da sua permissão de localização para consultar a temperatura exata onde você está."
                } else {
                    "Não consegui obter sua localização ou conexão agora para ler a temperatura exata."
                }
            }
        }

        lastCoords = resolvedLat to resolvedLon
        val finalPlace = resolvedPlace.ifBlank {
            String.format(Locale.US, "%.2f, %.2f", resolvedLat, resolvedLon)
        }
        _locationName.value = if (usedIpFallback && !hasLocationPermission()) {
            "$finalPlace (aprox. pela rede)"
        } else {
            finalPlace
        }

        try {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
                    "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&forecast_days=1&timezone=auto",
                resolvedLat,
                resolvedLon
            )
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "OrbyAssistant/2.0 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val current = json.optJSONObject("current")
                    val daily = json.optJSONObject("daily")
                    if (current != null) {
                        val temp = Math.round(current.optDouble("temperature_2m", 25.0)).toInt()
                        val feelsLike = Math.round(current.optDouble("apparent_temperature", temp.toDouble())).toInt()
                        val humidity = current.optInt("relative_humidity_2m", 60)
                        val wind = Math.round(current.optDouble("wind_speed_10m", 10.0)).toInt()
                        val code = current.optInt("weather_code", 0)
                        val isDay = current.optInt("is_day", 1) == 1
                        val condicao = mapWeatherCode(code, isDay)

                        val tempMax = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, Double.NaN)
                        val tempMin = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, Double.NaN)
                        val rainProb = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, -1) ?: -1

                        _weatherSummary.value = "${temp}°C"
                        val minMaxStr = if (tempMin != null && tempMax != null && !tempMin.isNaN() && !tempMax.isNaN()) {
                            " • Mín ${Math.round(tempMin)}°/Máx ${Math.round(tempMax)}°"
                        } else {
                            ""
                        }
                        val rainStr = if (rainProb >= 0) " • Chuva ${rainProb}%" else ""
                        val summary = "$finalPlace • $condicao • ${temp}°C (sensação ${feelsLike}°C)$minMaxStr$rainStr • Umidade $humidity% • Vento $wind km/h"
                        _weatherDetails.value = summary

                        val localLabel = if (usedIpFallback && !hasLocationPermission()) {
                            "pela sua rede em $finalPlace"
                        } else {
                            "em $finalPlace"
                        }
                        val extraRain = if (rainProb >= 30) " Há $rainProb por cento de chance de chuva hoje." else ""
                        return@withContext "Agora faz $temp graus $localLabel, com $condicao, sensação de $feelsLike graus e umidade de $humidity por cento.$extraRain"
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TELEMETRY_TAG, "Falha ao consultar Open-Meteo: ${e.message}")
        }

        if (_weatherSummary.value != "--°C") {
            "Em $finalPlace a última temperatura registrada é ${_weatherSummary.value}."
        } else {
            "Localizei você em $finalPlace, mas não consegui baixar a previsão do tempo agora."
        }
    }

    fun buildRealtimeContextSummary(): String {
        val now = Date()
        val localePt = Locale.forLanguageTag("pt-BR")
        val dateStr = SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", localePt).format(now)
        val timeStr = SimpleDateFormat("HH:mm", localePt).format(now)
        val locStatus = _locationName.value
        val coordsHint = lastCoords?.let { (lat, lon) ->
            String.format(Locale.US, " (lat %.4f, lon %.4f)", lat, lon)
        }.orEmpty()
        val permHint = if (hasLocationPermission()) "GPS/Rede autorizado" else "permissão de GPS ainda não concedida"
        val batteryStr = "${_batteryLevel.value}%" + if (_isCharging.value) " (carregando)" else ""
        val netStr = if (_isWifiConnected.value) "conectado à internet" else "sem conexão detectada"

        return buildString {
            append("- Data e hora locais: $dateStr, $timeStr\n")
            append("- Localização do usuário: $locStatus$coordsHint [$permHint]\n")
            append("- Clima local atual: ${_weatherSummary.value} — ${_weatherDetails.value}\n")
            append("- Aparelho: bateria em $batteryStr, rede $netStr")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchBestDeviceLocation(): Location? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.distinct()

        var bestLast: Location? = null
        for (provider in providers) {
            try {
                val loc = lm.getLastKnownLocation(provider) ?: continue
                if (bestLast == null || loc.time > bestLast.time) {
                    bestLast = loc
                }
            } catch (_: Exception) {}
        }

        val tenMinutesMs = 10 * 60 * 1000L
        if (bestLast != null && System.currentTimeMillis() - bestLast.time <= tenMinutesMs) {
            return bestLast
        }

        val activeProvider = providers.firstOrNull { p ->
            p != LocationManager.PASSIVE_PROVIDER && runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)
        } ?: return bestLast

        val fresh = withTimeoutOrNull(4500L) {
            requestSingleLocationFix(lm, activeProvider)
        }
        return fresh ?: bestLast
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocationFix(lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                try {
                    lm.getCurrentLocation(
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (cont.isActive) cont.resume(location)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        lm.removeUpdates(this)
                        if (cont.isActive) cont.resume(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(p: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(p: String) {}
                    override fun onProviderDisabled(p: String) {}
                }
                cont.invokeOnCancellation {
                    runCatching { lm.removeUpdates(listener) }
                }
                try {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

    private suspend fun reverseGeocodeCity(lat: Double, lon: Double): String {
        val fromAndroidGeocoder = tryAndroidGeocoder(lat, lon)
        if (!fromAndroidGeocoder.isNullOrBlank()) return fromAndroidGeocoder

        // Fallback leve via Nominatim (OpenStreetMap) caso o serviço nativo de Geocoder falhe
        return try {
            val url = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f&accept-language=pt-BR",
                lat,
                lon
            )
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "OrbyAssistant/2.0 (Android; https://orbos.app)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val root = JSONObject(resp.body?.string().orEmpty())
                val addr = root.optJSONObject("address") ?: return ""
                val suburb = addr.optString("suburb").ifBlank { addr.optString("neighbourhood") }
                val city = addr.optString("city")
                    .ifBlank { addr.optString("town") }
                    .ifBlank { addr.optString("municipality") }
                    .ifBlank { addr.optString("village") }
                val state = addr.optString("state")
                val country = addr.optString("country")
                listOf(suburb, city, state, country)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(3)
                    .joinToString(", ")
            }
        } catch (_: Exception) {
            ""
        }
    }

    private suspend fun tryAndroidGeocoder(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("pt-BR"))
        val addresses: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(3000L) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)
            } catch (_: Exception) {
                null
            }
        }
        val first = addresses?.firstOrNull() ?: return null
        val neighborhood = first.subLocality.orEmpty()
        val city = first.locality.orEmpty().ifBlank { first.subAdminArea.orEmpty() }
        val state = first.adminArea.orEmpty()
        val country = first.countryName.orEmpty()
        val formatted = listOf(neighborhood, city, state, country)
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
            .joinToString(", ")
        return formatted.ifBlank { null }
    }

    private fun fetchIpGeolocation(): Triple<Double, Double, String>? {
        return try {
            val req = Request.Builder()
                .url("https://ipwho.is/")
                .header("User-Agent", "OrbyAssistant/2.0 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                if (!json.optBoolean("success", false)) return null
                val lat = json.optDouble("latitude", Double.NaN)
                val lon = json.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) return null
                val city = json.optString("city")
                val region = json.optString("region")
                val country = json.optString("country")
                val place = listOf(city, region, country).filter { it.isNotBlank() }.distinct().take(3).joinToString(", ")
                Triple(lat, lon, place)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun mapWeatherCode(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "Céu limpo" else "Noite limpa"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        51, 53, 55, 56, 57 -> "Garoa"
        61, 63, 65, 66, 67 -> "Chuva"
        80, 81, 82 -> "Pancadas de chuva"
        95, 96, 99 -> "Tempestade"
        else -> "Clima estável"
    }

    fun destroy() {
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}
    }
}
