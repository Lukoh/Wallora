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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession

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
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFEE500),
                    contentColor = Color(0xFF191919),
                ),
            ) {
                ProviderCircleSymbol(symbol = "K", bg = Color(0xFF191919), fg = Color(0xFFFEE500))
                Spacer(Modifier.width(10.dp))
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
        AuthProvider.FACEBOOK -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1877F2),
                    contentColor = Color.White,
                ),
            ) {
                ProviderCircleSymbol(symbol = "f", bg = Color.White, fg = Color(0xFF1877F2))
                Spacer(Modifier.width(10.dp))
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
        AuthProvider.GOOGLE -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                ProviderCircleSymbol(symbol = "G", bg = Color(0xFF4285F4), fg = Color.White)
                Spacer(Modifier.width(10.dp))
                Text(text = text, fontWeight = FontWeight.SemiBold)
            }
        }
        AuthProvider.UNSPLASH_OAUTH -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF16181D),
                    contentColor = Color.White,
                ),
            ) {
                ProviderCircleSymbol(symbol = "U", bg = Color.White, fg = Color(0xFF16181D))
                Spacer(Modifier.width(10.dp))
                Text(text = text, fontWeight = FontWeight.Bold)
            }
        }
        AuthProvider.ID_PASSWORD -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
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
            .size(24.dp)
            .clip(CircleShape)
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
        shape = RoundedCornerShape(20.dp),
        color = if (authSession.isAuthenticated) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (authSession.isAuthenticated) {
                    authSession.displayName.ifBlank { authSession.loginId }
                } else {
                    "로그인"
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
