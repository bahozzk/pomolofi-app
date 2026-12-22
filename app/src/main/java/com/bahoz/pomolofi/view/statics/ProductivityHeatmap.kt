package com.bahoz.pomolofi.view.statics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.DaySession
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun ProductivityHeatmap(
    sessions: List<DaySession>,
    accentColor: Color,
    isPremium: Boolean
) {
    val monthCount = 3
    val sessionsMap = sessions.associateBy { it.date }
    val today = LocalDate.now()
    
    val locale = LocalConfiguration.current.locales[0]
    
    // Get the last 3 months including the current one
    val months = (monthCount - 1 downTo 0).map { today.minusMonths(it.toLong()).withDayOfMonth(1) }
    
    val squareSize = 14.5.dp
    val spacing = 2.dp
    val monthGap = 16.dp
    
    val isDark = !MaterialTheme.colorScheme.surface.let { it.red > 0.5f && it.green > 0.5f && it.blue > 0.5f }
    val emptyColor = if (isDark) Color(0xFF2D333B) else Color(0xFFEBEDF0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.productivity_heatmap),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // 1. Day Labels (Mon-Sun) - Localized
            Column(modifier = Modifier.padding(top = 22.dp)) {
                val dayLabels = (1..7).map { 
                    DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, locale)
                }
                dayLabels.forEach { day ->
                    Box(
                        modifier = Modifier.height((squareSize.value + spacing.value).dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = day,
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }

            // 2. Monthly Grids
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(monthGap)
            ) {
                months.forEach { monthDate ->
                    MonthGrid(
                        monthDate = monthDate,
                        sessionsMap = sessionsMap,
                        squareSize = squareSize,
                        spacing = spacing,
                        accentColor = accentColor,
                        emptyColor = emptyColor,
                        locale = locale
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Legend (unchanged)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.heatmap_less), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.width(4.dp))
            listOf(0.0f, 0.2f, 0.4f, 0.7f, 1.0f).forEach { a ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (a == 0.0f) emptyColor else accentColor.copy(alpha = a))
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(stringResource(R.string.heatmap_more), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
        }

        if (!isPremium) {
            TextButton(
                onClick = { /* Navigate to subscription handled in StatsPage */ },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(stringResource(R.string.unlock_full_analytics), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun MonthGrid(
    monthDate: LocalDate,
    sessionsMap: Map<String, DaySession>,
    squareSize: androidx.compose.ui.unit.Dp,
    spacing: androidx.compose.ui.unit.Dp,
    accentColor: Color,
    emptyColor: Color,
    locale: java.util.Locale
) {
    val firstDayOfMonth = monthDate
    val lastDayOfMonth = monthDate.withDayOfMonth(monthDate.lengthOfMonth())
    
    // Determine how many columns (weeks) we need for this month
    // We start from Monday of the week containing the 1st
    val startGridDate = firstDayOfMonth.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val endGridDate = lastDayOfMonth.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    val weeks = java.time.temporal.ChronoUnit.WEEKS.between(startGridDate, endGridDate.plusDays(1)).toInt()

    Column {
        // Month Label - Localized
        Text(
            text = monthDate.format(DateTimeFormatter.ofPattern("MMM", locale)),
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        Canvas(
            modifier = Modifier.size(
                width = (weeks * (squareSize.value + spacing.value)).dp,
                height = (7 * (squareSize.value + spacing.value)).dp
            )
        ) {
            val sizePx = squareSize.toPx()
            val spacingPx = spacing.toPx()

            for (w in 0 until weeks) {
                for (d in 0 until 7) {
                    val date = startGridDate.plusWeeks(w.toLong()).plusDays(d.toLong())
                    
                    // Only draw if within the same month
                    if (date.monthValue == monthDate.monthValue) {
                        val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val session = sessionsMap[dateStr]
                        
                        val x = w * (sizePx + spacingPx)
                        val y = d * (sizePx + spacingPx)
                        
                        val minutes = session?.focusMinutes ?: 0
                        val alpha = when {
                            minutes == 0 -> 1.0f
                            minutes < 30 -> 0.2f
                            minutes < 60 -> 0.4f
                            minutes < 120 -> 0.7f
                            else -> 1.0f
                        }
                        
                        drawRoundRect(
                            color = if (minutes > 0) accentColor.copy(alpha = alpha) 
                                    else emptyColor,
                            topLeft = Offset(x, y),
                            size = Size(sizePx, sizePx),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}
