package com.bahoz.pomolofi.view.statics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.DaySession
import com.bahoz.pomolofi.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.*

@Composable
fun WeeklyBarChart(sessions: List<DaySession>) {
    val primary = MaterialTheme.colorScheme.primary
    val sessionMap = sessions.associateBy { it.date }
    val today = LocalDate.now()

    val last7Days = (6 downTo 0).map { i ->
        val date = today.minusDays(i.toLong())
        val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val minutes = sessionMap[dateStr]?.focusMinutes ?: 0
        Pair(date, minutes)
    }

    val maxMinutes = last7Days.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.stats_this_week).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = TextTertiary,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceElevated, RoundedCornerShape(32.dp))
                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(32.dp))
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                last7Days.forEach { (date, minutes) ->
                    val barHeightFraction = (minutes.toFloat() / maxMinutes.toFloat())
                    val isToday = date == today
                    
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        if (minutes > 0) {
                            Text(
                                text = "${minutes}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (isToday) primary else TextSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .fillMaxHeight(barHeightFraction.coerceAtLeast(0.02f))
                                .background(
                                    if (isToday) primary else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                                )
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(1),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) primary else TextTertiary
                        )
                    }
                }
            }
        }
    }
}
