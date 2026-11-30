package com.example.singularity.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Glassmorphism Card Component
 * Creates a semi-transparent white card with blur effect and subtle border
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassCard)
            .border(
                width = 1.dp,
                color = GlassCardBorder,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        content()
    }
}

/**
 * Glassmorphism Elevated Card
 * Similar to GlassCard but with more opacity for elevated surfaces
 */
@Composable
fun GlassElevatedCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xE6FFFFFF)) // More opaque
            .border(
                width = 1.5.dp,
                color = Color(0x4DFFFFFF),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        content()
    }
}

/**
 * Glassmorphism Gradient Background
 * Creates a subtle gradient background for glassmorphism effect
 */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        GlassBackground,
                        Color(0xFFF5F5F5),
                        GlassBackground
                    )
                )
            )
    ) {
        content()
    }
}

/**
 * Glassmorphism Button Background
 */
@Composable
fun GlassButton(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCCFFFFFF))
            .border(
                width = 1.dp,
                color = Color(0x33FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        content()
    }
}

/**
 * Glassmorphism AI Card with Gradient
 * Special card for AI-related features with purple gradient
 */
@Composable
fun GlassAICard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xCCFFFFFF),
                        Color(0xCCF3E5F5)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x4D9C27B0),
                        Color(0x4D7C4DFF)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        content()
    }
}
