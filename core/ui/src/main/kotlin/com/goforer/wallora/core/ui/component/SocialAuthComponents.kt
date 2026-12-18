package com.goforer.wallora.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem

@Composable
fun SocialProviderButton(
    provider: AuthProvider,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    when (provider) {
        AuthProvider.KAKAO -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(WalloraDesignSystem.spacing.buttonHeight),
                shape = WalloraDesignSystem.shapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WalloraDesignSystem.colors.kakaoContainer,
                    contentColor = WalloraDesignSystem.colors.kakaoContent,
                ),
            ) {
                ProviderCircleSymbol(symbol = "K", bg = WalloraDesignSystem.colors.kakaoContent, fg = WalloraDesignSystem.colors.kakaoContainer)
                Spacer(Modifier.width(WalloraDesignSystem.spacing.small))
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
        AuthProvider.FACEBOOK -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(WalloraDesignSystem.spacing.buttonHeight),
                shape = WalloraDesignSystem.shapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WalloraDesignSystem.colors.facebookContainer,
                    contentColor = Color.White,
                ),
            ) {
                ProviderCircleSymbol(symbol = "f", bg = Color.White, fg = WalloraDesignSystem.colors.facebookContainer)
                Spacer(Modifier.width(WalloraDesignSystem.spacing.small))
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
        AuthProvider.GOOGLE -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(WalloraDesignSystem.spacing.buttonHeight),
                shape = WalloraDesignSystem.shapes.button,
                border = BorderStroke(WalloraDesignSystem.spacing.borderThin, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                ProviderCircleSymbol(symbol = "G", bg = WalloraDesignSystem.colors.googleBlue, fg = Color.White)
                Spacer(Modifier.width(WalloraDesignSystem.spacing.small))
                Text(text = text, fontWeight = FontWeight.SemiBold)
            }
        }
        AuthProvider.UNSPLASH_OAUTH -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(WalloraDesignSystem.spacing.buttonHeight),
                shape = WalloraDesignSystem.shapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WalloraDesignSystem.colors.unsplashBlack,
                    contentColor = Color.White,
                ),
            ) {
                ProviderCircleSymbol(symbol = "U", bg = Color.White, fg = WalloraDesignSystem.colors.unsplashBlack)
                Spacer(Modifier.width(WalloraDesignSystem.spacing.small))
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
        AuthProvider.ID_PASSWORD -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(WalloraDesignSystem.spacing.buttonHeight),
                shape = WalloraDesignSystem.shapes.button,
            ) {
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProviderCircleSymbol(
    symbol: String,
    bg: Color,
    fg: Color,
) {
    Box(
        modifier = Modifier
            .size(WalloraDesignSystem.spacing.huge)
            .clip(WalloraDesignSystem.shapes.pill)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun TopBarAuthStatusChip(
    authSession: AuthSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = WalloraDesignSystem.shapes.card,
        color = if (authSession.isAuthenticated) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = modifier
            .clip(WalloraDesignSystem.shapes.card)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.gridSpacing, vertical = WalloraDesignSystem.spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.compactSmall),
        ) {
            Icon(
                imageVector = if (authSession.isAuthenticated) {
                    Icons.Default.VerifiedUser
                } else {
                    Icons.Default.AccountCircle
                },
                contentDescription = null,
                tint = if (authSession.isAuthenticated) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(WalloraDesignSystem.spacing.large),
            )
            Text(
                text = if (authSession.isAuthenticated) {
                    authSession.displayName.ifBlank { authSession.loginId }
                } else {
                    "Sign In"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (authSession.isAuthenticated) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
