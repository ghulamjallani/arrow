package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AnimatedArrowBackdrop
import com.example.ui.components.BrandLogoMark
import com.example.ui.theme.LocalGamePalette
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
    val palette = LocalGamePalette.current
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.78f) }
    val logoAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            logoScale.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        // Minimal entrance delay with zero unnecessary stall
        delay(if (reducedMotion) 250L else 620L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.Center
    ) {
        AnimatedArrowBackdrop(
            lineColor = palette.primaryText,
            accentColor = palette.accent,
            reducedMotion = reducedMotion
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(logoAlpha.value)
                .scale(logoScale.value)
        ) {
            BrandLogoMark(
                primaryColor = palette.primaryText,
                accentColor = palette.accent,
                size = 84.dp
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.primaryText
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(
                color = palette.accent,
                trackColor = palette.boardGridDot,
                modifier = Modifier
                    .width(96.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}
