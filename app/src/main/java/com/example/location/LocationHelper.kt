package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.domain.CalculationMethod
import com.example.domain.CityPresets
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class DetectedLocationResult(
  val locationName: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String,
  val recommendedMethod: CalculationMethod,
)

object LocationHelper {

  fun hasCoarseLocationPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
  }

  @SuppressLint("MissingPermission")
  suspend fun detectCurrentLocation(context: Context): DetectedLocationResult? {
    if (!hasCoarseLocationPermission(context)) return null

    val location: Location? = withTimeoutOrNull(8_000L) {
      fetchFusedLocation(context) ?: fetchLegacyLastKnownLocation(context)
    } ?: fetchLegacyLastKnownLocation(context)

    if (location == null) return null

    val lat = location.latitude
    val lng = location.longitude
    val nearestCity = CityPresets.findNearestCity(lat, lng)
    val resolvedName = resolveCityName(context, lat, lng) ?: nearestCity.arabicName
    val tzId = TimeZone.getDefault().id

    return DetectedLocationResult(
      locationName = resolvedName,
      latitude = lat,
      longitude = lng,
      timeZoneId = tzId,
      recommendedMethod = nearestCity.defaultMethod,
    )
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchFusedLocation(context: Context): Location? =
    suspendCancellableCoroutine { cont ->
      try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }

        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
          .addOnSuccessListener { loc ->
            if (loc != null) {
              if (cont.isActive) cont.resume(loc)
            } else {
              client.lastLocation
                .addOnSuccessListener { last ->
                  if (cont.isActive) cont.resume(last)
                }
                .addOnFailureListener {
                  if (cont.isActive) cont.resume(null)
                }
            }
          }
          .addOnFailureListener {
            client.lastLocation
              .addOnSuccessListener { last ->
                if (cont.isActive) cont.resume(last)
              }
              .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
              }
          }
      } catch (_: Throwable) {
        if (cont.isActive) cont.resume(null)
      }
    }

  @SuppressLint("MissingPermission")
  private fun fetchLegacyLastKnownLocation(context: Context): Location? {
    return try {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
      val providers = lm.getProviders(true)
      providers
        .mapNotNull { provider ->
          try {
            lm.getLastKnownLocation(provider)
          } catch (_: SecurityException) {
            null
          }
        }
        .maxByOrNull { it.time }
    } catch (_: Throwable) {
      null
    }
  }

  private suspend fun resolveCityName(context: Context, lat: Double, lng: Double): String? =
    withContext(Dispatchers.IO) {
      try {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale("ar"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(lat, lng, 1) { addresses ->
              val addr = addresses.firstOrNull()
              val name = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
              if (cont.isActive) cont.resume(name)
            }
          }
        } else {
          @Suppress("DEPRECATION")
          val addresses = geocoder.getFromLocation(lat, lng, 1)
          val addr = addresses?.firstOrNull()
          addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
        }
      } catch (_: Throwable) {
        null
      }
    }
}
