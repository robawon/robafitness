package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.ui.theme.ElectricGreen

private enum class AuthMode {
    LOGIN,
    SIGN_UP
}

@Composable
fun AuthScreen(
    defaultName: String = "",
    defaultEmail: String = "",
    onLocalAuthSuccess: (name: String, email: String) -> Unit,
    onGoogleAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var fullName by remember { mutableStateOf(defaultName) }
    var email by remember { mutableStateOf(defaultEmail) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = authMode == AuthMode.SIGN_UP) {
        authMode = AuthMode.LOGIN
        errorMsg = null
    }

    fun submitLocalAuth() {
        focusManager.clearFocus()
        val trimmedName = fullName.trim()
        val trimmedEmail = email.trim()

        if (authMode == AuthMode.SIGN_UP && trimmedName.isEmpty()) {
            errorMsg = "Please enter your name to create your account."
            return
        }
        if (trimmedEmail.isNotEmpty() && (!trimmedEmail.contains("@") || !trimmedEmail.contains("."))) {
            errorMsg = "Please enter a valid email address, or leave it blank."
            return
        }

        errorMsg = null
        val resolvedName = trimmedName.ifBlank {
            trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Athlete" }
        }
        onLocalAuthSuccess(resolvedName, trimmedEmail)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E11))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_welcome),
            contentDescription = "Athletic silhouette preparing to train",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xC20C0E11),
                            Color(0x880C0E11),
                            Color(0xEC0C0E11),
                            Color(0xFF0C0E11)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand Top Bar
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = ElectricGreen,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "RobaFitness logo",
                            tint = Color(0xFF0A1405),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ROBAFITNESS",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Train Smarter. Eat Better.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricGreen
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Main Auth Card
            Surface(
                color = Color(0xEB14171C),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF2D3441), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Log In / Sign Up Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0C0E11))
                            .padding(4.dp)
                    ) {
                        AuthModeTab(
                            label = "Log In",
                            selected = authMode == AuthMode.LOGIN,
                            onClick = {
                                authMode = AuthMode.LOGIN
                                errorMsg = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_login")
                        )
                        AuthModeTab(
                            label = "Sign Up",
                            selected = authMode == AuthMode.SIGN_UP,
                            onClick = {
                                authMode = AuthMode.SIGN_UP
                                errorMsg = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_signup")
                        )
                    }

                    AnimatedContent(
                        targetState = authMode,
                        transitionSpec = {
                            if (targetState == AuthMode.SIGN_UP) {
                                (fadeIn() + slideInHorizontally { it / 5 }) togetherWith
                                    (fadeOut() + slideOutHorizontally { -it / 5 })
                            } else {
                                (fadeIn() + slideInHorizontally { -it / 5 }) togetherWith
                                    (fadeOut() + slideOutHorizontally { it / 5 })
                            }
                        },
                        label = "auth_mode_header"
                    ) { mode ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (mode == AuthMode.LOGIN) "Welcome back" else "Create your account",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = if (mode == AuthMode.LOGIN) {
                                    "Enter your name or email to jump right into RobaFitness on this device."
                                } else {
                                    "Start training immediately on this device. Google Sign-In is optional for cloud backup."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB4BDCB)
                            )
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricGreen,
                        unfocusedBorderColor = Color(0xFF3A4252),
                        focusedLabelColor = ElectricGreen,
                        unfocusedLabelColor = Color(0xFF9AA3B2),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = ElectricGreen,
                        focusedLeadingIconColor = ElectricGreen,
                        unfocusedLeadingIconColor = Color(0xFF9AA3B2),
                        focusedContainerColor = Color(0xFF0E1116),
                        unfocusedContainerColor = Color(0xFF0E1116)
                    )

                    if (authMode == AuthMode.SIGN_UP) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                errorMsg = null
                            },
                            label = { Text("Full name") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMsg = null
                        },
                        label = {
                            Text(
                                if (authMode == AuthMode.LOGIN) "Email or name (optional)" else "Email (optional)"
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (authMode == AuthMode.SIGN_UP) KeyboardType.Email else KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLocalAuth() }),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    if (errorMsg != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFB4AB),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Primary Local Entry Button (Always works without Google)
                    Button(
                        onClick = { submitLocalAuth() },
                        enabled = !isGoogleLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag(if (authMode == AuthMode.LOGIN) "login_continue_button" else "signup_continue_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricGreen,
                            contentColor = Color(0xFF0A1405)
                        )
                    ) {
                        Text(
                            text = if (authMode == AuthMode.LOGIN) "Log In & Enter App" else "Create Account & Start",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    // Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF2D3441))
                        Text(
                            text = "  OR OPTIONAL  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7D8696)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF2D3441))
                    }

                    // Optional Google Sign-In for Cloud Sync
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            errorMsg = null
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onGoogleAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMsg = "$msg You can still use the button above to enter locally."
                                },
                                onAuthCancelled = { msg ->
                                    isGoogleLoading = false
                                    errorMsg = "${msg ?: "Google Sign-In was cancelled."} You can still continue locally above."
                                }
                            )
                        },
                        enabled = !isGoogleLoading,
                        border = BorderStroke(1.dp, Color(0xFF3A4252)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_optional_button")
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ElectricGreen,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Continue with Google (Cloud Sync)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1A1E25))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Account mode info",
                            tint = ElectricGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Normal login saves your data on this device. Connect Google anytime in Settings for cloud sync. Cloud email/password auth can be enabled in the Firebase Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB4BDCB)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (authMode == AuthMode.LOGIN) "New here?" else "Already started?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB4BDCB)
                        )
                        TextButton(
                            onClick = {
                                authMode = if (authMode == AuthMode.LOGIN) AuthMode.SIGN_UP else AuthMode.LOGIN
                                errorMsg = null
                            },
                            modifier = Modifier.testTag("auth_switch_mode_button")
                        ) {
                            Text(
                                text = if (authMode == AuthMode.LOGIN) "Create account" else "Log in",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ElectricGreen
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = "Private and secure",
                    tint = Color(0xFF7D8696),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Local & optional cloud sync • Wellness guidance only",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7D8696),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ElectricGreen else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color(0xFF0A1405) else Color(0xFF9AA3B2)
            )
        }
    }
}
