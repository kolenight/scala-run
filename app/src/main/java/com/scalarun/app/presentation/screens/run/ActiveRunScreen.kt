package com.scalarun.app.presentation.screens.run

import android.location.Location
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import com.scalarun.app.R
import com.scalarun.app.presentation.theme.*
import com.yandex.mapkit.Animation
import com.yandex.mapkit.map.CameraListener
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.runtime.ui_view.ViewProvider
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import coil.compose.AsyncImage
import coil.load

@Composable
fun ActiveRunScreen(
    onRunCompleted: (String) -> Unit,
    onDiscardRun: () -> Unit,
    viewModel: ActiveRunViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val participants by viewModel.participants.collectAsState()
    var followUserLocation by rememberSaveable { mutableStateOf(true) }
    
    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted && uiState.completedRunId != null) {
            onRunCompleted(uiState.completedRunId!!)
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Real Yandex MapKit View
        val context = androidx.compose.ui.platform.LocalContext.current
        val mapView = remember { com.yandex.mapkit.mapview.MapView(context) }
        
        DisposableEffect(mapView) {
            val map = mapView.mapWindow.map
            val cameraListener = CameraListener { _, _, reason, _ ->
                if (reason == CameraUpdateReason.GESTURES) {
                    followUserLocation = false
                }
            }
            map.addCameraListener(cameraListener)
            mapView.onStart()
            onDispose {
                map.removeCameraListener(cameraListener)
                mapView.onStop()
            }
        }
        
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                val map = view.mapWindow.map
                
                if (followUserLocation && uiState.currentLatitude != null && uiState.currentLongitude != null) {
                    val targetLat = uiState.currentLatitude!!
                    val targetLon = uiState.currentLongitude!!
                    val distanceToTarget = FloatArray(1)
                    Location.distanceBetween(
                        map.cameraPosition.target.latitude,
                        map.cameraPosition.target.longitude,
                        targetLat,
                        targetLon,
                        distanceToTarget
                    )

                    val currentZoom = map.cameraPosition.zoom.takeIf { it > 0f } ?: FOLLOW_MIN_ZOOM
                    val followZoom = if (currentZoom < FOLLOW_MIN_ZOOM) FOLLOW_MIN_ZOOM else currentZoom

                    if (distanceToTarget[0] > CAMERA_RECENTER_DISTANCE_METERS || map.cameraPosition.zoom < FOLLOW_MIN_ZOOM) {
                        map.move(
                            com.yandex.mapkit.map.CameraPosition(
                                com.yandex.mapkit.geometry.Point(targetLat, targetLon),
                                followZoom,
                                0f,
                                0f
                            ),
                            Animation(Animation.Type.SMOOTH, 0.35f),
                            null
                        )
                    }
                }
                
                // Draw route points as polyline
                map.mapObjects.clear()
                
                // Draw Ghost Polyline (if exists)
                uiState.ghostTrack?.let { ghost ->
                    val ghostPoints = ghost.points.map { 
                        com.yandex.mapkit.geometry.Point(it.latitude, it.longitude) 
                    }
                    val ghostPolyline = com.yandex.mapkit.geometry.Polyline(ghostPoints)
                    map.mapObjects.addPolyline(ghostPolyline).apply {
                        setStrokeColor(Color.Gray.copy(alpha = 0.5f).toArgb())
                        setStrokeWidth(3f)
                    }
                }
                
                if (uiState.routePoints.size >= 2) {
                    val points = uiState.routePoints.map { 
                        com.yandex.mapkit.geometry.Point(it.latitude, it.longitude) 
                    }
                    val polyline = com.yandex.mapkit.geometry.Polyline(points)
                    map.mapObjects.addPolyline(polyline).apply {
                        setStrokeColor(Primary.toArgb())
                        setStrokeWidth(5f)
                    }
                }

                // Draw Participants
                participants.forEach { participant ->
                    participant.currentLocation?.let { loc ->
                        val point = com.yandex.mapkit.geometry.Point(loc.latitude, loc.longitude)
                        
                        // Use a standard Android View to avoid WindowRecomposer crash
                        val tagView = createParticipantView(
                            context, 
                            participant.userName, 
                            participant.avatarUrl,
                            participant.distanceCovered,
                            uiState.isJointRun
                        )
                        val viewProvider = ViewProvider(tagView)
                        map.mapObjects.addPlacemark(point, viewProvider)
                    }
                }
            }
        )

        if (uiState.currentLatitude != null && uiState.currentLongitude != null) {
            FloatingActionButton(
                onClick = {
                    val map = mapView.mapWindow.map
                    val targetPoint = com.yandex.mapkit.geometry.Point(
                        uiState.currentLatitude!!,
                        uiState.currentLongitude!!
                    )
                    map.move(
                        com.yandex.mapkit.map.CameraPosition(targetPoint, RECENTER_BUTTON_ZOOM, 0f, 0f),
                        Animation(Animation.Type.SMOOTH, 0.4f),
                        null
                    )
                    followUserLocation = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = RECENTER_BUTTON_BOTTOM_PADDING.dp),
                containerColor = if (followUserLocation) Primary else MaterialTheme.colorScheme.surface,
                contentColor = if (followUserLocation) Color.White else Primary
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = stringResource(R.string.center_on_me)
                )
            }
        }
        
        // Stats overlay at the top
        Column(modifier = Modifier.align(Alignment.TopCenter)) {
            StatsOverlay(
                distance = uiState.distanceKm,
                duration = uiState.formattedDuration,
                pace = uiState.formattedSpeed,
                ghostComparison = uiState.ghostComparison
            )
            
            if (participants.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                ParticipantsList(participants = participants, showDetails = uiState.isJointRun)
            }
        }
        
        // Controls at the bottom
        ControlsPanel(
            isRunning = uiState.isRunning,
            isPaused = uiState.isPaused,
            onPauseResume = { 
                if (uiState.isPaused) viewModel.resumeRun() 
                else viewModel.pauseRun() 
            },
            onStop = { viewModel.stopRun() },
            onDiscard = { 
                viewModel.discardRun()
                onDiscardRun()
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Nearby Friend Notification
        AnimatedVisibility(
            visible = uiState.canInviteNearby,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = NEARBY_NOTIFICATION_BOTTOM_PADDING.dp)
        ) {
            uiState.nearbyFriend?.let { friend ->
                NearbyFriendNotification(
                    friendName = friend.userName,
                    friendAvatarUrl = friend.avatarUrl,
                    onInvite = viewModel::inviteNearbyFriend,
                    onDismiss = { viewModel.dismissProximityInvite(friend.userId) }
                )
            }
        }
        
        // Invitation Dialog
        if (uiState.showInviteDialog) {
            AlertDialog(
                onDismissRequest = viewModel::declineInvite,
                title = { Text(stringResource(R.string.joint_run_invite)) },
                text = { Text(stringResource(R.string.friend_invites_you, uiState.incomingInvite?.initiatorName ?: stringResource(R.string.friend))) },
                confirmButton = {
                    Button(onClick = viewModel::acceptInvite) {
                        Text(stringResource(R.string.accept))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::declineInvite) {
                        Text(stringResource(R.string.decline))
                    }
                }
            )
        }
        
        // Joining Overlay
        if (uiState.isJoiningMeeting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.joining_joint_run),
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
    
    // Start tracking when screen opens
    LaunchedEffect(Unit) {
        viewModel.startRun()
    }
}

private const val CAMERA_RECENTER_DISTANCE_METERS = 4f
private const val FOLLOW_MIN_ZOOM = 17.5f
private const val RECENTER_BUTTON_ZOOM = 18.5f
private const val RECENTER_BUTTON_BOTTOM_PADDING = 232
private const val NEARBY_NOTIFICATION_BOTTOM_PADDING = 168

@Composable
private fun StatsOverlay(
    distance: Double,
    duration: String,
    pace: String,
    ghostComparison: com.scalarun.app.domain.model.GhostComparison = com.scalarun.app.domain.model.GhostComparison.NotAvailable,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .statusBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ghost info row if available
            if (ghostComparison !is com.scalarun.app.domain.model.GhostComparison.NotAvailable) {
                GhostStatusRow(ghostComparison)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // Main distance
            Text(
                text = "%.2f".format(java.util.Locale.US, distance),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Primary
            )
            Text(
                text = stringResource(R.string.kilometers),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Duration and Pace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatColumn(
                    value = duration,
                    label = stringResource(R.string.time)
                )
                
                // Divider
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                
                StatColumn(
                    value = pace,
                    label = stringResource(R.string.speed_unit_kmh)
                )
            }
        }
    }
}

@Composable
private fun GhostStatusRow(comparison: com.scalarun.app.domain.model.GhostComparison) {
    val (text, color, icon) = when (comparison) {
        is com.scalarun.app.domain.model.GhostComparison.Ahead -> 
            Triple(stringResource(R.string.ahead_by, comparison.distanceMeters), Success, Icons.Default.TrendingUp)
        is com.scalarun.app.domain.model.GhostComparison.Behind -> 
            Triple(stringResource(R.string.behind_by, comparison.distanceMeters), Warning, Icons.Default.TrendingDown)
        is com.scalarun.app.domain.model.GhostComparison.OnPace -> 
            Triple(stringResource(R.string.on_pace_ghost), Primary, Icons.Default.Equalizer) // Changed from Remove to Equalizer
        else -> Triple("", Primary, Icons.Default.TrendingUp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ControlsPanel(
    isRunning: Boolean,
    isPaused: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Discard button
            IconButton(
                onClick = onDiscard,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.discard),
                    tint = MaterialTheme.colorScheme.error
                )
            }
            
            // Pause/Resume button
            IconButton(
                onClick = onPauseResume,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(if (isPaused) Primary else Secondary)
            ) {
                Icon(
                    if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (isPaused) stringResource(R.string.resume) else stringResource(R.string.pause),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            
            // Stop button
            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Primary)
            ) {
                Icon(
                    Icons.Default.Stop,
                    contentDescription = stringResource(R.string.finish),
                    tint = Color.White
                )
            }
        }
    }
}


@Composable
private fun NearbyFriendNotification(
    friendName: String,
    friendAvatarUrl: String?,
    onInvite: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Primary.copy(alpha = 0.9f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                if (friendAvatarUrl.isNullOrBlank()) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    AsyncImage(
                        model = friendAvatarUrl,
                        contentDescription = friendName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friendName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.friend_nearby),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            Button(
                onClick = onInvite,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Primary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(R.string.invite_to_run_short), fontSize = 12.sp)
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ActiveRunScreen_Stub() {} // Keep it here for structure

private fun createParticipantView(
    context: android.content.Context,
    name: String,
    avatarUrl: String?,
    distance: Double,
    showDetails: Boolean
): android.view.View {
    val density = context.resources.displayMetrics.density
    
    // Root layout
    val root = LinearLayout(context).apply {
        layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }

    // The Circle Marker
    val circle = android.widget.ImageView(context).apply {
        val size = (24 * density).toInt()
        layoutParams = LinearLayout.LayoutParams(size, size)
        scaleType = ImageView.ScaleType.CENTER_CROP

        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(android.graphics.Color.parseColor("#4CAF50"))
            setStroke((2 * density).toInt(), android.graphics.Color.WHITE)
        }
        background = drawable
        clipToOutline = true

        if (avatarUrl.isNullOrBlank()) {
            setImageResource(android.R.drawable.ic_menu_myplaces)
            setColorFilter(android.graphics.Color.WHITE)
        } else {
            clearColorFilter()
            load(avatarUrl) {
                crossfade(true)
                error(android.R.drawable.ic_menu_myplaces)
                fallback(android.R.drawable.ic_menu_myplaces)
            }
        }
    }
    root.addView(circle)

    // Name Label (Always visible)
    val nameText = TextView(context).apply {
        text = name
        setTextColor(android.graphics.Color.BLACK)
        textSize = 12f
        setTypeface(null, android.graphics.Typeface.BOLD)
        setPadding((4 * density).toInt(), 0, (4 * density).toInt(), 0)
        gravity = Gravity.CENTER
        
        // Background for text to improve legibility on map
        val textBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 8 * density
            setColor(android.graphics.Color.argb(180, 255, 255, 255)) // White with alpha
        }
        background = textBg
        
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (2 * density).toInt()
        }
    }
    root.addView(nameText)

    if (showDetails) {
        // Distance Label (Only in Joint Runs)
        val distText = TextView(context).apply {
            text = context.getString(R.string.distance_km_format, distance)
            setTextColor(android.graphics.Color.parseColor("#333333"))
            textSize = 10f
            setPadding((4 * density).toInt(), 0, (4 * density).toInt(), 0)
            gravity = Gravity.CENTER
            
            val distBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 6 * density
                setColor(android.graphics.Color.argb(180, 255, 255, 255))
            }
            background = distBg
            
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (1 * density).toInt()
            }
        }
        root.addView(distText)
    }

    return root
}
