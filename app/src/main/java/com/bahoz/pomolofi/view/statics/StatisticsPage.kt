package com.bahoz.pomolofi.view.statics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.DaySession
import com.bahoz.pomolofi.ui.theme.*
import com.bahoz.pomolofi.viewmodel.HomeViewModel
import com.bahoz.pomolofi.viewmodel.StatisticsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun StatisticsPage(
    viewModel: HomeViewModel,
    statsViewModel: StatisticsViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val stats by viewModel.statsData.collectAsState()
    val tagDistribution by statsViewModel.tagDistribution.collectAsState()
    val isLoading by viewModel.statsLoading.collectAsState()
    val isAdFree by viewModel.isAdFree.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadStats()
        statsViewModel.loadStats()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Custom Modern Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White
                )
            }
            
            Text(
                text = stringResource(R.string.stats_title).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = Color.White,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.size(48.dp)) // For balance
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (stats != null) {
            val data = stats!!
            val isPremium by viewModel.isPremium.collectAsState()

            StreakHeroCard(
                streak = data.currentStreak, 
                todayMinutes = data.todayFocusMinutes
            )

            Spacer(modifier = Modifier.height(32.dp))

            ProductivityHeatmap(
                sessions = data.last30Days,
                accentColor = MaterialTheme.colorScheme.primary,
                isPremium = isPremium
            )

            Spacer(modifier = Modifier.height(24.dp))

            TagDistributionChart(
                tags = tagDistribution
            )

            if (!isAdFree) {
                Spacer(modifier = Modifier.height(24.dp))
                com.bahoz.pomolofi.monetization.NativeAdViewWrapper(
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                QuickStatCard(
                    label = stringResource(R.string.stats_total_work),
                    value = if (data.totalFocusMinutes >= 60) {
                        "${data.totalFocusMinutes / 60}h ${data.totalFocusMinutes % 60}m"
                    } else {
                        "${data.totalFocusMinutes}m"
                    },
                    icon = "⭐",
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    label = stringResource(R.string.stats_sessions),
                    value = data.totalSessions.toString(),
                    icon = "🎯",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            QuickStatCard(
                label = stringResource(R.string.stats_avg_session_title),
                value = "${data.averageSessionDuration}m",
                icon = "⏱️",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            )
            
            if (isPremium) {
                Spacer(modifier = Modifier.height(32.dp))
                val context = androidx.compose.ui.platform.LocalContext.current
                OutlinedButton(
                    onClick = { viewModel.exportStatsToCsv(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Text(stringResource(R.string.export_data_csv), color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(32.dp).navigationBarsPadding())
        }
    }
}

