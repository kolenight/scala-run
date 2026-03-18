package com.scalarun.app.presentation.screens.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.scalarun.app.R
import com.scalarun.app.domain.model.Run
import com.scalarun.app.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStartRun: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSocial: () -> Unit,
    onNavigateToAchievements: () -> Unit,
    onNavigateToGhostMode: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToFriends: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    val pullToRefreshState = rememberPullToRefreshState()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.hello, 
                                uiState.userName.takeIf { it.isNotEmpty() } ?: stringResource(R.string.default_user_name)
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.motivationText.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.avatarUrl.isNullOrBlank()) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = stringResource(R.string.profile),
                                    modifier = Modifier.size(22.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                AsyncImage(
                                    model = uiState.avatarUrl,
                                    contentDescription = stringResource(R.string.profile),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onStartRun,
                containerColor = Primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.PlayArrow, stringResource(R.string.start_run)) },
                text = { Text(stringResource(R.string.start_run), fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }
                
                // Stats Cards
                item {
                    StatsSection(
                        weeklyDistance = uiState.weeklyDistanceKm,
                        monthlyDistance = uiState.monthlyDistanceKm,
                        totalRuns = uiState.totalRuns
                    )
                }
                
                // Quick Actions
                item {
                    QuickActionsRow(
                        onNavigateToStats = onNavigateToStats,
                        onNavigateToHistory = onNavigateToHistory,
                        onSocialClick = onNavigateToSocial,
                        onAchievementsClick = onNavigateToAchievements,
                        onGhostClick = onNavigateToGhostMode,
                        onFriendsClick = onNavigateToFriends,
                        pendingFriendsCount = uiState.pendingRequestsCount,
                        pendingMeetingsCount = uiState.pendingMeetingsCount
                    )
                }
                
                // Recent Runs
                item {
                    Text(
                        text = stringResource(R.string.recent_runs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                if (uiState.recentRuns.isEmpty()) {
                    item {
                        EmptyRunsCard()
                    }
                } else {
                    items(uiState.recentRuns) { run ->
                        RunCard(run = run)
                    }
                }
                
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun StatsSection(
    weeklyDistance: Double,
    monthlyDistance: Double,
    totalRuns: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.your_stats),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(
                    value = "%.2f".format(java.util.Locale.US, weeklyDistance),
                    label = stringResource(R.string.km_weekly),
                    color = Primary
                )
                StatItem(
                    value = "%.2f".format(java.util.Locale.US, monthlyDistance),
                    label = stringResource(R.string.km_monthly),
                    color = Secondary
                )
                StatItem(
                    value = "$totalRuns",
                    label = stringResource(R.string.runs_count),
                    color = Tertiary
                )
            }
        }
    }
}

@Composable
private fun StatItem(
    value: String,
    label: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickActionsRow(
    onNavigateToStats: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onSocialClick: () -> Unit,
    onAchievementsClick: () -> Unit,
    onGhostClick: () -> Unit,
    onFriendsClick: () -> Unit,
    pendingFriendsCount: Int = 0,
    pendingMeetingsCount: Int = 0
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.BarChart,
                label = stringResource(R.string.stats_short),
                color = Secondary,
                onClick = onNavigateToStats
            )
            QuickActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.History,
                label = stringResource(R.string.history),
                color = Color(0xFF607D8B),
                onClick = onNavigateToHistory
            )
            QuickActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Groups,
                label = stringResource(R.string.together),
                color = Color(0xFF4CAF50),
                onClick = onSocialClick,
                badgeCount = pendingMeetingsCount
            )
        }
        
        Spacer(modifier = Modifier.height(10.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.EmojiEvents,
                label = stringResource(R.string.rewards),
                color = AchievementGold,
                onClick = onAchievementsClick
            )
            QuickActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Speed,
                label = stringResource(R.string.ghost),
                color = Tertiary,
                onClick = onGhostClick
            )
            QuickActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.People,
                label = stringResource(R.string.friends_title),
                color = Color(0xFF9C27B0),
                onClick = onFriendsClick,
                badgeCount = pendingFriendsCount
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    badgeCount: Int = 0
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }

            if (badgeCount > 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(16.dp),
                    color = Color.Red,
                    shape = CircleShape
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.wrapContentHeight(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

@Composable
private fun RunCard(run: Run) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsRun,
                    contentDescription = null,
                    tint = Primary
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "%.2f %s".format(java.util.Locale.US, run.distanceKm, stringResource(R.string.km)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = run.formattedDuration,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Speed
            Column(horizontalAlignment = Alignment.End) {
                val speed = if (run.durationMillis > 0) (run.distanceMeters / 1000.0) / (run.durationMillis / 3600000.0) else 0.0
                Text(
                    text = "%.1f".format(java.util.Locale.US, speed),
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Text(
                    text = stringResource(R.string.km_h),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyRunsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.DirectionsRun,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.no_runs_yet),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.start_first_run),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
