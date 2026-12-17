package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AdhkarRepository
import com.example.domain.DhikrCategory
import com.example.domain.DhikrItem
import com.example.ui.PrayerUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.HeroDeepEmerald
import com.example.ui.theme.HeroGoldAccent

@Composable
fun AdhkarScreen(
  uiState: PrayerUiState,
  onIncrementTasbih: (Int) -> Unit,
  onResetTasbih: () -> Unit,
  onSelectTasbihPhrase: (Int) -> Unit,
  onIncrementDhikr: (DhikrItem) -> Unit,
  onResetDhikr: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  var selectedCategory by remember { mutableStateOf(DhikrCategory.MORNING) }
  val filteredItems = remember(selectedCategory) {
    AdhkarRepository.items.filter { it.category == selectedCategory }
  }

  val phraseIndex = uiState.settings.tasbihPhraseIndex.coerceIn(0, AdhkarRepository.tasbihPhrases.lastIndex)
  val (phraseText, phraseTarget) = AdhkarRepository.tasbihPhrases[phraseIndex]
  val currentCount = uiState.settings.tasbihCount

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
      // Digital Tasbih Card with Decorative Banner
      item {
        Card(
          shape = MaterialTheme.shapes.extraLarge,
          elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_adhkar_banner),
              contentDescription = "زخرفة إسلامية",
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      HeroDeepEmerald.copy(alpha = 0.85f),
                      HeroDeepEmerald.copy(alpha = 0.94f),
                    )
                  )
                ),
            )

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "المسبحة الإلكترونية",
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
                IconButton(
                  onClick = onResetTasbih,
                  modifier = Modifier.testTag("tasbih_reset_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "تصفير العداد",
                    tint = HeroGoldAccent,
                  )
                }
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(AdhkarRepository.tasbihPhrases) { idx, (label, _) ->
                  FilterChip(
                    selected = idx == phraseIndex,
                    onClick = { onSelectTasbihPhrase(idx) },
                    label = {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                      )
                    },
                  )
                }
              }

              Text(
                text = phraseText,
                fontFamily = AmiriFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = HeroGoldAccent,
                textAlign = TextAlign.Center,
              )

              // Interactive Tasbih Tap Circle
              val progress = (currentCount.toFloat() / phraseTarget.toFloat()).coerceIn(0f, 1f)
              Surface(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onIncrementTasbih(phraseTarget)
                },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.25f),
                modifier = Modifier
                  .size(152.dp)
                  .testTag("tasbih_tap_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    drawArc(
                      color = Color.White.copy(alpha = 0.2f),
                      startAngle = -90f,
                      sweepAngle = 360f,
                      useCenter = false,
                      style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                      color = HeroGoldAccent,
                      startAngle = -90f,
                      sweepAngle = 360f * progress,
                      useCenter = false,
                      style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = "$currentCount",
                      style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                      color = Color.White,
                    )
                    Text(
                      text = "من $phraseTarget",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White.copy(alpha = 0.78f),
                    )
                  }
                }
              }

              Text(
                text = "المجموع الكلي: ${uiState.settings.tasbihTotal} تسبيحة",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f),
              )
            }
          }
        }
      }

      // Adhkar Category Filter Chips
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(DhikrCategory.entries) { category ->
            FilterChip(
              selected = category == selectedCategory,
              onClick = { selectedCategory = category },
              label = { Text(category.arabicTitle) },
              modifier = Modifier.testTag("adhkar_tab_${category.id}"),
            )
          }
        }
      }

      // Adhkar Items
      items(filteredItems, key = { it.id }) { item ->
        val count = uiState.dhikrCounts[item.id] ?: 0
        val completed = count >= item.targetCount

        Card(
          onClick = {
            if (!completed) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onIncrementDhikr(item)
            }
          },
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(
            containerColor = if (completed) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
              MaterialTheme.colorScheme.surfaceContainerLowest
            },
          ),
          border = BorderStroke(
            1.dp,
            if (completed) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            },
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${item.id}"),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = item.text,
              fontFamily = AmiriFontFamily,
              fontSize = 21.sp,
              lineHeight = 34.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.reference,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )

              Row(verticalAlignment = Alignment.CenterVertically) {
                if (count > 0) {
                  IconButton(onClick = { onResetDhikr(item.id) }) {
                    Icon(
                      imageVector = Icons.Filled.Refresh,
                      contentDescription = "إعادة العد",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Surface(
                  shape = CircleShape,
                  color = if (completed) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.secondaryContainer
                  },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (completed) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                      text = "$count / ${item.targetCount}",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (completed) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                      },
                    )
                  }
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
