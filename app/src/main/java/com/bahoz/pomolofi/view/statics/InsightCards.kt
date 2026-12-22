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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.StatsData
import com.bahoz.pomolofi.ui.theme.*

@Composable
fun SmartInsightsGrid(data: StatsData) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.stats_smart_insights).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = TextTertiary,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ComparisonInsightCard(
                title = stringResource(R.string.stats_this_week_title),
                value = "${data.weeklyFocusMinutes}m",
                comparison = data.weeklyFocusMinutes - data.lastWeeklyFocusMinutes,
                modifier = Modifier.weight(1f)
            )
            ComparisonInsightCard(
                title = stringResource(R.string.stats_average_title),
                value = "${data.averageSessionDuration}m",
                subtitle = stringResource(R.string.stats_per_session),
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        DistributionCard(distribution = data.focusDistribution)
    }
}

@Composable
private fun ComparisonInsightCard(
    title: String,
    value: String,
    comparison: Int? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(SurfaceElevated, RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            if (comparison != null) {
                val color = if (comparison >= 0) Color(0xFFD4FF2B) else Color(0xFFFF4B4B)
                val prefix = if (comparison >= 0) "+" else ""
                Text(
                    text = stringResource(R.string.stats_vs_last_week, prefix, Math.abs(comparison)),
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DistributionCard(distribution: Map<String, Int>) {
    val total = distribution.values.sum().coerceAtLeast(1)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated, RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Text(text = stringResource(R.string.stats_focus_distribution), style = MaterialTheme.typography.labelSmall, color = TextTertiary, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
            ) {
                val morningWidth = (distribution["Morning"]?.toFloat() ?: 0f) / total
                val afternoonWidth = (distribution["Afternoon"]?.toFloat() ?: 0f) / total
                val eveningWidth = (distribution["Evening"]?.toFloat() ?: 0f) / total
                
                if (morningWidth > 0) {
                    Box(modifier = Modifier.fillMaxHeight().weight(morningWidth.coerceAtLeast(0.01f)).background(Color(0xFFFFD166), RoundedCornerShape(4.dp)))
                }
                if (afternoonWidth > 0) {
                    Box(modifier = Modifier.fillMaxHeight().weight(afternoonWidth.coerceAtLeast(0.01f)).background(Color(0xFF06D6A0), RoundedCornerShape(4.dp)))
                }
                if (eveningWidth > 0) {
                    Box(modifier = Modifier.fillMaxHeight().weight(eveningWidth.coerceAtLeast(0.01f)).background(Color(0xFF118AB2), RoundedCornerShape(4.dp)))
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DistributionLabel(stringResource(R.string.time_morning), Color(0xFFFFD166))
                DistributionLabel(stringResource(R.string.time_afternoon), Color(0xFF06D6A0))
                DistributionLabel(stringResource(R.string.time_evening), Color(0xFF118AB2))
            }
        }
    }
}

@Composable
private fun DistributionLabel(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, RoundedCornerShape(2.dp)))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
    }
}

@Composable
fun QuickStatCard(
    label: String,
    value: String,
    icon: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(SurfaceElevated, RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Text(text = icon, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                letterSpacing = 1.sp
            )
        }
    }
}
