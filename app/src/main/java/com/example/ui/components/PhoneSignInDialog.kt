package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.PhoneAuthUiState
import com.example.auth.normalizeE164PhoneNumber
import com.example.auth.sendPhoneVerificationCode
import com.example.auth.verifyPhoneSmsCode
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneSignInDialog(
    isAlreadySignedIn: Boolean,
    onDismiss: () -> Unit,
    onPhoneAuthSuccess: (phoneNumber: String, linkedExistingAccount: Boolean) -> Unit,
    onSwitchToGoogle: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dialPresets = remember {
        listOf("+1" to "US/CA", "+44" to "UK", "+49" to "DE", "+33" to "FR", "+34" to "ES", "+91" to "IN", "+971" to "AE")
    }

    var selectedDial by rememberSaveable { mutableStateOf("+1") }
    var localPhone by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var authState by remember { mutableStateOf<PhoneAuthUiState>(PhoneAuthUiState.Idle) }
    var activeVerificationId by remember { mutableStateOf<String?>(null) }
    var activePhoneE164 by remember { mutableStateOf<String?>(null) }
    var activeResendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsLeft by remember { mutableIntStateOf(0) }

    val normalizedPreview = remember(selectedDial, localPhone) {
        normalizeE164PhoneNumber(selectedDial, localPhone)
    }

    LaunchedEffect(authState) {
        when (val state = authState) {
            is PhoneAuthUiState.CodeSent -> {
                activeVerificationId = state.verificationId
                activePhoneE164 = state.phoneNumber
                activeResendToken = state.resendToken
                resendSecondsLeft = 60
            }
            is PhoneAuthUiState.Verified -> {
                onPhoneAuthSuccess(state.phoneNumber, state.linkedExistingAccount)
                onDismiss()
            }
            else -> Unit
        }
    }

    LaunchedEffect(resendSecondsLeft) {
        if (resendSecondsLeft > 0) {
            delay(1_000L)
            resendSecondsLeft -= 1
        }
    }

    val isSending = authState is PhoneAuthUiState.SendingCode
    val isVerifying = authState is PhoneAuthUiState.Verifying
    val isOnCodeStep = activeVerificationId != null
    val errorMessage = (authState as? PhoneAuthUiState.Error)?.message

    AlertDialog(
        onDismissRequest = { if (!isSending && !isVerifying) onDismiss() },
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.testTag("phone_sign_in_dialog"),
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = if (isOnCodeStep) Icons.Filled.CheckCircle else Icons.Filled.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = if (isAlreadySignedIn) "Verify Phone (SMS OTP)" else "Sign In with SMS",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(targetState = isOnCodeStep, label = "phone_auth_step") { onOtpStep ->
                    if (!onOtpStep) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isAlreadySignedIn) {
                                    "Link a real SMS-verified phone number to strengthen trust on your LocalTrust profile."
                                } else {
                                    "Enter your mobile number to receive a 6-digit Firebase SMS verification code."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                dialPresets.forEach { (code, region) ->
                                    FilterChip(
                                        selected = selectedDial == code,
                                        onClick = { if (!isSending) selectedDial = code },
                                        label = { Text("$code $region", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("phone_dial_${code.removePrefix("+")}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = localPhone,
                                onValueChange = { localPhone = it },
                                label = { Text("Mobile number") },
                                placeholder = { Text("555 123 4567 or +15551234567") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                supportingText = {
                                    Text(
                                        text = normalizedPreview?.let { "SMS will be sent to $it" }
                                            ?: "Include 7–15 digits (E.164 format)"
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_number_input")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Enter the 6-digit SMS code sent to ${activePhoneE164.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { input ->
                                    otpCode = input.filter { it.isDigit() }.take(6)
                                },
                                label = { Text("6-digit SMS code") },
                                placeholder = { Text("••••••") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_otp_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(
                                    onClick = {
                                        activeVerificationId = null
                                        otpCode = ""
                                        authState = PhoneAuthUiState.Idle
                                    },
                                    enabled = !isVerifying && !isSending,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Change number")
                                }
                                TextButton(
                                    onClick = {
                                        val targetPhone = activePhoneE164 ?: return@TextButton
                                        sendPhoneVerificationCode(
                                            context = context,
                                            phoneNumberE164 = targetPhone,
                                            scope = scope,
                                            resendToken = activeResendToken,
                                            linkToCurrentUser = isAlreadySignedIn,
                                            onStateChange = { authState = it }
                                        )
                                    },
                                    enabled = resendSecondsLeft == 0 && !isVerifying && !isSending,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (resendSecondsLeft > 0) "Resend (${resendSecondsLeft}s)" else "Resend SMS")
                                }
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!isAlreadySignedIn) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSwitchToGoogle()
                        },
                        enabled = !isSending && !isVerifying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phone_switch_google_button")
                    ) {
                        Text("Continue with Google instead")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSending && !isVerifying,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            if (!isOnCodeStep) {
                Button(
                    onClick = {
                        val e164 = normalizedPreview
                        if (e164 == null) {
                            authState = PhoneAuthUiState.Error("Enter a valid mobile number (7–15 digits).")
                        } else {
                            sendPhoneVerificationCode(
                                context = context,
                                phoneNumberE164 = e164,
                                scope = scope,
                                linkToCurrentUser = isAlreadySignedIn,
                                onStateChange = { authState = it }
                            )
                        }
                    },
                    enabled = !isSending,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("phone_send_code_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (isSending) "Sending..." else "Send SMS Code")
                }
            } else {
                Button(
                    onClick = {
                        val vid = activeVerificationId ?: return@Button
                        val e164 = activePhoneE164 ?: return@Button
                        verifyPhoneSmsCode(
                            verificationId = vid,
                            smsCode = otpCode,
                            phoneNumberE164 = e164,
                            scope = scope,
                            linkToCurrentUser = isAlreadySignedIn,
                            onStateChange = { authState = it }
                        )
                    },
                    enabled = !isVerifying && otpCode.length == 6,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("phone_verify_code_button")
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        when {
                            isVerifying -> "Verifying..."
                            isAlreadySignedIn -> "Verify & Link"
                            else -> "Verify & Sign In"
                        }
                    )
                }
            }
        }
    )
}
