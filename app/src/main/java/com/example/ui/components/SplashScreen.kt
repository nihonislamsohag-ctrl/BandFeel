package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BengaliFamily
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedMagenta
import com.example.ui.theme.LedOrangeEnd
import com.example.ui.theme.LedOrangeStart
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Opening full-screen welcome image requested by the user (displays first on app launch).
 * Auto-advances smoothly after 2.2 seconds, or tap anywhere to continue immediately.
 */
@Composable
fun BandFeelWelcomeImageOverlay(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        delay(2200L)
        onFinish()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinish,
            )
            .testTag("welcome_image_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.bandfeel_welcome),
            contentDescription = stringResource(R.string.cd_bandfeel_welcome),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp),
        )
    }
}

@Composable
fun BandFeelSplashScreen(
    onEnterStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.86f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "logoScale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF1F2430), Color(0xFF0E1015), ChassisBlack),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle glowing rainbow halo behind the logo matching BandFeel brand
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF1565C0).copy(alpha = 0.14f),
                            LedCyan.copy(alpha = 0.08f),
                            LedOrangeStart.copy(alpha = 0.12f),
                            LedMagenta.copy(alpha = 0.14f),
                        ),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            // User's uploaded BandFeel Logo Image in crisp studio frame
            Box(
                modifier = Modifier
                    .fillMaxHeight(0.86f)
                    .aspectRatio(1f)
                    .scale(logoScale)
                    .shadow(22.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(LedCyan, LedOrangeStart, LedMagenta)),
                        shape = RoundedCornerShape(24.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.bandfeel_logo),
                    contentDescription = stringResource(R.string.cd_bandfeel_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                )
            }

            Spacer(Modifier.width(30.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "BandFeel",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 40.sp,
                    color = TextPrimary,
                )
                Text(
                    text = "Niyon Islam Sohag",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = LedCyan,
                    letterSpacing = 0.6.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "বাজনার অ্যাপ • Arranger Studio",
                    fontFamily = BengaliFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = LedOrangeStart,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "কেছিও • হ্যারমোনিয়াম • পিয়ানো • তবলা • ঢোল • স্টিক প্যাড\nবেস গিটার • বাঁশের বাঁশি • একতারা • বেঞ্জো • দোতারা",
                    fontFamily = BengaliFamily,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onEnterStudio,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("enter_studio_button")
                        .background(
                            Brush.horizontalGradient(listOf(LedOrangeStart, LedOrangeEnd)),
                            RoundedCornerShape(12.dp),
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 26.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Play Studio  /  বাজানো শুরু",
                            fontFamily = BengaliFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
