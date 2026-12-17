package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AdhanSoundOption
import com.example.domain.AsrMadhhab
import com.example.domain.CalculationMethod
import com.example.domain.PrayerType
import com.example.notifications.AdhanAlarmScheduler
import com.example.notifications.AdhanNotificationHelper
import com.example.ui.PrayerUiState

@Composable
fun SettingsScreen(
  uiState: PrayerUiState,
  onSelectMethod: (CalculationMethod) -> Unit,
  onSelectMadhhab: (AsrMadhhab) -> Unit,
  onSelectSound: (AdhanSoundOption) -> Unit,
  onToggleMasterNotifications: (Boolean) -> Unit,
  onTogglePrayerNotification: (PrayerType, Boolean) -> Unit,
  onHijriAdjustment: (Int) -> Unit,
  onThemeModeChange: (String) -> Unit,
  onPreviewSound: (AdhanSoundOption) -> Unit,
  onStopSound: () -> Unit,
  onTestAdhan: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var methodMenuExpanded by remember { mutableStateOf(false) }

  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) onToggleMasterNotifications(true)
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "إعدادات الأذان والحساب",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      // 1. Adhan & Notifications Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text("تفعيل تنبيهات الأذان", style = MaterialTheme.typography.titleMedium)
                  Text(
                    "إطلاق الأذان والإشعار تلقائياً عند دخول الوقت",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.settings.notificationsEnabled,
                onCheckedChange = { checked ->
                  if (checked && !AdhanNotificationHelper.hasNotificationPermission(context) &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                  ) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    onToggleMasterNotifications(checked)
                  }
                },
                modifier = Modifier.testTag("master_notifications_switch"),
              )
            }

            HorizontalDivider()

            Text(
              text = "صوت الأذان",
              style = MaterialTheme.typography.titleMedium,
            )

            AdhanSoundOption.entries.forEach { option ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onSelectSound(option) }
                  .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  RadioButton(
                    selected = uiState.settings.adhanSound == option,
                    onClick = { onSelectSound(option) },
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(option.arabicName, style = MaterialTheme.typography.bodyLarge)
                }
                if (option != AdhanSoundOption.SILENT) {
                  IconButton(
                    onClick = {
                      if (uiState.isAdhanPlaying) onStopSound() else onPreviewSound(option)
                    },
                    modifier = Modifier.testTag("preview_sound_${option.id}"),
                  ) {
                    Icon(
                      imageVector = if (uiState.isAdhanPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                      contentDescription = "معاينة ${option.arabicName}",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onTestAdhan,
                modifier = Modifier
                  .weight(1f)
                  .testTag("settings_test_adhan_button"),
              ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("اختبار الأذان والإشعار")
              }

              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AdhanAlarmScheduler.canScheduleExactAlarms(context)) {
                FilledTonalButton(
                  onClick = {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                  },
                ) {
                  Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("إذن الدقة")
                }
              }
            }

            HorizontalDivider()

            Text("الصلوات المفعّلة للتنبيه", style = MaterialTheme.typography.titleMedium)
            PrayerType.entries.forEach { prayer ->
              val checked = prayer in uiState.settings.enabledPrayers
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onTogglePrayerNotification(prayer, !checked) }
                  .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(prayer.arabicName, style = MaterialTheme.typography.bodyLarge)
                Switch(
                  checked = checked,
                  onCheckedChange = { onTogglePrayerNotification(prayer, it) },
                )
              }
            }
          }
        }
      }

      // 2. Calculation Method & Madhhab Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text("طريقة الحساب الفلكي", style = MaterialTheme.typography.titleMedium)

            Box(modifier = Modifier.fillMaxWidth()) {
              FilledTonalButton(
                onClick = { methodMenuExpanded = true },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("calculation_method_button"),
              ) {
                Text(uiState.settings.calculationMethod.arabicName)
              }
              DropdownMenu(
                expanded = methodMenuExpanded,
                onDismissRequest = { methodMenuExpanded = false },
              ) {
                CalculationMethod.entries.forEach { method ->
                  DropdownMenuItem(
                    text = { Text(method.arabicName) },
                    onClick = {
                      onSelectMethod(method)
                      methodMenuExpanded = false
                    },
                  )
                }
              }
            }

            HorizontalDivider()

            Text("مذهب حساب وقت العصر", style = MaterialTheme.typography.titleMedium)
            AsrMadhhab.entries.forEach { madhhab ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onSelectMadhhab(madhhab) },
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(
                  selected = uiState.settings.asrMadhhab == madhhab,
                  onClick = { onSelectMadhhab(madhhab) },
                )
                Text(madhhab.arabicName, style = MaterialTheme.typography.bodyLarge)
              }
            }

            HorizontalDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("تعديل التاريخ الهجري", style = MaterialTheme.typography.titleMedium)
                Text(
                  uiState.schedule.hijriDateText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                  onClick = { onHijriAdjustment(uiState.settings.hijriAdjustmentDays - 1) },
                  enabled = uiState.settings.hijriAdjustmentDays > -2,
                ) {
                  Text("-")
                }
                Text(
                  text = "${uiState.settings.hijriAdjustmentDays}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  modifier = Modifier.padding(horizontal = 12.dp),
                )
                FilledTonalButton(
                  onClick = { onHijriAdjustment(uiState.settings.hijriAdjustmentDays + 1) },
                  enabled = uiState.settings.hijriAdjustmentDays < 2,
                ) {
                  Text("+")
                }
              }
            }
          }
        }
      }

      // 3. Theme Mode Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("مظهر التطبيق", style = MaterialTheme.typography.titleMedium)
            val options = listOf("system" to "تلقائي", "light" to "فاتح", "dark" to "داكن")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              options.forEachIndexed { idx, (key, label) ->
                SegmentedButton(
                  selected = uiState.settings.themeMode == key,
                  onClick = { onThemeModeChange(key) },
                  shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                ) {
                  Text(label)
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(8.dp)) }
    }
  }
}
