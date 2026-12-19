package com.example.ecosystem.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.example.ecosystem.presentation.analytics.logScreenView
import com.example.ecosystem.presentation.components.CampusArt
import com.example.ecosystem.presentation.components.CampusBrand
import com.example.ecosystem.presentation.theme.EcoSystemTheme
import com.example.ecosystem.presentation.viewmodel.AuthUiState
import com.example.ecosystem.presentation.viewmodel.AuthViewModel
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun AuthRoute(onAuthenticated: () -> Unit) {
    val activity = LocalActivity.current as? ComponentActivity
        ?: error("Authentication requires a ComponentActivity")
    val viewModel: AuthViewModel = koinViewModel(viewModelStoreOwner = activity)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val analytics: FirebaseAnalytics = koinInject()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onAuthenticated() }

    LaunchedEffect(uiState.isAuthenticated) {
        if (uiState.isAuthenticated) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onAuthenticated()
            }
        }
    }
    LaunchedEffect(Unit) {
        analytics.logScreenView("login")
    }

    AuthScreen(
        uiState = uiState,
        onSignIn = viewModel::signIn,
        onSignUp = viewModel::signUp,
        onModeChange = viewModel::clearError
    )
}

@Composable
fun AuthScreen(
    uiState: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onModeChange: () -> Unit = {}
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    var register by rememberSaveable { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    val busy = uiState.isLoading || uiState.isAuthenticated
    val submit: () -> Unit = {
        focus.clearFocus()
        if (!busy) {
            if (register) onSignUp(email, password) else onSignIn(email, password)
        }
    }

    Surface(modifier.fillMaxSize(), color = colors.surface) {
        Column(
            modifier = Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(Modifier.widthIn(max = 500.dp).fillMaxWidth().padding(22.dp)) {
                CampusBrand()
                Spacer(Modifier.height(20.dp))
                CampusArt()
                Spacer(Modifier.height(26.dp))
                Text(if (register) "Create account" else "Welcome back", style = MaterialTheme.typography.headlineLarge)
                Text(
                    if (register) "Join the KBTU carpool community." else "Sign in to share a ride to campus.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                )
                val fields = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = colors.outline.copy(alpha = 0.28f),
                    unfocusedContainerColor = colors.background
                )
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !busy,
                    label = { Text("Email address") },
                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    shape = MaterialTheme.shapes.medium, colors = fields
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !busy,
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                if (reveal) "Hide password" else "Show password")
                        }
                    },
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = MaterialTheme.shapes.medium, colors = fields
                )
                if (register) {
                    Text("Use at least 6 characters.", Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                uiState.errorMessage?.let {
                    Text(it, Modifier.padding(top = 10.dp), color = colors.error, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(24.dp))
                Button(onClick = submit, enabled = !busy, shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 55.dp)) {
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else {
                        Text(if (register) "Create account" else "Sign in", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(20.dp))
                    }
                }
                TextButton(
                    enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
                    onClick = {
                        register = !register
                        reveal = false
                        onModeChange()
                    }
                ) {
                    Text(if (register) "Already registered? Sign in" else "New here? Create account")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthScreenPreview() {
    EcoSystemTheme {
        AuthScreen(uiState = AuthUiState(), onSignIn = { _, _ -> }, onSignUp = { _, _ -> })
    }
}
