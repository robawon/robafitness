package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.theme.ElectricGreen
import kotlinx.coroutines.Job

private enum class AuthMode {
    LOGIN,
    SIGN_UP
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var autoSignInJob by remember { mutableStateOf<Job?>(null) }

    // Pressing back on Sign Up returns smoothly to Log In
    BackHandler(enabled = authMode == AuthMode.SIGN_UP) {
        authMode = AuthMode.LOGIN
        errorMsg = null
    }

    LaunchedEffect(Unit) {
        autoSignInJob = attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Wait for interactive Google Sign-In */ }
        )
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
                            Color(0xBB0C0E11),
                            Color(0x770C0E11),
                            Color(0xE80C0E11),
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
            }

            Spacer(Modifier.height(28.dp))

            // Elevated Auth Card with Log In / Sign Up Switcher
            Surface(
                color = Color(0xE614171C),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF2D3441), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Segmented Tab Switcher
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

                    // Dynamic Page Content for Log In vs Sign Up
                    AnimatedContent(
                        targetState = authMode,
                        transitionSpec = {
                            if (targetState == AuthMode.SIGN_UP) {
                                (fadeIn() + slideInHorizontally { it / 4 }) togetherWith
                                    (fadeOut() + slideOutHorizontally { -it / 4 })
                            } else {
                                (fadeIn() + slideInHorizontally { -it / 4 }) togetherWith
                                    (fadeOut() + slideOutHorizontally { it / 4 })
                            }
                        },
                        label = "auth_mode_content"
                    ) { mode ->
                        if (mode == AuthMode.LOGIN) {
                            LoginPageContent()
                        } else {
                            SignUpPageContent()
                        }
                    }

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

                    // Primary Google Auth CTA (Provisioned Provider)
                    Button(
                        onClick = {
                            autoSignInJob?.cancel()
                            autoSignInJob = null
                            errorMsg = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                onAuthCancelled = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag(if (authMode == AuthMode.LOGIN) "login_google_button" else "signup_google_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricGreen,
                            contentColor = Color(0xFF0A1405)
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color(0xFF0A1405),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = if (authMode == AuthMode.LOGIN) {
                                    "Log in with Google"
                                } else {
                                    "Sign up with Google"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    // Provider Info Note
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1A1E25))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Authentication information",
                            tint = ElectricGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Uses secure Google Sign-In. Email/password auth is not enabled on this backend and can be configured in the Firebase Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB4BDCB)
                        )
                    }

                    HorizontalDivider(color = Color(0xFF2D3441))

                    // Switch Between Log In and Sign Up
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (authMode == AuthMode.LOGIN) "New to RobaFitness?" else "Already have an account?",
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

            Spacer(Modifier.height(16.dp))

            // Footer Security & Disclaimer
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
                    text = "Private per-user cloud sync • Wellness guidance only",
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

@Composable
private fun LoginPageContent() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Welcome back",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White
        )
        Text(
            text = "Log in to pick up right where you left off — your workouts, calorie logs, personal records, and AI Coach history stay synced.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB4BDCB)
        )
        Spacer(Modifier.height(2.dp))
        AuthFeatureRow(Icons.Rounded.FitnessCenter, "Resume today's workout & active timers")
        AuthFeatureRow(Icons.Rounded.Restaurant, "Check daily macros & hydration goals")
        AuthFeatureRow(Icons.Rounded.AutoAwesome, "Continue chatting with RobaCoach AI")
    }
}

@Composable
private fun SignUpPageContent() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = ElectricGreen.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = "START YOUR JOURNEY",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricGreen,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Text(
            text = "Create your account",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White
        )
        Text(
            text = "After signing up with Google, you'll complete a quick 3-step setup to personalize your calorie targets, workout plan, and local foods.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB4BDCB)
        )
        Spacer(Modifier.height(2.dp))
        AuthBullet("1. Choose your goal, height, weight & activity")
        AuthBullet("2. Pick gym or home gear & training schedule")
        AuthBullet("3. Set your city, budget & everyday local foods")
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ElectricGreen,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFDDE3EC)
        )
    }
}

@Composable
private fun AuthBullet(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = ElectricGreen,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFDDE3EC)
        )
    }
}
