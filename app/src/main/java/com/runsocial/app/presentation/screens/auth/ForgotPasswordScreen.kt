package com.runsocial.app.presentation.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.runsocial.app.R
import com.runsocial.app.presentation.theme.Primary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    LaunchedEffect(uiState.forgotPasswordSuccess) {
        if (uiState.forgotPasswordSuccess) {
            // Auto navigate back after 3 seconds
            kotlinx.coroutines.delay(3000)
            viewModel.clearForgotPasswordSuccess()
            onNavigateBack()
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Primary.copy(alpha = 0.1f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            TopAppBar(
                title = { Text(stringResource(R.string.forgot_password)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f)
                )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Icon
                Text(
                    text = when(uiState.passwordResetStep) {
                        PasswordResetStep.EMAIL -> "🔐"
                        PasswordResetStep.CODE -> "📧"
                        PasswordResetStep.PASSWORD -> "🛡️"
                    },
                    style = MaterialTheme.typography.displayMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = when(uiState.passwordResetStep) {
                        PasswordResetStep.EMAIL -> stringResource(R.string.reset_password_title)
                        PasswordResetStep.CODE -> stringResource(R.string.code)
                        PasswordResetStep.PASSWORD -> stringResource(R.string.new_password)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = when(uiState.passwordResetStep) {
                        PasswordResetStep.EMAIL -> stringResource(R.string.reset_password_description)
                        PasswordResetStep.CODE -> stringResource(R.string.enter_code_description)
                        PasswordResetStep.PASSWORD -> stringResource(R.string.enter_new_password_description)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (uiState.forgotPasswordSuccess) {
                            // Success message
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(48.dp)
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = stringResource(R.string.password_changed_success),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            // Step-based input
                            when (uiState.passwordResetStep) {
                                PasswordResetStep.EMAIL -> {
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { 
                                            email = it
                                            viewModel.clearError()
                                        },
                                        label = { Text(stringResource(R.string.email)) },
                                        leadingIcon = { Icon(Icons.Default.Email, null) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        isError = uiState.emailError != null
                                    )
                                }
                                PasswordResetStep.CODE -> {
                                    OutlinedTextField(
                                        value = code,
                                        onValueChange = { 
                                            if (it.length <= 6) code = it
                                            viewModel.clearError()
                                        },
                                        label = { Text(stringResource(R.string.code)) },
                                        placeholder = { Text("000000") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        isError = uiState.codeError != null || uiState.error != null
                                    )
                                }
                                PasswordResetStep.PASSWORD -> {
                                    Column {
                                        OutlinedTextField(
                                            value = newPassword,
                                            onValueChange = { 
                                                newPassword = it
                                                viewModel.clearError()
                                            },
                                            label = { Text(stringResource(R.string.new_password)) },
                                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                                            trailingIcon = {
                                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                    Icon(
                                                        if (passwordVisible) Icons.Default.VisibilityOff 
                                                        else Icons.Default.Visibility,
                                                        contentDescription = null
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            visualTransformation = if (passwordVisible) VisualTransformation.None 
                                                                   else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            isError = uiState.passwordError != null
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = confirmPassword,
                                            onValueChange = { confirmPassword = it },
                                            label = { Text(stringResource(R.string.confirm_password)) },
                                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                                            trailingIcon = {
                                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                    Icon(
                                                        if (passwordVisible) Icons.Default.VisibilityOff 
                                                        else Icons.Default.Visibility,
                                                        contentDescription = null
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            visualTransformation = if (passwordVisible) VisualTransformation.None 
                                                                   else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            isError = confirmPassword.isNotBlank() && confirmPassword != newPassword
                                        )
                                    }
                                }
                            }
                            
                            // Errors
                            val errorText = uiState.emailError?.asString() 
                                ?: uiState.codeError?.asString() 
                                ?: uiState.passwordError?.asString()
                                ?: uiState.error?.asString()
                                ?: if (confirmPassword.isNotBlank() && confirmPassword != newPassword) stringResource(R.string.passwords_dont_match) else null

                            AnimatedVisibility(visible = errorText != null) {
                                Text(
                                    text = errorText ?: "",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Action button
                            Button(
                                onClick = { 
                                    when (uiState.passwordResetStep) {
                                        PasswordResetStep.EMAIL -> viewModel.forgotPassword(email)
                                        PasswordResetStep.CODE -> viewModel.verifyResetCode(code)
                                        PasswordResetStep.PASSWORD -> viewModel.resetPasswordWithCode(code, newPassword)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                enabled = !uiState.isLoading && when(uiState.passwordResetStep) {
                                    PasswordResetStep.EMAIL -> email.isNotBlank()
                                    PasswordResetStep.CODE -> code.length == 6
                                    PasswordResetStep.PASSWORD -> newPassword.isNotBlank() && newPassword == confirmPassword
                                }
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = when(uiState.passwordResetStep) {
                                            PasswordResetStep.EMAIL -> stringResource(R.string.send_reset_link)
                                            PasswordResetStep.CODE -> stringResource(R.string.submit)
                                            PasswordResetStep.PASSWORD -> stringResource(R.string.confirm_reset)
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
