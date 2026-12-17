package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.PrayerUiState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
  uiState: PrayerUiState,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var rawAzimuth by remember { mutableFloatStateOf(0f) }
  var hasSensor by remember { mutableStateOf(true) }

  DisposableEffect(context) {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val accelReading = FloatArray(3)
    val magReading = FloatArray(3)
    var hasAccel = false
    var hasMag = false
    val rotationMatrix = FloatArray(9)
    val orientationAngles = FloatArray(3)

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
          Sensor.TYPE_ROTATION_VECTOR -> {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            rawAzimuth = (deg + 360f) % 360f
          }
          Sensor.TYPE_ACCELEROMETER -> {
            System.arraycopy(event.values, 0, accelReading, 0, 3)
            hasAccel = true
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            System.arraycopy(event.values, 0, magReading, 0, 3)
            hasMag = true
          }
        }
        if (rotationSensor == null && hasAccel && hasMag) {
          if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            rawAzimuth = (deg + 360f) % 360f
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    if (rotationSensor != null) {
      sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
    } else if (accelSensor != null && magSensor != null) {
      sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
      sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
    } else {
      hasSensor = false
    }

    onDispose {
      sensorManager.unregisterListener(listener)
    }
  }

  val qiblaBearing = uiState.schedule.qiblaBearingDegrees.toFloat()
  val animatedAzimuth by animateFloatAsState(
    targetValue = rawAzimuth,
    animationSpec = tween(durationMillis = 160),
    label = "qibla_azimuth",
  )

  val relativeQibla = ((qiblaBearing - animatedAzimuth + 540f) % 360f) - 180f
  val isAligned = hasSensor && abs(relativeQibla) <= 6f

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "اتجاه القبلة",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isAligned) {
          MaterialTheme.colorScheme.primaryContainer
        } else {
          MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.testTag("qibla_status_badge"),
      ) {
        Text(
          text = when {
            !hasSensor -> "زاوية القبلة من الشمال الجغرافي: ${qiblaBearing.roundToInt()}°"
            isAligned -> "أنت الآن متجه نحو القبلة الشريفة"
            else -> "حرّك الهاتف أفقياً لمحاذاة السهم الذهبي نحو القبلة"
          },
          style = MaterialTheme.typography.titleMedium,
          color = if (isAligned) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
      }

      // Compass Canvas
      val primaryColor = MaterialTheme.colorScheme.primary
      val secondaryColor = MaterialTheme.colorScheme.secondary
      val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
      val onSurface = MaterialTheme.colorScheme.onSurface

      Box(
        modifier = Modifier
          .fillMaxWidth(0.86f)
          .aspectRatio(1f),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val radius = size.minDimension / 2f - 16.dp.toPx()
          val center = Offset(size.width / 2f, size.height / 2f)

          // Outer glow ring
          drawCircle(
            color = if (isAligned) primaryColor.copy(alpha = 0.22f) else surfaceVariant.copy(alpha = 0.55f),
            radius = radius + 12.dp.toPx(),
            center = center,
          )
          drawCircle(
            color = if (isAligned) primaryColor else primaryColor.copy(alpha = 0.45f),
            radius = radius,
            center = center,
            style = Stroke(width = 4.dp.toPx()),
          )

          // Rotating compass dial
          rotate(degrees = -animatedAzimuth, pivot = center) {
            for (deg in 0 until 360 step 15) {
              val rad = Math.toRadians(deg.toDouble())
              val isMajor = deg % 90 == 0
              val innerR = radius - (if (isMajor) 18.dp.toPx() else 10.dp.toPx())
              val start = Offset(
                center.x + (innerR * sin(rad)).toFloat(),
                center.y - (innerR * cos(rad)).toFloat(),
              )
              val end = Offset(
                center.x + (radius * sin(rad)).toFloat(),
                center.y - (radius * cos(rad)).toFloat(),
              )
              drawLine(
                color = if (deg == 0) secondaryColor else onSurface.copy(alpha = 0.45f),
                start = start,
                end = end,
                strokeWidth = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round,
              )
            }

            // Qibla needle rotated to qiblaBearing on the dial
            rotate(degrees = qiblaBearing, pivot = center) {
              val needleTip = Offset(center.x, center.y - radius + 24.dp.toPx())
              val needleBaseLeft = Offset(center.x - 14.dp.toPx(), center.y)
              val needleBaseRight = Offset(center.x + 14.dp.toPx(), center.y)
              val tailTip = Offset(center.x, center.y + radius * 0.45f)

              val arrowPath = Path().apply {
                moveTo(needleTip.x, needleTip.y)
                lineTo(needleBaseRight.x, needleBaseRight.y)
                lineTo(center.x, center.y - 12.dp.toPx())
                lineTo(needleBaseLeft.x, needleBaseLeft.y)
                close()
              }
              drawPath(
                path = arrowPath,
                color = secondaryColor,
              )

              drawLine(
                color = primaryColor.copy(alpha = 0.55f),
                start = center,
                end = tailTip,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
              )

              // Stylized Kaaba marker at the tip
              drawCircle(
                color = Color(0xFF1A1A1A),
                radius = 11.dp.toPx(),
                center = Offset(center.x, center.y - radius + 20.dp.toPx()),
              )
              drawCircle(
                color = secondaryColor,
                radius = 11.dp.toPx(),
                center = Offset(center.x, center.y - radius + 20.dp.toPx()),
                style = Stroke(width = 2.5.dp.toPx()),
              )
            }
          }

          // Center pivot
          drawCircle(
            color = primaryColor,
            radius = 9.dp.toPx(),
            center = center,
          )
          drawCircle(
            color = Color.White,
            radius = 4.dp.toPx(),
            center = center,
          )
        }
      }

      // Details cards
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
              Text("زاوية القبلة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              text = "${qiblaBearing.roundToInt()}° شرق الشمال",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
        }

        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              Text("المسافة إلى مكة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              text = "${uiState.schedule.distanceToMakkahKm} كم",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
