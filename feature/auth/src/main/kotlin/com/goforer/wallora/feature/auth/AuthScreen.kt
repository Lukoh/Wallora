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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.SocialSignUpProfile
import com.goforer.wallora.core.ui.component.SocialProviderButton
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
                        snackbarHostState.showSnackbar("브라우저를 열 수 없습니다: ${it.localizedMessage}")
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
                        text = "Wallora 계정 및 Unsplash 인증",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = cancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로가기",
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "고화질 배경화면 다운로드 & 휴대폰 적용",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "구글·Facebook·카카오톡 소셜 인증으로 회원가입한 뒤, 가입한 ID/비밀번호 또는 소셜 인증으로 로그인하여 배경화면을 다운로드하고 휴대폰 배경화면을 변경하세요.",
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

    // 소셜 인증 시트 (OAuth 콘솔 키 미설정 개발 환경에서도 Google/Facebook/Kakao 인증 전 과정 실행 지원)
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "회원가입한 ID / Password로 로그인",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = identifier,
                    onValueChange = onIdentifierChange,
                    label = { Text("아이디(ID) 또는 이메일") },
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
                    label = { Text("비밀번호 (Password)") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = "비밀번호 표시 전환",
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
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("ID / 비밀번호로 로그인", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text = "또는 가입한 소셜 · Unsplash 인증으로 로그인",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }

        SocialProviderButton(
            provider = AuthProvider.KAKAO,
            text = "카카오톡 소셜 인증으로 로그인",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.KAKAO) },
        )

        SocialProviderButton(
            provider = AuthProvider.GOOGLE,
            text = "Google 계정으로 로그인",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.GOOGLE) },
        )

        SocialProviderButton(
            provider = AuthProvider.FACEBOOK,
            text = "Facebook 계정으로 로그인",
            enabled = !isLoading,
            onClick = { onSocialLoginClick(AuthProvider.FACEBOOK) },
        )

        SocialProviderButton(
            provider = AuthProvider.UNSPLASH_OAUTH,
            text = "Unsplash 공식 OAuth 2.0 로그인",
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

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Step 1: SNS Social Verification
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Step 1. SNS 소셜 계정 인증 (구글 · Facebook · 카카오톡)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "원하는 SNS로 본인 인증을 완료하면 아래 ID/Password 가입 정보에 연동되어, 이후 ID/Password 또는 해당 SNS 인증 어느 쪽으로든 로그인할 수 있습니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                uiState.verifiedSocialProfile?.let { verified ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "${verified.provider.label} 완료",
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
                    text = "카카오톡으로 소셜 인증하기",
                    onClick = { onSocialVerifyClick(AuthProvider.KAKAO) },
                )
                SocialProviderButton(
                    provider = AuthProvider.GOOGLE,
                    text = "Google 계정으로 소셜 인증하기",
                    onClick = { onSocialVerifyClick(AuthProvider.GOOGLE) },
                )
                SocialProviderButton(
                    provider = AuthProvider.FACEBOOK,
                    text = "Facebook으로 소셜 인증하기",
                    onClick = { onSocialVerifyClick(AuthProvider.FACEBOOK) },
                )

                TextButton(
                    onClick = {
                        val target = uiState.verifiedSocialProfile?.provider ?: AuthProvider.KAKAO
                        onQuickSocialDirectSignUpClick(target)
                    },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("비밀번호 설정 없이 소셜 인증만으로 1초 가입/로그인 →")
                }
            }
        }

        // Step 2: Set ID & Password linked to the Social Auth & Unsplash account
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Step 2. 로그인 ID 및 Password 설정",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = uiState.signUpLoginId,
                    onValueChange = onLoginIdChange,
                    label = { Text("Wallora 로그인 ID (영문·숫자 등 3자 이상)") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpDisplayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text("닉네임 / 이름") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpEmail,
                    onValueChange = onEmailChange,
                    readOnly = true,
                    label = { Text("이메일") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.signUpPassword,
                    onValueChange = onPasswordChange,
                    label = { Text("비밀번호 (6자 이상)") },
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
                    label = { Text("비밀번호 확인") },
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
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("회원가입 완료 및 로그인", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Official Unsplash Web Join Option
        OutlinedButton(
            onClick = onOpenUnsplashOfficialJoin,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Default.OpenInBrowser, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Unsplash 공식 웹사이트(unsplash.com/join) 가입 열기")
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
        mutableStateOf("${prompt.provider.badgeText} 사용자")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "개발용 데모 · ${prompt.provider.label}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "개발용 가상 계정입니다. 실제 소셜 인증은 진행되지 않습니다. 개인 정보는 입력하지 마세요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("${prompt.provider.badgeText} 계정 이메일") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("프로필 이름") },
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
                Text("테스트 계정 사용")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}
