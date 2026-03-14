package com.scalarun.app.presentation.screens.social

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.scalarun.app.R
import com.scalarun.app.domain.model.AchievementType
import com.scalarun.app.domain.model.AchievementTier
import com.scalarun.app.domain.model.AchievementsCatalog
import com.scalarun.app.presentation.theme.Primary
import com.scalarun.app.presentation.theme.AchievementBronze
import com.scalarun.app.presentation.theme.AchievementSilver
import com.scalarun.app.presentation.theme.AchievementGold
import com.scalarun.app.presentation.theme.AchievementPlatinum

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendProfileScreen(
    onNavigateBack: () -> Unit,
    viewModel: FriendProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Primary
                    )
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.error_load_profile),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.error?.asString() ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                uiState.profile != null -> {
                    val profile = uiState.profile!!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Avatar
                        Surface(
                            modifier = Modifier.size(100.dp),
                            shape = CircleShape,
                            color = Primary.copy(alpha = 0.15f)
                        ) {
                            if (profile.avatarUrl.isNullOrBlank()) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = profile.username.take(1).uppercase(),
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = profile.username,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Username
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(48.dp))

                        // Stats Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatItem(
                                    value = profile.totalRuns.toString(),
                                    label = stringResource(R.string.stat_runs)
                                )
                                
                                Divider(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .width(1.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                )

                                StatItem(
                                    value = String.format(java.util.Locale.US, "%.2f", profile.totalDistanceKm),
                                    label = stringResource(R.string.stat_km)
                                )

                                Divider(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .width(1.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                )

                                StatItem(
                                    value = String.format(java.util.Locale.US, "%.2f", profile.monthDistanceKm),
                                    label = stringResource(R.string.stat_month_km)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // Achievements Section
                        if (profile.achievements.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.title_achievements),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Map string types to actual achievements
                            val unlockedAchievements = profile.achievements.mapNotNull { typeString ->
                                try {
                                    val type = AchievementType.valueOf(typeString)
                                    AchievementsCatalog.getByType(type)
                                } catch (e: Exception) { null }
                            }
                            
                            val chunkedAchievements = unlockedAchievements.chunked(3)
                            
                            chunkedAchievements.forEach { rowAchievements ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    rowAchievements.forEach { achievement ->
                                        AchievementItem(
                                            achievement = achievement,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    // Fill empty spaces to maintain alignment
                                    repeat(3 - rowAchievements.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementItem(
    achievement: com.scalarun.app.domain.model.Achievement,
    modifier: Modifier = Modifier
) {
    val tierColor = when (achievement.tier) {
        AchievementTier.BRONZE -> AchievementBronze
        AchievementTier.SILVER -> AchievementSilver
        AchievementTier.GOLD -> AchievementGold
        AchievementTier.PLATINUM -> AchievementPlatinum
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = tierColor.copy(alpha = 0.2f),
            border = androidx.compose.foundation.BorderStroke(2.dp, tierColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = tierColor
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(achievement.titleResId),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
