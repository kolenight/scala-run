package com.runsocial.app.presentation.screens.social

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.runsocial.app.presentation.theme.Primary
import com.runsocial.app.util.UiText
import com.runsocial.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import java.time.LocalDateTime
import java.time.Instant
import java.time.ZoneId
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMeetingScreen(
    onNavigateBack: () -> Unit,
    onMeetingCreated: () -> Unit,
    viewModel: CreateMeetingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onMeetingCreated()
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_meeting_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Basic Info Section
            Text(
                text = stringResource(R.string.basic_info_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
            
            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text(stringResource(R.string.meeting_title_label)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.meeting_title_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Title, null) }
            )
            
            OutlinedTextField(
                value = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text(stringResource(R.string.description_label)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                placeholder = { Text(stringResource(R.string.description_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Description, null) }
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            
            // Details Section
            Text(
                text = stringResource(R.string.run_details_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = uiState.maxParticipants,
                    onValueChange = viewModel::onMaxParticipantsChange,
                    label = { Text(stringResource(R.string.participants_label)) },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.Groups, null) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    )
                )
                
                OutlinedTextField(
                    value = uiState.distanceKm,
                    onValueChange = viewModel::onDistanceChange,
                    label = { Text(stringResource(R.string.distance_km_label)) },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.Straighten, null) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                    )
                )
            }
            
            // Date and Time Selection
            var showDatePicker by remember { mutableStateOf(false) }
            var showTimePicker by remember { mutableStateOf(false) }
            
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = uiState.scheduledDate.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            )
            val timePickerState = rememberTimePickerState(
                initialHour = uiState.scheduledDate.hour,
                initialMinute = uiState.scheduledDate.minute
            )

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            showDatePicker = false
                            showTimePicker = true
                        }) { Text(stringResource(R.string.ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }

            if (showTimePicker) {
                AlertDialog(
                    onDismissRequest = { showTimePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            val selectedDate = datePickerState.selectedDateMillis?.let {
                                java.time.Instant.ofEpochMilli(it)
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toLocalDate()
                            } ?: uiState.scheduledDate.toLocalDate()
                            
                            val selectedDateTime = LocalDateTime.of(
                                selectedDate,
                                java.time.LocalTime.of(timePickerState.hour, timePickerState.minute)
                            )
                            viewModel.onDateChange(selectedDateTime)
                            showTimePicker = false
                        }) { Text(stringResource(R.string.ok)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.cancel)) }
                    },
                    title = { Text(stringResource(R.string.select_time)) },
                    text = {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TimePicker(state = timePickerState)
                        }
                    }
                )
            }

            OutlinedTextField(
                value = uiState.scheduledDate.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")),
                onValueChange = { },
                label = { Text(stringResource(R.string.select_date_time_label)) },
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                leadingIcon = { Icon(Icons.Default.Event, null) },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.EditCalendar, null)
                    }
                }
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Invite Section
            Text(
                text = stringResource(R.string.invite_friends_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (uiState.selectedFriendIds.isEmpty()) stringResource(R.string.no_friends_selected) else stringResource(R.string.selected_count, uiState.selectedFriendIds.size),
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { viewModel.showFriendSelector(true) }) {
                    Text(stringResource(R.string.select))
                }
            }

            if (uiState.showFriendSelector) {
                AlertDialog(
                    onDismissRequest = { viewModel.showFriendSelector(false) },
                    title = { Text(stringResource(R.string.choose_friends_title)) },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                             if (uiState.friends.isEmpty()) {
                                 Text(stringResource(R.string.no_friends_warning))
                             } else {
                                 uiState.friends.forEach { friend ->
                                     Row(
                                         modifier = Modifier
                                             .fillMaxWidth()
                                             .padding(vertical = 4.dp),
                                         verticalAlignment = Alignment.CenterVertically
                                     ) {
                                         Checkbox(
                                             checked = uiState.selectedFriendIds.contains(friend.id),
                                             onCheckedChange = { viewModel.toggleFriendSelection(friend.id) }
                                         )
                                         Text(text = friend.username, modifier = Modifier.padding(start = 8.dp))
                                     }
                                 }
                             }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.showFriendSelector(false) }) {
                            Text(stringResource(R.string.done))
                        }
                    }
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            if (uiState.error != null) {
                Text(
                    text = uiState.error!!.asString(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            
            Button(
                onClick = viewModel::createMeeting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = !uiState.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        stringResource(R.string.create_meeting),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
