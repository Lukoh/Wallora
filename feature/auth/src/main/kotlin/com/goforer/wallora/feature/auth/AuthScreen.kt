package com.goforer.wallora.feature.auth

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.SocialSignUpProfile
import com.goforer.wallora.core.ui.component.SocialProviderButton
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthRouteScreen(
    initialTab: String = "SIGN_IN",
    onBackClick: () -> Unit,
    onAuthSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val session by viewModel.authSession.collectAsStateWithLifecycle()
    val cancel = { viewModel.cancel(); onBackClick() }
    androidx.activity.compose.BackHandler(onBack = cancel)
    LaunchedEffect(session.isAuthenticated) {
        if (session.isAuthenticated) onAuthSuccess()
    }

    LaunchedEffect(initialTab) {
        viewModel.setInitialTab(initialTab)
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AuthEffect.ShowMessage -> {
                    coroutineScope.launch { snackbarHostState.showSnackbar(effect.message) }
                }
                is AuthEffect.OpenCustomTab -> {
                    runCatching {
                        CustomTabsIntent.Builder()
                            .setShowTitle(true)
                            .build()
                            .launchUrl(context, Uri.parse(effect.url))
                    }.onFailure {
                        snackbarHostState.showSnackbar("Unable to open browser: ${it.localizedMessage}")
                    }
                }
                is AuthEffect.LaunchGoogleCredentialManager -> {
                    coroutineScope.launch {
                        GoogleCredentialHelper.requestGoogleIdProfile(
                            activityContext = context,
                            webClientId = effect.webClientId,
                            nonce = effect.nonce,
                        ).onSuccess { profile ->
                            viewModel.onSocialProfileVerified(
                                profile = profile,
                                nonce = effect.nonce,
                                forSignUpFormOnly = effect.forSignUpFormOnly,
                            )
                        }.onFailure { err ->
                            viewModel.onGoogleCancelled()
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Wallora Account & Unsplash Authentication",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = cancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = WalloraDesignSystem.spacing.extraLarge, vertical = WalloraDesignSystem.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.large),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.compact)) {
                    Text(
                        text = "Download HD Wallpapers & Set Phone Background",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Sign up with Google, Facebook, or KakaoTalk social authentication, then log in using your registered ID/password or social account to download wallpapers and customize your phone background.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AuthTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.onSelectTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AuthTab.entries.size,
                            ),
                        ) {
                            Text(tab.title, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (uiState.selectedTab == AuthTab.SIGN_IN) {
                item {
                    SignInSection(
                        identifier = uiState.signInIdentifier,
                        password = uiState.signInPassword,
                        isLoading = uiState.isLoading,
                        onIdentifierChange = viewModel::onSignInIdentifierChange,
                        onPasswordChange = viewModel::onSignInPasswordChange,
                        onSubmitIdPassword = viewModel::onSubmitIdPasswordSignIn,
                        onSocialLoginClick = { provider ->
                            viewModel.onSocialButtonClicked(
                                provider = provider,
                                forSignUpFormOnly = false,
                            )
                        },
                    )
                }
            } else {
                item {
                    SignUpSection(
                        uiState = uiState,
                        onSocialVerifyClick = { provider ->
                            viewModel.onSocialButtonClicked(
                                provider = provider,
                                forSignUpFormOnly = true,
                            )
                        },
                        onQuickSocialDirectSignUpClick = { provider ->
                            viewModel.onSocialButtonClicked(
                                provider = provider,
                                forSignUpFormOnly = false,
                            )
                        },
                        onLoginIdChange = viewModel::onSignUpLoginIdChange,
                        onEmailChange = viewModel::onSignUpEmailChange,
                        onDisplayNameChange = viewModel::onSignUpDisplayNameChange,
                        onPasswordChange = viewModel::onSignUpPasswordChange,
                        onPasswordConfirmChange = viewModel::onSignUpPasswordConfirmChange,
                        onSubmitSignUp = viewModel::onSubmitSignUp,
                        onOpenUnsplashOfficialJoin = viewModel::onOpenUnsplashOfficialJoinWeb,
                    )
                }
            }
        }
    }

    // Social authentication dialog (supports testing Google/Facebook/Kakao auth flow in dev environments without OAuth console keys)
    uiState.socialDialogPrompt?.let { prompt ->
        SocialAuthInteractiveDialog(
            prompt = prompt,
            onDismiss = viewModel::onDismissSocialDialog,
            onConfirmProfile = { profile ->
                viewModel.onSocialProfileVerified(
                    profile = profile,
                    forSignUpFormOnly = prompt.forSignUpFormOnly,
                )
            },
        )
    }
}

@Composable
private fun SignInSection(
    identifier: String,
    password: String,
    isLoading: Boolean,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmitIdPassword: () -> Unit,
    onSocialLoginClick: (AuthProvider) -> Unit,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.semiLarge)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
            ) {
                Text(
                    text = "Sign in with your registered ID / Password",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = identifier,
                    onValueChange = onIdentifierChange,
                    label = { Text("ID or Email") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = "Toggle password visibility",
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = onSubmitIdPassword,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WalloraDesignSystem.spacing.buttonHeight),
                    shape = WalloraDesignSystem.shapes.button,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(WalloraDesignSystem.spacing.extraLarge))
                    } else {
                        Text("Sign In with ID / Password", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text = "Or sign in with registered Social / Unsplash authentication",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }

        SocialProviderButton(
            provider = AuthProvider.KAKAO,
            text = "Sign in with KakaoTalk",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.KAKAO) },
        )

        SocialProviderButton(
            provider = AuthProvider.GOOGLE,
            text = "Sign in with Google",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.GOOGLE) },
        )

        SocialProviderButton(
            provider = AuthProvider.FACEBOOK,
            text = "Sign in with Facebook",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.FACEBOOK) },
        )

        SocialProviderButton(
            provider = AuthProvider.UNSPLASH_OAUTH,
            text = "Sign in with official Unsplash OAuth 2.0",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.UNSPLASH_OAUTH) },
        )
    }
}

@Composable
private fun SignUpSection(
    uiState: AuthUiState,
    onSocialVerifyClick: (AuthProvider) -> Unit,
    onQuickSocialDirectSignUpClick: (AuthProvider) -> Unit,
    onLoginIdChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordConfirmChange: (String) -> Unit,
    onSubmitSignUp: () -> Unit,
    onOpenUnsplashOfficialJoin: () -> Unit,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.large)) {
        // Step 1: SNS Social Verification
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.gridSpacing),
            ) {
                Text(
                    text = "Step 1. SNS Social Account Authentication (Google · Facebook · KakaoTalk)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Complete identity verification with your preferred SNS to link it with your ID/Password below, allowing you to sign in using either method.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                uiState.verifiedSocialProfile?.let { verified ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = WalloraDesignSystem.shapes.chip,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.medium, vertical = WalloraDesignSystem.spacing.medium),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "${verified.provider.label} Completed",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "${verified.displayName} (${verified.email})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

                SocialProviderButton(
                    provider = AuthProvider.KAKAO,
                    text = "Authenticate with KakaoTalk",
                    onClick = { onSocialVerifyClick(AuthProvider.KAKAO) },
                )
                SocialProviderButton(
                    provider = AuthProvider.GOOGLE,
                    text = "Authenticate with Google",
                    onClick = { onSocialVerifyClick(AuthProvider.GOOGLE) },
                )
                SocialProviderButton(
                    provider = AuthProvider.FACEBOOK,
                    text = "Authenticate with Facebook",
                    onClick = { onSocialVerifyClick(AuthProvider.FACEBOOK) },
                )

                TextButton(
                    onClick = {
                        val target = uiState.verifiedSocialProfile?.provider ?: AuthProvider.KAKAO
                        onQuickSocialDirectSignUpClick(target)
                    },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Quick sign up / sign in with social authentication only →")
                }
            }
        }

        // Step 2: Set ID & Password linked to the Social Auth & Unsplash account
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
            ) {
                Text(
                    text = "Step 2. Set Login ID and Password",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = uiState.signUpLoginId,
                    onValueChange = onLoginIdChange,
                    label = { Text("Wallora Login ID (3+ characters)") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpDisplayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text("Nickname / Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpEmail,
                    onValueChange = onEmailChange,
                    readOnly = true,
                    label = { Text("Email") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpPassword,
                    onValueChange = onPasswordChange,
                    label = { Text("Password (6+ characters)") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = null,
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpPasswordConfirm,
                    onValueChange = onPasswordConfirmChange,
                    label = { Text("Confirm Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = onSubmitSignUp,
                    enabled = !uiState.isLoading && uiState.verifiedSocialProfile != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WalloraDesignSystem.spacing.buttonHeightLarge),
                    shape = WalloraDesignSystem.shapes.button,
                ) {
                    Text("Complete Sign Up & Sign In", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Official Unsplash Web Join Option
        OutlinedButton(
            onClick = onOpenUnsplashOfficialJoin,
            modifier = Modifier
                .fillMaxWidth()
                .height(WalloraDesignSystem.spacing.buttonHeightSmall),
            shape = WalloraDesignSystem.shapes.button,
        ) {
            Icon(Icons.Default.OpenInBrowser, contentDescription = null)
            Spacer(Modifier.size(WalloraDesignSystem.spacing.small))
            Text("Open Official Unsplash Join Page (unsplash.com/join)")
        }
    }
}

@Composable
private fun SocialAuthInteractiveDialog(
    prompt: SocialDialogPrompt,
    onDismiss: () -> Unit,
    onConfirmProfile: (SocialSignUpProfile) -> Unit,
) {
    val defaultDomain = when (prompt.provider) {
        AuthProvider.KAKAO -> "kakao.com"
        AuthProvider.GOOGLE -> "gmail.com"
        AuthProvider.FACEBOOK -> "facebook.com"
        else -> "unsplash.com"
    }
    var email by rememberSaveable(prompt.provider) {
        mutableStateOf("wallora_user@$defaultDomain")
    }
    var nickname by rememberSaveable(prompt.provider) {
        mutableStateOf("${prompt.provider.badgeText} User")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Development Demo · ${prompt.provider.label}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.gridSpacing)) {
                Text(
                    text = "This is a virtual test account for development. No actual social authentication occurs. Do not enter personal information.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("${prompt.provider.badgeText} Account Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmail = email.trim().ifBlank { "user@$defaultDomain" }
                    onConfirmProfile(
                        SocialSignUpProfile(
                            provider = prompt.provider,
                            providerUserId = "${prompt.provider.name.lowercase()}_${cleanEmail.hashCode()}",
                            email = cleanEmail,
                            displayName = nickname.trim().ifBlank { cleanEmail.substringBefore("@") },
                        )
                    )
                }
            ) {
                Text("Use Test Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
