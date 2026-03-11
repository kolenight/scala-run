package com.runsocial.app.presentation.screens.run

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import com.runsocial.app.R
import com.runsocial.app.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunSummaryScreen(
    runId: String,
    onNavigateBack: () -> Unit,
    viewModel: RunSummaryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    
    LaunchedEffect(runId) {
        viewModel.loadRun(runId)
    }
    
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    
    val run = uiState.run
    if (run == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.error_run_not_found))
        }
        return
    }
    
    val distance = uiState.distanceKm
    val duration = uiState.formattedDuration
    val speed = uiState.formattedSpeedKmh
    val calories = run.caloriesBurned
    val localContext = LocalContext.current
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.run_completed)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, stringResource(R.string.close))
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            shareRunSummary(
                                context = localContext,
                                distanceKm = distance,
                                duration = duration,
                                speedKmh = speed,
                                calories = calories
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.share))
                    }
                    
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text(stringResource(R.string.done))
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Celebration icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = Primary
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = stringResource(R.string.great_job),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Stats Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    // Distance
                    SummaryStatRow(
                        icon = Icons.Default.Straighten,
                        label = stringResource(R.string.distance_label),
                        value = "%.2f %s".format(java.util.Locale.US, distance, stringResource(R.string.km)),
                        color = Primary
                    )
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    
                    // Duration
                    SummaryStatRow(
                        icon = Icons.Default.Timer,
                        label = stringResource(R.string.time),
                        value = duration,
                        color = Secondary
                    )
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    
                    // Speed
                    SummaryStatRow(
                        icon = Icons.Default.Speed,
                        label = stringResource(R.string.avg_speed_label),
                        value = "$speed %s".format(stringResource(R.string.km_h)),
                        color = Tertiary
                    )
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    
                    // Calories
                    SummaryStatRow(
                        icon = Icons.Default.LocalFireDepartment,
                        label = stringResource(R.string.calories),
                        value = "$calories %s".format(stringResource(R.string.kcal)),
                        color = Warning
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Real Map for Run Summary
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val mapView = remember { com.yandex.mapkit.mapview.MapView(context) }
                
                DisposableEffect(mapView) {
                    mapView.onStart()
                    onDispose {
                        mapView.onStop()
                    }
                }
                
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { mapView },
                    modifier = Modifier.fillMaxSize(),
                    update = { view ->
                        val map = view.mapWindow.map
                        val route = run.routePoints
                        
                        if (route.isNotEmpty()) {
                            val points = route.map { 
                                com.yandex.mapkit.geometry.Point(it.latitude, it.longitude) 
                            }
                            
                            // Center camera on the route
                            if (points.isNotEmpty()) {
                                map.move(
                                    com.yandex.mapkit.map.CameraPosition(
                                        points[points.size / 2], // Simple center
                                        14f, 0f, 0f
                                    )
                                )
                            }
                            
                            // Draw the path
                            if (points.size >= 2) {
                                val polyline = com.yandex.mapkit.geometry.Polyline(points)
                                map.mapObjects.clear()
                                map.mapObjects.addPolyline(polyline).apply {
                                    setStrokeColor(Primary.toArgb())
                                    setStrokeWidth(4f)
                                }
                            }
                        }
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun shareRunSummary(
    context: Context,
    distanceKm: Double,
    duration: String,
    speedKmh: String,
    calories: Int
) {
    val shareText = buildString {
        appendLine(context.getString(R.string.run_completed))
        appendLine()
        appendLine(
            "${context.getString(R.string.distance_label)}: " +
                "${"%.2f".format(java.util.Locale.US, distanceKm)} ${context.getString(R.string.km)}"
        )
        appendLine("${context.getString(R.string.time)}: $duration")
        appendLine("${context.getString(R.string.avg_speed_label)}: $speedKmh ${context.getString(R.string.km_h)}")
        appendLine("${context.getString(R.string.calories)}: $calories ${context.getString(R.string.kcal)}")
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.run_completed))
        putExtra(Intent.EXTRA_TEXT, shareText)
    }

    val chooserIntent = Intent.createChooser(shareIntent, context.getString(R.string.share))
    if (context !is Activity) {
        chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooserIntent)
}

@Composable
private fun SummaryStatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
