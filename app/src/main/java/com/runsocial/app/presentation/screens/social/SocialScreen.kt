package com.runsocial.app.presentation.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import com.runsocial.app.R
import com.runsocial.app.domain.model.Meeting
import com.runsocial.app.presentation.theme.*
import com.runsocial.app.util.UiText
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Resolves a meeting title: if it's a __JOINT_RUN__ marker,
 * returns a localized "Joint run with {otherParticipant}" per user.
 */
fun resolveDisplayTitle(meeting: Meeting, currentUserId: String, context: android.content.Context): String {
    if (meeting.title == "__JOINT_RUN__") {
        val otherName = meeting.participants
            .firstOrNull { it.userId != currentUserId }
            ?.userName ?: "?"
        return context.getString(R.string.joint_run_with_friend, otherName)
    }
    return meeting.title
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialScreen(
    onNavigateBack: () -> Unit,
    onMeetingClick: (String) -> Unit,
    onCreateMeeting: () -> Unit,
    viewModel: SocialViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.social_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadInvites() }) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.refresh))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateMeeting,
                containerColor = Primary,
                contentColor = androidx.compose.ui.graphics.Color.White
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.create_meeting))
            }
        }
    ) { paddingValues ->
        var selectedTab by remember { mutableIntStateOf(0) }
        val tabs = listOf(
            stringResource(R.string.tab_invites),
            stringResource(R.string.tab_active_meetings),
            stringResource(R.string.tab_completed_meetings)
        )

        Column(modifier = Modifier.padding(paddingValues)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = Primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = Primary
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            
            LaunchedEffect(selectedTab) {
                when (selectedTab) {
                    0 -> viewModel.loadInvites()
                    1 -> {
                        viewModel.markMeetingsAsSeen()
                        viewModel.loadParticipatingMeetings()
                    }
                    2 -> viewModel.loadParticipatingMeetings()
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> InvitationsList(
                        invites = uiState.invites,
                        onRespond = viewModel::respondToInvite,
                        onRefresh = viewModel::loadInvites,
                        isLoading = uiState.isLoading,
                        error = uiState.error
                    )
                    1 -> ParticipatingMeetingsList(
                        meetings = uiState.participatingMeetings.filter { 
                            it.status == com.runsocial.app.domain.model.MeetingStatus.PLANNED || 
                            it.status == com.runsocial.app.domain.model.MeetingStatus.ACTIVE 
                        },
                        currentUserId = uiState.currentUserId,
                        onMeetingClick = onMeetingClick,
                        onRefresh = viewModel::loadParticipatingMeetings,
                        isLoading = uiState.isLoading,
                        emptyMessage = stringResource(R.string.no_active_meetings)
                    )
                    2 -> ParticipatingMeetingsList(
                        meetings = uiState.participatingMeetings.filter { 
                            it.status == com.runsocial.app.domain.model.MeetingStatus.COMPLETED 
                        },
                        currentUserId = uiState.currentUserId,
                        onMeetingClick = onMeetingClick,
                        onRefresh = viewModel::loadParticipatingMeetings,
                        isLoading = uiState.isLoading,
                        emptyMessage = stringResource(R.string.no_completed_meetings)
                    )
                }
            }
        }
    }
}

@Composable
fun ParticipatingMeetingsList(
    meetings: List<Meeting>,
    currentUserId: String,
    onMeetingClick: (String) -> Unit,
    onRefresh: () -> Unit,
    isLoading: Boolean,
    emptyMessage: String = ""
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (isLoading && meetings.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if (meetings.isEmpty() && !isLoading) {
            Column(
                 modifier = Modifier.align(Alignment.Center),
                 horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(emptyMessage, style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onRefresh) { Text(stringResource(R.string.refresh)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(meetings) { meeting ->
                    MeetingListItem(meeting = meeting, currentUserId = currentUserId, onClick = { onMeetingClick(meeting.id) })
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
fun MeetingListItem(
    meeting: Meeting,
    currentUserId: String,
    onClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val displayTitle = resolveDisplayTitle(meeting, currentUserId, context)
    
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(Primary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.DirectionsRun, null, tint = Primary)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    meeting.scheduledTime.format(DateTimeFormatter.ofPattern("dd MMMM, HH:mm")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


@Composable
fun InvitationsList(
    invites: List<com.runsocial.app.data.remote.dto.MeetingInvitationDto>,
    onRespond: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    isLoading: Boolean,
    error: UiText?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (isLoading && invites.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if (invites.isEmpty() && !isLoading) {
            Column(
                 modifier = Modifier.align(Alignment.Center),
                 horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.no_invites_message), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onRefresh) { Text(stringResource(R.string.refresh)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { 
                    Text(
                        text = stringResource(R.string.incoming_invites_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(invites) { invite ->
                    InvitationCard(invite = invite, onRespond = onRespond)
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
        
        if (error != null) {
             Text(error.asString(), color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
        }
    }
}

@Composable
fun InvitationCard(
    invite: com.runsocial.app.data.remote.dto.MeetingInvitationDto,
    onRespond: (String, Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.invite_from, invite.inviterName),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.invite_run, invite.meetingTitle),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onRespond(invite.id, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.accept))
                }
                OutlinedButton(
                    onClick = { onRespond(invite.id, false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.decline))
                }
            }
        }
    }
}
