package com.bahoz.pomolofi.view.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.ui.components.ZenButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionPage(
    isPremium: Boolean = false,
    isAdFree: Boolean = false,
    userEmail: String? = null,
    onNavigateBack: () -> Unit,
    onRestorePurchases: () -> Unit = {},
) {
    var selectedTab by remember { mutableIntStateOf(if (isAdFree && !isPremium) 1 else 0) }
    var premiumPlanYearly by remember { mutableStateOf(true) }

    val normalizedEmail = userEmail?.lowercase() ?: ""
    val isMockPremium = normalizedEmail == "premium@pomolofi.com"
    val isMockAdFree = normalizedEmail == "adfree@pomolofi.com"

    val effectivePremium = isPremium || isMockPremium
    val effectiveAdFree = isAdFree || isMockAdFree

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.subscription_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (effectivePremium) {
                ActiveStatusCard(
                    title = stringResource(R.string.subscription_status_premium),
                    subtitle = "Renewal: 20 June 2026",
                    isPremium = true,
                    features = listOf("All Sounds Unlocked", "OLED Pure Black Theme", "No Ads", "Exclusive Lo-Fi Tracks")
                )
            } else if (effectiveAdFree) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActiveStatusCard(
                        title = stringResource(R.string.subscription_status_adfree),
                        subtitle = "Active • €29.99/Year",
                        isPremium = false,
                        features = listOf("No Video Ads", "No Interstitial Ads")
                    )
                    
                    Text(
                        text = "Upgrade to Premium".uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    
                    PaywallCard(
                        title = stringResource(R.string.subscription_premium_heading),
                        features = listOf(
                            stringResource(R.string.subscription_premium_feature_1),
                            stringResource(R.string.subscription_premium_feature_2),
                            stringResource(R.string.subscription_premium_feature_3),
                            stringResource(R.string.subscription_premium_feature_4)
                        ),
                        price = "€20.00 / month",
                        discountText = "Special Upgrade Discount applied",
                        buttonText = stringResource(R.string.subscription_unlock_everything),
                        isPremium = true,
                        yearly = false
                    )
                }
            } else {
                // Free User State with minimalist tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        stringResource(R.string.subscription_tab_remove_ads),
                        stringResource(R.string.subscription_tab_premium)
                    )
                    tabs.forEachIndexed { index, label ->
                        val active = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable { selectedTab = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 1.sp
                                ),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    PaywallCard(
                        title = stringResource(R.string.subscription_remove_ads_heading),
                        features = listOf(
                            stringResource(R.string.subscription_remove_ads_feature_1),
                            stringResource(R.string.subscription_remove_ads_feature_2)
                        ),
                        price = "€9.99 / year",
                        buttonText = stringResource(R.string.subscription_subscribe),
                        isPremium = false
                    )
                } else {
                    PaywallCard(
                        title = stringResource(R.string.subscription_premium_heading),
                        features = listOf(
                            stringResource(R.string.subscription_premium_feature_1),
                            stringResource(R.string.subscription_premium_feature_2),
                            stringResource(R.string.subscription_premium_feature_3),
                            stringResource(R.string.subscription_premium_feature_4)
                        ),
                        price = if (premiumPlanYearly) "€29.99 / year" else "€4.99 / month",
                        buttonText = stringResource(R.string.subscription_unlock_everything),
                        isPremium = true,
                        yearly = premiumPlanYearly,
                        onYearlyToggle = { premiumPlanYearly = it }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            OutlinedButton(
                onClick = onRestorePurchases,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Text(stringResource(R.string.restore_purchases).uppercase(), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun ActiveStatusCard(title: String, subtitle: String, isPremium: Boolean, features: List<String>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isPremium) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) 
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), 
                RoundedCornerShape(24.dp)
            )
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                    Text(
                        text = stringResource(R.string.subscription_active).uppercase(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            features.forEach { feature ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = feature, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun PaywallCard(
    title: String,
    features: List<String>,
    price: String,
    buttonText: String,
    isPremium: Boolean,
    yearly: Boolean = true,
    discountText: String? = null,
    onYearlyToggle: (Boolean) -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f), RoundedCornerShape(26.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(26.dp))
            .padding(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                features.forEach { feature ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = feature, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (isPremium) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(stringResource(R.string.subscription_monthly), stringResource(R.string.subscription_yearly)).forEachIndexed { index, label ->
                        val active = (index == 0 && !yearly) || (index == 1 && yearly)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable { onYearlyToggle(index == 1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = label, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Column {
                if (discountText != null) {
                    Text(text = discountText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(text = price, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            }

            ZenButton(text = buttonText, onClick = { }, modifier = Modifier.fillMaxWidth())
        }
    }
}
