package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.viewmodel.AuthUiState

@Composable
fun AuthScreen(
    authState: AuthUiState,
    isSubmitting: Boolean,
    onSetupProfile: (farmerName: String, farmName: String, pin: String) -> Unit,
    onUnlockPin: (pin: String) -> Unit,
    onSwitchToSetup: () -> Unit,
    onReturnToPin: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val setupInitial = authState as? AuthUiState.SetupRequired
    var farmerName by remember(setupInitial?.initialFarmerName) {
        mutableStateOf(setupInitial?.initialFarmerName.orEmpty())
    }
    var farmName by remember(setupInitial?.initialFarmName) {
        mutableStateOf(setupInitial?.initialFarmName.orEmpty())
    }
    var pin by remember(authState::class) { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }

    val errorMessage = when (authState) {
        is AuthUiState.SetupRequired -> authState.errorMessage
        is AuthUiState.PinRequired -> authState.errorMessage
        else -> null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(178.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_kharif_banner),
                    contentDescription = stringResource(R.string.cd_kharif_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "2027–2028 FARMING GUIDANCE BOOK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "KrishiPlan",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Text(
                        text = "Simple 4-digit PIN access to track your Kharif 2027 & Rabi 2027–28 schedule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                when (authState) {
                    is AuthUiState.SetupRequired -> {
                        Text(
                            text = "Quick Farmer Setup",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enter only your basic details and a 4-digit PIN. No email or mobile verification needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = farmerName,
                            onValueChange = {
                                farmerName = it
                                onClearError()
                            },
                            label = { Text("Farmer Name") },
                            placeholder = { Text("e.g. Ramesh Patil") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_display_name_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = farmName,
                            onValueChange = {
                                farmName = it
                                onClearError()
                            },
                            label = { Text("Farm / Village Name (Optional)") },
                            placeholder = { Text("e.g. Green Valley Plot") },
                            leadingIcon = { Icon(Icons.Filled.Agriculture, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_farm_name_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        PinInputField(
                            pin = pin,
                            pinVisible = pinVisible,
                            onPinChange = { next ->
                                pin = next
                                onClearError()
                            },
                            onToggleVisible = { pinVisible = !pinVisible }
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorNoticeBox(errorMessage)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { onSetupProfile(farmerName, farmName, pin) },
                            enabled = !isSubmitting,
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_submit_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Save & Open Guidance Book")
                        }

                        if (authState.canReturnToPin) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = onReturnToPin,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Back to 4-Digit PIN Login")
                            }
                        }
                    }

                    is AuthUiState.PinRequired -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Welcome back, ${authState.farmerName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${authState.farmName} · 2027–28 Crop Plan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        PinInputField(
                            pin = pin,
                            pinVisible = pinVisible,
                            onPinChange = { next ->
                                pin = next
                                onClearError()
                            },
                            onToggleVisible = { pinVisible = !pinVisible }
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorNoticeBox(errorMessage)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { onUnlockPin(pin) },
                            enabled = !isSubmitting,
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_submit_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Unlock My Guidance Book")
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = onSwitchToSetup,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Update Basic Details / Change 4-Digit PIN")
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun PinInputField(
    pin: String,
    pinVisible: Boolean,
    onPinChange: (String) -> Unit,
    onToggleVisible: () -> Unit
) {
    OutlinedTextField(
        value = pin,
        onValueChange = { raw ->
            onPinChange(raw.filter { it.isDigit() }.take(4))
        },
        label = { Text("4-Digit PIN Password") },
        placeholder = { Text("Enter 4 numbers (e.g. 1234)") },
        leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (pinVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (pinVisible) "Hide PIN" else "Show PIN"
                )
            }
        },
        visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_pin_input")
    )
}

@Composable
private fun ErrorNoticeBox(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
