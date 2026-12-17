package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CityPreset
import com.example.domain.CityPresets
import com.example.domain.PrayerTimeEntry
import com.example.domain.PrayerType
import com.example.location.LocationHelper
import com.example.notifications.AdhanAlarmScheduler
import com.example.notifications.AdhanNotificationHelper
import com.example.ui.PrayerUiState
import com.example.ui.theme.HeroDeepEmerald
import com.example.ui.theme.HeroGoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
  uiState: PrayerUiState,
  onDetectLocation: () -> Unit,
  onSelectCity: (CityPreset) -> Unit,
  onTogglePrayerAlert: (PrayerType, Boolean) -> Unit,
  onStopAdhan: () -> Unit,
  onTestAdhan: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showCitySheet by remember { mutableStateOf(false) }

  var hasNotificationPermission by remember {
    mutableStateOf(AdhanNotificationHelper.hasNotificationPermission(context))
  }
  val canScheduleExact = remember(uiState.settings) {
    AdhanAlarmScheduler.canScheduleExactAlarms(context)
  }

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      onDetectLocation()
    }
  }

  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted
  }

  val animatedProgress by animateFloatAsState(
    targetValue = uiState.countdownProgress,
    animationSpec = tween(durationMillis = 450),
    label = "prayer_progress",
  )

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Hero Banner Card with Mosque Architecture Art & Countdown
      item {
        HeroCountdownCard(
          uiState = uiState,
          progress = animatedProgress,
          onOpenCityPicker = { showCitySheet = true },
          onQuickGps = {
            if (LocationHelper.hasCoarseLocationPermission(context)) {
              onDetectLocation()
            } else {
              locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
          },
          onStopAdhan = onStopAdhan,
        )
      }

      // Permission reminders (non-blocking)
      if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        item {
          PermissionAlertBanner(
            title = "تفعيل إشعارات الأذان",
            subtitle = "اسمح بالإشعارات ليصلك تنبيه الأذان تلقائياً عند دخول وقت كل صلاة.",
            buttonLabel = "السماح بالإشعارات",
            testTag = "grant_notification_button",
            onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
          )
        }
      } else if (!canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && uiState.settings.notificationsEnabled) {
        item {
          PermissionAlertBanner(
            title = "دقة تنبيهات الأذان",
            subtitle = "قم بتفعيل إذن التنبيهات الدقيقة لضمان رفع الأذان في الثانية المحددة.",
            buttonLabel = "فتح الإعدادات",
            testTag = "grant_exact_alarm_button",
            onClick = {
              val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
              context.startActivity(intent)
            },
          )
        }
      }

      // Section Header + Test Adhan Pill
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "مواقيت اليوم",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = uiState.settings.calculationMethod.arabicName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          FilledTonalButton(
            onClick = onTestAdhan,
            modifier = Modifier.testTag("test_adhan_button"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("تجربة الأذان", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // Daily Prayers List
      items(
        items = uiState.schedule.prayers,
        key = { it.type.key },
      ) { entry ->
        val isAlertOn = uiState.settings.notificationsEnabled &&
          entry.type in uiState.settings.enabledPrayers

        PrayerRowCard(
          entry = entry,
          isAlertEnabled = isAlertOn,
          onToggleAlert = {
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onTogglePrayerAlert(entry.type, !isAlertOn)
          },
        )
      }

      // Night Benchmarks (Midnight & Last Third)
      item {
        NightBenchmarksRow(
          midnightText = uiState.schedule.midnightText,
          lastThirdText = uiState.schedule.lastThirdNightText,
        )
      }

      item { Spacer(modifier = Modifier.height(8.dp)) }
    }
  }

  if (showCitySheet) {
    CityPickerBottomSheet(
      selectedLocationName = uiState.settings.locationName,
      isDetectingLocation = uiState.isDetectingLocation,
      onDetectGps = {
        if (LocationHelper.hasCoarseLocationPermission(context)) {
          onDetectLocation()
          showCitySheet = false
        } else {
          locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
      },
      onSelectCity = { city ->
        onSelectCity(city)
        showCitySheet = false
      },
      onDismiss = { showCitySheet = false },
    )
  }
}

@Composable
private fun HeroCountdownCard(
  uiState: PrayerUiState,
  progress: Float,
  onOpenCityPicker: () -> Unit,
  onQuickGps: () -> Unit,
  onStopAdhan: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.extraLarge,
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_prayer_banner),
        contentDescription = "خلفية مسجد إسلامية",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                HeroDeepEmerald.copy(alpha = 0.78f),
                HeroDeepEmerald.copy(alpha = 0.90f),
              )
            )
          ),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Top row: Location pill + GPS icon
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = onOpenCityPicker,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, HeroGoldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("location_selector_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "اختيار المدينة",
                tint = HeroGoldAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = uiState.schedule.locationName,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Surface(
            onClick = onQuickGps,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.14f),
            modifier = Modifier.testTag("detect_gps_button"),
          ) {
            Box(
              modifier = Modifier.size(48.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (uiState.isDetectingLocation) {
                CircularProgressIndicator(
                  color = HeroGoldAccent,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.MyLocation,
                  contentDescription = "تحديد موقعي",
                  tint = Color.White,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }

        // Hijri & Gregorian dates
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          if (uiState.schedule.hijriDateText.isNotEmpty()) {
            Text(
              text = uiState.schedule.hijriDateText,
              style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
              color = HeroGoldAccent,
            )
          }
          Text(
            text = uiState.schedule.gregorianDateText,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
          )
        }

        // Next prayer countdown center block
        val nextPrayer = uiState.schedule.nextPrayer
        Surface(
          shape = MaterialTheme.shapes.large,
          color = Color.Black.copy(alpha = 0.28f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "الصلاة القادمة",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.78f),
                )
                Text(
                  text = nextPrayer?.type?.arabicName ?: "",
                  style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                  color = Color.White,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = uiState.countdownText,
                  style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 30.sp,
                    letterSpacing = 1.sp,
                  ),
                  color = HeroGoldAccent,
                )
                Text(
                  text = "الأذان الساعة ${nextPrayer?.formattedTime ?: "--:--"}",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
            }

            LinearProgressIndicator(
              progress = { progress },
              color = HeroGoldAccent,
              trackColor = Color.White.copy(alpha = 0.18f),
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            )
          }
        }

        AnimatedVisibility(visible = uiState.isAdhanPlaying) {
          Button(
            onClick = onStopAdhan,
            colors = ButtonDefaults.buttonColors(
              containerColor = HeroGoldAccent,
              contentColor = HeroDeepEmerald,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("stop_adhan_button"),
          ) {
            Icon(Icons.Filled.StopCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("إيقاف صوت الأذان", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun PrayerRowCard(
  entry: PrayerTimeEntry,
  isAlertEnabled: Boolean,
  onToggleAlert: () -> Unit,
) {
  val isNext = entry.isNext
  val containerColor = when {
    isNext -> MaterialTheme.colorScheme.primaryContainer
    else -> MaterialTheme.colorScheme.surfaceContainerLowest
  }
  val border = if (isNext) {
    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  }
  val contentAlpha = if (entry.isPassed && !isNext) 0.65f else 1f

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = border,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (isNext) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = iconForPrayer(entry.type),
              contentDescription = entry.type.arabicName,
              tint = if (isNext) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.primary
              },
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = entry.type.arabicName,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
            )
            if (isNext) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
              ) {
                Text(
                  text = "التالية",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
          if (!entry.type.isObligatory) {
            Text(
              text = "وقت الشروق",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = entry.formattedTime,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
          ),
          color = if (isNext) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
          },
        )
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(
          onClick = onToggleAlert,
          modifier = Modifier.testTag("prayer_alert_toggle_${entry.type.key}"),
        ) {
          Icon(
            imageVector = if (isAlertEnabled) {
              Icons.Filled.NotificationsActive
            } else {
              Icons.Outlined.NotificationsOff
            },
            contentDescription = if (isAlertEnabled) {
              "إيقاف تنبيه ${entry.type.arabicName}"
            } else {
              "تفعيل تنبيه ${entry.type.arabicName}"
            },
            tint = if (isAlertEnabled) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            },
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun NightBenchmarksRow(
  midnightText: String,
  lastThirdText: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Card(
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.weight(1f),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Bedtime,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(22.dp),
        )
        Column {
          Text(
            text = "منتصف الليل",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = midnightText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Card(
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.weight(1f),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.NightsStay,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Column {
          Text(
            text = "الثلث الأخير",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = lastThirdText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun PermissionAlertBanner(
  title: String,
  subtitle: String,
  buttonLabel: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      TextButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
      ) {
        Text(buttonLabel, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityPickerBottomSheet(
  selectedLocationName: String,
  isDetectingLocation: Boolean,
  onDetectGps: () -> Unit,
  onSelectCity: (CityPreset) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  val filtered = remember(query) {
    if (query.isBlank()) {
      CityPresets.all
    } else {
      CityPresets.all.filter {
        it.arabicName.contains(query, ignoreCase = true) ||
          it.countryArabic.contains(query, ignoreCase = true)
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "اختيار الموقع والمدينة",
        style = MaterialTheme.typography.titleLarge,
      )

      Button(
        onClick = onDetectGps,
        enabled = !isDetectingLocation,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sheet_detect_gps_button"),
      ) {
        if (isDetectingLocation) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
        } else {
          Icon(Icons.Filled.MyLocation, contentDescription = null)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text("تحديد موقعي تلقائياً عبر GPS")
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("ابحث عن مدينة أو دولة...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("city_search_input"),
      )

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(320.dp),
      ) {
        items(filtered, key = { it.id }) { city ->
          val isSelected = city.arabicName == selectedLocationName
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectCity(city) }
              .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = city.arabicName,
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = city.countryArabic,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = city.defaultMethod.arabicName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.widthIn(max = 160.dp),
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
      }
    }
  }
}

private fun iconForPrayer(type: PrayerType): ImageVector = when (type) {
  PrayerType.FAJR -> Icons.Filled.WbTwilight
  PrayerType.SUNRISE -> Icons.Filled.WbSunny
  PrayerType.DHUHR -> Icons.Filled.WbSunny
  PrayerType.ASR -> Icons.Filled.WbSunny
  PrayerType.MAGHRIB -> Icons.Filled.WbTwilight
  PrayerType.ISHA -> Icons.Filled.NightsStay
}
