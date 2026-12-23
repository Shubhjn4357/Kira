package com.emptysol.kira.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.emptysol.kira.R
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraIndigo
import com.emptysol.kira.ui.theme.ObsidianBg
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun KiraSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale = remember { Animatable(0.72f) }
    val textAlpha = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "kira_splash_pulse")
    val ring1 by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring1"
    )
    val ring2 by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, delayMillis = 320, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring2"
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                delay(90L)
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                )
            }
        }
        delay(180L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E1B36), ObsidianBg)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    val alpha1 = (1f - (ring1 - 0.55f) / 0.9f).coerceIn(0f, 0.55f)
                    val alpha2 = (1f - (ring2 - 0.35f) / 0.9f).coerceIn(0f, 0.45f)

                    drawCircle(
                        color = KiraCyan.copy(alpha = alpha1),
                        radius = maxR * ring1 * 0.85f,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = KiraIndigo.copy(alpha = alpha2),
                        radius = maxR * ring2 * 0.85f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.kira_icon_fg_1798024844767),
                    contentDescription = "Kira logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .scale(iconScale.value)
                        .clip(RoundedCornerShape(28.dp))
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Kira",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "WIRELESS INTELLIGENCE",
                style = MaterialTheme.typography.labelMedium,
                color = KiraCyan.copy(alpha = 0.85f),
                modifier = Modifier.alpha(textAlpha.value)
            )
        }
    }
}
