package com.example.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R

/**
 * Dual-layer transparent scalable vector logo converted from budgeting_01fa8c9b.png.
 * Automatically adapts both the pie/arc layer and inner coin/$ layer to the active
 * Material 3 color scheme with zero background behind it.
 */
@Composable
fun TakaTrackLogo(
    size: Dp = 36.dp,
    pieColor: Color = MaterialTheme.colorScheme.primary,
    coinColor: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = "Shafin's Expense Tracker logo",
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_takatrack_logo_pie),
            contentDescription = contentDescription,
            tint = pieColor,
            modifier = Modifier.fillMaxSize(),
        )
        Icon(
            painter = painterResource(R.drawable.ic_takatrack_logo_coin),
            contentDescription = null,
            tint = coinColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Transparent launch initialization screen playing the alpha-keyed animated WebP
 * derived from budgeting_63c80e65.mp4 directly over the Material 3 theme surface
 * (no opaque background box behind the animation).
 */
@Composable
fun LaunchSplashScreen(
    darkTheme: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier,
) {
    val textAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.86f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        )
    }
    LaunchedEffect(Unit) {
        textAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, delayMillis = 160, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val animRes = if (darkTheme) {
                    R.drawable.splash_budgeting_dark
                } else {
                    R.drawable.splash_budgeting_light
                }
                AndroidView(
                    modifier = Modifier
                        .size(168.dp)
                        .scale(logoScale.value),
                    factory = { context ->
                        ImageView(context).apply {
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_YES
                            contentDescription = "Shafin's Expense Tracker launch animation"
                            try {
                                val source = ImageDecoder.createSource(context.resources, animRes)
                                val drawable = ImageDecoder.decodeDrawable(source)
                                setImageDrawable(drawable)
                                if (drawable is AnimatedImageDrawable) {
                                    drawable.repeatCount = 0
                                    drawable.start()
                                }
                            } catch (_: Exception) {
                                setImageResource(R.drawable.ic_takatrack_logo_pie)
                            }
                        }
                    },
                )
            } else {
                // Smooth vector fallback for API 24-27
                TakaTrackLogo(
                    size = 128.dp,
                    modifier = Modifier.scale(logoScale.value),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Shafin's Expense Tracker",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.alpha(textAlpha.value),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Offline BDT Ledger",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alpha(textAlpha.value),
            )
        }
    }
}
