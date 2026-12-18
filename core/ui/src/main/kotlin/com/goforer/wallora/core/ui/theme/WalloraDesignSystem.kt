package com.goforer.wallora.core.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class WalloraSpacing(
    val none: Dp = 0.dp,
    val borderThin: Dp = 1.dp,
    val micro: Dp = 2.dp,
    val nano: Dp = 3.dp,
    val extraSmall: Dp = 4.dp,
    val compactSmall: Dp = 5.dp,
    val compact: Dp = 6.dp,
    val small: Dp = 8.dp,
    val chipHorizontalPadding: Dp = 9.dp,
    val gridSpacing: Dp = 10.dp,
    val dialogSpacing: Dp = 11.dp,
    val medium: Dp = 12.dp,
    val iconSmall: Dp = 13.dp,
    val semiLarge: Dp = 14.dp,
    val iconExtraSmall: Dp = 15.dp,
    val large: Dp = 16.dp,
    val iconMedium: Dp = 18.dp,
    val extraLarge: Dp = 20.dp,
    val avatarSmall: Dp = 22.dp,
    val huge: Dp = 24.dp,
    val iconLarge: Dp = 24.dp,
    val extraHuge: Dp = 28.dp,
    val mega: Dp = 32.dp,
    val actionButtonSize: Dp = 34.dp,
    val iconButtonMedium: Dp = 36.dp,
    val avatarMedium: Dp = 38.dp,
    val buttonHeightSmall: Dp = 48.dp,
    val buttonHeight: Dp = 50.dp,
    val buttonHeightLarge: Dp = 52.dp,
    val avatarLarge: Dp = 56.dp,
    val previewOverlayTopPadding: Dp = 84.dp,
    val gridMinSize: Dp = 160.dp,
    val heroBannerHeight: Dp = 240.dp,
    val dialogMaxWidth: Dp = 420.dp,
)

@Immutable
data class WalloraShapes(
    val card: Shape = RoundedCornerShape(20.dp),
    val heroCard: Shape = RoundedCornerShape(24.dp),
    val button: Shape = RoundedCornerShape(14.dp),
    val chip: Shape = RoundedCornerShape(10.dp),
    val badge: Shape = RoundedCornerShape(8.dp),
    val pill: Shape = CircleShape,
)

@Immutable
data class WalloraColors(
    val goldBookmark: Color = Color(0xFFFFD166),
    val heartRed: Color = Color(0xFFFF6B81),
    val rankGold: Color = Color(0xFFFFD700),
    val rankOrange: Color = Color(0xFFFFA500),
    val rankSilver: Color = Color(0xFFE0E0E0),
    val rankBronze: Color = Color(0xFFCD7F32),
    val overlayBackground: Color = Color.Black.copy(alpha = 0.55f),
    val scrimDark: Color = Color.Black.copy(alpha = 0.85f),
    val kakaoContainer: Color = Color(0xFFFEE500),
    val kakaoContent: Color = Color(0xFF191919),
    val facebookContainer: Color = Color(0xFF1877F2),
    val googleBlue: Color = Color(0xFF4285F4),
    val unsplashBlack: Color = Color(0xFF16181D),
)

val LocalWalloraSpacing = staticCompositionLocalOf { WalloraSpacing() }
val LocalWalloraShapes = staticCompositionLocalOf { WalloraShapes() }
val LocalWalloraColors = staticCompositionLocalOf { WalloraColors() }

object WalloraDesignSystem {
    val spacing: WalloraSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalWalloraSpacing.current

    val shapes: WalloraShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalWalloraShapes.current

    val colors: WalloraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWalloraColors.current
}
