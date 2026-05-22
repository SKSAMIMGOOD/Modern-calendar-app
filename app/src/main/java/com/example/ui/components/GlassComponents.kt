package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CosmicDarkBg

/**
 * Custom Glassmorphic Translucent Card with light edge-refraction border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderWidth: Dp = 1.dp,
    glowIntensity: Float = 0.05f,
    accentGlowColor: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.05f),
                        Color(0xFFFFFFFF).copy(alpha = 0.01f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .border(
                width = borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.12f),
                        Color(0xFFFFFFFF).copy(alpha = 0.02f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.5f),
                spotColor = Color.Black.copy(alpha = 0.5f)
            )
            .drawBehind {
                if (accentGlowColor != Color.Transparent) {
                    // Draw a subtle radial visual glow inside the border
                    drawCircle(
                        color = accentGlowColor.copy(alpha = glowIntensity),
                        radius = size.maxDimension * 0.4f,
                        center = Offset(size.width * 0.5f, size.height * 0.1f)
                    )
                }
            },
        content = content
    )
}

/**
 * Ambient Cosmic Blurred background using Canvas with oscillating glow spheres
 */
@Composable
fun BlurRadialGlow(
    modifier: Modifier = Modifier,
    primaryGlowColor: Color = Color(0xFF06B6D4),
    secondaryGlowColor: Color = Color(0xFF4F46E5)
) {
    // Elegant floating animation for cosmic background clouds
    val infiniteTransition = rememberInfiniteTransition(label = "cosmic_glow")
    
    val pulseAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha_1"
    )

    val pulseAlpha2 by infiniteTransition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha_2"
    )

    val shiftX by infiniteTransition.animateFloat(
        initialValue = -30f,
        targetValue = 70f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shift_x"
    )

    val shiftY by infiniteTransition.animateFloat(
        initialValue = -25f,
        targetValue = 80f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shift_y"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicDarkBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // 1st Glow Orb (Top-Left: Indigo atmospheric depth glow)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlowColor.copy(alpha = pulseAlpha2),
                        secondaryGlowColor.copy(alpha = pulseAlpha2 * 0.3f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.15f + shiftX, height * 0.25f + shiftY)
                ),
                radius = width * 0.7f,
                center = Offset(width * 0.15f + shiftX, height * 0.25f + shiftY)
            )

            // 2nd Glow Orb (Bottom-Right: Cyan electronic pulse glow)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlowColor.copy(alpha = pulseAlpha1),
                        primaryGlowColor.copy(alpha = pulseAlpha1 * 0.4f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.85f - shiftX, height * 0.8f - shiftY)
                ),
                radius = width * 0.65f,
                center = Offset(width * 0.85f - shiftX, height * 0.8f - shiftY)
            )
            
            // Subtle ambient warm center overlay to anchor typography
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFEC4899).copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.5f, height * 0.45f)
                ),
                radius = width * 0.35f,
                center = Offset(width * 0.5f, height * 0.45f)
            )
        }
    }
}

/**
 * Premium glassmorphic navigation bar button or general select overlay.
 */
@Composable
fun GlassTactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectedColor: Color = Color(0xFF00F0FF),
    testTag: String = "",
    content: @Composable RowScope.() -> Unit
) {
    val scale = remember { Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .testTag(testTag)
            .graphicsLayer(scaleX = scale.value, scaleY = scale.value)
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = if (isSelected) {
                    Brush.verticalGradient(
                        colors = listOf(
                            selectedColor.copy(alpha = 0.20f),
                            selectedColor.copy(alpha = 0.05f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.03f),
                            Color.White.copy(alpha = 0.00f)
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = if (isSelected) {
                        listOf(selectedColor.copy(alpha = 0.5f), selectedColor.copy(alpha = 0.1f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.02f))
                    }
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                onClick = {
                    coroutineScope.launch {
                        scale.animateTo(0.93f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        scale.animateTo(1.0f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content
    )
}

/**
 * Floating Action Button featuring a neon blur under-glow effect
 */
@Composable
fun GlowingFAB(
    onClick: () -> Unit,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val infiniteTransition = rememberInfiniteTransition(label = "glow_fab")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 11f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    Box(
        modifier = modifier.wrapContentSize(),
        contentAlignment = Alignment.Center
    ) {
        // Neon under-glow canvas
        Box(
            modifier = Modifier
                .size(54.dp)
                .shadow(
                    elevation = glowScale.dp,
                    shape = RoundedCornerShape(20.dp),
                    ambientColor = accentColor,
                    spotColor = accentColor,
                    clip = false
                )
        )

        FloatingActionButton(
            onClick = onClick,
            modifier = Modifier
                .testTag(testTag)
                .size(56.dp)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.4f),
                            Color.White.copy(alpha = 0.1f)
                        )
                    ),
                    shape = CircleShape
                ),
            shape = CircleShape,
            containerColor = accentColor, // High-contrast solid accent color
            contentColor = Color.Black // Contrast text/icon
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Action FAB",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
